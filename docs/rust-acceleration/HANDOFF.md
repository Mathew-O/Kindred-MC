# Rust Acceleration — Handoff

Branch: `feat/rust-acceleration` (PR [#1272](https://github.com/Mathew-O/Kindred-MC/pull/1272), base `origin/main` `82f3f99d` after merging current main).
Last updated: 2026-12-30.

## Current state & completed commits

Prior Antigravity work through `71c63f50` remains intact. New commits on this branch:

- `914cc787` — Trace v2: eat ops, per-step `st` checkpoints, chest-tier changes, final move/state flush. Strict differential comparison now includes food, saturation, exhaustion, health, and position. Rust matches current Java `die()` semantics (air/burning/exhaustion are **not** reset).
- `d5acd73f` — Reusable dirty-cleared world buffers, versioned `.escene` binary sidecars, parallel closed-loop replay.
- `3da94196` — Capability matrix, `kindred integrate`, `kindred screen`, coverage expansion `358 → 371`, and `kindred check` empty-selection refusal.
- `a72228ac` — Handoff and README update for the 371-scene cohort.
- `6125d891` — Easy-difficulty combat, coverage `371 → 381`, screening mutations, streaming integrate, diagnose, and optional Rust CI.
- `801b1bd0` — faithful `CACTUS`, `SPAWNER`, and `CHEST` blocks; coverage `381 → 391`.
- `9faa80fa` — remaining faithful scene blocks; coverage `391 → 417`.
- `039db9e1` — recorded 417-scene coverage and measured replay results.
- `a2236aea` — recorded the reverted drowning swim-up trial.
- `3e73303b` — closed-loop screening eats parsed food and can drop one edible item or the iron chestplate.
- `a93547ce` — recorded `3e73303b` CI and the independent remeasure.
- `f40b6e39` — recorded `a93547ce` CI. Required checks on that head later passed, including all 6 GameTest shards and required `build` (run `52885041343`).
- `6ca7c211` — merged current `origin/main` `82f3f99d` so the PR is up to date. That merge brought dashboard/research/CODEOWNERS changes only; it did not change Rust, sim, or native GameTest code.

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
| Historical native agreement (Java sim vs baseline) | kind-aware **132/225**, fp=11, ff=82, unavailable=59; survival-only **178/284**, fp=24, ff=82 |
| Java simulator vs native, previous 391-scene cohort | New 26 scenes added 12 survival agreements, 2 false passes, 2 false fails; previous comparable set unchanged |
| Rust trace replay vs Java | **417/417 strict** on deaths, verdict, health, food, sat, exh, air, burning, endTick, played, outTicks, outNoStep, maxDist, x/y/z |
| Standalone Rust `closed_loop_env` | 417 scenes, 48 env deaths; **not** autonomous AI |
| Closed-loop Java decisions + Rust world | `kindred integrate --stream` applied **747/747** actions while Java ran and matched strictly |
| Native Minecraft qualification | CI on `3e73303b` passed all 6 GameTest shards, junit, support, rust-tools, dashboard, changes, and required `build` (run `52874486014`). Docs-only head `a93547ce` then passed the same required set, including required `build` (run `52879828420`, job `163721796639`). Docs-only head `f40b6e39` also passed the same required set, including required `build` (run `52885041343`, completed 2026-12-31T02:57:27Z / 9:57 PM ET). Local GameTests were not re-run. Native remains authoritative. |

Performance (warm cache, jobs=4 unless noted):

- Differential: 417 scenes, Java+trace **11.1 s**, Rust replay wall **416 ms**. Independent remeasure on `3e73303b`: Java+trace **10770 ms**, Rust replay wall **415 ms**, **417/417 strict**.
- Rust `closed_loop_env` warm wall **165 ms**, 48 env deaths. Independent remeasure: **97 ms**, 48 env deaths. Report both as measured variance. 23 scenes ended with cooked-meat saturation 12.8 after closed-loop eating.
- `kindred screen --all --seeds 27` = **11,259** environmental cases in **735 ms** (~15.3k cases/s), 1,425 env deaths, 2,913 inventory drops. Independent remeasure: **776 ms**, 1,425 env deaths.
- Streaming integrate holepit: Java **384 ms**, Rust apply **1 ms**, 747 streamed actions.
- Benchmark, 5 iterations, jobs=4: cold import median **509 ms**, warm cached import median **235 ms**, sight sweep **120 µs**.

Coverage: **498** inputs, **417** ground captures, **78** no ground, **3** staged fixtures. Supported **417/417**. Unsupported-block skips **0**. Palette 50/64. `SCENE_FORMAT_VERSION = 12`. `ENGINE_SCENE_CACHE_VERSION = 5`.

Fire and soul fire have no collision, are replaceable, and deal in-block contact damage every half second (1 and 2). Soul sand, beds, dripleaf, sculk sensors/shriekers, stairs, trapdoors, and slabs have collision and are standable, but they are not full support cubes. Cocoa, amethyst buds/clusters, doors, candles, and pots have collision and are not standable floors. Ladders are occupy-able like torches; climb speed is not modeled. Soul sand movement slow is not modeled. Buttons map to air. Copper grates map to ice as see-through full cubes. Trial spawners map to `SPAWNER`. Barrels map to `TABLE`.

Cactus remains a hazard with contact damage every half second, including neighbour cells. Spawner is a full cube with hardness 5. Chest has collision but is not a full support cube.

## Combat fidelity evidence

Loaded corpus scenes record `difficulty: easy`. Vanilla Java 1.21.1 Easy values:

- Zombie melee **2.5** (simulator previously used Normal **3**)
- Skeleton arrows **2–4** (already matched Easy)
- Skeleton fire rate **3 s / 60 ticks** (simulator previously used **40 ticks**, the Hard interval)
- Spider melee **2** (already matched Easy)

Generated non-corpus worlds keep the previous combat numbers unless a scene sets difficulty. Capture `cause` in scene JSON is the original death that created the scene, not the native replay outcome. Death-scene baseline `pass` means the native replay stayed alive.

Drowning math was **not** changed. Representative drowning false fails start underwater with depleted air and die in place while the decision loop tries to climb or fight. That is an escape/pathing gap, not a breath-rate bug.

A trial swim-up when air fell below 150 cleared 16 survival false fails and introduced 4 survival false passes, including `factions-110-d5057a4-110-kindred-254029`, whose native baseline is a drowning death. That reflex is stronger than native replay on those scenes, so it was reverted. Breath math and `die()` stay unchanged.

A later census showed why a physics swim-up still cannot ship. Native-fail drowning `factions-110-d5057a4-110-kindred-254029` starts with feet and head in water, air 130, and open air two cells above the feet. Native-pass drowning false fail `diag-holepit-079bdc2-606-echo-73334` starts with the same water column and open air two cells above. Start geometry does not separate native escape from native drowning. Native `PortalRunCampaign.surface()` is an AI choice during campaign play, not a simulator physics rule.

Diagnose buckets on the 417-scene Java replay: drowning 14, zombie 24, skeleton 13, spider 8, spell stuck 6, other 17.

Newly loaded comparable false fails:

- `e40a15-dbf4e5c-404-kindred-36022` died to a zombie at 3 HP; native baseline stayed alive.
- `e40a13-fe2ba3b-404-echo-73717` fell repeatedly after respawn; native baseline stayed alive.

## Known divergences & unsupported capabilities

- Java `SimRun.die()` still does not reset air, burning, or exhaustion. Native Minecraft does. Rust matches the Java simulator, not native respawn.
- Rust closed-loop has no mob AI, no planner, no crafting, no tool wear.
- `kindred integrate` keeps Java decisions authoritative and feeds the compact trace protocol into a resident Rust world. `--stream` applies complete trace lines while Java is still writing them.
- Dropped items rose from 1,300 to 1,436 as the last 26 scenes loaded. Closed-loop now eats parsed bread, cooked meat, and raw meat with the 32-tick animation and `SurvivalPolicy.worthEating`. Screening can drop one edible item or the iron chestplate. Closed-loop still does not craft, fight, or path.
- Partial-block collision is cell-level, not voxel-mesh. Stair bottom-half stepping, soul-sand slow, dripleaf tilt, and ladder climbing are not modeled.

## Architectural decisions

- Differential correctness tracks the current Java simulator. Fidelity fixes that change `die()` or combat need a separate documented commit and a new Java agreement measurement.
- World reuse uses dirty-cell clearing, not a full 3.1M-cell fill. Fill cost matched allocation.
- Binary `.escene` sidecars are a derived cache, versioned independently (`ENGINE_SCENE_CACHE_VERSION = 5`).
- Screening mutations vary health/food/air, a standable neighbour cell, a shorter budget, and parsed inventory. Failure reduction retries a halfway mutation, restores original inventory, and records the result without rewriting the original derived case.
- Optional `.github/workflows/rust-tools.yml` runs Python/Rust unit tests and Clippy on tool PRs. Native GameTests remain in `build.yml`.

## Next highest-value tasks

1. Drowning false fails remain an escape/pathing gap. Do not add a physics swim-up unless a later native trace shows a rule that separates the overlapping start geometries. Do not change `die()` without a paired Java/Rust commit.
2. Closed-loop still has no walking, combat, or crafting. Those stay in Java.
3. Native Minecraft qualification remains the release gate. CI GameTests passed on `3e73303b`, docs head `a93547ce`, and docs head `f40b6e39`; this tooling does not replace them. Merge of #1272 was refused while the PR was behind `main` `82f3f99d` because branch protection requires the head to be up to date. Recent merges on this repository, including #1270, #1271, #1273, #1274, and #1275, landed with 0 GitHub reviews. `.github/CODEOWNERS` names `@Mathew-O` for all paths. Wait for required checks on the post-merge head before merging.
