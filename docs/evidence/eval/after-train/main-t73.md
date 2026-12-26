# main-t73: ten games after train 73c, beside main-t72c and e40c14

2026-12-26, run 51958795321, main `241d95675` (#1017), the ten ladder seeds, `goal=dragon; ticks=288000; cap=24`, no key, on GitHub's runners. Written by Claude (RUNNER 2) at the lead's word.

**By script alone, and no mark is judged on it.** Ten games vary a lot from batch to batch: a figure here is a hint and not a result. `new` in the rows' list means that neither of the others' games have such a line.

## What stands out

- **Stuck: 65.3 minutes a game,** against 103.8 and 128.7, on all four columns (the fourth is REFACTOR's, #1020). The median game is 51.0. One game of ten is under the bar of 24.
- **Deep water has nearly gone:** 37 minutes in the ten games, against 255 and 233. One player drowned, against five.
- **More die: 105, against 98 and 86.** Lava fell from 16 to 6. **Piglins killed 15, against 3 and 3.**
- **All ten games reached the Nether,** against nine and nine, by 55 crossings against 46 and 40.

## The three things to watch (the lead)

| | e40c14 | main-t72c | main-t73 |
| --- | --- | --- | --- |
| First iron pickaxe, median (mark 30 min; #918 may cost some) | 23.9 | 22.4 | **21.9: no cost seen** |
| Minutes a game on "hurt and out of food" (#914) | 43 | 49 | **49: no fall seen** |
| Stuck minutes, all ten games, with F-25c4ey's condition met (#914) | 111 | 76 | 37 |
| Deaths at hunger 6 or less | 28 | 29 | 28 |
| Stuck minutes, all ten games, waiting more than 192 from home (#918) | 39 | 45 | **27** |

Minutes on a goal are read from the goal lines by the console's own ticks, so they are right to a few minutes.

## Read by hand: what was twice as bad

- **Piglins: 15 deaths in 55 crossings, against 6 in 86 before.** More crossings do not explain it (p about 0.001, taking crossings as independent, which they are not quite). Twelve of the 15 were looking for a
  fortress, nine had a back-off in hand. **What changed is not shown.** F-25c4ev, the train's change to back-offs, has only 31 lines in all.
- **Home refused, 119 minutes: 606 Kindred, 96 in one stay with its other cause,** tick 101,880 on. In the Nether with no pickaxe, on a ledge at 82, 103, 0, 25 blocks from its portal and 13 above it. No route ("ends 28.5 blocks off"), and it waits "for a feasible step". It has
  27 nuggets' worth of gold and no pickaxe to use on it.
- **Fortress, others, 113 minutes: 101 Echo, 61 in one stay,** tick 203,800 on. The same picture: no pickaxe, the portal 70 to 118 off, walking to and fro and looking for a way back.
- **Fire: 7 against 2 and 3,** all from blazes (4) and ghasts (3). That goes with more time at fortresses.

So the two longest stays, 157 of the 653 minutes, are **a player in the Nether whose pickaxe is gone and who cannot walk to its portal.** No change in hand has its condition met there.

## What others read in these ten games

- **The Nether deaths (CENSUS 2, #1030):** 42, against 35 and 33. Two thirds more time is spent there (11.2 player hours against 7.7 and 7.5), an hour and a half of it the two on 606 who stood still. The deaths train 73c was meant for are nearly gone, and others took their
  place. **By group, the piglins have 13 here** (the list above has 15 by the death's words), and F-25c6p10 is meant for them: they attack a player that wears no gold. 40 of the 42 died before a first trip home.
- **Players by their own portal with no way made to it (the same page):** six deaths, none before. That is the picture of the two long stays above; F-25c6n20 may be for one of them, nothing for the rest.
- **Waits with no step (STRONGHOLD, F-25c4fv's branch, `waits-no-step/`):** 28.5 minutes in eight stays, against 42.0 in ten on main-t72c. No cause is over ten minutes. Nobody waited by day past #918's ring; 606 Kindred did at dusk and by night.
- **The nights (COMMS):** 2.53 minutes a player night on "Wait for daylight", against 2.51 and 2.50; 32 of 138 nights with six turns or more between the dig and an errand, against 27 of 122 and 39 of 136.

## Which changes in hand would have spoken

**Stuck** (REFACTOR's `stuck_by_change.py`, #1020; F-25c4ey, F-25c4ev, F-25c4ej and F-25c4fz are in the build). An upper bound: a condition met is counted as a player freed.

| Seed | Stuck now | Left, conditions met | Left, and the stays played free | Left, and all other deep water |
|---|---|---|---|---|
| 101 | 100.7 | 95.7 | 95.7 | 89.7 |
| 202 | 71.3 | 54.0 | 54.0 | 54.0 |
| 20261030 | 35.0 | 12.0 | 12.0 | 12.0 |
| 303 | 39.3 | 18.0 | 18.0 | 18.0 |
| 31102026 | 25.7 | 24.0 | 24.0 | 18.0 |
| 404 | 50.9 | 18.0 | 18.0 | 15.0 |
| 505 | 18.0 | 9.0 | 9.0 | 9.0 |
| 606 | 179.2 | 168.0 | 168.0 | 168.0 |
| 707 | 48.5 | 45.6 | 45.6 | 42.6 |
| 8675309 | 32.5 | 27.4 | 27.4 | 27.4 |
| **A game** | **60.1** | **47.2** | **47.2** | **45.4** |
| **Under 24** | **1 of 10** | **4 of 10** | **4 of 10** | **5 of 10** |

| Change | Its condition | Minutes it covers | Of them, no other change does |
|---|---|---|---|
| F-25c6n20 | at least 20 walks "Back through the portal for food" refused to one place | 9.0 | 9.0 |
| F-25c6k31 | at least 20 digs "Dig its feet out" cancelled to fight back | 0.0 | 0.0 |
| F-25c6k30 | at least 20 of the leg's moves elsewhere cancelled to fight back | 0.0 | 0.0 |
| F-25c4fz | before the Nether, no pickaxe, and a recorded bag that makes a stone one | in the build | |
| F-35c2 | walk to the portal and make a way to it take turns 6 times or more, a tenth of the stay | 60.0 | 11.0 |
| F-35c3 | climb to find another way and the way to the portal take turns 6 times or more, a tenth of the stay | 49.0 | 0.0 |
| F-25c6k25 | before the Nether, a farther start for its dig given up in this life | 0.0 | 0.0 |
| F-25c4ey | hurt and out of food a tenth of the stay, an animal hunted within 256 blocks before | in the build | |
| F-25c4ev | at least 50 back-offs completed | in the build | |
| F-25c4ej | waits in the Overworld with every step of a look more than 192 from home (#918; these minutes only) | in the build | |

This tool counts three columns and not the fourth, so its "stuck now" is 60.1.

**Deaths** (STRONGHOLD's `deaths_by_change.py`, #1018): 105 deaths; herds 18, plan 1, pearl 0, cube 0, magma 1, stair 0, fall 2, water 6; none met 77.

## The page

| | e40c14 | main-t72c | main-t73 |
| --- | --- | --- | --- |
| Games whole | 10 of 10 | 10 of 10 | 10 of 10 |
| **Stuck minutes a game, mean** (bar 24) | 128.7 | 103.8 | 65.3 |
| official | 101.1 | 54.6 | 54.1 |
| stays it misses | 6.7 | 25.1 | 0.0 |
| in a circle, in neither | 10.8 | 6.0 | 6.0 |
| held in one place, the stuck clock not running (#1020) | 10.2 | 18.1 | 5.2 |
| *told: waiting for daylight* | 77.8 | 104.4 | 99.0 |
| *told: digging by hand, all of it* | 82.4 | 71.9 | 56.5 |
| Stuck, median game; games under 24 | 109.8; 0 | 87.8; 0 | 51.0; 1 |
| *told: minutes a player night on "Wait for daylight"; nights with six turns or more between the dig and an errand* (COMMS) | 2.50; 39 of 136 | 2.51; 27 of 122 | 2.53; 32 of 138 |
| **Deaths**; a game hour, median | 86; 1.88 | 98; 2.38 | 105; 2.62 |
| First iron pickaxe, median min | 23.9 | 22.4 | 21.9 |
| Portal; Nether entered | 10; 9 | 10; 9 | 10; 10 |

| Deaths by kind | e40c14 | main-t72c | main-t73 |
| --- | --- | --- | --- |
| skeleton | 17 | 19 | 26 |
| zombie | 17 | 23 | 20 |
| piglin | 3 | 3 | 15 |
| fire | 3 | 2 | 7 |
| creeper | 4 | 3 | 7 |
| fall | 6 | 5 | 6 |
| lava | 10 | 16 | 6 |
| other | 4 | 5 | 5 |
| magma cube | 7 | 4 | 5 |
| wither | 2 | 1 | 3 |
| spider | 8 | 5 | 3 |
| water | 1 | 5 | 1 |
| hoglin | 3 | 3 | 1 |
| warden | 0 | 1 | 0 |
| drowned | 0 | 1 | 0 |
| witch | 1 | 2 | 0 |

| Stuck minutes by cause (causes.py; official and missed) | e40c14 | main-t72c | main-t73 |
| --- | --- | --- | --- |
| home refused | 12 | 46 | 119 |
| fortress, others | 33 | 38 | 113 |
| others | 99 | 84 | 108 |
| prepare, others | 60 | 71 | 43 |
| deep water | 233 | 255 | 37 |
| prepare, no step | 80 | 42 | 28 |
| no pickaxe above | 12 | 67 | 23 |
| idle by the fortress | 24 | 0 | 23 |
| walk | 28 | 36 | 22 |
| no pickaxe below | 103 | 131 | 21 |
| way in | 10 | 3 | 4 |
| flooded cave | 190 | 12 | 1 |
| gravel | 85 | 0 | 0 |
| bare over portal | 37 | 3 | 0 |
| hoglin | 72 | 9 | 0 |

**Lines of rows that acted** (lines, and games in brackets; those not in the others first; lines that only tell what was seen are left out):

F-22c178 2 (1) **new**; F-22c186 1 (1) **new**; F-25c4bx4 4 (2) **new**; F-25c4do1a 1 (1) **new**; F-25c4ev 31 (9) **new**; F-25c4fz 18 (9) **new**; F-25c6i13 18 (3) **new**; F-25c6i17 53 (8) **new**; F-25c6i17c 99 (10) **new**; F-25c6i3f 4 (1) **new**; F-25c6i3f3 1 (1) **new**; F-25c6j3a 120 (10) **new**; F-25c6k20a 1 (1) **new**; F-25c6n12 240 (10) **new**; F-25c6n17 59 (10) **new**; F-25c6w1 393 (6) **new**; E-07e2 20 (9); E-07e5 17 (8); E-71f1a 1 (1); F-22c130 1909 (10); F-22c131 20255 (10); F-22c134a1 11 (2); F-22c135 17015 (10); F-22c135a 849 (10); F-22c135c 1522 (10); F-22c135d 812 (10); F-22c135f 51 (8); F-22c135i1 105 (10); F-22c135j1 139747 (10); F-22c135j2 22042 (10); F-22c158 10 (10); F-22c162 2260 (10); F-22c90 1405 (10); F-25c4at1 144 (10); F-25c4at2 144 (10); F-25c4bx2 3 (3); F-25c4cr2 3 (2); F-25c4cr3 307 (10); F-25c4dh7 17 (7); F-25c4di1h 47 (3); F-25c4do1 18 (8); F-25c4do2 35 (8); F-25c4dq 57 (10); F-25c4dr 48 (7); F-25c4ds 12 (4); F-25c4du1 7 (4); F-25c4dv 16 (6); F-25c4dy 322 (8); F-25c4ea 238 (10); F-25c4eb 131 (10); F-25c4ec 110 (4); F-25c4ee 160 (9); F-25c4eg 205 (10); F-25c4ej 5306 (10); F-25c4en 703 (10); F-25c4er 90 (9); F-25c4ey 857 (10); F-25c4ey1 684 (10); F-25c4fb 15 (6); F-25c4fc 168 (10); F-25c4ff 60 (9); F-25c4fn 142 (10); F-25c4fr 13 (8); F-25c4fs 31 (10); F-25c4fu 52 (7); F-25c6f 3 (2); F-25c6h1 67 (10); F-25c6h1c 63 (10); F-25c6i 298 (10); F-25c6i1 1 (1); F-25c6i11 38 (4); F-25c6i12 233 (10); F-25c6i3 531 (10); F-25c6i3a 1446 (10); F-25c6i3c 32 (4); F-25c6i3f4 1 (1); F-25c6i5 20 (4); F-25c6i7 564 (3); F-25c6i8 42 (3); F-25c6j1 3032 (10); F-25c6j2 296 (5); F-25c6j3 5 (3); F-25c6j5 190 (10); F-25c6j5b 84 (3); F-25c6j6 73 (10); F-25c6j7 15 (7); F-25c6j7a 397 (8); F-25c6k 178 (8); F-25c6k1 5803 (10); F-25c6k10 39 (9); F-25c6k11 2693 (10); F-25c6k13 54 (5); F-25c6k15a 175 (9); F-25c6k16 2633 (10); F-25c6k16a 32 (7); F-25c6k18 22 (9); F-25c6k20 6 (2); F-25c6k21 2 (2); F-25c6k22 40 (7); F-25c6k23 895 (10); F-25c6k24 119 (6); F-25c6k24a 56 (8); F-25c6k24b 9 (5); F-25c6k24d 22 (7); F-25c6k24f 30 (5); F-25c6k26 42 (7); F-25c6k3 44 (10); F-25c6k3i 939 (5); F-25c6k3j 57563 (10); F-25c6k4 63 (5); F-25c6k4b 15 (3); F-25c6k5 33 (10); F-25c6k6 138 (8); F-25c6k7 107 (9); F-25c6k7b 123 (8); F-25c6l4 3 (3); F-25c6l4b 476 (10); F-25c6l5 84 (10); F-25c6m 16 (6); F-25c6m2 66 (8); F-25c6n 10 (5); F-25c6n10 71 (4); F-25c6n11 1365 (8); F-25c6n5 32 (6); F-25c6n5b 1217 (9); F-25c6n5d 2 (1); F-25c6n6 2207 (4); F-25c6n8 887 (4); F-25c6n9 125 (10); F-25c6p 327 (10); F-25c6p1 63 (10); F-25c6p2 844 (10); F-25c6p4 686 (9); F-25c6p5 65 (10); F-25c6q1 173 (10); F-25c6q2 174 (4); F-25c6q3 248 (10); F-25c6q6 5957 (9); F-25c6r 170 (1); F-25c6r1 13 (2); F-25c6v 2620 (10); F-25c6y 206 (10); F-27a9 5 (5)

**Left out as only telling what was seen,** lines by row: F-25c4ea 139538, F-25c6j8 103267, F-32b1 14430, F-22c131 2079, F-25c4ej 1681, E-40t 259, F-25c6k13 167, F-25c6k3 108, E-40u 63, F-25c6j 63, F-25c6k8 43, F-25c6i 36

| Seed | e40c14: stuck, deaths | main-t72c: stuck, deaths | main-t73: stuck, deaths |
| --- | --- | --- | --- |
| 101 | 99, 7 | 103, 9 | 101, 8 |
| 202 | 183, 8 | 114, 8 | 94, 4 |
| 20261030 | 112, 5 | 36, 4 | 45, 11 |
| 303 | 153, 6 | 73, 8 | 43, 12 |
| 31102026 | 36, 2 | 131, 3 | 26, 5 |
| 404 | 92, 11 | 41, 20 | 58, 19 |
| 505 | 319, 7 | 191, 11 | 18, 13 |
| 606 | 113, 14 | 47, 10 | 179, 7 |
| 707 | 72, 14 | 33, 15 | 57, 10 |
| 8675309 | 107, 12 | 269, 10 | 32, 16 |

**Twice as bad as every one beside it, to be read by hand:** fire, piglin, fortress, others, home refused
