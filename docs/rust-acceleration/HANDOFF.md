# Rust Acceleration — Handoff

Branch: `feat/rust-acceleration` (branched from `origin/main` at `89f1fa47`).
Last updated: 2026-12-30 by Antigravity.

## Current state & last completed phase

- **Phase 0 (Complete, committed `ca85d6fe`):**
  - Fixed `tools/sim/corpus_scenes.py` reading `baseline.get(sid)` at root instead of `baseline["scenes"]` (which previously turned all 254 scenes into `unknown`). Added strict schema validation, `--baseline`, `--scene`, `kind` classification (`death`/`stuck`/`other`), and `manifest.json` output.
  - Fixed `companion-sim/src/main/java/dev/kindred/sim/SimCorpus.java` zero-denominator reporting (`unavailable` instead of `0.0%`), added error/dropped-item accounting, `byKind` breakdown, `falsePasses` list, and machine-readable `report.json`.
  - Added regression tests in `tools/sim/test_corpus_scenes.py` (3/3 passing).
- **Phases 1, 2, 3 (vertical slice), and 4 (selector) (Complete in `tools/rust/`):**
  - Created standalone stable Rust workspace `tools/rust/` (`Cargo.toml` + `Cargo.lock`) with 3 real crates (`kindred-sim`, `kindred-replay`, `kindred-cli`). Zero Java build coupling.
  - Verified exact parity against Python converter across all **498** corpus inputs (254 loaded, 244 skipped, 160 pass, 34 fail, 60 intermittent, 183 death, 71 stuck, 742 dropped items, baseline `9dfe82cf`).
  - Implemented SHA-256 content-addressed caching for both scene preparation and direct `javac` compilation of `companion-core` + `companion-sim`.
  - Implemented `kindred-sim` voxel grid, collision/hazard predicates, allocation-free 3D DDA `line_of_sight`, M-06k-style `sight_sweep_count`, and `GeometryDiagnostics`.
  - Implemented `kindred select` advisory Tier 1 / Tier 2 / Tier 3 change-aware selector.

## Working commands

```sh
# Phase 0 Python tests
python3 -m unittest discover -s tools/sim -v

# Rust workspace tests, lint, release build
cargo test --manifest-path tools/rust/Cargo.toml
cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings
cargo build --manifest-path tools/rust/Cargo.toml --release

# CLI workflows
tools/rust/target/release/kindred inspect diag-holepit-079bdc2-8675309-kindred-85640
tools/rust/target/release/kindred replay --scene diag-holepit-079bdc2-8675309-kindred-85640
tools/rust/target/release/kindred replay --all --out run/sim/corpus
tools/rust/target/release/kindred benchmark --iterations 5 --jobs 4
tools/rust/target/release/kindred select --base origin/main
```

## Current test status

- `python3 -m unittest discover -s tools/sim -v`: **3/3 passed**.
- `cargo test --manifest-path tools/rust/Cargo.toml`: **10/10 passed** (including `real_repo_corpus_parity_matches_python_baseline` over all 498 repo entries).
- `cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings`: **0 warnings/errors**.
- Direct `jdk.compiler` compile + `SimMain corpus` (254 scenes): **0 errored, 115/194 (59.3%) agree** against historical `9dfe82cf` (`byKind`: `stuck` 39/55 with **11 false pass / 5 false fail**; `death` 76/139 with **6 false pass / 57 false fail**).

## Measured benchmarks

Hardware: 4 vCPU `INTEL(R) XEON(R) PLATINUM 8581C CPU @ 2.10GHz`, 15 GiB RAM, Rust `1.100.0` release (`lto = "thin"`), OpenJDK 21.

| Workload | Baseline | Rust 1T | Rust 4T | Rust + warm cache | Notes |
| --- | ---: | ---: | ---: | ---: | --- |
| Corpus import (498 → 254 scenes) | `6,911–9,212 ms` (Python, n=1 each) | `957 ms` med (n=3: 935–984) | `244 ms` med (n=5: 232–325) | `68 ms` med (n=5: 66–138) | ~28× cold / ~102–135× warm vs Python |
| Single-scene replay (`diag-holepit`) | cold convert + javac + sim | — | `5,023 ms` cold (`4,686 ms` javac) | **`354 ms` warm** (`1 ms` import, `4 ms` javac, `347 ms` sim) | Well under 60 s target |
| Full 254-scene replay | Python convert + javac + `6,985–7,304 ms` sim | — | `7,764 ms` (warm javac, cold scenes) | `8,115 ms` (`95 ms` import, `7 ms` javac, `8,011 ms` sim) | **98.7% is now Java sim** |
| Sight sweep kernel (`r=12`, 172 visible) | not yet measured in JVM | `33 µs/sweep` (n=50) | `31 µs/sweep` (n=50) | — | `diag-holepit` `33×17×33` grid |

Historical CI references (not re-run): full CI `52630354648` ~39m50s (longest GameTest shard 38m45s, JUnit 24m26s); `e40c22` `52355177573` ~70m37s (longest seed 68m09s, score 44s).

## Key findings & architectural decisions

1. **Java stays authoritative** for AI behavior, Minecraft integration, GameTests, and qualification. `kindred replay` invokes the real compiled Java classes (zero policy divergence).
2. **Stuck-scene pass-rule mismatch causes 11/17 (64.7%) of historical false passes.** `SimCorpus` marks a scene passed whenever `deaths == 0`, even though `stuck` scenes (`diag-holepit`, `diag-factions303`, and 9 `e40a20`/`e40a23` scenes) pass in Minecraft only if the player escapes (`moved > 8` or `y += 3`) or gains goal progress within 3,600 ticks.
3. **Top unsupported corpus blocks (out of 163 unsupported-block skips):** `magma_block` (29), `bamboo` (26), `chain` (19), `pointed_dripstone` (15), `netherrack` (14), `oak_fence` (11), `basalt` (7).
4. **Remaining 6 `death` false passes:** 4 zombie melee, 1 skeleton ranged, 1 witch magic (`witch` is not mapped in `corpus_scenes.py` or `SimWorld`).
5. **742 inventory items are dropped** across 254 scenes due to simulator vocabulary gaps — likely contributing to the 57 `death` false fails.
6. **Staged fixtures** lack replay fields (`player`, `origin`, `at`), so `kindred-replay` checks `"fixture"` on `serde_json::Value` before strict deserialization.

## Exact next engineering task (for Cursor / Claude Code)

1. **Phase 3 fidelity (highest leverage on false passes):** In `SimCorpus.java`, evaluate actual `stuck` escape criteria (`moved > 8 blocks || feetY - startY >= 3`) alongside survival (keep legacy `deathOnlyPassed` reported separately so comparisons stay honest), and rerun `kindred replay --all` + `kindred compare`.
2. **Phase 3 block coverage (do NOT map hazards to safe blocks):** Add proper hazard/collision semantics for `magma_block` (29 skips, hot-floor damage), `bamboo` (26), `chain` (19), and `netherrack` (14) in both `corpus_scenes.py`/`kindred-replay` and `SimWorld` — unlocking ~88 more corpus scenes.
3. **Phase 5 CI optimization:** Measure `build.yml` shard durations (`gametests (1..6)`), add optional Cargo check caching only when `tools/rust/**` changes, and wire `kindred select` as an advisory developer helper.
4. **Phase 6 live profiling:** Re-profile current `WorldKnowledge` sight sweep in Java (per M-06k) against `kindred-sim::VoxelGrid::sight_sweep_count` including boundary/copy cost before considering any JNI integration.

## Known limitations & blockers

- Local Gradle wrapper hit Maven Central `HTTP 429` in this VM; direct `jdk.compiler` invocation works cleanly for `companion-core` + `companion-sim` with zero external downloads.
- Rust `kindred-sim` currently models static voxel geometry, collision, hazards, and DDA sight sweeps; it does not yet simulate mob AI, combat, or tick-by-tick physics.
- Historical baseline `9dfe82cf` predates current `main` (`89f1fa47`); disagreements are investigation leads, not proof of regression without matched native replay.
- `run/rust-cache/` is gitignored and stays local per worktree.

## Relevant files

- `tools/sim/corpus_scenes.py`, `tools/sim/test_corpus_scenes.py`
- `companion-sim/src/main/java/dev/kindred/sim/SimCorpus.java`
- `tools/rust/Cargo.toml`, `tools/rust/Cargo.lock`, `tools/rust/README.md`
- `tools/rust/crates/kindred-sim/src/lib.rs`
- `tools/rust/crates/kindred-replay/src/lib.rs`, `tools/rust/crates/kindred-replay/src/select.rs`
- `tools/rust/crates/kindred-cli/src/main.rs`
- `docs/rust-acceleration/HANDOFF.md`

## Remaining acceptance criteria

- Stuck-scene pass-rule parity & reduced `death` false passes (Phase 3).
- Expanded block support (`magma_block`, `bamboo`, `chain`, `netherrack`) with held-out validation (Phase 3).
- CI shard/cache timing breakdown and opt-in workflow optimizations (Phase 5).
- Current JVM vs Rust sight-sweep profile including serialization/copy cost (Phase 6).
- Multi-seed large-scale scenario screening with predictive accuracy vs native outcomes (Phase 7).
