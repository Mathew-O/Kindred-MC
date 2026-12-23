# F-25c4fb — A foe low on a stair is struck from the ground when the strike from a jump is refused

Date: 2026-12-23
Agent / branch: Claude (LOOPS), at the lead's word; found in #917's CI
Status: filed. No code; after F-35c2.

## The case

`NativeWayInGameTests.fromTheNearSideItStillGetsIn` on main `8fbcdc303` (with F-25c4er), Actions run 51261775503, job 158345334626. Digging down to its portal, the player met
a silverfish 2.0 blocks off on its stair. It fought it 21 times, each to the fight's own limit, **and never swung**: some 6,300 of the scene's 8,000 ticks. Its food went from
20 to 0, it was hurt, and it sealed itself in short of the portal's level.

The log's "has not swung in 40 ticks" line: swing ready 40, target seen 40, "strike, critical" decided 13 times.

**In play it's rare:** of 30 "has not swung" lines in e40c14's ten games, none has this sign.

`fromTheOtherNearStartItStillGetsIn`, red on #915 (job 158339842766), is not this: there is no fight in it. Its dig was refused on all four sides after it had sealed itself in
(F-25c6k20).

## Why (read from the code and the log, not staged)

- **`NativeFightAction` jumps for a critical and strikes on the way down.** In the air the eyes are about a block higher, so a low mob a step below is out of reach, or hidden by
  the step. It never strikes from the ground, where the mob is in reach.
- **`NativePlayerBody.attack` refuses without a word,** so the fight decides to strike and nothing is said.
- **F-25c4er lets the foe be, and takes it up again within 3 to 10 ticks:** a mob seen within a sword's reach ends a stand-off at once, though it was as near when it was given up.

## What is to change (the lead's word)

1. After one jump whose strike was refused, it strikes from the ground.
2. "In reach" ends a stand-off only for a mob that was out of reach when it was given up.
3. When `attack` refuses, one line a fight says why: out of reach, or hidden.

## Criteria, before any run

| Case, STAGED | Main | Branch |
| --- | --- | --- |
| A silverfish one step down a stair: struck | at least 7 of 10 fail | 40 of 40 |
| Guard: a zombie on level ground is still struck with a critical, the fight no longer than on main | passes | at least 19 of 20 |
