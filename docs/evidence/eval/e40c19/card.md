# Probe card: e40c19 (draft, before the build is named)

**Written by Claude (RUNNER 2), begun 2026-12-27, before any game.** The lead gives the word and the commit. Until then this is a draft: each mark is read again from its row's page on that commit, rows not in the build are struck, and the final text is pushed before the first game. None moves after that.

| | |
| --- | --- |
| **Build** | to be named: the first main with F-25c6k45 (#1153) and at least three of F-25c4du2, F-25c4gb, F-25c4hn, F-25c4ea1 (its hold's end), F-25c4ea2, F-25c6n36, F-25c6n40; F-25c4ea5 too if the owner has said yes (the lead) |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length, scenario | 288,000 ticks; `goal=dragon; ticks=288000; cap=24`; no key |
| Played on | GitHub's runners, ten jobs |
| Beside it | e40c18 (run 52176815722) as the before; e40c17 where a mark goes over twenty games. Other builds, so a difference in the totals is told and not judged |
| Counts for the bar, or measures | the lead's to say |
| Stop rule | none on results. A game cut by a lost machine is started again once, both runs named. Nothing is read before all ten are in, but a player blocked for good is told at once |

## The exit table

| Bar | e40c17 | e40c18 |
| --- | --- | --- |
| Stuck under 24 minutes on 7 of 10 seeds, four columns | 2; mean 67.9, median 44.5 | 0; mean 57.4, median 44.5 |
| Deaths a game hour, median 0.5 or less | 1.75; 70 deaths | 2.12; 80 deaths, 55 in the Overworld |
| First iron pickaxe, median under 30 min | 22.5 | 23.0 |
| Portals lit, 7 of 10 | 10 | 10 |

STRONGHOLD's sum on e40c18 with every row in hand working wholly: 2 games under 24, 32.8 minutes a game; without F-25c6k45, 1 game and 45.1.

## Marks on these ten games: train 87 (#1171)

| Row | The count | Before | Mark, from its page |
| --- | --- | --- | --- |
| **F-25c6n34** | games with a lava spell in which two or more fights were cut, the step back from a mob counted as a fight | 4 of 20 | none: done. 2 or more games: back |
| **F-25c6i28** | spells of burning alone with ten or more steps called off | | none: done. 3 or more: back. Beside it: how many such spells end in lava (2 of 14) |
| **F-25c6p19** | drops of surplus begun under 10 health within 100 ticks of a fight, a flight or a mob's hit | | none: it works as built |
| | a pack held full by the rule over 1,200 ticks on end, or a pickup of food or arms refused meanwhile | | 3 or more: back. Whether it saves lives ten games can't show |

## Marks on these ten games: train 88 and after, each only if it is in the build

| Row | The count | Before | Mark, from its page |
| --- | --- | --- | --- |
| **F-25c6k45** | minutes in which a player whose goal is to go in stands within four blocks of a lit portal it knows and doesn't go through, by whatever step, holds for food, bed, gold and mobs left out: [by_its_portal.py](by_its_portal.py) | **68.5 in e40c18,** 62.3 of them 101's; e40c17 3.8, e40c16's arms 64.9 and 5.4 | the lead's: 5 or fewer in ten games: done. 30 or more: back. Beside it: lit frames broken, "walks into its portal … by its open side", portals lit again or forgotten |
| **F-25c4du2** | frames with 6 or more obsidian given up for "nothing it holds harvests it" | | none: done. One: back |
| **F-25c4hn** | the most times one player sets the furnace down and takes it up empty with gold in its bag | 82; 344 in all, four games, the gold not looked at | no player over 3: done. One over 10: back. Golden boots no fewer than in e40c17 |
| **F-25c4ea2** | crossings that go in raw with raw meat, furnace, fuel and pickaxe | | 1 or fewer: done. 4 or more: back |
| | raw meals of this kind, by `raw.py` | 164 on its page | 40 or fewer: done. Over 100: back |
| | to the lead: meals let go with the furnace left behind, over 1 in 10; two deaths within 1,200 ticks of a furnace set down for meat; over 6 minutes a game standing by it | | |
| **F-25c6n40** | Nether deaths that begin with a hop beside a wall in a fight | 6 in nine games | 0 or 1: done. 3 or more: back |
| **F-25c6n35** | players in lava with the walk in charge and no fight, within 20 ticks of a hop beside a wall | | none: done. 2 or more: back |
| **F-25c4ey4** | walks to water ended for want of a rod | 113 of 122 such ends in e40c17 | 0: done. 5 or more: back. Beside it: the bouts that end fed |
| **F-25c4eo6** | stays over ten minutes shut in below the sea | | at most one: done. 3 or more: back |
| **F-25c4eo9** | a player drowned within two blocks of air it knew | | none: done. Any: to the lead |
| **F-25c6k48** | stuck stays with 20 turns or more of its own way back, by `turns.py` | **6 stays, 18.0 minutes, 3 games** | 0 or 1: done. 2: read. 3 or more: back. Beside it: how often it acted, and in how many of those the player was three up within 600 ticks |
| **F-25c4ea5** | minutes a held player stands by night, begun that night more than 8 below the sky it knows | 53.1 in e40c17, **149.9 in e40c18** | 28 or fewer: done. 44 or more: back. 3 or more deaths on such climbs: to the lead. Meals a hold: no fewer. Near-surface minutes beside it (26.0) |
| **F-22c215**, steps 1 and 2 | walks to gravel, obsidian, stone or logs never in sight, by its own line: [never_seen.py](never_seen.py) | not judged in e40c18, no line | 0: done. Any: back; each find is read by hand first, as a wall or block set after the player saw the place makes one too. "Not judged" is told beside it: more than a few and the line is at fault. **The line comes with step 2's PR;** without it in this build neither is judged |
| **F-22c215**, step 2 | the first iron pickaxe, median | 23.0 in e40c18 | by 25 minutes: done. Later than 27: back |
| **F-25c6k35**, with its new line only | deaths that began by its dig with something on foot first | 3 of the 12 in e40c18 (LOOPS) | 2 or fewer: done. 3 with one same reason: an outline |

## A mark set anew after e40c18

**F-25c6n31:** crossings without a pickaxe while the pack holds all it takes, a table with it. None: done for good. One: it is built further. All crossings without one are told beside it (6 of 58 in e40c18).

## Marks over more games, counted so far

| Row | Over | So far | Mark |
| --- | --- | --- | --- |
| **F-25c4gy** | twenty, this is the second ten | 30 of 40 shields, 75% | 62% or more: done. 51% or fewer: out |
| **F-22c233** | twenty, the second ten | 0 lost for good | none |
| **F-22c235** | twenty, the first ten (train 87) | | none lost to a state the game shows. Told: how often it took back the water its cast left |
| **F-25c6i27** | twenty, the second ten | no spell with more than three stops | none with more than three: done. One with ten or more: back |
| **F-25c6k40** | thirty, the second ten | its line 0 times | under three of its lines in thirty: not seen |
| **Fight first against two** | the last ten | 13 of 39 against 9 of 45, p 0.13 | p 0.05 or under: to the lead |
| **F-25c6n36** | twenty, the first ten if in | 9 in thirty games before | none: done. 2 or more: back |
| **F-25c6k24c** | thirty, the first ten (train 87) | 3 in thirty before | none: done. One: read. 2 or more: back. Its line not once in thirty: not seen |
| **F-25c4gb** | thirty, the first ten if in | | players with the pair by turns over 50 times. None: done. One: read. 2 or more: back |
| **F-25c4hk** | thirty, the first ten if in | 5 in thirty before | frames with 6 or more cast let go for "reach". None: done. One: read. 2 or more: back |

**F-25c6n32 is over its mark already** (13 of 25 Nether deaths in e40c18, where more than 10 in twenty games brings it back). Counted again all the same, by the same script, as F-25c6n40 is meant to reach it.

## To tell by game, no mark

- **606's portal at 15, 67, -17:** deaths begun by a fight for a pearl from inside the frame (5 in e40c18). **101's portal:** who goes in, and when.
- **31102026 at 8, 62, 161:** Echo afloat by turns (20 minutes in e40c18), F-25c4eo10 if F-25c6k48 does not end it.
- F-25c4ea1: Nether visits and deaths, fed and hungry; a trip home is taken from the player's place too, not from the console's line alone, which missed two in e40c18.
- F-25c4hm1's reasons for a tree left uncut, blaze fights with no blow, the same iron ore, F-25c4gt's holds, F-25c4hh, F-25c6k49, F-25c6p9, F-25c4ho.
- Deaths by world **from `deaths.csv`**, not from the portal lines; by life; the longest stays, each by its goal lines from first to last.
- **Not told:** "died again within 12,000 ticks of a respawn". Over forty games it is 34 of 286, 12%, against 10.5% for any player at any time (the lead).

## Read with

e40c18's list, and the rows' own scripts from their branches: `turns.py` (F-25c6k48), `five_counts.py` (F-25c4ea5, F-25c4hn), `raw.py`, `cap.py` and `holes.py` (F-25c4ea2), `lava.py` (F-25c6n32), e40c18's `lines.py`, `waits_for_food.py` and `fed_and_hungry.py`. What has none yet gets one, checked on e40c18's consoles before a game is read: F-25c6n34, F-25c6i28, F-25c6p19, F-25c4du2, F-25c4ey4, F-25c6n35, F-25c6n40, F-25c4eo9.
