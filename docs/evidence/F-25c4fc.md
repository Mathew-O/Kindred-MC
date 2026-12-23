# F-25c4fc — It strikes the mob that is on it while its foe is out of reach

Date: 2026-12-23
Agent / branch: Claude (NETHER LAVA), claude/f25c4fc-strike-near-1223, at the lead's word
Build: on main 8fbcdc30
Status: in progress; counted; the second half of its classes and its gate to come

## What was read

A fight strikes its own foe and nothing else. While the player walks at one out of reach, another that is on it strikes it unanswered.

**Train 65's CI (run 51269737378), #812's Split:** four small magma cubes in reach and after the player for 40 ticks, its swing full in all 40; it walked at a fifth 3.4 off, by the lava's edge, and was dead some 60 ticks later.

**The same case forty times alone, on that train's head 8ce48308 (RUNNER 2's count and reading of its logs):** no death, 40 of 40 pass, but the line came in three runs, and those three have the lowest health of the forty: 5.1, 3.8 and 8.7, no other under 12.8. The third is a weaker case: its foe 3.0 off, its swing full in 35 of the 40 ticks and one strike made; in the other two it was full in all 40. CI GREEN's twenty on the same head: 19 passed, the line in two, one of them the one that failed, four cubes in reach and none struck; its twenty on #812's own head 7f47fc48: all passed, no line. So on that train's tree
it is one death and five such lines in sixty. Split is judged by that line as well as by its bar. Alone, 3 against 0 of 40 would not be shown (one-sided p 0.12); the staged cases below are what shows it.

**e40c14, ten games:** nine lines "has not swung in 40 ticks … none of them" (E-07e5's), from seven fights, two of them logged twice. The swing was full in all 40 ticks in eight of the nine. **In four of the seven fights the player died within six seconds of the line:** 505 Kindred
(its foe a skeleton, killed by a zombie), 606 Kindred and 606 Sol (magma cubes), 606 Echo (cave spiders). That is what followed; it does not show that a blow would have saved them.

## The change, in `NativeFightAction`

On a tick when it would close in on its foe, or step back from an edge on the way, and its swing is full:

1. It strikes the nearest other mob that is after it, in sight and in a blow's reach, asked from the eyes as `attack` asks. "After it" is asked as E-07e5's line and the back-off ask it.
2. From the ground, with no jump, and it stands for that tick, because the blow turns it to face the mob.
3. Then it goes on. Its foe stays its foe: the blow is not in the fight's hits and not in F-25c4er's "ever touched".

Never a creeper, a mob not after it, or a player; not on a tick when the shield is wanted against its foe's shot. A line, at most once a second. **It does not change foes:** that would be a second rule.

## Fixture and criteria, fixed before any counted run

STAGED, `NativeNearFoeGameTests`: a walled floor, a fence across it 3 east of the player, the foe 6 east behind it: a zombie held still, seen and never in reach. NORMAL, 20 health, iron sword and armour, no shield. The fight is asked for directly, and again whenever it ends. 200 ticks.

| Case | Passes when | Bar |
| --- | --- | --- |
| Nearone, a zombie on it | that zombie dead, the player alive | main fails at least 7 of 10; the change 40 of 40 |
| Nearcubes, three small magma cubes round the place at the fence where it comes to a stand | all three dead, the player alive | the same |
| Nearedge, as Nearone, lava a block beside its way | the same, and never in the lava | the same |
| Nearcreeper, a creeper on it; Nearpiglin, a zombified piglin at peace in reach | never struck by the player | main 9 of 10; the change 40 of 40 |
| Nearalone, no fence, only the foe | the foe dead, the player alive | the same |

An iron sword kills this zombie in four blows, one each 13 ticks, and a small cube in one, so 200 ticks are enough. Reported with no bar: the tick of the first blow at a near one, and the player's health at the end.

Then `NativeMagmaCubeGameTests`' Split at 40 of 40 with F-25c6w1 on top, its "none of them" lines and its least health reported; the fight and edge classes three times; one paired gate, read by this change's line and by E-07e5's "none of them" lines a run on each side.

## The first count, stopped and void

On the first staging the change passed 23 of 24 and missed one: Nearcubes, one small cube of three alive at tick 200, the player at full health. The cubes were set down behind the player, which walks away from them to the fence, and they had to hop after it. Four runs with a trace: a cube was in a blow's reach
for 20 to 26 ticks of the 129 to 153 each run took, and one in reach waited at most 15 ticks for a blow, about the sword's own recovery. So the scene was slow, not the player. **The scene is mended, not the change or the criteria:** the cubes now start round the place where it comes to a stand. One trial of main and two of the
change: main struck none in 200 ticks and was at 12.3 health; the change had all three dead by tick 69 and 92. Both sides are counted again from zero, all cases. Main's first ten, on the old staging: Nearone, Nearcubes and Nearedge failed 10, the other three passed 10.

## The count (the change on 8fbcdc30; main is 8fbcdc30 with the same fixture)

| Case | Main ×10 | With the change ×40 |
| --- | --- | --- |
| Nearone | **failed 10**: never struck in 200 ticks, the player at 13.4 to 14.8 health | **passed 40**: dead by tick 96 to 121, first struck at 30 to 53, the player at 20 |
| Nearcubes | **failed 10**: none struck, the player at 5.2 to 12.3 | **passed 40**: all three dead by tick 56 to 105, first struck at 16, the player at 20 |
| Nearedge | **failed 10**: never struck, in the lava in all ten, by tick 71 to 104 | **passed 40**: dead by tick 107 to 121, never in the lava, the player at 20 |
| Nearcreeper, Nearpiglin | passed 10 each, never struck | passed 40 each, never struck |
| Nearalone | passed 10, the foe dead by tick 56 to 58 | passed 40, by tick 54 to 64 |

**Split with F-25c6w1 on top (a538130a, a merge made for the count alone): 40 of 40 pass, no "none of them" line in any,** where train 65's tree had one death and five such lines in sixty. This change struck a near cube in 30 of the 40. Least health over the forty: 7.2, and 11.8 the next. So the player can still be brought low there;
what is gone is the standing unanswered.

**The fight and edge classes, three times:** the first half, 93 of 93 each time. The second half is running.

## Remaining

The second half of the classes; one paired gate, read by this change's line and by the "none of them" lines a run on each side; F-25c6w1 with it; a live read.
