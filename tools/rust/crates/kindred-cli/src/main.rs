use kindred_replay::{
    compare_reports, inspect_scene, load_report, load_scene_grid, run_import, select, ImportOptions,
};
use sha2::{Digest, Sha256};
use std::env;
use std::fs;
use std::path::{Path, PathBuf};
use std::process::{self, Command};
use std::time::Instant;

fn usage() {
    eprintln!(
        "kindred — Kindred-MC Rust acceleration CLI (advisory; native GameTests remain authoritative)

USAGE:
  kindred inspect <scene-id> [--root .]
  kindred corpus validate [--root .] [--baseline <path>] [--jobs N]
  kindred corpus import --out <dir> [--root .] [--cache <dir>] [--baseline <path>] [--scene <id>...] [--seed <seed>] [--jobs N]
  kindred replay (--scene <id>... | --seed <seed> | --all) [--root .] [--out <dir>] [--cache <dir>] [--jobs N]
  kindred compare <baseline-report.json> <candidate-report.json>
  kindred benchmark [--root .] [--iterations N] [--jobs N]
  kindred select [--base origin/main] [--file <path>...]"
    );
}

fn flag_val(args: &[String], name: &str) -> Result<Option<String>, String> {
    let mut i = 0;
    while i < args.len() {
        if args[i] == name {
            let val = args
                .get(i + 1)
                .ok_or_else(|| format!("missing value for {name}"))?;
            return Ok(Some(val.clone()));
        }
        i += 1;
    }
    Ok(None)
}

fn flag_vals(args: &[String], name: &str) -> Result<Vec<String>, String> {
    let mut out = Vec::new();
    let mut i = 0;
    while i < args.len() {
        if args[i] == name {
            let val = args
                .get(i + 1)
                .ok_or_else(|| format!("missing value for {name}"))?;
            out.push(val.clone());
            i += 2;
        } else {
            i += 1;
        }
    }
    Ok(out)
}

fn collect_java_sources(root: &Path) -> Result<Vec<PathBuf>, String> {
    let mut files = Vec::new();
    for rel in [
        "companion-core/src/main/java",
        "companion-sim/src/main/java",
    ] {
        walk_java(&root.join(rel), &mut files)?;
    }
    files.sort();
    Ok(files)
}

fn walk_java(dir: &Path, out: &mut Vec<PathBuf>) -> Result<(), String> {
    let entries = fs::read_dir(dir).map_err(|e| format!("read_dir {}: {e}", dir.display()))?;
    for entry in entries {
        let path = entry.map_err(|e| e.to_string())?.path();
        if path.is_dir() {
            walk_java(&path, out)?;
        } else if path.extension().and_then(|e| e.to_str()) == Some("java") {
            out.push(path);
        }
    }
    Ok(())
}

fn java_classes_cache(root: &Path, cache_root: &Path) -> Result<(PathBuf, bool), String> {
    let sources = collect_java_sources(root)?;
    let mut hasher = Sha256::new();
    hasher.update(b"kindred-java-sim-v1");
    for p in &sources {
        hasher.update(p.to_string_lossy().as_bytes());
        let bytes = fs::read(p).map_err(|e| format!("read {}: {e}", p.display()))?;
        hasher.update((bytes.len() as u64).to_le_bytes());
        hasher.update(&bytes);
    }
    let digest = hasher.finalize();
    let mut hex = String::with_capacity(16);
    for b in &digest[..8] {
        use std::fmt::Write;
        let _ = write!(&mut hex, "{b:02x}");
    }
    let classes_dir = cache_root.join(format!("java-classes-{hex}"));
    let marker = classes_dir.join(".complete");
    if marker.exists() {
        return Ok((classes_dir, true));
    }
    fs::create_dir_all(&classes_dir)
        .map_err(|e| format!("create {}: {e}", classes_dir.display()))?;
    let list_file = cache_root.join(format!("javac-{hex}.list"));
    let list_text = sources
        .iter()
        .map(|p| p.to_string_lossy().into_owned())
        .collect::<Vec<_>>()
        .join("\n");
    fs::write(&list_file, list_text).map_err(|e| e.to_string())?;
    let status = Command::new("java")
        .args([
            "-Xmx768m",
            "-m",
            "jdk.compiler/com.sun.tools.javac.Main",
            "-d",
        ])
        .arg(&classes_dir)
        .arg(format!("@{}", list_file.display()))
        .status()
        .map_err(|e| format!("invoke javac: {e}"))?;
    let _ = fs::remove_file(&list_file);
    if !status.success() {
        return Err(format!("javac failed with status {status}"));
    }
    fs::write(&marker, "ok\n").map_err(|e| e.to_string())?;
    Ok((classes_dir, false))
}

fn default_cache(root: &Path) -> PathBuf {
    root.join("run/rust-cache")
}

fn run_replay(args: &[String]) -> Result<(), String> {
    let root = PathBuf::from(flag_val(args, "--root")?.unwrap_or_else(|| ".".into()));
    let cache = PathBuf::from(
        flag_val(args, "--cache")?.unwrap_or_else(|| default_cache(&root).to_string_lossy().into()),
    );
    let out = PathBuf::from(flag_val(args, "--out")?.unwrap_or_else(|| "run/sim/corpus".into()));
    let scenes = flag_vals(args, "--scene")?;
    let seed = flag_val(args, "--seed")?;
    let all = args.iter().any(|a| a == "--all");
    let jobs = flag_val(args, "--jobs")?
        .map(|v| {
            v.parse::<usize>()
                .map_err(|e| format!("invalid --jobs: {e}"))
        })
        .transpose()?;

    if scenes.is_empty() && seed.is_none() && !all {
        return Err("replay requires --scene <id>, --seed <seed>, or --all".into());
    }

    let t_total = Instant::now();
    let scenes_dir = out.join("scenes");
    if scenes_dir.exists() {
        fs::remove_dir_all(&scenes_dir).map_err(|e| format!("clean scenes dir: {e}"))?;
    }
    let manifest = run_import(&ImportOptions {
        root: root.clone(),
        out: Some(scenes_dir.clone()),
        cache: Some(cache.join("scenes")),
        baseline: None,
        scenes,
        seed,
        jobs,
    })?;
    if manifest.loaded == 0 {
        return Err(format!(
            "0 loadable scenes (skipped: {}, reasons: {:?})",
            manifest.skipped, manifest.skip_reasons
        ));
    }

    let t_javac = Instant::now();
    let (classes, javac_hit) = java_classes_cache(&root, &cache)?;
    let javac_ms = t_javac.elapsed().as_millis();

    let sim_out = out.join("sim");
    fs::create_dir_all(&sim_out).map_err(|e| e.to_string())?;
    let cp = format!(
        "{}:{}:{}",
        classes.display(),
        root.join("companion-core/src/main/resources").display(),
        root.join("companion-sim/src/main/resources").display()
    );
    let t_sim = Instant::now();
    let mut cmd = Command::new("java");
    if let Some(n) = jobs {
        cmd.arg(format!("-XX:ActiveProcessorCount={}", n.max(1)));
    }
    let status = cmd
        .args(["-Xmx1g", "-cp", &cp, "dev.kindred.sim.SimMain", "corpus"])
        .arg(&scenes_dir)
        .arg(&sim_out)
        .status()
        .map_err(|e| format!("invoke SimMain: {e}"))?;
    let sim_ms = t_sim.elapsed().as_millis();
    if !status.success() {
        return Err(format!("SimMain exited with status {status}"));
    }

    let report = load_report(&sim_out.join("report.json"))?;
    let summary = serde_json::json!({
        "schemaVersion": 1,
        "importMs": manifest.elapsed_ms,
        "sceneCacheHits": manifest.cache_hits,
        "sceneCacheMisses": manifest.cache_misses,
        "javacMs": javac_ms,
        "javacCacheHit": javac_hit,
        "javaSimMs": sim_ms,
        "totalMs": t_total.elapsed().as_millis(),
        "baselineSha": manifest.baseline_sha,
        "report": report,
        "outDir": out.to_string_lossy(),
    });
    println!(
        "{}",
        serde_json::to_string_pretty(&summary).map_err(|e| e.to_string())?
    );
    Ok(())
}

fn run_benchmark(args: &[String]) -> Result<(), String> {
    let root = PathBuf::from(flag_val(args, "--root")?.unwrap_or_else(|| ".".into()));
    let iterations = flag_val(args, "--iterations")?
        .map(|v| {
            v.parse::<usize>()
                .map_err(|e| format!("invalid --iterations: {e}"))
        })
        .transpose()?
        .unwrap_or(3)
        .max(1);
    let jobs = flag_val(args, "--jobs")?
        .map(|v| {
            v.parse::<usize>()
                .map_err(|e| format!("invalid --jobs: {e}"))
        })
        .transpose()?;

    let tmp = std::env::temp_dir().join(format!("kindred_rust_bench_{}", process::id()));
    let _ = fs::remove_dir_all(&tmp);
    fs::create_dir_all(&tmp).map_err(|e| e.to_string())?;
    let cache = tmp.join("cache");

    // 1. Cold corpus import (no cache)
    let mut cold_ms = Vec::new();
    let mut manifest_loaded = 0usize;
    let mut manifest_skipped = 0usize;
    for _ in 0..iterations {
        let m = run_import(&ImportOptions {
            root: root.clone(),
            out: None,
            cache: None,
            baseline: None,
            scenes: vec![],
            seed: None,
            jobs,
        })?;
        cold_ms.push(m.elapsed_ms);
        manifest_loaded = m.loaded;
        manifest_skipped = m.skipped;
    }

    // 2. Populate cache, then warm cached import
    let out_warm = tmp.join("warm");
    let _ = run_import(&ImportOptions {
        root: root.clone(),
        out: Some(out_warm.clone()),
        cache: Some(cache.clone()),
        baseline: None,
        scenes: vec![],
        seed: None,
        jobs,
    })?;
    let mut warm_ms = Vec::new();
    for _ in 0..iterations {
        let m = run_import(&ImportOptions {
            root: root.clone(),
            out: Some(out_warm.clone()),
            cache: Some(cache.clone()),
            baseline: None,
            scenes: vec![],
            seed: None,
            jobs,
        })?;
        warm_ms.push(m.elapsed_ms);
    }

    // 3. M-06k-style pure voxel sight sweep benchmark on a real corpus scene
    let scene_id = "diag-holepit-079bdc2-8675309-kindred-85640";
    let (grid, at) = load_scene_grid(&root, scene_id)?;
    let eye = [at[0], at[1] + 1.62, at[2]];
    let sweeps = 50usize;
    let t_sweep = Instant::now();
    let mut visible = 0usize;
    for _ in 0..sweeps {
        visible = grid.sight_sweep_count(eye, 12);
    }
    let sweep_us = t_sweep.elapsed().as_micros() / sweeps as u128;

    let _ = fs::remove_dir_all(&tmp);

    let result = serde_json::json!({
        "schemaVersion": 1,
        "loaded": manifest_loaded,
        "skipped": manifest_skipped,
        "jobs": jobs,
        "iterations": iterations,
        "coldImportMs": cold_ms,
        "coldImportMedianMs": median(&cold_ms),
        "warmCachedImportMs": warm_ms,
        "warmCachedImportMedianMs": median(&warm_ms),
        "sightSweepBenchmark": {
            "scene": scene_id,
            "radius": 12,
            "sweeps": sweeps,
            "visibleBlocks": visible,
            "avgMicrosecondsPerSweep": sweep_us,
        }
    });
    println!(
        "{}",
        serde_json::to_string_pretty(&result).map_err(|e| e.to_string())?
    );
    Ok(())
}

fn median(values: &[u128]) -> u128 {
    let mut sorted = values.to_vec();
    sorted.sort();
    sorted[sorted.len() / 2]
}

fn run_select(args: &[String]) -> Result<(), String> {
    let explicit = flag_vals(args, "--file")?;
    let files = if !explicit.is_empty() {
        explicit
    } else {
        let base = flag_val(args, "--base")?.unwrap_or_else(|| "origin/main".into());
        let output = Command::new("git")
            .args([
                "diff",
                "--no-renames",
                "--name-only",
                &format!("{base}...HEAD"),
            ])
            .output()
            .map_err(|e| format!("git diff failed: {e}"))?;
        if !output.status.success() {
            return Err("git diff returned non-zero status".into());
        }
        String::from_utf8_lossy(&output.stdout)
            .lines()
            .map(|s| s.trim().to_string())
            .filter(|s| !s.is_empty())
            .collect()
    };
    let plan = select::select_checks(&files);
    println!(
        "{}",
        serde_json::to_string_pretty(&plan).map_err(|e| e.to_string())?
    );
    Ok(())
}

fn dispatch() -> Result<(), String> {
    let args: Vec<String> = env::args().skip(1).collect();
    if args.is_empty() || matches!(args[0].as_str(), "-h" | "--help" | "help") {
        usage();
        return Ok(());
    }
    match args[0].as_str() {
        "inspect" => {
            let id = args
                .get(1)
                .ok_or_else(|| "inspect requires <scene-id>".to_string())?;
            let root = PathBuf::from(flag_val(&args[2..], "--root")?.unwrap_or_else(|| ".".into()));
            let info = inspect_scene(&root, id)?;
            println!(
                "{}",
                serde_json::to_string_pretty(&info).map_err(|e| e.to_string())?
            );
        }
        "corpus" => {
            let sub = args.get(1).map(|s| s.as_str()).unwrap_or("");
            let rest = &args[2.min(args.len())..];
            let root = PathBuf::from(flag_val(rest, "--root")?.unwrap_or_else(|| ".".into()));
            let baseline = flag_val(rest, "--baseline")?.map(PathBuf::from);
            let jobs = flag_val(rest, "--jobs")?
                .map(|v| {
                    v.parse::<usize>()
                        .map_err(|e| format!("invalid --jobs: {e}"))
                })
                .transpose()?;
            match sub {
                "validate" => {
                    let m = run_import(&ImportOptions {
                        root,
                        out: None,
                        cache: None,
                        baseline,
                        scenes: vec![],
                        seed: None,
                        jobs,
                    })?;
                    println!(
                        "{}",
                        serde_json::to_string_pretty(&m).map_err(|e| e.to_string())?
                    );
                }
                "import" => {
                    let out = PathBuf::from(
                        flag_val(rest, "--out")?
                            .ok_or_else(|| "corpus import requires --out <dir>".to_string())?,
                    );
                    let cache = flag_val(rest, "--cache")?.map(PathBuf::from);
                    let scenes = flag_vals(rest, "--scene")?;
                    let seed = flag_val(rest, "--seed")?;
                    let m = run_import(&ImportOptions {
                        root,
                        out: Some(out),
                        cache,
                        baseline,
                        scenes,
                        seed,
                        jobs,
                    })?;
                    println!(
                        "{}",
                        serde_json::to_string_pretty(&m).map_err(|e| e.to_string())?
                    );
                }
                _ => return Err("usage: kindred corpus <validate|import> ...".into()),
            }
        }
        "replay" => run_replay(&args[1..])?,
        "compare" => {
            let b = args
                .get(1)
                .ok_or_else(|| "compare requires <baseline> <candidate>".to_string())?;
            let c = args
                .get(2)
                .ok_or_else(|| "compare requires <baseline> <candidate>".to_string())?;
            let diff = compare_reports(Path::new(b), Path::new(c))?;
            println!(
                "{}",
                serde_json::to_string_pretty(&diff).map_err(|e| e.to_string())?
            );
        }
        "benchmark" => run_benchmark(&args[1..])?,
        "select" => run_select(&args[1..])?,
        other => return Err(format!("unknown subcommand: {other}")),
    }
    Ok(())
}

fn main() {
    if let Err(err) = dispatch() {
        eprintln!("error: {err}");
        process::exit(1);
    }
}
