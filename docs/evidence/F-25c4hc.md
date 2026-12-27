# F-25c4hc: up a shaft one block wide, its walk slows before it fits

Date: 2026-12-27
Agent / branch: Claude (STRONGHOLD), claude/f25c4hc-shaft-middle-1227, at the lead's word; on train 81's head 1db2c046c
Status: counted, every bar met; the kept moment is no bar any more (see 6); its gate passed

## What happens

In e40c16 (arm A, run 52068583141) 303 Kindred stood 72 minutes, to the end of its game, in a pocket under the sea's bed at -7, 58, 1. Its way out is a shaft one block wide, three up, with the sea falling down it. It set out some 320 times.

Staged on that ground with the walk alone and nothing to break it off, it does not get up either: 0 of 20. The body is 0.6 wide, so it fits into the shaft only within 0.2 of its middle. It rises until its head meets the shaft's edge, some 0.35 off, and there `NativeGoToSkill.steer` slows a walk to 0.3
of its strength, "for the last half block to a waypoint where the route changes level". Against the current that is too little.

## What changes

In the water, off the ground, and with the next cell above it, a walk is not slowed until it is 0.1 off that cell's middle. Everything else as it was: on the ground, on the level, on the way down, in a sharp turn. One line a walk, only where it would have slowed.

**A trial** on main 498b50187, the change alone: the shaft 20 of 20 (72 to 80 ticks); the kept moment with its own goal 10 of 10 out, 18 blocks off and dry at the end, main 0 of 10.

## Criteria, before any counted play

STAGED, `NativeShaftMiddleGameTests`, the walk alone, up within 1,200 ticks and never hurt.

1. The shaft, to a platform set on the sea. Main red in at least 7 of 10; the branch 40 of 40.
2. The same toward its portal, 96 off. The same bars.
3. A guard: still water in a shaft one wide, begun two off its middle: 40 of 40, main 10 of 10.
4. A guard: a pool five wide, the same.
5. How often it passes the middle and has to turn back, main and branch, in 3 and 4 and in the branch's 1 and 2: told on the page.
6. The kept moment, ten plays: at least 7 out of the water and more than eight blocks off.
7. The classes, three rounds: every one that swims up or out, the ledge, dive and shaft ones, the stairs, those with a step up in water one deep, F-25c4gn's and F-25c4eo5's. No failure main has not.
8. **Not one drowning more than main** in anything counted.
9. One paired gate, after the count.

## The count (2026-12-27)

The branch at a3294b8c1, main at 1db2c046c (train 81).

| | Main x10 | The branch x40 |
| --- | --- | --- |
| 1. The shaft, to a platform | 0 of 10 | **40 of 40,** 72 to 80 ticks |
| 2. The shaft, toward its portal | 0 of 10 | **40 of 40,** 72 to 80 |
| 3. Still water, one wide | 10 of 10, 51 | 40 of 40, 51 to 52 |
| 4. A pool five wide | 10 of 10, 28 to 29 | 40 of 40, 28 |

5. **Past the middle and back:** in the falling shaft never, in the pool never, in the still shaft once a play on both sides.
6. **The kept moment: 0 of 10 in the watch the suite has now, 10 of 10 in the trial's.** Since train 81 (F-27a22) a replay is judged after 3,600 ticks. In all of them the player first digs out and fills one block for 3,600 ticks (LOOPS' F-25c4gv), until "no progress, try elsewhere" sends it off; only then does it come to the shaft. Watched for
   4,160 ticks on both sides: **the branch 10 of 10 out,** 18 blocks off and dry, some 100 ticks after it was sent off; main sent off alike and 0 of 10 out. The trial's ten were the same. So this change ends the hanging in the shaft, and not the digging before it.
7. **The classes,** 54 of them, 182 cases: 182 of 182, three times, on both sides. Their times are the same: 1,201 s against main's 1,204, by the medians. The new line came 66, 63 and 29 times a round.
8. **Drowned: none,** on either side.
9. **The gate passes:** run 52100429318, a3294b8c1 against 1db2c046c, 498 scenes, three runs a side. 114.0 failing a run against 115.7, p = 0.665, no death kind near its line (drowned 14 and 14, water 3 and 3). The new line came 42, 40 and 38 times a run.
   One scene was to be read, `e40a24-83321ac-707-sol-143252`, 5 against 1 of 10 alone (p 0.07): shot by a skeleton again after its respawn. **The new line comes in none of those five plays, nor in the other fifteen.** It is said wherever the rule acts, so the rule had no part in them.

**6, once more, by the lead's word:** the bar stays at the suite's 3,600 ticks, and the moment is played on F-25c4gv's head 480f7ab16 (train 81 in it), alone and with this change. Up and more than eight blocks off at some time in them:

| 3,600 ticks, ten plays each | Up |
| --- | --- |
| F-25c4gv alone | 7 of 10 |
| F-25c4gv and this change | 9 of 10 |

The lead's bar was at least 9 with both and at most 3 with F-25c4gv alone. The first holds, the second does not: with F-25c4gv the player gets out by a way it digs, not by the shaft, and this change's line comes in one play of the ten. **So the moment no longer asks this row's question,** and by the lead's word the row does not stand or fall by it. It is no bar any more; the row stands on its staged shafts.

**Another hang of the kind was looked for and not found.** In the twenty games a walk "stands still" in the water and is broken off eight times or more in one place in 17 places: 303's 357 times, the next 67. For ten of the other 16 a kept moment lies near; none is a shaft one block wide with water falling down it and a straight way up.
In these games 303's is the only one. The staged shaft is its ground.

**What to expect:** no ladder will show this. It is one player's 72 minutes in one place in twenty games, and with F-25c4gv in, some of those would have ended anyway.
