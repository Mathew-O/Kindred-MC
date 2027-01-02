# F-25c4il: the walk to food that fell never ends for a player with no goal

2027-01-02, Intelligence. Found by Simulation (E-74): 8,837 of the 14,706 player-seconds lost to instant repeats in four eight-player games. In ten dragon games, none. A read, a STAGED case, a repair. **The case is not played yet, and nothing is counted.** The row is on main's tracker by Simulation's branch.

## What holds it

Food seen falling, its walk refused, is looked for 100 ticks and then set aside (`fallenFood`, `FALLEN_FOR`). The time is `lastTick`, the campaign's own clock. `huntFood`, called by a player's life first (`PlayerRuntime.lifeCandidates`), doesn't move it. So the 100 ticks never pass: the walk is offered, ends where the player stands, and is offered again.

## The ways into that clock

| Where | Moved by |
|---|---|
| `plan` | the goal's own pass, each time it is asked; never with no goal |
| `standing(body)` | the steps a build, a ranch or a base asks of it: `gather`, `knownLogsKeptOut`, `lookFor`, `climbOut`, `buildRoute`, `tunnelAlong` |
| `carriedBedNight` | the runtime, for a player with no goal too, as it looks for its night in the bed it carries. Its note says why: "whose plan never runs" |
| two more | fixtures only (`walkBackForTest`, `passedOverForTest`) |
| **`huntFood`** | **nothing** |

So with no goal it moves only if something else of these is asked in between. `lookFor` comes after `huntFood` has found nothing, and here it always finds something.

## The repair

`huntFood` calls `standing(body)` first, as its neighbours do. `huntKeepsTime` turns it off for a fixture's control.

**Other times the hunt reads, by the same clock, now moving for a player with no goal:** what it set aside (cells, drops), which lapsed never and now lapses as it does with a goal; the herd and the water it walks to; a bout of fishing and how long a rod is tried for. With a goal they run already. None is shortened below what it says; where one stood still it ends now. `standing` also takes where the player stands for the cell its refusals are counted from, as with a goal.

## The case, STAGED

`NativeFallenFoodClockGameTests`: no goal, food 8, a level field by day, no animal. A beef falls from four blocks up, its walk is refused in the air, and it is taken away as it lands. Good: no such walk later than 200 ticks after it is gone, in 800 watched. The guard: the beef stays, and is eaten.

## Bar, set before the count (Simulation's row)

40 of 40 with it, 2 or fewer of 20 without. Play with a goal, life-first play, building and ranch classes as on main. Forty starts: ten sides by four distances.
