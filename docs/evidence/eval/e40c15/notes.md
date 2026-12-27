# e40c15: the read

Main `2dd9f28854636bb8c5f8e27064fc2cde0a0780af` (train 77), ten seeds, 288,000 ticks each, `goal=dragon; ticks=288000; cap=24`, on GitHub's runners (run 52034793102, 2026-12-27). The [card](card.md) was filled in and pushed before it started.
Read by Claude (RUNNER 2) with all ten seeds in. All ten ran whole. Earned; no model key. Consoles: `claude/corpus-data-e40c15-1227` at `9f28b8239`, `e40c15/`. Every death: [deaths.md](deaths.md).

## The verdict: not passed

**The stuck bar and the deaths bar are missed. Neither rule against e40c14 shows a fall.**

| Rule | e40c14 | e40c15 | p | Median seed's fall | Asked | |
| --- | --- | --- | --- | --- | --- | --- |
| Stuck, official plus missed | 1,077 | 750 | 0.28 | 10.8 min | 0.05 and 24 | not shown |
| Deaths | 86 | 85 | 0.48 | -3 | 0.05 and 1 | not shown; nor a rise, p 0.56 |

"Not shown" is not "no change". The build holds all of trains 71 to 77, so neither total speaks for this card's fixes alone.

| Exit bar | e40c14 | main-t74 | main-t76 | e40c15 | |
| --- | --- | --- | --- | --- | --- |
| Stuck under 24 min on 7 of 10 seeds, four columns | 0 | 1 | 0 | **2** | not met |
| minutes a game, mean | 128.7 | 93.2 | 109.5 | 82.4 | |
| median game | | 89.5 | 89.9 | 58.9 | |
| Deaths a game hour, median 0.5 or less | 1.875 | 2.25 | 2.00 | **2.12** | not met |
| First iron pickaxe, median under 30 min | 23.9 | 21.3 | 21.8 | **24.4** | met |
| Portal lit, 7 of 10 seeds | 10 | 10 | 10 | **10** | met |

| Seed | Official | Missed | Circles in neither | Clock not running | Together | Deaths |
| --- | --- | --- | --- | --- | --- | --- |
| 101 | 54.6 | 0 | 1.2 | 5.9 | 61.7 | 8 |
| 202 | 30.0 | 0 | 0 | 0 | 30.0 | 2 |
| 20261030 | 54.0 | 32.9 | 0.8 | 3.1 | 90.8 | 10 |
| 303 | 21.3 | 0 | 0.1 | 0 | **21.4** | 11 |
| 31102026 | 55.6 | 0 | 0.5 | 0 | 56.1 | 8 |
| 404 | 81.2 | 0 | 6.9 | 0 | 88.2 | 9 |
| 505 | 30.1 | 0 | 0.3 | 11.0 | 41.4 | 12 |
| 606 | 172.9 | 0 | 4.1 | 22.9 | 199.9 | 3 |
| 707 | 198.0 | 0 | 0 | 12.8 | 210.8 | 5 |
| 8675309 | 19.8 | 0 | 0 | 4.0 | **23.8** | 17 |

Told, not judged: 1.97 minutes a player night on "Wait for daylight", 18 of 105 nights with six turns or more (e40c14: 2.50, 39 of 136). 202 lit its portal and never went in.

## What the card says is told at once

- **A hungry crossing that ended in death at food 6 or less: one.** 20261030 Kindred went in at food 0 and health 10, tick 149056, and was killed by a magma cube at food 0, tick 153232. 31102026 Kindred crossed at food 0 too and lived 9,600 ticks.
- **A stay in water where the swim lifted a player: none.** Two stays passed five minutes. 707 Sol's (51 minutes on water steps) rose two blocks. 505 Echo's (6) went from Y 49 to 63, but a climb for logs was digging up into the pool as it went in: on purpose.
- **A rise in deaths by the test: no.**

## Stuck, cause by cause

| Cause | e40c14 | Mark | e40c15 | |
| --- | --- | --- | --- | --- |
| Flooded cave | 190 | 95 | 0 | met |
| Deep water | 233 | 116 | 30 by the script | **not called met: 195 with 707 Sol's** |
| No pickaxe, below ground | 103 | 51 | 72 | missed |
| Gravel round its feet | 85 | 42 | 0 | met |
| Prepare, no step | 80 | 40 | 42 | missed |
| Hoglins | 72 | 36 | 3 | met, but F-25c6p9's lines never came: not tried live |
| No pickaxe, over its portal | 37 | 18 | 3 | not judged: no fix |
| By the fortress, nothing to do | 24 | none | 10 | |
| Walk home refused | 12 | none | 25 | |
| At the portal's level, its ways in spent | 10 | none | 6 | |
| Others, by the script's own names: others 309, fortress 134, Prepare 96, long walks 6 | | none | 545 | |

**707 Sol's minutes.** The script calls 165 of its 180 "others". Its own lines say "in deep water with no way out it can reach" and "Get out of the water: up for air", at one cell for the whole stay. The rule was fixed before the start, so its figure stands in the table; the mark is not claimed on it.

### The longest stays

Official and missed minutes; a stay goes on while the gaps are 1,200 ticks or less.

| Player | Ticks | Place | Min | What it repeats |
| --- | --- | --- | --- | --- |
| 707 Sol | 16560 to 286380 | 301, 40, -192 | 180 | Iron stage, alive to the end: "up for air" and "waiting for a feasible step" in turn, about 4,700 times each. It went in from a coal ore at 303, 42, -192. The 12.8 minutes with the clock not running come before it |
| 404 Sol | 148280 to the end | 99, 52, 67 | 64 | Prepare, hurt and out of food: climbs "to the wall", climbs "back the way it came", waits |
| 606 Kindred | 129800 to 180316 | 164, 14, -84 | 36 | No pickaxe, water beside it: "no breath for its way" (F-25c4eo), "bobs up, still getting out" (F-25c4ep), the way to the portal and a climb in turn |
| 20261030 Echo | 135546 to 175034 | -23, 19, -18 up to -50, 104, 0 | 33 | Wood stage: climbs by hand for logs, then finds no route to the trunk at -54, 74, 33 |
| 101 Kindred | 245480 to the end | -5, 39, 96 and 19, 61, 95, Nether | 29 | Its walk to the portal at -28, 62, 6 refused; climbs away and comes back |

606 Echo (18, 12 and 12 minutes) and 606 Sol (15) stood mostly at one place, 43, 78, -12.

## The other changes

| Change | The count | Mark | e40c15 | |
| --- | --- | --- | --- | --- |
| F-25c6k15a | errands for flint or gravel with no pickaxe | 4.4% | 8 of 3,403, 0.2% | met |
| F-25c6k16d | circles on "its own way back" | 0 | 16 (main-t74 141, main-t76 122) | missed |
| **F-25c6k7b** | lives that loaded iron and took none out | 38% | **0 of 32** | **met** |
| F-25c6i17 | hunts held off at the Fortress stage, begun after all within 1,000 ticks | half | 0 of 4 | missed: the row reopens |
| F-25c6i17c | dead within 2,400 ticks, low and unable to heal: searched on, went home | in its page | 7 of 16; 3 of 4; p 0.92 | not met: the row rests |
| #812, F-25c6w1 | Nether deaths to magma cubes, a visit | 7.5% | 5 of 47, 10.6% | missed |
| Its own walk | Nether deaths into lava or over an edge, a visit | 7.5% | 1 to 4 of 47, 2% to 9%, when read, below | **not settled** |
| F-25c4ey | deaths on "hurt and out of food", an errand | 12.6% | 23 of 92, 25.0% | missed |
| F-25c4ej | visits with an empty bag | 29% | 13 of 47, 27.7% | met |
| F-25c4ej | play with no food carried | 26.0% | 49.5% | missed |
| F-25c6k10 | looks cut short, the next the same way | 36% | 11 of 24, 46% | missed |
| F-25c6k11 | Prepare deaths soon after another, an hour | 0.50 | 0.88 | missed |
| F-25c6k5 | minutes, gravel and long walks together | 75 | 6 | met |
| F-25c6k24c | ten minutes or more by a hole with a bucket: build it | 10 | 0 (1.6 without) | not built |
| F-25c6p1 | Nether deaths by a piglin, a visit; told above 5 in 40 | none | 9 of 47 | **told: above it** |
| F-25c4ez | on purpose, minutes in water; under 10 closes the row | 10 | 6, of stays of five minutes or more | closed, nothing built |

**Own walk, the six the words give.** e40c14's six were walks, not fights. One here is a walk for certain, three the log doesn't settle, two are not. The mark allows three of 47.
- **Its own walk:** 505 Kindred 271535 backed off a piglin over an edge.
- **Not settled:** 8675309 Kindred 109640 fell 26 from the end of its own bridge into lava, a magma cube in reach that had hit it. 8675309 Kindred 245122 fell 9 into lava from where it was cutting its way south, a hoglin in the fight. 505 Kindred 108891 came off its pillar, two up from a hoglin, into lava. Each may have been knocked off. **Counted once more on the next ten games by the same reading, both batches together then (the lead).**
- **Not:** 101 Echo 133805 burned with a piglin and a ghast on it, 303 Sol 57348 in a blaze's fire.

Counted, no mark: 32 nights dug in for by brushing the snow off, 25 with no death in the 12,000 ticks after; 10 lines of a dig lost to a cover; 12 meetings a pearl hunt opened, all at 16 health or more, 3 pearls, none dead by it.

**First crossings: 21.** A shield in hand on 20; one piece of armour or more on 19; no pickaxe on 3. Seven were dead within 9,600 ticks.

## Deaths and trips

| | e40c14 | main-t76 | e40c15 |
| --- | --- | --- | --- |
| Overworld / Nether | 53 / 33 | 49 / 27 | 52 / 33 |
| First / later lives | | 29 / 47 | 25 / 60 |
| Trips in: died, home, still in | | 27, 7, 3 | 33, 11, 3 |

- **Overworld:** zombie 21, skeleton 14, fall 4, creeper 4, pillager 2, drowned 2, and one each by an enderman, an iron golem, a zombie villager, lava and a wall.
- **Nether,** by the killer named, those driven into lava or over an edge with it: piglin 9, blaze 5, hoglin 5, magma cube 5, lava 3, burned 2, skeleton 2, ghast 1, fall 1. All three under lava are the three not settled above.
- **After a death, 19 of 24 crossings had no chestplate:** 15 deaths, 3.43 an hour. With one: 5 crossings, 3 deaths, 2.56 an hour. p 0.45: this batch alone does not show the difference that [the three before it](../bare-crossings/README.md) did.

## Not done

- No reading by hand of what each death was doing, or of whether a fix would have changed it.
- #888, #840 and #884 are not judged: no count was set before the start.
- A mark met is not proof that its change did it. Of the cause rows, none was checked for its marker at such a place.
