# F-25c4gq: afloat in its own shaft, one wide, a ledge one block too high

Claude (COMMS), 2026-12-27, at the lead's word. A read and an outline; no code.

**707 Sol in e40c15** (run 52034793102, build `2dd9f2885`): in the water at 301, 40, -192 from tick 15,104 to the game's end. 193 of the batch's 824 stuck minutes.

## What happened

It mined iron under its own tunnel and fell through into a flooded cave. Over it is its shaft, **one block wide.** The water's top cell is 301, 41, -192, the air over it Y 42 to 44, its tunnel's floor Y 43: one block more than a swimmer gets up.

F-25c4fl's step for this puts a block to stand on into the water's top cell. That cell had nothing solid beside it, so one more went first, to go against: dirt at 301, 41, **-191,** under the south wall. Then nothing more, for 227 minutes.

**The same moment with the dirt under another wall gets out.** Two copies of its kept moment (tick 101780), the dirt moved to the north and to the east wall, played once each on main `c9e38f071` with no change to the game's code: "Climb out of the water: clear ..." the wall's block, up, and away. As it was, 3 of 3 kept moments stay to the end of their watch.

## Why each way out is refused

By the code, and by prints in a local build on the three moments.

| Way out (`surface`, in order) | Why not |
| --- | --- |
| A walk to dry ground | none in reach: the lowest is Y 43, two over the water's top cell |
| Back to where it stood dry, 302, 43, -192 | tried once, tick 15,101: "under water, further than its breath"; given up until it stands dry |
| The shore it sees | taken up a few times early, "done" each time with no ground under it; not offered after that. Why it counts as done was not looked at |
| **A block to reach the ledge (F-25c4fl)** | the block to stand on goes in its own column, where its body is. It looks for a cell aside with open air over it. **In a shaft one wide there is none, and it gives up without a word:** 3,200 times and more in one watch, nothing counted, nothing said |
| A block to stand on (F-25c4eo) | asked only after a walk out was refused from there. No walk was ever found, so none was refused |
| **A step dug out of its side** (`Digger.climb`) | it wants a solid block at the water's level to climb from. North, east and west there is water. South is its own dirt, but the wall over it **has the cave's water behind it** (301, 42, -190), and a block by water is never dug. That rule is right |
| The watchdog's moves | each a swim under rock: refused for its breath, or swum and swum back |

**Could it put the block under itself as it bobs?** Not as it floats there: over the 4,159 ticks of one replay its feet never rose over 40.87, and it would need 42. In the game itself they were in the cell at Y 42 now and then, while another step had its turn; for how long is not known.

**Its bag:** 79 cobblestone, 16 granite, 12 andesite, 2 dirt, 32 gravel, two stone pickaxes and a wooden one, 4 logs, a table, a furnace, 2 raw iron, a shield. It lacked nothing.

## How often

"Up for air" and "waiting" by turns at one place for three minutes or more ([turns.py](F-25c4gq-scripts/turns.py), [turns.csv](F-25c4gq-scripts/turns.csv)), forty games:

| Batch | Players | Minutes |
| --- | --- | --- |
| e40c15 | 2 | 227.5 and 7.3 |
| main-t76 | 0 | |
| main-t74 | 0 | |
| main-t73 | 1 | 3.3 |

**Only the long one has this cause.** 505 Echo (7.3) is in a low gravel pocket under water, 707 Sol of main-t73 (3.3) under sand; neither has a ledge line. So it is rare, one in forty games, and it does not end by itself.

## Outline

1. **With no room aside, the block goes under a wall it can dig.** In `LedgeStep.next`, where the block to stand on would go where its body is and there is no cell aside: the water's top cell beside it, under a wall whose block may be dug (not set aside, no liquid by it, breakable now: the digger's own test) and has open air over it. The block goes against that wall's underside. Then the digger's climb does the rest as it is: it clears the wall's block and steps up.
2. **No block spent before the next is known to fit.** Today the first goes down though the second never can.
3. **With no such wall** nothing is put down, it says so once, and it waits as now.
4. **Its line,** once a time in the water: the wall it chose, and that there was no room aside.

Nothing changes where there is room aside, or where a wall is by water. At most two of its own blocks, within F-25c4fl's three.

| Case (STAGED but the last) | Main | With it |
| --- | --- | --- |
| **ONE WIDE:** a shaft one wide over a flooded cave, ledges two over the water on two sides, the cave's water behind the south wall, stone in the bag | red: one block, then nothing | up on the ledge within 1,200 ticks, unhurt |
| **LAID WRONG:** the same with the dirt already under the south wall | red | the same |
| ALL BY WATER: water behind every wall | waits, alive | waits, alive, no block spent, says so once |
| BARE: nothing to put down | waits | waits |
| F-25c4fl's own four, POCKET among them | as they are | as they are |
| **Sol's three kept moments,** alone | 0 of 3 out | out |

**Bars:** main red in at least 7 of 10; 40 of 40 with it; Sol's three moments 10 times each, out in at least 27 of 30; F-25c4fl's and F-25c4eo's water cases three times; one paired gate. **What reaches it in the gate:** the three 202-echo scenes use the ledge step, but with room aside. None of the corpus has a shaft one wide, so the gate can only say that nothing else breaks. Sol's three moments answer for the rule.

## Against what is open in the same code

By STRONGHOLD, asked:

- **F-25c4eo3 (#1073)** is in `NativeGoToSkill` only.
- **F-25c4eo5** is in the middle of `surface`, not built. More players will come to the ledge step by it, so whoever is second plays the other's cases.
- **F-25c4eo4** rests, and **F-22c207** (`KeptClimb`) is the climb "to find another way", not the climb out of the water; neither was read further.
- STRONGHOLD's other idea, a block one lower and the next from a jump, has nothing to go against here: the cave is open all round at Y 40.

## What this can't tell

- The two moved blocks were one play each.
- That Sol would have lived, or got far. It ends one way to stand still.
