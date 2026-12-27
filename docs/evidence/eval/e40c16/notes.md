# e40c16 and F-25c4gt's trial: the read

Twenty full games, 2026-12-27, all whole. Arm A is e40c16: `7f304b2f6` (main with train 80, and #1058), run 52068583141. Arm B is the trial: `a5357e58d`, the same with `holdkit=on`, run 52070287297.
Read by Claude (RUNNER 2) by the [card](card.md), filled in and pushed before each arm began, with all twenty in. #1058's own CI passed, so the batch stands. Earned; no model key. Consoles: `claude/corpus-data-e40c16-1227` at `e5ac35a3c`. Every death: [deaths.csv](deaths.csv).

## The trial: all three marks met

| | A | B | B of A | Mark | |
| --- | --- | --- | --- | --- | --- |
| Deaths | 87 | 64 | **74%** | at most 75% | met |
| Portals lit | 10 | 10 | **10** | at least 8 | met |
| Stuck minutes a game, four columns | 104.7 | 71.4 | **68%** | at most 115% | met |
| *Told: stuck minutes, median game; games under 24* | 56.8; 1 | 59.3; **0** | | | |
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
- In all, 16 lives came to have both, 7 of them as the gate opened. The other 9 took 30,000 to 112,000 ticks from there.
- 12 of the 64 lives crossed.

### The 16 holds still on at the end

By [open_holds.py](open_holds.py). Missing is what the life had neither made nor picked up. Iron is rebuilt from pickups and crafts, ingots and raw together. Eight of the 16 have a recording of their bag during the hold: the same count in six, too high in two (505 Echo 10 for 7, 606 Sol 17 for 8). The share is of the time since the clock ran out.

| Player | Held, min, since the clock ran out | since its death | Missing | Iron | The last five minutes | The whole hold |
| --- | --- | --- | --- | --- | --- | --- |
| 101 Kindred | 43 | 76 | chestplate | 1 (most 8) | Prepare: iron chestplate - Dig down toward iron 70%; Prepare: iron chestplate - Climb toward the surface for logs 12% | iron and its fuel 49%; night 33%; logs 15%; other 2% |
| 101 Sol | 102 | 133 | shield and chestplate | 0 (most 0) | Prepare: Get out of the water: to dry ground 85%; Prepare: shield - Climb toward the surface for logs 15% | logs 63%; getting out of water 35%; no step, no way on 2%; shield 1% |
| 20261030 Kindred | 58 | 89 | chestplate | 10 (most 14) | Prepare: nothing to do before daylight - Wait for daylight 50%; Prepare: iron chestplate - Wait by the furnace 26% | logs 29%; night 22%; iron and its fuel 22%; shield 14% |
| 303 Kindred | 106 | 140 | chestplate | 7 (most 8) | Prepare: hurt and out of food - Climb toward the surface for food 34%; Prepare: hurt and out of food - Back to where it saw animals at 19% | logs 32%; iron and its fuel 28%; no step, no way on 20%; food 11% |
| 31102026 Kindred | 29 | 59 | shield and chestplate | 0 (most 0) | Prepare: its shelter sealed for the night - Wait for daylight 97%; Prepare: shield - Climb toward the surface for logs: open its way at 107 2% | night 62%; logs 36%; getting out of water 1%; mobs 1% |
| 31102026 Sol | 21 | 51 | shield and chestplate | 0 (most 0) | Prepare: its shelter sealed for the night - Wait for daylight 97%; Prepare: shield - Climb toward the surface for logs: open its way at 148 2% | night 49%; logs 40%; getting out of water 6%; food 4% |
| 31102026 Echo | 130 | 160 | shield and chestplate | 0 (most 0) | Prepare: its shelter sealed for the night - Wait for daylight 97%; Prepare: shield - Climb toward the surface for logs: open its way at 93 2% | night 52%; logs 31%; food 6%; no step, no way on 5% |
| 404 Kindred | 19 | 50 | chestplate | 3 (most 8) | Prepare: iron chestplate - Climb toward the surface for logs 100% | logs 100% |
| 404 Sol | 12 | 46 | shield and chestplate | 1 (most 1) | Prepare: shield - Climb toward the surface for logs 100% | logs 81%; shield 13%; mobs 3%; night 2% |
| 404 Echo | 61 | 71 | chestplate | 13 (most 13) | Prepare: iron chestplate - Mine logs at 25%; Prepare: iron chestplate - Climb toward the surface for logs 24% | logs 74%; iron and its fuel 18%; other 5%; mobs 1% |
| 505 Echo | 95 | 125 | chestplate | 11 (most 11) | Prepare: iron chestplate - Climb toward the surface for logs 16%; Prepare: iron chestplate - Branch mine for iron 11% | logs 44%; food 15%; iron and its fuel 15%; no step, no way on 10% |
| 606 Kindred | 36 | 66 | shield and chestplate | 1 (most 1) | Prepare: shield - Climb toward the surface for logs 72%; Prepare: shield - Climb toward the surface for logs: out from under the water 11% | logs 94%; getting out of water 2%; no step, no way on 1%; shield 1% |
| 606 Sol | 90 | 121 | chestplate | 17 (most 17) | Prepare: iron chestplate - Climb toward the surface for logs 83%; Prepare: iron chestplate - Climb toward the surface for logs: step aside 6% | logs 35%; iron and its fuel 23%; food 22%; night 13% |
| 707 Kindred | 23 | 53 | chestplate | 3 (most 4) | Prepare: nothing to do before daylight - Wait for daylight 89%; Prepare: hurt and out of food - Approach rabbit 4% | food 48%; night 39%; no step, no way on 11%; healing 1% |
| 707 Echo | 9 | 39 | shield and chestplate | 1 (most 1) | Prepare: nothing to do before daylight - Wait for daylight 88%; Prepare: hurt and out of food - Climb toward the surface for food 8% | night 94%; food 6% |
| 8675309 Sol | 178 | 205 | chestplate | 8 (most 8) | Prepare: iron chestplate - Climb toward the surface for logs 83%; Prepare: iron chestplate - Climb toward the surface for logs: out from under the water 17% | logs 71%; night 11%; no step, no way on 8%; iron and its fuel 8% |

**It is wood that is missing, more than iron.**
- **Logs are the largest share of all these holds' time:** logs 488 (48%), night 178 (18%), iron and its fuel 123 (12%), food 75 (7%), no step, no way on 59 (6%), getting out of water 43 (4%), shield 18 (2%), other 16 (2%), mobs 11 (1%), healing 1 (0%) player minutes.
- **Five of the nine that lacked only the chestplate held eight iron or more** by the count: 20261030 Kindred, 404 Echo, 505 Echo, 606 Sol and 8675309 Sol.
- **None of the eight recorded bags has a crafting table or a log, and none more than two planks.** A table takes four. Two of them held the eight iron.
- The seven without a shield want planks for it too. They held one iron at most.

### The nine chestplates

All nine came after a death at Prepare. **One had F-25c4gg's line in the night it was made** (101 Echo 267246, its line at 266103). None had F-25c6k7c's: that line comes nowhere in arm B, whose hold takes the place of its clock. Eight of the nine came after the kit's clock had run out, so on main those lives would have been let go before.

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

**Would one of train 81's fixes have touched the ten longest?** One at the most. Minutes here take in the time with the clock not running at the same place.

| | Min | Train 81 |
| --- | --- | --- |
| A 505 Sol | 200 | no: F-22c228, to be built |
| A 505 Echo | 159 | no: F-25c4gv, built, waits for its gate |
| A 202 Echo | 145 | no: F-25c6k45, to be built |
| B 8675309 Kindred | 115 | no: in part F-25c4gv |
| A 505 Kindred | 50 | **may be: F-25c6k25.** It had been given farther starts for its dig down six times; the log doesn't say that all were used up |
| A 303 Kindred | 43 | not shown: in water at -7, 58, 1, "keeps to the low way" (F-25c4eo) 704 times |
| B 101 Sol | 32 | not shown: in water at -136, 53, -280 on its climb for logs, the same line 489 times |
| B 505 Kindred | 32 | not shown: in water on the way to its portal, and a climb for logs by hand |
| B 202 Kindred | 30 | no: on its fortress at 49, 65, 96, "keeps to the fortress's level: no walk down" 1,617 times |
| A 101 Kindred | 19 | no: in the Nether, cuts north and south by turns |

"Not shown" is the condition looked for in the log and not found; nothing was replayed.

## What the lead decided, 2026-12-27

- **F-25c4gt is built as the rule** (FACTIONS A). How long it holds is F-25c4gz.
- **F-25c4gg stays, though its third mark is missed in arm A:** arm B was played with it. It is judged afresh on the first ten full games with F-25c4gt's rule on main: 5 or more done, 1 or fewer out. F-25c6k7c's clock falls away with that rule.
- F-25c4ea1 comes back (NETHER LAVA). The two lost players are F-22c228 (MODES). "Own walk" is met and closed.

## What this can't tell

- Ten games an arm. Deaths were 98, 76, 85 and 87 in the last four batches of main.
- Nothing here says that the kit itself keeps a player alive: a held player also makes fewer trips.
- The deaths were not read one by one.
