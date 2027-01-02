# E-73: with nothing to fear and no goal, the player does nothing

2027-01-02, Engineering. Run [53273931153](https://github.com/Mathew-O/Kindred-MC/actions/runs/53273931153). Live play on a headless server, no fixture. Compared with the [first baseline](E-73.md).

**In five of five worlds the player began no step at all in twelve game days.** It collected nothing and died in none. The prediction held, and the result is flatter than predicted.

## Setup

One condition changed from the baseline: the difficulty, Peaceful instead of Easy. The same five worlds, the same jar (commit `110e5c7b`, sha256 `940c6fbe…`, taken from the baseline's run), the same scenario line and 288,000 ticks. The harness came from `claude/eval-difficulty-0102` (#1313), which can set the difficulty. The five held-out worlds were not run.

**Written before the run**, on the [board](https://github.com/Mathew-O/Kindred-MC/issues/1299#issuecomment-8302881569): no gathering, no project, a skill running under 5% of the time in five of five. Against it: one world with a gathering step or a project.

## Results

| World | Skill running, Peaceful | Skill running, Easy | Deaths, Peaceful | Deaths, Easy | Items held at most | Moved within (x by z, blocks) |
| --- | --- | --- | --- | --- | --- | --- |
| 454770730 | 0 of 288,000 | 15.1% | 0 | 266 | 0 | 2.4 by 2.5 |
| 1499433365 | 0 of 288,000 | 2.0% | 0 | 21 | 0 | 0.0 by 0.0 |
| 191539772 | 0 of 288,000 | 3.2% | 0 | 46 | 0 | 2.3 by 6.3 |
| 1227042752 | 0 of 288,000 | 0.4% | 0 | 4 | 0 | 5.8 by 4.6 |
| 1276493056 | 0 of 288,000 | 7.4% | 0 | 128 | 0 | 4.7 by 3.8 |

Every tick was observed. Projects by source: none of any kind. Nobody stepped in.

**It was free to act.** The console says "Resumed; autonomous progression active" in each world, and the player was asked for routine work some 57,600 times a world. Each time it had nothing to offer. Health and food stayed full throughout.

## What it shows

- **All activity in the baseline was reaction.** Take the danger away and none is left.
- **Dying early does not explain the missing projects.** The baseline left that open, since most lives were short. Here each life lasted the whole run.
- **The cause fits the [audit](E-73.md):** with no goal, no code path gathers a first log. That was a reading of the code; this run agrees with it.

## What it doesn't show

- Nothing about any pillar, and nothing about a player that has tools, a base or company.
- **Peaceful also takes hunger away,** so this says nothing about whether it would look for food.
- **The small movement is unexplained.** No skill was running; animals pushing the player would do it, but nothing recorded says so.
- One personality (Kindred), one build, five worlds, one run each.

## Next

[What a player does when nobody tells it what to do](../proposals/choosing-without-a-goal.md), a proposal open to challenge.

Reproduce: [`still.py`](E-73-scripts/still.py) with `tools/eval/open_play.py` on the run's `e40-seed-*` and `e40-view-*` artifacts.
