# Probe card: e40c21

**Written by Claude (RUNNER 2), 2026-12-28, before the games began.** Every mark was read on its row's own page on the tree of the build; where one is the lead's word and not on the page, it says so. None moves once a game has started.

| | |
| --- | --- |
| **Build** | main with trains 92 and 93: the merge of #1250, whose head is `3d752ab8e`. The merge is `d51be9591ba1a3cf8da3bfb4880ace4f072d780a`, on main; its tree is that head's, `61495487543d`, and the head's nine checks were green |
| In it, new since e40c20 | **Play:** F-25c4hg's veto, F-25c4ia, F-25c4hz, F-25c4eh (its sleep half), F-25c4eo7 (the cleft), F-25c4hx, F-25c6k50, F-25c6k52, F-25c6i35a, F-25c6n31 (a move elsewhere ended for its pickaxe), F-25c6n44 with F-25c6n45, F-22c242 step 1, F-22c265. **Lines only:** F-25c4ib part 1, F-25c6p24 |
| **Not in it** | F-25c4ib's last resort, F-22c268 (the pillar that lost 303 Kindred), F-25c4ea5, F-25c4ea9, F-25c4hr, F-25c4ic, F-25c6n25 |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length, scenario | 288,000 ticks; `goal=dragon; ticks=288000; cap=24`; no key. The same line as e40c20's |
| Played on | GitHub's runners, ten jobs |
| Beside it | [e40c20](../e40c20/notes.md) and [e40c19](../e40c19/notes.md). Other builds, so a difference in the totals is told and not judged |
| Counts for the bar | **yes** (the lead) |
| Stop rule | none on results. A game cut by a lost machine is started again once, both runs named. Nothing is read before all ten are in, but **a player lost for good is told at once** |

## The exit table

| Bar | e40c19 | e40c20 |
| --- | --- | --- |
| Stuck under 24 minutes on 7 of 10 seeds, four columns | 1; mean 69.5, median 40.1 | 1; mean 99.2, median 89.2 |
| official, missed, circles in neither, clock not running | 39.4, 10.1, 1.1, 18.9 | 81.2, 5.6, 0.2, 12.2 |
| Deaths a game hour, median 0.5 or less | 1.50; 61 deaths | 1.75; 70 deaths |
| First iron pickaxe, median under 30 min | 24.6 | 20.1 |
| Portals lit, 7 of 10 | 10 | 10 |

**Told beside it: the same without the players that stand on one spot for thirty minutes or more to the end of their game, or are lost,** each by name. In e40c20 six players held 666 of the 991 minutes and the other 24 made 32.5 a game.

## Marks on these ten games

| Row | The count | Before | Mark |
| --- | --- | --- | --- |
| **F-25c4hg**, with its veto | minutes a pillar would have spared where the bag is known, by `stuck-by-change/hand_climbs.py`. Told whatever it says, by [own_blocks.py](own_blocks.py): every such climb to its end, by name each player not three up within 6,000 ticks | 13.3; 1 of 88 walled in, 156 minutes; no death | 20 or fewer: done. 50 or more: back. More than 1 in 6 dead within 1,200 ticks: to the lead |
| **F-25c4ia** | hazard spells of over 600 ticks | 1 in sixty games, 404 Echo's | none: done. Any: read |
| **F-25c4hz** | frames at most 16 above given up by "no way back up to it" with a night's wait or a gap before it | | none: done. Any: read, with its cost |
| **F-25c4eh** | nights with the bed set down, no sleep, and over 600 ticks waited with no hostile within the game's own range at the end | 3 in fifty games | none: done. Any: read |
| **F-25c6i35a** | a rod seen on floor it can reach and left with a full bag | 4 in twenty games | none: done. Any: back |
| | drops' cells set aside after three walks, one or more of them ended in the cell, by [marks.py](marks.py) | 63 in e40c18, 89 in e40c19, 135 in e40c20 | 10 or fewer: done. 40 or more: back. Told: rods for each blaze killed, ticks spent on throwing, players in the Nether with no block left to set, rods left as another drop took the slot |
| **F-25c4eo7**, the cleft | stuck minutes, four columns, "in the water and out again", without those of the first shape; judged only if its line comes | 63.1 in e40c19 | 10 or fewer: done. 30 or more: back. Anybody drowned within 1,200 ticks of the line: to the lead |
| **F-25c4hx** | stuck minutes of a player with no pickaxe within 16 of a wall it was shut in by, by `tools/eval/shut_in_minutes.py` | 12.5, 10.5, 54.6 in e40c17, 18, 19 | 4 or fewer: done. 10 or more: back. Two deaths within 1,200 ticks of its line: to the lead. Told: how often it came; minutes behind a wall with a mob outside |
| **F-25c6k52** | times a player is sent to one stand by a lit portal, F-25c6r1's line | 517 in e40c19; 3,560, 1,964 and 534 in e40c18 | 20 or more by nobody: done. By any: back. Told for each of its lines: through that portal within 3,600 ticks, or why not |
| **F-25c6n31** | crossings without a pickaxe while the pack holds all it takes, a table with it | 1 in e40c19 | none: done. One: to the lead with its cause. Told: moves elsewhere ended for a pickaxe |
| **F-22c242**, step 1 | of the blocks its line and sums tell of: refused by the server or set elsewhere than asked | | none: done. One or two: read. 3 or more, or a shelter still open 100 ticks after its line: back. Its line under ten times: not judged |
| **F-25c6k45** | minutes by a lit portal and not through, by [by_its_portal.py](../e40c19/by_its_portal.py) | 7.4 (10.0) | 5 or fewer: done. 30 or more: back (the lead's word) |
| **F-25c4ea2** | raw meals of its kind, by `look.py` | 62 (75) | 40 or fewer: done. Over 100: back |
| **F-25c6p9**, part 1 | players that give one hoglin up more than twice | 1, 8675309 Echo | none: done. Two: back |

## Marks over more games

| Row | Over | So far | Mark |
| --- | --- | --- | --- |
| **F-25c6k50** | twenty, the first ten | a known way within 64: from the first dig or the rule's line to being through, median 8,627 before | 4,500 ticks or fewer: done. 7,000 or more, or two stays of ten minutes over a portal it had been at: back. Three deaths within 1,200 ticks of setting out: to the lead |
| **F-25c6n44 with F-25c6n45,** one mark | twenty, the first ten | 3 in e40c19 | Nether deaths by an open drop while walking along the fortress, in a fight begun where such a walk had put it, or by its own hop as it closes in. None: done. One: read. 2 or more: back |
| **F-25c6n32** | twenty, anew from this build | 21 in the twenty before | 5 or fewer: done. More than 10: back |
| **F-22c233, F-22c235** | twenty, anew from this build | one lost in e40c19, one in e40c20 | no player lost to a known state. none lost: done |
| **F-22c265** | these ten | | its line "its place not found" twice: to the lead. (The lead's mark, set before the first game; its page has none) |
| **F-25c6n36** | twenty, the second ten | 1 | none: done. 2 or more: back. **One more does it** |
| **F-25c4gb** | thirty, the second ten | 0 | players with the pair by turns over 50 times. None: done. One: read. 2 or more: back |
| **F-25c4hk** | thirty, the second ten | 0; B acted once | frames with 6 or more cast let go for "reach". None: done. One: read. 2 or more: back |
| **F-25c4hp** | thirty, the second ten | three taken up again, two then forgotten; stood by again after that: not counted | such frames let go, stood within 8 of again with lava in hand and not taken up. None: done. One: read. 2 or more: back |
| **F-25c4hq** | thirty, the second ten | 0 | none: done. One: back |

**Closed or gone since e40c20:** F-25c4hv, F-25c4hs, F-25c6i33, F-25c6i34 slice two and F-25c4eo6 met; F-25c4ea1 does not come back; F-25c6k40 not seen in thirty; F-25c4ea9 back with its session. **F-25c6k24c:** its thirty games began with e40c19, so this is their third ten; it stood at 1 before e40c20 (the lead), where its line came once.

**F-25c4ho** rests (#1243).

## To tell by game

- **Minutes past the ten-minute point a game,** by `F-25c4ib-scripts/scan.py`, lost players left out; 50.1 in e40c20 with 303 Kindred, who was lost, counted in, 45.8 without. REFACTOR's mark hangs on it (5 or fewer: its net rests; 12 or more: played again) and REFACTOR reads it.
- **Trips to a fortress told home for food before a blaze was seen,** by `fortress-stages/again.py`: 33 in thirty games before (LOOPS). Its mark (5 or fewer, 9 or more) is F-25c4ea9's, which is not in this build, so it is told and not judged.
- **Treed spells with a baby hoglin,** which the line now says (FACTIONS A).
- **The rods:** who comes home with one, what becomes of each, and whether any powder is made.
- **The places players stood for good in e40c20,** the same seeds: 31102026 at 276, 19, 310; 404 at 100, -54, -92; 8675309 at -61, 13, 204; 101 at -56, 55, 65.
- Crossings with nothing to eat (F-25c4ea9), 20 of 67.
- Held for food by night (F-25c4ea5): 98.7 minutes begun deep, 81.9 near the surface.
- F-25c6n31: crossings with no pickaxe while the pack holds what it takes.
- F-25c4hh: 19.5 stuck minutes in one game; ten or more over two games brings it back.
- Rows met before, once more by the same scripts, so that a fault coming back is seen: F-22c215, F-25c4hn, F-25c6k48, F-25c4du2, F-25c4ey4, F-25c6i28, F-25c6n34, F-25c6n35, F-25c6n40, F-25c4hs, F-25c4hv, F-25c6i33, F-25c6i34.
- Deaths by world from `deaths.csv`; those in lava read by hand; the longest stays by their goal lines from first to last.

## Read with

e40c20's list and its [marks.py](../e40c20/marks.py); e40c19's `marks.py`, `never_seen.py`, `by_its_portal.py`.
