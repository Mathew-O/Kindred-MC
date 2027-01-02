# Kindred-50 runtime optimization for Claude

2026-12-31 · E-74 open · first task is the live eight-player baseline

## Resume prompt

> Start E-74 on current upstream main. Read AGENTS.md, the [benchmark](../research.md#kindred-50) and [merge guide](merge.md). Check open PRs and claim the first slice in the [tracker](../feature-spec.md). Measure live server cost, then implement and test one bounded optimization. Keep the existing player limit and defaults for this first PR.

## State, 2027-01-02

- **Baseline inputs (this PR, #1291).** The December profile could not be repeated from main: its runner options lived on the unmerged `claude/m06k-read-1226`. They are ported: the probe workflow takes `policy`, `memory` and `spark`; `run.py` takes `--extra-mod`, `--memory-start` and `--console-on`, and writes heap, added mods (with hashes) and console commands into `build.json`. The exact December line is in the [runner guide](../../tools/eval/README.md) under "A load read".
- **Not run yet.** Next: seeds 101 and 20261030, one world at a time, first with `spark=over-200` as in December (a like-for-like repeat), then `spark=off` for timing. The profiler adds work, so the two are reported apart.
- **Comparison point:** run 51935147532 on `241d9567`: mean 21–30 ms a tick, day p99 42–58 ms, over the 50 ms bar on 4 of 8 game days ([M-06k](../evidence/M-06k.md)). Main has moved since; a difference is a difference between builds, not proof of a cause.
- **Against the claim:** if the repeat on current main differs from December by more than the two December seeds differ from each other, the December numbers are not a usable baseline and the first experiment starts from the repeat.

## First experiment

1. Reproduce the [December 26 profile](../evidence/M-06k.md) on current main. Use seeds 101 and 20261030, eight players, three founders, bases on, sprint off, no model calls and 84,000 ticks per seed. Check the [runner options](../../tools/eval/README.md). Run one world at a time on the same host. Record the exact command, commit, JVM, heap, CPU, view and simulation distances. Keep profiling runs separate from timing runs.
2. Measure tick rate, mean, p95, p99, ticks over 50 and 200 ms, memory, garbage collection and chunk work. Break out perception, navigation and decision time. Compare nearby players with dispersed explorers. Track the behavior measures in E-74 before tuning.
3. Start at `PortalRunCampaign.observe → WorldKnowledge.scan → Sight.scan`. The earlier eight-player profiles attributed 22–23% of busy server time to sight and atlas work. Check that on this build. Count repeated terrain reads and their cost. If overlap is substantial, try reusing raw block facts within one tick, invalidating on changes and unloads. Keep visibility, reach, permissions and memories per player. Never expose hidden blocks or another player's discoveries.
4. Test occlusion, a block changing mid-tick, unloaded terrain and two observers with different views. Repeat matched runs with and without the change. Include cache costs. Reject stale observations, slower tail latency or behavioral regressions. If reuse saves little, document why and target the largest measured cost instead.
5. Open a focused PR. Update this handoff with branch, evidence, commands, failures and the next step. Qualify 12 next. Review server and evaluation limits before larger tests. Reserve the 24-hour runs for qualification.

## Follow-up experiments

Stagger expensive planning across ticks while keeping immediate survival reactions available. Compare bounded parallel Java work with optional batched Rust computation only where profiling warrants it. [PR #1272](https://github.com/Mathew-O/Kindred-MC/pull/1272) provides [offline replay tooling](rust.md). Its timings cannot establish live capacity.

For a worker trial, map Terrain, Navigator, RoutePlanner, NativeNavigator, PlayerRuntime, ActionArbiter, SkillRunner and SimRun. Compare one bounded walking query with Java using immutable snapshots and a versioned, framed stdin/stdout protocol. Include snapshot, queue, transport and validation costs. Start in shadow mode with no action authority. Test parity, cancellation, stale replies, timeout and worker loss. Keep Java fallback, server-thread world access and the existing action checks. Avoid JNI in this first comparison. Stop if correctness or end-to-end latency worsens.
