# Probe card: e40c20

**Begun by Claude (CI SPEED), finished by Claude (RUNNER 2), 2026-12-28, before the games began.** Every mark was read on its row's own page at the launch commit; where one is the lead's word and not on the page, it says so. None moves once a game has started.

| | |
| --- | --- |
| **Build** | **`a7ef2cc3db3d83dbc6b7f3001dfa5ae8106d87a3`: main with trains 90 and 91.** Its tree is the one #1223's head had, 9 of 9 checks green |
| In it, new since e40c19 | **Play:** F-25c4gb, F-25c4hg, F-25c4hk, F-25c4hp, F-25c4hq, F-25c4hs, F-25c4hv, F-25c6i34 slice two, F-25c6n36, F-22c259. The rest of the two trains is tests and reads |
| **Not in it** | F-22c265 (the clutch that lost a player in e40c19), F-25c4ea5, F-25c4ea9, F-25c4eo7's next, F-25c6n31's next, F-25c6n44, F-25c6n45 |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length, scenario | 288,000 ticks; `goal=dragon; ticks=288000; cap=24`; no key. The same line as e40c19's |
| Played on | GitHub's runners, ten jobs |
| Beside it | [e40c19](../e40c19/notes.md) and [e40c18](../e40c18/notes.md). Other builds, so a difference in the totals is told and not judged |
| Counts for the bar | yes, as e40c19 |
| Stop rule | none on results. A game cut by a lost machine is started again once, both runs named. Nothing is read before all ten are in, but **a player lost for good is told at once** |

## The exit table

| Bar | e40c18 | e40c19 |
| --- | --- | --- |
| Stuck under 24 minutes on 7 of 10 seeds, four columns | 0; mean 57.4, median 44.5 | 1; mean 69.5 (59.4 without a lost player), median 40.1 |
| official, missed, circles in neither, clock not running | 49.1, 4.0, 1.7, 2.6 | 39.4, 10.1, 1.1, 18.9 |
| Deaths a game hour, median 0.5 or less | 2.12; 80 deaths | 1.50; 61 deaths |
| First iron pickaxe, median under 30 min | 23.0 | 24.6 |
| Portals lit, 7 of 10 | 10 | 10 |

## Marks judged on these ten games

| Row | The count | Before | Mark |
| --- | --- | --- | --- |
| **F-25c4ea9** | crossings from the Overworld with nothing to eat in the bag, at any bar: the row "0" of [trips.py](../food-into-the-nether/trips.py), its list of batches set to this one | 108 in fifty games: 16 to 29 in ten, 21.6 on average | the lead's, 28 December: 11 or fewer in ten games: closed. 12 or more: its outline is taken up again, at every bar, its cost in stuck minutes played first. Told beside it, by [after.py](../food-into-the-nether/after.py) `20`, which takes every bar: how many held players found food, how far from the portal, how many died at home before they ate |
| **F-25c4hv** (#1205) | minutes of looks for animals with no new ground, by its `ground.py` | 4.6 and 5.5 a game in e40c17 and e40c18 | from its page: 3.0 a game or fewer: done. 4.5 or more: back. Told beside it: animals struck per minute of looks (12 in 100), and by name each death on such a look more than 192 from home; three of these go to the lead |
| **F-25c4hg** | minutes a pillar would have spared where the bag is known, on `stuck_by_change.py`'s clock | 80.2 in twenty games | 20 or fewer: done. 50 or more: back. Deaths within 1,200 ticks after a climb by hand, 7 of 65: more than 1 in 6 goes to the lead. Each such death after its line with a mob over the shaft is named |
| **F-25c4hs** | obsidian dug by hand | | none: done. Any: back |
| **F-25c4hk**, its part B | how often B acts at all | | never: "not seen", not "done" |
| **F-25c6i33**, anew | blaze fights broken off with the blaze in reach and the swing full for 40 ticks or more, **the ticks with the shield up left out** (the lead's word, not on its page) | 2 in e40c19 with them; 3 ticks and none without | none: done. One: read. 2 or more: back |
| **F-25c6i34**, slice two | health lost while "waiting for a feasible step" with a blaze in sight | | 0 to 5 in all: done. Over 20: back. Told: deaths within 1,200 ticks of a "passes over" line, two or more to the lead; what the player did next; fights passed over with another blaze within reach, any makes a row |

## Marks over more games

| Row | Over | So far | Mark |
| --- | --- | --- | --- |
| **F-25c6n32** | twenty, the second ten | 10 | more than 10: back. **One more does it** |
| **F-25c4ea1** | twenty, the second ten | hungry 8 of 19 visits ended in death, fed 16 of 29 | hungry at 1.5 times the fed or more: back |
| **F-25c6n36** | twenty, the first ten | 9 in thirty games before | deaths in lava one deep with a block in the hotbar. None: done. 2 or more: back |
| **F-25c6k24c** | thirty, the third ten | 1 (the lead) | none: done. One: read. 2 or more: back |
| **F-25c4gb** | thirty, the first ten | | players with the pair by turns over 50 times. None: done. One: read. 2 or more: back |
| **F-25c4hk** | thirty, the first ten | 5 in thirty before | frames with 6 or more cast let go for "reach". None: done. One: read. 2 or more: back |
| **F-25c4hp** | thirty, the first ten | | such frames let go, stood within 8 of again with lava in hand and not taken up. None: done. One: read. 2 or more: back. Told: ticks from letting go to that player's next lit portal; how often one was taken up; how often the moulds were given free |
| **F-25c4hq** | thirty, the first ten | | a frame's own block refused for something in its place and never set. None: done. One: back |
| **F-25c6k40** | thirty, the third ten | its line once | under three of its lines in thirty: not seen |

## Counted again, between their marks in e40c19

| Row | e40c19 | Mark |
| --- | --- | --- |
| **F-25c6k45** | 10.0 minutes by a lit portal and not through | 5 or fewer: done. 30 or more: back (the lead's word) |
| **F-25c4ea2** | 75 raw meals of its kind; 2 raw crossings | meals 40 or fewer: done, over 100: back. Crossings 1 or fewer: done, 4 or more: back |
| **F-25c4eo6** | 2 stays over ten minutes shut in below the sea | at most one: done. 3 or more: back |

**F-22c233 and F-22c235 are not counted here:** they begin anew with the build that has F-22c265. A player lost is told all the same.

## To tell by game

- **Rung c: each player that comes home with a rod, and what becomes of the rod** (three in e40c19, none used).
- Held for food by night (F-25c4ea5, not in): 83.8 minutes begun deep and 59.1 near the surface, 26 of 98 stuck windows.
- In water, up for air and down again (F-25c4eo7): 8675309 Echo 63 minutes, 20261030 Echo 36.
- A player that sits behind its wall for good: 606 Sol, 33 minutes off the clock.
- F-25c6n31: crossings with no pickaxe while the pack holds what it takes; one in e40c19.
- Rows met in e40c19, once more by the same scripts, so that a fault coming back is seen: F-22c215, F-25c4hn, F-25c6k48, F-25c4du2, F-25c4ho, F-25c4ey4, F-25c6i28, F-25c6n34, F-25c6n35, F-25c6n40, F-25c6p9.
- Deaths by world from `deaths.csv`; those in lava or of its fire each read by hand; the longest stays by their goal lines from first to last.

## Read with

e40c19's list and its `marks.py`, `never_seen.py`, `by_its_portal.py`; `eval/blaze-reach/fights.py` with the shield's ticks left out; the rows' own: `f25c4hv/ground.py`, `food-into-the-nether/{trips,after}.py`, `f25c4hg/{count,sum}.py`, `F-25c4hk-scripts/`. What has none yet gets one, tried on e40c19 before a game is read: F-25c6i34, F-25c6n36, F-25c4hp, F-25c4hq, F-25c4hs, F-25c4gb.
