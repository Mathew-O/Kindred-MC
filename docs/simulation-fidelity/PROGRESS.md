# Native simulation fidelity — progress

Branch: `feat/native-simulation-fidelity`
HEAD: `e2e2b8d1` fp12 differential comparison (this commit applies paired Java+Rust `SimRun.die()` respawn reset).
Base: pending merge of Rust foundation PR [#1272](https://github.com/Mathew-O/Kindred-MC/pull/1272). This branch currently sits on foundation head `a93547ce`. Foundation later moved to `a3b87c329` after merging current `main`. After #1272 lands, this branch will be rebased onto updated `main`.
Last updated: 2026-12-31.

## Architecture

Native Minecraft remains the release authority. Java simulation and optional Rust tools are advisory.

Phase 1 adds:

- Versioned native telemetry schema `kindred.native.telemetry` v1, JSON Lines.
- Opt-in capture during corpus/replay GameTests via `KINDRED_NATIVE_TELEMETRY=<dir>` or `-Dkindred.native.telemetry=<dir>`.
- Disabled capture is a shared no-op session. Enabled capture buffers samples in memory and writes once at scene end.
- Coordinates are scene-local (`coords: scene-local`). Duplicate `t` samples are skipped.
- End-record `alive` is body survival from the last tick sample. Replay pass/fail stays in `verdict`. `runtime.stop()` can despawn the body before the write.
- Alignment of Java sim `st` checkpoints (every 5 ticks) to native samples at the same relative tick.
- Position comparison uses displacement from each trace's first sample (`cellDelta`), because Java sim traces add `CORNER=48` and a scene Y origin.
- CLI: `capture-native`, `compare --traces`, `divergence`, `diagnose --deep`, `fidelity-report`. Existing `kindred compare <baseline> <candidate>` is unchanged.

Historical corpus JSON files still contain start state only. They are not upgraded into tick traces. Missing native telemetry is reported as unavailable.

Observed field deltas are labeled `observed`. Causes beyond the first aligned delta stay inferred until a later measurement. Capture header `captureCause` is the original scene death, not the recapture outcome.

## Verified baselines (foundation, not this branch)

From PR #1272 / `3e73303b`, independent remeasure:

- Corpus: 498 inputs, 417 loaded, 81 skipped (78 no_ground, 3 staged_fixture), 0 unsupported blocks.
- Differential: 417/417 strict. Java+trace 10770 ms, Rust replay wall 415 ms.
- Java vs historical native: survival 178/284, fp=24, ff=82; kind-aware 132/225, fp=11, ff=82, unavailable=59.
- Diagnose 82 survival false fails: zombie 24, drowning 14, skeleton 13, spider 8, spell stuck 6, other 17.
- CI on `3e73303b`: six GameTest shards, junit, support, rust-tools, and required `build` passed.

## Completed changes

- `NativeTelemetry` in the GameTest source set, hooked from `ReplayGameTests.play()`.
- Rust `kindred_sim::fidelity` parser, aligner, and report.
- CLI commands listed above.
- Unit tests for parse, unobserved-header refusal, air/cell divergence, missing-native unavailability, ignoring native ticks between sim checkpoints, and remaining fire ticks when both traces are burning.
- Comparison reports remaining fire ticks (`fire`) when both traces are burning and the remaining counts differ. Native `fire` of `0` or `-20` is treated as not burning.

## Experiments

Targeted native recapture of two drowning scenes, then Java differential replay with traces:

```sh
kindred capture-native --scene factions-110-d5057a4-110-kindred-254029 --scene diag-holepit-079bdc2-606-echo-73334 --out /tmp/native-telemetry
kindred replay --scene factions-110-d5057a4-110-kindred-254029 --scene diag-holepit-079bdc2-606-echo-73334 --backend differential --out /tmp/sim-diff
kindred divergence --native /tmp/native-telemetry --sim /tmp/sim-diff/traces
```

Java differential: 2/2 strict vs Java. Survival vs this recapture: 1/2 agree.

A second targeted recapture covered two historical zombie-bucket scenes:

```sh
kindred capture-native --scene e40a15-dbf4e5c-404-kindred-36022 --scene diag-holepit-079bdc2-8675309-sol-16249 --out /tmp/native-telemetry-zombie
kindred replay --scene e40a15-dbf4e5c-404-kindred-36022 --scene diag-holepit-079bdc2-8675309-sol-16249 --backend differential --out /tmp/sim-diff-zombie
kindred divergence --native /tmp/native-telemetry-zombie --sim /tmp/sim-diff-zombie/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. Recapture outcomes differed from the stored baseline on both scenes.

A third targeted recapture covered two historical skeleton-bucket scenes:

```sh
kindred capture-native --scene e40a13-fe2ba3b-606-echo-70238 --scene e40a16-922f4fd-202-kindred-136005 --out /tmp/native-telemetry-skeleton
kindred replay --scene e40a13-fe2ba3b-606-echo-70238 --scene e40a16-922f4fd-202-kindred-136005 --backend differential --out /tmp/sim-diff-skeleton
kindred divergence --native /tmp/native-telemetry-skeleton --sim /tmp/sim-diff-skeleton/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

A fourth targeted recapture covered two historical spell-stuck scenes. An earlier write recorded `alive` from the pass/fail verdict and, after `runtime.stop()`, from a despawned body. Those files were discarded. The traces below are the recapture after `alive` was taken from the last tick sample.

```sh
kindred capture-native --scene diag-factions303-079bdc2-303-echo-27140 --scene diag-factions303-079bdc2-303-sol-106640 --out /tmp/native-telemetry-spell
kindred replay --scene diag-factions303-079bdc2-303-echo-27140 --scene diag-factions303-079bdc2-303-sol-106640 --backend differential --out /tmp/sim-diff-spell
kindred divergence --native /tmp/native-telemetry-spell --sim /tmp/sim-diff-spell/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

## Reverts

The drowning swim-up remains reverted. This branch does not reintroduce it.

## Measurements

Newly observed native recapture, 2026-12-30. These traces were not present in the historical corpus JSON.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `diag-holepit-079bdc2-606-echo-73334` | death / drowned | pass, alive, air recovered from -5 to 300 | fail, drowned at relative tick 295, cell stayed 64,12,64 |
| `factions-110-d5057a4-110-kindred-254029` | death / drowned | fail, `Rce1c59f_1 was slain by Drowned` at t=699, air 300 | fail, drowned at relative tick 210, cell stayed 64,61,64 |

Aligned comparison at sim checkpoints:

- Both scenes first diverge at native t=5 on `cellDelta`: native `0 -1 0`, sim `0 0 0`. Air still agreed at that checkpoint (holepit -10, factions 125).
- Holepit native swam up: t=15 air -5 and y 8.71; t=20 air 15. Sim stayed at the start cell and kept losing air.
- Factions native also recovered air (t=60 air 300). Observed hurt events: t=88 health 5.17 delta 2.5, t=108 health 2.67 delta 2.5, t=137 health 0.17 delta 2.5, t=699 health 0. First native health drop was t=88 with air 300. Sim never left the start cell and drowned at relative tick 210 with air 0.
- `kindred diagnose --deep` on this two-scene Java out reported 1 survival false fail (`drowning_escape_or_air`) and the two observed t=5 `cellDelta` divergences.

The t=5 sink, air recovery, hurt deltas, and death messages are observed. Calling the holepit survival mismatch a drowning-escape/pathing gap, or treating the factions 2.5 hits as a specific mob class beyond the death message, stays inferred.

An earlier comparison that used absolute cells, or that compared every native tick against the last sim checkpoint, reported false t=0/`cell` and t=1/`air` deltas. Those were alignment bugs.

Zombie-bucket recapture, newly observed:

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a15-dbf4e5c-404-kindred-36022` | native baseline stayed alive; sim died to zombie at 3 HP | fail, slain by Zombie at t=777 | fail, slain by Zombie; first sim `hurt 2.5` before relative tick 10 |
| `diag-holepit-079bdc2-8675309-sol-16249` | death / shot by Skeleton | pass, alive, health 11.50 after hurts at t=102 (delta 2.5) and t=159 (delta 3.0) | fail, slain by Zombie; first sim `hurt 2.5` before relative tick 15 |

Aligned comparison:

- `e40a15-...`: first divergence at t=10, health native 3.000 vs sim 0.500, and `cellDelta` native `0 1 0` vs sim `0 0 0`. Native stayed at 3 HP until t=487 (delta 2.5). Sim respawned to 20 HP by relative tick 65.
- `diag-holepit-...-sol-16249`: first divergence at t=5 on `cellDelta` native `0 0 0` vs sim `0 -1 0`. Native y stayed 8.00 at t=5 after falling from 8.25. Health first diverged at t=15: native 17.000 vs sim 14.500. Native first hurt was t=102. Sim respawned to 20 HP by relative tick 145.

These recaptures show that a stored native baseline and a new native replay of the same start state can disagree. Comparison uses the newly observed trace. Why sim combat hits earlier than native remains inferred.

Skeleton-bucket recapture, newly observed:

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a13-fe2ba3b-606-echo-70238` | death / shot by Skeleton | pass, alive, health stayed 4.5, no hurt events | fail, shot by Skeleton; `hurt 3.0` before relative tick 10 |
| `e40a16-922f4fd-202-kindred-136005` | death / shot by Skeleton | pass, alive, health stayed 3.417, no hurt events | fail, shot by Skeleton; `hurt 3.0` before relative tick 10 |

Aligned comparison:

- `e40a13-...`: first divergence at t=5 on `cellDelta` native `0 0 0` vs sim `0 -1 0`. Native y settled at 8.00 by t=2. Sim first `st` after the opening checkpoint is already one cell lower.
- `e40a16-...`: first divergence at t=10 on health, native 3.417 vs sim 1.137. Native recorded no hurt events for the whole 1200-tick replay.

Observed: these two native recaptures took no damage. Sim applied skeleton damage within the first 10 ticks. Why the sim registers hits that native did not is inferred.

Spell-stuck recapture, newly observed:

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `diag-factions303-079bdc2-303-echo-27140` | spell / no progress for 3600 ticks | pass, alive, health 20, air 300 at t=1150 and t=3600 | fail, drowned 4 times; first health 0 at relative tick 1150, air 0, cell 48,60,80 |
| `diag-factions303-079bdc2-303-sol-106640` | spell / no progress for 3600 ticks | pass, alive, health 20, no hurt events, y reached 0.0 | fail, `hurt 140.0 fell from a high place` after sim moved to 48,80,69 |

Aligned comparison:

- Echo spell: first divergence at t=5 on `cellDelta` native `0 0 1` vs sim `0 0 0`. Native stayed at health 20 and air 300 through the sim's first drowning tick.
- Sol spell: first divergence at t=5 on `cellDelta` native `0 0 -1` vs sim `0 0 0`. Native later descended to y 0 without a recorded hurt. Sim died from a 140-damage fall.

An earlier echo recapture failed the stuck verdict after 3600 ticks and still kept health 20 and air 300. Recapture outcomes can differ. The latest post-fix recapture is the one compared above.

Observed: native spell recaptures survived. Sim died. Why sim drowns or falls in these stuck scenes remains inferred.

A fifth targeted recapture covered two historical spider-bucket scenes:

```sh
kindred capture-native --scene diag-holepit-079bdc2-202-sol-91124 --scene e40a13-fe2ba3b-707-sol-48414 --out /tmp/native-telemetry-spider
kindred replay --scene diag-holepit-079bdc2-202-sol-91124 --scene e40a13-fe2ba3b-707-sol-48414 --backend differential --out /tmp/sim-diff-spider
kindred divergence --native /tmp/native-telemetry-spider --sim /tmp/sim-diff-spider/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `diag-holepit-079bdc2-202-sol-91124` | death / slain by Spider | pass, alive, one hurt at t=197 delta 2.0, health 3.633 | fail, slain by Spider; first `hurt 2.0` at relative tick 5 |
| `e40a13-fe2ba3b-707-sol-48414` | death / slain by Cave Spider | pass, alive, health stayed 10.140, no hurt events | fail, slain by Spider; first `hurt 2.0` at relative tick 30 |

Aligned comparison:

- Holepit spider: first divergence at t=5 on `cellDelta` native `-1 -1 0` vs sim `0 -1 0`. Native health stayed 5.633 through t=10. Native first hurt was t=197.
- Cave-spider scene: first divergence at t=5 on air, native 298 vs sim 295. Native entered water at t=1, submerged at t=5, min air 293, then recovered to 300 by t=30 with no hurt events. Sim air fell by 5 each checkpoint from the start and later applied spider hits.

Observed: both native spider recaptures survived. Sim died. Why sim combat hits earlier, and why sim air falls faster on the cave-spider scene, remains inferred.

A sixth targeted recapture covered two historical `other`-bucket scenes:

```sh
kindred capture-native --scene diag-holepit-079bdc2-404-echo-49188 --scene e40a13-fe2ba3b-404-echo-73717 --out /tmp/native-telemetry-other
kindred replay --scene diag-holepit-079bdc2-404-echo-49188 --scene e40a13-fe2ba3b-404-echo-73717 --backend differential --out /tmp/sim-diff-other
kindred divergence --native /tmp/native-telemetry-other --sim /tmp/sim-diff-other/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `diag-holepit-079bdc2-404-echo-49188` | death / tried to swim in lava to escape Skeleton | pass, alive, fire 300 from t=1, first hurt t=149 health 17.975 delta 2.025, ended health 20 | fail; t=5 health 16.960 burning 295; later repeated fall deaths |
| `e40a13-fe2ba3b-404-echo-73717` | death / tried to swim in lava | pass, alive, fire 300 from t=1 for 66 ticks, no hurt events, health stayed 20 | fail; t=5 health 16.960 burning 295; first log death `tried to swim in lava`, then repeated falls |

Aligned comparison:

- Both scenes first diverge at t=5 on health and remaining fire: native health 20.000 fire 300 vs sim health 16.960 burning 295. Native was already on fire (`fire` 300) at t=1 with health still 20. Sim applied lava/fire damage and set burning 295 by the first checkpoint. Re-running `divergence` after the remaining-fire comparison reports both fields at t=5.
- Native holepit later took one 2.025 hit at t=149 and recovered to 20. Native `e40a13` recorded no hurt events. Sim logs show an initial lava death and then repeated `fell from a high place` deaths after respawn.

Observed: both native recaptures survived with fire ticks and little or no health loss. Sim lost health by t=5 and died. Why native fire did not drain health on the same cadence remains inferred.

A seventh targeted recapture covered two more historical `other`-bucket scenes:

```sh
kindred capture-native --scene e40a17-7bc5b42-707-echo-36256 --scene e40a16-922f4fd-505-kindred-77615 --out /tmp/native-telemetry-other2
kindred replay --scene e40a17-7bc5b42-707-echo-36256 --scene e40a16-922f4fd-505-kindred-77615 --backend differential --out /tmp/sim-diff-other2
kindred divergence --native /tmp/native-telemetry-other2 --sim /tmp/sim-diff-other2/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a17-7bc5b42-707-echo-36256` | death / tried to swim in lava to escape Skeleton | pass, alive, fire 300 from t=1, first hurt t=66 health 13.773 delta 2.025, later dropped to 1.163 at t=297, ended health 5.963 | fail; t=5 health 12.758 burning 295; log death `tried to swim in lava` |
| `e40a16-922f4fd-505-kindred-77615` | death / fell from a high place | pass, alive, first hurt t=198 health 17.500 delta 2.5, later hurts t=221 and t=299, ended health 16.235 | fail; first `hurt 12.637` by Creeper between relative ticks 45 and 50; log death `blown up by Creeper` |

Aligned comparison:

- Lava scene: first divergence at t=5 on health and remaining fire, native health 15.798 fire 300 vs sim health 12.758 burning 295. Native stayed at start health through t=65 with fire already out by t=50. Native later took eight hurts and recovered without dying. Sim burned on the first checkpoint cadence and died.
- Creeper/fall scene: first divergence at t=5 on `cellDelta` native `0 0 -1` vs sim `0 0 0`. Native health stayed 20 through t=197. Native first hurt at t=198 was 2.5, not a creeper-sized blast. Sim took two creeper blasts by relative tick 55 and later a third.

Observed: both native recaptures survived. Sim died. Why native lava fire did not drain health by t=5, and why the native creeper/fall scene took smaller later hits, remains inferred.

An eighth targeted recapture covered two more historical drowning scenes:

```sh
kindred capture-native --scene diag-factions303-079bdc2-303-sol-41778 --scene diag-holepit-079bdc2-606-sol-48583 --out /tmp/native-telemetry-drown2
kindred replay --scene diag-factions303-079bdc2-303-sol-41778 --scene diag-holepit-079bdc2-606-sol-48583 --backend differential --out /tmp/sim-diff-drown2
kindred divergence --native /tmp/native-telemetry-drown2 --sim /tmp/sim-diff-drown2/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `diag-factions303-079bdc2-303-sol-41778` | drowning escape/air | pass, alive, start air 251, submerged t=2, min air 242, air back to 300 by t=24, no hurts, ended health 14.000 | fail, drowned; air kept falling 5 per checkpoint from 251; still at start cell through rel 300 |
| `diag-holepit-079bdc2-606-sol-48583` | drowning escape/air | pass, alive, start air -16, min air -19, air back to 300 by t=88, no hurts, ended health 20 | fail, drowned; t=5 health 17.180 air -1; stayed at start cell while air cycled negative |

Aligned comparison:

- Factions drowning: t=5 air agreed at 246. First divergence at t=10 on health and air, native health 9.467 air 246 vs sim health 9.333 air 241. Native then left submerged state and recovered air. Sim air continued down to -9 by rel 300 and later drowned.
- Holepit drowning: first divergence at t=5 on health and `cellDelta`, native health 18.700 `0 -1 0` vs sim health 17.180 `0 0 0`. Native air at t=5 was -1, matching sim air, but native health had not dropped. Native later recovered air to 300. Sim health kept falling on the negative-air cadence and drowned.

Observed: both native drowning recaptures recovered air and survived with no hurt events. Sim drowned. Why native regained air while sim stayed submerged at the start cell remains inferred.

A ninth targeted recapture covered two more historical zombie scenes:

```sh
kindred capture-native --scene e40a13-fe2ba3b-101-kindred-21933 --scene e40a13-fe2ba3b-404-sol-112229 --out /tmp/native-telemetry-zombie2
kindred replay --scene e40a13-fe2ba3b-101-kindred-21933 --scene e40a13-fe2ba3b-404-sol-112229 --backend differential --out /tmp/sim-diff-zombie2
kindred divergence --native /tmp/native-telemetry-zombie2 --sim /tmp/sim-diff-zombie2/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a13-fe2ba3b-101-kindred-21933` | death / slain by Zombie | pass, alive, t=0 health 1.000, no hurts, health stayed 1.000 for 1200 ticks | fail, slain by Zombie; t=0 health 0.530; first `hurt 2.5` after relative tick 5 |
| `e40a13-fe2ba3b-404-sol-112229` | death / slain by Zombie | pass, alive, health stayed 4.110, no hurts | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; t=10 health 2.210 |

Aligned comparison:

- Kindred zombie: first divergence at t=0 on health, native 1.000 vs sim 0.530. Corpus start health is 0.5300007. `ReplayGameTests` stages `Math.max(1, health)`, so this native recapture started at 1.0. Native recorded no later hurt events. Sim started at the corpus health and died to a Zombie.
- Sol zombie: t=0 and t=5 health agreed at 4.110. First divergence at t=10 on health, native 4.110 vs sim 2.210 after the sim Zombie hit. Native recorded no hurt events.

Observed: both native zombie recaptures survived with no hurt events. Sim died to Zombie hits. The t=0 health clamp on the Kindred scene is observed staging, not a later combat delta. Why native combat did not land on the Sol scene remains inferred.

A tenth targeted recapture covered two more historical skeleton scenes:

```sh
kindred capture-native --scene e40a17-7bc5b42-303-echo-67647 --scene e40a17-7bc5b42-31102026-sol-120486 --out /tmp/native-telemetry-skeleton2
kindred replay --scene e40a17-7bc5b42-303-echo-67647 --scene e40a17-7bc5b42-31102026-sol-120486 --backend differential --out /tmp/sim-diff-skeleton2
kindred divergence --native /tmp/native-telemetry-skeleton2 --sim /tmp/sim-diff-skeleton2/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a17-7bc5b42-303-echo-67647` | death / shot by Skeleton | pass, alive, health stayed 16.293, no hurts | fail, shot by Skeleton; first hurt after relative tick 85 was `2.5` slain by Zombie, later Skeleton shots |
| `e40a17-7bc5b42-31102026-sol-120486` | death / shot by Skeleton | pass, alive, health stayed 18.500 through t=100, later healed to 20, no hurts | fail, shot by Skeleton; first `hurt 3.0` after relative tick 65 |

Aligned comparison:

- Echo skeleton: first divergence at t=5 on `cellDelta`, native `0 0 -1` vs sim `0 0 0`. Native health stayed 16.293 with no hurt events. Sim later took mixed Zombie and Skeleton hits and died.
- Sol skeleton: t=5 `cellDelta` agreed at `0 -1 0` from the start sample. First divergence at t=10 on `cellDelta`, native `0 -1 -1` vs sim `0 -1 0`. Native health stayed 18.500 through t=100 and recorded no hurt events. Sim first Skeleton hit was after relative tick 65.

Observed: both native skeleton recaptures survived with no hurt events. Sim died. Why native movement diverged before combat, and why native combat did not land, remains inferred.

An eleventh targeted recapture covered two more historical spell scenes:

```sh
kindred capture-native --scene diag-factions303-079bdc2-303-sol-32660 --scene e40a20-79a9aad-202-sol-20940 --out /tmp/native-telemetry-spell2
kindred replay --scene diag-factions303-079bdc2-303-sol-32660 --scene e40a20-79a9aad-202-sol-20940 --backend differential --out /tmp/sim-diff-spell2
kindred divergence --native /tmp/native-telemetry-spell2 --sim /tmp/sim-diff-spell2/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `diag-factions303-079bdc2-303-sol-32660` | spell / no progress for 3600 ticks | pass, alive, out of its 8 blocks for the last 3520 ticks, health stayed 20, no hurts, 3600 samples | fail, drowned 4 times; first health drop rel 525 air 0 |
| `e40a20-79a9aad-202-sol-20940` | spell / no progress for 3600 ticks | pass, alive, goal gained something after 216 ticks, food stayed 16, health stayed 20, no hurts | fail, drowned; ate `cooked_meat` at rel 35 and food went 16 to 20; first health drop rel 2610 |

Aligned comparison:

- Factions spell: first divergence at t=15 on `cellDelta`, native `1 1 0` vs sim `1 2 -1`. Native health and air stayed 20 and 300 through the later sim drowning window. Native min air was 287.
- Coal/furnace spell: checkpoints through t=30 agreed. First divergence at t=35 on food, native 16 vs sim 20 after the sim eat. Native food stayed 16 through t=216. Native then passed by goal progress. Sim continued and later drowned.

Observed: both native spell recaptures survived. Sim drowned. The t=35 food delta is an observed eat in the simulator that the native recapture did not record. Why sim later drowned remains inferred.

A twelfth targeted recapture covered two more historical spider scenes:

```sh
kindred capture-native --scene e40a14-80b7150-505-echo-8422 --scene e40a14-80b7150-8675309-kindred-128400 --out /tmp/native-telemetry-spider2
kindred replay --scene e40a14-80b7150-505-echo-8422 --scene e40a14-80b7150-8675309-kindred-128400 --backend differential --out /tmp/sim-diff-spider2
kindred divergence --native /tmp/native-telemetry-spider2 --sim /tmp/sim-diff-spider2/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a14-80b7150-505-echo-8422` | death / slain by Spider | pass, alive, health stayed 15.667 through t=50, later healed to 20, no hurts | fail, slain by Spider; two `hurt 2.0` after relative tick 5; t=10 health 11.667 |
| `e40a14-80b7150-8675309-kindred-128400` | death / slain by Spider | pass, alive, first hurt t=563 health 8.700 delta 2.0, ended health 11.233 | fail, slain by Spider; first `hurt 2.0` after relative tick 5 |

Aligned comparison:

- Echo spider: t=5 health agreed at 15.667. First divergence at t=10 on health, native 15.667 vs sim 11.667 after two sim Spider hits. Native recorded no hurt events.
- Kindred spider: first divergence at t=5 on `cellDelta`, native `0 0 0` vs sim `0 0 -1`. Native health stayed 5.500 through t=20. Native first hurt was t=563. Sim first Spider hit was after relative tick 5.

Observed: both native spider recaptures survived. Sim died to earlier Spider hits. Why sim combat landed first remains inferred.

A thirteenth targeted recapture covered the last two historical spell scenes. All six spell-bucket scenes now have newly captured tick traces.

```sh
kindred capture-native --scene e40a20-79a9aad-20261030-kindred-131420 --scene e40a20-79a9aad-8675309-kindred-105140 --out /tmp/native-telemetry-spell3
kindred replay --scene e40a20-79a9aad-20261030-kindred-131420 --scene e40a20-79a9aad-8675309-kindred-105140 --backend differential --out /tmp/sim-diff-spell3
kindred divergence --native /tmp/native-telemetry-spell3 --sim /tmp/sim-diff-spell3/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-20261030-kindred-131420` | spell / no progress for 3600 ticks | pass, alive, goal gained something after 666 ticks, stayed at start cell through t=400, health 10.030, food 7, no hurts | fail, fell from a high place; first `hurt 133.0` after relative tick 2255 |
| `e40a20-79a9aad-8675309-kindred-105140` | spell / no progress for 3600 ticks | pass, alive, out of its 8 blocks for the last 2419 ticks, hurts t=199 delta 2.905 and t=301 delta 2.0, ended health 12.310, air stayed 300 | fail; first Skeleton shot after relative tick 335, then four drown deaths |

Aligned comparison:

- Fall spell: checkpoints through t=110 agreed, including start-cell position. First divergence at t=115 on `cellDelta`, native `0 0 0` vs sim `0 -1 -1`. Native stayed at the start cell through t=400 and passed by goal progress at t=666. Sim later fell 133.
- Skeleton/drown spell: checkpoints through t=90 agreed. First divergence at t=95 on `cellDelta`, native `1 -1 0` vs sim `0 0 0`. Native later took two hurts and kept air 300. Sim stayed at the start cell through t=200, then took Skeleton shots and drowned.

Observed: both native spell recaptures survived. Sim died. Why sim later fell or drowned after the movement split remains inferred.

A fourteenth targeted recapture covered two more historical drowning scenes:

```sh
kindred capture-native --scene e40a13-fe2ba3b-20261030-echo-60192 --scene e40a14-80b7150-404-sol-27785 --out /tmp/native-telemetry-drown3
kindred replay --scene e40a13-fe2ba3b-20261030-echo-60192 --scene e40a14-80b7150-404-sol-27785 --backend differential --out /tmp/sim-diff-drown3
kindred divergence --native /tmp/native-telemetry-drown3 --sim /tmp/sim-diff-drown3/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a13-fe2ba3b-20261030-echo-60192` | drowning escape/air | pass, alive, start air -2, min air -16, health stayed 18.000, air back to 300 by t=105, no hurts | fail, drowned; air agreed through t=10; health dropped to 16.480 at rel 20 while still at the start cell |
| `e40a14-80b7150-404-sol-27785` | drowning escape/air | pass, alive, start air 86, min air 56, air back to 300 by t=139, health stayed 11.540, no hurts | fail, drowned; air agreed through t=20; stayed at the start cell |

Aligned comparison:

- Echo drowning: t=5 air agreed at -7 and health agreed at 18.000. First divergence at t=5 on `cellDelta`, native `0 -1 0` vs sim `0 0 0`. Native health stayed 18.000 through negative air and recovered. Sim health fell at rel 20 and later drowned.
- Sol drowning: air agreed through t=20, including t=15 air 71. First divergence at t=15 on `cellDelta`, native `0 1 0` vs sim `0 0 0`. Native later recovered air to 300. Sim stayed at the start cell and drowned.

Observed: both native drowning recaptures recovered air and survived with no hurt events. Sim drowned. Why native changed cell while sim stayed put remains inferred.

A fifteenth targeted recapture covered two more historical drowning scenes:

```sh
kindred capture-native --scene e40a14-80b7150-8675309-kindred-124229 --scene e40a17-7bc5b42-505-kindred-26778 --out /tmp/native-telemetry-drown4
kindred replay --scene e40a14-80b7150-8675309-kindred-124229 --scene e40a17-7bc5b42-505-kindred-26778 --backend differential --out /tmp/sim-diff-drown4
kindred divergence --native /tmp/native-telemetry-drown4 --sim /tmp/sim-diff-drown4/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a14-80b7150-8675309-kindred-124229` | death / shot by Skeleton; historical sim death drowned | pass, alive, air stayed 300, never submerged, health rose from 1.800 to 4.467, no hurts | fail; first death slain by Spider, later drowned; t=10 health 1.800; Spider `hurt 2.0` after relative tick 15 |
| `e40a17-7bc5b42-505-kindred-26778` | drowning escape/air | pass, alive, start air -1, min air -13, air back to 300 by t=91, health rose from 18.000 to 20, no hurts | fail, drowned; air agreed through t=10; health stayed 18.000 through t=15 then fell at rel 20 |

Aligned comparison:

- Kindred drowning-bucket scene: t=5 health agreed at 1.800 and air agreed at 300. First divergence at t=10 on health, native 1.933 vs sim 1.800. Native never entered water on this recapture. Sim later took Spider hits and drowned after respawn.
- Kindred air scene: t=5 and t=10 air agreed at -6 and -11, health agreed at 18.000. First divergence at t=5 on `cellDelta`, native `0 -1 0` vs sim `0 0 0`. Native recovered air. Sim stayed at the start cell, lost health at rel 20, and drowned.

Observed: both native recaptures survived. Sim died. The first scene's historical drowning label did not match this recapture, which never submerged. Why sim combat and drowning differed remains inferred.

A sixteenth targeted recapture covered two more historical drowning scenes:

```sh
kindred capture-native --scene e40a20-79a9aad-202-echo-120527 --scene e40a22-d2389c9-8675309-echo-9103 --out /tmp/native-telemetry-drown5
kindred replay --scene e40a20-79a9aad-202-echo-120527 --scene e40a22-d2389c9-8675309-echo-9103 --backend differential --out /tmp/sim-diff-drown5
kindred divergence --native /tmp/native-telemetry-drown5 --sim /tmp/sim-diff-drown5/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-202-echo-120527` | death / drowned | pass, alive, start air -12, min air -19, health stayed 20.000, air back to 300 by t=127, no hurts | fail, drowned twice; t=5 air agreed at -17; t=10 health 18.000 while native stayed 20.000 |
| `e40a22-d2389c9-8675309-echo-9103` | death / shot by Skeleton; historical sim death drowned | fail, died, slain by Zombie at t=290, air stayed 300, never submerged, first hurt t=97 delta 2.5 | fail, drowned; first Zombie `hurt 2.5` after relative tick 10; t=15 health 12.833 |

Aligned comparison:

- Echo drowned scene: t=5 air agreed at -17 and health agreed at 20.000. First divergence at t=10 on health, native 20.000 vs sim 18.000. Native health stayed 20.000 through negative air and recovered. Sim lost health at t=10 and later drowned.
- Echo skeleton/drown scene: t=5 health and air agreed. First divergence at t=10 on `cellDelta`, native `0 0 1` vs sim `0 0 0`. Native later took six hurts and died to a Zombie at t=290 with air 300. Sim took a Zombie hit after relative tick 10 and later drowned.

Observed: the first native recapture survived negative air. The second native recapture died to a Zombie with air 300. Sim drowned in both scenes. Recapture outcomes can differ from the stored drowning label. Why the second native death was a Zombie while sim drowned remains inferred.

A seventeenth targeted recapture covered two more historical drowning scenes:

```sh
kindred capture-native --scene factions-110-d5057a4-110-echo-38258 --scene factions-110-d5057a4-110-echo-64326 --out /tmp/native-telemetry-drown6
kindred replay --scene factions-110-d5057a4-110-echo-38258 --scene factions-110-d5057a4-110-echo-64326 --backend differential --out /tmp/sim-diff-drown6
kindred divergence --native /tmp/native-telemetry-drown6 --sim /tmp/sim-diff-drown6/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `factions-110-d5057a4-110-echo-38258` | death / drowned | pass, alive, start air 79, min air 55, health stayed 13.500, air back to 300 by t=86, no hurts | fail, drowned; air agreed through t=20; stayed at the start cell |
| `factions-110-d5057a4-110-echo-64326` | death / drowned | pass, alive, start air 7, min air -19, health stayed 18.500, air back to 300 by t=131, no hurts | fail, drowned; air agreed through t=20; health fell to 16.500 at rel 30 |

Aligned comparison:

- Echo air-79 scene: t=5 air agreed at 74 and health agreed at 13.500. First divergence at t=5 on `cellDelta`, native `0 -1 0` vs sim `0 0 0`. Native recovered air. Sim stayed at the start cell and drowned.
- Echo air-7 scene: t=5 air agreed at 2 and health agreed at 18.500. First divergence at t=5 on `cellDelta`, native `0 -1 0` vs sim `0 0 0`. Native health stayed 18.500 through negative air and recovered. Sim stayed at the start cell, lost health at rel 30, and drowned.

Observed: both native drowning recaptures recovered air and survived with no hurt events. Sim drowned. Why native changed cell while sim stayed put remains inferred.

An eighteenth targeted recapture covered two more historical drowning scenes:

```sh
kindred capture-native --scene factions-110-d5057a4-110-kindred-259572 --scene factions-e40a16seeds-b7b4bec-202-kindred-6230 --out /tmp/native-telemetry-drown7
kindred replay --scene factions-110-d5057a4-110-kindred-259572 --scene factions-e40a16seeds-b7b4bec-202-kindred-6230 --backend differential --out /tmp/sim-diff-drown7
kindred divergence --native /tmp/native-telemetry-drown7 --sim /tmp/sim-diff-drown7/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `factions-110-d5057a4-110-kindred-259572` | death / drowned | pass, alive, start air -7, min air -18, health stayed 20.000, air back to 300 by t=91, no hurts | fail, drowned; air agreed through t=10; health fell to 18.000 at rel 15 |
| `factions-e40a16seeds-b7b4bec-202-kindred-6230` | death / drowned | pass, alive, start air -4, min air -19, health stayed 16.000 through t=50, later healed to 20, air back to 300 by t=93, no hurts | fail, drowned twice; t=5 health agreed at 16.000; t=10 health 17.000 while native stayed 16.000 |

Aligned comparison:

- Kindred air -7 scene: t=5 and t=10 air agreed at -12 and -17, health agreed at 20.000. First divergence at t=5 on `cellDelta`, native `0 -1 0` vs sim `0 0 0`. Native health stayed 20.000 and recovered air. Sim stayed at the start cell, lost health at rel 15, and drowned.
- Kindred air -4 scene: t=5 air agreed at -9 and health agreed at 16.000. First divergence at t=10 on health, native 16.000 vs sim 17.000. Native health stayed 16.000 through t=50 and later healed. Sim regenerated to 17.000 at t=10, then lost health at rel 20 and drowned twice.

Observed: both native drowning recaptures recovered air and survived with no hurt events. Sim drowned. Why native health stayed flat while sim regenerated, and why native changed cell, remains inferred.

A nineteenth targeted recapture covered the last historical drowning scene. All fourteen drowning-bucket scenes now have newly captured tick traces.

```sh
kindred capture-native --scene factions-e40a16seeds-b7b4bec-404-sol-21639 --out /tmp/native-telemetry-drown8
kindred replay --scene factions-e40a16seeds-b7b4bec-404-sol-21639 --backend differential --out /tmp/sim-diff-drown8
kindred divergence --native /tmp/native-telemetry-drown8 --sim /tmp/sim-diff-drown8/traces
```

Java differential: 1/1 strict vs Java. Historical survival compare on that replay: 0/1 agree, ff=1.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `factions-e40a16seeds-b7b4bec-404-sol-21639` | death / drowned | pass, alive, start air 20, min air -19, health stayed 20.000, air back to 300 by t=118, no hurts | fail, drowned; air agreed through t=20 at 0; stayed at the start cell |

Aligned comparison:

- Sol drowning: air agreed through t=20, including t=5 air 15, t=10 air 10, t=15 air 5, and t=20 air 0. Health agreed at 20.000. First divergence at t=20 on `cellDelta`, native `0 1 0` vs sim `0 0 0`. Native later recovered air to 300. Sim stayed at the start cell, air went negative, and drowned.

Observed: the native recapture recovered air and survived with no hurt events. Sim drowned. Why native changed cell at t=20 while sim stayed put remains inferred.

A twentieth targeted recapture covered two more historical spider scenes:

```sh
kindred capture-native --scene e40a17-7bc5b42-101-sol-53904 --scene e40a17-7bc5b42-505-sol-66039 --out /tmp/native-telemetry-spider3
kindred replay --scene e40a17-7bc5b42-101-sol-53904 --scene e40a17-7bc5b42-505-sol-66039 --backend differential --out /tmp/sim-diff-spider3
kindred divergence --native /tmp/native-telemetry-spider3 --sim /tmp/sim-diff-spider3/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a17-7bc5b42-101-sol-53904` | death / slain by Spider | pass, alive, first hurt t=70 health 3.063 delta 1.6, ended health 3.063 | fail, slain by Spider; first `hurt 2.0` after relative tick 5; t=10 health 3.143 |
| `e40a17-7bc5b42-505-sol-66039` | death / slain by Spider | pass, alive, health stayed 2.267 through t=200, later healed to 10.867, no hurts | fail, slain by Spider; first `hurt 2.0` after relative tick 5; t=10 health 0.267 |

Aligned comparison:

- Sol spider 4.663: t=5 health agreed at 4.663. First divergence at t=5 on `cellDelta`, native `0 0 1` vs sim `0 0 0`. Native first hurt was t=70 delta 1.6. Sim first Spider hit was after relative tick 5.
- Sol spider 2.267: t=5 health agreed at 2.267. First divergence at t=5 on `cellDelta`, native `0 0 1` vs sim `0 0 0`. Native recorded no hurt events and later healed. Sim first Spider hit was after relative tick 5 and health fell to 0.267 by t=10.

Observed: both native spider recaptures survived. Sim died to earlier Spider hits. Why native movement diverged at t=5, and why sim combat landed first, remains inferred.

A twenty-first targeted recapture covered the last two historical spider scenes. All eight spider-bucket scenes now have newly captured tick traces.

```sh
kindred capture-native --scene e40c1-eed2dc5-8675309-kindred-171479 --scene factions-e40a16seeds-b7b4bec-31102026-kindred-17463 --out /tmp/native-telemetry-spider4
kindred replay --scene e40c1-eed2dc5-8675309-kindred-171479 --scene factions-e40a16seeds-b7b4bec-31102026-kindred-17463 --backend differential --out /tmp/sim-diff-spider4
kindred divergence --native /tmp/native-telemetry-spider4 --sim /tmp/sim-diff-spider4/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40c1-eed2dc5-8675309-kindred-171479` | death / slain by Spider | pass, alive, hurts t=86 delta 1.440 and t=87 delta 0.700, later healed to 20 | fail, slain by Spider; first `hurt 2.0` after relative tick 5; t=10 health 14.113 |
| `factions-e40a16seeds-b7b4bec-31102026-kindred-17463` | death / slain by Spider | pass, alive, health stayed 2.000 for 1200 ticks, no hurts | fail, slain by Spider; first `hurt 2.0` after relative tick 5; respawned at rel 45 |

Aligned comparison:

- Kindred spider 15.633: t=5 health agreed at 15.633. First divergence at t=5 on `cellDelta`, native `0 0 -1` vs sim `0 0 0`. Native first hurts were t=86 and t=87. Sim first Spider hit was after relative tick 5 and health fell to 14.113 by t=10.
- Kindred spider 2.000: t=5 health agreed at 2.000. First divergence at t=5 on `cellDelta`, native `0 -1 0` vs sim `0 0 0`. Native health stayed 2.000 with no hurt events. Sim first Spider hit was after relative tick 5 and then respawned.

Observed: both native spider recaptures survived. Sim died to earlier Spider hits. Why native movement diverged at t=5, and why sim combat landed first, remains inferred.

A twenty-second targeted recapture covered two more historical skeleton scenes:

```sh
kindred capture-native --scene e40a20-79a9aad-8675309-kindred-34442 --scene e40a22-d2389c9-707-kindred-134636 --out /tmp/native-telemetry-skeleton3
kindred replay --scene e40a20-79a9aad-8675309-kindred-34442 --scene e40a22-d2389c9-707-kindred-134636 --backend differential --out /tmp/sim-diff-skeleton3
kindred divergence --native /tmp/native-telemetry-skeleton3 --sim /tmp/sim-diff-skeleton3/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-8675309-kindred-34442` | death / shot by Skeleton | fail, died, shot by Skeleton at t=97, health stayed 2.000 until that hit | fail, shot by Skeleton; first `hurt 3.0` after relative tick 960 |
| `e40a22-d2389c9-707-kindred-134636` | death / shot by Skeleton | pass, alive, health stayed 3.888, no hurts | fail, shot by Skeleton; first `hurt 3.0` after relative tick 5; t=10 health 1.608 |

Aligned comparison:

- Kindred skeleton 2.000: checkpoints through t=25 agreed, including start-cell position and health 2.000. First divergence at t=30 on `cellDelta`, native `0 1 0` vs sim `0 0 0`. Native then died to a Skeleton shot at t=97. Sim stayed at health 2.000 through t=100 and later died to a Skeleton shot after relative tick 960.
- Kindred skeleton 3.888: first divergence at t=5 on `cellDelta`, native `0 0 0` vs sim `0 0 1`. Native health stayed 3.888 with no hurt events. Sim first Skeleton hit was after relative tick 5 and health fell to 1.608 by t=10.

Observed: the first native recapture died to a Skeleton shot at t=97; the historical baseline for that scene stayed alive. The second native recapture survived with no hurt events. Sim died in both scenes. Why the first native shot landed earlier than the simulator remains inferred.

A twenty-third targeted recapture covered two more historical skeleton scenes:

```sh
kindred capture-native --scene e40a23-3115b1c-101-sol-132003 --scene e40c1-eed2dc5-8675309-echo-173225 --out /tmp/native-telemetry-skeleton4
kindred replay --scene e40a23-3115b1c-101-sol-132003 --scene e40c1-eed2dc5-8675309-echo-173225 --backend differential --out /tmp/sim-diff-skeleton4
kindred divergence --native /tmp/native-telemetry-skeleton4 --sim /tmp/sim-diff-skeleton4/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a23-3115b1c-101-sol-132003` | death / shot by Skeleton | pass, alive, health stayed 2.078 for 1200 ticks, stayed at start cell through t=200, no hurts | fail, shot by Skeleton; first `hurt 2.0` after relative tick 125; t=130 health 0.078 |
| `e40c1-eed2dc5-8675309-echo-173225` | death / shot by Skeleton | pass, alive, hurts t=63 delta 2.46 and t=98 delta 2.025, ended health 0.280 | fail, shot by Skeleton; first `hurt 3.0` after relative tick 5; t=10 health 2.485 |

Aligned comparison:

- Sol skeleton 2.078: checkpoints through t=125 agreed, including start-cell position and health 2.078. First divergence at t=130 on health, native 2.078 vs sim 0.078 after the sim Skeleton hit. Native recorded no hurt events.
- Echo skeleton 4.765: first divergence at t=5 on `cellDelta`, native `0 -1 0` vs sim `-1 -1 0`. Native later took two hurts and survived at 0.280. Sim first Skeleton hit was after relative tick 5 and health fell to 2.485 by t=10.

Observed: both native skeleton recaptures survived. Sim died. Why sim combat landed while native health stayed 2.078, and why native later survived at 0.280, remains inferred.

A twenty-fourth targeted recapture covered two more historical skeleton scenes:

```sh
kindred capture-native --scene factions-110-d5057a4-110-echo-240272 --scene factions-110-d5057a4-110-kindred-118253 --out /tmp/native-telemetry-skeleton5
kindred replay --scene factions-110-d5057a4-110-echo-240272 --scene factions-110-d5057a4-110-kindred-118253 --backend differential --out /tmp/sim-diff-skeleton5
kindred divergence --native /tmp/native-telemetry-skeleton5 --sim /tmp/sim-diff-skeleton5/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `factions-110-d5057a4-110-echo-240272` | death / shot by Skeleton | fail, died, shot by Skeleton at t=87, health stayed 1.667 until that hit | fail, shot by Skeleton; first `hurt 3.0` after relative tick 5; respawned at health 20 |
| `factions-110-d5057a4-110-kindred-118253` | death / shot by Skeleton | pass, alive, health stayed 1.000 for 1200 ticks, no hurts | fail, shot by Skeleton; first `hurt 3.0` after relative tick 65; started health 0.387 |

Aligned comparison:

- Echo skeleton 1.667: checkpoints through t=5 agreed, including start-cell position and health 1.667. Sim then died to a Skeleton shot after relative tick 5 and respawned. First compared divergence at t=45 on health, food, and `cellDelta`: native health 1.667 food 8 `cellDelta -1 0 0` vs sim health 20.000 food 20 `cellDelta 0 9 0`. Native later died to a Skeleton shot at t=87.
- Kindred skeleton 0.387: first divergence at t=0 on health, native 1.000 vs sim 0.387. Native corpus replay staged `Math.max(1, scene health)`. Native health stayed 1.000 with no hurt events. Sim first Skeleton hit was after relative tick 65.

Observed: the echo recapture died to a Skeleton shot at t=87; the historical baseline for that scene stayed alive. The kindred recapture survived with no hurt events after the health clamp. Sim died in both scenes. Why sim Skeleton shots landed earlier than the native recapture remains inferred.

A twenty-fifth targeted recapture covered two more historical skeleton scenes:

```sh
kindred capture-native --scene factions-110-d5057a4-110-kindred-190720 --scene factions-e40a16seeds-b7b4bec-707-sol-44222 --out /tmp/native-telemetry-skeleton6
kindred replay --scene factions-110-d5057a4-110-kindred-190720 --scene factions-e40a16seeds-b7b4bec-707-sol-44222 --backend differential --out /tmp/sim-diff-skeleton6
kindred divergence --native /tmp/native-telemetry-skeleton6 --sim /tmp/sim-diff-skeleton6/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `factions-110-d5057a4-110-kindred-190720` | death / shot by Skeleton | pass, alive, first hurt t=106 delta 2.5, later hurts through t=980, ended health 4.500 | fail, mixed Skeleton and Zombie hits after relative tick 5; died to Skeleton after relative tick 65 |
| `factions-e40a16seeds-b7b4bec-707-sol-44222` | death / shot by Skeleton | pass, alive, stayed at start cell, no hurts, food 17 to 20 at t=34, regenerated from 1.000 to 11.567 | fail, shot by Skeleton; first `hurt 2.0` after relative tick 5; respawned at health 20 |

Aligned comparison:

- Kindred mixed combat 17.500: first divergence at t=5 on `cellDelta`, native `0 0 1` vs sim `0 0 0`. Native health stayed 17.500 until t=106. Sim took Skeleton and Zombie hits after relative tick 5 and health fell to 11.000 by t=10. Sim later died to a Skeleton shot after relative tick 65.
- Sol skeleton 1.000: checkpoints through t=5 agreed, including start-cell position and health 1.000. Sim then died to a Skeleton shot after relative tick 5 and respawned. First compared divergence at t=45 on health and `cellDelta`: native health 1.233 `cellDelta 0 0 0` vs sim health 20.000 `cellDelta 0 9 0`. Native stayed at the start cell, recorded no hurt events, and regenerated.

Observed: both native skeleton recaptures survived. Sim died. Why sim combat landed in the first seconds while native either moved or stayed unhurt remains inferred.

A twenty-sixth targeted recapture covered the last historical skeleton scene:

```sh
kindred capture-native --scene factions-e40a16seeds-b7b4bec-707-sol-72346 --out /tmp/native-telemetry-skeleton7
kindred replay --scene factions-e40a16seeds-b7b4bec-707-sol-72346 --backend differential --out /tmp/sim-diff-skeleton7
kindred divergence --native /tmp/native-telemetry-skeleton7 --sim /tmp/sim-diff-skeleton7/traces
```

Java differential: 1/1 strict vs Java. Historical survival compare on that replay: 0/1 agree, ff=1. The stored baseline for that scene is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `factions-e40a16seeds-b7b4bec-707-sol-72346` | death / shot by Skeleton | fail, died, shot by Skeleton at t=710, first hurt t=654 delta 2.5, health stayed 3.500 until that hit | fail, shot by Skeleton; first `hurt 3.0` after relative tick 65; died after relative tick 120 |

Aligned comparison:

- Sol skeleton 3.500: checkpoints through t=5 agreed, including start-cell position and health 3.500. First divergence at t=10 on `cellDelta`, native `1 0 0` vs sim `0 0 0`. Native health stayed 3.500 until t=654. Sim first Skeleton hit was after relative tick 65 and health fell to 0.500 by t=70. Sim later died to a second Skeleton shot after relative tick 120. Native died to a Skeleton shot at t=710.

Observed: this native recapture died to a Skeleton shot at t=710; the historical baseline stayed alive. Sim died earlier. Why the first sim Skeleton shot landed hundreds of ticks before the native recapture remains inferred.

A twenty-seventh targeted recapture covered two historical zombie scenes:

```sh
kindred capture-native --scene e40a13-fe2ba3b-505-sol-110664 --scene e40a13-fe2ba3b-707-echo-80901 --out /tmp/native-telemetry-zombie3
kindred replay --scene e40a13-fe2ba3b-505-sol-110664 --scene e40a13-fe2ba3b-707-echo-80901 --backend differential --out /tmp/sim-diff-zombie3
kindred divergence --native /tmp/native-telemetry-zombie3 --sim /tmp/sim-diff-zombie3/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a13-fe2ba3b-505-sol-110664` | death / slain by Zombie | pass, alive, five Zombie hurts from t=93 to t=170, ended health 11.600 after regeneration | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 20 |
| `e40a13-fe2ba3b-707-echo-80901` | death / slain by Zombie | fail, died, slain by Zombie at t=158, health stayed 1.000 until that hit | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; started health 0.667 |

Aligned comparison:

- Sol zombie 14.667: first divergence at t=5 on `cellDelta`, native `-1 0 -1` vs sim `0 0 0`. Native health stayed 14.667 until t=93. Sim took two Zombie hits after relative tick 5 and health fell to 9.667 by t=10. Sim later died after relative tick 20. Native survived at 2.167 after the fifth hurt and regenerated.
- Echo zombie 0.667: first divergence at t=0 on health, native 1.000 vs sim 0.667. Native corpus replay staged `Math.max(1, scene health)`. Native health stayed 1.000 until a Zombie kill at t=158. Sim died to a Zombie hit after relative tick 5.

Observed: the sol recapture survived after five Zombie hits; the historical baseline also stayed alive. The echo recapture died to a Zombie at t=158 after the health clamp; the historical baseline stayed alive. Sim died in both scenes. Why sim Zombie hits landed in the first seconds remains inferred.

A twenty-eighth targeted recapture covered two more historical zombie scenes:

```sh
kindred capture-native --scene e40a13-fe2ba3b-707-sol-64680 --scene e40a14-80b7150-101-kindred-21957 --out /tmp/native-telemetry-zombie4
kindred replay --scene e40a13-fe2ba3b-707-sol-64680 --scene e40a14-80b7150-101-kindred-21957 --backend differential --out /tmp/sim-diff-zombie4
kindred divergence --native /tmp/native-telemetry-zombie4 --sim /tmp/sim-diff-zombie4/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a13-fe2ba3b-707-sol-64680` | death / slain by Zombie | pass, alive, health stayed 7.133 for 1200 ticks, no hurts | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 30 |
| `e40a14-80b7150-101-kindred-21957` | death / slain by Zombie | pass, alive, no hurts, regenerated from 7.750 to 20.000 | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 45 |

Aligned comparison:

- Sol zombie 7.133: checkpoints through t=5 agreed, including start-cell position and health 7.133. First divergence at t=10 on health and `cellDelta`: native health 7.133 `cellDelta 1 0 0` vs sim health 4.633 `cellDelta 0 0 0`. Native recorded no hurt events. Sim first Zombie hit was after relative tick 5 and later died after relative tick 30.
- Kindred zombie 7.750: first divergence at t=5 on `cellDelta`, native `0 0 -1` vs sim `0 0 0`. Native health stayed 7.750 until regeneration at t=80. Sim first Zombie hit was after relative tick 5 and health fell to 5.850 by t=10. Sim later died after relative tick 45.

Observed: both native zombie recaptures survived with no hurt events. Sim died. Why sim Zombie hits landed while native health stayed at the start value remains inferred.

A twenty-ninth targeted recapture covered two more historical zombie scenes:

```sh
kindred capture-native --scene e40a14-80b7150-202-kindred-35766 --scene e40a14-80b7150-202-sol-101142 --out /tmp/native-telemetry-zombie5
kindred replay --scene e40a14-80b7150-202-kindred-35766 --scene e40a14-80b7150-202-sol-101142 --backend differential --out /tmp/sim-diff-zombie5
kindred divergence --native /tmp/native-telemetry-zombie5 --sim /tmp/sim-diff-zombie5/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a14-80b7150-202-kindred-35766` | death / slain by Zombie | pass, alive, one hurt at t=146 delta 2.025, regenerated from 9.875 to 20.000 | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 115 |
| `e40a14-80b7150-202-sol-101142` | death / slain by Zombie | pass, alive, one hurt at t=63 delta 2.5, ended health 2.533 | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 45, then fell from a high place after respawn |

Aligned comparison:

- Kindred zombie 9.875: checkpoints through t=5 agreed, including start-cell position and health 9.875. First divergence at t=10 on health: native 9.875 vs sim 7.975. Native recorded no hurt until t=146. Sim first Zombie hit was after relative tick 5 and later died after relative tick 115. Native food rose from 15 to 20 by t=40; no eat event was recorded in the native trace.
- Sol zombie 5.033: checkpoints through t=5 agreed, including start-cell position and health 5.033. First divergence at t=10 on health: native 5.033 vs sim 2.533. Native first hurt was t=63 delta 2.5 and health stayed 2.533 through the 1200-tick budget. Sim first Zombie hit was after relative tick 5, died after relative tick 45, then took a 4.0 fall after respawn.

Observed: both native zombie recaptures survived after one hurt. Sim died. Why sim Zombie hits landed in the first seconds while native health stayed at the start value remains inferred.

A thirtieth targeted recapture covered two more historical zombie scenes:

```sh
kindred capture-native --scene e40a16-922f4fd-101-echo-18586 --scene e40a16-922f4fd-202-echo-86114 --out /tmp/native-telemetry-zombie6
kindred replay --scene e40a16-922f4fd-101-echo-18586 --scene e40a16-922f4fd-202-echo-86114 --backend differential --out /tmp/sim-diff-zombie6
kindred divergence --native /tmp/native-telemetry-zombie6 --sim /tmp/sim-diff-zombie6/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a16-922f4fd-101-echo-18586` | death / slain by Zombie | pass, alive, health stayed 20.000 for 1200 ticks, no hurts, stayed start cell | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 165 |
| `e40a16-922f4fd-202-echo-86114` | death / slain by Zombie | pass, alive, five hurts from t=67 to t=278, ended health 3.365 | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; also shot by Skeleton after relative tick 80; died after relative tick 85 |

Aligned comparison:

- Echo zombie 20.000: checkpoints through t=5 agreed, including start-cell position and health 20.000. First divergence at t=10 on health: native 20.000 vs sim 17.500. Native recorded no hurt events and stayed on the start cell for 1200 ticks. Sim first Zombie hit was after relative tick 5 and later died after relative tick 165.
- Echo zombie 13.925: checkpoints through t=5 agreed, including start-cell position and health 13.925. First divergence at t=10 on health: native 13.925 vs sim 12.025. Native first hurt was t=67 delta 2.025. Sim first Zombie hit was after relative tick 5, later took a Skeleton shot after relative tick 80, and died after relative tick 85.

Observed: both native zombie recaptures survived. The 20.000 scene had no native hurt events. Sim died in both scenes. Why sim Zombie hits landed in the first seconds while native health stayed at the start value remains inferred.

A thirty-first targeted recapture covered two more historical zombie scenes:

```sh
kindred capture-native --scene e40a16-922f4fd-707-kindred-43985 --scene e40a17-7bc5b42-101-echo-5741 --out /tmp/native-telemetry-zombie7
kindred replay --scene e40a16-922f4fd-707-kindred-43985 --scene e40a17-7bc5b42-101-echo-5741 --backend differential --out /tmp/sim-diff-zombie7
kindred divergence --native /tmp/native-telemetry-zombie7 --sim /tmp/sim-diff-zombie7/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a16-922f4fd-707-kindred-43985` | death / slain by Zombie | pass, alive, four Zombie hurts from t=61 to t=116, later regenerated to 16.700 | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 45, then fell from a high place after respawn |
| `e40a17-7bc5b42-101-echo-5741` | death / slain by Zombie | pass, alive, regenerated from 11.000, first hurt at t=491 delta 2.000, second hurt at t=550 delta 2.5, ended health 15.133 | fail, mixed Skeleton/Zombie; first Skeleton `hurt 4.0` and Zombie `hurt 2.5` after relative tick 5; died after relative tick 45 |

Aligned comparison:

- Kindred zombie 17.500: checkpoints through t=5 agreed, including start-cell position and health 17.500. First divergence at t=10 on health and `cellDelta`: native health 17.500 `cellDelta 0 0 -1` vs sim health 15.000 `cellDelta 0 0 0`. Native first hurt was t=61 delta 2.5. Sim first Zombie hit was after relative tick 5 and died after relative tick 45.
- Echo zombie 11.000: first divergence at t=5 on `cellDelta`, native `0 0 -1` vs sim `0 0 0`. Native health stayed 11.000 until regeneration at t=93. Sim first Skeleton and Zombie hits were after relative tick 5 and health fell to 4.500 by t=10. Sim later died after relative tick 45.

Observed: both native zombie recaptures survived. Sim died. Why sim combat landed in the first seconds while native health stayed at the start value remains inferred.

A thirty-second targeted recapture covered two more historical zombie-bucket scenes:

```sh
kindred capture-native --scene e40a20-79a9aad-202-echo-14987 --scene e40c1-eed2dc5-505-kindred-193792 --out /tmp/native-telemetry-zombie8
kindred replay --scene e40a20-79a9aad-202-echo-14987 --scene e40c1-eed2dc5-505-kindred-193792 --backend differential --out /tmp/sim-diff-zombie8
kindred divergence --native /tmp/native-telemetry-zombie8 --sim /tmp/sim-diff-zombie8/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass. Gradle `runCorpus` exited 1 because one recapture failed its native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-202-echo-14987` | death / shot by Skeleton | fail, died, shot by Skeleton at t=362 after Zombie hurts at t=230 and t=288 | fail, slain by Zombie; first `hurt 2.5` after relative tick 35; died after relative tick 55, then fell from a high place after respawn |
| `e40c1-eed2dc5-505-kindred-193792` | death / slain by Zombie | pass, alive, health stayed 5.710 for 1200 ticks, no hurts | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 65, then fell from a high place after respawn |

Aligned comparison:

- Echo 6.133: first divergence at t=5 on `cellDelta`, native `1 0 0` vs sim `0 0 0`. Native health stayed 6.133 until a Zombie hurt at t=230. Native later died to a Skeleton at t=362. Sim first Zombie hit was after relative tick 35 and died after relative tick 55.
- Kindred zombie 5.710: checkpoints through t=5 agreed on `cellDelta 0 -1 0` and health 5.710. First divergence at t=10 on health: native 5.710 vs sim 3.810. Native recorded no hurt events. Sim first Zombie hit was after relative tick 5 and died after relative tick 65.

Observed: the echo recapture died to a Skeleton at t=362; the historical baseline stayed alive, and the stored corpus cause is already Skeleton. The kindred recapture survived with no hurt events. Sim died in both scenes. Why sim Zombie hits landed earlier than native combat remains inferred.

A thirty-third targeted recapture covered two more historical zombie scenes:

```sh
kindred capture-native --scene e40c1-eed2dc5-8675309-echo-87200 --scene e40c1-eed2dc5-8675309-sol-26517 --out /tmp/native-telemetry-zombie9
kindred replay --scene e40c1-eed2dc5-8675309-echo-87200 --scene e40c1-eed2dc5-8675309-sol-26517 --backend differential --out /tmp/sim-diff-zombie9
kindred divergence --native /tmp/native-telemetry-zombie9 --sim /tmp/sim-diff-zombie9/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40c1-eed2dc5-8675309-echo-87200` | death / slain by Zombie | pass, alive, health stayed 4.451 for 1200 ticks, no hurts | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 25 |
| `e40c1-eed2dc5-8675309-sol-26517` | death / slain by Zombie | pass, alive, regenerated from 18.608 to 20.000 by t=40, four hurts from t=61 to t=859, ended health 20.000 | fail, slain by Zombie; first two `hurt 2.5` after relative tick 5; died after relative tick 670 |

Aligned comparison:

- Echo zombie 4.451: checkpoints through t=5 agreed, including start-cell position and health 4.451. First divergence at t=10 on health: native 4.451 vs sim 2.551. Native recorded no hurt events. Sim first Zombie hit was after relative tick 5 and died after relative tick 25.
- Sol zombie 18.608: checkpoints through t=5 agreed, including start-cell position and health 18.608. First divergence at t=10 on health: native 19.075 after regeneration vs sim 14.808. Native first hurt was t=61 delta 2.025. Sim first two Zombie hits were after relative tick 5 and later died after relative tick 670.

Observed: both native zombie recaptures survived. The echo scene had no native hurt events. Sim died in both scenes. Why sim Zombie hits landed in the first seconds while native health stayed at or above the start value remains inferred.

A thirty-fourth targeted recapture covered two more historical zombie-bucket scenes:

```sh
kindred capture-native --scene factions-110-d5057a4-110-echo-227579 --scene factions-e40a16seeds-b7b4bec-20261030-sol-120608 --out /tmp/native-telemetry-zombie10
kindred replay --scene factions-110-d5057a4-110-echo-227579 --scene factions-e40a16seeds-b7b4bec-20261030-sol-120608 --backend differential --out /tmp/sim-diff-zombie10
kindred divergence --native /tmp/native-telemetry-zombie10 --sim /tmp/sim-diff-zombie10/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `factions-110-d5057a4-110-echo-227579` | death / impaled by Drowned | pass, alive, one hurt at t=104 delta 5.0, ended health 10.200 | fail, slain by Zombie; first `hurt 2.5` after relative tick 815; died after relative tick 975 |
| `factions-e40a16seeds-b7b4bec-20261030-sol-120608` | death / slain by Zombie | pass, alive, health stayed 1.417 for 1200 ticks, no hurts | fail, slain by Zombie; first `hurt 2.5` after relative tick 15; died after relative tick 15 |

Aligned comparison:

- Echo 15.200: first divergence at t=5 on `cellDelta`, native `0 -1 0` vs sim `0 0 0`. Native first hurt was t=104 delta 5.0. The stored corpus cause is Drowned impale. Sim first Zombie hit was after relative tick 815 and died after relative tick 975.
- Sol zombie 1.417: checkpoints through t=10 agreed, including start-cell position and health 1.417. First divergence at t=15 on `cellDelta`, native `0 0 1` vs sim `0 0 0`. Native recorded no hurt events. Sim first Zombie hit was after relative tick 15 and died on that hit.

Observed: both native recaptures survived. The sol scene had no native hurt events. Sim died in both scenes. Why sim combat timing and cause differ from the native recapture remains inferred.

A thirty-fifth targeted recapture covered two more historical zombie-bucket scenes:

```sh
kindred capture-native --scene factions-e40a16seeds-b7b4bec-303-sol-76362 --scene factions-e40a16seeds-b7b4bec-303-sol-90379 --out /tmp/native-telemetry-zombie11
kindred replay --scene factions-e40a16seeds-b7b4bec-303-sol-76362 --scene factions-e40a16seeds-b7b4bec-303-sol-90379 --backend differential --out /tmp/sim-diff-zombie11
kindred divergence --native /tmp/native-telemetry-zombie11 --sim /tmp/sim-diff-zombie11/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `factions-e40a16seeds-b7b4bec-303-sol-76362` | death / slain by Zombie | pass, alive, one hurt at t=75 delta 2.025, ended health 0.925 | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 25 |
| `factions-e40a16seeds-b7b4bec-303-sol-90379` | death / blown up by Creeper | pass, alive, three hurts from t=117 to t=166, later regenerated to 20.000 | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 1085 |

Aligned comparison:

- Sol zombie 2.950: first divergence at t=5 on `cellDelta`, native `-1 0 0` vs sim `0 -1 0`. Native first hurt was t=75 delta 2.025 and health stayed 0.925 through the 1200-tick budget. Sim first Zombie hit was after relative tick 5 and died after relative tick 25.
- Sol 20.000: checkpoints through t=5 agreed on `cellDelta 0 -1 0` and health 20.000. First divergence at t=10 on health and `cellDelta`: native health 20.000 `cellDelta 0 -1 -1` vs sim health 17.500 `cellDelta 0 -1 0`. Native first hurt was t=117 delta 2.5. The stored corpus cause is Creeper. Sim first Zombie hit was after relative tick 5 and later died after relative tick 1085.

Observed: both native recaptures survived. Sim died in both scenes. Why sim Zombie hits landed in the first seconds while native combat started later remains inferred.

A thirty-sixth targeted recapture covered the last two historical zombie-bucket scenes:

```sh
kindred capture-native --scene factions-e40a16seeds-b7b4bec-707-kindred-21883 --scene factions-e40a16seeds-b7b4bec-707-kindred-90496 --out /tmp/native-telemetry-zombie12
kindred replay --scene factions-e40a16seeds-b7b4bec-707-kindred-21883 --scene factions-e40a16seeds-b7b4bec-707-kindred-90496 --backend differential --out /tmp/sim-diff-zombie12
kindred divergence --native /tmp/native-telemetry-zombie12 --sim /tmp/sim-diff-zombie12/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass. Gradle `runCorpus` exited 1 because one recapture failed its native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `factions-e40a16seeds-b7b4bec-707-kindred-21883` | death / slain by Zombie | pass, alive, health stayed 11.500 for 1200 ticks, no hurts | fail, mixed Spider/Zombie; first Spider `hurt 2.0` and Zombie `hurt 2.5` after relative tick 5; died after relative tick 25 |
| `factions-e40a16seeds-b7b4bec-707-kindred-90496` | death / slain by Zombie | fail, died, slain by Zombie at t=67, health stayed 2.167 until that hit | fail, slain by Zombie; first `hurt 2.5` after relative tick 5; died after relative tick 5 |

Aligned comparison:

- Kindred zombie 11.500: checkpoints through t=5 agreed, including start-cell position and health 11.500. First divergence at t=10 on health: native 11.500 vs sim 7.000. Native recorded no hurt events. Sim first Spider and Zombie hits were after relative tick 5 and died after relative tick 25.
- Kindred zombie 2.167: checkpoints through t=5 agreed. Native first compared later delta was t=45 after the sim had already died and respawned: native health 2.167 `cellDelta 3 0 4` vs sim health 20.000 `cellDelta 0 9 0`. Native died to a Zombie at t=67. Sim died to a Zombie after relative tick 5.

Observed: the 11.500 recapture survived with no native hurt events. The 2.167 recapture died to a Zombie at t=67; the historical baseline stayed alive. Sim died in both scenes. Why sim combat landed in the first seconds remains inferred.

A thirty-seventh targeted recapture covered two more historical `other`-bucket scenes:

```sh
kindred capture-native --scene e40a13-fe2ba3b-606-echo-36448 --scene e40a15-dbf4e5c-303-kindred-17203 --out /tmp/native-telemetry-other3
kindred replay --scene e40a13-fe2ba3b-606-echo-36448 --scene e40a15-dbf4e5c-303-kindred-17203 --backend differential --out /tmp/sim-diff-other3
kindred divergence --native /tmp/native-telemetry-other3 --sim /tmp/sim-diff-other3/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass. Gradle `runCorpus` succeeded.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a13-fe2ba3b-606-echo-36448` | death / slain by Zombie | pass, alive, no hurts, regenerated from 1.917 to 18.817 by t=1108 | fail; first `hurt 2.5` by Zombie after relative tick 5; died after relative tick 25; later repeated `fell from a high place` deaths |
| `e40a15-dbf4e5c-303-kindred-17203` | death / slain by Zombie | pass, alive, health stayed 14.000 for 1200 ticks, no hurts | fail; three Zombie `hurt 2.5` after relative ticks 5, 25, and 45; later `hurt 74.0` fell from a high place after relative tick 680 |

Aligned comparison:

- Echo 1.917: checkpoints through t=5 agreed, including start-cell position and health 1.917. First divergence at t=10 on health: native 1.917 vs sim 0.017. Native recorded no hurt events and later regenerated. Sim first Zombie hit was after relative tick 5 and died after relative tick 25.
- Kindred 14.000: checkpoints through t=5 agreed, including start-cell position and health 14.000. First divergence at t=10 on health: native 14.000 vs sim 11.500. Native recorded no hurt events. Sim first Zombie hit was after relative tick 5, then fell after relative tick 680.

Observed: both native recaptures survived with no hurt events. Sim died in both scenes. Why sim Zombie hits landed in the first seconds while native health stayed at or above the start value remains inferred.

A thirty-eighth targeted recapture covered two more historical `other`-bucket scenes:

```sh
kindred capture-native --scene e40a15-dbf4e5c-8675309-echo-87839 --scene e40a17-7bc5b42-8675309-kindred-16523 --out /tmp/native-telemetry-other4
kindred replay --scene e40a15-dbf4e5c-8675309-echo-87839 --scene e40a17-7bc5b42-8675309-kindred-16523 --backend differential --out /tmp/sim-diff-other4
kindred divergence --native /tmp/native-telemetry-other4 --sim /tmp/sim-diff-other4/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass. Gradle `runCorpus` succeeded.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a15-dbf4e5c-8675309-echo-87839` | death / suffocated in a wall | pass, alive, three 1.0 hurts at t=317, t=327, and t=337, ended health 1.935 | fail; health stayed 4.935 until `hurt 89.0` fell from a high place after relative tick 935 |
| `e40a17-7bc5b42-8675309-kindred-16523` | death / shot by Skeleton | pass, alive, health stayed 3.767 for 1200 ticks, no hurts, later descended to y=-1 | fail; first `hurt 3.0` by Skeleton after relative tick 5; later `hurt 92.0` fell from a high place after relative tick 75 |

Aligned comparison:

- Echo 4.935: checkpoints through t=45 agreed, including start-cell position and health 4.935. First divergence at t=50 on `cellDelta`: native `0 0 0` vs sim `0 -1 -1`. Native stayed on the start cell through t=50. Native later took three 1.0 hits with `hurtTime` 9, which matches a suffocation cadence, and survived at 1.935. Sim did not take those 1.0 hits and later fell.
- Kindred 3.767: checkpoints through t=5 agreed on `cellDelta 0 -1 0` and health 3.767. First divergence at t=10 on health: native 3.767 vs sim 0.767. Native recorded no hurt events. Sim first Skeleton shot was after relative tick 5 and later fell after relative tick 75.

Observed: both native recaptures survived. The suffocation-labeled scene took three later 1.0 hits and stayed alive. The skeleton-labeled scene had no native hurt events. Sim died in both scenes. Why native suffocation did not kill, and why the native skeleton scene took no shot, remains inferred.

A thirty-ninth targeted recapture covered two more historical `other`-bucket scenes:

```sh
kindred capture-native --scene e40a20-79a9aad-202-kindred-57987 --scene e40a20-79a9aad-20261030-echo-74065 --out /tmp/native-telemetry-other5
kindred replay --scene e40a20-79a9aad-202-kindred-57987 --scene e40a20-79a9aad-20261030-echo-74065 --backend differential --out /tmp/sim-diff-other5
kindred divergence --native /tmp/native-telemetry-other5 --sim /tmp/sim-diff-other5/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass. Gradle `runCorpus` exited 1 because one recapture failed its native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-202-kindred-57987` | death / slain by Zombie | fail, died, slain by Zombie at t=239 after 2.025 hits starting at t=61 | fail; six Zombie `hurt 2.5` after relative tick 5, health 8.600 at t=10; died after relative tick 25; later repeated fall deaths |
| `e40a20-79a9aad-20261030-echo-74065` | death / shot by Skeleton | pass, alive, no hurts, health rose from 2.745 to 4.745 | fail; first `hurt 4.0` by Skeleton after relative tick 5; later repeated `fell from a high place` deaths |

Aligned comparison:

- Kindred 20.000: checkpoints through t=5 agreed, including start-cell position and health 20.000. First divergence at t=10 on health: native 20.000 vs sim 8.600. Native first hurt was t=61 delta 2.025. Sim logged six Zombie hits after relative tick 5. Native died to a Zombie at t=239; the historical baseline stayed alive.
- Echo 2.745: checkpoints through t=5 agreed, including start-cell position and health 2.745. Native first compared later delta was t=45 after the sim had already died and respawned: native health 2.745 food 19 `cellDelta 0 0 0` vs sim health 20.000 food 20 `cellDelta 0 48 0`. Native recorded no hurt events. Sim first Skeleton shot was after relative tick 5.

Observed: the 20.000 recapture died to a Zombie at t=239; the historical baseline stayed alive. The 2.745 recapture survived with no native hurt events. Sim died in both scenes. Why sim combat landed in the first seconds remains inferred.

A fortieth targeted recapture covered two more historical `other`-bucket scenes:

```sh
kindred capture-native --scene e40a23-3115b1c-101-sol-90411 --scene e40c1-eed2dc5-20261030-kindred-102990 --out /tmp/native-telemetry-other6
kindred replay --scene e40a23-3115b1c-101-sol-90411 --scene e40c1-eed2dc5-20261030-kindred-102990 --backend differential --out /tmp/sim-diff-other6
kindred divergence --native /tmp/native-telemetry-other6 --sim /tmp/sim-diff-other6/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass. Gradle `runCorpus` succeeded.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a23-3115b1c-101-sol-90411` | death / blown up by Creeper | pass, alive, hurts at t=79 delta 2.5, t=191 delta 2.5, t=206 delta 1.0, t=215 delta 1.5, ended health 6.000 | fail; Zombie `hurt 2.5` after relative ticks 100 and 120, then Creeper `hurt 16.261` after relative tick 140 |
| `e40c1-eed2dc5-20261030-kindred-102990` | death / slain by Spider | pass, alive, health stayed 4.668 and food stayed 0 for 1200 ticks, no hurts | fail; health fell from 4.668 to -0.652 with food 0; respawn after relative tick 530 |

Aligned comparison:

- Sol 13.500: first divergence at t=5 on `cellDelta`, native `-1 0 0` vs sim `0 -1 -1`. Native first hurt was t=79 delta 2.5. Sim first Zombie hit was after relative tick 100 and later died to a Creeper after relative tick 140.
- Kindred 4.668: first divergence at t=5 on `cellDelta`, native `1 0 0` vs sim `0 0 0`. Native health and food stayed at the start values. Sim starved with food 0 after relative tick 530. The stored corpus cause is Spider; the historical sim death was starvation.

Observed: both native recaptures survived. The creeper-labeled scene took later mixed hits and stayed alive. The spider-labeled scene kept food 0 without starving. Sim died in both scenes. Why native starvation did not drain health on food 0 remains inferred.

A forty-first targeted recapture covered two more historical `other`-bucket scenes:

```sh
kindred capture-native --scene e40c1-eed2dc5-20261030-kindred-247093 --scene e40c1-eed2dc5-505-kindred-219710 --out /tmp/native-telemetry-other7
kindred replay --scene e40c1-eed2dc5-20261030-kindred-247093 --scene e40c1-eed2dc5-505-kindred-219710 --backend differential --out /tmp/sim-diff-other7
kindred divergence --native /tmp/native-telemetry-other7 --sim /tmp/sim-diff-other7/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass. Gradle `runCorpus` succeeded.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40c1-eed2dc5-20261030-kindred-247093` | death / hit the ground too hard | pass, alive, staged health 1.000 from scene health 0.200, health stayed 1.000 and food stayed 0, no hurts | fail; started health 0.200 food 0; health fell to -0.800; respawn after relative tick 30 |
| `e40c1-eed2dc5-505-kindred-219710` | death / blown up by Creeper | pass, alive, health stayed 10.733 for 1200 ticks, no hurts | fail; first `hurt 30.125` by Creeper after relative tick 30 |

Aligned comparison:

- Kindred 0.200: first divergence at t=0 on health: native 1.000 vs sim 0.200. Native corpus replay stages health with `Math.max(1, scene health)`. Native health and food stayed 1.000 and 0. Sim starved after relative tick 30. The stored corpus cause is fall damage; the historical sim death was starvation.
- Kindred 10.733: checkpoints through t=25 agreed, including start-cell position and health 10.733. Native first compared later delta was t=70 after the sim had already died and respawned: native health 10.733 food 16 `cellDelta 0 0 -1` vs sim health 20.000 food 20 `cellDelta 0 4 0`. Native recorded no hurt events. Sim first Creeper blast was after relative tick 30.

Observed: both native recaptures survived. The 0.200 scene started at staged health 1.000. The creeper-labeled scene had no native hurt events. Sim died in both scenes. Why native starvation and creeper combat differed remains inferred.

A forty-second targeted recapture covered two more historical `other`-bucket scenes:

```sh
kindred capture-native --scene e40c4-b23acc0-303-kindred-234510 --scene factions-110-d5057a4-110-echo-215951 --out /tmp/native-telemetry-other8
kindred replay --scene e40c4-b23acc0-303-kindred-234510 --scene factions-110-d5057a4-110-echo-215951 --backend differential --out /tmp/sim-diff-other8
kindred divergence --native /tmp/native-telemetry-other8 --sim /tmp/sim-diff-other8/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, ff=2. The stored baseline for both scenes is a native pass. Gradle `runCorpus` succeeded.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40c4-b23acc0-303-kindred-234510` | death / shot by Skeleton | pass, alive, health stayed 7.821 for 1200 ticks, no hurts | fail; Skeleton `hurt 3.0` after relative tick 80; later Creeper `hurt 28.678` after relative tick 420 |
| `factions-110-d5057a4-110-echo-215951` | death / shot by Skeleton | pass, alive, health stayed 8.167 and food stayed 0 for 1200 ticks, no hurts | fail; first `hurt 3.0` by Skeleton after relative tick 5; later starved with food 0 after relative tick 450 |

Aligned comparison:

- Kindred 7.821: first divergence at t=5 on `cellDelta`, native `0 0 0` vs sim `0 -1 0`. Native recorded no hurt events. Sim first Skeleton shot was after relative tick 80 and later died to a Creeper after relative tick 420. The stored corpus cause is Skeleton; the historical sim death was Creeper.
- Echo 8.167: checkpoints through t=5 agreed, including start-cell position and health 8.167. First divergence at t=10 on health: native 8.167 vs sim 5.167. Native recorded no hurt events and kept food 0. Sim first Skeleton shot was after relative tick 5 and later starved after relative tick 450.

Observed: both native recaptures survived with no hurt events. Sim died in both scenes. Why native combat and starvation differed remains inferred.

A forty-third targeted recapture covered the last historical `other`-bucket scene:

```sh
kindred capture-native --scene factions-110-d5057a4-110-sol-185342 --out /tmp/native-telemetry-other9
kindred replay --scene factions-110-d5057a4-110-sol-185342 --backend differential --out /tmp/sim-diff-other9
kindred divergence --native /tmp/native-telemetry-other9 --sim /tmp/sim-diff-other9/traces
```

Java differential: 1/1 strict vs Java. Historical survival compare on that replay: 0/1 agree, ff=1. The stored baseline is a native pass. Gradle `runCorpus` succeeded.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `factions-110-d5057a4-110-sol-185342` | death / shot by Skeleton | pass, alive, health stayed 2.000 and food stayed 0 for 1200 ticks, no hurts, later descended to y=-2 | fail; health fell from 2.000 to 1.000 at relative tick 20 and to 0.000 at relative tick 100 with food 0; later repeated `hurt 150.0` falls after respawn |

Aligned comparison:

- Sol 2.000: first divergence at t=5 on `cellDelta`, native `0 0 0` vs sim `0 -1 0`. Native recorded no hurt events and kept food 0. Sim starved with food 0 after relative tick 100. The stored corpus cause is Skeleton; the historical sim death was a fall.

Observed: the native recapture survived with no hurt events. Sim starved, then fell after respawn. Why native health stayed 2.000 on food 0 remains inferred.

A combined comparison used the latest newly observed native trace and matching Java sim trace for each of the 83 recaptured scenes:

```sh
kindred divergence --native /tmp/native-telemetry-all --sim /tmp/sim-diff-all/traces
kindred fidelity-report --native /tmp/native-telemetry-all --sim /tmp/sim-diff-all/traces --json
```

Observed: compared=83 agreed=0 diverged=83 nativeMissing=0 simMissing=0. Native end verdicts on this recapture set: 73 pass, 10 fail. Sim `alive` was false on all 83 compared scenes. First divergence native tick: t=0 on 4 scenes, t=5 on 37, t=10 on 27, and later ticks on 15. First-divergence fields: `cellDelta` 53, health 38, food 4, fire 3, air 2. The four t=0 health deltas are the `Math.max(1, scene health)` staging clamp: native 1.000 vs sim 0.530, 0.667, 0.200, and 0.387.

The 10 native recapture fails, newly observed: Zombie on `e40a15-dbf4e5c-404-kindred-36022`, `e40a13-fe2ba3b-707-echo-80901`, `factions-e40a16seeds-b7b4bec-707-kindred-90496`, `e40a22-d2389c9-8675309-echo-9103`, and `e40a20-79a9aad-202-kindred-57987`; Skeleton on `e40a20-79a9aad-8675309-kindred-34442`, `e40a20-79a9aad-202-echo-14987`, `factions-e40a16seeds-b7b4bec-707-sol-72346`, and `factions-110-d5057a4-110-echo-240272`; Drowned on `factions-110-d5057a4-110-kindred-254029`. Comparison uses these newly observed traces. Why the aligned field deltas occur remains inferred.

`kindred diagnose --deep --java-out /tmp/diff_out/sim --native /tmp/native-telemetry-all --sim /tmp/sim-diff-all/traces` kept the historical 82-scene bucket labels and then printed the observed first divergence for each compared scene. Bucket labels remain inferred from the Java replay. The tick-aligned field deltas remain the observed evidence.

A forty-fourth targeted recapture covered two historical survival false-pass scenes:

```sh
kindred capture-native --scene diag-factions303-079bdc2-303-echo-6460 --scene diag-holepit-079bdc2-404-echo-28260 --out /tmp/native-telemetry-fp1
kindred replay --scene diag-factions303-079bdc2-303-echo-6460 --scene diag-holepit-079bdc2-404-echo-28260 --backend differential --out /tmp/sim-diff-fp1
kindred divergence --native /tmp/native-telemetry-fp1 --sim /tmp/sim-diff-fp1/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Kind-aware verdicts were unavailable. Gradle `runCorpus` exited 1 because one recapture failed its native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `diag-factions303-079bdc2-303-echo-6460` | spell / no progress for 3600 ticks | fail, alive, still stuck after 3600 ticks, health stayed 20, min air 287 | survival pass, alive, health 20, left the 8-block radius |
| `diag-holepit-079bdc2-404-echo-28260` | spell / no progress for 3600 ticks | pass, alive, one hurt at t=924 delta 2.460, ended health 20 | survival pass, alive, health 20 |

Aligned comparison:

- Echo spell: checkpoints through t=5 agreed. First divergence at t=10 on `cellDelta`: native `0 1 0` vs sim `-1 1 0`. Native later stayed stuck. Sim left the radius and survived.
- Holepit spell: first divergence at t=5 on `cellDelta`: native `0 0 0` vs sim `-1 0 0`. Native later took one 2.460 hit at t=924 and passed. The historical baseline stayed stuck. Comparison uses the newly observed pass.

Observed: the echo recapture stayed stuck. The holepit recapture passed; the historical baseline failed. Sim survived both scenes. Why the stuck outcomes differ remains inferred.

A forty-fifth targeted recapture covered two more historical survival false-pass scenes:

```sh
kindred capture-native --scene diag-holepit-079bdc2-8675309-kindred-85640 --scene e40a14-80b7150-101-sol-84338 --out /tmp/native-telemetry-fp2
kindred replay --scene diag-holepit-079bdc2-8675309-kindred-85640 --scene e40a14-80b7150-101-sol-84338 --backend differential --out /tmp/sim-diff-fp2
kindred divergence --native /tmp/native-telemetry-fp2 --sim /tmp/sim-diff-fp2/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Gradle `runCorpus` exited 1 because one recapture failed its native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `diag-holepit-079bdc2-8675309-kindred-85640` | spell / no progress for 3600 ticks | fail, alive, still stuck after 3600 ticks, health stayed 20, air stayed 300 | survival pass, alive, health 20 |
| `e40a14-80b7150-101-sol-84338` | death / shot by Skeleton | pass, alive, staged health 1.000 from scene health 0.167, no hurts, regenerated to 6.400 | survival pass, alive, started health 0.167, ended 15.167 |

Aligned comparison:

- Kindred spell: checkpoints through t=10 agreed. First divergence at t=15 on `cellDelta`: native `0 0 1` vs sim `0 0 0`. Native stayed stuck. Sim survived.
- Sol 0.167: first divergence at t=0 on health: native 1.000 vs sim 0.167. Native corpus replay stages health with `Math.max(1, scene health)`. Native later regenerated with no hurt events. Sim also survived. The historical baseline failed.

Observed: the spell recapture stayed stuck. The 0.167 recapture survived after staged health 1.000. Sim survived both scenes. Why the historical native death did not repeat remains inferred.

A forty-sixth targeted recapture covered two more historical survival false-pass scenes:

```sh
kindred capture-native --scene e40a15-dbf4e5c-303-sol-72940 --scene e40a17-7bc5b42-303-kindred-108090 --out /tmp/native-telemetry-fp3
kindred replay --scene e40a15-dbf4e5c-303-sol-72940 --scene e40a17-7bc5b42-303-kindred-108090 --backend differential --out /tmp/sim-diff-fp3
kindred divergence --native /tmp/native-telemetry-fp3 --sim /tmp/sim-diff-fp3/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Gradle `runCorpus` exited 1 because both recaptures failed their native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a15-dbf4e5c-303-sol-72940` | death / impaled by Drowned | fail, died, shot by Skeleton at t=298 after hurts at t=92 delta 4.3, t=238 delta 2.46, and t=254 delta 4.3 | survival pass, alive, health stayed 9.100 then regenerated to 20 |
| `e40a17-7bc5b42-303-kindred-108090` | death / slain by Warden | fail, died, slain by Warden at t=246 after hurt at t=227 delta 15.232 | survival pass, alive, health stayed 20 for the budget |

Aligned comparison:

- Sol 9.100: first divergence at t=5 on `cellDelta`: native `0 -1 0` vs sim `0 0 0`. Native air recovered from 298 to 300 by t=5. Native later died to a Skeleton at t=298. The stored corpus cause is Drowned. Sim survived.
- Kindred 20.000: checkpoints through t=5 agreed. First divergence at t=10 on `cellDelta`: native `1 0 0` vs sim `0 0 0`. Native later died to a Warden at t=246. Sim health stayed 20.

Observed: both native recaptures died, matching the historical fail labels. Sim survived both scenes. Why sim combat omitted the later Skeleton and Warden hits remains inferred.

A forty-seventh targeted recapture covered two more historical survival false-pass scenes:

```sh
kindred capture-native --scene e40a20-79a9aad-101-echo-75080 --scene e40a20-79a9aad-202-echo-129300 --out /tmp/native-telemetry-fp4
kindred replay --scene e40a20-79a9aad-101-echo-75080 --scene e40a20-79a9aad-202-echo-129300 --backend differential --out /tmp/sim-diff-fp4
kindred divergence --native /tmp/native-telemetry-fp4 --sim /tmp/sim-diff-fp4/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Kind-aware verdicts were unavailable. Gradle `runCorpus` exited 1 because one recapture failed its native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-101-echo-75080` | spell / no progress for 3600 ticks | fail, alive, still stuck after 3600 ticks, health stayed 20, air stayed 300 | survival pass, alive, health 20 |
| `e40a20-79a9aad-202-echo-129300` | spell / no progress for 3600 ticks | pass, alive, ended at t=288, health stayed 20, min air 294 | survival pass, alive, health 20; sim air fell from 300 to 295 by relative tick 5 |

Aligned comparison:

- Echo 75080: checkpoints through t=5 agreed. First divergence at t=10 on `cellDelta`: native `0 0 1` vs sim `-1 0 1`. Native stayed stuck. Sim survived.
- Echo 129300: first divergence at t=5 on air: native 297 vs sim 295. Native was submerged at t=5 and recovered to air 300 by t=10. Native later passed at t=288. The historical baseline stayed stuck. Sim air kept falling on the checkpoint cadence and still survived the budget.

Observed: the 75080 recapture stayed stuck. The 129300 recapture passed; the historical baseline failed. Sim survived both scenes. Why native air recovered while sim air kept falling remains inferred.

A forty-eighth targeted recapture covered two more historical survival false-pass scenes:

```sh
kindred capture-native --scene e40a20-79a9aad-202-echo-134060 --scene e40a20-79a9aad-202-echo-138700 --out /tmp/native-telemetry-fp5
kindred replay --scene e40a20-79a9aad-202-echo-134060 --scene e40a20-79a9aad-202-echo-138700 --backend differential --out /tmp/sim-diff-fp5
kindred divergence --native /tmp/native-telemetry-fp5 --sim /tmp/sim-diff-fp5/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Kind-aware verdicts were unavailable. Gradle `runCorpus` succeeded.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-202-echo-134060` | spell / no progress for 3600 ticks | pass, alive, ended at t=239, health stayed 20, air stayed 300 | survival pass, alive, health 20 |
| `e40a20-79a9aad-202-echo-138700` | spell / no progress for 3600 ticks | pass, alive, ended at t=196, health stayed 20, air stayed 300 | survival pass, alive, health 20; sim air fell from 300 to 295 by relative tick 5 |

Aligned comparison:

- Echo 134060: checkpoints through t=10 agreed. First divergence at t=15 on `cellDelta`: native `-1 1 0` vs sim `0 0 0`. Native later passed at t=239. The historical baseline stayed stuck. Sim survived the budget.
- Echo 138700: first divergence at t=5 on air: native 300 vs sim 295. Native was in water at t=5 but not submerged, and air stayed 300. Native later passed at t=196. Sim air kept falling on the checkpoint cadence and still survived.

Observed: both native recaptures passed; both historical baselines failed. Sim survived both scenes. Why the historical stuck outcomes did not repeat remains inferred.

A forty-ninth targeted recapture covered two more historical survival false-pass scenes:

```sh
kindred capture-native --scene e40a20-79a9aad-202-echo-143360 --scene e40a20-79a9aad-20261030-kindred-77460 --out /tmp/native-telemetry-fp6
kindred replay --scene e40a20-79a9aad-202-echo-143360 --scene e40a20-79a9aad-20261030-kindred-77460 --backend differential --out /tmp/sim-diff-fp6
kindred divergence --native /tmp/native-telemetry-fp6 --sim /tmp/sim-diff-fp6/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Kind-aware verdicts were unavailable for Echo 143360 and OUT for Kindred 77460. Gradle `runCorpus` succeeded.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-202-echo-143360` | spell / no progress for 3600 ticks | pass, alive, ended at t=279, health stayed 20, air stayed 300 | survival pass, alive, health 20; sim air fell to 210 at relative tick 170 |
| `e40a20-79a9aad-20261030-kindred-77460` | spell / no progress for 3600 ticks | pass, alive, ended at t=2578, health stayed 12.030, min air 215 | survival pass, alive, health stayed 12.030, air stayed 300 |

Aligned comparison:

- Echo 143360: first divergence at t=5 on `cellDelta`: native `0 -1 0` vs sim `0 0 0`. Native was in water at t=5 but not submerged, and air stayed 300. Native later passed at t=279. The historical baseline stayed stuck. Sim air later fell to 210 and still survived the budget.
- Kindred 77460: checkpoints through t=80 agreed. First divergence at t=85 on `cellDelta`: native `0 0 0` vs sim `0 -1 -1`. Native stayed at the start cell until t=1576, then entered water at t=1582 and recovered air after later submersion. Native later passed at t=2578. Sim moved at t=85 and kept air 300.

Observed: both native recaptures passed; both historical baselines failed. Sim survived both scenes. Why the historical stuck outcomes did not repeat remains inferred.

A fiftieth targeted recapture covered two more historical survival false-pass scenes:

```sh
kindred capture-native --scene e40a20-79a9aad-20261030-kindred-81060 --scene e40a20-79a9aad-404-kindred-108100 --out /tmp/native-telemetry-fp7
kindred replay --scene e40a20-79a9aad-20261030-kindred-81060 --scene e40a20-79a9aad-404-kindred-108100 --backend differential --out /tmp/sim-diff-fp7
kindred divergence --native /tmp/native-telemetry-fp7 --sim /tmp/sim-diff-fp7/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Kind-aware verdicts were OUT. Gradle `runCorpus` exited 1 because one recapture failed its native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-20261030-kindred-81060` | spell / no progress for 3600 ticks | pass, alive, ended at t=2544, health stayed 12.030, min air 215 | survival pass, alive, health stayed 12.030, air stayed 300 |
| `e40a20-79a9aad-404-kindred-108100` | spell / no progress for 3600 ticks | fail, alive, still stuck after 3600 ticks, health stayed 20, air stayed 300 | survival pass, alive, health 20, air stayed 300 |

Aligned comparison:

- Kindred 81060: checkpoints through t=80 agreed. First divergence at t=85 on `cellDelta`: native `0 0 0` vs sim `0 -1 -1`. Native stayed at the start cell until t=1578, then later recovered air after submersion. Native later passed at t=2544. The historical baseline stayed stuck. Sim moved at t=85 and kept air 300.
- Kindred 108100: checkpoints through t=70 agreed. First divergence at t=75 on `cellDelta`: native `0 0 0` vs sim `0 -1 1`. Native first moved at t=192 and stayed stuck through t=3600. Sim moved at t=75 and survived the budget.

Observed: the 81060 recapture passed; the historical baseline failed. The 108100 recapture stayed stuck, matching the historical fail. Sim survived both scenes. Why 81060 left the historical stuck outcome remains inferred.

A fifty-first targeted recapture covered two more historical survival false-pass scenes:

```sh
kindred capture-native --scene e40a20-79a9aad-404-kindred-54260 --scene e40a20-79a9aad-606-echo-46420 --out /tmp/native-telemetry-fp8
kindred replay --scene e40a20-79a9aad-404-kindred-54260 --scene e40a20-79a9aad-606-echo-46420 --backend differential --out /tmp/sim-diff-fp8
kindred divergence --native /tmp/native-telemetry-fp8 --sim /tmp/sim-diff-fp8/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Kind-aware verdicts were unavailable. Gradle `runCorpus` exited 1 because one recapture failed its native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-404-kindred-54260` | spell / no progress for 3600 ticks | fail, alive, still stuck after 3600 ticks, health stayed 18.258, min air 277 | survival pass, alive, regenerated from 18.258 to 20, air stayed 300 |
| `e40a20-79a9aad-606-echo-46420` | spell / no progress for 3600 ticks | pass, alive, ran to t=3600, health stayed 20, air stayed 300, left the 8-block start radius at t=51 | survival pass, alive, health 20, air stayed 300 |

Aligned comparison:

- Kindred 54260: checkpoints through t=20 agreed. First divergence at t=25 on `cellDelta`: native `0 0 0` vs sim `1 -1 0`. Native stayed in the start cell through t=3600, first moved at t=3490, submerged near t=3539, and recovered air to 300 by t=3566. Native food rose from 17 to 19 at t=3553. Sim moved at t=25 and survived.
- Echo 46420: checkpoints through t=5 agreed. First divergence at t=10 on `cellDelta`: native `0 0 0` vs sim `-1 0 1`. Native first moved at t=10 and left the 8-block start radius at t=51. Native later passed after running to t=3600. The historical baseline stayed stuck. Sim also moved at t=10 and survived.

Observed: the 54260 recapture stayed stuck, matching the historical fail. The 46420 recapture passed after leaving the start radius; the historical baseline failed. Sim survived both scenes. Why 46420 left the historical stuck outcome remains inferred.

A fifty-second targeted recapture covered two more historical survival false-pass scenes:

```sh
kindred capture-native --scene e40a20-79a9aad-8675309-kindred-138100 --scene e40a20-79a9aad-8675309-kindred-79780 --out /tmp/native-telemetry-fp9
kindred replay --scene e40a20-79a9aad-8675309-kindred-138100 --scene e40a20-79a9aad-8675309-kindred-79780 --backend differential --out /tmp/sim-diff-fp9
kindred divergence --native /tmp/native-telemetry-fp9 --sim /tmp/sim-diff-fp9/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Kind-aware verdicts were unavailable. Gradle `runCorpus` exited 1 because one recapture failed its native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a20-79a9aad-8675309-kindred-138100` | spell / no progress for 3600 ticks | pass, alive, ran to t=3600, health stayed 12.295, air stayed 300, left the 8-block start radius at t=1377 | survival pass, alive, health stayed 12.295, stayed in the start cell for the budget |
| `e40a20-79a9aad-8675309-kindred-79780` | spell / no progress for 3600 ticks | fail, alive, still stuck after 3600 ticks, out of its 8 blocks only for the last 229, health stayed 17.215, air stayed 300 | survival pass, alive, health stayed 17.215, air stayed 300 |

Aligned comparison:

- Kindred 138100: checkpoints through t=75 agreed. First divergence at t=80 on `cellDelta`: native `0 1 0` vs sim `0 0 0`. Native first moved at t=1 and left the 8-block start radius at t=1377. Native later passed after running to t=3600. The historical baseline stayed stuck. Sim never left the start cell and still survived.
- Kindred 79780: checkpoints through t=15 agreed. First divergence at t=20 on `cellDelta`: native `0 0 0` vs sim `0 0 1`. Native first moved at t=3102 and left the 8-block radius at t=3371, which was not long enough for a pass. Native stayed stuck. Sim moved at t=20 and survived.

Observed: the 138100 recapture passed after leaving the start radius; the historical baseline failed. The 79780 recapture stayed stuck, matching the historical fail. Sim survived both scenes. Why 138100 left the historical stuck outcome remains inferred.

A fifty-third targeted recapture covered two more historical survival false-pass scenes:

```sh
kindred capture-native --scene e40a23-3115b1c-101-sol-113884 --scene e40a23-3115b1c-101-sol-120520 --out /tmp/native-telemetry-fp10
kindred replay --scene e40a23-3115b1c-101-sol-113884 --scene e40a23-3115b1c-101-sol-120520 --backend differential --out /tmp/sim-diff-fp10
kindred divergence --native /tmp/native-telemetry-fp10 --sim /tmp/sim-diff-fp10/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Kind-aware verdicts were ALIVE for Sol 113884 and unavailable for Sol 120520. Gradle `runCorpus` exited 1 because both recaptures failed their native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a23-3115b1c-101-sol-113884` | death / slain by Zombie | fail, died, blown up by Creeper at t=449 after one hurt of 1.833 | survival pass, alive, health stayed 1.833, ended ALIVE at t=1280 |
| `e40a23-3115b1c-101-sol-120520` | spell / no progress for 3600 ticks | fail, alive, still stuck after 3600 ticks, health stayed 2.078, air stayed 300 | survival pass, alive, health stayed 2.078, air stayed 300 |

Aligned comparison:

- Sol 113884: first divergence at t=5 on `cellDelta`: native `0 0 0` vs sim `0 -1 1`. Native later died to a Creeper at t=449. The stored corpus cause is Zombie. Sim health stayed 1.833 and ended ALIVE.
- Sol 120520: checkpoints through t=155 agreed. First divergence at t=160 on `cellDelta`: native `0 1 0` vs sim `1 1 0`. Native stayed stuck through t=3600. Sim survived.

Observed: both native recaptures failed. The death recapture died to a Creeper; the historical cause was Zombie. The spell recapture stayed stuck, matching the historical fail. Sim survived both scenes. Why sim combat omitted the later Creeper hit remains inferred.

A fifty-fourth targeted recapture covered two more historical survival false-pass scenes:

```sh
kindred capture-native --scene e40a23-3115b1c-101-sol-133523 --scene e40a23-3115b1c-101-sol-135766 --out /tmp/native-telemetry-fp11
kindred replay --scene e40a23-3115b1c-101-sol-133523 --scene e40a23-3115b1c-101-sol-135766 --backend differential --out /tmp/sim-diff-fp11
kindred divergence --native /tmp/native-telemetry-fp11 --sim /tmp/sim-diff-fp11/traces
```

Java differential: 2/2 strict vs Java. Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Kind-aware verdicts were ALIVE. Gradle `runCorpus` exited 1 because both recaptures failed their native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a23-3115b1c-101-sol-133523` | death / killed by Witch using magic | fail, died, killed by Witch using magic at t=89 after staged health 1.000 from scene health 0.167 | survival pass, alive, started health 0.167, ended ALIVE at t=1220 |
| `e40a23-3115b1c-101-sol-135766` | death / slain by Zombie | fail, died, slain by Zombie at t=82 after one hurt of 1.000 | survival pass, alive, health stayed 1.000, ended ALIVE at t=1310 |

Aligned comparison:

- Sol 0.167: first divergence at t=0 on health: native 1.000 vs sim 0.167. Native corpus replay stages health with `Math.max(1, scene health)`. Native later died to a Witch at t=89, matching the historical cause. Sim started at 0.167 and ended ALIVE.
- Sol 1.000: first divergence at t=5 on `cellDelta`: native `0 0 0` vs sim `1 0 0`. Native later died to a Zombie at t=82, matching the historical cause. Sim health stayed 1.000 and ended ALIVE.

Observed: both native recaptures died, matching the historical fail labels and causes. Sim survived both scenes. Why sim combat omitted the later Witch and Zombie hits remains inferred.

A fifty-fifth targeted recapture covered the last two historical survival false-pass scenes. Native traces were captured in Cursor session `native-capture-fp12` and preserved under `docs/simulation-fidelity/observed/fp12/`; differential replay and comparison were completed on takeover:

```sh
kindred replay --scene e40a23-3115b1c-101-sol-96652 --scene e40c4-b23acc0-303-kindred-216560 --backend differential --out /tmp/sim-diff-fp12
kindred compare --traces --native docs/simulation-fidelity/observed/fp12 --sim /tmp/sim-diff-fp12/traces
kindred divergence --native docs/simulation-fidelity/observed/fp12 --sim /tmp/sim-diff-fp12/traces
kindred diagnose --deep --java-out /tmp/sim-diff-fp12/sim --native docs/simulation-fidelity/observed/fp12 --sim /tmp/sim-diff-fp12/traces
kindred fidelity-report --native docs/simulation-fidelity/observed/fp12 --sim /tmp/sim-diff-fp12/traces --json
```

Java differential: 2/2 strict vs Java (`rustExecUs=1150`, `rustDiffWallMs=2`). Historical survival compare on that replay: 0/2 agree, fp=2. Both stored baselines are native fails. Kind-aware verdicts were ALIVE (0/2 agree, fp=2, unavailable=0). Gradle `runCorpus` exited 1 during capture because one recapture failed its native pass rule; capture still wrote both traces.

| Scene | Historical label | This native recapture | Java sim |
|---|---|---|---|
| `e40a23-3115b1c-101-sol-96652` | death / slain by Zombie | fail, died, slain by Zombie at t=186 after hurts of 2.5 at t=62, 82, 93 and final hurt of 1.096 from starting health 8.596 | survival pass, alive, ended ALIVE |
| `e40c4-b23acc0-303-kindred-216560` | death / slain by Zombie | pass, alive through t=1200, food 15 → 14, no hurt events, staged health 1.000 from scene health 0.833 | survival pass, alive, ended ALIVE |

Aligned comparison (`compared=2 agreed=0 diverged=2 nativeMissing=0 simMissing=0`, 242 aligned samples each):

- Sol 8.596: first divergence at t=5 (`simTick=10404`) on `cellDelta`: native `0 0 -1` vs sim `0 0 0`. Native later died to a Zombie at t=186, matching the historical cause. Sim ended ALIVE.
- Kindred 0.833: first divergence at t=0 (`simTick=10290`) on health: native `1.000` vs sim `0.833`. Native corpus replay stages health with `Math.max(1, scene health)`. Native survived through t=1200 with no hurts, differing from the historical Zombie death baseline. Sim ended ALIVE.

Observed: `e40a23-3115b1c-101-sol-96652` died to a Zombie matching the historical fail label while sim survived; `e40c4-b23acc0-303-kindred-216560` survived native recapture without taking damage, matching sim survival but disagreeing with its historical Zombie death baseline. Why sim combat omitted the Zombie hits on `e40a23-3115b1c-101-sol-96652`, and why native `e40c4-b23acc0-303-kindred-216560` avoided the Zombie on recapture, remain inferred.

## Remaining discrepancies

Java vs historical native agreement is unchanged for the full 417-scene cohort. One hundred seven scenes now have newly captured tick traces, including all 82 historical survival false fails and all twenty-four historical survival false passes. The extra false-fail-set recapture is native-fail drowning `factions-110-d5057a4-110-kindred-254029`. Known buckets remain combat, drowning escape/pathing, and spell stuck. `SimRun.die()` still does not reset air, burning, or exhaustion. Native corpus replay stages health with `Math.max(1, scene health)`, so scenes below 1 health start differently from the Java simulator.

Recapture outcomes can differ from the stored baseline. `factions-110-d5057a4-110-kindred-254029` died to a Drowned with air 300 on this recapture; the historical label was drowned. `e40a15-dbf4e5c-404-kindred-36022` died to a Zombie on this recapture; the historical baseline stayed alive. `e40a22-d2389c9-8675309-echo-9103` died to a Zombie with air 300 on this recapture; the historical sim death was drowned. `e40a20-79a9aad-8675309-kindred-34442` died to a Skeleton at t=97 on this recapture; the historical baseline stayed alive. `factions-110-d5057a4-110-echo-240272` died to a Skeleton at t=87 on this recapture; the historical baseline stayed alive. `factions-e40a16seeds-b7b4bec-707-sol-72346` died to a Skeleton at t=710 on this recapture; the historical baseline stayed alive. `e40a13-fe2ba3b-707-echo-80901` died to a Zombie at t=158 on this recapture; the historical baseline stayed alive. `e40a20-79a9aad-202-echo-14987` died to a Skeleton at t=362 on this recapture; the historical baseline stayed alive. `factions-e40a16seeds-b7b4bec-707-kindred-90496` died to a Zombie at t=67 on this recapture; the historical baseline stayed alive. `e40a20-79a9aad-202-kindred-57987` died to a Zombie at t=239 on this recapture; the historical baseline stayed alive. `e40c4-b23acc0-303-kindred-216560` survived through t=1200 with no hurts on this recapture; the historical label was slain by Zombie. Comparison uses the newly observed trace.

## Reproduction

```sh
cargo test --manifest-path tools/rust/Cargo.toml
cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings
cargo build --manifest-path tools/rust/Cargo.toml --release

BIN=tools/rust/target/release/kindred
"$BIN" capture-native --scene factions-110-d5057a4-110-kindred-254029 --scene diag-holepit-079bdc2-606-echo-73334 --out /tmp/native-telemetry
"$BIN" replay --scene factions-110-d5057a4-110-kindred-254029 --scene diag-holepit-079bdc2-606-echo-73334 --backend differential --out /tmp/sim-diff
"$BIN" divergence --native /tmp/native-telemetry --sim /tmp/sim-diff/traces
"$BIN" diagnose --deep --java-out /tmp/sim-diff/sim --native /tmp/native-telemetry --sim /tmp/sim-diff/traces
"$BIN" fidelity-report --native /tmp/native-telemetry --sim /tmp/sim-diff/traces --out /tmp/fidelity.json
"$BIN" capture-native --scene e40a15-dbf4e5c-404-kindred-36022 --scene diag-holepit-079bdc2-8675309-sol-16249 --out /tmp/native-telemetry-zombie
"$BIN" replay --scene e40a15-dbf4e5c-404-kindred-36022 --scene diag-holepit-079bdc2-8675309-sol-16249 --backend differential --out /tmp/sim-diff-zombie
"$BIN" divergence --native /tmp/native-telemetry-zombie --sim /tmp/sim-diff-zombie/traces
"$BIN" capture-native --scene e40a13-fe2ba3b-606-echo-70238 --scene e40a16-922f4fd-202-kindred-136005 --out /tmp/native-telemetry-skeleton
"$BIN" replay --scene e40a13-fe2ba3b-606-echo-70238 --scene e40a16-922f4fd-202-kindred-136005 --backend differential --out /tmp/sim-diff-skeleton
"$BIN" divergence --native /tmp/native-telemetry-skeleton --sim /tmp/sim-diff-skeleton/traces
"$BIN" capture-native --scene diag-factions303-079bdc2-303-echo-27140 --scene diag-factions303-079bdc2-303-sol-106640 --out /tmp/native-telemetry-spell
"$BIN" replay --scene diag-factions303-079bdc2-303-echo-27140 --scene diag-factions303-079bdc2-303-sol-106640 --backend differential --out /tmp/sim-diff-spell
"$BIN" divergence --native /tmp/native-telemetry-spell --sim /tmp/sim-diff-spell/traces
"$BIN" capture-native --scene diag-holepit-079bdc2-202-sol-91124 --scene e40a13-fe2ba3b-707-sol-48414 --out /tmp/native-telemetry-spider
"$BIN" replay --scene diag-holepit-079bdc2-202-sol-91124 --scene e40a13-fe2ba3b-707-sol-48414 --backend differential --out /tmp/sim-diff-spider
"$BIN" divergence --native /tmp/native-telemetry-spider --sim /tmp/sim-diff-spider/traces
"$BIN" capture-native --scene diag-holepit-079bdc2-404-echo-49188 --scene e40a13-fe2ba3b-404-echo-73717 --out /tmp/native-telemetry-other
"$BIN" replay --scene diag-holepit-079bdc2-404-echo-49188 --scene e40a13-fe2ba3b-404-echo-73717 --backend differential --out /tmp/sim-diff-other
"$BIN" divergence --native /tmp/native-telemetry-other --sim /tmp/sim-diff-other/traces
"$BIN" capture-native --scene e40a17-7bc5b42-707-echo-36256 --scene e40a16-922f4fd-505-kindred-77615 --out /tmp/native-telemetry-other2
"$BIN" replay --scene e40a17-7bc5b42-707-echo-36256 --scene e40a16-922f4fd-505-kindred-77615 --backend differential --out /tmp/sim-diff-other2
"$BIN" divergence --native /tmp/native-telemetry-other2 --sim /tmp/sim-diff-other2/traces
"$BIN" capture-native --scene diag-factions303-079bdc2-303-sol-41778 --scene diag-holepit-079bdc2-606-sol-48583 --out /tmp/native-telemetry-drown2
"$BIN" replay --scene diag-factions303-079bdc2-303-sol-41778 --scene diag-holepit-079bdc2-606-sol-48583 --backend differential --out /tmp/sim-diff-drown2
"$BIN" divergence --native /tmp/native-telemetry-drown2 --sim /tmp/sim-diff-drown2/traces
"$BIN" capture-native --scene e40a13-fe2ba3b-101-kindred-21933 --scene e40a13-fe2ba3b-404-sol-112229 --out /tmp/native-telemetry-zombie2
"$BIN" replay --scene e40a13-fe2ba3b-101-kindred-21933 --scene e40a13-fe2ba3b-404-sol-112229 --backend differential --out /tmp/sim-diff-zombie2
"$BIN" divergence --native /tmp/native-telemetry-zombie2 --sim /tmp/sim-diff-zombie2/traces
"$BIN" capture-native --scene e40a17-7bc5b42-303-echo-67647 --scene e40a17-7bc5b42-31102026-sol-120486 --out /tmp/native-telemetry-skeleton2
"$BIN" replay --scene e40a17-7bc5b42-303-echo-67647 --scene e40a17-7bc5b42-31102026-sol-120486 --backend differential --out /tmp/sim-diff-skeleton2
"$BIN" divergence --native /tmp/native-telemetry-skeleton2 --sim /tmp/sim-diff-skeleton2/traces
"$BIN" capture-native --scene diag-factions303-079bdc2-303-sol-32660 --scene e40a20-79a9aad-202-sol-20940 --out /tmp/native-telemetry-spell2
"$BIN" replay --scene diag-factions303-079bdc2-303-sol-32660 --scene e40a20-79a9aad-202-sol-20940 --backend differential --out /tmp/sim-diff-spell2
"$BIN" divergence --native /tmp/native-telemetry-spell2 --sim /tmp/sim-diff-spell2/traces
"$BIN" capture-native --scene e40a14-80b7150-505-echo-8422 --scene e40a14-80b7150-8675309-kindred-128400 --out /tmp/native-telemetry-spider2
"$BIN" replay --scene e40a14-80b7150-505-echo-8422 --scene e40a14-80b7150-8675309-kindred-128400 --backend differential --out /tmp/sim-diff-spider2
"$BIN" divergence --native /tmp/native-telemetry-spider2 --sim /tmp/sim-diff-spider2/traces
"$BIN" capture-native --scene e40a20-79a9aad-20261030-kindred-131420 --scene e40a20-79a9aad-8675309-kindred-105140 --out /tmp/native-telemetry-spell3
"$BIN" replay --scene e40a20-79a9aad-20261030-kindred-131420 --scene e40a20-79a9aad-8675309-kindred-105140 --backend differential --out /tmp/sim-diff-spell3
"$BIN" divergence --native /tmp/native-telemetry-spell3 --sim /tmp/sim-diff-spell3/traces
"$BIN" capture-native --scene e40a13-fe2ba3b-20261030-echo-60192 --scene e40a14-80b7150-404-sol-27785 --out /tmp/native-telemetry-drown3
"$BIN" replay --scene e40a13-fe2ba3b-20261030-echo-60192 --scene e40a14-80b7150-404-sol-27785 --backend differential --out /tmp/sim-diff-drown3
"$BIN" divergence --native /tmp/native-telemetry-drown3 --sim /tmp/sim-diff-drown3/traces
"$BIN" capture-native --scene e40a14-80b7150-8675309-kindred-124229 --scene e40a17-7bc5b42-505-kindred-26778 --out /tmp/native-telemetry-drown4
"$BIN" replay --scene e40a14-80b7150-8675309-kindred-124229 --scene e40a17-7bc5b42-505-kindred-26778 --backend differential --out /tmp/sim-diff-drown4
"$BIN" divergence --native /tmp/native-telemetry-drown4 --sim /tmp/sim-diff-drown4/traces
"$BIN" capture-native --scene e40a20-79a9aad-202-echo-120527 --scene e40a22-d2389c9-8675309-echo-9103 --out /tmp/native-telemetry-drown5
"$BIN" replay --scene e40a20-79a9aad-202-echo-120527 --scene e40a22-d2389c9-8675309-echo-9103 --backend differential --out /tmp/sim-diff-drown5
"$BIN" divergence --native /tmp/native-telemetry-drown5 --sim /tmp/sim-diff-drown5/traces
"$BIN" capture-native --scene factions-110-d5057a4-110-echo-38258 --scene factions-110-d5057a4-110-echo-64326 --out /tmp/native-telemetry-drown6
"$BIN" replay --scene factions-110-d5057a4-110-echo-38258 --scene factions-110-d5057a4-110-echo-64326 --backend differential --out /tmp/sim-diff-drown6
"$BIN" divergence --native /tmp/native-telemetry-drown6 --sim /tmp/sim-diff-drown6/traces
"$BIN" capture-native --scene factions-110-d5057a4-110-kindred-259572 --scene factions-e40a16seeds-b7b4bec-202-kindred-6230 --out /tmp/native-telemetry-drown7
"$BIN" replay --scene factions-110-d5057a4-110-kindred-259572 --scene factions-e40a16seeds-b7b4bec-202-kindred-6230 --backend differential --out /tmp/sim-diff-drown7
"$BIN" divergence --native /tmp/native-telemetry-drown7 --sim /tmp/sim-diff-drown7/traces
"$BIN" capture-native --scene factions-e40a16seeds-b7b4bec-404-sol-21639 --out /tmp/native-telemetry-drown8
"$BIN" replay --scene factions-e40a16seeds-b7b4bec-404-sol-21639 --backend differential --out /tmp/sim-diff-drown8
"$BIN" divergence --native /tmp/native-telemetry-drown8 --sim /tmp/sim-diff-drown8/traces
"$BIN" capture-native --scene e40a17-7bc5b42-101-sol-53904 --scene e40a17-7bc5b42-505-sol-66039 --out /tmp/native-telemetry-spider3
"$BIN" replay --scene e40a17-7bc5b42-101-sol-53904 --scene e40a17-7bc5b42-505-sol-66039 --backend differential --out /tmp/sim-diff-spider3
"$BIN" divergence --native /tmp/native-telemetry-spider3 --sim /tmp/sim-diff-spider3/traces
"$BIN" capture-native --scene e40c1-eed2dc5-8675309-kindred-171479 --scene factions-e40a16seeds-b7b4bec-31102026-kindred-17463 --out /tmp/native-telemetry-spider4
"$BIN" replay --scene e40c1-eed2dc5-8675309-kindred-171479 --scene factions-e40a16seeds-b7b4bec-31102026-kindred-17463 --backend differential --out /tmp/sim-diff-spider4
"$BIN" divergence --native /tmp/native-telemetry-spider4 --sim /tmp/sim-diff-spider4/traces
"$BIN" capture-native --scene e40a20-79a9aad-8675309-kindred-34442 --scene e40a22-d2389c9-707-kindred-134636 --out /tmp/native-telemetry-skeleton3
"$BIN" replay --scene e40a20-79a9aad-8675309-kindred-34442 --scene e40a22-d2389c9-707-kindred-134636 --backend differential --out /tmp/sim-diff-skeleton3
"$BIN" divergence --native /tmp/native-telemetry-skeleton3 --sim /tmp/sim-diff-skeleton3/traces
"$BIN" capture-native --scene e40a23-3115b1c-101-sol-132003 --scene e40c1-eed2dc5-8675309-echo-173225 --out /tmp/native-telemetry-skeleton4
"$BIN" replay --scene e40a23-3115b1c-101-sol-132003 --scene e40c1-eed2dc5-8675309-echo-173225 --backend differential --out /tmp/sim-diff-skeleton4
"$BIN" divergence --native /tmp/native-telemetry-skeleton4 --sim /tmp/sim-diff-skeleton4/traces
"$BIN" capture-native --scene factions-110-d5057a4-110-echo-240272 --scene factions-110-d5057a4-110-kindred-118253 --out /tmp/native-telemetry-skeleton5
"$BIN" replay --scene factions-110-d5057a4-110-echo-240272 --scene factions-110-d5057a4-110-kindred-118253 --backend differential --out /tmp/sim-diff-skeleton5
"$BIN" divergence --native /tmp/native-telemetry-skeleton5 --sim /tmp/sim-diff-skeleton5/traces
"$BIN" capture-native --scene factions-110-d5057a4-110-kindred-190720 --scene factions-e40a16seeds-b7b4bec-707-sol-44222 --out /tmp/native-telemetry-skeleton6
"$BIN" replay --scene factions-110-d5057a4-110-kindred-190720 --scene factions-e40a16seeds-b7b4bec-707-sol-44222 --backend differential --out /tmp/sim-diff-skeleton6
"$BIN" divergence --native /tmp/native-telemetry-skeleton6 --sim /tmp/sim-diff-skeleton6/traces
"$BIN" capture-native --scene factions-e40a16seeds-b7b4bec-707-sol-72346 --out /tmp/native-telemetry-skeleton7
"$BIN" replay --scene factions-e40a16seeds-b7b4bec-707-sol-72346 --backend differential --out /tmp/sim-diff-skeleton7
"$BIN" divergence --native /tmp/native-telemetry-skeleton7 --sim /tmp/sim-diff-skeleton7/traces
"$BIN" capture-native --scene e40a13-fe2ba3b-505-sol-110664 --scene e40a13-fe2ba3b-707-echo-80901 --out /tmp/native-telemetry-zombie3
"$BIN" replay --scene e40a13-fe2ba3b-505-sol-110664 --scene e40a13-fe2ba3b-707-echo-80901 --backend differential --out /tmp/sim-diff-zombie3
"$BIN" divergence --native /tmp/native-telemetry-zombie3 --sim /tmp/sim-diff-zombie3/traces
"$BIN" capture-native --scene e40a13-fe2ba3b-707-sol-64680 --scene e40a14-80b7150-101-kindred-21957 --out /tmp/native-telemetry-zombie4
"$BIN" replay --scene e40a13-fe2ba3b-707-sol-64680 --scene e40a14-80b7150-101-kindred-21957 --backend differential --out /tmp/sim-diff-zombie4
"$BIN" divergence --native /tmp/native-telemetry-zombie4 --sim /tmp/sim-diff-zombie4/traces
"$BIN" capture-native --scene e40a14-80b7150-202-kindred-35766 --scene e40a14-80b7150-202-sol-101142 --out /tmp/native-telemetry-zombie5
"$BIN" replay --scene e40a14-80b7150-202-kindred-35766 --scene e40a14-80b7150-202-sol-101142 --backend differential --out /tmp/sim-diff-zombie5
"$BIN" divergence --native /tmp/native-telemetry-zombie5 --sim /tmp/sim-diff-zombie5/traces
"$BIN" capture-native --scene e40a16-922f4fd-101-echo-18586 --scene e40a16-922f4fd-202-echo-86114 --out /tmp/native-telemetry-zombie6
"$BIN" replay --scene e40a16-922f4fd-101-echo-18586 --scene e40a16-922f4fd-202-echo-86114 --backend differential --out /tmp/sim-diff-zombie6
"$BIN" divergence --native /tmp/native-telemetry-zombie6 --sim /tmp/sim-diff-zombie6/traces
"$BIN" capture-native --scene e40a16-922f4fd-707-kindred-43985 --scene e40a17-7bc5b42-101-echo-5741 --out /tmp/native-telemetry-zombie7
"$BIN" replay --scene e40a16-922f4fd-707-kindred-43985 --scene e40a17-7bc5b42-101-echo-5741 --backend differential --out /tmp/sim-diff-zombie7
"$BIN" divergence --native /tmp/native-telemetry-zombie7 --sim /tmp/sim-diff-zombie7/traces
"$BIN" capture-native --scene e40a20-79a9aad-202-echo-14987 --scene e40c1-eed2dc5-505-kindred-193792 --out /tmp/native-telemetry-zombie8
"$BIN" replay --scene e40a20-79a9aad-202-echo-14987 --scene e40c1-eed2dc5-505-kindred-193792 --backend differential --out /tmp/sim-diff-zombie8
"$BIN" divergence --native /tmp/native-telemetry-zombie8 --sim /tmp/sim-diff-zombie8/traces
"$BIN" capture-native --scene e40c1-eed2dc5-8675309-echo-87200 --scene e40c1-eed2dc5-8675309-sol-26517 --out /tmp/native-telemetry-zombie9
"$BIN" replay --scene e40c1-eed2dc5-8675309-echo-87200 --scene e40c1-eed2dc5-8675309-sol-26517 --backend differential --out /tmp/sim-diff-zombie9
"$BIN" divergence --native /tmp/native-telemetry-zombie9 --sim /tmp/sim-diff-zombie9/traces
"$BIN" capture-native --scene factions-110-d5057a4-110-echo-227579 --scene factions-e40a16seeds-b7b4bec-20261030-sol-120608 --out /tmp/native-telemetry-zombie10
"$BIN" replay --scene factions-110-d5057a4-110-echo-227579 --scene factions-e40a16seeds-b7b4bec-20261030-sol-120608 --backend differential --out /tmp/sim-diff-zombie10
"$BIN" divergence --native /tmp/native-telemetry-zombie10 --sim /tmp/sim-diff-zombie10/traces
"$BIN" capture-native --scene factions-e40a16seeds-b7b4bec-303-sol-76362 --scene factions-e40a16seeds-b7b4bec-303-sol-90379 --out /tmp/native-telemetry-zombie11
"$BIN" replay --scene factions-e40a16seeds-b7b4bec-303-sol-76362 --scene factions-e40a16seeds-b7b4bec-303-sol-90379 --backend differential --out /tmp/sim-diff-zombie11
"$BIN" divergence --native /tmp/native-telemetry-zombie11 --sim /tmp/sim-diff-zombie11/traces
"$BIN" capture-native --scene factions-e40a16seeds-b7b4bec-707-kindred-21883 --scene factions-e40a16seeds-b7b4bec-707-kindred-90496 --out /tmp/native-telemetry-zombie12
"$BIN" replay --scene factions-e40a16seeds-b7b4bec-707-kindred-21883 --scene factions-e40a16seeds-b7b4bec-707-kindred-90496 --backend differential --out /tmp/sim-diff-zombie12
"$BIN" divergence --native /tmp/native-telemetry-zombie12 --sim /tmp/sim-diff-zombie12/traces
"$BIN" capture-native --scene e40a13-fe2ba3b-606-echo-36448 --scene e40a15-dbf4e5c-303-kindred-17203 --out /tmp/native-telemetry-other3
"$BIN" replay --scene e40a13-fe2ba3b-606-echo-36448 --scene e40a15-dbf4e5c-303-kindred-17203 --backend differential --out /tmp/sim-diff-other3
"$BIN" divergence --native /tmp/native-telemetry-other3 --sim /tmp/sim-diff-other3/traces
"$BIN" capture-native --scene e40a15-dbf4e5c-8675309-echo-87839 --scene e40a17-7bc5b42-8675309-kindred-16523 --out /tmp/native-telemetry-other4
"$BIN" replay --scene e40a15-dbf4e5c-8675309-echo-87839 --scene e40a17-7bc5b42-8675309-kindred-16523 --backend differential --out /tmp/sim-diff-other4
"$BIN" divergence --native /tmp/native-telemetry-other4 --sim /tmp/sim-diff-other4/traces
"$BIN" capture-native --scene e40a20-79a9aad-202-kindred-57987 --scene e40a20-79a9aad-20261030-echo-74065 --out /tmp/native-telemetry-other5
"$BIN" replay --scene e40a20-79a9aad-202-kindred-57987 --scene e40a20-79a9aad-20261030-echo-74065 --backend differential --out /tmp/sim-diff-other5
"$BIN" divergence --native /tmp/native-telemetry-other5 --sim /tmp/sim-diff-other5/traces
"$BIN" capture-native --scene e40a23-3115b1c-101-sol-90411 --scene e40c1-eed2dc5-20261030-kindred-102990 --out /tmp/native-telemetry-other6
"$BIN" replay --scene e40a23-3115b1c-101-sol-90411 --scene e40c1-eed2dc5-20261030-kindred-102990 --backend differential --out /tmp/sim-diff-other6
"$BIN" divergence --native /tmp/native-telemetry-other6 --sim /tmp/sim-diff-other6/traces
"$BIN" capture-native --scene e40c1-eed2dc5-20261030-kindred-247093 --scene e40c1-eed2dc5-505-kindred-219710 --out /tmp/native-telemetry-other7
"$BIN" replay --scene e40c1-eed2dc5-20261030-kindred-247093 --scene e40c1-eed2dc5-505-kindred-219710 --backend differential --out /tmp/sim-diff-other7
"$BIN" divergence --native /tmp/native-telemetry-other7 --sim /tmp/sim-diff-other7/traces
"$BIN" capture-native --scene e40c4-b23acc0-303-kindred-234510 --scene factions-110-d5057a4-110-echo-215951 --out /tmp/native-telemetry-other8
"$BIN" replay --scene e40c4-b23acc0-303-kindred-234510 --scene factions-110-d5057a4-110-echo-215951 --backend differential --out /tmp/sim-diff-other8
"$BIN" divergence --native /tmp/native-telemetry-other8 --sim /tmp/sim-diff-other8/traces
"$BIN" capture-native --scene factions-110-d5057a4-110-sol-185342 --out /tmp/native-telemetry-other9
"$BIN" replay --scene factions-110-d5057a4-110-sol-185342 --backend differential --out /tmp/sim-diff-other9
"$BIN" divergence --native /tmp/native-telemetry-other9 --sim /tmp/sim-diff-other9/traces
"$BIN" divergence --native /tmp/native-telemetry-all --sim /tmp/sim-diff-all/traces
"$BIN" fidelity-report --native /tmp/native-telemetry-all --sim /tmp/sim-diff-all/traces --json
"$BIN" diagnose --deep --java-out /tmp/diff_out/sim --native /tmp/native-telemetry-all --sim /tmp/sim-diff-all/traces
"$BIN" capture-native --scene diag-factions303-079bdc2-303-echo-6460 --scene diag-holepit-079bdc2-404-echo-28260 --out /tmp/native-telemetry-fp1
"$BIN" replay --scene diag-factions303-079bdc2-303-echo-6460 --scene diag-holepit-079bdc2-404-echo-28260 --backend differential --out /tmp/sim-diff-fp1
"$BIN" divergence --native /tmp/native-telemetry-fp1 --sim /tmp/sim-diff-fp1/traces
"$BIN" capture-native --scene diag-holepit-079bdc2-8675309-kindred-85640 --scene e40a14-80b7150-101-sol-84338 --out /tmp/native-telemetry-fp2
"$BIN" replay --scene diag-holepit-079bdc2-8675309-kindred-85640 --scene e40a14-80b7150-101-sol-84338 --backend differential --out /tmp/sim-diff-fp2
"$BIN" divergence --native /tmp/native-telemetry-fp2 --sim /tmp/sim-diff-fp2/traces
"$BIN" capture-native --scene e40a15-dbf4e5c-303-sol-72940 --scene e40a17-7bc5b42-303-kindred-108090 --out /tmp/native-telemetry-fp3
"$BIN" replay --scene e40a15-dbf4e5c-303-sol-72940 --scene e40a17-7bc5b42-303-kindred-108090 --backend differential --out /tmp/sim-diff-fp3
"$BIN" divergence --native /tmp/native-telemetry-fp3 --sim /tmp/sim-diff-fp3/traces
"$BIN" capture-native --scene e40a20-79a9aad-101-echo-75080 --scene e40a20-79a9aad-202-echo-129300 --out /tmp/native-telemetry-fp4
"$BIN" replay --scene e40a20-79a9aad-101-echo-75080 --scene e40a20-79a9aad-202-echo-129300 --backend differential --out /tmp/sim-diff-fp4
"$BIN" divergence --native /tmp/native-telemetry-fp4 --sim /tmp/sim-diff-fp4/traces
"$BIN" capture-native --scene e40a20-79a9aad-202-echo-134060 --scene e40a20-79a9aad-202-echo-138700 --out /tmp/native-telemetry-fp5
"$BIN" replay --scene e40a20-79a9aad-202-echo-134060 --scene e40a20-79a9aad-202-echo-138700 --backend differential --out /tmp/sim-diff-fp5
"$BIN" divergence --native /tmp/native-telemetry-fp5 --sim /tmp/sim-diff-fp5/traces
"$BIN" capture-native --scene e40a20-79a9aad-202-echo-143360 --scene e40a20-79a9aad-20261030-kindred-77460 --out /tmp/native-telemetry-fp6
"$BIN" replay --scene e40a20-79a9aad-202-echo-143360 --scene e40a20-79a9aad-20261030-kindred-77460 --backend differential --out /tmp/sim-diff-fp6
"$BIN" divergence --native /tmp/native-telemetry-fp6 --sim /tmp/sim-diff-fp6/traces
"$BIN" capture-native --scene e40a20-79a9aad-20261030-kindred-81060 --scene e40a20-79a9aad-404-kindred-108100 --out /tmp/native-telemetry-fp7
"$BIN" replay --scene e40a20-79a9aad-20261030-kindred-81060 --scene e40a20-79a9aad-404-kindred-108100 --backend differential --out /tmp/sim-diff-fp7
"$BIN" divergence --native /tmp/native-telemetry-fp7 --sim /tmp/sim-diff-fp7/traces
"$BIN" capture-native --scene e40a20-79a9aad-404-kindred-54260 --scene e40a20-79a9aad-606-echo-46420 --out /tmp/native-telemetry-fp8
"$BIN" replay --scene e40a20-79a9aad-404-kindred-54260 --scene e40a20-79a9aad-606-echo-46420 --backend differential --out /tmp/sim-diff-fp8
"$BIN" divergence --native /tmp/native-telemetry-fp8 --sim /tmp/sim-diff-fp8/traces
"$BIN" capture-native --scene e40a20-79a9aad-8675309-kindred-138100 --scene e40a20-79a9aad-8675309-kindred-79780 --out /tmp/native-telemetry-fp9
"$BIN" replay --scene e40a20-79a9aad-8675309-kindred-138100 --scene e40a20-79a9aad-8675309-kindred-79780 --backend differential --out /tmp/sim-diff-fp9
"$BIN" divergence --native /tmp/native-telemetry-fp9 --sim /tmp/sim-diff-fp9/traces
"$BIN" capture-native --scene e40a23-3115b1c-101-sol-113884 --scene e40a23-3115b1c-101-sol-120520 --out /tmp/native-telemetry-fp10
"$BIN" replay --scene e40a23-3115b1c-101-sol-113884 --scene e40a23-3115b1c-101-sol-120520 --backend differential --out /tmp/sim-diff-fp10
"$BIN" divergence --native /tmp/native-telemetry-fp10 --sim /tmp/sim-diff-fp10/traces
"$BIN" capture-native --scene e40a23-3115b1c-101-sol-133523 --scene e40a23-3115b1c-101-sol-135766 --out /tmp/native-telemetry-fp11
"$BIN" replay --scene e40a23-3115b1c-101-sol-133523 --scene e40a23-3115b1c-101-sol-135766 --backend differential --out /tmp/sim-diff-fp11
"$BIN" divergence --native /tmp/native-telemetry-fp11 --sim /tmp/sim-diff-fp11/traces
"$BIN" capture-native --scene e40a23-3115b1c-101-sol-96652 --scene e40c4-b23acc0-303-kindred-216560 --out /tmp/native-telemetry-fp12
"$BIN" replay --scene e40a23-3115b1c-101-sol-96652 --scene e40c4-b23acc0-303-kindred-216560 --backend differential --out /tmp/sim-diff-fp12
"$BIN" divergence --native docs/simulation-fidelity/observed/fp12 --sim /tmp/sim-diff-fp12/traces
```

## Next task

Phase 1 (PR [#1278](https://github.com/Mathew-O/Kindred-MC/pull/1278)) merged at `171c6f50`. Phase 2 (PR [#1281](https://github.com/Mathew-O/Kindred-MC/pull/1281)) merged at `12241ce18`. Phase 3 PR [#1282](https://github.com/Mathew-O/Kindred-MC/pull/1282) (`2a29da61`): shards 2 & 5 on run `53047082991` failed on unrelated pre-existing flakes (`nativeunreachedfoegametests.oncethecreepercancomeitisfought`, `nativeshutopeninggametests.withfewblocksitswimsasever`); rerun triggered. All 3 H6b regressions verified mechanically valid (H6b retained). Phase 4 (`feat/phase4-calibration-and-combat`): **H7** ready-first-swing reaches **199/284 (70.1%)** survival, **151/221 (68.3%)** kind-aware, **61/85 (71.8%)** VAL, **`417/417` strict Rust–Java parity** (`fp=28`, `ff=57`); **H9** daylight burn reverted (`fp: 28→23`, but -4.7% VAL); offline confidence tool added at [`tools/sim/confidence.py`](../../tools/sim/confidence.py) (`unsupported_or_ood` isolates `3/10 = 30.0%`). See [`docs/handoffs/phase4-combat-fidelity.md`](../handoffs/phase4-combat-fidelity.md), [`docs/simulation-fidelity/confidence.md`](confidence.md), and [`docs/simulation-fidelity/phase4-results.json`](phase4-results.json).
