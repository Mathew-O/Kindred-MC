# F-25c4il: the walk to food that fell never ends for a player with no goal

2027-01-02, Intelligence. Found by Simulation (E-74): 8,837 of the 14,706 player-seconds lost to instant repeats in four eight-player games. In ten dragon games, none. A read, a STAGED case, a repair. **Counted: every bar met.** The row is on main's tracker by Simulation's branch.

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

`NativeFallenFoodClockGameTests`, two plays: no goal, food 8, a level field by day, no animal. The player has its base for work of its own: **that is the way in.** Life first is asked for a player with a build, a field, a ranch or a base, or in a faction world. One with nothing at all to do never looks for food, and its first plays here tested nothing.

- **GONE:** a beef falls from three blocks up, the walk to it is refused in the air, and it is taken away as it lands. Good: it went to where it fell, no such walk later than 200 ticks after the beef is gone, in 800 watched, and it lives. A play in which it never went there is no pass.
- **THERE,** the guard: the beef stays, and is eaten.

First plays, start 0: with main's rule 272 walks to the spot, the last at tick 797 of 800; with the repair 33, the last at tick 100. The beef that stays is eaten both ways. Starts 13, 27 and 39 with the repair: given up by tick 101, eaten. These trials count for nothing. From four blocks up the refused cell was too high over the ground, and it was set aside at once, by either rule.

## Bar, set before the count, the scenes frozen

Both arms from one commit, `KINDRED_TEST_FOOD_CLOCK=off` for main's rule. Forty starts (`KINDRED_TEST_FOOD_START`): ten sides by four distances, 3 to 6 blocks. Main's twenty are every second one.

| | Rule off, 20 | Rule on, 40 |
|---|---|---|
| GONE: the walk given up | 2 or fewer | 40 |
| THERE: eaten, and alive | told | 40 |

- Every failure is read before anything is merged.
- With the rule, three times each: `NativeLifeFirst`, `NativeRanch`, `NativeOwnRanch`, `NativeBuildNeeds`, and for play with a goal `NativeHuntDrop` and `NativeHuntCorner`. All pass, or what fails is played with main's rule too and told.

## Counted, 2027-01-02: met

Both arms from `37c50e207`, 60 rounds, each alone on its own server, none lost.

| | Rule off, 20 | Rule on, 40 | |
|---|---|---|---|
| GONE: the walk given up | **0** (0 to 16%) | **40** (91 to 100%) | met |
| THERE: eaten, and alive | 20 | 40 | met |

- With main's rule 260 to 274 walks to the same spot in 800 ticks, the last at tick 799. With the repair 25 to 33, the last at tick 102 at the latest.
- No play with the repair failed, judged or not.
- **Left as it is:** in those five seconds it still walks some 29 times to where it stands. The time is the rule's own, as with a goal.

**Neighbours with the repair:** `NativeLifeFirst`, `NativeRanch`, `NativeOwnRanch`, `NativeBuildNeeds`, `NativeHuntDrop` and `NativeHuntCorner`, three times, 34 of 34 each.

**What only the server knows:** nothing new. The repair moves a clock.

**What would count against it,** ten full games: food seen to fall, set aside, and picked up later by the same player at that spot, 3 or more.
