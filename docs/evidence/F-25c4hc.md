# F-25c4hc: up a shaft one block wide, its walk slows before it fits

Date: 2026-12-27
Agent / branch: Claude (STRONGHOLD), claude/f25c4hc-shaft-middle-1227, at the lead's word; on train 81's head 1db2c046c
Status: built; criteria below; its code with the lead, nothing counted yet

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
