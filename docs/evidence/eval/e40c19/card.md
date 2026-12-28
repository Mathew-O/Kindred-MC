# Probe card: e40c19

**Written by Claude (RUNNER 2), 2026-12-27 and 28, before the games began.** Every mark was read again on its row's own page at the launch commit; where a mark is the lead's word and not on the page, it says so. None moves once a game has started.

| | |
| --- | --- |
| **Build** | **`3ffc8587dc94a35e73958fcee5c4ef465408e86b`: main with trains 87 to 89.** Its tree is the one #1206's head had, 9 of 9 checks green there; main's own run of it was still going when this was written |
| In it, new since e40c18 | **Play:** F-22c215 step 2, F-22c235, F-22c237, F-25c4du2, F-25c4ea1 (its hold's end), F-25c4ea2, F-25c4ho, F-25c4eo6, F-25c4ey4, F-25c4hn, F-25c6i17a, F-25c6i28, F-25c6i33, F-25c6k24c, F-25c6k24e, F-25c6k45, F-25c6k48, F-25c6n34, F-25c6n35, F-25c6n40, F-25c6p9 part 1, F-25c6p19. **Lines or tests only:** F-25c4hm1 (in e40c18's build too), F-25c6n37, F-25c6n39 |
| **Not in it** | F-25c4ea5, F-25c4eo9, F-25c4gb, F-25c4gc rule a, F-25c4hg, F-25c4hk, F-25c4hp, F-25c4hq, F-25c4hs, F-25c4hv, F-25c6i34, F-25c6n25, F-25c6n36, F-25c6p11 |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length, scenario | 288,000 ticks; `goal=dragon; ticks=288000; cap=24`; no key |
| Played on | GitHub's runners, ten jobs |
| Beside it | e40c18 (run 52176815722) as the before; e40c17 where a mark goes over twenty games. Other builds, so a difference in the totals is told and not judged |
| **Counts for the bar** | **yes: the first batch that can count toward the owner's bar** (the lead). A player now walks to no stone, logs, gravel or obsidian it hasn't seen |
| Stop rule | none on results. A game cut by a lost machine is started again once, both runs named. Nothing is read before all ten are in, but a player blocked for good is told at once |

## The exit table

| Bar | e40c17 | e40c18 |
| --- | --- | --- |
| Stuck under 24 minutes on 7 of 10 seeds, four columns | 2; mean 67.9, median 44.5 | 0; mean 57.4, median 44.5 |
| Deaths a game hour, median 0.5 or less | 1.75; 70 deaths | 2.12; 80 deaths, 55 in the Overworld |
| First iron pickaxe, median under 30 min | 22.5 | 23.0 |
| Portals lit, 7 of 10 | 10 | 10 |

STRONGHOLD's sum on e40c18 with every row then in hand working wholly: 2 games under 24, 32.8 minutes a game. F-25c4ea5, the largest of them after F-25c6k45, is not in this build.

## Marks on these ten games: train 87 (#1171)

| Row | The count | Before | Mark, from its page |
| --- | --- | --- | --- |
| **F-25c6n34** | games with a lava spell in which two or more fights were cut, the step back from a mob counted as a fight | 4 of 20 | none: done. 2 or more games: back |
| **F-25c6i28** | spells of burning alone with ten or more steps called off | | none: done. 3 or more: back. Beside it: how many such spells end in lava (2 of 14) |
| **F-25c6p19** | drops of surplus begun under 10 health within 100 ticks of a fight, a flight or a mob's hit | | none: it works as built |
| | a pack held full by the rule over 1,200 ticks on end, or a pickup of food or arms refused meanwhile | | 3 or more: back. Whether it saves lives ten games can't show |

## Marks on these ten games: trains 88 and 89

| Row | The count | Before | Mark, from its page |
| --- | --- | --- | --- |
| **F-25c6k45** | minutes in which a player whose goal is to go in stands within four blocks of a lit portal it knows and doesn't go through, by whatever step, holds for food, bed, gold and mobs left out: [by_its_portal.py](by_its_portal.py) | **68.5 in e40c18,** 62.3 of them 101's; e40c17 3.8, e40c16's arms 64.9 and 5.4 | the lead's word, not on its page: 5 or fewer in ten games: done. 30 or more: back. Beside it: lit frames broken, "walks into its portal … by its open side", portals lit again or forgotten. e40c17 would have met it without the change: with no "by its open side" said I call it not seen |
| **F-25c4du2** | frames with 6 or more obsidian given up for "nothing it holds harvests it" | | none: done. One: back |
| **F-25c4hn** | the most times one player sets the furnace down and takes it up empty with gold in its bag | 82; 344 in all, four games, the gold not looked at | no player over 3: done. One over 10: back. Golden boots no fewer than in e40c17 |
| | its line's holds: each one's end, and where the furnace was | the line never came before | more than 1 in 10 ended without its gold: to the lead |
| **F-25c4ea2** | crossings that go in raw with raw meat, furnace, fuel and pickaxe | | 1 or fewer: done. 4 or more: back |
| | raw meals of this kind, by `raw.py` | 164 on its page | 40 or fewer: done. Over 100: back |
| | to the lead: meals let go with the furnace left behind, over 1 in 10; two deaths within 1,200 ticks of a furnace set down for meat; over 6 minutes a game standing by it | | told: how many go in with 24 points or more (20 of 127), food minutes (133.2 a game) |
| | deaths in lava within 1,200 ticks of a crossing let through after a whole day's hold | | one: read by the lead. Two: back |
| **F-25c4ho** | waits of 200 ticks or more with 2 or more points in the bag and no bite, by `holes.py` | some 5 in ten games on its page; 8 in e40c18, of any length | 0 or 1: done. 4 or more: back |
| **F-25c6n40** | Nether deaths that begin with a hop beside a wall in a fight | 6 in ten games | 0 or 1: done. 3 or more: back |
| F-25c6n41, reserved | a death in a fight for a pearl begun in a portal's frame or by lava | 5 in e40c18, 606 | one: the row opens |
| **F-25c6n35** | players in lava with the walk in charge and no fight, within 20 ticks of a hop beside a wall | | none: done. 2 or more: back |
| **F-25c4ey4** | walks to water ended for want of a rod | 113 of 122 such ends in e40c17 | 0: done. 5 or more: back. Beside it: the bouts that end fed |
| **F-25c4eo6** | stays over ten minutes shut in below the sea | | at most one: done. 3 or more: back |
| **F-25c6k48** | stuck stays with 20 turns or more of its own way back, by `turns.py` | **6 stays, 18.0 minutes, 3 games** | 0 or 1: done. 2: read. 3 or more: back. Beside it: how often it acted, and in how many of those the player was three up within 600 ticks |
| F-25c4eo10, not filed | a player with F-25c6k48's line at a sheet of water and not out within 1,200 ticks | 31102026 Echo, three windows | one: the row opens |
| **F-25c6i33** | blaze fights broken off with the blaze in reach and the swing full for 40 ticks or more | | none: done. One: read. 2 or more: back. Told: blazes killed a fight (12 of 67), rods |
| **F-25c6p9**, part 1 | players that give up more than twice for one hoglin | 0 in e40c18, 11 givings-up in e40c17 | no player: done. Two: back. Two deaths by a hoglin struck from above: to the lead |
| **F-22c215**, steps 1 and 2 | walks to gravel, obsidian, stone or logs never in sight, by its own line: [never_seen.py](never_seen.py) | not judged in e40c18, no line | 0: done. Any: back; each find is read by hand first, as a wall or block set after the player saw the place makes one too. "Not judged" is told beside it: more than a few and the line is at fault. The line is in this build |
| **F-22c215**, step 2 | the first iron pickaxe, median | 23.0 in e40c18 | by 25 minutes: done. Later than 27: back, and to the lead |

**No mark for ten games on their pages:** F-25c6k24e (red tests in CI were its measure), F-25c6i17a (told: how often its line comes, enderman fights and deaths), F-25c6n39 (a test only).

## A mark set anew after e40c18

**F-25c6n31:** crossings without a pickaxe while the pack holds all it takes, a table with it. None: done for good. One: it is built further. All crossings without one are told beside it (6 of 58 in e40c18).

## Marks over more games, counted so far

| Row | Over | So far | Mark |
| --- | --- | --- | --- |
| **F-25c4ea1** | twenty, begun anew with its hold's end in | twenty games before: hungry 12 of 40, fed 30 of 45 | hungry at 1.5 times the fed or more: back |
| **F-25c4gy** | twenty, this is the second ten | 30 of 40 shields, 75% | 62% or more: done. 51% or fewer: out |
| **F-22c233** | twenty, the second ten | 0 lost for good | none |
| **F-22c235** | twenty, the first ten (train 87) | | none lost to a state the game shows. Told: how often it took back the water its cast left |
| **F-25c6i27** | twenty, the second ten | no spell with more than three stops | none with more than three: done. One with ten or more: back |
| **F-25c6k40** | thirty, the second ten | its line 0 times | under three of its lines in thirty: not seen |
| **Fight first against two** | the last ten | 13 of 39 against 9 of 45, p 0.13 | p 0.05 or under: to the lead |
| **F-25c6k24c** | thirty, the first ten (train 87) | 3 in thirty before | none: done. One: read. 2 or more: back. Its line not once in thirty: not seen |

**F-25c6n32 is over its mark already** (13 of 25 Nether deaths in e40c18, where more than 10 in twenty games brings it back). Counted again all the same, by the same script, as F-25c6n40 is meant to reach it.

## To tell by game, no mark

- **606's portal at 15, 67, -17:** deaths begun by a fight for a pearl from inside the frame (5 in e40c18). **101's portal:** who goes in, and when.
- **Held for food by night** (F-25c4ea5, not in): minutes begun deep, near the surface (149.9 and 26.0 in e40c18), and the stuck windows on it (34 of 126).
- F-25c4hk's frames given up with 6 or more cast (17 in e40c18, by my script).
- F-25c4hm1's reasons for a tree left uncut, blaze fights with no blow, the same iron ore, F-25c4gt's holds, F-25c4hh, F-25c6k49, F-25c6p9, F-25c4ho.
- A trip home is taken from the player's place too, not from the console's line alone, which missed two in e40c18.
- Deaths by world **from `deaths.csv`**, not from the portal lines; by life; the longest stays, each by its goal lines from first to last.
- **Not told:** "died again within 12,000 ticks of a respawn". Over forty games it is 34 of 286, 12%, against 10.5% for any player at any time (the lead).

## Read with

e40c18's list, and the rows' own scripts from their branches: `turns.py` (F-25c6k48), `five_counts.py` (F-25c4ea5, F-25c4hn), `raw.py`, `cap.py` and `holes.py` (F-25c4ea2), `lava.py` (F-25c6n32), e40c18's `lines.py`, `waits_for_food.py` and `fed_and_hungry.py`. What has none yet gets one, checked on e40c18's consoles before a game is read: F-25c6n34, F-25c6i28, F-25c6p19, F-25c4du2, F-25c4hn's holds, F-25c4ey4, F-25c6n35, F-25c6n40, F-25c6i33.
