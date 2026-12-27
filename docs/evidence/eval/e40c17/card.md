# Probe card: e40c17

**DRAFT until the build is filled in.** Written by Claude (RUNNER 2), 2026-12-27, before the build is on main. The marks are the lead's or the row's own page's, each set before these games. None moves once a game has started.

| | |
| --- | --- |
| **Build** | main with train 81 and F-25c4gt's rule (#1112, train 82): `?` |
| Checked before the start | #1112 and every row below are in it: ? |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length, scenario | 288,000 ticks; `goal=dragon; ticks=288000; cap=24`; no key |
| Played on | GitHub's runners, ten jobs |
| Beside it | [e40c16](../e40c16/notes.md): its arm A (main before the rule) and its arm B (the trial). Neither is this build, so a difference is told and not judged |
| Stop rule | none on results. A game cut short is no figure and is played again whole. Nothing is read before all ten are in, but **a player blocked for good (F-22c228) is told at once** |

## The exit table

| Bar | e40c16 A | e40c16 B |
| --- | --- | --- |
| Stuck under 24 minutes on 7 of 10 seeds, four columns | 1; mean 104.7, median 56.8 | 0; 71.4, 59.3 |
| Deaths a game hour, median 0.5 or less | 2.12; 87 deaths | 1.50; 64 |
| First iron pickaxe, median under 30 min | 22.4 | 21.4 |
| Portals lit, 7 of 10 | 10 | 10 |

## Marks

| Row | The count | Before: e40c16 A, B | Mark |
| --- | --- | --- | --- |
| **F-25c4gg** | chestplates made at Prepare after a death, **only those with its line in the 12,000 ticks before** | 0, 1 | 5 or more: done. 1 or fewer: out, no further reprieve (the lead). Between: twenty games |
| **F-25c4ea1, with F-25c4ea3** | Nether deaths of players that went in under 18 food with nothing to eat | 11, 3 | 1 or fewer: done. 4 or more: it comes back |
| **F-25c4gn** | casts refused, against fish caught | 22 against 20; 38 against 102 | a quarter or fewer: done. As many or more: it comes back |
| **F-25c4gw** | refusals of "Room for its bed" | see below | no spell of them |
| **F-25c6n24** | stuck minutes in the Nether with no pickaxe and the makings of one in the pack; 171.9 in main-t73 ([makings.py](makings.py), CENSUS 2's rule) | 0, 23.9 | 5 or fewer |

`marks.py` here gives the first four, from the consoles; on main-t76, e40c15 and both arms of e40c16 it gives the figures those pages have.
**F-25c6n24's mark was met by arm A without the change** (0 minutes; five stays, 42.8, had no pickaxe and no makings). So here 5 or fewer meets the mark and shows little by itself: the change's own lines are told beside it. A stay with no bag kept near it is named beside the figure. On main-t73 the script gives CENSUS 2's figures: 19 stays and 171.9, in all 25 and 254.7.

**F-25c4gw's before:** main-t72c 7,299, a spell of 3,601 the longest; main-t76 42; e40c15 none; e40c16 A 3,600, all one spell; B 467, one spell.

## Told, no mark

- **F-25c4gt:** later lives in which the old clock ran out, how many had both pieces after, died without, or were held at the end ([held.py](../e40c16/held.py), [open_holds.py](../e40c16/open_holds.py)); the arm B figures were 34, 8, 10 and 16. Games with a crossing after a death: 8 and 8.
- **Wood in the hold:** the share of its time on logs, 48% in arm B. F-25c4gz's mend is not in this build; its mark is for e40c18.
- **Blocked players:** 1 and 0.
- Deaths by world and life, hours in the Nether; the longest stays, each with player, ticks and place.
- Lines of F-25c4go, F-25c4gp, F-25c4gq, F-25c6k25, F-25c6k42, F-25c4ey3 and F-25c6p14, which are open till a whole game shows them: where each acted, and what came of it.

## Read with

`after-train/page.py`, `e40c15/{causes,counts}.py`, `deaths-reached/scripts/{reach,kit}.py`, `nether-deaths/scripts/figures.py`, `tools/eval/{unclocked_stays,kit_plates}.py`, all as they stand in the build, and the scripts above.
