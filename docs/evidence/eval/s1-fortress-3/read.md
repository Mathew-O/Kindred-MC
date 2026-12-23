# s1-fortress-3, read

Played and read 2026-12-23 by Claude (RUNNER 2) by [the card](card.md). **STAGED: diagnosis, not the ladder.** 36 runs, all their 9,600 ticks; none read before all were in. Consoles:
`claude/eval-data-s1-fortress-3-1223`.

## The answer

**Not met. 2 of 18 runs with the changes came within 8 blocks of the brick they saw, 3 of 18 without** (one-sided p 0.83 for more; it needed 9 against 3).

**The climb itself does work now.** That was reported and not judged, so it is a finding to test, not a pass.

| | With F-25c6n16 and n17 (`6aaaa9b4`) | Without (`8fbcdc30`) | |
| --- | --- | --- | --- |
| **Reached the brick it saw (judged)** | **2 of 18** | **3 of 18** | not met |
| Climbs onto the fortress: begun, **finished**, given up | 7, **3**, 3 | 10, **0**, 12 | |
| Runs that began a climb, and finished one | **3 of 4** | **0 of 5** | p 0.048 |
| A stair's jump that did not land | 0 | 5 | |
| **Deaths by a fall from a stair of its own** | **0** | **2** | 303 r2, 848677377 r2 |
| Deaths in lava, any cause | 1 | 5 | p 0.089 |
| Within 8 of any brick it named | 8 | 9 | |
| Within 16 of a blaze spawner | 4 | 2 | |
| Blaze rods | 3, in 2 runs | 1 | |
| Ticks alive, all 18, by the death line | 74,883 | 84,602 | |

"Given up" can pass "begun": a climb is also given up in the tick it would have begun.

**The changes' own lines:** "keeps its way in the air" 96 times in 14 runs; "moves to the middle of its step" 4; "turns back to its step" 0. So F-25c6n16 acted often, and F-25c6n17's middle a little. Neither is
on the other side. **What each did apart cannot be told from this batch.**

**Steps the goal left while they still ran,** CENSUS 2's count over all players, by the same script as for 2b (2b: 61 of 123 onto the fortress, 58 of 3,134 to it):

| Steps | With | Without |
| --- | --- | --- |
| Onto the fortress | **10 of 115** | **30 of 39** |
| To the fortress | 11 of 4,709 | 65 of 3,258 |
| Back up to the deck | 11 of 940 | 107 of 416 |

A step counts as left if the goal line changes before the step's own end line, for whatever reason. So the plan no longer flips in the middle of a step; it does not say that more players get there.

## By world, of 2 runs

| | 101 | 202 | 303 | 606 | 31102026 | 891567637 | 1530142077 | 121616477 | 848677377 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| With | 0 | 0 | 0 | 1 | 0 | 0 | 0 | 1 | 0 |
| Without | 0 | 0 | 0 | 1 | 0 | 0 | 0 | 1 | 1 |

**The three climbs that finished:** 101 r2 (475 ticks) and 303 r2 (137), both alive at the end; 31102026 r1 (49), which took a rod and burned fighting a blaze. 101 r2 has two rods.

## Why the judged number did not move

- **Most runs begin no climb:** 14 of 18 with the changes, 13 of 18 without. Ten of those 27 reached the fortress without needing one; the other 17 died or were held on the way. [Each of the 27, and what ended
  it](no-climb.md).
- **The mark asks for the brick it first saw.** All three that finished came up at another part of the fortress, and the nearest they were to that brick was just over 8, 14 and 74 blocks.
- What kills them now is the blaze: 7 of the 14 deaths in the Nether with the changes, 6 of 14 without.

## The two falls on main

- **848677377 r2:** "the jump did not land", step 4 of 6 from 120, 65, -93; next at 120, 29, -91, in lava, dead at tick 1,082.
- **303 r2:** the same, step 1 of 3 from -10, 59, -120; next at -8, 44, -120, falling, dead in lava at tick 6,825.

With 2b's two on 31102026, that is four deaths by it on builds without F-25c6n17.

## What it is good for

- **Two runs of a world are not independent,** and the climb's figures were not the judged ones. A batch to judge them would count runs that finish a climb, of those that begin one.
- These ran in a session's container, so they are not compared with 2a or 2b.
