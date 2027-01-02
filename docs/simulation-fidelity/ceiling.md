# The ceiling: how well native play tells native play

2027-01-02 · Simulation · from runs that existed; nothing new was run

**Native play scores 0.92 to 0.98 where the simulator scores 0.68 on deaths, and 0.94 to 1.00 where it scores 0.55 on stuck spells. So the game's own luck is not what holds the simulator's score down.**

## How it is scored

The simulator is scored on the scenes where six native runs all agree. Here the same scenes go through the same scorer, with the simulator's place taken by native play that had no part in the labels: a second set of six whole-corpus runs of the same commit, main `a7ef2cc3d`, from two other gates of 28 December (52286589839, 52287579033). Both sets have the join shield up.

- **One run:** a single native run's verdict. A perfect copy of the game would score this, luck and all.
- **Most of six:** the commoner verdict of the second six, three and three read as a pass. Near the best that one fixed answer a scene can do.

**Since then** the simulator stands at 0.790 (0.730 to 0.855) on deaths, from the 0.675 below, **on development scenes**: four mends, all chosen from the same 53 wrong calls. The table is as it was when the ceiling was read.

95% intervals draw whole seeds again. The scenes are old, not held out.

| Labels: the stored six | Scenes | Failures caught | Passes called pass | Balanced accuracy |
| --- | --- | --- | --- | --- |
| **Deaths, simulator** | 205 | 18 of 31 | 134 of 174 | **0.675** (0.603 to 0.777) |
| Deaths, one native run, lowest of six | 205 | 27 of 31 | 169 of 174 | 0.921 (0.851 to 0.974) |
| Deaths, one native run, highest of six | 205 | 30 of 31 | 171 of 174 | 0.975 (0.935 to 1.000) |
| Deaths, most of six | 205 | 27 of 31 | 174 of 174 | 0.935 (0.861 to 1.000) |
| **Spells, simulator** | 84 | 2 of 10 | 66 of 74 | **0.546** (0.419 to 0.670) |
| Spells, one native run, lowest of six | 84 | 9 of 10 | 73 of 74 | 0.943 (0.844 to 1.000) |
| Spells, one native run, highest of six | 84 | 10 of 10 | 74 of 74 | 1.000 |
| Spells, most of six | 84 | 10 of 10 | 74 of 74 | 1.000 |

The other way round, labels from the second six and the stored six in the simulator's place: one native run scores 0.939 to 0.994 on deaths (simulator 0.738) and 0.895 to 1.000 on spells (simulator 0.574).

## Why labels disagree so often and the ceiling is still high

Two single native runs give a different result on 14% of scenes. Two sets of six give a different label on 46 of the 294 death scenes and 13 of the 120 spells. But **every one of those 59 moves is into or out of "intermittent". None goes from always passing to always failing, or back.** Intermittent scenes aren't scored, for the simulator or here. What is left is the scenes the game is sure of.

So two things are true at once. A single label is a poor witness on the scenes the game is unsure of. And on the scenes the simulator is scored on, the game all but never contradicts itself.

Three death scenes did move far: `e40a14-80b7150-505-sol-127061` and `e40a22-d2389c9-202-kindred-54486`, none of six then four of six, and `e40c4-b23acc0-303-kindred-209176`, five of six then one.

## The fresh cohort's bars

They can be reached. Useful asks for a lower bound above 0.70 and more than 65% of failures caught, on at least 20 native failures. Reckoned as the sealed plan reckons, for deaths at 54 games (20 failures, 95 passes):

| Failures caught, passes called pass | Chance to be found useful |
| --- | --- |
| 87%, 97% (the lowest native run above) | 99% |
| 71%, 67% (the history in the plan) | 3% |
| 58%, 77% (the simulator today) | 2% |

So no note is added to the sealed plan. The bars ask about the simulator, not about the game's luck. **As it stands it would not be found useful,** and a cohort captured now would most likely say so.

Labels and runs: `tools/corpus/native-runs-main-a7ef2cc3d.json`. Script: `tools/sim/native_ceiling.py REPORT`.
