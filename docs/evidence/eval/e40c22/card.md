# Probe card: e40c22

**Written by Claude (RUNNER 2), 2026-12-28, before the games began.** Marks were read on their rows' own pages on the tree of the build; where one is the lead's word, it says so. None moves once a game has started.

| | |
| --- | --- |
| **Build** | main with train 94: the merge of #1258, `4f8f7c9a204d2f9cddd5ac7cf84d9da80d1be538`. Its tree is that of the train's head `0aa6ee9ef`, `9a3c703c76c2`, and the head's nine checks were green |
| In it, new since e40c21 | **Play:** F-25c4eo7's first shape (the opening it swam out by is shut), F-25c4ic (the hole dug away from a mob stays open), F-25c6i17i (a look at an enderman gives way to the blow), F-25c6n46 (by its toes over a drop only onto ground). Tests only: F-22c270, F-22c272, F-22c273, F-22c275 |
| **Not in it** | F-25c6n25 and F-25c6n48 (under the Nether's roof), F-25c4eo11 (505's water), F-25c6k53 (202's portal), F-25c6p25 (the hoglin under a pillar), F-25c6i38 (a fight cut on magma), F-25c4if (afloat in open water), F-22c268, F-25c4ea5, F-25c4ea9 |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length, scenario | 288,000 ticks; `goal=dragon; ticks=288000; cap=24`; no key. The same line as e40c21's |
| Played on | GitHub's runners, ten jobs |
| Beside it | [e40c21](../e40c21/notes.md) and [e40c20](../e40c20/notes.md). Other builds, so a difference in the totals is told and not judged |
| Counts for the bar | **yes** (the lead) |
| Stop rule | none on results. A game cut by a lost machine is started again once, both runs named. Nothing is read before all ten are in, but **a player lost for good is told at once** |

## The exit table

| Bar | e40c20 | e40c21 |
| --- | --- | --- |
| Stuck under 24 minutes on 7 of 10 seeds, four columns | 1; mean 99.2, median 89.2 | 2; mean 113.6, median 42.6 |
| official, missed, circles in neither, clock not running | 81.2, 5.6, 0.2, 12.2 | 80.5, 7.6, 1.3, 24.2 |
| Deaths a game hour, median 0.5 or less | 1.75; 70 deaths | 1.25; 55 deaths |
| First iron pickaxe, median under 30 min | 20.1 | 20.9 |
| Portals lit, 7 of 10 | 10 | 10 |

**Told beside it: the same without the players that stand on one spot for thirty minutes or more to the end of their game, or are lost,** each by name. In e40c21 three did, and without them it was 72.7 with 3 seeds under 24.

## Marks on these ten games

| Row | The count | Before | Mark |
| --- | --- | --- | --- |
| **F-25c4ic** | cells dug away from a mob and filled again from the same spot, by `f25c4ic/refilled.py` | 27 of 35 cells in e40c21 by this script, 26 of them at head height; CENSUS 2 gives 28 of 29, counted otherwise | none: done. Any: read |
| **F-25c4eo7**, the first shape | stuck minutes "in the water and out again" at a place where it turned back from the same air three times or more; the first ten games in which its line comes | 66.2 in e40c19, none in e40c18 | 10 or fewer: done. 30 or more: back. Drowned within 1,200 ticks of the line, or still within 8 of it after 3,600: to the lead. By name, who digs its own two blocks out and goes round as before |
| **F-25c4hx** | stuck minutes of a player with no pickaxe within 16 of a wall it was shut in by, by `tools/eval/shut_in_minutes.py` | 0.0 in e40c21, its line not once, so not shown | 4 or fewer with its line come: done. 10 or more: back |
| **F-25c6k52** | times a player is sent to one stand by a lit portal | none in e40c21, its line not once, so not shown | 20 or more by nobody, with its line come: done. By any: back |
| **F-25c6k45** | minutes by a lit portal and not through, by [by_its_portal.py](../e40c19/by_its_portal.py) | 8.4 (7.4, 10.0) | 5 or fewer: done. 30 or more: back (the lead's word) |
| **F-25c4ea2**, anew (the lead's words, before the first game; on its page in #1263) | raw meals eaten in the Overworld with nothing near while the bag held coal or 13 planks' worth of wood to spare | 47, 18, 66 in e40c19, 20, 21 by that page. The old count, 115 in e40c21, is told beside it | 20 or fewer: done. Over 60: back |
| **F-22c242**, anew (the lead's words, before the first game; they count over the page's) | a shelter's block refused for the face, or set elsewhere than asked | 8 of 115 refused in e40c21, none for its face | none: done. One or two: read. 3 or more: back. A shelter still open 100 ticks after: back. Other refusals, a bag changed meanwhile or a mob in the cell, are told by number, no mark |

## Marks over more games

| Row | Over | So far | Mark |
| --- | --- | --- | --- |
| **F-25c6n46** | twenty, the first ten | 3 in the thirty before | Nether deaths by its own step with its middle over an open cell, by `toes2.py`. None: done. One: read. 2 or more: back |
| **F-25c6i17i** (the lead's words, before the first game) | **its first ten stands under a low roof** in full games from here, not games | two such stands in the forty games of e40c18 to e40c21 | given up by "looked at for 100 ticks" with F-25c6i17f's line for a blow in the same stand. None: done. One: read. 2 or more: back. Until there are ten: not judged yet. Each batch tells the stands and its own line |
| **F-25c6k50** | twenty, the second ten | 32 errands, median 9,288 ticks, by [known_ways.py](../e40c21/known_ways.py) | over all twenty: 4,500 ticks or fewer: done. 7,000 or more, or two stays of ten minutes over a portal it had been at: back. Three deaths within 1,200 ticks of setting out: to the lead |
| **F-25c6n44 with F-25c6n45,** one mark | twenty, the second ten | 0 | Nether deaths by an open drop while walking along the fortress, in a fight begun where such a walk had put it, or by its own hop as it closes in. None: done. One: read. 2 or more: back |
| **F-25c6n32** | twenty, the second ten | 7 | past the 5 that is done. More than 10: back. **Four more do it** |
| **F-22c233, F-22c235** | twenty, the second ten | nobody lost | no player lost to a known state: done |
| **F-25c4gb** | thirty, the third ten | 0 | players with the pair by turns over 50 times. None: done. One: read. 2 or more: back |
| **F-25c4hk** | thirty, the third ten | 0; its far cell cleared for two players | frames with 6 or more cast let go for "reach". None: done. One: read. 2 or more: back |
| **F-25c4hp** | thirty, the third ten | four taken up again, three then forgotten | such frames let go, stood within 8 of again with lava in hand and not taken up. None: done. One: read. 2 or more: back |
| **F-25c4hq** | thirty, the third ten | 0 | none: done. One: back |

**Met in e40c21:** F-25c4hz, F-25c4eh, F-25c6i35a's rods. **With their rows, and only told here:** F-25c6i35a's drops' cells, F-25c6p9, F-25c6n31, F-25c6n36, F-25c4ia. **Rests:** F-25c4ib.

## To tell by game

- **F-25c4hg's climbs to their end,** by [own_blocks.py](../e40c21/own_blocks.py) and by hand: each in the Nether by name, how high it went, and whether the player came out. Two in e40c21 ended under the roof. Beside it the minutes of `hand_climbs.py` (9.7) and anybody walled in.
- **The places players stood for good in e40c21,** the same seeds: 606 at 53, 123, -122 and 101 at -137, 124, 182, both in the Nether; 505 at -13, 56, -30; 101 at -266, -45, -46; 505 at -181, 38, 130 in the Nether; 202 round -303, 52, 34. Players afloat with no shore in sight (31102026 Kindred).
- Trips to a fortress told home for food before a blaze was seen, by `fortress-stages/again.py`: 11 in e40c21.
- Drops' cells set aside (72), hoglins given up more than twice for one (2 players), crossings without a pickaxe while the pack holds one's makings (1 of 58), hazard spells of over 600 ticks (1), blocks refused of F-22c242's (8).
- **F-25c4ic:** each player that gets out from behind its wall and dies within 1,200 ticks, with the mobs about it (CENSUS 2, the lead).
- **The rods:** who comes home with one, what becomes of each, and whether any powder is made.
- Crossings with nothing to eat; held for food by night (F-25c4ea5).
- Treed spells with a baby hoglin.
- Rows met before, once more by the same scripts: F-22c215, F-25c4hn, F-25c6k48, F-25c4du2, F-25c4ey4, F-25c6i28, F-25c6n34, F-25c6n35, F-25c6n40, F-25c4hs, F-25c4hv, F-25c6i33, F-25c6i34, F-25c4hz, F-25c4eh.
- Deaths by world from `deaths.csv`; those in lava read by hand.

## Read with

[marks.py](../e40c21/marks.py) and e40c21's list; [e40c20's](../e40c20/marks.py), [e40c19's](../e40c19/marks.py).
