# F-25c4ev — A back-off goes along the ground, whatever the mob's height

Date: 2026-12-23
Agent / branch: Claude (LOOPS) / `claude/f25c4ev-back-off-level-1223`, built on F-25c4er, now on main
Status: done 2026-12-23. Counted, every bar met; its paired gate passed.

## The case

In e40c13 (main `2fc0e752`) 101 Echo, climbing for logs with nothing in hand, was given "Back off from spider" 3,268 times running (about 8 minutes) and 1,698 more (about 4). Each walk was done in the tick it was given. It stood where it was all
that time and was not hurt. In a corpus replay, `8675309-kindred-141720` did the same from a zombie 7.0 off, 558 times. e40c12r's ten seeds have none.

## Why

`PortalRunCampaign.backOff` adds up the directions from each hunter to the player and walks ten blocks along the sum (six along a turned way). **The sum kept its height.** With a mob nearly overhead or below, nearly all of the ten blocks were up or
down. The walk's end is at the player's own height, so only the small sideways part was left, within the walk's own range of three. The walk had arrived before it began, no way off had failed, and the next tick asked the same again.
`runFrom`, the run from a creeper, leaves the height out already.

This is read from the code and shown on staged ground. **Where Echo's spider stood is not in the console.**

## The fix

- The direction is flattened: a back-off goes ten blocks (or six) along the ground.
- With one mob exactly overhead or below there is no direction. It then goes the way it faces, or the nearest way it can walk. With two or more that cancel out sideways it gives no way off, as it did for two on one level.
- **With no way to walk, the walk is refused.** Then no back-off is asked for 100 ticks, as with any way off that failed, and the player goes on to what comes next: cover, a fight or its work. So the same nothing is not asked twice running.
- **Nor is it asked again from the same cell** while no way off there can be walked: it is taken as refused, with the same 100 ticks' rest. Asked again after each rest, it broke off a fight at three health, in the guard below, for one more refusal.

**It says so, once a spell (log only, added after the counted build, at the lead's word):** "backs off along the ground from the … over it" (or under) where the old way off would have ended within the walk's range, and "does not ask again for the back-off … refused at …".

**In its gate,** zombie and spider deaths are read first (the lead).

## Criteria, before any count

`NativeBackOffLevelGameTests`, STAGED: a lit hall, the player with nothing in hand; a zombie in a pen of iron bars and glass it cannot leave, set on the player. Watched for 600 ticks from the first back-off. *In place:* a back-off done within a
block of where it was given.

| Case | Passes when | Main ×10 | Branch ×20 |
| --- | --- | --- | --- |
| `fromAMobNearlyOverheadItGoesAlongTheGround`: four up, one aside | at most 5 in place, and once 3 blocks away or more | at least 7 fail | at least 19 pass |
| `fromAMobNearlyBelowItGoesAlongTheGround`: four down, one aside, under glass (the lead's) | the same | at least 7 fail | at least 19 pass |
| `inAHoleUnderAMobItDoesNotBackOffToItsOwnFeet`: a stone shaft one wide | at most 5 in place, and a step of its work done | at least 7 fail | at least 19 pass |
| `fromAMobOnItsOwnLevelItBacksOffAsBefore`: four east, the guard | at most 5 in place, and once 3 blocks away or more | at least 9 pass | at least 19 pass |
| `inAHoleAMobCanComeDownItTurnsToIt`, a guard, the lead's: the shaft, the zombie free to drop in, the player at 12 health | alive when the zombie is dead, or 600 ticks after it is first in reach | at least 9 pass | at least 19 pass |

In the last case the zombie's blow is a third of its own (1). **With its whole blow it kills a player with bare fists on both sides, 3 of 3 each, 87 ticks after it is in reach,** so nothing would be shown.

*Main* here is F-25c4er's branch with the cases alone (`claude/f25c4ev-main-1223`). Then the 32 fight, cover, way-off and hearing classes ×3, and one gate.

## Seen so far (not counted), in this container

Three runs on the branch, two on main:

| Case | Main | Branch |
| --- | --- | --- |
| Overhead | 205 and 211 back-offs, all in place | 5 to 8, one of the 20 in place; 5.7 or more away |
| Below | 204 and 206, all in place | 9 or 10, one of each run in place; 5.7 or more away |
| Shaft | 221 and 223, all in place | none done, its work goes on |
| Its own level | 2, none in place | 2, 2 and 7, none in place |
| The zombie comes down | alive at 4.0 health, 180 ticks; turned to it after 2 | the same, 178 to 180; after 1 to 6 |

The few in place are walks of under a block in the hall's corner, where it can get no farther.

**A count begun on the first build, `c69c21489` (run 51234871057), was stopped:** it had neither the second rule nor the last case. The first try at the second rule left the rest out, and the player then went to and fro more (15 or 16 back-offs below, 5 or 6 of them in place).

## The count (run 51239391925, on GitHub's runners)

`af4d10636` against `7d7dc7ebc` (F-25c4er's branch with the cases alone).

| Case | Main ×10 | Branch ×20 | Bar |
| --- | --- | --- | --- |
| Overhead | 0 pass | 20 | met |
| Below, under glass | 0 pass | 20 | met |
| In a stone shaft | 0 pass | 20 | met |
| On its own level, a guard | 10 | 20 | met |
| The zombie comes down the shaft, a guard | 10, each at 4.0 health; turned to it after 1 to 4 ticks | 20, each at 4.0 health; after 4 to 6 | met |
| 33 fight, cover, way-off and hearing classes ×3 | not run | 594 of 594 | met |

The branch turns to the zombie a few ticks later, as on main it was held to fight already by its walks in place. It cost no health in 20 runs. Since then only log lines were added.

## Its gate passed (run 51260184865)

`6bc54aefe` against main `8fbcdc303`. Three whole runs a side were enough: 128.7 scenes failing a run against 137.3, p 0.971. Zombie deaths, read first, 104 against 124; spiders 14 against 8; every kind's corrected p is 1. None of its seven scenes run alone, ten a side, is over the line; the nearest,
e40a20-79a9aad-8675309-kindred-127220, failed 7 times against 4 (p 0.185).

**It acted:** its own lines came 23, 17 and 22 times. Two deaths soon after one were sent for a read, and accepted by the lead:

| Scene (run 3) | The death | Read |
| --- | --- | --- |
| factions-110-…-kindred-190720 | shot by a skeleton 2 ticks after the line | too soon to be its doing; main's side has the same end in one of three |
| factions-e40a16seeds-…-8675309-echo-106722 | a fall 12 ticks after it, backing off from a zombie on a ledge at 1.0 health | **not ruled out:** the back-off set it walking. Main's side has one such fall in three at the same depth, and at 1.0 health any fall of four kills |
