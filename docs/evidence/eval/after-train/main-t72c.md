# main-t72c: ten games after train 72c, beside e40c14

2026-12-26, run 51928218500, main `624e3df2d` (#1002), the ten ladder seeds, `goal=dragon; ticks=288000; cap=24`, no key, on GitHub's runners. Written by Claude (RUNNER 2) at the lead's word.

**By script alone, and no mark is judged on it.** Ten games vary a lot from batch to batch: a figure here is a hint and not a result. Read by `page.py`, which is on #903's branch until e40c15 is cut.
e40c14 is main `2803b8ce` with #882. `new` below means that e40c14's games have no such line, not that the row is new.

## What stands out

- **Stuck: 85.7 minutes a game against 118.5** at the mean, 56.4 against 94.2 at the median. One game of ten is under the bar of 24, against none.
- **The official figure flatters it: 54.6 against 101.1.** The stays it misses went from 6.7 to 25.1 a game, and one stay is most of that (the first below).
- **Deaths: 98 against 86,** more by zombies (23 against 17), lava (16 against 10) and drowning (5 against 1). World 404 has 20 of them against 11.
- First iron pickaxe and portals are as they were.

## Read by hand: what was twice as bad

Three causes doubled, each mostly **one player in one long stay**, and drowning did.

| | Who | What happens |
| --- | --- | --- |
| **186 min, deep water** (not doubled as a cause, but the longest stay of the batch) | 8675309 Echo, tick 64,668 to the end | Afloat at 26, 47, -6 in a flooded cave. "Get out of the water: to dry ground" sends it to ground at Y 0 to -2, **47 to 49 blocks below it under the water**, over and over. It never moves. Sol does the same in that game for 40 minutes, to ground 2 below it |
| **No pickaxe above: 67 min against 12** | 31102026 Sol, 39 of them counted, the stay 53 long, tick 224,606 to the end | Its feet are in a block at 31, 67, 9 and it digs them out. The dig is stopped 13,986 times by "A hostile mob is attacking; fight back first". No fight starts and no wound is logged in all that time |
| **Home refused: 46 min against 12** | 303 Sol, 36 | In the Nether, starving, no way back to its portal. 13,657 lines say "cells no stand, lava level with their low floor; its route goes part of the way" for one place, 2, 34, 13. **That line is F-25c6n11's, new since e40c14.** Whether its rule is what closed the way is not shown |
| **Drowned: 5 against 1** | 8675309 Echo twice, 303 Echo, 404 Sol, 505 Sol | Three of the five died with "in deep water with no way out it can reach" as the goal, two on "Get out of the water: to dry ground" |

**The log has grown:** F-22c162's line ("a block search cut short by the tick's scan budget") is said 74,748 times in the ten games, 3,000 to 10,600 a game.

## The page

**Corrected 2026-12-26:** the first version of the rows' list left out every line with "walk toward" in it, and so 14,321 of F-25c6n11's 16,161 lines, as well as acts of F-22c130, F-22c131, F-25c6k1 and eight others.
The lead saw it. The other tables are as they were. What is still left out is now listed under the rows.

| | e40c14 | main-t72c |
| --- | --- | --- |
| Games whole | 10 of 10 | 10 of 10 |
| **Stuck minutes a game, mean** (bar 24) | 118.5 | 85.7 |
| official | 101.1 | 54.6 |
| stays it misses | 6.7 | 25.1 |
| in a circle, in neither | 10.8 | 6.0 |
| Stuck, median game; games under 24 | 94.2; 0 | 56.4; 1 |
| **Deaths**; a game hour, median | 86; 1.88 | 98; 2.38 |
| First iron pickaxe, median min | 23.9 | 22.4 |
| Portal; Nether entered | 10; 9 | 10; 9 |

| Deaths by kind | e40c14 | main-t72c |
| --- | --- | --- |
| zombie | 17 | 23 |
| skeleton | 17 | 19 |
| lava | 10 | 16 |
| spider | 8 | 5 |
| other | 4 | 5 |
| fall | 6 | 5 |
| water | 1 | 5 |
| magma cube | 7 | 4 |
| creeper | 4 | 3 |
| hoglin | 3 | 3 |
| piglin | 3 | 3 |
| fire | 3 | 2 |
| witch | 1 | 2 |
| wither | 2 | 1 |
| warden | 0 | 1 |
| drowned | 0 | 1 |

| Stuck minutes by cause (causes.py; official and missed) | e40c14 | main-t72c |
| --- | --- | --- |
| deep water | 233 | 255 |
| no pickaxe below | 103 | 131 |
| others | 99 | 84 |
| prepare, others | 60 | 71 |
| no pickaxe above | 12 | 67 |
| home refused | 12 | 46 |
| prepare, no step | 80 | 42 |
| fortress, others | 33 | 38 |
| walk | 28 | 36 |
| flooded cave | 190 | 12 |
| hoglin | 72 | 9 |
| way in | 10 | 3 |
| bare over portal | 37 | 3 |
| gravel | 85 | 0 |
| idle by the fortress | 24 | 0 |

**Lines of rows that acted** (lines, and games in brackets; those not in the others first; lines that only tell what was seen are left out):

F-22c135i 3 (1) **new**; F-22c162 74748 (10) **new**; F-25c4dn1 2 (2) **new**; F-25c4en 566 (10) **new**; F-25c4er 231 (9) **new**; F-25c4ey 119 (10) **new**; F-25c4ey1 519 (10) **new**; F-25c4fb 34 (6) **new**; F-25c4fc 166 (9) **new**; F-25c4ff 54 (9) **new**; F-25c4fn 117 (10) **new**; F-25c4fr 14 (7) **new**; F-25c4fs 26 (10) **new**; F-25c4fu 38 (5) **new**; F-25c6i11 51 (7) **new**; F-25c6i12 185 (10) **new**; F-25c6i3f4 1 (1) **new**; F-25c6i5 20 (4) **new**; F-25c6i7 2598 (1) **new**; F-25c6i8 4 (1) **new**; F-25c6j7a 393 (8) **new**; F-25c6k13 13 (2) **new**; F-25c6k15a 228 (9) **new**; F-25c6k16 4434 (10) **new**; F-25c6k16a 8 (4) **new**; F-25c6k16d 3 (3) **new**; F-25c6k18 27 (7) **new**; F-25c6k20 2 (2) **new**; F-25c6k21 1 (1) **new**; F-25c6k22 9 (6) **new**; F-25c6k23 312 (10) **new**; F-25c6k24 190 (10) **new**; F-25c6k24a 65 (10) **new**; F-25c6k24b 3 (2) **new**; F-25c6k24d 32 (6) **new**; F-25c6k24f 17 (5) **new**; F-25c6k26 35 (8) **new**; F-25c6k6a 1 (1) **new**; F-25c6k7b 271 (9) **new**; F-25c6m 19 (9) **new**; F-25c6n10 74 (5) **new**; F-25c6n11 16161 (8) **new**; F-25c6n5d 2 (2) **new**; F-25c6n9 49 (9) **new**; F-25c6p4 137 (7) **new**; F-25c6p5 42 (8) **new**; F-25c6r 888 (3) **new**; F-25c6v 1194 (7) **new**; E-07e2 15 (5); E-07e5 17 (8); F-22c130 1794 (10); F-22c131 16621 (10); F-22c134a1 23 (4); F-22c135 18858 (10); F-22c135a 649 (10); F-22c135c 782 (10); F-22c135d 855 (10); F-22c135f 51 (7); F-22c135i1 101 (9); F-22c135j1 125490 (10); F-22c135j2 25830 (10); F-22c158 10 (10); F-22c90 1619 (10); F-25c4at1 210 (10); F-25c4at2 210 (10); F-25c4bx2 5 (3); F-25c4cr2 3 (2); F-25c4cr3 236 (9); F-25c4dh7 25 (8); F-25c4di1h 27 (4); F-25c4do1 27 (7); F-25c4do2 36 (10); F-25c4dq 41 (10); F-25c4dr 35 (5); F-25c4ds 16 (3); F-25c4du1 138 (2); F-25c4dv 26 (5); F-25c4dy 282 (10); F-25c4dz 4 (2); F-25c4ea 216 (10); F-25c4eb 103 (10); F-25c4ec 13 (4); F-25c4ee 110 (5); F-25c4eg 208 (10); F-25c4ej 2186 (10); F-25c6f 10 (2); F-25c6h1 67 (10); F-25c6h1c 55 (10); F-25c6i 323 (8); F-25c6i3 439 (10); F-25c6i3a 2809 (10); F-25c6i3c 25 (2); F-25c6j1 3451 (9); F-25c6j2 32 (2); F-25c6j3 33 (8); F-25c6j5 196 (10); F-25c6j5b 17 (4); F-25c6j6 71 (10); F-25c6j7 24 (5); F-25c6k 210 (10); F-25c6k1 4747 (10); F-25c6k10 17 (5); F-25c6k11 3236 (10); F-25c6k3 40 (9); F-25c6k3i 644 (2); F-25c6k3j 68480 (10); F-25c6k4 75 (6); F-25c6k5 67 (10); F-25c6k6 239 (10); F-25c6k7 101 (10); F-25c6l4 9 (5); F-25c6l4b 253 (9); F-25c6l5 104 (10); F-25c6m2 79 (9); F-25c6n 16 (6); F-25c6n5 12 (3); F-25c6n5b 829 (9); F-25c6n5c 4 (2); F-25c6n6 1820 (5); F-25c6n8 491 (4); F-25c6p 246 (8); F-25c6p1 72 (8); F-25c6p2 495 (9); F-25c6q1 213 (10); F-25c6q2 111 (4); F-25c6q3 332 (10); F-25c6q6 7812 (10); F-25c6r1 6 (1); F-25c6y 136 (10); F-27a9 2 (2)

**Left out as only telling what was seen,** lines by row: F-25c4ea 150562, F-25c6j8 99582, F-32b1 14430, F-22c131 7668, F-25c4ej 1410, E-40t 270, F-25c6k13 161, F-25c6k3 117, E-40u 54, F-25c6j 54, F-25c6k8 47, F-25c6i 44, F-25c6k8b 1

| Seed | e40c14: stuck, deaths | main-t72c: stuck, deaths |
| --- | --- | --- |
| 101 | 85, 7 | 103, 9 |
| 202 | 176, 8 | 34, 8 |
| 20261030 | 102, 5 | 36, 4 |
| 303 | 153, 6 | 66, 8 |
| 31102026 | 30, 2 | 108, 3 |
| 404 | 86, 11 | 30, 20 |
| 505 | 314, 7 | 163, 11 |
| 606 | 113, 14 | 47, 10 |
| 707 | 64, 14 | 18, 15 |
| 8675309 | 61, 12 | 253, 10 |

**Twice as bad as every one beside it, to be read by hand:** water, no pickaxe above, home refused
