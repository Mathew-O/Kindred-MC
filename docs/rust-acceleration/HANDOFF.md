# Rust Acceleration — Handoff

Branch: `feat/rust-acceleration` (draft PR [#1272](https://github.com/Mathew-O/Kindred-MC/pull/1272), base `origin/main` `89f1fa47`).
Last updated: 2026-12-30.

## Current state & completed commits

Prior Antigravity work through `71c63f50` remains intact. New commits on this branch:

- `914cc787` — Trace v2: eat ops, per-step `st` checkpoints, chest-tier changes, final move/state flush. Strict differential comparison now includes food, saturation, exhaustion, health, and position. Rust matches current Java `die()` semantics (air/burning/exhaustion are **not** reset).
- `d5acd73f` — Reusable dirty-cleared world buffers, versioned `.escene` binary sidecars, parallel closed-loop replay.
- `3da94196` — Capability matrix, `kindred integrate`, `kindred screen`, coverage expansion `358 → 371`, and `kindred check` empty-selection refusal.
- `a72228ac` — This handoff and README update.

## Working commands

```sh
python3 -m unittest discover -s tools/sim -v
cargo test --manifest-path tools/rust/Cargo.toml
cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings
cargo build --manifest-path tools/rust/Cargo.toml --release

BIN=tools/rust/target/release/kindred
"$BIN" corpus validate --jobs 4
"$BIN" replay --all --backend java --out /tmp/java_out --jobs 4
"$BIN" replay --all --backend rust --out /tmp/rust_out --jobs 4
"$BIN" replay --all --backend differential --out /tmp/diff_out --jobs 4
"$BIN" integrate --scene diag-holepit-079bdc2-8675309-kindred-85640
"$BIN" screen --all --seeds 27 --jobs 4
"$BIN" capabilities --json
"$BIN" check --quick
"$BIN" benchmark --iterations 5 --jobs 4
```

Java boundary checks:

```sh
javac -d /tmp/kindred-checks companion-core/src/main/java/dev/kindred/core/route/{Cell,Side,LongObjMap}.java companion-core/src/test/java/dev/kindred/core/route/LongObjMapCheck.java
java -cp /tmp/kindred-checks dev.kindred.core.route.LongObjMapCheck
javac -d /tmp/kindred-checks companion-sim/src/main/java/dev/kindred/sim/ReplayVerdict.java companion-sim/src/test/java/dev/kindred/sim/ReplayVerdictCheck.java
java -cp /tmp/kindred-checks dev.kindred.sim.ReplayVerdictCheck
```

## Verified measurements

Hardware: 4 vCPU Intel Xeon, ~15 GiB RAM, rustc 1.83.0, OpenJDK 21.0.13, Python 3.12.3. Corpus baseline `9dfe82cf` / `pre_f27a21_f27a22`.

These measurement classes are **not** equivalent:

| Class | Result |
|---|---|
| Historical native agreement (Java sim vs baseline) | kind-aware **112/207**, fp=10, ff=85, unavailable=55; survival-only 155/262, fp=22, ff=85 |
| Java simulator vs native | unchanged by this session's tracing/coverage work on the previously comparable cohort |
| Rust trace replay vs Java | **371/371 strict** on deaths, verdict, health, food, sat, exh, air, burning, endTick, played, outTicks, outNoStep, maxDist, x/y/z |
| Standalone Rust `closed_loop_env` | 371 scenes, 43 env deaths; **not** autonomous AI |
| Closed-loop Java decisions + Rust world | `kindred integrate` matched Java on the holepit scene |
| Native Minecraft qualification | not re-run; still authoritative |

Performance (warm cache, jobs=4 unless noted):

- Differential init **~471 ms → 86 ms** for the supported cohort; 371-scene strict replay wall **9.4 s** (Java sim still ~9 s).
- Rust `closed_loop_env` warm wall median **125 ms** (5 runs; first run after cache-format bump was 688 ms).
- `kindred screen --all --seeds 27` = **10,017** environmental cases in **559 ms** (~17.9k cases/s). Jobs=1 and jobs=4 reproduced the same 100-seed holepit results.
- Init alternatives measured on 358 scenes: full-world alloc ~35–45 ms; parse dominated (~370 ms) until `.escene` sidecars; parsed+scratch apply ~28 ms.

Coverage: **498** inputs, **417** ground captures, **78** no ground, **3** staged fixtures. Supported **371/417**. Unsupported-block skips **46**. Remaining leaders: `big_dripleaf_stem`, `spawner`, `white_bed`, `big_dripleaf`, `cactus`, `chest`. Palette still 32/64. `SCENE_FORMAT_VERSION = 8`.

False-fail causes on the current Java replay (survival): zombie 25, drowning 19, skeleton 18, spider 8, fall 8, creeper 4, starvation 2, lava/fire 1. Combat math was **not** changed.

## Known divergences & unsupported capabilities

- Java `SimRun.die()` still does not reset air, burning, or exhaustion. Native Minecraft does. Rust matches the Java simulator, not native respawn.
- Rust closed-loop has no mob AI, no planner, no crafting, no tool wear.
- `kindred integrate` keeps Java decisions authoritative and feeds the compact trace protocol into a resident Rust world. It is not a JNI per-tick world copy.
- Dropped items rose from 1,097 to 1,187 as more scenes loaded. Inventory is parsed; closed-loop does not consume it.

## Architectural decisions

- Differential correctness tracks the current Java simulator. Fidelity fixes that change `die()` or combat need a separate documented commit and a new Java agreement measurement.
- World reuse uses dirty-cell clearing, not a full 3.1M-cell fill. Fill cost matched allocation.
- Binary `.escene` sidecars are a derived cache, versioned independently (`ENGINE_SCENE_CACHE_VERSION = 2`).
- Screening mutations currently vary health/food/air only and record origin scene + seed.

## Next highest-value tasks

1. Investigate drowning/zombie/skeleton false fails against native logs before any combat change.
2. Add remaining supportable blocks only with faithful collision/hazard semantics (`cactus`, beds, dripleaf, chests, spawners). Do not coerce hazards to harmless terrain.
3. Extend screening mutations to position/timing/inventory while preserving validity; add failure reduction.
4. Stream Java actions into Rust during the decision loop instead of after the full trace is written.
5. Optional lightweight CI for `tools/rust/**` only; do not weaken native GameTests.
