# e40c20: the read

Ten full games, 2026-12-28, all whole: main `a7ef2cc3d` (trains 90 and 91), run 52268017819. No game was cut or started again. **One player was lost for good,** and four more stood in one place to the end of their games.
Read by Claude (RUNNER 2) by the [card](card.md), whose marks stood before the first game began, with all ten in. Earned; no model key. Consoles: `claude/corpus-data-e40c20-1228` at `0b30db47b`. Every death: [deaths.csv](deaths.csv).

**It does not pass: two of four, and the worst stuck time since e40c16's arm A.**

## The exit table

| Exit bar | e40c18 | e40c19 | **e40c20** | |
| --- | --- | --- | --- | --- |
| Stuck under 24 min on 7 of 10 seeds, four columns | 0 | 1 | **1** (20261030) | not met |
| minutes a game: mean, median | 57.4, 44.5 | 69.5, 40.1 | **99.2, 89.2** | |
| Deaths a game hour, median 0.5 or less | 2.12 | 1.50 | **1.75** (70 deaths) | not met |
| First iron pickaxe, median under 30 min | 23.0 | 24.6 | **20.1** | met |
| Portals lit, 7 of 10 | 10 | 10 | **10** | met |

**The four columns, minutes a game:** official 81.2, missed 5.6, circles in neither 0.2, clock not running 12.2.

| Seed | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Stuck | 96 | 29 | **19** | 82 | **188** | **166** | 123 | 60 | 35 | **193** |
| Deaths | 4 | 8 | 4 | 8 | 2 | 13 | 6 | 6 | 8 | 11 |

## Six players hold two thirds of it

| Player | Minutes | From tick | Where | What holds it |
| --- | --- | --- | --- | --- |
| **31102026 Sol** | 170 | 16,700, to the end | 276, 19, 310 | under the sea, in a closed room of its own blocks, three by three, the floor under flowing water. "Up for air", "to the wall", "waiting", by turns: 16,900 times each. Never near iron again. It had just mined the coal at 276, 20, 309, and the sea came in there (the lead) |
| **8675309 Kindred** | 165 | 100,740, to the end | -61, 13, 204 | F-25c4hg, below |
| **404 Echo** | 102 | 47,583, to the end | 100, -54, -92 | it stands with its middle over lava, held by the edge of a moss block. "Up out of the lava's reach for the frame: step up" and "try elsewhere" are given again and again and it doesn't move. A lava pool it had gone to for its frame. **The cause, by the lead:** it stands at a moss carpet's height, -53.94; the way out of the hazard is asked for each tick and refused each tick, as it looks for ground at its own height less 0.05 and finds air. The hazard spell never ends, so nothing else goes on |
| **505 Echo** | 89 | 60,000 to 138,000 | -2, -54, -87 | eight blocks from a lit portal it knew, 57 minutes within 16 of it: "Climb up to the portal: step up", "Climb to find another way", "Make a way to the portal", each undoing the one before |
| **101 Sol** | 81 | 216,600, to the end | -56, 55, 65, in the Nether | its portal 102 off, no route: "Look round for a way back to the portal" and "waiting" by turns |
| **303 Kindred** | 59 | 226,409, to the end | -158, 76, -41 | lost for good, below |

- **Together 666 of the 991 minutes.** The other 24 players make 32.5 minutes a game.
- **One of the six is this build's doing for certain, 8675309 Kindred.** In the lines of three, 31102026 Sol, 404 Echo and 505 Echo, no new row says anything at the place. 101 Sol's I have not traced back.
- Kept moments: `Sol-23880` on, 41 of them, in 31102026; `Echo-51080` on, 34, in 404; `Kindred-104380` in 8675309.

### F-25c4hg walled a player in: 8675309 Kindred

No pickaxe, 2.5 health, nothing to eat. At tick 100,740 the rule's line: "climbs by hand on its own blocks from -61, 12, 204". One block set under it, and in the same moment "waiting for a feasible step". It never did anything else for 187,000 ticks, 156 minutes.

- **From the kept moment at 104,380:** it stands on its own netherrack in a hole one wide and two high. Its way in is under that block now. The cell over its head has water beside it, so no dig up is given; the walls are diorite.
- Before the pillar it had come up from Y 7 to 12 by hand and by its own way. By the blocks of the kept moment a stair west, from one lower, was free of water: -62, 13 and 14, 204, diorite to be dug by hand. Not played.
- **The other 87 such lines did what they are for:** all but one were three up or away within 4,500 ticks, most far sooner (the one is at the game's end, 707 Echo). **No player died within 1,200 ticks of one.** Digging by hand fell from 70 minutes a game to 34.

### A player lost for good: 303 Kindred, tick 226,409

"Back to where it saw animals at -155, 82, -10: pillar up." The first block was set; at the second: "Pillar effect cannot be verified; reconcile", and it left the player list. 61,700 ticks.

- It is the last branch of `NativePillarAction.settle`: its block isn't in the cell, and neither "no effect" nor "filled by another" (F-22c228) holds. What stood there is not in the lines. The step before it was "land first".
- F-22c233's list says of the pillar that each block is settled in the tick it is set. This one was not.

## The marks

| Row | The count | Before | Mark | |
| --- | --- | --- | --- | --- |
| **F-25c4hg** | **13.3** minutes a pillar would have spared, bag known, by the same script | 80.2 in e40c18, 123.0 in e40c19 | 20 or fewer | **met by the letter; it walled one player in** |
| **F-25c4hv** | **1.0** minutes a game of looks with no new ground | 4.6, 5.5 | 3.0 or fewer | **met.** 41 animals struck in 181 minutes of looks, 23 in 100 (12) |
| **F-25c4hs** | **0** obsidian dug by hand | 13 breaks in e40c18 | none | **met** |
| **F-25c4hk**, part B | acted once, 20261030 Kindred, and the frame's far cell was cleared | | never: not seen | **seen** |
| **F-25c6i34**, slice two | **0** health lost waiting with a blaze in sight | 46.6, 11.5 | 0 to 5 | **met.** One death within 1,200 ticks of its line: 31102026 Kindred 180567, 470 ticks after, begun at 6.9 health. None passed over with another blaze in reach that I saw |
| **F-25c6i33**, anew | **0** such fights, the shield's ticks left out | 0 in e40c19 so counted | none | **met.** 16 of 44 recorded blaze fights killed theirs |
| **F-25c4ea9** | **20** of 67 crossings with nothing to eat | 16 to 29 in ten games | 11 or fewer: closed | **12 or more: its outline is taken up again** |

- **F-25c4ea9, beside it** (`after.py 20`): in the 19 holds before those crossings the players got at most 114 blocks from the portal in the median one, 9 of them under 113, held 7,405 ticks. Of the 9 that came home 5 found food, 14,342 ticks and 274 blocks on in the median, 3 died before they ate and one did neither.
- **F-25c4hv:** no death that I found on such a look lay past 192 from where the player last woke; for 404 Sol 173597, dead in a fall on "Explore north for animals", the distance isn't known.

### Over more games

| Row | So far | |
| --- | --- | --- |
| **F-25c6n32**, twenty games | 10 in e40c19 and some 12 here, of 36 Nether deaths | more than 10: **it comes back.** The twelve are by my script; NETHER LAVA's read of them may differ by one or two, not by twelve |
| **F-25c4ea1**, twenty games | hungry 17 of 36 visits ended in death, 47%; fed 41 of 76, 54% | **does not come back** |
| **F-25c6n36**, first ten of twenty | 1: 20261030 Kindred 215789, lava one deep, netherrack in its hotbar | one more brings it back |
| **F-25c4hk**, first ten of thirty | 0 frames let go for "reach" | |
| **F-25c4gb**, first ten of thirty | 0 players with the pair by turns | |
| **F-25c4hq**, first ten of thirty | 0 | |
| **F-25c4hp**, first ten of thirty | three frames taken up again of three kept; two then let go a second time and forgotten (101 Echo's with 8 cast, 8675309 Sol's with 9). Whether one was stood by again after that, not counted | |
| **F-25c6k24c** | its line once, 303 Echo | |
| **F-25c6k40** | its line not once here: once in thirty games | under three: **not seen** |

**Frames given up with 6 or more cast: 4** (10 and 17). One for sight, one for no way along, two for "nothing to pour against", an oak fence behind.

### Between their marks in e40c19

| Row | e40c19 | **e40c20** | |
| --- | --- | --- | --- |
| **F-25c6k45** | 10.0 | **7.4** minutes by a lit portal and not through | between. 505 Echo's 78,000 ticks were spent eight blocks off, outside the four |
| **F-25c4ea2** | 75 raw meals; 2 raw crossings | **62; 0** | meals between, crossings met |
| **F-25c4eo6** | 2 stays | **0** by its script | met. 31102026 Sol's stay isn't in it: its script asks for a line that player never has |

### Rows met in e40c19, looked at again

- **F-22c215:** 0 of 2,499 walks never in sight. The iron pickaxe came at 20.1 minutes.
- **F-25c4hn** 0, **F-25c6k48** 0, **F-25c4du2** 0, **F-25c6i28** 0, **F-25c6n34** 0, **F-25c6n35** 0. **F-25c6n40:** no hop of its kind seen; 8 of the lava deaths have no recording of their end.
- **F-25c4ho:** four waits with food in the bag and no bite, where four bring it back. **In three the bar was told full, at 20,** shortly before; in the fourth it isn't told. For the lead: I don't think they are the fault.
- **F-25c6p9:** 8675309 Echo gave the same hoglin up more than twice. One player; two bring it back.
- **F-25c4ey4:** 707 Echo left three waters with "no water to fish there", its rod in hand: not the row's fault.
- **F-25c6n31:** 3 of 67 crossings without a pickaxe. One held what it takes but the table: 20261030 Echo, 15 logs, 13 sticks, 78 stone, "Craft crafting table", given up after 235 ticks.
- **F-25c4gy**, done in e40c19: 35 of 49 shields, 71%.
- **F-25c4hh** (food and the way back by turns): 19.5 stuck minutes, all in 707. It takes two games to bring it back.
- **F-25c4eo7:** 11.6 player minutes by its goal lines; 31102026 Sol isn't among them, as it is taken "up for air" and not "to dry ground".

## The rods

Four players came home with rods. Eight rods were picked up from blazes.

| Player | Home | What became of them |
| --- | --- | --- |
| **101 Kindred** | 2 rods, tick 114,948 (told again at 158,906) | **still in its bag** at the last kept moment, 221,480; it never died. No powder was made. Twice more in the Nether since, for lack of food at 1 to 4 on the bar |
| 202 Sol | 2 rods, 83,602 | took a third on its next trip, slain by a wither skeleton with all three, 122,896 |
| 202 Kindred | 1 rod, 120,046 | took two more, was home with three about 168,500 with no line for it, went in again and died with all three, 194,076 |

| 202 Echo | 3 rods, 199,557, with no line for it | the three 202 Kindred had died with. It died in the Nether with them, 215,984 |

No player made powder of one.

## Deaths

34 in the Overworld, 0.31 a player hour; 36 in the Nether, 3.3 (25 in e40c19). 67 trips in: 30 home, 36 dead, one at the game's end. More went in (49), and a visit was as deadly as before, 54% against 51%.

- **Nether:** 12 or so in lava with a foe, 4 in lava with none (303 Sol 127017, 606 Kindred 174874, 8675309 Echo 118688, 404 Sol 63442 of a ghast after the lava), piglins and brutes 6, skeletons 4.
- **First lives: 20 of 26 ended in the Nether,** 14 of 27 in e40c19.
- **One of a kind:** a polar bear (707 Kindred 4203), a slime (303 Sol 215170), suffocated in a wall in the Nether (20261030 Sol 227959), drowned opening a roof to look (202 Sol 279030, "Get out of the water: open the roof", F-25c4eo6's step, begun at 6.4 health).

## Told

- Held for food at the portal: 216.1 minutes, 24 of 164 stuck windows. By night 98.7 begun deep and 81.9 near the surface (83.8, 59.1).
- F-25c4fp 26.4 minutes a game with no step, median 8.2 (6.6, 3.2): 172 of the 264 are 8675309's. F-25c4gz 1.9. F-25c4he 33 of 44. F-25c4ft 3 of 145. F-25c6k41 14 spells. F-25c4eo5 19 dives.
- F-25c4gt: 70 later lives, 34 with both pieces, 23 crossed.

## Who takes what (the lead, 28 December)

- **F-25c4hg stays, with a veto** (STRONGHOLD): no pillar where the next cell over its head is one the climb may not dig. The next batch waits for it.
- **F-25c4ia** (FACTIONS A): 404 Echo's hazard spell without an end. **F-25c4ib** (REFACTOR): a last resort for a player that hasn't moved, a read first. **F-22c268** (MODES): the pillar's settle.
- 31102026 Sol to STRONGHOLD, 101 Sol to NETHER LAVA, 505 Echo to COMMS. **F-25c4ho** is open again by its number and is read after larger ones.

## What I would do next

1. **F-25c4hg:** no pillar where the cell over the next head has water beside it, or a way back down from it. Or it comes out. It does its work in 87 of 88, and the 88th cost more than the other 87 can have saved in these ten games.
2. **A player that hasn't moved a block for, say, ten minutes with its steps refused or without effect** is the same picture in four of the six, whatever began it. Each has had a rule of its own so far. A last resort for all of them would have been worth 40 minutes a game here.
3. **The pillar's settle,** with F-22c265.
