# e40c16 and F-25c4gt's trial: the read

Twenty full games, 2026-12-27, all whole. Arm A is e40c16: `7f304b2f6` (main with train 80, and #1058), run 52068583141. Arm B is the trial: `a5357e58d`, the same with `holdkit=on`, run 52070287297.
Read by Claude (RUNNER 2) by the [card](card.md), filled in and pushed before each arm began, with all twenty in. #1058's own CI passed, so the batch stands. Earned; no model key. Consoles: `claude/corpus-data-e40c16-1227` at `e5ac35a3c`. Every death: [deaths.csv](deaths.csv).

## The trial: all three marks met

| | A | B | B of A | Mark | |
| --- | --- | --- | --- | --- | --- |
| Deaths | 87 | 64 | **74%** | at most 75% | met |
| Portals lit | 10 | 10 | **10** | at least 8 | met |
| Stuck minutes a game, four columns | 104.7 | 71.4 | **68%** | at most 115% | met |
| *Warning: games with a crossing after a death* | 8 | 8 | | fewer than half of A's | not raised |

| Seed | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Deaths, A | 9 | 5 | 12 | 6 | 7 | 14 | 5 | 12 | 8 | 9 |
| Deaths, B | 4 | 3 | 10 | 8 | 6 | 8 | 3 | 6 | 10 | 6 |
| Stuck, A | 65 | 207 | 12 | 71 | 62 | 51 | 430 | 47 | 48 | 52 |
| Stuck, B | 59 | 98 | 39 | 36 | 27 | 79 | 116 | 36 | 59 | 164 |

**How firm:**
- **The deaths mark is met by one death:** 65 would still be 75%, 66 not. By seed the fall has p 0.024, one-sided (told, not a mark).
- **Without 606 it is 77%.** Eight of A's 12 deaths there were at one Nether portal, among magma cubes with lava beside it; B's portal stood two blocks off and had none.
- **A lost a player for good on 505** (below). That takes deaths from A and not from B. It put 200 stuck minutes into A: without them B is at 84%, still met.

**Where the fall is:**

| | A | B |
| --- | --- | --- |
| First lives: Overworld, Nether | 16, 11 | 12, 15 |
| Later lives: Overworld | 40 | 30 |
| **Later lives: Nether** | **20** | **7** |
| Hours in the Nether | 4.8 | 7.2 |
| Crossings after a death | 33 | 15 |
| of them without armour | 19 | 0 |
| Chestplates made at Prepare after a death | 0 | 9 |
| Players that saw a fortress; rods | 9; 0 | 9; 0 |

The trial acts only after a death, and there the fall is. Whether the 10 fewer Overworld deaths come from it is not shown.

### How long it holds

By the trial's own lines ([held.py](held.py)). "Would have crossed" means that the kit's own clock ran out, not that the player would have been over at once.

- **In 34 later lives, of 64, that clock ran out.** 8 had both pieces later, after 12,000 to 76,000 ticks more, the middle some 41,000 (35 minutes). 10 died without them. **16 were still held at the game's end.**
- In all 16 lives came to have both, 7 of them as the gate opened. The other 9 took 30,000 to 112,000 ticks from there.
- 12 of the 64 lives crossed.

## A player blocked for good

**A's 505 Sol, tick 47583:** falling, it poured its water bucket to break the fall and landed in lava. `NativeClutchAction`: "Clutch conservation check failed; reconcile: water buckets 1 to 0, empty buckets 1 to 1, poured, not scooped". The player died in that moment, left the player list "by its own body", and never came back: 240,000 ticks, five sixths of its game.

**Main-t76's 20261030 Sol went the same way** at tick 198939 ("Native action outcome requires reconciliation"), for 89,000 ticks. Its page does not say so: I missed it there. In main-t72c, t73, t74 and e40c15 and in arm B there is none.

## Arm A by itself: not passed

| Exit bar | main-t76 | e40c15 | e40c16 | |
| --- | --- | --- | --- | --- |
| Stuck under 24 min on 7 of 10 seeds | 0 | 2 | **1** | not met |
| minutes a game: mean, median | 109.5, 89.9 | 82.4, 58.9 | 104.7, 56.8 | |
| Deaths a game hour, median 0.5 or less | 2.00 | 2.12 | **2.12** | not met |
| First iron pickaxe, median under 30 min | 21.8 | 24.4 | **22.4** | met |
| Portals lit, 7 of 10 | 10 | 10 | **10** | met |

| Row | The count | Mark | |
| --- | --- | --- | --- |
| **F-25c4ea1** | 11 Nether deaths of players that went in under 18 food with nothing to eat; 21 such crossings | 4 or more: it comes back | **comes back** |
| **F-25c6k7c, F-25c4gg 3** | 0 chestplates made at Prepare after a death | 1 or fewer: k7c to the lead, gg out | **missed** |
| F-25c4gg 1 | 9 nights with its line, 1 cut off by the end; 1 of 8 dead by tick 3,000 of the next day | 20 nights at least | can't be judged |
| F-25c4gg 2 | of 7 alive at dawn 1 had such a pickaxe, 6 not told: no recording that night | more than a quarter without | can't be judged |
| Own walk, with e40c15 | here 1 certain and 1 open of 49; together 2 and 4 of 96, at most 6% | 7.5% or fewer | met |
| F-25c4ff | 188 spells, 203 seconds; e40c14 138, 138 | its page's | no fall |
| F-25c6n26, n22 | searches out of a portal "expanded 1, standing false": 23, 22 of them on 606; e40c15 84 and 82 | none | |

- **F-25c4ea1's hold gave up:** "let through hungry" 43 times, 20 for nothing gained by day, 14 after a whole day's light, 9 with a meal eaten.
- **Own walk, by hand.** Certain: 101 Kindred 151460, off its own bridge into lava, no mob nearer than 12. Open: 20261030 Kindred 97712, burned walking home at 0.1 health. Not walks: the five on 606, each among four to nine magma cubes at its portal.
- Beside e40c15's rows: magma cubes 6 of 49 visits; empty bags 22 of 49.

## The longest stays

| Player | Ticks | Place | Min | What it repeats |
| --- | --- | --- | --- | --- |
| A 505 Sol | 47583 to the end | -80, -56, 25 | 200 | nothing: blocked, above |
| A 202 Echo | 78500 to the end | -64, -54, 153 | 145 | "Walk into the portal", done some 36,700 times, "no head room over it" (F-25c6r1) |
| A 505 Echo | 78014 to the end | -92, 48, -50 | 128 | the clock not running: clears -92, 47, -49 by hand and fills it again |
| B 8675309 Kindred | 106240 to the end | 252, 55, 235 | 106 | Prepare, hungry: a climb "to the wall" that finds no step |
| A 505 Kindred | 196040 to the end | -82, 63, 2 | 46 | climbs about over its portal at -82, -25, 2, no route to it |
| B 505 Kindred | 211280 to 281886 | -77, -27, 57 | 32 | the walk to its portal, in water |

## What this can't tell

- Ten games an arm. Deaths were 98, 76, 85 and 87 in the last four batches of main.
- Nothing here says that the kit itself keeps a player alive: a held player also makes fewer trips.
- The deaths were not read one by one.
