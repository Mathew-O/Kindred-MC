# A player that can dig nothing, a vine before its eyes (e40c22, 20261030 Echo)

2027-01-02, Intelligence. A read, and a fixture that fails on main `110e5c7b3`. No repair is in this branch. It has no tracker row yet: the ID is Engineering's to give.

## What held the players was no shut gate

The line `has started nothing for 1201 ticks on its goal: mayDecide=false admitted=false` came 144 times in e40c22, for two players only: Echo on 20261030 (114) and Kindred on 101 (30).

- **All 144 stand straight after a goal line that sends out a step.** In each the gate shut is `workPending=true`: that step's own activity being booked, a tick or two. It is printed in the line's own brackets.
- In the 1,200 ticks before it the player was free and was asked every 20 ticks; its plan had no step. A refused walk's cell is set aside for 1,200 ticks (`cellsAside`), and the line waits for `STALL_TICKS`, 1,200 as well. So it prints as the same walk is asked for again.
- **The 39.6 minutes are no third hold.** No other player has such a line. The holds of 139.2 and 49.4 minutes take every window of theirs, so the sum is 188.6, not 228.

## Echo: 139.2 minutes

It shut itself in to get its health back, one cell, three blocks of its own dirt, and stood there from tick 120,300 to the end. A cave vine hangs in both of its cells.

- Every dig is refused: "out of sight ...: the line to its middle meets cave_vines_plant at -121, 21, 43". That is its own head cell.
- Main has a rule for it: `coverFirst` brushes a plant off the line before a dig (F-25c4go). It does nothing while the player `isClimbing()`, and standing in a vine is climbing, also on solid ground.
- `Digger.climb` doesn't even ask: `breakableNow` is false for a block out of sight.

## Kindred: 49.4 minutes, not the same

In the Nether with no pickaxe. Its walk to the portal had no route; **why cannot be determined from these lines.** Its early move elsewhere (F-25c4fp) was held back 45 times of 59 by "a hand-over under way", which itself could not go on, and 14 times by a hostile near. Ten moves of the watchdog's came to nothing.

## The fixture, `NativeEyesInVineGameTests`, STAGED

The kept moment of tick 124,060: ground, bag with two pickaxes, health, hunger and memory. Out: more than 3 blocks from its start within 2,400 ticks, alive.

| Case | Main, one play |
|---|---|
| As kept | **red:** 0.0 blocks off in 2,400 ticks, the same refusal in its log |
| Control: the two vines taken out, nothing else | out, 24.4 blocks at the farthest |

One play a side shows that it can be staged and that the vines are the difference. It is no count.
