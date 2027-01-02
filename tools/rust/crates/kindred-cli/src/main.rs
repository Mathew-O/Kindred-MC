use kindred_replay::{
    compare_reports, inspect_scene, load_report, load_scene_grid, parse_engine_scene, run_import,
    select, ImportOptions, WorldScratch,
};
use kindred_sim::capability::{capabilities_for_mode, capability_matrix};
use kindred_sim::engine::{
    parse_trace_file, run_closed_loop_on, run_trace_replay_on, RustSimResult, RustWorldEngine,
    SimConfig, TraceSummary,
};
use kindred_sim::fidelity::{compare_dirs, load_native_dir};
use kindred_sim::VoxelGrid;
use sha2::{Digest, Sha256};
use rayon::prelude::*;
use std::cell::RefCell;
use std::collections::BTreeMap;
use std::env;
use std::fs;
use std::path::{Path, PathBuf};
use std::process::{self, Command};
use std::time::Instant;

thread_local! {
    static RUST_SCRATCH: RefCell<Option<(WorldScratch, RustWorldEngine)>> = const { RefCell::new(None) };
}

fn run_closed_loop_scene(sf: &Path) -> Result<RustSimResult, String> {
    let ti = Instant::now();
    let parsed = parse_engine_scene(sf)?;
    RUST_SCRATCH.with(|slot| {
        let mut slot = slot.borrow_mut();
        if slot.is_none() {
            let scratch = WorldScratch::new(false)?;
            let engine = RustWorldEngine::new(
                kindred_sim::VoxelGrid::new(1, 1, 1).map_err(|e| e.to_string())?,
                &parsed.config_for(0, 0, 0),
            );
            *slot = Some((scratch, engine));
        }
        let (scratch, engine) = slot.as_mut().unwrap();
        let cfg = scratch.load(&parsed)?;
        engine.replace_grid(scratch.take_grid());
        engine.reset(&cfg);
        let init_us = ti.elapsed().as_micros();
        let res = run_closed_loop_on(engine, &cfg, init_us);
        scratch.put_grid(engine.take_grid());
        Ok(res)
    })
}

fn usage() {
    eprintln!(
        "kindred — Kindred-MC Rust acceleration CLI (advisory; native GameTests remain authoritative)

USAGE:
  kindred inspect <scene-id> [--root .]
  kindred corpus validate [--root .] [--baseline <path>] [--jobs N]
  kindred corpus import --out <dir> [--root .] [--cache <dir>] [--baseline <path>] [--scene <id>...] [--seed <seed>] [--jobs N]
  kindred replay (--scene <id>... | --seed <seed> | --all) [--backend java|rust|differential] [--join-shield replay|none] [--root .] [--out <dir>] [--cache <dir>] [--jobs N]
  kindred compare <baseline-report.json> <candidate-report.json>
  kindred compare --traces --native <dir> --sim <dir> [--json]
  kindred capture-native (--scene <id>... | --all) --out <dir> [--root .] [--dry-run]
  kindred divergence --native <dir> --sim <dir> [--json]
  kindred fidelity-report --native <dir> --sim <dir> [--out <file>] [--json]
  kindred benchmark [--root .] [--iterations N] [--jobs N]
  kindred select [--base origin/main] [--file <path>...]
  kindred check [--quick|--changed|--full] [--feature <id>] [--scene <id>...] [--base origin/main] [--ref <report.json>] [--json]
  kindred capabilities [--json]
  kindred integrate --scene <id> [--stream] [--root .] [--out <dir>]
  kindred screen (--all | --scene <id>) [--seeds N] [--jobs N] [--json] [--out <dir>]
  kindred diagnose --java-out <dir> [--root .] [--json] [--deep --native <dir> --sim <dir>]"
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

fn collect_files(root: &Path, rels: &[&str], ext_filter: Option<&str>) -> Result<Vec<PathBuf>, String> {
    let mut files = Vec::new();
    for rel in rels {
        let dir = root.join(rel);
        if dir.exists() {
            walk_dir(&dir, ext_filter, &mut files)?;
        }
    }
    files.sort();
    Ok(files)
}

fn walk_dir(dir: &Path, ext_filter: Option<&str>, out: &mut Vec<PathBuf>) -> Result<(), String> {
    let entries = fs::read_dir(dir).map_err(|e| format!("read_dir {}: {e}", dir.display()))?;
    for entry in entries {
        let path = entry.map_err(|e| e.to_string())?.path();
        if path.is_dir() {
            walk_dir(&path, ext_filter, out)?;
        } else if ext_filter.is_none() || path.extension().and_then(|e| e.to_str()) == ext_filter {
            out.push(path);
        }
    }
    Ok(())
}

fn java_version_fingerprint() -> String {
    Command::new("java")
        .arg("-version")
        .output()
        .map(|o| format!("{}{}", String::from_utf8_lossy(&o.stdout), String::from_utf8_lossy(&o.stderr)))
        .unwrap_or_else(|_| "unknown".into())
}

fn java_classes_cache(root: &Path, cache_root: &Path) -> Result<(PathBuf, bool), String> {
    let sources = collect_files(
        root,
        &[
            "companion-core/src/main/java",
            "companion-sim/src/main/java",
        ],
        Some("java"),
    )?;
    let resources = collect_files(
        root,
        &[
            "companion-core/src/main/resources",
            "companion-sim/src/main/resources",
        ],
        None,
    )?;
    let mut hasher = Sha256::new();
    hasher.update(b"kindred-java-sim-v2");
    hasher.update(java_version_fingerprint().as_bytes());
    for p in sources.iter().chain(resources.iter()) {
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
    fs::create_dir_all(cache_root)
        .map_err(|e| format!("create {}: {e}", cache_root.display()))?;
    // PID-scoped staging directory + atomic rename so concurrent processes never observe partial classes.
    let staging = cache_root.join(format!("java-classes-{hex}.tmp-{}", process::id()));
    let _ = fs::remove_dir_all(&staging);
    fs::create_dir_all(&staging).map_err(|e| format!("create {}: {e}", staging.display()))?;
    let list_file = cache_root.join(format!("javac-{hex}-{}.list", process::id()));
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
        .arg(&staging)
        .arg(format!("@{}", list_file.display()))
        .status()
        .map_err(|e| format!("invoke javac: {e}"))?;
    let _ = fs::remove_file(&list_file);
    if !status.success() {
        let _ = fs::remove_dir_all(&staging);
        return Err(format!("javac failed with status {status}"));
    }
    fs::write(staging.join(".complete"), "ok\n").map_err(|e| e.to_string())?;
    if !marker.exists() {
        if fs::rename(&staging, &classes_dir).is_err() {
            let _ = fs::remove_dir_all(&staging);
            if !marker.exists() {
                return Err("failed to publish compiled Java cache directory".into());
            }
        }
    } else {
        let _ = fs::remove_dir_all(&staging);
    }
    Ok((classes_dir, false))
}

fn default_cache(root: &Path) -> PathBuf {
    root.join("run/rust-cache")
}

fn list_scene_files(scenes_dir: &Path) -> Result<Vec<PathBuf>, String> {
    let mut files: Vec<PathBuf> = fs::read_dir(scenes_dir)
        .map_err(|e| format!("read_dir {}: {e}", scenes_dir.display()))?
        .filter_map(|e| e.ok().map(|x| x.path()))
        .filter(|p| p.extension().and_then(|e| e.to_str()) == Some("scene"))
        .collect();
    files.sort();
    Ok(files)
}

fn run_replay(args: &[String]) -> Result<(), String> {
    let root = PathBuf::from(flag_val(args, "--root")?.unwrap_or_else(|| ".".into()));
    let cache = PathBuf::from(
        flag_val(args, "--cache")?.unwrap_or_else(|| default_cache(&root).to_string_lossy().into()),
    );
    let out = PathBuf::from(flag_val(args, "--out")?.unwrap_or_else(|| "run/sim/corpus".into()));
    let backend = flag_val(args, "--backend")?.unwrap_or_else(|| "java".into());
    if !matches!(backend.as_str(), "java" | "rust" | "differential") {
        return Err(format!(
            "invalid --backend {backend:?} (expected java, rust, or differential)"
        ));
    }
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

    // Handed on by the environment, so the Java run started here and the Rust replay beside it read the one choice.
    if let Some(choice) = flag_val(args, "--join-shield")? {
        kindred_replay::join_shield(Some(&choice))?;
        std::env::set_var(kindred_replay::JOIN_SHIELD_SWITCH, choice);
    }
    let join_shield = kindred_replay::join_shield(
        std::env::var(kindred_replay::JOIN_SHIELD_SWITCH).ok().as_deref(),
    )?;
    // Pure Rust backend: NEVER spawns Java and explicitly reports closed_loop_env mode.
    if backend == "rust" {
        let scene_files = list_scene_files(&scenes_dir)?;
        let mut results: Vec<RustSimResult> = if let Some(n) = jobs {
            let pool = rayon::ThreadPoolBuilder::new()
                .num_threads(n.max(1))
                .build()
                .map_err(|e| format!("build thread pool: {e}"))?;
            pool.install(|| {
                scene_files
                    .par_iter()
                    .map(|sf| run_closed_loop_scene(sf))
                    .collect::<Result<Vec<_>, _>>()
            })?
        } else {
            scene_files
                .iter()
                .map(|sf| run_closed_loop_scene(sf))
                .collect::<Result<Vec<_>, _>>()?
        };
        results.sort_by(|a, b| a.id.cmp(&b.id));
        let mut total_init_us = 0u128;
        let mut total_exec_us = 0u128;
        let mut total_grid_bytes = 0usize;
        let mut deaths_total = 0i32;
        for res in &results {
            total_init_us += res.init_us;
            total_exec_us += res.exec_us;
            total_grid_bytes += res.grid_bytes;
            deaths_total += res.deaths;
        }
        let summary = serde_json::json!({
            "schemaVersion": 2,
            "backend": "rust",
            "joinShield": join_shield,
            "executionMode": "closed_loop_env",
            "note": "Standalone Rust environmental physics (gravity, drowning, lava, magma, burning, hunger, parsed-item eating, OutTracker). Does NOT simulate Java AI decisions or hostile mob AI.",
            "importMs": manifest.elapsed_ms,
            "sceneCacheHits": manifest.cache_hits,
            "sceneCacheMisses": manifest.cache_misses,
            "scenesExecuted": results.len(),
            "deathsTotal": deaths_total,
            "rustInitUs": total_init_us,
            "rustExecUs": total_exec_us,
            "rustGridBytesTotal": total_grid_bytes,
            "totalMs": t_total.elapsed().as_millis(),
            "baselineSha": manifest.baseline_sha,
            "jobs": jobs,
            "capabilitiesUsed": capabilities_for_mode("closed_loop_env"),
            "autonomousAi": false,
            "sampleResults": results.iter().take(5).collect::<Vec<_>>(),
        });
        let sim_out = out.join("rust");
        fs::create_dir_all(&sim_out).map_err(|e| e.to_string())?;
        fs::write(
            sim_out.join("results.json"),
            serde_json::to_string_pretty(&results).map_err(|e| e.to_string())?,
        )
        .map_err(|e| e.to_string())?;
        println!(
            "{}",
            serde_json::to_string_pretty(&summary).map_err(|e| e.to_string())?
        );
        return Ok(());
    }

    let t_javac = Instant::now();
    let (classes, javac_hit) = java_classes_cache(&root, &cache)?;
    let javac_ms = t_javac.elapsed().as_millis();

    let sim_out = out.join("sim");
    fs::create_dir_all(&sim_out).map_err(|e| e.to_string())?;
    let trace_dir = out.join("traces");
    if backend == "differential" {
        if trace_dir.exists() {
            let _ = fs::remove_dir_all(&trace_dir);
        }
        fs::create_dir_all(&trace_dir).map_err(|e| e.to_string())?;
    }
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
    if backend == "differential" {
        cmd.arg(format!("-Dkindred.sim.trace={}", trace_dir.display()));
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

    if backend == "differential" {
        let scene_files = list_scene_files(&scenes_dir)?;
        let mut strict_matches = 0usize;
        let mut partial_matches = 0usize;
        let mut missing_traces = 0usize;
        let mut execution_errors = 0usize;
        let mut mismatched = Vec::new();
        let mut total_init_us = 0u128;
        let mut total_exec_us = 0u128;
        let mut total_actions = 0usize;
        let mut total_mutations = 0usize;
        let t_diff = Instant::now();
        let mut scratch = WorldScratch::new(true)?;
        let mut engine: Option<RustWorldEngine> = None;
        for sf in &scene_files {
            let stem = sf.file_stem().and_then(|s| s.to_str()).unwrap_or("scene");
            let trace_path = trace_dir.join(format!("{stem}.trace"));
            if !trace_path.exists() {
                missing_traces += 1;
                mismatched.push(serde_json::json!({"id": stem, "class": "missing_trace", "reason": "missing trace"}));
                continue;
            }
            let text = match fs::read_to_string(&trace_path) {
                Ok(t) => t,
                Err(e) => {
                    execution_errors += 1;
                    mismatched.push(serde_json::json!({"id": stem, "class": "execution_error", "reason": e.to_string()}));
                    continue;
                }
            };
            let parsed = match parse_trace_file(&text) {
                Ok(p) => p,
                Err(e) => {
                    execution_errors += 1;
                    mismatched.push(serde_json::json!({"id": stem, "class": "execution_error", "reason": e}));
                    continue;
                }
            };
            let Some(java_sum) = parsed.summary.clone() else {
                missing_traces += 1;
                mismatched.push(serde_json::json!({"id": stem, "class": "missing_trace", "reason": "missing end summary"}));
                continue;
            };
            let ti = Instant::now();
            let loaded = parse_engine_scene(sf).and_then(|scene| {
                let cfg = scratch.load(&scene)?;
                Ok((scratch.take_grid(), cfg))
            });
            let (grid, cfg) = match loaded {
                Ok(v) => v,
                Err(e) => {
                    execution_errors += 1;
                    mismatched.push(serde_json::json!({"id": stem, "class": "execution_error", "reason": e}));
                    continue;
                }
            };
            let init_us = ti.elapsed().as_micros();
            let eng = engine.get_or_insert_with(|| {
                RustWorldEngine::new(kindred_sim::VoxelGrid::new(1, 1, 1).expect("1x1x1"), &cfg)
            });
            eng.replace_grid(grid);
            eng.reset(&cfg);
            let (rust, first_div) =
                run_trace_replay_on(eng, &cfg, &parsed.actions, &parsed.states, init_us);
            scratch.put_grid(eng.take_grid());
            total_init_us += rust.init_us;
            total_exec_us += rust.exec_us;
            total_actions += rust.actions_executed;
            total_mutations += rust.world_mutations;

            let cmp = compare_trace_end(&java_sum, &rust);
            if cmp.strict && first_div.is_none() {
                strict_matches += 1;
            } else {
                if cmp.partial {
                    partial_matches += 1;
                }
                mismatched.push(serde_json::json!({
                    "id": stem,
                    "class": if cmp.partial { "partial_match" } else { "mismatch" },
                    "traceVersion": parsed.version,
                    "firstDivergence": first_div,
                    "fields": cmp.fields,
                }));
            }
        }
        let summary = serde_json::json!({
            "schemaVersion": 3,
            "backend": "differential",
            "joinShield": join_shield,
            "executionMode": "trace_replay",
            "traceFormatVersion": 2,
            "importMs": manifest.elapsed_ms,
            "javacMs": javac_ms,
            "javacCacheHit": javac_hit,
            "javaSimWithTraceMs": sim_ms,
            "rustDiffWallMs": t_diff.elapsed().as_millis(),
            "rustInitUs": total_init_us,
            "rustExecUs": total_exec_us,
            "actionsExecuted": total_actions,
            "worldMutations": total_mutations,
            "scenesChecked": scene_files.len(),
            "strictMatches": strict_matches,
            "exactEnvMatches": strict_matches,
            "partialMatches": partial_matches,
            "mismatches": mismatched.len(),
            "missingTraces": missing_traces,
            "executionErrors": execution_errors,
            "unsupportedSemantics": 0,
            "comparedFields": ["deaths","verdict","health","food","saturation","exhaustion","air","burning","endTick","played","outTicks","outNoStep","maxDist","x","y","z"],
            "mismatchSamples": mismatched.iter().take(12).collect::<Vec<_>>(),
            "totalMs": t_total.elapsed().as_millis(),
            "outDir": out.to_string_lossy(),
            "capabilitiesUsed": capabilities_for_mode("trace_replay"),
            "autonomousAi": false,
            "note": "Strict differential replay of Java traces. Standalone closed_loop_env is a different measurement. Both Java SimRun.die() and Rust respawn reset health, food, saturation, exhaustion, air, and burning.",
        });
        println!(
            "{}",
            serde_json::to_string_pretty(&summary).map_err(|e| e.to_string())?
        );
        return Ok(());
    }

    let summary = serde_json::json!({
        "schemaVersion": 2,
        "backend": "java",
        "joinShield": join_shield,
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

struct EndCompare {
    strict: bool,
    partial: bool,
    fields: serde_json::Value,
}

fn compare_trace_end(java: &TraceSummary, rust: &RustSimResult) -> EndCompare {
    let rust_verdict = serde_json::to_value(rust.verdict)
        .ok()
        .and_then(|v| v.as_str().map(|s| s.to_string()))
        .unwrap_or_default();
    let mut compared = 0usize;
    let mut agreed = 0usize;
    let mut fields = serde_json::Map::new();
    let mut record = |name: &str, expected: String, actual: String, ok: bool| {
        compared += 1;
        if ok {
            agreed += 1;
        } else {
            fields.insert(name.to_string(), serde_json::json!([expected, actual]));
        }
    };
    record("deaths", java.deaths.to_string(), rust.deaths.to_string(), rust.deaths == java.deaths);
    record("verdict", java.verdict.clone(), rust_verdict, {
        let rv = serde_json::to_value(rust.verdict)
            .ok()
            .and_then(|v| v.as_str().map(|s| s.to_string()))
            .unwrap_or_default();
        rv == java.verdict
    });
    record(
        "health",
        format!("{:.6}", java.health),
        format!("{:.6}", rust.health),
        (rust.health - java.health).abs() < 1e-3,
    );
    record("food", java.food.to_string(), rust.food.to_string(), rust.food == java.food);
    if let Some(sat) = java.saturation {
        record(
            "saturation",
            format!("{sat:.6}"),
            format!("{:.6}", rust.saturation),
            (rust.saturation - sat).abs() < 1e-3,
        );
    }
    if let Some(exh) = java.exhaustion {
        record(
            "exhaustion",
            format!("{exh:.6}"),
            format!("{:.6}", rust.exhaustion),
            (rust.exhaustion - exh).abs() < 1e-3,
        );
    }
    record("air", java.air.to_string(), rust.air.to_string(), rust.air == java.air);
    record(
        "burning",
        java.burning.to_string(),
        rust.burning.to_string(),
        rust.burning == java.burning,
    );
    record(
        "endTick",
        java.end_tick.to_string(),
        rust.end_tick.to_string(),
        rust.end_tick == java.end_tick,
    );
    record(
        "played",
        java.played.to_string(),
        rust.played_ticks.to_string(),
        rust.played_ticks == java.played,
    );
    record(
        "outTicks",
        java.out_ticks.to_string(),
        rust.out_ticks.to_string(),
        rust.out_ticks == java.out_ticks,
    );
    record(
        "outNoStep",
        java.out_no_step.to_string(),
        rust.out_no_step.to_string(),
        rust.out_no_step == java.out_no_step,
    );
    record(
        "maxDist",
        format!("{:.6}", java.max_dist),
        format!("{:.6}", rust.max_distance),
        (rust.max_distance - java.max_dist).abs() < 0.01,
    );
    if let (Some(x), Some(y), Some(z)) = (java.x, java.y, java.z) {
        record("x", x.to_string(), rust.x.to_string(), rust.x == x);
        record("y", y.to_string(), rust.y.to_string(), rust.y == y);
        record("z", z.to_string(), rust.z.to_string(), rust.z == z);
    }
    EndCompare {
        strict: agreed == compared && compared > 0,
        partial: agreed > 0 && agreed < compared,
        fields: serde_json::Value::Object(fields),
    }
}

fn changed_files(base: &str) -> Result<Vec<String>, String> {
    let output = Command::new("git")
        .args(["diff", "--no-renames", "--name-only", &format!("{base}...HEAD")])
        .output()
        .map_err(|e| format!("git diff failed: {e}"))?;
    if !output.status.success() {
        return Err("git diff returned non-zero status".into());
    }
    Ok(String::from_utf8_lossy(&output.stdout)
        .lines()
        .map(|s| s.trim().to_string())
        .filter(|s| !s.is_empty())
        .collect())
}

fn run_select(args: &[String]) -> Result<(), String> {
    let explicit = flag_vals(args, "--file")?;
    let files = if !explicit.is_empty() {
        explicit
    } else {
        let base = flag_val(args, "--base")?.unwrap_or_else(|| "origin/main".into());
        changed_files(&base)?
    };
    let plan = select::select_checks(&files);
    println!(
        "{}",
        serde_json::to_string_pretty(&plan).map_err(|e| e.to_string())?
    );
    Ok(())
}

fn run_check(args: &[String]) -> Result<(), String> {
    let root = PathBuf::from(flag_val(args, "--root")?.unwrap_or_else(|| ".".into()));
    let base = flag_val(args, "--base")?.unwrap_or_else(|| "origin/main".into());
    let ref_report = flag_val(args, "--ref")?.map(PathBuf::from);
    let feature = flag_val(args, "--feature")?;
    let scenes = flag_vals(args, "--scene")?;
    let full = args.iter().any(|a| a == "--full");
    let quick = args.iter().any(|a| a == "--quick");
    let as_json = args.iter().any(|a| a == "--json");

    let files = match changed_files(&base) {
        Ok(files) => files,
        Err(e) => {
            return Err(format!(
                "infrastructure failure: could not detect changed files against {base}: {e}"
            ));
        }
    };
    if files.is_empty() && scenes.is_empty() && feature.is_none() && !full {
        return Err(
            "empty selection: no changed files detected; refusing to claim success. Pass --full, --scene, or --feature, or fix the git base."
                .into(),
        );
    }
    let plan = select::select_checks(&files);
    let t0 = Instant::now();
    let mut checks = Vec::new();
    let mut all_ok = true;

    // 1. Python corpus converter unit tests (always fast ~15 ms)
    let py = Command::new("python3")
        .args(["-m", "unittest", "discover", "-s", "tools/sim"])
        .current_dir(&root)
        .output();
    let py_ok = py.as_ref().map(|o| o.status.success()).unwrap_or(false);
    all_ok &= py_ok;
    checks.push(serde_json::json!({
        "name": "python:tools/sim",
        "ok": py_ok,
        "command": "python3 -m unittest discover -s tools/sim -v",
    }));

    // 2. Rust workspace tests if tools/rust touched or --full
    if full || files.iter().any(|f| f.starts_with("tools/rust/")) {
        let rt = Command::new("cargo")
            .args(["test", "--manifest-path", "tools/rust/Cargo.toml"])
            .current_dir(&root)
            .output();
        let rt_ok = rt.as_ref().map(|o| o.status.success()).unwrap_or(false);
        all_ok &= rt_ok;
        checks.push(serde_json::json!({
            "name": "rust:cargo-test",
            "ok": rt_ok,
            "command": "cargo test --manifest-path tools/rust/Cargo.toml",
        }));
    }

    // 3. Focused or full replay execution
    let out_dir = root.join("run/check");
    let mut replay_args = vec![
        "--root".to_string(),
        root.to_string_lossy().into(),
        "--out".to_string(),
        out_dir.to_string_lossy().into(),
        "--backend".to_string(),
        "java".to_string(),
    ];
    let ran_replay = if !scenes.is_empty() {
        for s in &scenes {
            replay_args.push("--scene".into());
            replay_args.push(s.clone());
        }
        true
    } else if full {
        replay_args.push("--all".into());
        true
    } else if !quick {
        // Default fast advisory sentinel scene
        replay_args.push("--scene".into());
        replay_args.push("diag-holepit-079bdc2-8675309-kindred-85640".into());
        true
    } else if plan.tier2_accelerated.iter().any(|c| c.contains("replay")) {
        replay_args.push("--scene".into());
        replay_args.push("diag-holepit-079bdc2-8675309-kindred-85640".into());
        true
    } else {
        false
    };

    let mut diff_json = serde_json::Value::Null;
    if ran_replay {
        let self_exe = env::current_exe().map_err(|e| e.to_string())?;
        let r = Command::new(&self_exe)
            .arg("replay")
            .args(&replay_args)
            .output();
        let ok = r.as_ref().map(|o| o.status.success()).unwrap_or(false);
        all_ok &= ok;
        checks.push(serde_json::json!({
            "name": if full { "replay:full-corpus" } else { "replay:focused" },
            "ok": ok,
            "command": format!("kindred replay {}", replay_args.join(" ")),
        }));
        if ok {
            if let Some(ref_p) = ref_report {
                let cand_p = out_dir.join("sim/report.json");
                if let Ok(d) = compare_reports(&ref_p, &cand_p) {
                    diff_json = serde_json::to_value(&d).unwrap_or(serde_json::Value::Null);
                }
            }
        }
    }

    let result = serde_json::json!({
        "schemaVersion": 1,
        "advisoryOnly": true,
        "ok": all_ok,
        "elapsedMs": t0.elapsed().as_millis(),
        "base": base,
        "feature": feature,
        "changedFiles": files.len(),
        "checks": checks,
        "comparison": diff_json,
        "selectionPlan": plan,
        "note": "Advisory local check only; required native GameTests and qualification gates remain authoritative.",
    });
    if as_json {
        println!(
            "{}",
            serde_json::to_string_pretty(&result).map_err(|e| e.to_string())?
        );
    } else {
        println!(
            "kindred check: {} ({} ms, {} changed file(s), advisory only)",
            if all_ok { "PASS" } else { "FAIL" },
            result["elapsedMs"],
            files.len()
        );
        for c in result["checks"].as_array().into_iter().flatten() {
            println!(
                "  [{}] {} — {}",
                if c["ok"].as_bool() == Some(true) {
                    "ok"
                } else {
                    "FAIL"
                },
                c["name"].as_str().unwrap_or(""),
                c["command"].as_str().unwrap_or("")
            );
        }
        if !diff_json.is_null() {
            if let Some(p) = diff_json.get("paired") {
                println!(
                    "  paired diff: cohort={} fixed={} introduced={} lost={} new_unavail={}",
                    p["matchedCohortSize"],
                    p["fixedFailures"].as_array().map(|a| a.len()).unwrap_or(0),
                    p["introducedFailures"]
                        .as_array()
                        .map(|a| a.len())
                        .unwrap_or(0),
                    p["lostCoverage"].as_array().map(|a| a.len()).unwrap_or(0),
                    p["newlyUnavailable"]
                        .as_array()
                        .map(|a| a.len())
                        .unwrap_or(0),
                );
            }
        }
        println!("  note: required native GameTests remain authoritative.");
    }
    if !all_ok {
        return Err("one or more advisory checks failed".into());
    }
    Ok(())
}

fn run_integrate(args: &[String]) -> Result<(), String> {
    let root = PathBuf::from(flag_val(args, "--root")?.unwrap_or_else(|| ".".into()));
    let scene = flag_val(args, "--scene")?
        .ok_or_else(|| "integrate requires --scene <id>".to_string())?;
    let out = PathBuf::from(
        flag_val(args, "--out")?.unwrap_or_else(|| "run/sim/integrate".into()),
    );
    let cache = default_cache(&root);
    let t_total = Instant::now();

    let t_import = Instant::now();
    let scenes_dir = out.join("scenes");
    if scenes_dir.exists() {
        fs::remove_dir_all(&scenes_dir).map_err(|e| e.to_string())?;
    }
    let manifest = run_import(&ImportOptions {
        root: root.clone(),
        out: Some(scenes_dir.clone()),
        cache: Some(cache.join("scenes")),
        baseline: None,
        scenes: vec![scene.clone()],
        seed: None,
        jobs: Some(1),
    })?;
    if manifest.loaded == 0 {
        return Err(format!("scene {scene} is not loadable"));
    }
    let import_ms = t_import.elapsed().as_millis();

    let t_javac = Instant::now();
    let (classes, javac_hit) = java_classes_cache(&root, &cache)?;
    let javac_ms = t_javac.elapsed().as_millis();

    let sim_out = out.join("sim");
    let trace_dir = out.join("traces");
    fs::create_dir_all(&sim_out).map_err(|e| e.to_string())?;
    if trace_dir.exists() {
        let _ = fs::remove_dir_all(&trace_dir);
    }
    fs::create_dir_all(&trace_dir).map_err(|e| e.to_string())?;
    let cp = format!(
        "{}:{}:{}",
        classes.display(),
        root.join("companion-core/src/main/resources").display(),
        root.join("companion-sim/src/main/resources").display()
    );
    let stream = args.iter().any(|a| a == "--stream");
    let scene_path = scenes_dir.join(format!("{scene}.scene"));
    let trace_path = trace_dir.join(format!("{scene}.trace"));
    let parsed_scene = parse_engine_scene(&scene_path)?;
    let mut scratch = WorldScratch::new(true)?;
    let cfg = scratch.load(&parsed_scene)?;
    let grid = scratch.take_grid();
    let t_java = Instant::now();
    let mut child = Command::new("java")
        .arg(format!("-Dkindred.sim.trace={}", trace_dir.display()))
        .args(["-Xmx1g", "-cp", &cp, "dev.kindred.sim.SimMain", "corpus"])
        .arg(&scenes_dir)
        .arg(&sim_out)
        .spawn()
        .map_err(|e| format!("invoke SimMain: {e}"))?;
    let mut streamed_actions = 0usize;
    if stream {
        let t_rust_init = Instant::now();
        let mut live = RustWorldEngine::new(grid.clone(), &cfg);
        let _ = t_rust_init.elapsed();
        let mut applied = 0usize;
        loop {
            if let Ok(text) = fs::read_to_string(&trace_path) {
                let complete = complete_trace_prefix(&text);
                if let Ok(parsed_live) = parse_trace_file(&complete) {
                    while applied < parsed_live.actions.len() {
                        live.apply(&parsed_live.actions[applied]);
                        applied += 1;
                    }
                }
            }
            match child.try_wait().map_err(|e| format!("wait SimMain: {e}"))? {
                Some(status) => {
                    if !status.success() {
                        return Err(format!("SimMain exited with status {status}"));
                    }
                    break;
                }
                None => std::thread::sleep(std::time::Duration::from_millis(5)),
            }
        }
        streamed_actions = applied;
    } else {
        let status = child
            .wait()
            .map_err(|e| format!("wait SimMain: {e}"))?;
        if !status.success() {
            return Err(format!("SimMain exited with status {status}"));
        }
    }
    let java_ms = t_java.elapsed().as_millis();

    let t_rust = Instant::now();
    let init_us = t_rust.elapsed().as_micros();
    let text = fs::read_to_string(&trace_path).map_err(|e| format!("read trace: {e}"))?;
    let parsed = parse_trace_file(&text)?;
    let java_sum = parsed
        .summary
        .clone()
        .ok_or_else(|| "trace missing end summary".to_string())?;
    let (rust, first_div) =
        run_trace_replay_on(
            &mut RustWorldEngine::new(grid, &cfg),
            &cfg,
            &parsed.actions,
            &parsed.states,
            init_us,
        );
    let rust_ms = t_rust.elapsed().as_millis();
    let cmp_ok = first_div.is_none()
        && rust.deaths == java_sum.deaths
        && rust.food == java_sum.food
        && (rust.health - java_sum.health).abs() < 1e-3;

    let summary = serde_json::json!({
        "schemaVersion": 1,
        "mode": "java_decisions_rust_world",
        "autonomousAi": false,
        "note": "Java PlayerDecisionLoop remains authoritative. Rust owns world/player physics and consumes the compact Java action protocol. This is not a standalone Rust AI replay.",
        "stream": stream,
        "streamedActions": streamed_actions,
        "scene": scene,
        "importMs": import_ms,
        "javacMs": javac_ms,
        "javacCacheHit": javac_hit,
        "javaDecisionMs": java_ms,
        "rustApplyMs": rust_ms,
        "rustInitUs": rust.init_us,
        "rustExecUs": rust.exec_us,
        "actions": rust.actions_executed,
        "mutations": rust.world_mutations,
        "strictMatch": cmp_ok,
        "firstDivergence": first_div,
        "java": java_sum,
        "rust": rust,
        "capabilitiesUsed": capabilities_for_mode("trace_replay"),
        "totalMs": t_total.elapsed().as_millis(),
        "inventoryItems": parsed_scene.items.len(),
        "mobsParsed": parsed_scene.mobs.len(),
    });
    println!(
        "{}",
        serde_json::to_string_pretty(&summary).map_err(|e| e.to_string())?
    );
    if !cmp_ok {
        return Err("integrate prototype diverged from Java".into());
    }
    Ok(())
}

fn splitmix64(mut x: u64) -> u64 {
    x = x.wrapping_add(0x9E3779B97F4A7C15);
    let mut z = x;
    z = (z ^ (z >> 30)).wrapping_mul(0xBF58476D1CE4E5B9);
    z = (z ^ (z >> 27)).wrapping_mul(0x94D049BB133111EB);
    z ^ (z >> 31)
}

fn run_screen(args: &[String]) -> Result<(), String> {
    let root = PathBuf::from(flag_val(args, "--root")?.unwrap_or_else(|| ".".into()));
    let out = PathBuf::from(flag_val(args, "--out")?.unwrap_or_else(|| "run/sim/screen".into()));
    let cache = default_cache(&root);
    let scenes = flag_vals(args, "--scene")?;
    let all = args.iter().any(|a| a == "--all");
    if scenes.is_empty() && !all {
        return Err("screen requires --all or --scene <id>".into());
    }
    let seeds = flag_val(args, "--seeds")?
        .map(|v| v.parse::<u64>().map_err(|e| format!("invalid --seeds: {e}")))
        .transpose()?
        .unwrap_or(1);
    if seeds == 0 {
        return Err("--seeds must be >= 1".into());
    }
    let jobs = flag_val(args, "--jobs")?
        .map(|v| {
            v.parse::<usize>()
                .map_err(|e| format!("invalid --jobs: {e}"))
        })
        .transpose()?;
    let as_json = args.iter().any(|a| a == "--json");
    let t0 = Instant::now();
    let scenes_dir = out.join("scenes");
    if scenes_dir.exists() {
        fs::remove_dir_all(&scenes_dir).map_err(|e| e.to_string())?;
    }
    let manifest = run_import(&ImportOptions {
        root: root.clone(),
        out: Some(scenes_dir.clone()),
        cache: Some(cache.join("scenes")),
        baseline: None,
        scenes,
        seed: None,
        jobs,
    })?;
    if manifest.loaded == 0 {
        return Err("0 loadable scenes for screening".into());
    }
    let scene_files = list_scene_files(&scenes_dir)?;
    let mut work = Vec::new();
    for sf in &scene_files {
        for seed in 0..seeds {
            work.push((sf.clone(), seed));
        }
    }
    let run_one = |item: &(PathBuf, u64)| -> Result<serde_json::Value, String> {
        let (sf, seed) = item;
        let parsed = parse_engine_scene(sf)?;
        let mut health = parsed.health;
        let mut food = parsed.food;
        let mut air = parsed.air;
        let mut mutation = serde_json::json!({"seed": seed, "kind": "original"});
        let r = splitmix64(*seed ^ 0xA5A5_5A5A_u64 ^ parsed.id.bytes().fold(0u64, |a, b| a.wrapping_mul(167).wrapping_add(b as u64)));
        if *seed > 0 {
            health = (parsed.health - ((r % 5) as f32)).clamp(1.0, 20.0);
            food = (parsed.food - ((r >> 8) % 4) as i32).clamp(0, 20);
            air = (parsed.air - ((r >> 16) % 40) as i32).clamp(0, 300);
            mutation = serde_json::json!({
                "seed": seed,
                "kind": "derived",
                "health": health,
                "food": food,
                "air": air,
            });
        }
        let ti = Instant::now();
        let mut scratch = WorldScratch::new(false)?;
        let mut cfg = scratch.load(&parsed)?;
        cfg.health = health;
        cfg.food = food;
        cfg.air = air;
        let grid = scratch.take_grid();
        if *seed > 0 {
            let offsets = [(1, 0), (-1, 0), (0, 1), (0, -1)];
            let (dx, dz) = offsets[((r >> 24) % 4) as usize];
            let nx = cfg.start_x + dx;
            let nz = cfg.start_z + dz;
            if standable(&grid, &cfg, nx, cfg.start_y, nz) {
                cfg.start_x = nx;
                cfg.start_z = nz;
                cfg.track_x += dx as f64;
                cfg.track_z += dz as f64;
                mutation["dx"] = serde_json::json!(dx);
                mutation["dz"] = serde_json::json!(dz);
            }
            let budget_delta = ((r >> 32) % 41) as i64;
            cfg.budget = (cfg.budget - budget_delta).max(20);
            mutation["budget"] = serde_json::json!(cfg.budget);
            mutate_inventory(&mut cfg, r, &mut mutation);
        }
        cfg.id = if *seed == 0 {
            parsed.id.clone()
        } else {
            format!("{}#seed{}", parsed.id, seed)
        };
        let init_us = ti.elapsed().as_micros();
        let res = kindred_sim::engine::run_closed_loop_env(grid.clone(), &cfg, init_us);
        let mut reduced = serde_json::Value::Null;
        if *seed > 0 && res.deaths > 0 {
            let mut reduced_cfg = cfg.clone();
            reduced_cfg.health = ((health + parsed.health) / 2.0).clamp(1.0, 20.0);
            reduced_cfg.food = (food + parsed.food) / 2;
            reduced_cfg.air = (air + parsed.air) / 2;
            reduced_cfg.items = parsed.items.clone();
            reduced_cfg.chest_tier = parsed.chest_tier;
            let reduced_res = kindred_sim::engine::run_closed_loop_env(grid, &reduced_cfg, init_us);
            reduced = serde_json::json!({
                "health": reduced_cfg.health,
                "food": reduced_cfg.food,
                "air": reduced_cfg.air,
                "items": reduced_cfg.items,
                "chestTier": reduced_cfg.chest_tier,
                "deaths": reduced_res.deaths,
            });
        }
        Ok(serde_json::json!({
            "id": cfg.id,
            "originScene": parsed.id,
            "seed": seed,
            "mutation": mutation,
            "deaths": res.deaths,
            "health": res.health,
            "food": res.food,
            "endTick": res.end_tick,
            "items": cfg.items,
            "chestTier": cfg.chest_tier,
            "reduced": reduced,
            "reproduce": format!("kindred screen --scene {} --seeds {}", parsed.id, seed + 1),
        }))
    };
    let mut rows: Vec<serde_json::Value> = if let Some(n) = jobs {
        let pool = rayon::ThreadPoolBuilder::new()
            .num_threads(n.max(1))
            .build()
            .map_err(|e| format!("build thread pool: {e}"))?;
        pool.install(|| work.par_iter().map(run_one).collect::<Result<Vec<_>, _>>())?
    } else {
        work.iter().map(run_one).collect::<Result<Vec<_>, _>>()?
    };
    rows.sort_by(|a, b| a["id"].as_str().cmp(&b["id"].as_str()));
    let deaths = rows.iter().filter(|r| r["deaths"].as_i64().unwrap_or(0) > 0).count();
    let summary = serde_json::json!({
        "schemaVersion": 1,
        "mode": "closed_loop_env",
        "autonomousAi": false,
        "note": "Deterministic environmental screening only. Derived seeds mutate health/food/air, a standable neighbour cell, a shorter budget, and parsed inventory (drop one edible item or the iron chestplate). Failure reduction retries a halfway mutation and restores original inventory. This is not autonomous AI validation and not native Minecraft evidence.",
        "scenes": scene_files.len(),
        "seeds": seeds,
        "cases": rows.len(),
        "envDeaths": deaths,
        "jobs": jobs,
        "elapsedMs": t0.elapsed().as_millis(),
        "casesPerSec": if t0.elapsed().as_secs_f64() > 0.0 { rows.len() as f64 / t0.elapsed().as_secs_f64() } else { 0.0 },
        "capabilitiesUsed": capabilities_for_mode("closed_loop_env"),
        "results": rows,
    });
    fs::create_dir_all(&out).map_err(|e| e.to_string())?;
    fs::write(out.join("screen.json"), serde_json::to_string_pretty(&summary).map_err(|e| e.to_string())?)
        .map_err(|e| e.to_string())?;
    if as_json {
        println!("{}", serde_json::to_string_pretty(&summary).map_err(|e| e.to_string())?);
    } else {
        println!(
            "kindred screen: {} cases ({} scenes x {} seeds), {} env deaths, {:.1} cases/s, {} ms. Environmental physics only.",
            summary["cases"], summary["scenes"], summary["seeds"], summary["envDeaths"],
            summary["casesPerSec"].as_f64().unwrap_or(0.0), summary["elapsedMs"]
        );
    }
    Ok(())
}

fn complete_trace_prefix(text: &str) -> String {
    if text.ends_with('\n') {
        text.to_string()
    } else if let Some((head, _)) = text.rsplit_once('\n') {
        format!("{head}\n")
    } else {
        String::new()
    }
}

fn mutate_inventory(cfg: &mut SimConfig, r: u64, mutation: &mut serde_json::Value) {
    match (r >> 40) % 3 {
        1 => {
            for name in ["cooked_meat", "bread", "raw_meat"] {
                if let Some((_, count)) = cfg.items.iter_mut().find(|(item, _)| item == name) {
                    if *count > 0 {
                        *count -= 1;
                        mutation["dropped"] = serde_json::json!(name);
                        break;
                    }
                }
            }
        }
        2 => {
            if let Some((_, count)) = cfg.items.iter_mut().find(|(item, _)| item == "iron_chestplate") {
                if *count > 0 {
                    *count = 0;
                    cfg.chest_tier = 0;
                    mutation["dropped"] = serde_json::json!("iron_chestplate");
                }
            }
        }
        _ => {}
    }
}

fn standable(grid: &VoxelGrid, cfg: &SimConfig, x: i32, y: i32, z: i32) -> bool {
    let lx = x - cfg.origin_x;
    let ly = y - cfg.origin_y;
    let lz = z - cfg.origin_z;
    if !grid.in_bounds(lx, ly, lz) || !grid.in_bounds(lx, ly + 1, lz) || !grid.in_bounds(lx, ly - 1, lz)
    {
        return false;
    }
    let feet = grid.get(lx, ly, lz);
    let head = grid.get(lx, ly + 1, lz);
    let below = grid.get(lx, ly - 1, lz);
    !feet.is_solid() && !head.is_solid() && below.is_full_cube()
}

fn run_capture_native(args: &[String]) -> Result<(), String> {
    let root = PathBuf::from(flag_val(args, "--root")?.unwrap_or_else(|| ".".into()));
    let out = PathBuf::from(
        flag_val(args, "--out")?.ok_or_else(|| "capture-native requires --out <dir>".to_string())?,
    );
    let scenes = flag_vals(args, "--scene")?;
    let all = args.iter().any(|a| a == "--all");
    if scenes.is_empty() && !all {
        return Err("capture-native requires --scene <id> or --all".into());
    }
    let gradle = root.join("gradlew");
    let mut cmd = Command::new("bash");
    cmd.arg(gradle).arg("--no-daemon").arg(":companion-server-adapter:runCorpus");
    cmd.current_dir(&root);
    cmd.env("KINDRED_NATIVE_TELEMETRY", &out);
    if !all {
        cmd.env("KINDRED_CORPUS_ONLY", scenes.join(","));
    }
    if args.iter().any(|a| a == "--dry-run") {
        println!(
            "KINDRED_NATIVE_TELEMETRY={} KINDRED_CORPUS_ONLY={} bash ./gradlew --no-daemon :companion-server-adapter:runCorpus",
            out.display(),
            if all { "<unset>".into() } else { scenes.join(",") }
        );
        return Ok(());
    }
    fs::create_dir_all(&out).map_err(|e| e.to_string())?;
    let status = cmd.status().map_err(|e| format!("capture-native failed to start: {e}"))?;
    let captured = load_native_dir(&out).unwrap_or_default();
    if captured.is_empty() {
        return Err(format!(
            "capture-native wrote no observed traces under {} (corpus status {status})",
            out.display()
        ));
    }
    println!(
        "kindred capture-native: wrote {} observed scene traces under {}",
        captured.len(),
        out.display()
    );
    if !status.success() {
        println!(
            "kindred capture-native: corpus scenes may fail their pass rule; capture still records the observed replay"
        );
    }
    Ok(())
}

fn run_divergence(args: &[String]) -> Result<(), String> {
    let native = PathBuf::from(
        flag_val(args, "--native")?.ok_or_else(|| "divergence requires --native <dir>".to_string())?,
    );
    let sim = PathBuf::from(
        flag_val(args, "--sim")?.ok_or_else(|| "divergence requires --sim <dir>".to_string())?,
    );
    let report = compare_dirs(&native, &sim)?;
    if args.iter().any(|a| a == "--json") {
        println!(
            "{}",
            serde_json::to_string_pretty(&report).map_err(|e| e.to_string())?
        );
    } else {
        println!(
            "kindred divergence: compared={} agreed={} diverged={} nativeMissing={} simMissing={}",
            report.compared, report.agreed, report.diverged, report.native_missing, report.sim_missing
        );
        for scene in &report.scenes {
            if let Some(div) = &scene.first_divergence {
                let fields: Vec<String> = div
                    .fields
                    .iter()
                    .map(|f| format!("{} native={} sim={}", f.field, f.native, f.sim))
                    .collect();
                println!(
                    "  {} t={} {}: {}",
                    scene.scene,
                    div.native_t,
                    div.evidence,
                    fields.join("; ")
                );
            } else if !scene.native_present {
                println!("  {}: native telemetry unavailable", scene.scene);
            }
        }
    }
    Ok(())
}

fn run_fidelity_report(args: &[String]) -> Result<(), String> {
    let native = PathBuf::from(
        flag_val(args, "--native")?
            .ok_or_else(|| "fidelity-report requires --native <dir>".to_string())?,
    );
    let sim = PathBuf::from(
        flag_val(args, "--sim")?.ok_or_else(|| "fidelity-report requires --sim <dir>".to_string())?,
    );
    let report = compare_dirs(&native, &sim)?;
    let text = serde_json::to_string_pretty(&report).map_err(|e| e.to_string())?;
    if let Some(path) = flag_val(args, "--out")? {
        fs::write(&path, text.as_bytes()).map_err(|e| e.to_string())?;
    }
    if args.iter().any(|a| a == "--json") || flag_val(args, "--out")?.is_none() {
        println!("{text}");
    } else {
        println!(
            "kindred fidelity-report: compared={} agreed={} diverged={} nativeMissing={}",
            report.compared, report.agreed, report.diverged, report.native_missing
        );
    }
    Ok(())
}

fn run_diagnose_deep(args: &[String]) -> Result<(), String> {
    flag_val(args, "--java-out")?.ok_or_else(|| "diagnose --deep requires --java-out <dir>".to_string())?;
    run_diagnose(args)?;
    let native = flag_val(args, "--native")?;
    let sim = flag_val(args, "--sim")?;
    match (native, sim) {
        (Some(native), Some(sim)) => {
            let report = compare_dirs(Path::new(&native), Path::new(&sim))?;
            println!(
                "kindred diagnose --deep: observed native traces compared; inferred causes stay labeled separately"
            );
            for scene in report.scenes {
                if let Some(div) = scene.first_divergence {
                    println!(
                        "  observed {} first divergence t={} fields={}",
                        scene.scene,
                        div.native_t,
                        div.fields
                            .iter()
                            .map(|f| f.field.clone())
                            .collect::<Vec<_>>()
                            .join(",")
                    );
                } else if !scene.native_present {
                    println!(
                        "  inferred-unavailable {}: no newly captured native telemetry",
                        scene.scene
                    );
                }
            }
            Ok(())
        }
        _ => {
            println!(
                "kindred diagnose --deep: native telemetry not supplied. Recapture with kindred capture-native; historical baselines have no tick traces."
            );
            Ok(())
        }
    }
}

fn run_diagnose(args: &[String]) -> Result<(), String> {
    let root = PathBuf::from(flag_val(args, "--root")?.unwrap_or_else(|| ".".into()));
    let java_out = PathBuf::from(
        flag_val(args, "--java-out")?.ok_or_else(|| "diagnose requires --java-out <dir>".to_string())?,
    );
    let report = load_report(&java_out.join("report.json"))?;
    let corpus = root.join("companion-server-adapter/src/corpus/resources/data/kindred_corpus/gametest/corpus");
    let mut buckets: BTreeMap<String, Vec<serde_json::Value>> = BTreeMap::new();
    for (id, scene) in &report.scenes {
        if scene.game != "pass" || scene.survival_pass {
            continue;
        }
        let meta_path = corpus.join(format!("{id}.json"));
        let meta: serde_json::Value = serde_json::from_slice(
            &fs::read(&meta_path).map_err(|e| format!("read {}: {e}", meta_path.display()))?,
        )
        .map_err(|e| format!("parse {}: {e}", meta_path.display()))?;
        let log = fs::read_to_string(java_out.join(id).join("latest.log")).unwrap_or_default();
        let last_death = log
            .lines()
            .rev()
            .find(|ln| ln.contains(" died at "))
            .unwrap_or("")
            .to_string();
        let capture_cause = meta.get("cause").and_then(|v| v.as_str()).unwrap_or("");
        let difficulty = meta.get("difficulty").and_then(|v| v.as_str()).unwrap_or("");
        let bucket = if scene.kind == "spell" && capture_cause.contains("no progress") {
            "spell_native_stuck_sim_died"
        } else if last_death.contains("Drowned") {
            "drowned_aquatic_combat"
        } else if last_death.contains("drowned") {
            "drowning_escape_or_air"
        } else if last_death.contains("Zombie") {
            "zombie_combat"
        } else if last_death.contains("Skeleton") {
            "skeleton_combat"
        } else if last_death.contains("Spider") {
            "spider_combat"
        } else {
            "other"
        };
        buckets.entry(bucket.to_string()).or_default().push(serde_json::json!({
            "id": id,
            "kind": scene.kind,
            "difficulty": difficulty,
            "captureCause": capture_cause,
            "simDeath": last_death,
            "startHealth": meta.get("health"),
            "startAir": meta.get("air"),
        }));
    }
    let summary = serde_json::json!({
        "schemaVersion": 1,
        "note": "False fails versus historical native baseline. captureCause is the original capture death, not the native replay outcome. Combat math is not changed by this report.",
        "falseFails": buckets.values().map(|v| v.len()).sum::<usize>(),
        "buckets": buckets.iter().map(|(k, v)| (k.clone(), v.len())).collect::<BTreeMap<_, _>>(),
        "scenes": buckets,
    });
    if args.iter().any(|a| a == "--json") {
        println!("{}", serde_json::to_string_pretty(&summary).map_err(|e| e.to_string())?);
    } else {
        println!(
            "kindred diagnose: {} survival false fails",
            summary["falseFails"]
        );
        if let Some(map) = summary["buckets"].as_object() {
            for (k, v) in map {
                println!("  {k}: {v}");
            }
        }
    }
    Ok(())
}

fn dispatch() -> Result<(), String> {
    let args: Vec<String> = env::args().skip(1).collect();
    if args.is_empty() || matches!(args[0].as_str(), "-h" | "--help" | "help") {
        usage();
        return Ok(());
    }
    match args[0].as_str() {
        "capabilities" => {
            let matrix = capability_matrix();
            if args.iter().any(|a| a == "--json") {
                println!(
                    "{}",
                    serde_json::to_string_pretty(&matrix).map_err(|e| e.to_string())?
                );
            } else {
                println!("kindred capabilities (closed_loop_env is environmental physics, not autonomous AI)");
                for c in matrix {
                    println!("  {:<28} {:<22} {}", c.id, format!("{:?}", c.level), c.notes);
                }
            }
        }
        "integrate" => run_integrate(&args[1..])?,
        "screen" => run_screen(&args[1..])?,
        "diagnose" => {
            if args.iter().any(|a| a == "--deep") {
                run_diagnose_deep(&args[1..])?;
            } else {
                run_diagnose(&args[1..])?;
            }
        }
        "capture-native" => run_capture_native(&args[1..])?,
        "divergence" => run_divergence(&args[1..])?,
        "fidelity-report" => run_fidelity_report(&args[1..])?,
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
            if args.iter().any(|a| a == "--traces") {
                run_divergence(&args[1..])?;
            } else {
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
        }
        "benchmark" => run_benchmark(&args[1..])?,
        "select" => run_select(&args[1..])?,
        "check" => run_check(&args[1..])?,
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
