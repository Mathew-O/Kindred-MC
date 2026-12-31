# Native simulation fidelity — progress

Branch: `feat/native-simulation-fidelity`
Base: pending merge of Rust foundation PR [#1272](https://github.com/Mathew-O/Kindred-MC/pull/1272). This branch currently sits on the foundation head until that PR lands, then it will be rebased onto updated `main`.
Last updated: 2026-12-30.

## Architecture

Native Minecraft remains the release authority. Java simulation and optional Rust tools are advisory.

Phase 1 adds:

- Versioned native telemetry schema `kindred.native.telemetry` v1, JSON Lines.
- Opt-in capture during corpus/replay GameTests via `KINDRED_NATIVE_TELEMETRY=<dir>` or `-Dkindred.native.telemetry=<dir>`.
- Disabled capture is a shared no-op session. Enabled capture buffers samples in memory and writes once at scene end.
- Alignment of native replay ticks to Java sim `st` checkpoints by relative time.
- CLI: `capture-native`, `compare --traces`, `divergence`, `diagnose --deep`, `fidelity-report`. Existing `kindred compare <baseline> <candidate>` is unchanged.

Historical corpus JSON files still contain start state only. They are not upgraded into tick traces. Missing native telemetry is reported as unavailable.

Observed field deltas are labeled `observed`. Causes beyond the first aligned delta stay inferred until a later measurement.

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
- Unit tests for parse, unobserved-header refusal, air/cell divergence, and missing-native unavailability.

## Experiments

None yet on this branch. Targeted native recapture of drowning false-fail / native-fail scenes is the next measurement.

## Reverts

The drowning swim-up remains reverted. This branch does not reintroduce it.

## Measurements

Pending targeted `kindred capture-native` runs. Do not treat unit fixtures as native evidence.

## Remaining discrepancies

Java vs historical native agreement is unchanged until native traces exist. Known buckets remain combat, drowning escape/pathing, and spell stuck. `SimRun.die()` still does not reset air, burning, or exhaustion.

## Reproduction

```sh
cargo test --manifest-path tools/rust/Cargo.toml
cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings
cargo build --manifest-path tools/rust/Cargo.toml --release

BIN=tools/rust/target/release/kindred
"$BIN" capture-native --scene factions-110-d5057a4-110-kindred-254029 --scene diag-holepit-079bdc2-606-echo-73334 --out /tmp/native-telemetry
"$BIN" replay --scene factions-110-d5057a4-110-kindred-254029 --backend differential --out /tmp/sim-diff
"$BIN" divergence --native /tmp/native-telemetry --sim /tmp/sim-diff/traces
"$BIN" diagnose --deep --java-out /tmp/java_out/sim --native /tmp/native-telemetry --sim /tmp/sim-diff/traces
"$BIN" fidelity-report --native /tmp/native-telemetry --sim /tmp/sim-diff/traces --out /tmp/fidelity.json
```

## Next task

After #1272 merges, rebase this branch onto updated `main`, recapture the two drowning scenes named above, and record observed first divergences in this file.
