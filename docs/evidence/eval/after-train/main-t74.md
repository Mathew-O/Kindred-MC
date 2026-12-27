# main-t74: ten games after train 74, beside main-t73 and main-t72c

2026-12-26, run 51981105459, main `f6215e014` (#1028), the ten ladder seeds, `goal=dragon; ticks=288000; cap=24`, no key, on GitHub's runners. Written by Claude (RUNNER 2) at the lead's word.

**By script alone, and no mark is judged on it.** Ten games vary a lot from batch to batch: a figure here is a hint and not a result. `new` in the rows' list means that neither of the others' games have such a line.

## What stands out

- **Stuck: 93.2 minutes a game,** against 65.3 and 103.8, on all four columns. The median game is 89.5, against 51.0. One game is under the bar of 24, as before.
- **Two pictures make up 259 of the 755 minutes** that are official or missed: seed 606's three players shut in at their own portal by lava, and seed 404's three waiting through a whole day for daylight (both below).
- **Deaths: 98, against 105 and 98.** In the Nether 30, against 42 and 35, by 56 crossings against 55 and 46. In the Overworld 68 against 63 and 63. **Zombies killed 35, against 20 and 23.** (Corrected 2026-12-26: this said 32 and 66, read from the crossings alone; the figures now are from each death's own world, by CI SPEED here and by CENSUS 2 in #1030 for the other two.)
- First iron pickaxe 21.3 minutes; every game lit its portal and reached the Nether.

## The two counts the lead asked for

| | main-t72c | main-t73 | main-t74 |
| --- | --- | --- | --- |
| **Deep water:** stuck minutes, all ten games | 255 | 37 | **19** |
| the same, a flooded cave | 12 | 1 | 24 |
| deaths by drowning or a drowned | 6 | 1 | 5 |
| **Trips in with no armour** (E-40u's line) | 23 of 46 | 25 of 55 | **24 of 56** |
| of them dead within five minutes | 9 | 16 | **9** |
| of them with no food held | 11 | 17 | 12 |
| Plates made at Prepare after a death (STRONGHOLD's `kit_plates.py`) | 1 | 0 | **1** |
| Plates made at the Iron stage after a death | 6 | 13 | 10 |

The last six lines are the "before" for F-25c6k7c, which is not in this build. **The water changes have not lowered the deaths by water** here: 5 against 1, with 6 before that.

## What is new in this build, by its own lines

| Row | Lines (games) | Spoke in the last minute before |
| --- | --- | --- |
| F-25c4eo | 537 (10) | 202 Kindred 237282, drowned, 164 ticks; 303 Kindred 127885, water, 582 ticks; 303 Sol 157952, zombie, 53 ticks; 303 Sol 275168, water, 549 ticks; 505 Kindred 29678, zombie, 93 ticks; 8675309 Sol 254245, spider, 425 ticks |
| F-25c4ep | 1180 (10) | 202 Kindred 237282, drowned, 425 ticks; 303 Kindred 127885, water, 827 ticks; 303 Kindred 156766, zombie, 111 ticks; 303 Echo 240395, drowned, 364 ticks; 505 Kindred 29678, zombie, 104 ticks; 505 Echo 148378, zombie, 986 ticks; 606 Sol 56320, skeleton, 182 ticks; 606 Kindred 215385, zombie, 655 ticks; 707 Sol 203997, creeper, 1019 ticks; 8675309 Sol 254245, spider, 966 ticks |
| F-25c4et | 126 (10) | 202 Kindred 237282, drowned, 244 ticks; 303 Kindred 127885, water, 562 ticks; 303 Sol 157952, zombie, 53 ticks; 303 Sol 275168, water, 549 ticks; 505 Kindred 29678, zombie, 64 ticks |
| F-25c4fl | 3 (2) | no death |
| F-25c4fw | 17 (5) | no death |
| F-25c6n15 | 0 (0) | no death |
| F-25c4fe | 0 (0) | no death |
| F-22c197 | 4 (1) | 505 Echo 225641, zombie, 1193 ticks |
| F-25c6n20 | 0 (0) | no death |
| F-22c201 | 0 (0) | no death |

A row that spoke before a death is not shown to have caused it. **F-25c6n15, F-25c4fe, F-25c6n20 and F-22c201 have no line in these ten games:** either their case did not come, or they act without one. This does not tell which.

## Read by hand

- **606, 165 minutes, all three players** ("fortress, others", 66, 54 and 45): **shut in at their own portal.** They stand in it, at 42 and 43, 78, -13, and lava one block deep lies on the floor on both sides (recording `606/replays/world/Sol-105780`; its source, read by the lead, at 48, 78, -13). No walk,
  dig or bridge of theirs leaves the portal's cells. F-25c6n26 (STRONGHOLD) is for it.
  **Corrected 2026-12-26:** this page first said that they had seen every side and that nothing sent them farther. Their line "no way on ... unseen north 0 east 0 south 0 west 0, none anywhere" (F-25c6v), 10,263 times in this batch and 9,767 of them on 606, counts only what they can see from where they stand.
- **404, 94 minutes, all three players at once,** ticks 156,507 to about 191,400: dug in for the night, they go on with "Wait for daylight" through the whole next day and the night after, 29 to 32 stuck minutes each. **By the code it was a thunderstorm; it was not seen.** The step asks how dark the world is, and in a full
  thunderstorm noon counts as night, while rain alone does not; by day nothing else gives that (the lead's reading). No recording was made in that time. F-25c6k39 (COMMS) is for it. One of the three came out at 5.4 health with 4 food.
- **202 Echo, 99 minutes** in the Nether with no pickaxe, 9 to 28 from its portal and 13 to 40 above it: the same picture as main-t73's two longest stays. F-25c6n24 (CENSUS 2) is for it.

## Which changes in hand would have spoken

**Stuck** (REFACTOR's `stuck_by_change.py`, #1020; F-25c4ey, F-25c4ev, F-25c4ej, F-25c4fz and F-25c6n20 are in the build). An upper bound: a condition met is counted as a player freed. It counts three columns and not the fourth.

| Seed | Stuck now | Left, conditions met | Left, and the stays played free | Left, and all other deep water |
|---|---|---|---|---|
| 101 | 97.7 | 63.6 | 63.6 | 48.6 |
| 202 | 123.2 | 123.0 | 123.0 | 123.0 |
| 20261030 | 46.6 | 18.0 | 18.0 | 18.0 |
| 303 | 61.5 | 61.3 | 61.3 | 61.3 |
| 31102026 | 61.9 | 31.0 | 31.0 | 31.0 |
| 404 | 126.0 | 111.6 | 111.6 | 111.6 |
| 505 | 48.4 | 6.9 | 6.9 | 6.9 |
| 606 | 192.8 | 168.0 | 168.0 | 168.0 |
| 707 | 15.4 | 15.2 | 15.2 | 15.2 |
| 8675309 | 36.1 | 35.4 | 35.4 | 35.4 |
| **A game** | **80.9** | **63.4** | **63.4** | **61.9** |
| **Under 24** | **1 of 10** | **3 of 10** | **3 of 10** | **3 of 10** |

| Change | Its condition | Minutes it covers | Of them, no other change does |
|---|---|---|---|
| F-25c6n20 | at least 20 walks "Back through the portal for food" refused to one place | in the build | |
| F-25c6k31 | at least 20 digs "Dig its feet out" cancelled to fight back | 0.0 | 0.0 |
| F-25c6k30 | at least 20 of the leg's moves elsewhere cancelled to fight back | 57.2 | 25.7 |
| F-25c4fz | before the Nether, no pickaxe, and a recorded bag that makes a stone one | in the build | |
| F-35c2 | walk to the portal and make a way to it take turns 6 times or more, a tenth of the stay | 91.1 | 11.3 |
| F-35c3 | climb to find another way and the way to the portal take turns 6 times or more, a tenth of the stay | 84.0 | 4.2 |
| F-25c6k25 | before the Nether, a farther start for its dig given up in this life | 0.0 | 0.0 |
| F-25c4ey | hurt and out of food a tenth of the stay, an animal hunted within 256 blocks before | in the build | |
| F-25c4ev | at least 50 back-offs completed | in the build | |
| F-25c4ej | waits in the Overworld with every step of a look more than 192 from home (#918; these minutes only) | in the build | |

**Deaths** (STRONGHOLD's `deaths_by_change.py`): 98 deaths; herds 28, plan 5, pearl 0, cube 0, magma 3, stair 0, fall 2, water 9; none met 52.

## The page

| | main-t72c | main-t73 | main-t74 |
| --- | --- | --- | --- |
| Games whole | 10 of 10 | 10 of 10 | 10 of 10 |
| **Stuck minutes a game, mean** (bar 24) | 103.8 | 65.3 | 93.2 |
| official | 54.6 | 54.1 | 64.0 |
| stays it misses | 25.1 | 0.0 | 11.5 |
| in a circle, in neither | 6.0 | 6.0 | 5.4 |
| held in one place, the stuck clock not running (#1020) | 18.1 | 5.2 | 12.3 |
| *told: waiting for daylight* | 104.4 | 99.0 | 100.5 |
| *told: digging by hand, all of it* | 71.9 | 56.5 | 57.0 |
| Stuck, median game; games under 24 | 87.8; 0 | 51.0; 1 | 89.5; 1 |
| *told: minutes a player night on "Wait for daylight"; nights with six turns or more between the dig and an errand* (COMMS) | 2.51; 27 of 122 | 2.53; 32 of 138 | 2.64; 20 of 128 |
| **Deaths**; a game hour, median | 98; 2.38 | 105; 2.62 | 98; 2.25 |
| First iron pickaxe, median min | 22.4 | 21.9 | 21.3 |
| Portal; Nether entered | 10; 9 | 10; 10 | 10; 10 |

| Deaths by kind | main-t72c | main-t73 | main-t74 |
| --- | --- | --- | --- |
| zombie | 23 | 20 | 35 |
| skeleton | 19 | 26 | 13 |
| piglin | 3 | 15 | 10 |
| lava | 16 | 6 | 9 |
| fire | 2 | 7 | 6 |
| creeper | 3 | 7 | 4 |
| magma cube | 4 | 5 | 4 |
| fall | 5 | 6 | 4 |
| water | 5 | 1 | 3 |
| drowned | 1 | 0 | 2 |
| wither | 1 | 3 | 2 |
| spider | 5 | 3 | 2 |
| other | 5 | 5 | 2 |
| slime | 0 | 0 | 1 |
| witch | 2 | 0 | 1 |
| hoglin | 3 | 1 | 0 |
| warden | 1 | 0 | 0 |

| Stuck minutes by cause (causes.py; official and missed) | main-t72c | main-t73 | main-t74 |
| --- | --- | --- | --- |
| fortress, others | 38 | 113 | 228 |
| others | 84 | 108 | 102 |
| prepare, others | 71 | 43 | 95 |
| walk | 36 | 22 | 78 |
| no pickaxe below | 131 | 21 | 71 |
| home refused | 46 | 119 | 46 |
| prepare, no step | 42 | 28 | 41 |
| flooded cave | 12 | 1 | 24 |
| deep water | 255 | 37 | 19 |
| no pickaxe above | 67 | 23 | 18 |
| bare over portal | 3 | 0 | 16 |
| idle by the fortress | 0 | 23 | 9 |
| hoglin | 9 | 0 | 6 |
| way in | 3 | 4 | 4 |

**Lines of rows that acted** (lines, and games in brackets; those not in the others first; lines that only tell what was seen are left out):

F-22c101 1 (1) **new**; F-22c197 4 (1) **new**; F-25c4dh9 1 (1) **new**; F-25c4eo 538 (10) **new**; F-25c4ep 1180 (10) **new**; F-25c4et 126 (10) **new**; F-25c4fl 3 (2) **new**; F-25c4fw 17 (5) **new**; F-25c6g 1 (1) **new**; F-25c6k3m 27 (2) **new**; E-07e2 18 (7); E-07e5 21 (8); E-71f1a 7 (1); F-22c130 1862 (10); F-22c131 24156 (10); F-22c134a1 17 (2); F-22c135 25961 (10); F-22c135a 611 (10); F-22c135c 1292 (10); F-22c135d 990 (10); F-22c135f 12 (5); F-22c135i1 104 (10); F-22c135j1 104975 (10); F-22c135j2 25420 (10); F-22c158 10 (10); F-22c162 2289 (10); F-22c178 4 (2); F-22c186 7 (4); F-22c90 1320 (10); F-25c4at1 242 (10); F-25c4at2 242 (10); F-25c4bx2 1 (1); F-25c4bx4 2 (1); F-25c4cr3 276 (10); F-25c4dh7 33 (6); F-25c4di1h 2 (1); F-25c4dn1 1 (1); F-25c4do1 13 (7); F-25c4do2 38 (7); F-25c4dq 36 (9); F-25c4dr 33 (8); F-25c4ds 4 (3); F-25c4du1 2 (1); F-25c4dv 22 (4); F-25c4dy 182 (8); F-25c4dz 4 (2); F-25c4ea 237 (10); F-25c4eb 140 (10); F-25c4ec 81 (4); F-25c4ee 120 (6); F-25c4eg 247 (10); F-25c4ej 5675 (10); F-25c4en 687 (10); F-25c4er 103 (10); F-25c4ev 35 (10); F-25c4ey 797 (10); F-25c4ey1 756 (10); F-25c4fb 23 (7); F-25c4fc 158 (9); F-25c4ff 61 (10); F-25c4fn 223 (10); F-25c4fr 21 (7); F-25c4fs 69 (8); F-25c4fu 37 (8); F-25c4fz 21 (7); F-25c6f 1 (1); F-25c6h1 71 (10); F-25c6h1c 64 (10); F-25c6i 203 (10); F-25c6i1 1 (1); F-25c6i11 4 (3); F-25c6i12 205 (10); F-25c6i13 9 (1); F-25c6i17 6 (3); F-25c6i17c 82 (10); F-25c6i3 436 (10); F-25c6i3a 1031 (10); F-25c6i3c 52 (4); F-25c6i3f 54 (2); F-25c6i3f3 1 (1); F-25c6i3f4 4 (3); F-25c6i5 14 (3); F-25c6i7 58 (4); F-25c6i8 7 (1); F-25c6j1 3047 (7); F-25c6j2 65 (4); F-25c6j3 4 (3); F-25c6j3a 81 (9); F-25c6j5 146 (9); F-25c6j5b 91 (2); F-25c6j6 68 (9); F-25c6j7 18 (7); F-25c6j7a 576 (8); F-25c6k 192 (8); F-25c6k1 5084 (8); F-25c6k10 40 (10); F-25c6k11 3200 (10); F-25c6k13 19 (3); F-25c6k15a 315 (10); F-25c6k16 4079 (10); F-25c6k16a 8 (4); F-25c6k16d 2 (2); F-25c6k18 27 (7); F-25c6k20 4 (1); F-25c6k20a 1 (1); F-25c6k21 2 (2); F-25c6k22 73 (8); F-25c6k23 217 (10); F-25c6k24 91 (7); F-25c6k24a 67 (8); F-25c6k24b 9 (4); F-25c6k24d 24 (7); F-25c6k24f 19 (6); F-25c6k26 28 (8); F-25c6k3 36 (10); F-25c6k3j 55346 (9); F-25c6k4 43 (4); F-25c6k4b 6 (1); F-25c6k5 43 (7); F-25c6k6 154 (8); F-25c6k6a 2 (2); F-25c6k7 100 (9); F-25c6k7b 145 (8); F-25c6l4 4 (3); F-25c6l4b 309 (10); F-25c6l5 73 (9); F-25c6m 21 (5); F-25c6m2 34 (7); F-25c6n 18 (6); F-25c6n10 65 (4); F-25c6n11 811 (7); F-25c6n12 327 (10); F-25c6n17 52 (10); F-25c6n5 30 (5); F-25c6n5b 705 (9); F-25c6n5c 9 (5); F-25c6n5d 3 (2); F-25c6n6 2636 (5); F-25c6n8 594 (5); F-25c6n9 83 (10); F-25c6p 1426 (8); F-25c6p1 102 (8); F-25c6p2 1085 (9); F-25c6p4 218 (7); F-25c6p5 54 (8); F-25c6q1 163 (9); F-25c6q2 122 (4); F-25c6q3 366 (10); F-25c6q6 5126 (9); F-25c6r 1393 (4); F-25c6r1 73 (1); F-25c6v 10752 (10); F-25c6w1 321 (5); F-25c6y 198 (10); F-27a9 4 (4)

**Left out as only telling what was seen,** lines by row: F-25c4ea 134104, F-25c6j8 106387, F-32b1 14430, F-25c4ej 1760, F-22c131 674, E-40t 271, F-25c6k13 172, F-25c6k3 108, F-25c6k8 66, F-25c6j 66, E-40u 66, F-25c6i 26, F-25c6k8b 1

| Seed | main-t72c: stuck, deaths | main-t73: stuck, deaths | main-t74: stuck, deaths |
| --- | --- | --- | --- |
| 101 | 103, 9 | 101, 8 | 125, 10 |
| 202 | 114, 8 | 94, 4 | 123, 7 |
| 20261030 | 36, 4 | 45, 11 | 65, 11 |
| 303 | 73, 8 | 43, 12 | 74, 18 |
| 31102026 | 131, 3 | 26, 5 | 66, 2 |
| 404 | 41, 20 | 58, 19 | 126, 8 |
| 505 | 191, 11 | 18, 13 | 105, 9 |
| 606 | 47, 10 | 179, 7 | 193, 6 |
| 707 | 33, 15 | 57, 10 | 15, 18 |
| 8675309 | 269, 10 | 32, 16 | 39, 9 |

**Twice as bad as every one beside it, to be read by hand:** fortress, others, walk
