# F-25c4gn — A player throws its line only at water it sees

Date: 2026-12-27
Agent / branch: Claude CENSUS 2, `claude/f25c4gn-fish-in-sight-1226`, at the lead's word
Status: in review; every bar of the count met, its corpus gate passed

## What was seen

202 Sol on main-t74 threw its line, hungry, at a pool behind solid stone. The nearest water of the world's own blocks was cast at, seen or not. That is no way to fish, and it reads ground the player has not seen.

Casts refused and fish caught in ten games: 57 and 23 on main-t73, 22 and 22 on main-t74. 404 Echo and 707 Sol had ten refusals each there. **Those twenty were not looked at,** so whether this is their cause is not known.

## The rule

- **It casts at the nearest water its eyes reach,** within the 12 blocks across it looked in before.
- **With none in sight,** it goes to water it has seen that near and remembers, till it sees it.
- **Two such walks to one pond that end with none in sight,** arrived or refused, and it leaves that pond alone for 1,200 ticks. All water within 16 blocks of the cell first walked to is one pond. Water in sight ends every such row and rest.
- **Its line:** "F-25c4gn: … does not see the nearest water, N off: …", with what it does then: fishes in the water it sees, goes to the water it has seen, leaves it, or no fishing here.

## The counts

STAGED, `NativeFishSightGameTests`, on `f040f6545`; main is the same cases on `4e1099641`. Every criterion was committed before any counted run.

| Case | Main, ten | With the change, forty |
| --- | --- | --- |
| ROCK: a pool behind stone and no other. No line is thrown in 200 ticks, and it has something else to do | **0,** a line out at 5 ticks | **40** |
| PAIR: the same pool nearest and a pond in sight further off. A line on water in 600 ticks | **0,** three casts refused | **40,** at 35 to 37 ticks |
| BANK: a pond it has seen, a wall now between. A line on water in 600 ticks | **0,** three casts refused | **40,** at 49 to 51 ticks, after one walk |
| SHUT, a guard: BANK's pond walled in all round. One or two walks to it in 600 ticks, no more, and another step given since | not judged | 40, two walks in each |

- `Fish`, the two older cases, in the same forty plays: 40 of 40 on both.
- **Classes** three times on `9854a7b59`, 11 of 11 each: `RodSlot`, `HotbarSwap`, `Fish`, `FishSight`.
- **With F-25c4ey3** (#1086, `ce036a966`) merged in for a trial on 2026-12-27: that row's seven cases and this one's six with `RodSlot`'s three, ten times, none red.
- **Counted on this session's machine, not on Actions.**
- **By the pond, not by its feet:** in the first build two walks from about one place ended them. In one of two trials the player went to and fro beside the pond, each time from a new place, and walked to it a third time at tick 251.

## Sol's own moments, uncounted

202 Sol recorded at ticks 84,820 and 90,260, twelve plays a side of up to 3,600 ticks, the version before the two walks:

| | Main | With F-25c4gk | With both |
| --- | --- | --- | --- |
| Still in the stuck spell at the end | 9 of 12 | 3 of 12 | 1 of 12 |
| Refused casts | none: the rod never stayed in hand | 3 to 6 a play | none |

No fish was caught in any: there is no pond in sight there.

## The corpus gate

**52037733290,** `9854a7b59` against `0fef59c83`, the head of #1069 (F-25c4gk) with main `2dd9f2885` in it, so the two differ in F-25c4gn alone; its Java is `f040f6545`'s, the counted one, by patch-id. Six runs a side: **passes.** 115.0 scenes failing a run with the change, 114.3 without, p 0.44, nothing over a threshold.

- **It acted in 5 scenes,** in each run, and none of those failed on either side.
- **To read, the creeper deaths:** 28 with the change and 14 without, corrected p 0.147. None is in a scene where any of its lines came. Whatever the change does differently from main it says in a line or in its walk's name, so these are not its doing.

## What it is held to

Refused casts in the first ten games after it: a quarter of the fish caught or fewer is done. As many or more, and it comes back.

## Remaining

1. The mark above, on the ladder.
2. 404 Echo's and 707 Sol's refusals, if they stay.
