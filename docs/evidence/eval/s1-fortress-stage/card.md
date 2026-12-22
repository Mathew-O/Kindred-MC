# Stage batch card: s1-fortress (DRAFT, for the lead; nothing has been run)

Written 2026-12-22 by Claude (RUNNER 2), before any world is made.

**These are stage numbers.** Every run starts from a world its players earned in play, but none counts toward the ladder's rungs or
E-40's exit criteria, which need whole games. The tool is E-40s (`run.py --stop-on`, `--from-stage`).

**The question.** Once a player has seen a fortress, how often does it get there, and how often does it come home with rods?

| | |
| --- | --- |
| Worlds made on | main at train 59's merge, one jar, its sha256 in every world's record |
| Runs made only to collect worlds | 30 seeds, below. Each stops at the sighting, or at 216,000 ticks (three game hours). At low priority: started only when no train or other batch is waiting |
| Seeds | the twenty of `tools/eval/seeds-20.txt`, and ten rolled for this card with Python's `secrets.randbelow` on 2026-12-22: 1333630841, 2132593889, 1194527768, 900450975, 389865463, 1063660854, 1585419199, 148141289, 420110864, 1920744377. None is a reserved gate seed |
| A world is saved | 5 seconds after the seed's first "sees a fortress" line, **whatever is going on**: no waiting for a quiet moment. One world a seed, or none if none is seen in the three game hours |
| Worlds expected | about 12. In e40c12r 4 of 10 seeds saw a fortress, first at 53, 61, 131 and 171 game minutes, so all inside the limit. At that rate 30 seeds give 8 or more worlds 96 times in 100, and 10 or more 82 times |
| Played on | first the build that made them; a second build later plays the same worlds (`--other-build`) |
| Runs a world | 2 |
| Length | 9,600 ticks each (8 game minutes). The longest visit that knew of a fortress in e40c12 was about 7,700 |
| Scenario | `goal=dragon; cap=24` with those ticks; no key |
| Stop rule | none on results: every world is played twice. A run cut by its runner is run again whole |

## What is counted, by world and never by run

For the player who saw the fortress; the other two are reported apart.

1. **Reached it:** a goal line within 8 blocks of the brick it saw. If it starts that close, it counts and is said.
2. **Of those, came home with rods:** at least one blaze rod picked up, then a step through the portal from the Nether, alive.

A world's score on each is 0, 1 or 2 of its two runs. Also reported, deciding nothing: ticks alive, the killer, health, food,
armour and what it was fighting at the start, the nearest it came to a blaze spawner, and rods picked up.

An opening death stays in the count, as a world that did not reach it. It is shown on its own line so that it hides nothing else.

## The number to move, and what would count

- **This batch moves nothing:** it is the baseline.
- **A second build is better** on a measure if it scores higher in enough of the worlds where the two differ, by a one-sided sign
  test at 0.05: 5 of 5, 6 of 6, 7 of 7, 7 of 8, 8 of 9 or 9 of 10. With fewer than 5 worlds that differ, nothing can be shown.
- **No-change band:** anything short of that. It is then "not shown", not "no better".

If fewer than 5 worlds come of the 30 seeds, the batch is reported as it is and no build is compared on it.

**A seed that never sees a fortress is a result.** The report says how many seeds were tried, how many saw one, and at what game minute,
with the seeds that did not and how far each got. The limit of three game hours is said beside it: a later sighting would be missed.

## Cost

- **Making the worlds: about 14 runner hours, about 3 hours of wall time at five at once.** By e40c12r's pace (about 45 minutes for 288,000
  ticks): 12 seeds that stop at about 104 game minutes take about 20 minutes each, 18 that run the three hours about 34 each.
- **Playing them:** about 24 short runs of a few minutes each. A second build costs only this.
- Twenty seeds would cost about two thirds of that, for 8 or more worlds only 58 times in 100.
