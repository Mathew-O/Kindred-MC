# A player that can dig nothing, a vine before its eyes (e40c22, 20261030 Echo)

2027-01-02, Intelligence. A read, and a fixture that fails on main `110e5c7b3`. Tracker: F-25c4ig.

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

In the Nether with no pickaxe. Its walk to the portal had no route; **why cannot be determined from these lines.** Its early move elsewhere (F-25c4fp) was held back 45 times of 59 by "a hand-over under way", and 14 times by a hostile near. Ten moves of the watchdog's came to nothing.

## The fixture, `NativeEyesInVineGameTests`, STAGED

The kept moment of tick 124,060: ground, bag with two pickaxes, health, hunger and memory. Out: more than 3 blocks from its start within 2,400 ticks, alive.

| Case | Main, one play |
|---|---|
| As kept | **red:** 0.0 blocks off in 2,400 ticks, the same refusal in its log |
| Control: the two vines taken out, nothing else | out, 24.4 blocks at the farthest |

One play a side shows that it can be staged and that the vines are the difference. It is no count.

## The repair

- **`coverFirst`:** in a vine or the like, but on its own feet on a full block, the plant in its own two cells is brushed off for a dig, as plants elsewhere are. One beside it isn't: it may be its way up. Hanging, as before, nothing.
- **`breakableNow` and `handClearable`:** a block out of sight only for such a plant counts as one it can dig. The dig goes out through `coverFirst`, which takes the plant off first.
- `ownPlantOff` turns it off for a fixture's control, in the same build. Nothing else sets it.

The walk code knows no climb up a ladder or a vine, so no such step exists to be interrupted; the guard asks on the way up all the same.

## Criteria, written before the count, the scene frozen

Both arms from one commit, `KINDRED_TEST_OWN_PLANT=off` for main's rule. **Forty starts** (`KINDRED_TEST_VINE_START`): ten places in its cell, a tenth to a quarter of a block apart, by four ways to look. Main's twenty are every second one.

| Case | Rule off, 20 | Rule on, 40 |
|---|---|---|
| As kept: more than 3 blocks off within 2,400 ticks, alive | out in 2 or fewer | out in 38 or more |
| Control, no vines | told | told |
| Hanging on a vine over a drop, 40 asks with a vine in the line it could cut | - | cuts none in 40 of 40 |
| On its way up a vine, 20 such asks, a dig and a walk | - | cuts none in 20 of 20, in every run |

## The count, 2027-01-02, commit `d2c84a1b6`, two servers

| Case | Rule off | Rule on |
|---|---|---|
| As kept | out in **0 of 20** (95%: 0 to 17%), each 0.0 blocks off | out in **40 of 40** (95%: 91 to 100%), 24.3 to 25.1 blocks at the farthest |
| Control, no vines | 20 of 20 out | 40 of 40 out |
| Hanging, 40 asks | 20 of 20 cut none | cut none in **40 of 40** |
| On its way up, 20 asks | 20 of 20 cut none | cut none in **40 of 40** |

Every bar is met, none moved. No play was left out or run again. Health at the end is the kept 11.93 in all sixty as-kept plays: no fall, no harm. In each run the hanging player's plan cut one vine of its own accord, with the rule on and off alike: the line below.

**What would count against it:** any fall from a vine it cut; in the next ten full games a hold of more than 1,200 ticks with a dig refused for a plant in its own cells. It is one ground and one plant: forty plays are forty starts in one pocket.

**The run that reads it:** the one-player reference games (F-26f), with [`marks-0102/read.py`](marks-0102/read.py) over each finished console. It lists every fall within 200 ticks after a plant was brushed off, and every stand of more than 1,200 ticks with digs refused for a plant in the player's own cells. Nothing is compared with e40c22, whose games had three players: **one such fall or stand counts, by itself.** Over e40c22's ten consoles, from before the repair, it finds Echo's stand, in two parts, and no other.

## Why the hanging guard holds, and F-25c4ii still falls

Two code paths. The guard asks `coverFirst` (`PortalRunCampaign.java:2268`): a dig of a stone is given, and it may turn that dig into a cut of the plant before it. In the air it turns nothing, before this change and with it. In F-25c4ii (#1306) the gather step itself, `gatherFrom` (`PortalRunCampaign.java:8958`), asks for the vine as its own block, "Clear the way to stone", and never asks whether the player hangs on it. `coverFirst` then has nothing to turn.

**This change doesn't make that fall likelier, as far as shown.** What it adds acts only with the player on its feet on a full block. F-25c4ii's case, played once on this branch (`85a115e16`), did what it does on main: the cave vine cut 19.6 up, a fall of 18.6 blocks, health 20 to 4; on a wall's vine and with no goal no harm.
