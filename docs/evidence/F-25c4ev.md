# F-25c4ev — A back-off goes along the ground, whatever the mob's height

Date: 2026-12-23
Agent / branch: Claude (LOOPS) / `claude/f25c4ev-back-off-level-1223`, on F-25c4er's branch (`claude/f25c4er-unreached-foe-1222`)
Status: in progress. The cause found and staged, the fix built; to be counted, then a gate.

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

## Criteria, before any count

`NativeBackOffLevelGameTests`, STAGED: a lit hall, the player with nothing in hand; a zombie in a pen of iron bars and glass it cannot leave, set on the player. Watched for 600 ticks from the first back-off. *In place:* a back-off done within a
block of where it was given.

| Case | Passes when | Main ×10 | Branch ×20 |
| --- | --- | --- | --- |
| `fromAMobNearlyOverheadItGoesAlongTheGround`: four up, one aside | at most 5 in place, and once 3 blocks away or more | at least 7 fail | at least 19 pass |
| `fromAMobNearlyBelowItGoesAlongTheGround`: four down, one aside, under glass (the lead's) | the same | at least 7 fail | at least 19 pass |
| `inAHoleUnderAMobItDoesNotBackOffToItsOwnFeet`: a stone shaft one wide | at most 5 in place, and a step of its work done | at least 7 fail | at least 19 pass |
| `fromAMobOnItsOwnLevelItBacksOffAsBefore`: four east, the guard | at most 5 in place, and once 3 blocks away or more | at least 9 pass | at least 19 pass |

*Main* here is F-25c4er's branch with the cases alone (`claude/f25c4ev-main-1223`). Then the 32 fight, cover, way-off and hearing classes ×3, and one gate.

## Seen so far (not counted), one run a side

| Case | Main | Branch |
| --- | --- | --- |
| Overhead | 207 back-offs, all in place, never moved | 8, none in place, 5.7 away |
| Below | 209, all in place | 10, none in place, 5.7 away |
| Shaft | 222, all in place (in obsidian; the shaft is stone now) | none done, 3 steps of work |
| Its own level | 2, none in place | 2, none in place |
