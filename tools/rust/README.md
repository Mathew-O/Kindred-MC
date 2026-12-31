# Kindred-MC Rust acceleration tooling (`tools/rust`)

Optional stable Rust workspace for corpus ingestion, caching, replay orchestration, persistent-world Rust execution (`closed_loop_env` and `trace_replay` differential verification), paired report comparison, geometry diagnostics, benchmarking, and advisory developer checks. Not required to build or run the Fabric Minecraft mod.

## Crates

- `kindred-sim` — flat `VoxelGrid`, 50-block `SimWorld` vocabulary (64-bit palette; includes hazards and partial shapes such as `CACTUS`, `FIRE`, `SOUL_FIRE`, `SOUL_SAND`, `BED`, `DRIPLEAF`, `STAIR`, `SLAB`), allocation-free 3D DDA sight sweep, `GeometryDiagnostics`, and `engine::RustWorldEngine` (`OutTracker`, `parse_trace`, `run_trace_replay`, `run_closed_loop_env`).
- `kindred-replay` — zero-regex streaming SNBT scanner with exact `tools/sim/corpus_scenes.py` parity (`SCENE_FORMAT_VERSION = 12`), strict `baseline.json` validation, full-baseline SHA-256 atomic scene cache, versioned `.escene` sidecars, reusable `WorldScratch` buffers, bounded parallel import (`rayon`), paired scene-level `compare_reports` (`schemaVersion: 3`), `load_scene_for_engine`, and advisory `select_checks`.
- `kindred-cli` — `kindred` binary with `--backend java|rust|differential`, atomic source+resource+JVM-version `javac` cache, `kindred check`, `kindred capabilities`, `kindred integrate`, and `kindred screen`.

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
"$BIN" replay --scene diag-holepit-079bdc2-8675309-kindred-85640 --backend java
"$BIN" replay --all --backend rust --out run/sim/rust
"$BIN" replay --all --backend differential --out run/sim/diff
"$BIN" compare baseline-report.json candidate-report.json
"$BIN" benchmark --iterations 5 --jobs 4
"$BIN" select --base origin/main
"$BIN" check --quick
"$BIN" check --scene diag-holepit-079bdc2-8675309-kindred-85640 --ref baseline-report.json --json
"$BIN" capabilities --json
"$BIN" integrate --scene diag-holepit-079bdc2-8675309-kindred-85640
"$BIN" integrate --scene diag-holepit-079bdc2-8675309-kindred-85640 --stream
"$BIN" screen --all --seeds 27 --jobs 4
"$BIN" diagnose --java-out /tmp/java_out
"$BIN" capture-native --scene diag-holepit-079bdc2-8675309-kindred-85640 --out /tmp/native-telemetry
"$BIN" divergence --native /tmp/native-telemetry --sim /tmp/sim-diff/traces
"$BIN" fidelity-report --native /tmp/native-telemetry --sim /tmp/sim-diff/traces
```

## Boundaries

- Java remains authoritative for Minecraft integration, AI behavior, native GameTests, and qualification.
- `--backend rust` executes standalone `closed_loop_env` physics and parsed-item eating only (no AI planner or mob AI claimed) and never silently falls back to Java.
- `--backend differential` replays real Java action/mutation/external-damage traces inside `RustWorldEngine` to verify physics/environment equivalence.
- `kindred integrate` keeps Java decisions authoritative and applies the compact action protocol to a resident Rust world. `--stream` applies complete trace lines while Java is still writing them.
- `kindred screen` runs deterministic environmental variations, including inventory drops, only; it is not autonomous AI validation.
- `kindred diagnose` classifies survival false fails from a Java replay directory. Capture `cause` is the original scene death, not the native replay outcome.
- `kindred capture-native` reruns corpus scenes with opt-in `KINDRED_NATIVE_TELEMETRY`. Historical captures are not rewritten into tick traces.
- `kindred compare --traces`, `kindred divergence`, and `kindred fidelity-report` align Java sim `st` checkpoints to newly observed native telemetry at the same relative tick. Position uses displacement from each trace start. Remaining fire ticks are compared when both traces are burning. Missing native files stay unavailable.
- `kindred compare <baseline> <candidate>` still compares two report JSONs.
- `kindred check` and `kindred select` are advisory only. An empty or failed change selection is an error, not a pass.
