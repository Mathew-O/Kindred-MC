# Simulation fidelity · Antigravity and Cursor → Claude

2026-12-30 · simulation tooling · dependency for measuring adaptation

[PR #1272](https://github.com/Mathew-O/Kindred-MC/pull/1272) was a draft at inspection. Upstream branch `feat/rust-acceleration`, head `f40b6e39d46d0de2689ccdfcc949ba7df4ce9b25`. Check current status before resuming. The [full report at that commit](https://github.com/Mathew-O/Kindred-MC/blob/f40b6e39d46d0de2689ccdfcc949ba7df4ce9b25/docs/rust-acceleration/HANDOFF.md) contains additional benchmarks.

## Resume prompt

> Check PR #1272, current main, tracker ownership and checks on the latest commit. Identify changes since this snapshot. Keep Java authoritative and Rust optional. Reproduce the three comparisons below separately. Start native differential debugging by tracing the first divergent decision or state in one native pass and one native fail. Separate escape decisions from physics. Propose a general fix and test for new false passes before expanding combat, movement, closed-loop actions or screening. Record evidence in the upstream handoff. Leave merge decisions to the current assignment and protected workflow.

## Recover without fork access

If the PR has landed, use current upstream main. Otherwise, from a clean clone fetch the PR into a separate worktree. Compare the printed SHA to the current PR head. Choose unused names if these already exist.

```sh
git fetch https://github.com/Mathew-O/Kindred-MC.git refs/pull/1272/head
git rev-parse FETCH_HEAD
git worktree add -b resume/rust-1272 ../kindred-rust-1272 FETCH_HEAD
cd ../kindred-rust-1272
```

## Decisions and evidence at the snapshot

Antigravity's foundation through `71c63f50` covered corpus parsing, replay verdicts, caching, tooling and JVM work. Cursor continued with trace checkpoints, reusable world buffers, coverage, screening, streamed integration and food handling. Reported measurements below come from the branch handoff and have not been independently rerun here.

| Comparison | Reported outcome |
| --- | --- |
| Rust replay of Java traces | 417/417 strict matches. This checks replay parity. |
| Java decisions driving a Rust world | 747/747 actions applied in the streamed example. Standalone Rust still lacks autonomous walking, escape, combat and crafting. |
| Java simulator against historical native results | Survival agreement 178/284, 24 false passes, 82 false failures. Kind-aware agreement 132/225, 59 unavailable. Native Minecraft remains the qualification gate. |

A forced swim-up below 150 air cleared 16 false failures but created four false passes. It was reverted. Compare `factions-110-d5057a4-110-kindred-254029` and `diag-holepit-079bdc2-606-echo-73334`. Similar starting water geometry produced different native outcomes. Trace the actual decision before changing physics or death semantics.

## Reproduce on the tooling branch

```sh
python3 -m unittest discover -s tools/sim -v
./gradlew :companion-sim:test
cargo test --manifest-path tools/rust/Cargo.toml
cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings
cargo build --manifest-path tools/rust/Cargo.toml --release
BIN=tools/rust/target/release/kindred
OUT=$(mktemp -d)
"$BIN" corpus validate --jobs 4
"$BIN" replay --all --backend java --out "$OUT/java" --jobs 4
"$BIN" diagnose --java-out "$OUT/java/sim"
"$BIN" replay --all --backend differential --out "$OUT/diff" --jobs 4
"$BIN" integrate --scene diag-holepit-079bdc2-8675309-kindred-85640 --stream
```
