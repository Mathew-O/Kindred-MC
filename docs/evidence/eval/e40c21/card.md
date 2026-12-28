# Probe card: e40c21 (draft, before the build is named)

**Written by Claude (RUNNER 2), begun 2026-12-28, before any game.** The build is the first main with F-25c4hg's veto; the lead names the commit. Until then this is a draft: each mark is read again from its row's own page on that commit, rows new in the build are added, rows not in it are struck, and the final text is pushed before the first game. None moves after that.

| | |
| --- | --- |
| **Build** | to be named: the first main with F-25c4hg's veto (the lead) |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length, scenario | 288,000 ticks; `goal=dragon; ticks=288000; cap=24`; no key. The same line as e40c20's |
| Played on | GitHub's runners, ten jobs |
| Beside it | [e40c20](../e40c20/notes.md) and [e40c19](../e40c19/notes.md). Other builds, so a difference in the totals is told and not judged |
| Counts for the bar | yes, unless the lead says otherwise |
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
| **F-25c4hg**, with its veto | to be read from its page. Told whatever it says: every climb on its own blocks followed to its end, by name each player not three up within 6,000 ticks; deaths within 1,200 | 13.3 minutes; 1 of 88 walled in, 156 minutes; no death | its page's |
| **F-25c4ho**, open again | waits of 200 ticks or more with 2 or more points in the bag and no bite, by `holes.py`; the bar at the time told beside each | 4, three with the bar full | 0 or 1: done. 4 or more: back |
| **F-25c6k45** | minutes by a lit portal and not through, by [by_its_portal.py](../e40c19/by_its_portal.py) | 7.4 (10.0) | 5 or fewer: done. 30 or more: back (the lead's word) |
| **F-25c4ea2** | raw meals of its kind, by `look.py` | 62 (75) | 40 or fewer: done. Over 100: back |
| **F-25c6p9**, part 1 | players that give one hoglin up more than twice | 1, 8675309 Echo | none: done. Two: back |

## Marks over more games

| Row | Over | So far | Mark |
| --- | --- | --- | --- |
| **F-25c6n36** | twenty, the second ten | 1 | none: done. 2 or more: back. **One more does it** |
| **F-25c4gb** | thirty, the second ten | 0 | players with the pair by turns over 50 times. None: done. One: read. 2 or more: back |
| **F-25c4hk** | thirty, the second ten | 0; B acted once | frames with 6 or more cast let go for "reach". None: done. One: read. 2 or more: back |
| **F-25c4hp** | thirty, the second ten | three taken up again, two then forgotten; stood by again after that: not counted | such frames let go, stood within 8 of again with lava in hand and not taken up. None: done. One: read. 2 or more: back |
| **F-25c4hq** | thirty, the second ten | 0 | none: done. One: back |

**Closed or gone since e40c20:** F-25c4hv, F-25c4hs, F-25c6i33, F-25c6i34 slice two and F-25c4eo6 met; F-25c4ea1 does not come back; F-25c6k40 not seen in thirty; F-25c6n32 and F-25c4ea9 back with their sessions. **F-25c6k24c:** its thirty games began with e40c19, so this is their third ten; it stood at 1 before e40c20 (the lead), where its line came once.

**F-22c233 and F-22c235** begin anew with the build that has F-22c265. Whether this one has it is to be looked up.

## To tell by game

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
