# e40c12r-6927f5d: the read

Main `6927f5d8` (train 53), ten seeds, 288,000 ticks each, `goal=dragon; ticks=288000; cap=24`, on GitHub's runners (run 51097414666).
Its [card](card.md) was committed before it started. Read by Claude (RUNNER 2), 2026-12-22. All ten ran whole: exit 0, no hung stop,
0 item violations, no time out of allowance. Earned; no model key. Consoles and every table's source:
`claude/corpus-data-e40c12r-consoles-1222` at `cb6be3ad`, `e40c12r/`.

**Runner batches are compared only with runner batches.** On the four seeds run in both places the container refused the players
13 to 16% of their thinking slices, the runner 1 to 3% (CI SPEED's count).

## By seed

| Seed | Official stuck, team min (over 240) | Of it latched | No pickaxe, below ground | Deaths | Overworld / Nether | Iron pickaxe, min | Portal lit | Nether entered | Crossings | Saw a fortress |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 101 | 336.2 (140.1%) | 267.2 | 64.7% | 2 | 0 / 2 | 14.9 | 33.7 | 50.6 | 2 | yes |
| 202 | 192.4 (80.2%) | 162.4 | 34.7% | 5 | 4 / 1 | 26.4 | 69.0 | 145.6 | 4 | yes |
| 20261030 | 37.5 (15.6%) | 4.5 | 29.7% | 22 | 17 / 5 | 22.8 | 86.3 | 96.3 | 7 | no |
| 303 | 36.0 (15.0%) | 0.0 | 41.7% | 14 | 1 / 13 | 28.3 | 60.1 | 60.7 | 14 | yes |
| 31102026 | 62.2 (25.9%) | 14.2 | 57.0% | 4 | 3 / 1 | 85.0 | 118.0 | 118.7 | 3 | yes |
| 404 | 269.8 (112.4%) | 203.8 | 44.3% | 8 | 6 / 2 | 22.3 | 36.1 | 36.7 | 2 | no |
| 505 | 436.9 (182.0%) | 403.9 | 65.9% | 4 | 1 / 3 | 20.4 | 38.2 | 39.8 | 3 | no |
| 606 | 130.5 (54.4%) | 100.5 | 40.9% | 11 | 6 / 5 | 16.9 | 43.3 | 53.9 | 5 | no |
| 707 | 9.0 (3.8%) | 0.0 | 24.8% | 14 | 14 / 0 | 39.6 | - | - | 0 | no |
| 8675309 | 205.2 (85.5%) | 169.2 | 17.3% | 14 | 13 / 1 | 31.5 | 46.5 | 60.1 | 1 | no |

The official stuck figure is the three players' stuck minutes added together over the length of one game, so it can pass 100%. "No
pickaxe, below ground" is [the second figure](../no-pickaxe.md), a share of all three players' time.

## Against the exit bars

| Bar | e40c12r | |
| --- | --- | --- |
| First iron pickaxe, median under 30 min | 24.6 min | met |
| Portal lit, 7 of 10 | 9 of 10 | met |
| Stuck under 10%, 7 of 10 seeds | 1 of 10 (707, which lit no portal) | not met |
| Deaths a game hour, median 0.5 or less | 2.375 | not met |
| Rung c: fortress, rods, a safe return, 8 of 10 | no rods on any seed; a fortress seen on 4 | not met |

## Where the time went

54 stays of 20 game minutes or more in one place (about 16 blocks sideways, any height), 3,066 minutes, grouped by fixed rules:

| Cause | Stays | Minutes | Share | Official stuck in them |
| --- | --- | --- | --- | --- |
| No way to a lit portal: **no pickaxe left for the dig down**, and none made after (F-25c6k6) | 9 | 951 | 31% | 815 |
| No way to a lit portal, otherwise | 14 | 590 | 19% | 199 |
| Below ground with no pickaxe, digging up by hand | 20 | 998 | 33% | 78 |
| Beside its own lit portal, not able to step in (202 Kindred, 101 Echo; read by hand) | 2 | 275 | 9% | 212 |
| Mining, casting, fishing | 6 | 144 | 5% | 30 |
| Waiting in Prepare | 2 | 56 | 2% | 13 |
| Out of the water (F-25c4eo) | 1 | 51 | 2% | 3 |

- **The portal stays are mostly right over the portal,** 0 to 12 blocks across and 38 to 114 above it. The walk is refused, the dig
  down (F-25c6k) is refused and given up. The worst seed is 505: Sol 180, Kindred 174 and Echo 120 minutes, all to the run's end.
- **The largest single cause is a worn-out pickaxe at the dig down** (the lead's reading, checked here stay by stay). In all nine the dig
  was refused with "cannot break" on three or four sides, the player's last pickaxe since its death was made before that, and none was
  made or picked up after it to the stay's end:

  | Stay | Minutes | Pickaxes since its last death | When it wore out |
  | --- | --- | --- | --- |
  | 505 Sol | 180 | 1, wooden | before the dig began (tick 57958; the dig 72008) |
  | 505 Kindred | 174 | 2, wooden and stone | during it |
  | 101 Sol | 157 | 1, wooden | during it, Y 75 to 46 |
  | 404 Echo | 135 | 1, wooden | during it, Y 69 to 37 |
  | 505 Echo | 120 | 2, wooden and stone | during it |
  | 404 Kindred | 77 | 1, wooden | during it, Y 38 to 33 |
  | 101 Echo (from tick 215405) | 49 | 1, wooden | before (205271; 233276) |
  | 202 Sol | 39 | 1, wooden | during it, Y 51 to 22 |
  | 606 Sol (from tick 130491) | 20 | 1, wooden | before (122309; 130551) |

  The first six are the lead's: 842 minutes, 771 of the 1,716 official stuck minutes (45%). All nine are 951 and 815 (47%).
- **The rest of the portal stays:** most of 8675309's and 606's, where the dig was refused for another reason or never asked for.
- With the hand-digging, players with no pickaxe are about two thirds of all the minutes.

## Deaths: 98

| | Overworld | Nether |
| --- | --- | --- |
| Deaths | 65 | 33 |
| With no armour | 49 | 17 |
| A player's first / a repeat | 13 / 52 | 14 / 19 |
| Most often by | skeleton 21, zombie 19, spider 8, creeper 5 | lava 11, piglin 8, fire and burning 8, magma cube 2 |

Overworld deaths by stage, armed meaning a sword in the inventory (a timeline checked against the inventory at 89 deaths, right at 88):

| Stage | | Player-hours | Deaths | An hour |
| --- | --- | --- | --- | --- |
| Before End | armed | 41.3 | 17 | 0.41 |
| | unarmed | 8.2 | 4 | 0.49 |
| End: Prepare | armed | 9.7 | 3 | 0.31 |
| | unarmed | 12.6 | 17 | **1.35** |
| Later in End | armed | 42.0 | 24 | 0.57 |
| | unarmed | 0.1 | 0 | |

Twelve of the 17 unarmed deaths in Prepare are one seed's, 20261030.

## Crossings: 41

20 first, 21 again. 20 with nothing edible held, 26 with fewer than three, 4 at food 6 or less. 15 with fewer than three and no day
look for food spent. **Four of those 15 ended in a death at food 6 or less** ([F-25c4ea1](../../F-25c4ea1.md), reopened by it): 606 Echo
(9 going in, 0 at death, fire), 101 Echo (2, 1, lava), 20261030 Kindred (6, 4, piglin), 31102026 Echo (9, 6, lava). Hunger is not shown
to be the cause of any.

## F-25c6k, met

A teammate reached and crossed a teammate's lit portal far below it, three times; see [F-25c6k](../../F-25c6k.md).

## Not read here

The distance to the nearest blaze spawner, and each Nether visit's stay in detail. Both can be read from the kept worlds (14 days) and the consoles.
