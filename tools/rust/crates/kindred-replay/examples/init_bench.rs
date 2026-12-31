use kindred_replay::{load_scene_for_engine, parse_engine_scene, WorldScratch};
use kindred_sim::{Block, VoxelGrid};
use std::fs;
use std::path::PathBuf;
use std::time::Instant;

fn median(mut xs: Vec<f64>) -> (f64, f64, f64) {
    xs.sort_by(|a, b| a.partial_cmp(b).unwrap());
    let n = xs.len();
    let med = xs[n / 2];
    let p10 = xs[n / 10];
    let p90 = xs[(n * 9) / 10];
    (med, p10, p90)
}

fn main() {
    let dir = PathBuf::from(
        std::env::args()
            .nth(1)
            .unwrap_or_else(|| "/tmp/kindred-diff3/scenes".into()),
    );
    let mut files: Vec<PathBuf> = fs::read_dir(&dir)
        .unwrap()
        .filter_map(|e| e.ok().map(|x| x.path()))
        .filter(|p| p.extension().and_then(|e| e.to_str()) == Some("scene"))
        .collect();
    files.sort();
    println!("scenes {}", files.len());

    let mut alloc = Vec::new();
    for _ in 0..7 {
        let t0 = Instant::now();
        for _ in &files {
            let mut g = VoxelGrid::new(128, 192, 128).unwrap();
            for gz in 0..128 {
                for gx in 0..128 {
                    g.set(gx, 0, gz, Block::Bedrock);
                }
            }
            std::hint::black_box(g.get(0, 0, 0));
        }
        alloc.push(t0.elapsed().as_secs_f64() * 1000.0);
    }
    let (m, a, b) = median(alloc);
    println!("alloc_full_world_ms median={m:.2} p10={a:.2} p90={b:.2}");

    let mut reuse = Vec::new();
    let mut g = VoxelGrid::new(128, 192, 128).unwrap();
    for _ in 0..7 {
        let t0 = Instant::now();
        for _ in &files {
            g.fill(Block::Air);
            for gz in 0..128 {
                for gx in 0..128 {
                    g.set(gx, 0, gz, Block::Bedrock);
                }
            }
            std::hint::black_box(g.get(0, 0, 0));
        }
        reuse.push(t0.elapsed().as_secs_f64() * 1000.0);
    }
    let (m, a, b) = median(reuse);
    println!("reuse_fill_air_ms median={m:.2} p10={a:.2} p90={b:.2}");

    let mut load_full = Vec::new();
    for i in 0..7 {
        let t0 = Instant::now();
        for sf in &files {
            let (grid, _, _) = load_scene_for_engine(sf, true).unwrap();
            std::hint::black_box(grid.get(0, 0, 0));
        }
        let ms = t0.elapsed().as_secs_f64() * 1000.0;
        load_full.push(ms);
        if i == 0 {
            println!("load_full_cold_ms {ms:.2}");
        }
    }
    let (m, a, b) = median(load_full);
    println!("load_full_ms median={m:.2} p10={a:.2} p90={b:.2}");

    let mut load_compact = Vec::new();
    for i in 0..7 {
        let t0 = Instant::now();
        for sf in &files {
            let (grid, _, _) = load_scene_for_engine(sf, false).unwrap();
            std::hint::black_box(grid.get(0, 0, 0));
        }
        let ms = t0.elapsed().as_secs_f64() * 1000.0;
        load_compact.push(ms);
        if i == 0 {
            println!("load_compact_cold_ms {ms:.2}");
        }
    }
    let (m, a, b) = median(load_compact);
    println!("load_compact_ms median={m:.2} p10={a:.2} p90={b:.2}");

    let texts: Vec<String> = files.iter().map(|p| fs::read_to_string(p).unwrap()).collect();
    let mut parse_only = Vec::new();
    for _ in 0..7 {
        let t0 = Instant::now();
        let mut n = 0usize;
        for t in &texts {
            for line in t.lines() {
                if let Some(rest) = line.strip_prefix("block ") {
                    n += rest.len();
                }
            }
        }
        std::hint::black_box(n);
        parse_only.push(t0.elapsed().as_secs_f64() * 1000.0);
    }
    let (m, a, b) = median(parse_only);
    println!("scan_block_lines_ms median={m:.2} p10={a:.2} p90={b:.2}");

    let mut dirty = Vec::new();
    let mut g = VoxelGrid::new(128, 192, 128).unwrap();
    let mut occupied: Vec<(i32, i32, i32)> = Vec::new();
    for gz in 0..128 {
        for gx in 0..128 {
            g.set(gx, 0, gz, Block::Bedrock);
            occupied.push((gx, 0, gz));
        }
    }
    for _ in 0..7 {
        let t0 = Instant::now();
        for _ in &files {
            for &(x, y, z) in &occupied {
                g.set(x, y, z, Block::Air);
            }
            occupied.clear();
            for gz in 0..128 {
                for gx in 0..128 {
                    g.set(gx, 0, gz, Block::Bedrock);
                    occupied.push((gx, 0, gz));
                }
            }
            std::hint::black_box(g.get(0, 0, 0));
        }
        dirty.push(t0.elapsed().as_secs_f64() * 1000.0);
    }
    let (m, a, b) = median(dirty);
    println!("dirty_reset_bedrock_only_ms median={m:.2} p10={a:.2} p90={b:.2}");

    let parsed: Vec<_> = files.iter().map(|p| parse_engine_scene(p).unwrap()).collect();
    let mut scratch_full = Vec::new();
    for i in 0..7 {
        let mut scratch = WorldScratch::new(true).unwrap();
        let t0 = Instant::now();
        for scene in &parsed {
            let cfg = scratch.load(scene).unwrap();
            std::hint::black_box(cfg.start_x);
        }
        let ms = t0.elapsed().as_secs_f64() * 1000.0;
        scratch_full.push(ms);
        if i == 0 {
            println!("scratch_full_parsed_cold_ms {ms:.2}");
        }
    }
    let (m, a, b) = median(scratch_full);
    println!("scratch_full_parsed_ms median={m:.2} p10={a:.2} p90={b:.2}");

    let mut parse_ms = Vec::new();
    for _ in 0..7 {
        let t0 = Instant::now();
        for sf in &files {
            std::hint::black_box(parse_engine_scene(sf).unwrap().blocks.len());
        }
        parse_ms.push(t0.elapsed().as_secs_f64() * 1000.0);
    }
    let (m, a, b) = median(parse_ms);
    println!("parse_engine_scene_ms median={m:.2} p10={a:.2} p90={b:.2}");
}
