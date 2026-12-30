# Kindred-MC Rust acceleration tooling (`tools/rust`)

Optional stable Rust workspace for high-throughput corpus ingestion, caching, replay orchestration, geometry diagnostics, benchmarking, and advisory change-aware test selection. Not required to build or run the Fabric Minecraft mod.

## Crates

- `kindred-sim` — flat `VoxelGrid`, 27-block `SimWorld` vocabulary (including real `MAGMA`, `BAMBOO`, `CHAIN`, `DRIPSTONE`, `NETHERRACK`, `FENCE`, `BASALT`; unknown hazards never coerced to safe blocks), allocation-free 3D DDA `line_of_sight`, M-06k-style `sight_sweep_count`, and `GeometryDiagnostics`.
- `kindred-replay` — zero-regex streaming SNBT scanner with exact `tools/sim/corpus_scenes.py` parity (`SCENE_FORMAT_VERSION = 3`, preserves exact `kind`/`pass_rule`/`baseline_rule_version`), strict `baseline.json` validation (`scenes` map), SHA-256 content-addressed scene cache, bounded parallel import (`rayon`), `compare_reports` (survival-only + optional `verdictMetrics` deltas), and advisory `select_checks`.
- `kindred-cli` — `kindred` binary orchestrating cached scene import + cached `javac` compilation + real Java `SimMain corpus` (zero AI policy divergence).

## Build and test

```sh
cargo test --manifest-path tools/rust/Cargo.toml
cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings
cargo build --manifest-path tools/rust/Cargo.toml --release
```

## Commands

```sh
BIN=tools/rust/target/release/kindred
"$BIN" inspect diag-holepit-079bdc2-8675309-kindred-85640
"$BIN" corpus validate --jobs 4
"$BIN" corpus import --out run/sim/scenes --cache run/rust-cache/scenes --jobs 4
"$BIN" replay --scene diag-holepit-079bdc2-8675309-kindred-85640
"$BIN" replay --all --out run/sim/corpus
"$BIN" compare baseline-report.json candidate-report.json
"$BIN" benchmark --iterations 5 --jobs 4
"$BIN" select --base origin/main
```

## Boundaries

- Java remains authoritative for Minecraft integration, AI behavior, native GameTests, and qualification.
- `kindred replay` compiles and invokes the real `companion-core` + `companion-sim` Java classes; it caches compiled bytecode by SHA-256 of all `.java` sources under `companion-core` and `companion-sim`.
- `kindred select` is advisory only and broadens coverage on ambiguous or cross-cutting diffs.
