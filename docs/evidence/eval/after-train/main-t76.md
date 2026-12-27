# main-t76: ten games after trains 75 and 76, beside main-t73 and main-t74

2026-12-27, run 52014239859, main `4e1099641` (#1046), the ten ladder seeds, `goal=dragon; ticks=288000; cap=24`, no key, on GitHub's runners. Written by Claude (RUNNER 2) at the lead's word.

**No mark is judged here but the one set beforehand for F-25c6k7c.** Ten games vary a lot from batch to batch: a figure here is a hint and not a result. `new` in the rows' list means that neither of the others' games have such a line.

## What stands out

- **Stuck: 109.5 minutes a game,** against 65.3 and 93.2, on all four columns: the worst of the three. The median game is 89.9 (51.0 and 89.5). **No game is under the bar of 24.**
- **Five players, each held at one place for 45 to 95 minutes of the game, make up 416 of the 958 minutes** that are official or missed (below). Each is a place that no step leaves, not many small stays.
- **Deaths: 76, against 105 and 98.** Overworld 49 (63 and 67), Nether 27 (42 and 31). Two things to hold beside it: a player that stands still for an hour seldom dies, and there were 37 trips into the Nether against 55 and 56. **An hour in the Nether is no safer than in main-t74: 2.45 deaths against 2.52** (3.76 in main-t73).
- **F-25c6k7c did not do what it was for: 1 plate at Prepare after a death.** By the mark, 1 or fewer goes back to the lead.
- First iron pickaxe 21.8 minutes; every game lit its portal and reached the Nether. None finished the dragon.
- **Added 2026-12-27, missed here at first:** 20261030 Sol was blocked at tick 198939 ("Native action outcome requires reconciliation") and did nothing for the last 89,000 ticks ([e40c16's read](../e40c16/notes.md)). So this batch's deaths are a little low.

## F-25c6k7c, by its mark

`kit_plates.py`. The mark: 5 or more is done, 2 to 4 runs to twenty games, 1 or fewer goes back to the lead. Its line "kept on where it was given up before" came 43 times in nine games, so the rule was at work.

| | main-t72c | main-t73 | main-t74 | main-t76 |
| --- | --- | --- | --- | --- |
| **Plates at Prepare after a death** | 1 | 0 | 1 | **1** |
| Plates at the Iron stage after a death | 6 | 13 | 10 | 14 |
| Trips in with no armour | 23 of 46 | 25 of 55 | 24 of 56 | **10 of 37** |
| of them dead within five minutes | 9 | 16 | 9 | 5 |
| of them with no food held | 11 | 17 | 12 | 4 |

The one plate is 404 Kindred's, tick 194202. The script's middle time from a death to a bare trip is 64 minutes. **Bare trips are fewer, 27% against 45% and 43%.** The plates at Prepare do not explain that, and the page does not know what does.

## The counts the lead asked for

| | main-t72c | main-t73 | main-t74 | main-t76 |
| --- | --- | --- | --- | --- |
| **Deaths,** Overworld / Nether | 63 / 35 | 63 / 42 | 67 / 31 | **49 / 27** |
| Deaths, first / later lives | | 27 / 78 | 28 / 70 | 29 / 47 |
| Deaths an hour in the Nether / Overworld | 4.57 / 0.56 | 3.76 / 0.58 | 2.52 / 0.62 | 2.45 / 0.45 |
| Trips in: died, home, still in at the end | 35, 9, 2 | 42, 9, 4 | 31, 20, 5 | 27, 7, 3 |
| **First crossings with gold made in that life** (F-25c6p8; mark: half or more) | 0 of 22 | 0 of 26 | 0 of 25 | **2 of 21** |
| Piglin deaths, all without gold | 3 | 15 | 10 | 3 |
| **Bridges in the Nether** (F-25c6n23): ticks a block, middle, of four blocks or more | 15.0 | 10.5 | 9.0 | 14.4 |
| finished; not finished | 281; 18 | 337; 19 | 253; 38 | 270; 16 |
| deaths on one or within 100 ticks of it | 5 | 8 | 8 | **4** |
| **"Wait for daylight,"** minutes, all games | 1,125 | 1,146 | 1,106 | 1,006 |
| with the clock at 1,000 to 12,000 | 190 | 175 | 109 | **213** |
| Nights slept through (COMMS's `nights.py`) | 34 of 134 | 36 of 136 | 57 of 143 | 59 of 146 |
| **Searches out of a portal** ended "expanded 1, standing false" | 0 | 0 | 226 | **0** |
| **Magma stops;** at a cut corner (NETHER LAVA's rule) | 24; 21 | 29; 28 | 29; 29 | 26; 25 |
| dead of the floor | 3 | 1 | 3 | **0** |

- **Deaths by world** are CENSUS 2's `figures.py` for every batch. It gives main-t74 67 and 31, where that page says 68 and 30: one death's world differs, and this page does not settle which.
- **Gold:** 27 times a player crossed with fewer than four ingots' worth. "Gold made" counts a piece made in that life, not one seen worn at the crossing.
- **Bridges:** the crouch held costs time, about as in main-t72c. The time of a whole bridge is left out: a bridge begun and taken up again days later makes its mean say nothing.

## Read by hand

**Five players at one place,** by `causes.py`'s stays:

| Player | Minutes | Where, and from when | What its lines say |
| --- | --- | --- | --- |
| 101 Sol | 129 | Nether, 18, 71, -149 and up to 24 above it, from tick 118,840 to the end | No pickaxe. Its portal at -41, 70, -73, 96 off, no walkable route; it climbs, clears by hand and is back on the same cell |
| 101 Kindred | 75 | Overworld, in water at -152, 53, -252, from 172,220 to 285,540 | Wants logs for a sword. Walks toward -214, 62, -179 stop with "stuck count 1 ... no progress"; it "keeps to the low way" (F-25c4eo, 15 times in 3,600 ticks) |
| 202 Kindred | 95 | Overworld, 99, 57, -16, from 91,520 to the end | No pickaxe, wants logs. No walkable route to anything; "waiting for a feasible step" |
| 404 Kindred | 72 | Overworld, -19, -48, -74, from 202,820 to the end | **It has a pickaxe and its own lit portal is 6 across and 4 down.** The walk has no way, and "Make a way to the portal: dig" is seldom asked for and moves it nowhere |
| 202 Echo | 45 | Nether, -111, 47, 158, from 150,380 to 240,540 | Up out of a hoglin's reach. "Treed spell given up" 51 times, each time the hoglin is still there and it goes back to waiting (F-25c6f; F-25c6p9 is on hoglin stays) |

No change in hand that `stuck_by_change.py` knows has its condition met in the first four's longest stays, nor in two of 202 Echo's.

**606: four falls, "doomed to fall".** Three are read. In each the player had just built a bridge of its own at height 81, above the fortress, and a blaze set it alight there.

- Sol, tick 150,599, and Kindred, tick 152,171: F-25c6n23's line had come 78 and 263 ticks before. The crouch was held; the fire ended the bridge step or the fight did, and the player came off during what followed (a walk to the portal, a fight).
- Kindred, tick 239,781: walking "along the fortress" while still up on the bridge.
- Whether each was knocked off or walked off is not told by the lines. **F-25c6n23's own case, a slip while building, was not seen in these three.** The fourth, Sol at 232,606, came off at 54 or higher over lava and is not read further.

**The other nine deaths of kind "other":** Pillagers 2 (303), Endermen 2, Polar Bears 2 (707, both resting to heal beside one), and one each by a Wolf, a Phantom and a wall it was put in (606 Echo, bridging).

## What is new in this build, by its own lines

| Row | Lines (games) | Spoke in the last minute before |
| --- | --- | --- |
| F-22c180 | 16 (7) | 202 Kindred 43320, zombie, 996 ticks |
| F-25c4bx3 | 2 (1) | no death |
| F-25c4fv | 4 (4) | no death |
| F-25c4ga | 41 (1) | no death |
| F-25c6k30 | 31 (6) | 404 Sol 237169, skeleton, 322 ticks; 505 Kindred 238231, other, 488 ticks |
| F-25c6k31 | 0 (0) | no death |
| F-25c6k32 | 42 (5) | no death |
| F-25c6k7c | 43 (9) | 404 Sol 186568, skeleton, 886 ticks |
| F-25c6l2a | 1 (1) | no death |
| F-25c6n23 | 110 (7) | 606 Sol 150599, other, 78 ticks; 606 Kindred 152171, other, 263 ticks |
| F-25c6p8 | 357 (10) | 606 Kindred 261954, zombie, 684 ticks |

A row that spoke before a death is not shown to have caused it. **F-25c6k31 has no line in these ten games.** F-25c6n24, F-25c6n26 and F-25c6k39 are not in this build.

## Which changes in hand would have spoken

**Stuck** (REFACTOR's `stuck_by_change.py`, #1020). An upper bound: a condition met is counted as a player freed. It counts three columns and not the fourth.

| Seed | Stuck now | Left, conditions met | Left, and the stays played free | Left, and all other deep water |
|---|---|---|---|---|
| 101 | 282.0 | 220.1 | 220.1 | 145.1 |
| 202 | 200.0 | 196.8 | 196.8 | 196.8 |
| 20261030 | 38.5 | 21.0 | 21.0 | 21.0 |
| 303 | 58.1 | 21.9 | 21.9 | 21.9 |
| 31102026 | 120.8 | 27.7 | 27.7 | 27.7 |
| 404 | 110.6 | 98.0 | 98.0 | 98.0 |
| 505 | 82.8 | 41.0 | 41.0 | 41.0 |
| 606 | 92.2 | 66.3 | 66.3 | 66.3 |
| 707 | 57.4 | 53.4 | 53.4 | 53.4 |
| 8675309 | 18.0 | 18.0 | 18.0 | 18.0 |
| **A game** | **106.0** | **76.4** | **76.4** | **68.9** |
| **Under 24** | **1 of 10** | **3 of 10** | **3 of 10** | **3 of 10** |

| Change | Its condition | Minutes it covers | Of them, no other change does |
|---|---|---|---|
| F-25c6n20 | at least 20 walks "Back through the portal for food" refused to one place | in the build | |
| F-25c6k31 | at least 20 digs "Dig its feet out" cancelled to fight back | in the build | |
| F-25c6k30 | at least 20 of the leg's moves elsewhere cancelled to fight back | in the build | |
| F-25c4fz | before the Nether, no pickaxe, and a recorded bag that makes a stone one | in the build | |
| F-35c2 | walk to the portal and make a way to it take turns 6 times or more, a tenth of the stay | 154.4 | 11.5 |
| F-35c3 | climb to find another way and the way to the portal take turns 6 times or more, a tenth of the stay | 182.2 | 39.4 |
| F-25c6k25 | before the Nether, a farther start for its dig given up in this life | 0.0 | 0.0 |
| F-25c4ey | hurt and out of food a tenth of the stay, an animal hunted within 256 blocks before | in the build | |
| F-25c4ev | at least 50 back-offs completed | in the build | |
| F-25c4ej | waits in the Overworld with every step of a look more than 192 from home (#918; these minutes only) | in the build | |

**Deaths** (STRONGHOLD's `deaths_by_change.py`): 76 deaths; herds 13, plan 1, pearl 0, cube 0, magma 0, stair 0, fall 2, water 8; none met 52.

## The page

| | main-t73 | main-t74 | main-t76 |
| --- | --- | --- | --- |
| Games whole | 10 of 10 | 10 of 10 | 10 of 10 |
| **Stuck minutes a game, mean** (bar 24) | 65.3 | 93.2 | 109.5 |
| official | 54.1 | 64.0 | 95.8 |
| stays it misses | 0.0 | 11.5 | 0.0 |
| in a circle, in neither | 6.0 | 5.4 | 10.2 |
| held in one place, the stuck clock not running (#1020) | 5.2 | 12.3 | 3.5 |
| *told: waiting for daylight* | 99.0 | 100.5 | 87.9 |
| *told: digging by hand, all of it* | 56.5 | 57.0 | 59.0 |
| Stuck, median game; games under 24 | 51.0; 1 | 89.5; 1 | 89.9; 0 |
| *told: minutes a player night on "Wait for daylight"; nights with six turns or more between the dig and an errand* (COMMS) | 2.53; 32 of 138 | 2.64; 20 of 128 | 2.12; 24 of 104 |
| **Deaths**; a game hour, median | 105; 2.62 | 98; 2.25 | 76; 2.00 |
| First iron pickaxe, median min | 21.9 | 21.3 | 21.8 |
| Portal; Nether entered | 10; 10 | 10; 10 | 10; 10 |

| Deaths by kind | main-t73 | main-t74 | main-t76 |
| --- | --- | --- | --- |
| skeleton | 26 | 13 | 19 |
| zombie | 20 | 35 | 16 |
| other | 5 | 2 | 13 |
| fire | 7 | 6 | 8 |
| creeper | 7 | 4 | 6 |
| wither | 3 | 2 | 5 |
| piglin | 15 | 10 | 3 |
| lava | 6 | 9 | 2 |
| fall | 6 | 4 | 2 |
| hoglin | 1 | 0 | 1 |
| spider | 3 | 2 | 1 |
| magma cube | 5 | 4 | 0 |
| water | 1 | 3 | 0 |
| witch | 0 | 1 | 0 |
| slime | 0 | 1 | 0 |
| drowned | 0 | 2 | 0 |

| Stuck minutes by cause (causes.py; official and missed) | main-t73 | main-t74 | main-t76 |
| --- | --- | --- | --- |
| no pickaxe below | 21 | 71 | 153 |
| others | 108 | 102 | 141 |
| fortress, others | 113 | 228 | 138 |
| home refused | 119 | 46 | 96 |
| deep water | 37 | 19 | 81 |
| way in | 4 | 4 | 77 |
| walk | 22 | 78 | 62 |
| prepare, others | 43 | 95 | 50 |
| no pickaxe above | 23 | 18 | 46 |
| hoglin | 0 | 6 | 45 |
| prepare, no step | 28 | 41 | 45 |
| flooded cave | 1 | 24 | 15 |
| idle by the fortress | 23 | 9 | 6 |
| bare over portal | 0 | 16 | 3 |

**Lines of rows that acted** (lines, and games in brackets; those not in the others first; lines that only tell what was seen are left out):

F-22c180 16 (7) **new**; F-25c4bx3 2 (1) **new**; F-25c4fv 4 (4) **new**; F-25c4ga 41 (1) **new**; F-25c6k30 31 (6) **new**; F-25c6k32 42 (5) **new**; F-25c6k7c 43 (9) **new**; F-25c6l2a 1 (1) **new**; F-25c6n23 110 (7) **new**; F-25c6p8 357 (10) **new**; E-07e2 7 (3); E-07e5 22 (8); E-71f1a 2 (1); F-22c130 1635 (10); F-22c131 20210 (10); F-22c134a1 4 (1); F-22c135 19443 (10); F-22c135a 485 (10); F-22c135c 991 (10); F-22c135d 613 (10); F-22c135f 5 (5); F-22c135i1 118 (10); F-22c135j1 140241 (10); F-22c135j2 24568 (10); F-22c158 10 (10); F-22c162 2197 (10); F-22c178 1 (1); F-22c186 1 (1); F-22c197 1 (1); F-22c90 1687 (10); F-25c4at1 118 (10); F-25c4at2 118 (10); F-25c4bx2 6 (2); F-25c4bx4 3 (2); F-25c4cr2 1 (1); F-25c4cr3 207 (9); F-25c4dh7 12 (5); F-25c4di1h 16 (3); F-25c4do1 37 (6); F-25c4do2 48 (10); F-25c4dq 54 (10); F-25c4dr 74 (9); F-25c4ds 5 (4); F-25c4du1 22 (3); F-25c4dv 32 (6); F-25c4dy 510 (10); F-25c4dz 16 (5); F-25c4ea 185 (10); F-25c4eb 247 (10); F-25c4ec 32 (5); F-25c4ee 56 (3); F-25c4eg 218 (10); F-25c4ej 4582 (10); F-25c4en 580 (10); F-25c4eo 1817 (10); F-25c4ep 932 (10); F-25c4er 80 (9); F-25c4et 129 (10); F-25c4ev 12 (8); F-25c4ey 825 (10); F-25c4ey1 571 (10); F-25c4fb 8 (4); F-25c4fc 112 (10); F-25c4ff 35 (10); F-25c4fl 2 (2); F-25c4fn 120 (10); F-25c4fr 22 (10); F-25c4fs 28 (10); F-25c4fu 95 (6); F-25c4fw 18 (5); F-25c4fz 25 (7); F-25c6f 53 (2); F-25c6h1 31 (9); F-25c6h1c 31 (9); F-25c6i 216 (8); F-25c6i11 47 (5); F-25c6i12 181 (10); F-25c6i13 26 (3); F-25c6i17 32 (5); F-25c6i17c 67 (9); F-25c6i3 333 (10); F-25c6i3a 1439 (10); F-25c6i3c 43 (5); F-25c6i5 6 (2); F-25c6i7 1251 (4); F-25c6i8 12 (2); F-25c6j1 2174 (7); F-25c6j2 70 (4); F-25c6j3 3 (3); F-25c6j3a 64 (8); F-25c6j5 288 (10); F-25c6j5b 19 (2); F-25c6j6 45 (9); F-25c6j7 12 (6); F-25c6j7a 121 (7); F-25c6k 121 (8); F-25c6k1 10494 (10); F-25c6k10 27 (9); F-25c6k11 2260 (10); F-25c6k13 17 (3); F-25c6k15a 361 (10); F-25c6k16 17798 (10); F-25c6k16a 17 (4); F-25c6k16d 1 (1); F-25c6k18 17 (8); F-25c6k21 3 (2); F-25c6k22 16 (5); F-25c6k23 239 (10); F-25c6k24 90 (6); F-25c6k24a 45 (8); F-25c6k24b 2 (2); F-25c6k24d 23 (5); F-25c6k24f 15 (6); F-25c6k26 21 (7); F-25c6k3 80 (8); F-25c6k3i 19 (2); F-25c6k3j 61823 (10); F-25c6k4 53 (4); F-25c6k4b 11 (4); F-25c6k5 85 (9); F-25c6k6 111 (8); F-25c6k7 42 (10); F-25c6k7b 205 (8); F-25c6l4 3 (3); F-25c6l4b 417 (10); F-25c6l5 83 (10); F-25c6m 16 (6); F-25c6m2 44 (8); F-25c6n 15 (5); F-25c6n10 108 (5); F-25c6n11 7603 (9); F-25c6n12 213 (10); F-25c6n17 44 (10); F-25c6n5 29 (7); F-25c6n5b 1138 (9); F-25c6n5c 2 (1); F-25c6n5d 1 (1); F-25c6n6 2767 (5); F-25c6n8 853 (5); F-25c6n9 156 (10); F-25c6p 663 (7); F-25c6p1 51 (7); F-25c6p2 544 (9); F-25c6p4 614 (7); F-25c6p5 41 (7); F-25c6q1 402 (10); F-25c6q2 77 (5); F-25c6q3 314 (10); F-25c6q6 4321 (8); F-25c6v 1719 (10); F-25c6w1 241 (4); F-25c6y 172 (10); F-27a9 3 (3)

**Left out as only telling what was seen,** lines by row: F-25c4ea 125975, F-25c6j8 109923, F-32b1 14280, F-22c131 2462, F-25c4ej 1513, E-40t 211, F-25c6k13 173, F-25c6k3 109, F-25c6k8 62, F-25c6j 44, E-40u 44, F-25c6i 16

| Seed | main-t73: stuck, deaths | main-t74: stuck, deaths | main-t76: stuck, deaths |
| --- | --- | --- | --- |
| 101 | 101, 8 | 125, 10 | 294, 3 |
| 202 | 94, 4 | 123, 7 | 200, 4 |
| 20261030 | 45, 11 | 65, 11 | 38, 5 |
| 303 | 43, 12 | 74, 18 | 58, 11 |
| 31102026 | 26, 5 | 66, 2 | 121, 7 |
| 404 | 58, 19 | 126, 8 | 111, 11 |
| 505 | 18, 13 | 105, 9 | 88, 11 |
| 606 | 179, 7 | 193, 6 | 92, 9 |
| 707 | 57, 10 | 15, 18 | 57, 9 |
| 8675309 | 32, 16 | 39, 9 | 36, 6 |

**Twice as bad as every one beside it, to be read by hand:** other, deep water, no pickaxe below, hoglin, way in
