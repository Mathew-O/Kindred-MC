# Probe card: e40c14

Drafted 2026-12-22 by Claude (RUNNER 2), at the lead's word, **before the build exists**: it waits for trains 61 and 62. What is open is marked
**[open]** and is filled in when train 62 is on main, before the batch starts. **The pass marks are set now and do not move.** A change
that is not in the build loses its line, and that is said here.

| | |
| --- | --- |
| Build | **[open]** main after train 62. The folder takes its sha then, `e40c14-<sha>` |
| Compared with | `e40c13-2fc0e75` (main `2fc0e752`, train 59), the same ten seeds, scenario and runners |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length | 288,000 ticks each (four game hours; 40 seed-hours in all) |
| Scenario | `goal=dragon; ticks=288000; cap=24` (earned; strategist off, no key) |
| **The number it should move** | **deaths a game hour, by seed:** down. e40c13's median is 1.5, 77 deaths |
| Stop rule | none on results: all ten seeds run. A seed cut by its runner is not counted and is re-run whole on the same build. No seed is read before all ten are in |

## The rule for deaths, set now

Each seed gives one difference: e40c13's deaths less e40c14's. It is e40c13's rule and script ([pairtest.py](../e40c11r-97a9e8f/pairtest.py)).

- **Deaths fell** if the exact one-sided signed-rank test gives p of 0.05 or less, and the median difference is at least 1 death a seed.
- **No-change band:** anything short of that is "not shown", not "no change".
- **A rise** by the same test the other way is told to the lead at once.

Beside it, deciding nothing: deaths an hour without the missed stays' time (below), as e40c13's page gives it. e40c13: median 1.5, 2.08 over all.

## The exit table: the stuck bar is judged on both figures together

| Bar | e40c13 |
| --- | --- |
| First iron pickaxe, median under 30 min | 21.9 |
| Portal lit, 7 of 10 seeds | 10 |
| **Stuck under 10% on 7 of 10 seeds, official plus missed** | 0 of 10; 1,777 minutes |
| (the official figure alone, reported beside it) | 0 of 10; 1,242 minutes |
| Deaths a game hour, median 0.5 or less | 1.5 |

- **Official:** the three players' stuck minutes added together over the length of one game (240 minutes). **It can pass 100%, and is not a
  share of the players' time.**
- **Missed** (`tools/eval/missed_stuck.py`): stays of 20 minutes or more, one step at least 90% of it, under a tenth counted as stuck. At the lead's
  word the bar is judged on official plus missed from this batch on.
- **Below ground with no pickaxe** (`tools/eval/nopick.py`): the share of all three players' time. No bar. e40c13: 33.2%.

## Each change's own count, and its pass mark

**The mark is the same for all: the count's rate is at most half of e40c13's, and its marker came at least once.** Halving was F-25c4ej's own rule, set
before any batch had it. A mark not met is "has not worked yet", whatever the deaths do. A marker that never comes is "not tried live". A mark
met is not proof the change did it. **With fewer than 5 chances in this batch, no mark is judged.**

| Change | The count | e40c13 | Pass mark | Marker | In the build |
| --- | --- | --- | --- | --- | --- |
| **#861 and #862, F-25c4ej: food before the trip** | **visits to the Nether with an empty bag. The first line of the read** (`nether_hunger.py`, F-25c4eq) | 16 of 27 (e40c12r 20 of 41) | 29% of visits or fewer | `(F-25c4ej)` | **[open]** in train 61 |
| the same | share of play with no food in the bag, each reading carried to the next one, a food picked up or a death (`tools/corpus/food_share.py`, its "carried" column, `--floor`) | 52.0% (e40c12r 63.4%) | 26.0% or less | the same | the same |
| #830, F-25c6p1: piglins seen and no gold worn | Nether deaths by a piglin, per visit | 7 in 27 | 13% of visits or fewer | `F-25c6p1` | yes, train 60 |
| #839, F-25c6j7: in at its own portal | official minutes "beside its own portal, the walk in refused" | 0 (e40c12r 212, in 2 stays) | none judged: nothing to halve; each is listed | `F-25c6j7` | yes, train 60 |
| #849, F-25c6n8: along the fortress | ticks from seeing a fortress to within 16 of a spawner, and to the first blaze fight | not measured | none judged here: the fortress batch answers it | `(F-25c6n8)` | yes, train 60 |
| #834, F-25c6k10: another way after a look was cut short | looks for animals ended by a fight or a death, whose next look within 6,000 ticks goes the same way (from goal lines) | 10 of 14: 10 of 10 after a fight, 0 of 4 after a death (e40c12r 8 of 11) | 36% or fewer | `(F-25c6k10)` | **[open]** in train 61 |
| #857, F-25c6k11: a weapon first after a death | deaths in `End: Prepare` within 20 minutes of another, an hour, without 20261030 as well | 1.01; without it 1.12 | 0.50; 0.56 | `(F-25c6k11)` | **[open]** |
| #856, F-25c6j6: the wait for a weapon has a limit | players still unarmed 24,000 ticks after Prepare's gate opened | not measured | none judged. If a quarter or more, the lead's ruling moves it to 36,000 | `(F-25c6j6)` | **[open]** |
| #855, F-25c6k6: pickaxes enough for the dig | official minutes: no pickaxe, over its portal, every dig refused "cannot break" | 315 | 157 or fewer | `(F-25c6k6)` | **[open]** |
| #841, F-25c6k16: out by its own steps | official minutes: no pickaxe, below ground, far from its portal | 272 | **not judged: #841 is not in this build.** Its last count found a loop of its own making: main walks the player down, it brings it straight back up, and round again. It is first in line for the next batch, and this is its "before" | | no (the lead, 2026-12-23) |
| #882, F-25c6k4b: back from the water to dig | official minutes: over its portal in or by water, digs refused for liquid | 209 | 105 or fewer | `(F-25c6k4b)`; its lines are below | **[open]**: in if its classes are clear within half an hour of train 62 landing |
| #847, F-25c6k5: a walk to a deep portal | official minutes: has a pickaxe, its walk to a deep portal gets no nearer | 149 | 75 or fewer | **[open]** | **[open]** |
| The missed stays, whatever their cause (F-25c4er, F-25c4es) | minutes the official figure misses | 535, in 5 stays | 267 or fewer | none of its own: judged only if a change for one is in the build | **[open]** |
| #867, F-25c6k13: a shelter closed before it is waited in | deaths at night on the shelter's or the wait's errand | 4 | none judged: fewer than 5 | **[open]** | **[open]** |
| Water 1 (STRONGHOLD): held at the top of a fall | missed stays on "Get out of the water: to dry ground" | 341 minutes, in 4 stays | 170 or fewer | **[open]** | **[open]** |
| Water 2 (STRONGHOLD): dug upward until it drowned | deaths by drowning on "open the way up" | 3 | none judged: fewer than 5; each is listed | **[open]** | **[open]** |
| Water 3 (STRONGHOLD): the bubble column | deaths pulled down one onto magma | 3, all at one cell on 8675309 | none judged: fewer than 5; each is listed | **[open]** | **[open]** |
| The walk home refused (MODES) | "too far for one route [Back through the portal for food]" lines | 24,802, two players on 303 | 0 | **[open]** | **[open]** |
| F-25c6i8: home with its rods (MODES) | **blaze rods brought home, of those picked up.** Picked up: "picked up N minecraft:blaze_rod". Home: the rods on a "home with its rods" line; without one, those picked up on a visit that ends in a step home through the portal, alive | 0 of 4, both players dead | none judged: under 5 chances in e40c13. Each player with a rod is listed | `F-25c6i8:`; its "not back through yet" is counted by spell, not line | **[open]**, may miss this batch |
| #840, F-25c6k8: its bed taken up | lives after a death that begin below Y 50 in the Overworld (the first goal line) | 36 of 77 (e40c12r 46 of 98) | 23% or fewer | **[open]** | **[open]** |
| #841's line for a way out that leads down | each time it refuses one | none: the line is new | not judged: not in this build | | no |
| COMMS's two: "holds off going back through", "may go back through" | each hold, how long, and what it held when let through | none: the lines are new | none judged; each is listed | the lines themselves | **[open]** |
| F-25c6n5d, F-25c6n9 and n11, F-25c6p3 and p4, F-25c6w1 (#812), if they land | Nether deaths of the kind each is for, by [e40c13's table](../e40c13-2fc0e75/deaths.md) | fire's edge 2; over an edge 3; "Fight piglin" first 4; magma cubes by lava 4 | none judged: fewer than 5 each | **[open]** | **[open]** |

**The food share's mark was changed on 2026-12-22, before the build existed.** F-25c4ej's own bar, 11.6%, was half of 23.2% on e40c12, and is withdrawn:
that figure counted only the time between two readings at most 60 ticks apart, a quarter of play, so it was a lower bound, and it moves with how often the
line is said, which the change itself alters. MODES's script says both; RUNNER 2 ran it on the three batches and got its totals (e40c12 23.2% and 52.0%,
e40c13 31.0% and 52.0%). `--floor` reads a build that has slice A's new line as one that has not. **Its limit:** a player with no reading of an empty bag
scores 0, as 606 Sol and 8675309 Sol do in e40c13, held in one place for most of the game.

**The stuck minutes above are cut as REFACTOR cut e40c13's** ([its table](../../E-40-e40c13-stuck.md), section 2: by the goal before each spell, a pickaxe held or
not, over the portal within about 12 or further, and liquid in the dig's refusals), so the two can be laid side by side. The missed stays are beside
them, not in them.

**F-25c6k4b's own lines** (REFACTOR's list; no marks), each with the player's name first:

| What | Text | e40c13 |
| --- | --- | --- |
| Starts chosen | `dry start for its dig down to the portal: chosen` | 13 |
| Of those, back from the water | `is back from the water (F-25c6k4b)` | new |
| Digs begun from one | `reached, its dig down begun (F-25c6k4)` | 0 |
| Refused at the start | `, refused (F-25c6k4)` on a `dry start` line | 3 |
| Walks left for an errand | a `dry start` line with `left: another step, FOLLOW_UP` | 7, should be 0 |
| Errands held off | `to dry ground to dig down to the portal at` with `(F-25c6k4b)` | new, at most once a portal |

It is not working if starts are chosen and still no dig is begun, or if a start with no "back from the water" line is then refused.

**On the watch list, no mark:**
- **The late ticks:** ticks over 50 ms for each seed, from the server's own count in `eval-result.json` (`server.ticksOver50ms`; no console line says it).
  e40c13, in the seeds' order above: 1,300, 357, 554, 1,236, 242, 89, 1,075, 832, 858, 269; 6,812 in all. e40c12r 8,216, e40c11r 6,895. The runners'
  CPUs differ from seed to seed, so this is not a measure of the build by itself.
- **F-25c6k7's kit errand:** six died on it in e40c13, all with no armour, in about 6 player-hours. Its deaths, its hours, and the kits it finished.
  **Read with F-25c6k7b in mind.** CENSUS 2 found, on e40c13, that the players smelt the iron for the kit and leave it in the furnace: 18 lives loaded one 31
  times and took the iron out 4 times, and those 4 are the only two shields. If F-25c6k7b is not in this build (**[open]**; the batch does not wait for it),
  few shields say nothing about the errand itself.
- **Digs that reach the portal's level:** how many got in, and how long it took (F-25c6k18). e40c13: 4 of 5, within 341 ticks; the fifth never.
- **F-25c4ej's cost line, its own:** a median pickaxe over 23.8 minutes, or a portal lit in under 7 of 10, is told to the lead.
- **A fight that starts again for ever** (F-25c4er): every one of 20 minutes or more.
- **Hungry crossings:** any flagged one that ends starving, or in death at food 6 or less, is told to the lead at once.

## The deaths, one row each

**Cut exactly as [e40c13's](../e40c13-2fc0e75/deaths.md):** the same columns, the Nether and the Overworld apart, whether the player had died in the 20 minutes
before, its last errand, and which fix **not in this build** would have changed it: none, likely, or can't say. Then grouped by cause, so the two tables
can be laid side by side. The list of fixes asked about is written here before the batch starts: **[open]**.

## Also read, deciding nothing

Long stays by cause; `End: Prepare`'s deaths by whether the player had just died; deaths by dimension, armour, first or repeat; every Nether visit, with what it
carried and how it ended; players' thinking time refused (CI SPEED's count). Every Nether death becomes a corpus scene.

## What lies between the two builds

**[open]** Trains 60 to 62, listed when the last is on main. **The verdict on deaths belongs to all of them together.** A change is credited only through its own count
and marker.
