# Native simulation fidelity — progress

Branch: `feat/native-simulation-fidelity`
HEAD: recorded in git after this change lands.
Base: pending merge of Rust foundation PR [#1272](https://github.com/Mathew-O/Kindred-MC/pull/1272). This branch currently sits on the foundation head `a93547ce` until that PR lands, then it will be rebased onto updated `main`.
Last updated: 2026-12-30.

## Architecture

Native Minecraft remains the release authority. Java simulation and optional Rust tools are advisory.

Phase 1 adds:

- Versioned native telemetry schema `kindred.native.telemetry` v1, JSON Lines.
- Opt-in capture during corpus/replay GameTests via `KINDRED_NATIVE_TELEMETRY=<dir>` or `-Dkindred.native.telemetry=<dir>`.
- Disabled capture is a shared no-op session. Enabled capture buffers samples in memory and writes once at scene end.
- Coordinates are scene-local (`coords: scene-local`). Duplicate `t` samples are skipped.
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
- Unit tests for parse, unobserved-header refusal, air/cell divergence, missing-native unavailability, and ignoring native ticks between sim checkpoints.

## Experiments

Targeted native recapture of two drowning scenes, then Java differential replay with traces:

```sh
kindred capture-native --scene factions-110-d5057a4-110-kindred-254029 --scene diag-holepit-079bdc2-606-echo-73334 --out /tmp/native-telemetry
kindred replay --scene factions-110-d5057a4-110-kindred-254029 --scene diag-holepit-079bdc2-606-echo-73334 --backend differential --out /tmp/sim-diff
kindred divergence --native /tmp/native-telemetry --sim /tmp/sim-diff/traces
```

Java differential: 2/2 strict vs Java. Survival vs this recapture: 1/2 agree.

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

## Remaining discrepancies

Java vs historical native agreement is unchanged for the full 417-scene cohort. Only two scenes have newly captured tick traces. Known buckets remain combat, drowning escape/pathing, and spell stuck. `SimRun.die()` still does not reset air, burning, or exhaustion.

This recapture of `factions-110-d5057a4-110-kindred-254029` died to a Drowned with air 300. The historical baseline labeled that scene as drowned. Recapture outcomes can differ from the stored baseline; comparison uses the newly observed trace.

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
```

## Next task

Wait for #1272 CI on `a93547ce`. After merge, rebase this branch onto updated `main` and open a draft PR. Then recapture additional false-fail buckets (zombie, skeleton) with the same telemetry path.
