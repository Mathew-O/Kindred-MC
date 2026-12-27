# e40c17: the read

Ten full games, 2026-12-27, all whole: main `e511f4021` (train 82, F-25c4gt's rule in it), run 52113845892. No game was cut or started again.
Read by Claude (RUNNER 2) by the [card](card.md), whose marks stood before the first game began, with all ten in. Earned; no model key. Consoles: `claude/corpus-data-e40c17-1227` at `b6746bba1`. Every death: [deaths.csv](deaths.csv).

## Not passed: two of four

| Exit bar | e40c16 A | e40c16 B | **e40c17** | |
| --- | --- | --- | --- | --- |
| Stuck under 24 min on 7 of 10 seeds, four columns | 1 | 0 | **2** | not met |
| minutes a game: mean, median | 104.7, 56.8 | 71.4, 59.3 | **67.9, 44.5** | |
| Deaths a game hour, median 0.5 or less | 2.12 | 1.50 | **1.75** | not met |
| First iron pickaxe, median under 30 min | 22.4 | 21.4 | **22.5** | met |
| Portals lit, 7 of 10 | 10 | 10 | **10** | met |

**The four columns, minutes a game:** official 42.0, missed 20.7, circles in neither 0.1, clock not running 5.1.

| Seed | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Stuck | 19 | 45 | 63 | 17 | 38 | 44 | 81 | **280** | 33 | 58 |
| Deaths | 6 | 10 | 7 | 10 | 3 | 13 | 8 | 3 | 3 | 7 |

**606 lost a player for good** (F-22c233, below). Blocked, 606 Sol counts as stuck for its last 216,000 ticks, 180 minutes. Both ways:

| | 606 | Ten games: mean | median | seeds under 24 |
| --- | --- | --- | --- | --- |
| As counted | 279.8 | **67.9** | **44.5** | **2** |
| Without Sol's 216,000 ticks | 99.8 | 49.9 | 44.5 | 2 |

606 had 3 deaths, and its lost player may be part of that.

A player still knows of gravel it has not seen (F-22c215 is not in this build), an advantage it should not have, here as in the batches beside it.

## The marks

| Row | The count | Mark | |
| --- | --- | --- | --- |
| **F-25c4gt** | **70 deaths** (87, 64) | 75 or fewer: it stays | **stays** |
| | 5 games with a crossing after a death (8, 8) | fewer than 4: to the lead | not raised, by two |
| **F-25c4ha** | 7 of 24 spells, **29%** (41%, 22%) | 40% or more: built | **stays unbuilt**; outside the 35 to 45% that would go to the lead |
| **F-25c4gg** | **0** chestplates with its line before; 5 made at Prepare after a death in all | 1 or fewer: out, no further reprieve | **out** |
| **F-25c4ea1, with F-25c4ea3** | **6** Nether deaths of players that went in hungry with nothing to eat (11, 3); 13 such crossings | 4 or more: it comes back | **comes back**; a fault found, below |
| **F-25c4gn** | 7 casts refused, 125 fish caught (22 and 20; 38 and 102) | a quarter or fewer | **met** |
| **F-25c4gw** | no refusal at all (3,600; 467) | no spell of them | **met** |
| **F-25c6n24** | 0 minutes (0; 23.9) | 5 or fewer | **met** |

- **F-25c4ea1, by its newer mark** (the lead, 2026-12-27). The row's own page has a newer mark, set before this run ([deaths a visit, hungry against fed, over twenty games](../../F-25c4ea1.md); it comes back at 1.5 times or more). By that one it doesn't come back so far: 6 deaths in 13 hungry visits (46%) against 13 in 16 fed ones (81%), COMMS' count; by time in the Nether 1.41 against 0.40 for 10,000 ticks. Judged after twenty games. The clock left running is mended all the same. Three more visits, two of them deaths, went in with an empty bag at a bar of 18 or more and are in neither group.
- **F-25c4gt:** three of the ten games had more deaths than either arm of e40c16 (202, 303, 505). The mark has five deaths to spare; 606 had 3 against 12 and 6, and its lost player may be part of that.
- **F-25c4gg:** its line came 13 times in 6 games, and no chestplate followed within 12,000 ticks.
- **F-25c6n24's own lines:** a player set about making a pickaxe there 22 times, on 10 visits, and made one each time. From 4 of the 10 visits it came home; on 6 it died later, in none of them stuck by the clock's count for want of a pickaxe. "Digs down to its portal" came three times: two came home, one died. Three stays, 27.3 minutes, had no pickaxe and no makings. Every stay had a bag kept near it.

## F-25c4ea1: a clock left running from the trip before

**In two of the six deaths the way home was given up as soon as the player came in.** The line is "gets no nearer home, 0 off after 1800 ticks: back to its work for 2400".

| Player | Came in | The line | Died | Food |
| --- | --- | --- | --- | --- |
| 404 Echo | 101905 | 78 ticks after | 104286 | 3 |
| 707 Kindred | 147782 | 68 ticks after | 148922 | 3 |

Both had been in once before and gone straight home by this rule. `HungryTrip` keeps the nearest it came to its portal and when. `StrongholdLeg.hungryHome` returns before it asks `HungryTrip` while the player is in the Overworld, so nothing resets the two. On the next hungry trip in, the clock is long past 1,800 ticks and the portal can't be a block nearer than before.

**It is in e40c16 too:** four times in arm A, two of them among the eleven deaths (20261030 Sol 248695, 303 Sol 250520), and once in arm B. In this batch 505 Echo is a third, and lived. Read from the logs and the code; no test was made.

- **Without those two the count would be four,** which still brings the row back.
- **The other four** went in at food 13 to 16. Let in above food 6, a player turns home only when badly hurt or down to 6.
- **Its own look (F-25c4ea3)** began 14 times. The 11 ends told are all "spent, or not to be had now".
- **Hungry against fed, the measure its row asks for next:** 6 of 13 hungry visits ended in death, 13 of 16 with food in the bag, and 2 of the 3 with none but a bar of 18 or more. In e40c16's two arms it was 14 of 38 and 34 of 50.

## A player blocked for good, by a third route: F-22c233

**606 Sol, tick 72100, alive, for 216,000 ticks:** three quarters of its game.
1. On its climb for water it began to open its ceiling at 216, 46, -158 for the water above (F-35g, F-25c4dz).
2. In the same moment "no progress here for a while - try elsewhere" took over. The block broke; the fill and the reseal did not come.
3. It dug five blocks east. Then the opening's own step came up again, the hole now out of reach.
4. "Reseal of 216, 46, -158 not possible from where it stands": `PortalRunCampaign.holdFor`, "Goal outcome requires reconciliation".

Nothing was uncertain there: the block was in its bag and no bucket had been used. Neither #1110 (F-22c228) nor #1129 (F-22c229) touches this. The message comes nowhere else in the last eight batches.

## New: a hungry player with a full pack stands on meat it can't pick up: F-25c4bi2

**72 of the batch's stuck minutes, 7 a game;** in e40c16's two arms no stuck window ended this way. 606 Kindred 36, 20261030 Kindred 21, 505 Echo 15.

- "Pick up food" ends well every three or four ticks, because the player is there, and nothing is picked up: some 31,000 times among the three. After 3,600 ticks it goes elsewhere, and at the next meat it begins again. 606 Kindred was at food 0 in ten recordings from tick 177260 to 272520.
- **All 36 slots are taken** in 24 of the 27 recordings of such spells, among them every one of the two Kindreds' and all but one of 505 Echo's. Mutton, porkchop, cod or salmon lies at the player's feet.
- **Why no room is made:** `PortalRunCampaign.makeRoom` drops only what is on its list of junk, stone kept over 64 and gravel over 8. Netherrack is none of these, nor are clay, moss or flint. The Kindreds held four and seven stacks of netherrack. F-25c4dn1's wider rule, a whole stack of anything held more than a stack of, is asked for a craft and not for food.
- `makeRoom` is the same in both builds. Recordings with a full pack: 2 of 354 in e40c15, 11 of 272 and 16 of 281 in e40c16, 37 of 275 here. F-25c4bi1 (a full bag, what it leaves lying) is the nearest open row.

Read from recordings and code; no test was made.

## How long F-25c4gt holds

| | e40c16 B | e40c17 |
| --- | --- | --- |
| Later lives in which the old clock ran out | 34 | **36** |
| had both pieces after | 8 | 5 |
| died without | 10 | 14 |
| still held at the game's end | 16 | 17 |
| Share of the open holds' time on logs | 48% | **30%** |
| waiting for the night to end | 18% | **32%** |
| food | 7% | **20%** |

- The five took 3,600 to 114,000 ticks after the clock had run out.
- **Of the 17 still held, 8 lacked both pieces and 9 the chestplate alone.** Of those nine, six held eight iron or more at some time, by the count, and one (202 Echo) at the end.
- **Wood is still the largest thing missing by day** (F-25c4gz is not in this build), but here night and food take more than half of the time together.
- Seven crossings after a death, none without armour.

## Deaths

| | e40c16 A | e40c16 B | e40c17 |
| --- | --- | --- | --- |
| First lives: Overworld, Nether | 16, 11 | 12, 15 | 11, 14 |
| Later lives: Overworld, Nether | 40, 20 | 30, 7 | 38, 7 |
| Hours in the Nether | 4.8 | 7.2 | 6.0 |

- **The largest shape again:** 21 of 70 in the Overworld, already under 10 health, with nothing to eat and too hungry to heal. Zombies or spiders without that are 11, skeletons 7.
- In the Nether magma cubes 6 and piglins 5 of 21, in 32 visits.
- **Three blaze rods, where e40c15 and e40c16 had none:** one each for 101 Echo (130952), 202 Kindred (75107) and 505 Sol (183439). None came home: all three died in the Nether, 1,080, 9,200 and 21,800 ticks later. 11 players in 5 games saw a fortress.

## The longest stays

| Player | Ticks | Place, first to last | Min | What it does, by its goal lines from first to last |
| --- | --- | --- | --- | --- |
| 606 Sol | 72100 to the end | 221, 44, -157 | 180 | nothing: blocked, above |
| 505 Sol | 139800 to 205223 | -117, 45, 122 to -85, 60, -370 | 22 | **on its way, not in a circle:** cuts, bridges and walks some 500 blocks north to its fortress and along it, takes a rod (183439); at the end about -79, 53, -424, "Make a way onto the fortress" |
| 8675309 Sol | 263243 to the end | 36, 20, 116 to 37, 66, 129 | 21 | **slow, not in a circle:** climbs by hand for logs, with no pickaxe and no wood, Y 20 to 66, never more than three levels back (F-25c4hg's kind) |
| 606 Echo | 177674 on | 293, 24, -46 to 293, 24, -45 | 14 | climbs by hand to Y 28, goes back down from a zombie and shuts itself in; "Hole up: wait behind the wall" from about 180100 on, the clock not running |
| 505 Sol | 94600 to 107800 | -134, 55, 115 | 9 | up on its pillar, the hoglin below; "try elsewhere" twice, never off it |
| 505 Echo | 222320 to 234520 | -76, 61, -62 to -57, 61, -67 | 9 | in water: stands on fish with a full pack at -57, 61, -67, then at -49, 61, -77, then at the first again |
| 101 Sol | 117020 to 127860 | -304, -54, -238 to -305, -52, -239 | 9 | up two levels toward coal, then in one cell: "to the wall", "Climb to the cave", "waiting for a feasible step" by turns |
| 606 Kindred | 215740 to 227460 | 347, 73, -132 to 344, 72, -175 | 9 | stands on meat with a full pack at three places one after the other, some 3,600 ticks at each |

The minutes are the stuck clock's: it runs while nothing of its goal is gained, a slow climb or a long way included. Apart from the lost player no stay is over 22 minutes. In e40c16's table four of arm A's and one of arm B's are over 40.

## Told, no mark

- **"Waiting for a feasible step" at Prepare:** 8 stays, 27 minutes (11 of 33; 19 of 130). For F-25c6k47: no more than in arm A.
- **F-25c4he's base for e40c18:** 29 later lives asked for an iron chestplate, 7 made one (41, 9; 39, 17). Made before it: 29 boots, 14 swords, 2 helmets; five lives with three pairs of boots or more.
- **F-25c6k33's base:** climbs without a pickaxe that turn about, 28.7 minutes (45.0, 95.2). F-22c207's own, with a pickaxe: 10.1 (3.6; its mark is 12).
- Nights at Prepare with F-25c4gg's line: 9, one dead by tick 3,000 of the next day.

| Row, open till a full game shows it | What came |
| --- | --- |
| F-25c4go | 3 times in 2 games. Twice the plant was brushed off and the block behind it dug; once a creeper came between |
| F-25c4gp | twice, 31102026 Sol 79664 and 606 Echo 35765: both dug on along and up |
| F-25c6k42 | 45 times in all ten games, 27 of them for gravel |
| F-25c4ey3 | sets out for water it has seen 187 times in 6 games, **and leaves it 122 times with "no water to fish there"**; five bouts ended fed |
| F-25c4gq, F-25c6k25, F-25c6p14 | no line in ten games |

## What the lead decided, 2026-12-27

- The marks are accepted as above. F-25c4gg comes out (FACTIONS A).
- The full pack is F-25c4bi2 (LOOPS), the clock left running F-25c4ea1 (c) (COMMS), 606 Sol F-22c233 (MODES). F-25c4ey3's 122 empty trips are read by CENSUS 2.
- e40c18 waits for train 84, F-25c4bi2 and F-22c233 on main.

## What this can't tell

- One build of ten games. e40c16's arms are other builds, so what is beside them is told and not judged.
- A lost player makes 606 a game of two for three quarters of its length.
- The deaths were not read one by one, the six hungry ones apart.
