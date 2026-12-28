# F-25c4hy: the way out of the water cut for a fight, again and again (the first look)

Date: 2026-12-28
Agent: Claude (FACTIONS A), at the lead's word; from [e40c19's Overworld read](eval/e40c19-overworld.md)
Status: open, resting with this table (the lead's mark not met). No code.

**What it is:** a player on "Get out of the water: to dry ground" has the walk cut by "A hostile mob is attacking; fight back first" three times or more, then dies at the water.
- Eight such deaths have no row: four in e40c18, four in e40c19.
- On main, F-25c4cg keeps the walk going in deep water and wading two deep, and says "in shallow water the fight still comes first".
- F-25c4ep gives a mob after it the turn at a bob for 200 ticks (`FIGHT_AFLOAT`), then the way out as long.

**Data:** e40c18 (run 52176815722) and e40c19 (run 52234822854): the consoles, the kept death replays and the fight recordings (`encounters.tar.gz`).

**Scripts:**
- [spells.py](F-25c4hy-scripts/spells.py) counts (a);
- [firstcut.py](F-25c4hy-scripts/firstcut.py) counts (b);
- [water.py](eval/e40c19-overworld/water.py) picked the eight.

## a) The base rate (the lead's first question)

**A spell:**
- It starts at the player's first goal line on "Get out of the water" in the Overworld.
- It ends at that walk completed, at its death, or after 1,200 ticks with no line of it.
- It has a mob after the player when a cut, a "fight back" goal or a fight begun falls in it.
- A death counts when it comes within 1,200 ticks of the spell's end.

There were 3,055 spells in the twenty games, 171 of them with a mob after the player:

| Cuts in the spell | e40c18 | e40c19 | Both | A death within 1,200 ticks |
| --- | --- | --- | --- | --- |
| 0 | 8 of 66 | 3 of 42 | 11 of 108 | 10% |
| 1 or 2 | 2 of 11 | 2 of 19 | 4 of 30 | 13% |
| 3 or more | 3 of 19 | 3 of 14 | 6 of 33 | 18% |

**Spells with 3 or more cuts die a little more often than those with 1 or 2,** 6 of 33 against 4 of 30, but by chance as likely as not (one-sided p 0.43; against no cuts, p 0.18).
- 22 of the 33 got out, 4 died in the spell, and 7 lapsed. The median such spell is 617 ticks.
- One death is counted in two spells twice (20261030 Echo at 67,988 and at 136,664: its spell lapsed and began again).
- Read by the lead's words: not plainly no cause, but no plain cause either. Hence (b).

## b) The eight with no row, at the first cut

Read at the first cut of the spell that ended in the death (for 404 Kindred at 108,285, the last spell with a cut before it):
- **The mob:** the console's first "fight back" goal or fight line after the cut, its distance from F-25c6i20's "the … N off" or from a fight recording within 200 ticks.
- **Health and food:** the nearest fight line.
- **Depth and dry ground:** the death's kept replay, a 33 × 17 × 33 box of the world at the death round the death spot, when the first cut lies in it.
  - "Dry ground" is the nearest full block with two free cells over it and no water, within 2 of the player's height, measured across.
  - That is the world, not the player's own sight. The player's seen cells aren't kept.

| Death | Cuts | The mob at the first cut | Health, food | Water in its column | Dry ground | The mob on its side | Between the cuts | Cut to death |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| e40c18 31102026 Sol 179,901 | 23 | pillager (shoots) | 18.0, 5 | 2 | 1.0 | not recorded | back off 7, cover 1; no hit | 785 |
| e40c18 404 Echo 185,600 | 12 | spider, distance not recorded | 20.0, 20 | outside the box | outside the box; it got out 34.8 off | not recorded | back off 16, cover 1; no hit | 1,102 |
| e40c18 505 Sol 159,608 | 2 in that spell | skeleton 3.0 (shoots) | 13.8, 17 | 8 | 1.0 | **no** | strike 4, back off 9, cover 2; 31 hits | 919 |
| e40c18 505 Echo 35,621 | 4 | skeleton 14.2 (shoots) | 20.0, 17 | outside the box | outside the box; never got out | not recorded | strike 7, back off 12, cover 6; 13 hits | 1,166 |
| e40c19 20261030 Echo 136,664 | 5 | zombie 15.2 | 15.4, 16 | 2 | 2.2 | **no** | strike 6, back off 11, cover 4; 8 hits | 1,149 |
| e40c19 404 Kindred 108,285 | 5 | zombie, distance not recorded | 15.1, 13 | outside the box | outside the box; it got out 2.2 off | not recorded | back off 27, cover 11, strike 3; 9 hits | 8,263 |
| e40c19 404 Kindred 110,324 | 11 | zombie, about 15.7 (a recording 302 ticks before the cut) | 20.0, 20 | outside the box | outside the box; never got out | not recorded | back off 3; no hit | 435 |
| e40c19 707 Kindred 74,110 | 9 | zombie 9.5 | 7.4, 7 | outside the box | outside the box; never got out | not recorded | back off 10, strike 2; 2 hits | 1,353 |

**The mark (the lead's, set before the look):** in 5 or more of the 8, the mob out of reach of a blow (over 3 blocks, or a shooter) and dry ground 6 blocks or less away, not on the mob's side = an outline. Fewer = it rests with the table.

**Read: met in 2 (505 Sol, 20261030 Echo); likely in 1 (31102026 Sol, where the pillager's side isn't recorded); not readable in 5.**
- In those five the first cut lies outside the kept box (435 to 8,263 ticks before the death; 707 Kindred's 48 blocks from it), so there is no ground to read.
- In two of them the mob's distance isn't recorded either.
- Of the readable, the mob was out of a blow's reach in 6 of 6 (three shooters, three zombies 9.5 to 15.7 off).
- **So the mark can't be shown: at most 3 of 8. It rests with this table.**

**What the eight did between cuts:** mostly backed off (3 to 27 times). Five struck at all; 31102026 Sol, 404 Echo and 404 Kindred at 110,324 landed no blow. Three got out after the first cut (404 Echo, 20261030 Echo, 404 Kindred at 108,285) and died in the next spell or soon after.

## If it is taken up again

The smallest rule is the lead's: the walk out goes on in shallow water while the mob after it is not in reach of a blow, as F-25c4cg does in deep water.

**Against a skeleton (or a pillager), getting out isn't getting out of its sight.**
- On dry ground the shooter's turn comes back at once, and F-25c6p11 (a shield toward a crossbow's shot, with the owner) is that turn.
- Three of the eight were shot. For a shooter the rule would only change where the fight is had: on dry ground and not afloat, where cover can be placed and the shield raised.
- F-25c4ep already hands the way out back after 200 ticks of a mob's turn at a bob. Whether these cuts fall inside its hold isn't read here.

**What would settle the five:** the cells the player had seen, kept in the death replay's memory. Today its `known` keeps resources, not ground. Or a recording of every fight, not only some: 31102026 kept 17 for the whole game. Neither is asked for here.
