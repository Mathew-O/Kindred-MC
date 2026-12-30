# Rust Acceleration — Handoff

Branch: `feat/rust-acceleration` (draft PR [#1272](https://github.com/Mathew-O/Kindred-MC/pull/1272), base `origin/main` `89f1fa47`).
Last updated: 2026-12-30 by Antigravity.

## Current state & completed commits

- `ca85d6fe` — **Phase 0:** Fixed nested `baseline.json["scenes"]` parsing, strict validation, zero-denominator reporting (`unavailable`), and `report.json`.
- `402ae45e` — **Phases 1–4 foundation:** Standalone optional Rust workspace `tools/rust/` (`kindred-sim`, `kindred-replay`, `kindred-cli`), SHA-256 scene + `javac` caches, zero-regex SNBT scanner, 3D DDA sight sweep, `compare`, `benchmark`, advisory `select`.
- `40e976ca` — **Exact `kind` & `ReplayVerdict`:** Removed guessed `"stuck"` classifier; preserved exact corpus JSON `kind` (`death`/`spell`/`respawn`), `pass_rule`, `baseline_rule_version` (`9dfe82cf` → `pre_f27a21_f27a22`). Added `ReplayVerdict.java` mirroring `ReplayGameTests.Out` + `ReplayVerdictCheck.java` (**35/35 passed**).
- `c88e9f9b` — **+7 blocks (`254 → 330` scenes):** Added `MAGMA`, `BAMBOO`, `CHAIN`, `DRIPSTONE`, `NETHERRACK`, `FENCE`, `BASALT` with `solidShape()` vs `cube()` and `MAGMA` hot-floor damage.
- `8258d11b` + `93d0e2c3` — **Slice 3 JVM opts & validation:** Cached `Side.ARRAY` (`Side.values` JFR `94 → 0`), added zero-boxing `LongObjMap` for `Sight.known`/`refused` (`TreeNode` `66 → 0`), trimmed hot allocations, added deterministic tie-breaking in `Sight.best()` and `Sight.evictFarthest()`, and added permanent `LongObjMapCheck.java` (**63,387 checks / 50,000 differential ops vs `HashMap`, 100% match**).
- `6efcec31` — **Real Rust simulation engine, paired compare, hardened caches & `kindred check`:**
  - `tools/rust/crates/kindred-sim/src/engine.rs`: persistent `RustWorldEngine` + `OutTracker` + `parse_trace`/`parse_trace_summary` + `run_trace_replay` (`TraceReplay`) + `run_closed_loop_env` (`ClosedLoopEnv`, standalone gravity/drowning/lava/magma/burning/hunger, NO AI planner or mob AI claimed).
  - Optional zero-overhead `-Dkindred.sim.trace=<dir>` emitter in `SimWorld.onSet`, `SimRun`, and `SimCorpus` (plus `schemaVersion: 3` per-scene `scenes` map in `report.json`).
  - Paired scene-level `compare_reports` distinguishing `fixedFailures`, `introducedFailures`, `unchanged`, `newlySupported`, `lostCoverage`, `newlyUnavailable`, `changedBaselineLabels`, `changedSemantics`, `incompatibleBaseline`, and matched-cohort agreement delta.
  - Hardened caches: scene cache hashes `SCENE_FORMAT_VERSION` + full `baseline.json` bytes + JSON + SNBT with PID-scoped atomic writes; `javac` cache hashes Java sources + resources + `java -version` with PID-scoped atomic staging directory rename.
  - CLI: `kindred replay --backend java|rust|differential` (no silent fallback) and `kindred check [--quick|--changed|--full] [--feature <id>] [--scene <id>] [--base origin/main] [--ref <report.json>] [--json]`.
- `37cd3c5d` — **64-bit palette & +5 blocks (`330 → 358` scenes):** Widened `SimWorld.palette` from `int[]` to `long[]` (**32/64 bits used**; 32 spare bits). Added `COBWEB` (`harms=true`, `solidShape=false`, `Sight.Kind.COBWEB`), `MELON`, `BLACKSTONE`, `QUARTZ_ORE`, and `ICE` (translucent full cube). `SCENE_FORMAT_VERSION = 4`.

## Working commands

```sh
python3 -m unittest discover -s tools/sim -v
cargo test --manifest-path tools/rust/Cargo.toml
cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings
cargo build --manifest-path tools/rust/Cargo.toml --release

tools/rust/target/release/kindred replay --all --backend rust --out /tmp/rust_out
tools/rust/target/release/kindred replay --all --backend differential --out /tmp/diff_out
tools/rust/target/release/kindred replay --all --backend java --out /tmp/java_out
tools/rust/target/release/kindred compare /tmp/base/sim/report.json /tmp/cand/sim/report.json
tools/rust/target/release/kindred check --quick
tools/rust/target/release/kindred check --scene diag-holepit-079bdc2-8675309-kindred-85640 --json
```

## Current verification & measurements

Hardware: 4 vCPU Intel Xeon Platinum 8581C @ 2.10 GHz, 15 GiB RAM, Rust `1.100.0` release, OpenJDK 21.

- **Tests:** `tools/sim` **3/3**, Rust **14/14** (`8` `kindred-replay` incl. 498-entry parity at **358 loaded / 140 skipped**, `6` `kindred-sim`), Clippy clean, pure Java checks: `LongObjMapCheck` **63,387 checks**, `ReplayVerdictCheck` **35/35**, `BlockCheck32` **32/64 palette bits**.
- **Corpus coverage progression (of 498 inputs; 417 have ground captures, 78 no ground, 3 fixtures):**
  - `254` → `330` (+76) → **`358 / 417` (85.9%)**; unsupported-block skips `163 → 87 → 59` (−63.8%).
  - 358-scene manifest: `pass=214, fail=48, intermittent=94, unknown=2`; `death=243, respawn=3, spell=112`; `droppedItemsTotal=1,097`.
  - 358-scene Java replay (`report.json` `schemaVersion: 3`, baseline `pre_f27a21_f27a22`): kind-aware verdict **`112/207` (54.1%, `fp=10`, `ff=85`, `unavailable=55`)**; survival-only `200` pass / `158` fail.
  - Paired compare `330 → 358`: `matchedCohortSize=191`, `agree 102 → 102 (delta=0.0)`, **`fixed=0, introduced=0, lost=0, newlyUnavailable=0`**, `newlySupported=28` (**+0 false passes**).
- **Pure Rust `--backend rust` (`closed_loop_env`, ZERO Java):**
  - 330 scenes (cold import): **`632 ms` total**, `~7 µs/scene` exec, `~17 KB` tight `VoxelGrid`.
  - 358 scenes (warm cache): **`345 ms` total**, **`1,018 µs` (`1.02 ms`) exec** across all 358 scenes, **`291 ms` init**, `43` env deaths.
- **Differential `--backend differential` (`trace_replay`, 330 scenes, `174,847` actions, `7,858` incremental block mutations):**
  - **`323 / 330` (97.9%) exact match** on `deaths`, `verdict`, `air`, `burning`, `endTick`, `outTicks`, `outNoStep`, `maxDist`.
  - **`rustExecUs = 2,529 µs` (`2.53 ms` total!)**, `rustInitUs = 421,957 µs` (allocating full `128×192×128` grid 330× — next easy speedup is reusing one dirty-cleared grid).
  - Real discrepancy caught by Rust: **`SimRun.die()` does NOT reset `air = 300` or `burning = 0` on respawn** (explains 2 of 7 mismatches; 5 of 7 are `endTick` multiples of 40/5; `41` scenes diverged on `food` because eating isn't traced yet).
- **JVM vs Rust sight sweep (`diag-holepit`, `r=12`):** JVM `36.0 µs`, Rust `31–33 µs` idle / `41 µs` loaded, 18 KB `DirectByteBuffer` copy **`39.2 µs` alone** (per-tick JNI world copy loses to JVM; keep world resident in Rust).
- **330-scene `SimMain corpus` (Slice 3 quiet, n=3):** `7,944.5 → 7,651.9 ms` med (−3.7%), JFR samples `1,182 → 1,039` (−12.1%).
- **CI audit (`build.yml` run `52836222439`):** `234.1` runner-min (wall max `37.1 min`, `gametests (1..6)` `32.0–37.1 min`, `junit` `21.5 min` using `clean build`, `support` `2.0 min`, setup+cache `0.2 min`; `99.2%` is `Run native GameTests`).

## Exact next engineering tasks

1. **Pool/dirty-clear the `128×192×128` grid** in `differential` mode (`rustInitUs` `422 ms` → ~`15 ms`), trace `eat` ops in `SimRun`, and decide whether `SimRun.die()` should reset `air`/`burning` (native Minecraft resets both on respawn).
2. **Close the combat/drowning false-fail gap** (`SimRun.java`): Slice-1 62 false fails = Zombie `18`, drowning `13`, Skeleton `13`, Spider `8`, fall `3`, Creeper `3`, lava `2`, starvation `2` (**67.7% mob combat**). Compare matched native logs before changing combat math; address `witch` (4 scenes, 2 of 6 `death` false passes).
3. **Expand remaining 59 block skips** (top: `nether_gold_ore` 11, `big_dripleaf_stem` 4, `spawner` 4, `white_bed` 4, `nether_bricks` 4, `big_dripleaf` 3) — 32 palette bits are still free.
4. **Opt-in CI checks:** run `tools/sim` (`test_corpus_scenes.py`) and `tools/rust` (`cargo test` when `tools/rust/**` changes) without touching required qualification gates; evaluate removing `clean` from `junit` `clean build`.
5. **Phase 7 screening:** build multi-seed deterministic mutations on top of the `345 ms` 358-scene `RustWorldEngine`.
