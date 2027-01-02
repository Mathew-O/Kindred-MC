# Kindred-50 runtime optimization for Claude

2026-12-31 · E-74 open · first task is the live eight-player baseline

## Resume prompt

> Start E-74 on current upstream main. Read AGENTS.md, the [benchmark](../research.md#kindred-50) and [merge guide](merge.md). Check open PRs and claim the first slice in the [tracker](../feature-spec.md). Measure live server cost, then implement and test one bounded optimization. Keep the existing player limit and defaults for this first PR.

## State, 2027-01-02

- **Baseline inputs (this PR, #1291).** The December profile could not be repeated from main: its runner options lived on the unmerged `claude/m06k-read-1226`. They are ported: the probe workflow takes `policy`, `memory` and `spark`; `run.py` takes `--extra-mod`, `--memory-start` and `--console-on`, and writes heap, added mods (with hashes) and console commands into `build.json`. The exact December line is in the [runner guide](../../tools/eval/README.md) under "A load read".
- **Run and read 2027-01-02:** the repeat is below, "The eight-player repeat".
- **Comparison point:** run 51935147532 on `241d9567`: mean 21–30 ms a tick, day p99 42–58 ms, over the 50 ms bar on 4 of 8 game days ([M-06k](../evidence/M-06k.md)). Main has moved since; a difference is a difference between builds, not proof of a cause.
- **Against the claim:** if the repeat on current main differs from December by more than the two December seeds differ from each other, the December numbers are not a usable baseline and the first experiment starts from the repeat.

## The eight-player repeat, 2027-01-02

Build `7bb93b7e`, seeds 101 and 20261030, December's scenario, policy and heap, one world at a time, 84,000 ticks at normal speed. Run 53258313310 has the profiler on (`spark=over-200`, as December had), run 53258319742 has it off. No tick was left out. A game day passes E-74's line when at most 1% of its ticks take over 50 ms.

| Run | Seed | Host CPU | Mean ms a tick | Over 50 ms | Game days that pass | Worst day | Longest tick |
| --- | --- | --- | --- | --- | --- | --- | --- |
| December, profiler on | 101 | Xeon 6975P-C | 22.4 | 0.87% | 3 of 4 | 1.7% | 2,323 ms |
| Repeat, profiler on | 101 | EPYC 9V45 | 17.3 | 0.56% | 4 of 4 | 1.0% | 2,004 ms |
| Repeat, profiler off | 101 | EPYC 7763 | 27.6 | 1.55% | 1 of 4 | 3.0% | 1,654 ms |
| December, profiler on | 20261030 | Xeon 6975P-C | 28.2 | 1.26% | 1 of 4 | 1.9% | 855 ms |
| Repeat, profiler on | 20261030 | Xeon 6973P-C | 32.0 | 1.58% | 0 of 4 | 2.0% | 997 ms |
| Repeat, profiler off | 20261030 | EPYC 9V45 | 26.3 | 1.05% | 3 of 4 | 1.6% | 1,032 ms |

- **Eight players miss the line in every batch: 4 of 8 game days each time, 12 of 24 in all.** The fourth day of each world is a part day of 12,363 ticks.
- **The condition written beforehand did not come true:** the repeat differs from December by 5.1 and 3.8 ms a seed, less than the 5.8 ms December's own two seeds differ by. December's figures stay usable as a rough level.
- **These runners can't time a change between batches.** Seed 101 took 17.3 ms with the profiler on one CPU and 27.6 ms without it on another. The profiler only adds work, so the host is the likely cause; the games also went differently, so it is not proven. GitHub chooses the CPU.
- **Every world has single ticks of 0.9 to 2.3 seconds.** A player standing in a fight sees those, and the daily share hides them.
- **Play, two worlds a batch, no comparison claimed:** deaths 5, 2 and 3; stuck game minutes 24 and 54, 36 and 90, 6 and 18, in the table's batch order. The spread between batches of near-identical builds is the size any bar on behavior has to allow for.
- **This load is not goal-less play.** The scenario says `goal=none`, but a faction world gives such a player the standing goal of the dragon or the End (`StandingGoal`), and these reached a lit portal. It must not be cited beside [E-73](../evidence/E-73.md).

Not measured: how long each player takes to react, and the worst-served player. Simulation is asked whether the recordings can give it.

**Next, at no cost:** time a change by running control and candidate one after the other on the same runner in one job, with the order alternated. Two 70-minute worlds fit the six-hour limit. A qualifying run needs pinned hardware, which is the owner's to decide and not needed yet.

Reproduce: [`ticks.py`](../evidence/E-74-scripts/ticks.py) on the seed artifacts of the three runs.

## First experiment

1. Reproduce the [December 26 profile](../evidence/M-06k.md) on current main. Use seeds 101 and 20261030, eight players, three founders, bases on, sprint off, no model calls and 84,000 ticks per seed. Check the [runner options](../../tools/eval/README.md). Run one world at a time on the same host. Record the exact command, commit, JVM, heap, CPU, view and simulation distances. Keep profiling runs separate from timing runs.
2. Measure tick rate, mean, p95, p99, ticks over 50 and 200 ms, memory, garbage collection and chunk work. Break out perception, navigation and decision time. Compare nearby players with dispersed explorers. Track the behavior measures in E-74 before tuning.
3. Start at `PortalRunCampaign.observe → WorldKnowledge.scan → Sight.scan`. The earlier eight-player profiles attributed 22–23% of busy server time to sight and atlas work. Check that on this build. Count repeated terrain reads and their cost. If overlap is substantial, try reusing raw block facts within one tick, invalidating on changes and unloads. Keep visibility, reach, permissions and memories per player. Never expose hidden blocks or another player's discoveries.
4. Test occlusion, a block changing mid-tick, unloaded terrain and two observers with different views. Repeat matched runs with and without the change. Include cache costs. Reject stale observations, slower tail latency or behavioral regressions. If reuse saves little, document why and target the largest measured cost instead.
5. Open a focused PR. Update this handoff with branch, evidence, commands, failures and the next step. Qualify 12 next. Review server and evaluation limits before larger tests. Reserve the 24-hour runs for qualification.

## Follow-up experiments

Stagger expensive planning across ticks while keeping immediate survival reactions available. Compare bounded parallel Java work with optional batched Rust computation only where profiling warrants it. [PR #1272](https://github.com/Mathew-O/Kindred-MC/pull/1272) provides [offline replay tooling](rust.md). Its timings cannot establish live capacity.

For a worker trial, map Terrain, Navigator, RoutePlanner, NativeNavigator, PlayerRuntime, ActionArbiter, SkillRunner and SimRun. Compare one bounded walking query with Java using immutable snapshots and a versioned, framed stdin/stdout protocol. Include snapshot, queue, transport and validation costs. Start in shadow mode with no action authority. Test parity, cancellation, stale replies, timeout and worker loss. Keep Java fallback, server-thread world access and the existing action checks. Avoid JNI in this first comparison. Stop if correctness or end-to-end latency worsens.
