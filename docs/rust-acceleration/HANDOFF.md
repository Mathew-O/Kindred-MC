# Rust Acceleration — Handoff

Branch: `feat/rust-acceleration` (draft PR [#1272](https://github.com/Mathew-O/Kindred-MC/pull/1272), base `origin/main` `89f1fa47`).
Last updated: 2026-12-30.

## Current state & completed commits

Prior Antigravity work through `71c63f50` remains intact. New commits on this branch:

- `914cc787` — Trace v2: eat ops, per-step `st` checkpoints, chest-tier changes, final move/state flush. Strict differential comparison now includes food, saturation, exhaustion, health, and position. Rust matches current Java `die()` semantics (air/burning/exhaustion are **not** reset).
- `d5acd73f` — Reusable dirty-cleared world buffers, versioned `.escene` binary sidecars, parallel closed-loop replay.
- `3da94196` — Capability matrix, `kindred integrate`, `kindred screen`, coverage expansion `358 → 371`, and `kindred check` empty-selection refusal.
- `a72228ac` — Handoff and README update for the 371-scene cohort.
- This change — Easy-difficulty combat, coverage `371 → 381`, screening mutations, streaming integrate, diagnose, and optional Rust CI.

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
"$BIN" integrate --scene diag-holepit-079bdc2-8675309-kindred-85640 --stream
"$BIN" screen --all --seeds 27 --jobs 4
"$BIN" diagnose --java-out /tmp/java_out/sim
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
./gradlew :companion-sim:test
```

## Verified measurements

Hardware: 4 vCPU Intel Xeon, ~15 GiB RAM, rustc 1.83.0, OpenJDK 21.0.13, Python 3.12.3. Corpus baseline `9dfe82cf` / `pre_f27a21_f27a22`.

These measurement classes are **not** equivalent:

| Class | Result |
|---|---|
| Historical native agreement (Java sim vs baseline) | kind-aware **121/208**, fp=10, ff=77, unavailable=55; survival-only **164/263**, fp=22, ff=77 |
| Java simulator vs native, previous 371-scene cohort | Easy combat fixed **8** survival false fails and introduced **0**; false-pass lists unchanged |
| Rust trace replay vs Java | **381/381 strict** on deaths, verdict, health, food, sat, exh, air, burning, endTick, played, outTicks, outNoStep, maxDist, x/y/z |
| Standalone Rust `closed_loop_env` | 381 scenes, 46 env deaths; **not** autonomous AI |
| Closed-loop Java decisions + Rust world | `kindred integrate --stream` applied **747/747** actions while Java ran and matched strictly |
| Native Minecraft qualification | not re-run; still authoritative |

Performance (warm cache, jobs=4 unless noted):

- Differential: 381 scenes, Java+trace **9.8 s**, Rust replay wall **379 ms**, init **96 ms**, exec **213 ms**.
- Rust `closed_loop_env` warm wall **104 ms**.
- `kindred screen --all --seeds 27` = **10,287** environmental cases in **625 ms** (~16.4k cases/s).
- Streaming integrate holepit: Java **377 ms**, Rust apply **1 ms**, 747 streamed actions.

Coverage: **498** inputs, **417** ground captures, **78** no ground, **3** staged fixtures. Supported **381/417**. Unsupported-block skips **36**. Remaining leaders: `big_dripleaf_stem`, `spawner`, `white_bed`, `big_dripleaf`, `cactus`, `chest`. Palette still 32/64. `SCENE_FORMAT_VERSION = 9`.

False-fail causes on the current Java replay (survival): zombie 22, drowning 18, skeleton 13, fall 9, spider 7, creeper 4, starvation 3, other 1.

## Combat fidelity evidence

All 381 loaded corpus scenes record `difficulty: easy`. Vanilla Java 1.21.1 Easy values:

- Zombie melee **2.5** (simulator previously used Normal **3**)
- Skeleton arrows **2–4** (already matched Easy)
- Skeleton fire rate **3 s / 60 ticks** (simulator previously used **40 ticks**, the Hard interval)
- Spider melee **2** (already matched Easy)

Generated non-corpus worlds keep the previous combat numbers unless a scene sets difficulty. Capture `cause` in scene JSON is the original death that created the scene, not the native replay outcome. Death-scene baseline `pass` means the native replay stayed alive.

Drowning math was **not** changed. Representative drowning false fails start underwater with depleted air and die in place while the decision loop tries to climb or fight. That is an escape/pathing gap, not a breath-rate bug.

## Known divergences & unsupported capabilities

- Java `SimRun.die()` still does not reset air, burning, or exhaustion. Native Minecraft does. Rust matches the Java simulator, not native respawn.
- Rust closed-loop has no mob AI, no planner, no crafting, no tool wear.
- `kindred integrate` keeps Java decisions authoritative and feeds the compact trace protocol into a resident Rust world. `--stream` applies complete trace lines while Java is still writing them.
- Dropped items rose from 1,187 to 1,258 as more scenes loaded. Inventory is parsed; closed-loop does not consume it, so screening does not mutate inventory.
- Cactus, beds, dripleaf, chests, spawners, stairs, soul sand, fire, and amethyst buds stay unsupported until they have faithful collision/hazard types.

## Architectural decisions

- Differential correctness tracks the current Java simulator. Fidelity fixes that change `die()` or combat need a separate documented commit and a new Java agreement measurement.
- World reuse uses dirty-cell clearing, not a full 3.1M-cell fill. Fill cost matched allocation.
- Binary `.escene` sidecars are a derived cache, versioned independently (`ENGINE_SCENE_CACHE_VERSION = 2`).
- Screening mutations vary health/food/air, a standable neighbour cell, and a shorter budget. Failure reduction retries a halfway mutation and records the result without rewriting the original derived case.
- Optional `.github/workflows/rust-tools.yml` runs Python/Rust unit tests and Clippy on tool PRs. Native GameTests remain in `build.yml`.

## Next highest-value tasks

1. Add faithful block types for remaining hazards and partial shapes (`cactus`, beds, dripleaf, chests, spawners, stairs, soul sand, fire). Do not coerce them to harmless terrain.
2. Investigate drowning escape and remaining Easy combat false fails against native replay logs. Do not change `die()` without a paired Java/Rust commit.
3. Inventory-aware screening once closed-loop consumes parsed items.
4. Native Minecraft qualification remains the release gate; this tooling does not replace it.
