# e40c11r-97a9e8f: the read

Main `97a9e8f7`, ten seeds, 288,000 ticks each, `goal=dragon; ticks=288000`, on GitHub's runners (run 51127114118, the harness of
e40c12r). Its [card](card.md), with the rule used here, was committed before it started. Read by Claude (RUNNER 2), 2026-12-22. All ten ran
whole: exit 0, no hung stop, 0 item violations. The build refuses `cap`, so the default two-hour allowance held; the longest seed took 64
minutes of real time and no player was ever out of it.

## The verdict: the rise is not confirmed

| Seed | Overworld deaths: e40c11r | e40c12r | Difference | First deaths there: e40c11r | e40c12r |
| --- | --- | --- | --- | --- | --- |
| 101 | 4 | 0 | -4 | 3 | 0 |
| 202 | 8 | 4 | -4 | 3 | 1 |
| 20261030 | 3 | 17 | +14 | 2 | 2 |
| 303 | 4 | 1 | -3 | 1 | 0 |
| 31102026 | 5 | 3 | -2 | 2 | 1 |
| 404 | 2 | 6 | +4 | 0 | 1 |
| 505 | 4 | 1 | -3 | 2 | 1 |
| 606 | 1 | 6 | +5 | 0 | 1 |
| 707 | 3 | 14 | +11 | 0 | 3 |
| 8675309 | 0 | 13 | +13 | 0 | 3 |
| **All** | **34** | **65** | | **13** | **13** |

| Measure | One-sided p (0.05 or less needed) | Median difference (1 or more needed) | |
| --- | --- | --- | --- |
| **Overworld deaths,** the main measure | **0.132** | 1 | **not met: not confirmed** |
| Overworld first deaths, the second | 0.565 | -0.5 | no rise |

Five seeds rose and five fell. The total nearly doubled because four seeds rose by a lot, which is what the ranked test is there to
discount: one respawn spiral adds many. By the card, the midpoint build (`a0b247e4`) is not run, and we move on.

**Not confirmed is not "no rise".** The card said before the batch that a rise of the container's size would be missed 11 to 41 times in
100, and a smaller one more often than not.

**One figure the rule does not use, given so that nobody finds it later and takes it for the answer:** all deaths, Nether included, went
from 45 to 98, and the same test gives p 0.040 with a median of 6.5. It was not named in the card, so it decides nothing. Of the 53
added, 31 are the Overworld's above and 22 the Nether's, where crossings went from 15 to 41 and deaths from 11 to 33, about one for each
visit in both.

## Beside it, deciding nothing

**Where players spent their Overworld time, and died** (armed is a sword held):

| Stage | | e40c11r: player-hours, deaths, an hour | e40c12r: player-hours, deaths, an hour |
| --- | --- | --- | --- |
| Before End | armed | 33.5, 9, 0.27 | 41.3, 17, 0.41 |
| | unarmed | 9.4, 9, 0.96 | 8.2, 4, 0.49 |
| End: Prepare | armed | 20.9, 4, 0.19 | 9.7, 3, 0.31 |
| | unarmed | 43.4, 11, 0.25 | 12.6, 17, 1.35 |
| Later in End | armed | 3.1, 1, 0.32 | 42.0, 24, 0.57 |

The newer build's players leave Prepare (64 player-hours against 22) and spend that time on the way to a portal (3 against 42). That is
what #733 and #747 were for. Twenty-three of the 31 added deaths came in that later stage. Twelve of e40c12r's 17 unarmed deaths in Prepare
are one seed's.

**The exit bars,** as on any ten seeds:

| Bar | e40c11r | e40c12r |
| --- | --- | --- |
| First iron pickaxe, median under 30 min | 20.5 min, met | 24.6, met |
| Portal lit, 7 of 10 | 10, met | 9, met |
| Stuck under 10%, 7 of 10 | 0, not met | 1, not met |
| Deaths a game hour, median 0.5 or less | 1.125, not met | 2.375, not met |

The official stuck figure adds the three players' stuck minutes over one game's length, so it can pass 100%. Below ground with no pickaxe:
47.7% of player time, against 42.1%.

**Thinking slices refused for time:** 1.3% of all in e40c11r, 2.5% in e40c12r. By seed the deaths do not follow it: 8675309 lost
7.7% in the newer batch and rose by 13, but 20261030 lost 2.2% and rose by 14, and 505 lost 3.4% and fell by 3.

## Where the data is

`claude/corpus-data-e40c11r-consoles-1222`, `e40c11r/`: the consoles, results and the tables' source.
