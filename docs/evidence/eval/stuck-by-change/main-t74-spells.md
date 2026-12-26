# main-t74: every stuck spell of three minutes or more, and what reaches it

Claude (REFACTOR), 2026-12-26, at the lead's word. Main with train 74, run 51981105459, ten games, 932 stuck minutes. A read; no code, nothing played. [Every spell as CSV](main-t74-spells.csv); [the conditions the script asks](main-t74.csv).

**370 of the 932 minutes are reached by nothing. The largest part they share is a player behind its own wall with a mob outside: 94 minutes, 57 of them one healthy player.**

| | Minutes | A game |
|---|---|---|
| Reached by a change being built or approved | 431 | 43.1 |
| Reached by a change on main since main-t74 (trains 75 and 76) | 35 | 3.5 |
| Reached by a change that rests | 97 | 9.7 |
| **Reached by none** | **370** | **37.0** |
| Together | 932 | 93.2 |

- **"Reached" means the change's condition held in that spell.** It is an upper bound: a freed player may be held by something else.
- **What is on main and being built leaves 47 minutes a game at best,** and 36 with the three proposals below. With what rests as well it is 27. The ladder asks for under 24 on 7 of 10 games; these are means.
- The rows of spells below sum to 878. The other 54 are circles of under three minutes each, all of F-35c2's and F-35c3's kind, and are counted as being built.

## By game

| Seed | Now | On main and being built | And the three proposals | And what rests |
|---|---|---|---|---|
| 101 | 125.3 | 91.3 | 57.7 | 57.7 |
| 202 | 123.2 | 30.0 | 18.0 | 18.0 |
| 20261030 | 65.3 | 30.7 | 30.7 | 30.7 |
| 303 | 73.7 | 73.5 | 73.5 | 73.5 |
| 31102026 | 66.3 | 35.3 | 35.3 | 28.7 |
| 404 | 125.9 | 108.5 | 108.5 | 18.0 |
| 505 | 105.2 | 63.8 | 6.9 | 6.9 |
| 606 | 192.8 | 15.0 | 15.0 | 15.0 |
| 707 | 15.4 | 9.2 | 9.2 | 9.2 |
| 8675309 | 39.2 | 9.4 | 9.4 | 9.4 |
| **A game** | **93.2** | **46.7** | **36.4** | **26.7** |
| **Under 24** | **1 of 10** | **3 of 10** | **5 of 10** | **6 of 10** |

- **The bar is by game: 5 of 10 with the three proposals, for the 7 asked.** 20261030 and 31102026 are close; 303, 404 and 101 are not.
- **The column with the proposals counts F-25c4gj, which rests by its count below:** without it 101 stays at 91 and the mean is 39.8; the games under 24 are the same five.
- **404 is the storm** (F-25c6k39, rests): without it the game would be at 18.

## What reaches the rest

| Change | Stands | Minutes |
|---|---|---|
| F-25c6n26, out of a portal penned by lava (606) | being built | 165 |
| F-35c2 and F-35c3 (F-25c6k25 and F-25c4ea1 also hold in 20 and 11 of them) | being built | 138, the 54 of circles in it |
| F-25c6n24, a pickaxe made in the Nether (202 Echo) | being built | 93 |
| F-25c4gc, a pickaxe before the look for food | approved, waits for F-25c6n24 on main | 35 |
| F-25c6k30, stopped for a mob on its move elsewhere | main, train 75 | 26 |
| F-25c4ga, two stands for one cell | main, train 76 | 9 |
| F-25c6k39, a storm taken for the night (404) | rests | 91 |
| F-25c6n25, no makings in the Nether | counted as resting | 7 |

- **F-25c6n22 and F-25c4gb reach nothing here** that another does not.
- **F-25c6k30's 26 are generous:** in 20 of them (101 Kindred) most of the time is digging by hand for wood.
- **F-25c4gc's 35 too:** it gives a pickaxe, and finds no animal.

## What none reaches: 370 minutes, by what they share

| Shared | Minutes | Spells | Players |
|---|---|---|---|
| Behind its own wall, a mob outside | 94 | 4 | 3 |
| Slow work, or many short things, no one fault seen | 69 | 20 | 14 |
| Digs by bare hand, nothing in its bag to make a tool of | 52 | 5 | 4 |
| In the water and out again | 40 | 8 | 2 |
| Up by one way, down by another (F-25c6k33's kind) | 28 | 9 | 8 |
| No step at all, for causes that differ | 27 | 8 | 7 |
| Looks about for animals, wood or water | 18 | 6 | 5 |
| In rock with a pickaxe, the climb gives nothing, only a walk home, which is refused | 15 | 5 | 4 |
| On to the fortress and off it | 15 | 4 | 3 |
| Fishing rod and water bucket put each other out of one slot | 12 | 2 | 1 |

**How the four largest named ones go:**

- **505 Kindred, 57 minutes, 20 health, a stone sword, one to three zombies outside.** The seal is meant to hold for two minutes and then the goal goes on. It does: the player opens one block, sees the zombies and seals again, 29 times. Each seal starts its two minutes anew. F-25c6k35 does not reach it, as the seal is asked for before the fight.
- **303 Sol, 33 minutes, 1.5 health, no pickaxe, a zombie outside, until a skeleton killed it.** Another matter: it can't heal and can't win the fight.
- **101 Kindred, 34 minutes.** Its frame's stand is under a small natural fall. The way out of the water leads off the stand, and the cast leads back on to it before the block it came to clear is broken.
- **101 Echo, 24 minutes.** From Y -54 to -14 by hand. It gets on, at a bare hand's pace.

## Three proposals

1. **A seal opened on to the same mobs is not closed again at good health:** the player fights them one at a time from the gap. 57 minutes. Filed as F-25c6k40, with LOOPS.
2. **On a cast's stand, water that only runs past its feet is not water to get out of.** 34 minutes. Filed as F-25c4gj; counted below, and it rests.
3. **The rod never takes the water bucket's slot, nor the bucket the rod's while it fishes.** 12 minutes, a small change. Filed as F-25c4gk, for CENSUS 2.

The digs by hand are larger than the last, but I see no rule for them.

## F-25c4gj counted in thirty games: its mark is missed

**The mark, set by the lead before the count:** at least 30 minutes, with 2 players or more, in main-t72c, main-t73 and main-t74.
**The count: 40 minutes, but one player,** 101 Kindred here. So it rests.

- **What is counted:** cast steps and "Get out of the water" by turns, six changes or more, within 8 blocks, no other step for over 200 ticks, "stand in front of the frame site" among them at least three times. The minutes are the whole run's, casting included, so they are more than the 34 stuck ones. By [`cast_in_water.py`](cast_in_water.py).
- **With two changes enough, no other player comes in.**
- **Beside it, not on a stand:** 707 Sol on main-t72c, 17 minutes from tick 101,732, walks toward its lava and out of the water by turns. That is F-25c4ez's and F-35c2's ground.

## Every spell

### Reached by none

| Player | From tick | Minutes | Column | What it was at | Why it did not get on | Change |
|---|---|---|---|---|---|---|
| 505 Kindred | 77462 | 56.9 | held | behind its own wall, a mob outside | 20 health, a stone sword, one to three zombies outside, 57 minutes | - |
| 303 Sol | 217100 | 28.3 | official | behind its own wall, a mob outside | 1.5 health, no pickaxe, a zombie outside, to its end | - |
| 101 Echo | 47331 | 24.3 | missed | digs by bare hand, nothing in its bag to make a tool of | up from Y -54 to -14 by hand; its bag was empty | - |
| 101 Kindred | 65058 | 9.3 | held | in the water and out again | the same stand | - |
| 101 Sol | 243200 | 8.8 | official | digs by bare hand, nothing in its bag to make a tool of | up for wood by hand, a night in it | - |
| 20261030 Sol | 143128 | 8.8 | held | digs by bare hand, nothing in its bag to make a tool of | digs in for the night by hand | - |
| 101 Kindred | 47202 | 8.0 | held | in the water and out again | the same stand | - |
| 31102026 Echo | 119220 | 7.4 | official | slow work, or many short things | a dig down to its portal and three nights | - |
| 101 Kindred | 82975 | 7.3 | held | in the water and out again | the same stand | - |
| 202 Sol | 77240 | 6.0 | official | two steps undo each other | rod into slot 8 over the bucket, bucket into slot 8 over the rod | - |
| 202 Sol | 86500 | 6.0 | official | two steps undo each other | the same | - |
| 303 Kindred | 205800 | 6.0 | official | on to the fortress and off it | on to its one known brick, off to look north, on again | - |
| 606 Echo | 84660 | 6.0 | official | no step at all, other causes | on a ledge: walks to wood and home refused | - |
| 20261030 Sol | 182177 | 5.8 | held | digs by bare hand, nothing in its bag to make a tool of | up for food by hand | - |
| 303 Sol | 214558 | 4.9 | held | behind its own wall, a mob outside | the same stay | - |
| 31102026 Kindred | 176100 | 4.2 | official | slow work, or many short things | night, wood, animals | - |
| 31102026 Kindred | 228704 | 4.2 | held | digs by bare hand, nothing in its bag to make a tool of | up by hand under its portal | - |
| 20261030 Echo | 110681 | 4.1 | held | slow work, or many short things | heals behind its wall | - |
| 31102026 Sol | 127360 | 3.9 | official | slow work, or many short things | night, wood, rabbits | - |
| 505 Echo | 196900 | 3.9 | official | up by one way, down by another | to the wall and back, by hand | - |
| 303 Sol | 205065 | 3.7 | held | slow work, or many short things | heals behind its wall | - |
| 303 Echo | 260565 | 3.6 | held | behind its own wall, a mob outside | a zombie outside | - |
| 101 Sol | 233300 | 3.5 | official | up by one way, down by another | its own way back 39 %, back the way it came 14 % | - |
| 707 Sol | 86200 | 3.2 | official | no step at all, other causes | 46 % no step, on its way up | - |
| 8675309 Kindred | 169960 | 3.2 | official | no step at all, other causes | hungry, all four looks refused | - |
| 8675309 Sol | 278703 | 3.2 | held | slow work, or many short things | heals, wood, water | - |
| 101 Sol | 34237 | 3.1 | held | slow work, or many short things | heals behind its wall | - |
| 101 Echo | 204700 | 3.0 | official | up by one way, down by another | its own way back and "back the way it came" by turns | - |
| 101 Kindred | 59460 | 3.0 | official | in the water and out again | the frame's stand is under a small fall; the way out of the water leads off it, the cast back on | - |
| 101 Kindred | 77800 | 3.0 | official | in the water and out again | the same stand | - |
| 101 Kindred | 94660 | 3.0 | official | in the water and out again | the same stand | - |
| 101 Kindred | 227780 | 3.0 | official | looks about for animals or wood | looks for animals, just after a death | - |
| 101 Sol | 29140 | 3.0 | official | slow work, or many short things | iron, two ores by turns | - |
| 101 Sol | 171140 | 3.0 | official | looks about for animals or wood | east and west by turns | - |
| 101 Sol | 199540 | 3.0 | official | in the water and out again | the way up for wood leads into the water, the way out back | - |
| 101 Sol | 212220 | 3.0 | official | in the water and out again | the same place | - |
| 202 Echo | 38940 | 3.0 | official | slow work, or many short things | branch mine | - |
| 202 Echo | 101560 | 3.0 | official | slow work, or many short things | flint from gravel | - |
| 202 Kindred | 220580 | 3.0 | official | slow work, or many short things | iron past water | - |
| 202 Sol | 53840 | 3.0 | official | slow work, or many short things | fishes | - |
| 202 Sol | 70040 | 3.0 | official | slow work, or many short things | fish, furnace, iron | - |
| 202 Sol | 207180 | 3.0 | official | slow work, or many short things | down to lava | - |
| 20261030 Echo | 103480 | 3.0 | official | looks about for animals or wood | animals and wood by turns | - |
| 20261030 Echo | 253080 | 3.0 | official | slow work, or many short things | iron and a furnace | - |
| 20261030 Kindred | 81880 | 3.0 | official | up by one way, down by another | its own way back 76 %, 55 of its walks blocked | - |
| 20261030 Sol | 75060 | 3.0 | official | looks about for animals or wood | looks for water | - |
| 303 Echo | 29400 | 3.0 | official | slow work, or many short things | waits for its furnace | - |
| 303 Echo | 255740 | 3.0 | official | shut in by its own wall in rock, the climb asked for gives nothing | has a pickaxe | - |
| 303 Kindred | 76720 | 3.0 | official | looks about for animals or wood | east and west by turns | - |
| 303 Kindred | 83040 | 3.0 | official | looks about for animals or wood | the same | - |
| 303 Kindred | 177840 | 3.0 | official | up by one way, down by another | a notch in sand, up on it and back | - |
| 303 Kindred | 185040 | 3.0 | official | up by one way, down by another | its own way back and back the way it came by turns | - |
| 303 Kindred | 216820 | 3.0 | official | on to the fortress and off it | the same | - |
| 303 Sol | 76780 | 3.0 | official | on to the fortress and off it | the same | - |
| 303 Sol | 210400 | 3.0 | official | shut in by its own wall in rock, the climb asked for gives nothing | has a pickaxe | - |
| 31102026 Kindred | 50140 | 3.0 | official | no step at all, other causes | no look for wood given, far from home | - |
| 31102026 Kindred | 73320 | 3.0 | official | no step at all, other causes | the same, in a hollow in sand | - |
| 31102026 Kindred | 197820 | 3.0 | official | up by one way, down by another | its own way back broken 54 times | - |
| 404 Echo | 96840 | 3.0 | official | slow work, or many short things | walks to wood | - |
| 404 Kindred | 202760 | 3.0 | official | shut in by its own wall in rock, the climb asked for gives nothing | has a pickaxe | - |
| 404 Kindred | 280240 | 3.0 | official | on to the fortress and off it | looks round, no plan on to the fortress | - |
| 404 Sol | 71880 | 3.0 | official | no step at all, other causes | hungry and hurt, no step | - |
| 404 Sol | 227620 | 3.0 | official | shut in by its own wall in rock, the climb asked for gives nothing | has a pickaxe; the step up refused, then only the walk home | - |
| 404 Sol | 233620 | 3.0 | official | shut in by its own wall in rock, the climb asked for gives nothing | has a pickaxe | - |
| 505 Echo | 5540 | 3.0 | official | no step at all, other causes | in its tunnel by water, nothing to mine offered | - |
| 606 Kindred | 103320 | 3.0 | official | slow work, or many short things | clears stone | - |
| 606 Kindred | 232860 | 3.0 | official | slow work, or many short things | iron and a furnace | - |
| 606 Sol | 30620 | 3.0 | official | slow work, or many short things | branch mine | - |
| 707 Echo | 68300 | 3.0 | official | up by one way, down by another | by hand and its own way back by turns | - |
| 707 Kindred | 120040 | 3.0 | official | up by one way, down by another | its own way back, by hand, to the wall by turns | - |
| 8675309 Echo | 132260 | 3.0 | official | no step at all, other causes | held from the fortress for a piglin, no gold | - |

### Being built or approved

| Player | From tick | Minutes | Column | What it was at | Why it did not get on | Change |
|---|---|---|---|---|---|---|
| 202 Echo | 185280 | 75.0 | official | in the Nether without a pickaxe | no plan home, to the end; the same bag | F-25c6n24 |
| 8675309 Kindred | 204420 | 20.1 | official | looks about for animals or wood | hungry to the end, no pickaxe, 220 cobblestone and 24 logs in its bag; three nights in it | F-25c4gc |
| 505 Echo | 74200 | 19.7 | official | portal under it, by turns up and toward it | and F-25c6k30, on main | F-35c2, F-35c3; F-25c6k25 |
| 606 Echo | 126240 | 15.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 606 Echo | 194460 | 15.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 606 Echo | 266380 | 15.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 606 Kindred | 194600 | 15.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 606 Kindred | 257880 | 15.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 606 Sol | 102000 | 15.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 606 Sol | 150000 | 15.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 606 Kindred | 124320 | 12.0 | official | penned in its portal by lava | the part in its portal | F-25c6n26 |
| 606 Sol | 186840 | 12.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 101 Echo | 248740 | 11.3 | official | portal under it, by turns up and toward it | walk and made way to the portal by turns | F-35c2, F-35c3 |
| 20261030 Kindred | 246040 | 11.0 | official | portal under it, by turns up and toward it | hungry, held from its portal, climbs by hand | F-35c2, F-35c3; F-25c4ea1 |
| 606 Kindred | 124320 | 10.8 | official | portal under it, by turns up and toward it | the part over its portal | F-35c2, F-35c3 |
| 202 Echo | 152940 | 9.0 | official | in the Nether without a pickaxe | no way on over the lava sea; cobblestone, planks and sticks in its bag | F-25c6n24 |
| 606 Echo | 153640 | 9.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 606 Sol | 206540 | 9.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 606 Sol | 257680 | 9.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 606 Sol | 276960 | 9.0 | official | penned in its portal by lava | - | F-25c6n26 |
| 505 Echo | 124280 | 8.3 | official | portal under it, by turns up and toward it | and F-25c6k30, on main | F-35c2, F-35c3 |
| 202 Echo | 167500 | 6.0 | official | in the Nether without a pickaxe | the same | F-25c6n24 |
| 31102026 Kindred | 207380 | 4.2 | official | portal under it, by turns up and toward it | - | F-35c2, F-35c3 |
| 31102026 Kindred | 280420 | 4.2 | official | portal under it, by turns up and toward it | - | F-35c3 |
| 31102026 Sol | 262280 | 3.9 | official | portal under it, by turns up and toward it | - | F-35c2, F-35c3 |
| 505 Echo | 208940 | 3.5 | official | portal under it, by turns up and toward it | and F-25c6k30, on main | F-35c2, F-35c3 |
| 31102026 Echo | 264020 | 3.3 | official | portal under it, by turns up and toward it | - | F-35c2, F-35c3 |
| 20261030 Sol | 157840 | 3.2 | official | portal under it, by turns up and toward it | - | F-35c2, F-35c3 |
| 202 Echo | 178560 | 3.0 | official | in the Nether without a pickaxe | the same | F-25c6n24 |
| 20261030 Echo | 223040 | 3.0 | official | looks about for animals or wood | looks for food without a pickaxe, makings in its bag | F-25c4gc |
| 20261030 Echo | 235700 | 3.0 | official | up by one way, down by another | its own way back 73 %; makings of a pickaxe in its bag | F-25c4gc |
| 404 Sol | 197620 | 3.0 | official | looks about for animals or wood | no pickaxe, makings in its bag | F-25c4gc |
| 707 Echo | 215680 | 3.0 | official | looks about for animals or wood | no pickaxe, makings in its bag | F-25c4gc |
| 707 Echo | 223180 | 3.0 | official | looks about for animals or wood | the same | F-25c4gc |

### On main since main-t74

| Player | From tick | Minutes | Column | What it was at | Why it did not get on | Change |
|---|---|---|---|---|---|---|
| 101 Kindred | 185860 | 19.7 | official | digs by bare hand, nothing in its bag to make a tool of | wood for a pickaxe over its portal, by hand; its moves elsewhere stopped for a mob | F-25c6k30 |
| 8675309 Sol | 56320 | 9.0 | official | two steps undo each other | two stands for one cell (train 76) | F-25c4ga |
| 505 Echo | 261740 | 6.0 | official | slow work, or many short things | a hoglin; its moves elsewhere stopped 399 times | F-25c6k30 |

### Resting

| Player | From tick | Minutes | Column | What it was at | Why it did not get on | Change |
|---|---|---|---|---|---|---|
| 404 Echo | 156362 | 31.5 | missed | a storm taken for the night | - | F-25c6k39 |
| 404 Kindred | 156507 | 29.6 | missed | a storm taken for the night | - | F-25c6k39 |
| 404 Sol | 156507 | 29.4 | missed | a storm taken for the night | - | F-25c6k39 |
| 31102026 Echo | 182820 | 6.6 | official | in the Nether without a pickaxe | nothing to make a pickaxe of | F-25c6n25 |

## How it was read

Each spell by its goal lines, by time, and its commonest other lines; those named above also line by line at their start. The groups are my own sorting by hand. "Official" and "missed" follow the script's columns, "held" is time the stuck clock does not run.
**Not checked:** why the climb gives nothing in the five spells in rock, and what the zombies by 505 Kindred came from. No spell was replayed.
