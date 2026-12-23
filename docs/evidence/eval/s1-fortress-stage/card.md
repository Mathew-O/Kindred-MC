# Stage batch card: s1-fortress

Written 2026-12-22 by Claude (RUNNER 2), before any world is made. Approved by the lead the same day with twenty seeds and the top-up
rule. It runs after e40c13, on the same build.

**These are stage numbers.** Every run starts from a world its players earned in play, but none counts toward the ladder's rungs or
E-40's exit criteria, which need whole games. The tool is E-40s (`run.py --stop-on`, `--from-stage`).

**The question.** Once a player has seen a fortress, how often does it get there, and how often does it come home with rods?

| | |
| --- | --- |
| Worlds made on | main `2fc0e7527230b44bd30b1bcd34e0aea9b7c8052c` (train 59's merge, e40c13's build and jar, run 51159588607), its sha256 in every world's record |
| Runs made only to collect worlds | 20 seeds. Each stops at the sighting, or at 216,000 ticks (three game hours). At low priority on the runners |
| The twenty seeds | the repository's [`tools/eval/seeds-20.txt`](../../../../tools/eval/seeds-20.txt): 8675309, 20261030, 31102026, 101, 202, 303, 404, 505, 606, 707, 1166122638, 891567637, 1908023170, 1394473968, 1530142077, 779795571, 292680596, 126202224, 121616477, 848677377 |
| **The top-up, decided now** | if the twenty give fewer than 8 worlds, these ten are tried as well, all of them: 1333630841, 2132593889, 1194527768, 900450975, 389865463, 1063660854, 1585419199, 148141289, 420110864, 1920744377 (rolled for this card with Python's `secrets.randbelow`, 2026-12-22). The number of worlds alone decides it, before any world is played |
| Reserved gate seeds | none is among the thirty |
| A world is saved | 5 seconds after the seed's first "sees a fortress" line, **whatever is going on**: no waiting for a quiet moment. One world a seed, or none if none is seen in the three game hours |
| Worlds expected | about 8 from the twenty. In e40c12r 4 of 10 seeds saw a fortress, first at 53, 61, 131 and 171 game minutes, so all inside the limit. At that rate twenty seeds give 8 or more worlds 58 times in 100, and thirty 96 times |
| Played on | **Changed 2026-12-22 23:35 UTC, at the lead's word, before any world was played** (they were being made): both builds have #842, F-31k, as well. **First build (run 2a): `72502f69`,** which is `2fc0e752` plus #842 and nothing else. **Second build (run 2b): `d1cc96f4`** (branch `claude/eval-s1-f31k-f25c6n8-1222`), which is `72502f69` plus #849, F-25c6n8, the walk along a fortress for blazes, at `7b3ce5ce`. So the two still differ by one named change. #849 also holds #846, which changes nothing a player does: it records where the eyes were at a pick, for a test's judge, and no decision reads it. Both are given as `--other-build`, since e40c13's jar made the worlds |
| Why #842 | every run here starts with a restart, most of them in the Nether. On `2fc0e752` a restart far from its portal can make a player forget its way home and take where it woke for it. That would be our tool's doing, on both builds, and would hide who could have come home with rods. The worlds are not touched by it: the right portal is in the save when the server stops |
| Runs a world | 2 |
| Length | 9,600 ticks each (8 game minutes). The longest visit that knew of a fortress in e40c12 was about 7,700 |
| Scenario | `goal=dragon; cap=24` with those ticks; no key |
| Stop rule | none on results: every world is played twice. A run cut by its runner is run again whole |

## What is counted, by world and never by run

For the player who saw the fortress; the other two are reported apart.

1. **Reached it:** a goal line within 8 blocks of the brick it saw. If it starts that close, it counts and is said.
2. **Of those, came home with rods:** at least one blaze rod picked up, then a step through the portal from the Nether, alive.

3. **Still out:** alive in the Nether when the 9,600 ticks end. It has its own line beside both figures, by world, since a visit that goes
   well may be longer than the longest that did not. It is counted neither as coming home nor as failing to. **If more than a quarter of
   the runs end so, the lead is told before any second build is compared.**

A world's score on each is 0, 1 or 2 of its two runs. Also reported, deciding nothing: ticks alive, the killer, health, food,
armour and what it was fighting at the start, the nearest it came to a blaze spawner, and rods picked up.

Added 2026-12-22, still before any world was made, at NETHER LAVA's asking for F-25c6n6 and F-25c6n8: two counts, kept
apart, each with how many ticks after the player first saw the fortress it came:
- **within 16 blocks of a blaze spawner,** the spawners read from the kept world. 16 is how near a player must be for one to run, and
  getting there is what a better walk along the fortress should bring;
- **its first fight with a blaze.** A blaze can come to the player or shoot from far off, so this alone does not show the walk worked.

The ticks before the restart are counted from the sighting. With it, how each "Walk along the fortress
for blazes" and "Make a way onto the fortress" ended (COMPLETED or BLOCKED lines only; goal lines are only the plan, asked again every few
ticks), and the `(F-25c6n6)` and `(F-25c6n8)` lines where the build has them.

An opening death stays in the count, as a world that did not reach it. It is shown on its own line so that it hides nothing else.

## The number to move, and what would count

- **This batch moves nothing:** it is the baseline.
- **A second build is better** on a measure if it scores higher in enough of the worlds where the two differ, by a one-sided sign
  test at 0.05: 5 of 5, 6 of 6, 7 of 7, 7 of 8, 8 of 9 or 9 of 10. With fewer than 5 worlds that differ, nothing can be shown.
- **No-change band:** anything short of that. It is then "not shown", not "no better".

If fewer than 5 worlds come of all the seeds tried, the batch is reported as it is and no build is compared on it.

**A seed that never sees a fortress is a result.** The report says how many seeds were tried, how many saw one, and at what game minute,
with the seeds that did not and how far each got. The limit of three game hours is said beside it: a later sighting would be missed.

## Changed 2026-12-23, after 2a was read and before 2b was opened

At the lead's word. **2a is no longer blind here: these lines were written knowing its results, and none of 2b's.** One of 2b's nine worlds (101) had been played by then and
was not opened.

**What 2a showed:** 4 of 18 runs reached the brick, in 3 of 9 worlds (101 both runs, 121616477 one, 606 one). No run came home. 6 of 18 were still out at 9,600 ticks, over
the quarter above, so the lead was told before 2b was read.

1. **The one number judged: runs of 18 that reached the brick, against 2a's 4.** It takes the place of the sign test by world above.
   - **10 or more: shown** (one-sided Fisher exact test, p 0.043; 9 gives 0.083).
   - **5 to 9:** the right way, not shown.
   - **4 or fewer:** the walk along the bricks (#849) did not help here, and why is read before anything else is built on it.
2. **Two runs of one world are not independent,** so that p is too kind. The worlds stand beside it: 3 of 9 for 2a, and which worlds changed hands.
3. **Reported, not judged:** ticks alive in each run, up to 9,600, paired by world. If 2b gets there more often but dies sooner, that must show.
4. **"Home with rods" is not compared:** 2a has none in any world. The length stays 9,600 ticks for both, and no longer runs are played.

**For both builds, one line a run, deciding nothing:** armour, health, food and weapon at the start; what killed it, how far from the brick, and whether it was walking there,
fighting or running; and whether it had an unbroken way back when it first went under half health.

## Cost

By e40c12r's pace, about 45 minutes for 288,000 ticks:
- **Making the worlds: about 9½ runner hours, about 2 of wall time at five at once.** 8 seeds that stop at about 104 game minutes take about
  20 minutes each, 12 that run the three hours about 34. The top-up would add about half of that.
- **Playing them:** about 16 short runs of a few minutes each. A second build costs only this.
