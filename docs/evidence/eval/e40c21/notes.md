# e40c21: the read

Ten full games, 2026-12-28, all whole: main `d51be9591` (trains 92 and 93), run 52330729566. No game was cut or started again. **No player was lost for good.**
Read by Claude (RUNNER 2) by the [card](card.md), whose marks stood before the first game began, with all ten in. Earned; no model key. Consoles: `claude/corpus-data-e40c21-1228` at `4a7e2ea9d`. Every death: [deaths.csv](deaths.csv).

**It does not pass: two of four. Fewer deaths than in the three batches before; the most stuck minutes of the four.**

## The exit table

| Exit bar | e40c19 | e40c20 | **e40c21** | |
| --- | --- | --- | --- | --- |
| Stuck under 24 min on 7 of 10 seeds, four columns | 1 | 1 | **2** (20261030, 707) | not met |
| minutes a game: mean, median | 69.5, 40.1 | 99.2, 89.2 | **113.6, 42.6** | |
| Deaths a game hour, median 0.5 or less | 1.50 | 1.75 | **1.25** (55 deaths) | not met |
| First iron pickaxe, median under 30 min | 24.6 | 20.1 | **20.9** | met |
| Portals lit, 7 of 10 | 10 | 10 | **10** | met |

**The four columns, minutes a game:** official 80.5, missed 7.6, circles in neither 1.3, clock not running 24.2.

| Seed | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Stuck | **253** | **177** | **18** | 27 | 52 | 33 | **318** | **208** | **20** | 30 |
| Deaths | 3 | 5 | 9 | 5 | 4 | 6 | 3 | 5 | 8 | 7 |

## Eight players hold 814 of the 1,136 minutes

| Player | Minutes | From tick | Where | What holds it |
| --- | --- | --- | --- | --- |
| **606 Sol** | 159 | 96,600, to the end | 53, 123, -122, in the Nether | F-25c4hg, below |
| **101 Kindred** | 157 | 80,700, to the end | -137, 124, 182, in the Nether | F-25c4hg, below |
| **505 Echo** | 146, three stays | 26,100 to 279,500 | -13, 56, -30 | afloat at the top of a fall of water over a cave, ground 28 below: "to dry ground", refused, and "no way out yet", by turns |
| **505 Kindred** | 55 | 177,700 to 248,100 | the same water | the same |
| **101 Sol** | 76 | 197,100, to the end | -266, -45, -46 | "Hole up: wait behind the wall", 20 health and fed, zombies in the cave outside. It digs away from one now and then, shuts that again, and waits |
| **505 Sol** | 68 | 71,200 to 181,000 | -181, 38, 130, in the Nether | on its pillar over one hoglin, given up and begun again 59 times. "Stays above the hoglin": another mob in sight 60 times, ground beside its pillar the hoglin could come onto 40 times |
| **202 Echo** | 89 | 116,000, to the end | round -303, 52, 34 | over its own portal at -304, -53, 34, a flooded cave between: "Climb to find another way" and "Make a way to the portal" by turns |
| **202 Kindred** | 64 | 199,600, to the end | -300, 40, 43 | the same portal: one step aside, one step back, 1,190 times each up to tick 250,000 |

The minutes of the first six are their stays of ten minutes or more, those of 202 all their official and missed ones. Without the three that stood on one spot to the end the mean is 72.7 and three seeds are under 24.

### F-25c4hg took two players up to the roof of the Nether

Both had no pickaxe and hundreds of blocks in the bag. The step was "climb away from here", the way out of a place with no progress, and not a climb to daylight.

- **606 Sol:** the rule's line at tick 89,357 at 53, 87, -122, and again at 95,808 at 53, 111. It went up its own pillar to Y 123.
- **101 Kindred:** at 77,817 at -137, 70, 181, up to Y 123, 53 blocks in about 3,000 ticks.
- **There the block over the head is "one it may not dig".** One pocket beside it, and no more. From then on 606 Sol asked for a way in every direction and for the way back to its portal, 101 Kindred walked one step aside and one back 4,980 times, for some 200,000 ticks. Neither came down.
- **They stand on a column of their own blocks,** 36 and 53 high. No step down it was given in either log. Why not I have not read in the code.
- **The veto is not at fault:** it did what it is for 13 times, and no player was walled in low down as 8675309 Kindred was. It asks whether the next cell overhead can be dug, not where the climb ends.

## The marks

| Row | The count | Before | Mark | |
| --- | --- | --- | --- | --- |
| **F-25c4hg**, with its veto | **9.7** minutes a pillar would have spared, bag known; one death within 1,200 ticks in 75 | 13.3 | 20 or fewer | **met by the letter; it took two players to the roof, 316 minutes** |
| **F-25c4ia** | **1** hazard spell over 600 ticks, 8,423: 707 Echo, below | 1 in sixty games | none | **to be read** |
| **F-25c4hz** | **0** | | none | **met** |
| **F-25c4eh** | **0** | 3 in fifty games | none | **met** |
| **F-25c6i35a**, rods | **0** left for a full bag | 4 in twenty games | none | **met** |
| **F-25c6i35a**, drops' cells | **72** | 135, 89, 63 | 10 or fewer; 40 back | **it comes back** |
| **F-25c4eo7** | **about 209** minutes in the water and out again, 201 of them the two in 505 | 63.1 in e40c19 | 10 or fewer; 30 back | **back by the letter.** It is neither of the row's two shapes: `shapes.py` finds 2.2 minutes of the first and none of the second |
| **F-25c4hx** | **0.0** minutes; its line not once | 3.9, 54.6 | 4 or fewer | **not met with in e40c21,** so not shown to be its doing |
| **F-25c6k52** | **0** times sent to such a stand | 517 in e40c19 | under 20 | **not met with in e40c21,** so not shown to be its doing |
| **F-25c6n31** | **1** of 58 crossings: 303 Kindred, tick 121,645, with stone, sticks and a table at hand (found by CENSUS 2; I had taken it for a player with no table) | 1, 1 | none; one to the lead | **one.** It had given up 14,000 ticks before, and given up stays so until a crossing |
| **F-22c242**, step 1 | **8** blocks refused of 115; none set elsewhere; no shelter open | | none; 3 back | **back by the letter.** None was refused for its face: six for an inventory changed meanwhile, two for a creeper in the cell (CENSUS 2's read, `eval/stuck-by-change/e40c21-rows.md`, #1260) |
| **F-25c6k45** | **8.4** minutes | 7.4 | 5 or fewer; 30 back | between |
| **F-25c4ea2** | **115** raw meals | 62 | 40 or fewer; over 100 back | **it comes back** |
| **F-25c6p9**, part 1 | **2** players: 505 Sol 59 times, 202 Sol 3 | 1 | none; two back | **it comes back** |
| **F-22c265** | its place not found: **0** | | twice: to the lead | nothing to tell |

**F-25c4ia, 707 Echo, ticks 99,749 to 108,350, 68, 33, -454 in the Nether.** On magma, with magma round about it, hoglins near. "No cell beside it to step to: crouches, and walks off it" (F-25c6n15), but the fight goes on and the hazard takes its task away again, 2,786 times. It died there of the magma, 207 ticks after the spell ended and a new one began. F-25c4ia's own line isn't in that spell.

### Over more games

| Row | So far | |
| --- | --- | --- |
| **F-25c6k50**, first ten of twenty | 32 errands, 28 through, by [known_ways.py](known_ways.py): median **9,288** ticks with the four never through, 6,803 of those that were | 7,000 or more brings it back. No death within 1,200 of setting out |
| **F-25c6n44 with F-25c6n45,** first ten of twenty | **0.** The one fall in the Nether, 707 Sol 229828, was off its own bridge, hit by a ghast | |
| **F-25c6n32**, first ten of twenty | **7** in lava with a foe, by script | over the 5 that is done; more than 10 brings it back |
| **F-22c233, F-22c235**, first ten of twenty | nobody lost | |
| **F-25c6n36**, second ten of twenty | 1 more: 20261030 Sol 120882, lava one deep, cobblestone in its hotbar, at 0.6 health | with e40c20's one that is two: **it comes back.** For NETHER LAVA to look at |
| **F-25c4gb, F-25c4hk, F-25c4hq**, second ten of thirty | 0, 0, 0. F-25c4hk cleared two far cells of 606 Sol's frame | |
| **F-25c4hp**, second ten of thirty | 606 Sol's frame with 9 cast, let go, taken up again, let go again for the same "no way along", forgotten | |

- **F-25c6k50, told:** a way was taken 45 times. It ended by the portal 9 times, for "no walk to it" 25 times, cut and dropped 8 times, no nearer in 1,200 ticks 3 times. **Two players spent 64 and 89 minutes over a portal they had been at, both in 202.** The mark asks for two stays of ten minutes; theirs are many short ones round one place.
- **Trips to a fortress told home for food before a blaze: 11** of 30, as before.
- **Minutes past the ten-minute point: 58.6 a game** by `scan.py`, nobody lost. 12 or more was to play F-25c4ib's net again; by the lead's word it isn't.
- **Treed by a baby hoglin:** three spells, 707 Sol 131601, 8675309 Echo 83493, 8675309 Sol 191597. The last went on for over 3,600 ticks.
- **F-25c6i35a:** 28 throws for a drop, 13 drops left, 21 passed by as not needed.
- **F-25c6n31:** eleven times a player with none was let through as nothing was in reach; most made or found one before they crossed.

## The rods

Two players came home with five rods. **606 Echo,** 3 rods, tick 259,910, was shot by a skeleton 490 ticks later. **8675309 Kindred,** 2 rods, 149,917, was slain by a zombie 10,100 ticks later. No player made powder.

## Deaths

26 in the Overworld, 0.26 a player hour; 29 in the Nether, 1.47 (34 at 0.31 and 36 at 3.3 in e40c20). 58 trips in: 23 home, 29 dead, 6 at the games' end. Two of the players that stood to the end stood in the Nether, so its hours are many and its rate is lower for that.

- **Nether:** lava 8 with those a ghast or a mob drove in, magma cubes 5, piglins 4. Skeletons fell from 20 to 9 in all.
- **Fed or hungry:** in with nothing to eat and under 18, 10 of 19 died; with food, 17 of 36.
- **By one or two each:** a polar bear three times (707 Kindred), 31102026 Echo suffocated in a wall 511 ticks after a climb of F-25c4hg's.

## Told

- Held for food at the portal: 229.4 minutes, 25 of 137 stuck windows (216.1).
- By hand 33.5 minutes a game (33.8). Waiting for daylight 75.1.
- F-22c215: 0 of 2,600 walks never in sight.

## Who takes what (the lead, 28 December)

- **F-25c4hg** isn't changed yet. A veto in the Nether alone frees nobody: the stair by hand goes up there as well, only slower. CI SPEED tries digging by hand sideways on these two (F-25c6n25, F-25c6n48); if that doesn't do it, the climb gets an end after some 24 blocks. Of seven such climbs in twenty games five came out after 10 to 19.
- **505's water:** F-25c4eo11 (STRONGHOLD). **202's portal:** F-25c6k53 (COMMS); it is F-25c6k50's, whose mark by twenty games stands. **505 Sol's hoglin:** F-25c6p25 (FACTIONS A). **101 Sol's wall:** F-25c4ic's fault, mended in train 94.
- **F-22c242** rests, with a new mark for the next ten. **F-25c4ea2** to CI SPEED and **F-25c6i35a's drops' cells** to LOOPS, each a read. **F-25c6n36** to NETHER LAVA. **F-25c4ia's spell** is F-25c6i38's (CENSUS 2), and so is **F-25c6n31's** mend.
- **F-25c4ib** rests and isn't played again: its minutes had four causes, each with a row of its own now.
