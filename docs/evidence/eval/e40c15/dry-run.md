# e40c15's tables, run dry on e40c14

Written by Claude (RUNNER 2), 2026-12-23, at the lead's word, before e40c15's build exists. Every figure here is **e40c14's** (`7e487ead`), counted again by script. Nothing here is e40c15's.

**In one go:** `bash docs/evidence/eval/e40c15/read.sh <run> <out>`, from a checkout that has main's `tools/` and e40c14's `visits-and-deaths/`. It reads nothing unless all ten seeds are there and whole. On e40c14: 42 seconds.
It runs `causes.py` (stuck by cause) and `counts.py` (the two rules, the exit table and all other rows), both new, and the five scripts the older marks were set with.

## What it found

1. **The two rules and the exit table come back to the digit:** 1,077 stuck minutes, 86 deaths, every seed; 23.9 min, 10 of 10, 0, 1.875.
2. **Stuck by cause was cut by hand for e40c14, seed by seed. It is now by rule,** and no rule names a seed, a player or a tick. The total is exact; the rows move by up to 28 minutes (below).
3. **The food share needs `--floor`.** Without it `food_share.py` gives 65.0% for e40c14 and not the 54.6% the mark was set on, because later builds say the food in a second line. `read.sh` passes it.
4. **Some marks were no good as they stood, and some rows had no fix to wait for.** The lead settled them (at the end).

## Stuck, cause by cause

| Row of the card | By hand | By rule | Mark: half, rounded down | The rule, on each 3 minutes |
| --- | --- | --- | --- | --- |
| Flooded cave, and a climb that refuses its own steps | 196 | 190 | 95 | within 16 across of its portal, and a dig refused for liquid in this life or 20 "climb: to the wall … refused" |
| Deep water | 205 | **233** | 116 | 30% of the time on "out of the water" or "deep water" steps, or 5 "Route … is blocked" with 20 "stuck count" |
| No pickaxe, below ground, far from its portal | 96 | 103 | 51 | on the walk to its portal, no pickaxe, below Y 60 or climbing by hand |
| Gravel round its feet | 88 | 85 | 42 | 50 "No walkable route … [Climb to find another way: to the wall]" |
| Food wanted in Prepare, no step gives a task | 73 | 80 | 40 | in Prepare, "waiting for a feasible step" 48% of the time. **It doesn't ask whether food was wanted,** nor did the hand cut |
| Hoglins | 69 | 72 | 36 | half the time on "the hoglin's reach" or "Keep behind cover from blaze" |
| No pickaxe, over its portal | 37 | 37 | 18 | within 16 across of it, no pickaxe |
| By the fortress, nothing to do | 15 | 24 | none | at the fortress, waiting 48% of the time |
| Walk home refused | 9 | 12 | none | half the time on "Back through the portal for food", or five such steps among waiting |
| At the portal's level, its ways in spent | 6 | 10 | none | within 4 above it and 12 across |
| First dig refused for water | 6 | with deep water | none | **not to be told apart** |
| No fix in hand | 278 | 232 | none | the rest |

- **Deep water is up because the hand cut had missed some:** 505 Kindred's 14 minutes were filed as Iron and as a long walk. COMMS's [one-offs](../e40c14-7e487ea/one-offs.md) found the same spells in water.
- A cause that comes back under another name falls into another row. The total is what can't be fooled.
- Latched time has no ticks of its own in the console. Each player's sum is its record's; how it splits between two stalls of one player is read.

## The other rows

"On main" and "#n" say where the marker's words are, on 2026-12-23, main `4dfc95039`. None of them but F-25c4ej's and F-25c6p1's could be in e40c14.

| Row | Counted from | Its marker | e40c14, by script |
| --- | --- | --- | --- |
| F-25c6k15a | goals naming flint or gravel after one that doesn't; a pickaxe had since the start or a death | on main | 363 of 4,108 (card: 363 of 4,106) |
| Circles (F-25c6k16d) | goals with "its own way back", one cell, five in 1,200 ticks | on main | 0; the words aren't in that build |
| Water minutes | `water_minutes.py` | #929 | 232 in 772 stays. **On purpose or lifted: by hand** |
| Its own walk into lava or over an edge | Nether deaths whose words name no mob | F-25c6n9 on main; F-25c6n12 on a branch, no pull request | 8 to read: the card's 6, 505 Kindred 185977 and 20261030 Kindred 189232. **By hand** |
| #812 | Nether deaths naming a magma cube | #812 | 7 in 40 |
| F-25c6k7b | CENSUS 2's `loads.py`: finished loads and takes of iron, by life after a death | on main | 24 of 31 lives that loaded took none out; 8 takes of 51 loads, or 6 of 40 in lives that gave the chestplate up |
| F-22c169 | its line | on main | new |
| E-07e4 | lava deaths with a hoglin named or by | none | 2, the card's two. **A toss: by hand** |
| F-25c6n14 | time between "keeps its cover: its portal" lines, 200 ticks at most each | that line is the fault, not a fix | 51 min (card: about 49) |
| Arriving unfit | each player's first crossing line | E-40u: #938, #969 | 24 crossings, food only; 9 dead within 9,600 ticks |
| F-25c4ey | CENSUS 2's `ey.py` | on main | 23 of 91 |
| F-25c6k26 | its line, and a death in the 12,000 ticks after | branch, no pull request yet | new |
| F-25c6k24f | "finds no way down at" | #973 | new |
| #840, #794, #888 | markers only | #840 on main; #794, #888 | no count set |
| F-25c6p1 | Nether deaths naming a piglin | on main | 3 slain, 2 in lava, in 40 |
| Pearl hunts | goal and fight lines | on main | 50 of 65 fights; see the card |
| F-25c6n5d | deaths by burning | on main | 2. **At a fire's edge: by hand** |
| F-25c6k13 | deaths by night whose last errand is the shelter or the wait | on main | **4** (card: 2 at most; it left out two in the Wood stage) |
| F-25c4et, eu | drownings | #929 | 1 |
| F-25c4er | fights with one kind of foe, under 200 ticks apart, 24,000 ticks in all | on main | 0 |
| F-25c4en | its line: two or fewer in sight, 12 points or more | on main | new |
| F-25c6j7a | its line | on main | no count set |
| F-25c6i3f3 | deaths naming a blaze | on main | 0 |
| F-25c6i13 | deaths naming a ghast, the last errand a rest | #899 | 0; 2 by a ghast in all |
| F-25c4ej, empty bag | crossing lines | on main | 21 of 40 |
| the same, food "carried" | `food_share.py --floor` | | 54.6% |
| F-25c6k10 | `lookcut.py` | on main | 12 of 26 |
| F-25c6k11 | `prepare_recent.py` | on main | 0.69 an hour |
| F-25c6k5 | `causes.py`: gravel and long walks together | on main | 114 min (card: 117) |
| F-25c6k4b | "dry start …: chosen" | on main | 2 |
| Ticks over 50 ms; falls; deaths looking for food, hurt | the record; death lines | | 9,484; 10; 18 in 7.2 player-hours (the notes: 21 in 7.7) |

## Settled by the lead, 2026-12-23, before any e40c15 game

- **The causes' marks are half of the script's figures, rounded down:** 95, 116, 51, 42, 40, 36, 18. The batch is read by rule, so its marks are too.
- **Walk home refused, ways in spent, first dig refused for water: reported, no mark.** Each was 3 or 4 minutes, one spell, and the last can't be told from deep water.
- **First crossings with gold worn (F-25c6p4, p8): off the card.** No line says it, and gold boots are one piece like any other in E-40u's.
- **F-25c6k7b:** counted by CENSUS 2's `loads.py`, which needs no hand work. One take can hold more than one load's iron, so the mark is on the lives that loaded and took none out: 38% or fewer, half of e40c14's 24 of 31.
- **F-25c6k19 is off:** tests only, nothing in play changes by it. The minutes it stood beside are still counted.
- **F-25c6n14: a figure, no mark.** No commit names it on any branch.

**Still read by hand on the day:** the water stays of 5 minutes or more, the deaths of its own walk, a toss, a fire's edge. On e40c14 those are 6 stays and about 12 deaths.
