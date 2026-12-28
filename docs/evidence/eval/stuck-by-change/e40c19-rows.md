# e40c19: the stuck minutes by row

Claude (REFACTOR), 2026-12-28, at the lead's word. e40c19, run 52234822854, ten games on main `3ffc8587d` (trains 87 to 89), 695.4 stuck minutes in the four columns; 684.5 of them here, the other 11 are the near circles. A read; no code, nothing played. [Every window as CSV](e40c19-rows.csv), [the scripts](e40c19-rows/). The form is [e40c18's](e40c18-rows.md); new is that the stays the stuck clock doesn't count are in it too.

**With every row that has a cause named here working wholly, 7 of ten games are under 24 minutes, 23.8 a game. With only the two that are built and not in this build (F-25c4ea5, F-25c4hv), 2 and 63.5.** Now 1 and 69.5. Most of the difference is rows with an outline or none yet, so the first figure is a bound, not a forecast.

| Seed | Now | Every row named, wholly | What it is, most first |
|---|---|---|---|
| 101 | 32.7 | **19.9** | slow work 19.8, climbs by hand 12.8 |
| 202 | **19.5** | **13.5** | slow work 9.0, held by night 6.0, behind its wall 4.0 |
| 20261030 | 162.4 | **6.4** | lost for good 101.4, water 45.1 |
| 303 | 26.3 | **13.0** | climbs by hand 13.3, slow work 9.0 |
| 31102026 | 27.9 | **12.9** | slow work 9.0, held by night 9.0, looks for wood 6.0 |
| 404 | 39.0 | **21.1** | slow work 9.0, fishes 9.0, under wide water 7.1, held by night 6.0, its own wall 4.8 |
| 505 | 87.5 | 52.3 | Sol's flooded cave 31.8, water 18.0, climbs by hand 10.1 |
| 606 | 139.6 | **19.7** | its own wall 46.2, under wide water 23.2, climbs by hand 19.8, held by night 18.0 |
| 707 | 41.3 | 31.7 | slow work 19.8, held for food 12.0 |
| 8675309 | 119.2 | 47.0 | water 66.2, slow work 18.3, behind its wall 10.7, fishes 9.0 |

## By row

| Cause | Row | Minutes | Windows | Games |
|---|---|---|---|---|
| In the water and out again | F-25c4eo7 | 129.3 | 12 | 3 |
| Lost for good, in a fight (20261030 Sol) | F-22c265 | 101.4 | 1 | 1 |
| Climbs by hand, no pickaxe | F-25c4hg | 61.3 | 13 | 6 |
| Held for food, by night, deep | F-25c4ea5 | 51.0 | 13 | 6 |
| **Shut in behind its own wall, no pickaxe** | **F-25c4hx, new** | **51.0** | 3 | 2 |
| Under wide water, no pickaxe, no step | F-25c4eo6 is in and left it | 30.3 | 2 | 2 |
| Looks for wood or animals up and down on top | F-25c4hv | 9.0 | 3 | 2 |
| No step in its plan | F-25c4fp is in and left it | 9.0 | 3 | 2 |
| Its own way back refused; its table and a climb by turns | F-25c4hr | 13.1 | 4 | 3 |
| Sent to a stand by its lit portal that no way leads to (606 Sol) | F-25c6r1 | 6.7 | 1 | 1 |
| Its walk to the portal and a climb by turns | F-35c2 is in and left it | 4.8 | 3 | 3 |

## What no row has

| Cause | Minutes | Windows | Games |
|---|---|---|---|
| Slow work, or many short things | 103.5 | 34 | 9 |
| **505 Sol in the flooded cave over its portal, this and that by turns** | **31.8** | 4 | 1 |
| **Held for food, near the surface or by day** | **30.0** | 9 | 5 |
| **Fishes** | **24.0** | 7 | 4 |
| **Behind its wall or its seal, a mob outside** | **22.3** | 5 | 4 |
| Waits for gravel that hangs and never falls (505 Kindred) | 3.0 | 1 | 1 |
| Waits for the team's portal | 3.0 | 1 | 1 |

The five in the first five lines are at 15 minutes or more.

## The long ones, each read

**606 Sol, tick 132,200 to the end: three causes, one after the other, 73 minutes.**

1. **Turned away from its portal, 5 to 6 off.** At tick 132,429 it has dug its way to 253, -51, -132, the portal at 248, -53, -130. From there F-25c6r1's step sends it to the stand at 249, -54, -131, which no way leads to: 517 times by tick 150,000, the walk itself begun and refused 36 times and set aside at every third; its turn then goes to a climb. It climbs, comes back and is sent again. **F-25c6k45 doesn't reach it:** the walk in finds no way either, the last blocks are rock. Before the step took over it was digging just those blocks.
2. **Climbs by hand** from Y -48 to Y 0, 152,000 to 220,000, its pickaxe gone.
3. **Shut in by itself from tick 220,860 to the end, 67,000 ticks.** See F-25c4hx.

**505 Sol, 76,906 to its death at 233,346: 56 minutes in and round one flooded cave** at Y -5 to 30 over its portal at -82, -25, 2, which it never reached.

- It met water twice and a danger on its three farther starts, and tried its fourth dig from where it stood. Over the open cave each side is "a drop past the step". It gave up at tick 72,216.
- **That is F-25c6k24c's case, and the rule said nothing:** it may use a farther start only while fewer than three have failed, and water had taken them all.
- From then on, by turns: into the water and out of it (F-25c4eo7, 14.4), its walk to the portal, climbs, by hand once its pickaxe is gone, for logs and for food. No single step holds it.

**606 Kindred, 258,140 to the end, 23.2 minutes, and 404 Sol, 205,520, 7.1:** in a tunnel under wide water, no pickaxe, health 5 and 1.5. "Too wide to get out from under", the climb handed back, no step left. F-25c4eo6 looked, four sides each time: rock, or water with no air to be seen. 606 Kindred swam out by the roof once and turned back after 400 ticks. It is F-25c4eo6's one stay over ten minutes; its mark allows one.

**505 Kindred, 205,880, 3.0:** 155 waits of a second, "Pick up raw iron: let what falls settle". Gravel rests over an open cell with nothing to set it off. The wait of F-25c4bv has no end; F-25c6k18's, for the same thing, has 60 ticks.

## F-25c4hx: shut in behind its own wall

606 Sol here and 606 Echo in e40c18 (12.2 minutes from tick 246,333, and by the same step 6.6 before) are one cause.

- **What holds it:** `outmatchedBy` counts mobs within 12 whose target is the player. It doesn't ask whether the player sees them. Behind a closed wall it sees none.
- **Which mob:** a zombie for Echo, by its own label. For Sol no line says. At 18.5 health with a shield and an iron sword only three or more on foot hold it, by the code.
- **What ends it:** after 2,400 ticks it is let go for one look, and begins again. After 1,200 it digs away from the mob, but that takes a tool, and neither had a pickaxe. Being healed doesn't end it.
- **When the mobs do let go, it can't get out:** F-25c4ft opens the wall, but not "by hand": "No owned tool can harvest cobblestone", five times. 404 Sol was refused so once, at tick 165,498, and climbed out another way within some 200 ticks. Its 3,842 ticks without a step came before that, from 159,674, behind another wall of its own: its three early moves elsewhere (F-25c4fp) were each refused from in there. (Corrected 2026-12-28: first written the other way round.)
- **Not new in this build:** both rules were in e40c18's.

## Do the three hold?

| Row | In ten games | By its mark |
|---|---|---|
| **F-25c6k48** | **no stay with 20 turns or more**, 6 in e40c18. It acted 38 times; in 23 of them the player was three up within 600 ticks | done |
| **F-25c6k45** | 10.0 minutes within four blocks of a lit portal, 68.5 before; its line once (606 Sol, tick 59,373, and through) | between 5 and 30: not done, not back |
| F-25c6k24e | its line never came, in 21 ways made into a portal | nothing to judge |
| F-25c6k24c, first ten of thirty | three players gave up over an open cave; two were through within 800 ticks, 505 Sol never. Its line never came | one: read |

**F-25c6k45's 10.0, a line each:**

- **202 Kindred 4.2:** held for food beside its portal, moved elsewhere by the leg's clock at tick 163,824, and that move turned on the spot until its 3,601 ticks were up ("step down", "land first"). F-25c4hu's kind. In the same tick this row's own rule left a frame's block standing that the move wanted to dig; whether that began the turning isn't shown.
- **101 Echo 1.0:** 0.7 of it one bridge on its way into the portal.
- **8675309 Kindred 0.9, 606 Kindred 0.6, 404 Kindred 0.5, and 0.5 or less in ten others:** walks in, waits in the portal, a chest beside it. None turned away.
- **What the measure misses:** 606 Sol above. It stood 5 to 6 off, and the measure ends at 4. In the game that is some 17 minutes turned away from a lit portal, so 27 with it.

## New since e40c18?

No long window is by a cause that came with this build. Every cause above is in e40c17's or e40c18's games or in code both had. Two notes: F-25c4eo6's looks (110 steps) are new and stand in the wide-water windows without having caused them; and 202 Kindred's turning, as said, may have begun at F-25c6k45's rule.

## How far to trust it

- One cause a part of a window, by its longest step, read from goal lines and the console. "Slow work" is what showed no fault to me; I did not read each of the 34.
- "By night, deep" is half the window or more by night and Y 50 or lower. RUNNER 2's figure for F-25c4ea5 is some 78 and takes in most of the 30.0 near the surface or by day.
- The stays the clock doesn't count are one cause each, by the longest step.
- 505's 52.3 left is mostly one player.
