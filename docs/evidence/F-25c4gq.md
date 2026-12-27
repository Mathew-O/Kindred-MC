# F-25c4gq: afloat in its own shaft, one wide, a ledge one block too high

Claude (COMMS), 2026-12-27, at the lead's word. Read, outlined, built; **counted, every bar met; its gate passes.**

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

**Bars:** main red in at least 7 of 10; 40 of 40 with it; Sol's three moments 10 times each, out in at least 27 of 30; F-25c4fl's and F-25c4eo's water cases three times; one paired gate. **What reaches it in the gate:** the three 202-echo scenes use the ledge step, but with room aside. None of the corpus has a shaft one wide, so the gate can only say that nothing else breaks (wrong: three have, see the gate below). Sol's three moments answer for the rule.

## Against what is open in the same code

By STRONGHOLD, asked:

- **F-25c4eo3 (#1073)** is in `NativeGoToSkill` only.
- **F-25c4eo5** is in the middle of `surface`, not built. More players will come to the ledge step by it, so whoever is second plays the other's cases.
- **F-25c4eo4** rests, and **F-22c207** (`KeptClimb`) is the climb "to find another way", not the climb out of the water; neither was read further.
- STRONGHOLD's other idea, a block one lower and the next from a jump, has nothing to go against here: the cave is open all round at Y 40.

## What this can't tell

- The two moved blocks were one play each.
- That Sol would have lived, or got far. It ends one way to stand still.

## Built, by the outline and the lead's four points

- **`LedgeStep.next` answers nothing** where the block to stand on would go in its own column and there is no cell aside to go to, by the test `upToTheLedge` uses for its move aside. So no first block is spent there. Nor does the first go into the one cell it could move aside to.
- **`LedgeStep.shaft` answers then:** the water's top cell under a ledge whose block may be dug: the digger's own test, with a tool or by hand, no liquid by it, and nothing that falls in it or on it. Of two, the one it knows to be dry behind first. With such a block there already, or its wall already dug, no other is put down.
- **What it knows there:** afloat its eyes are just under the ledge's lip, and the sight line to the middle of the cell over it is cut off by the lip; several of the first plays missed the ledge by that. In a shaft one wide only, the upper part of the cell counts as well.
- **With a face to go against and its body clear of the cell in that very look,** the block goes right under it, as on main (the lead).
- **Its lines,** each once a time in the water: the block and the ledge it goes under; "nothing put down", once no ledge could be dug for 100 ticks; the same once a ledge could be, and no block went in, for 600.

**What is left:** with water behind every wall it waits, without end, as on main. That is not this row's.

**One play of each,** on both sides where it says so:

| Case | Main | With it |
| --- | --- | --- |
| ONE WIDE | not out; one block | out after 171 to 194 ticks, one block |
| LAID WRONG | not out | out after 179 to 193, one block |
| BY HAND (no pickaxe, the wall of earth), added | | out after 191, one block |
| ALL BY WATER | waits, one block spent | waits, none, said once |
| BARE (no pickaxe either: with one it dug itself a stone) | | waits |
| F-25c4fl's four | two blocks, two, none, none | the same |
| The three 202-echo scenes | two logs each | two logs each, the same cells |
| **Sol's three moments** | 0 of 3 out | **3 of 3 out,** one dirt each |

**Out, for Sol's moments,** set here before the count: of its goal lines in the watch's last half, no more than one in twenty is a step to get out of the water, and it is alive to the end ([out.py](F-25c4gq-scripts/out.py)); on main it is one in two. The scenes' own pass asks for progress in its run, and it may be dry and still fail that: at night, shut in, it waits for day.

**Bars for the count:** main red in at least 7 of 10 in ONE WIDE and LAID WRONG; 40 of 40 in the five cases; Sol's three moments ten times each, out in at least 27 of 30; F-25c4fl's and F-25c4eo's water cases three times; one paired gate, read by the two lines.

## The count

From zero on `102cfe128`, main `c9e38f071`; main's side with the fixture only. STAGED but Sol's moments.

| Case | Main, 10 | With it, 40 |
| --- | --- | --- |
| ONE WIDE | **0 of 10** | **40 of 40** |
| LAID WRONG | **0 of 10** | **40 of 40** |
| BY HAND | 0 of 10 | 40 of 40 |
| ALL BY WATER: waits, no block spent | 7 of 10; in 3 a block was spent | 40 of 40, said once each |
| BARE: waits | 10 of 10 | 40 of 40 |

Out after 168 to 215 ticks, one block each time.

**Sol's three moments, ten times each: 28 of 30 out and alive;** the bar was 27. On main 0 of 3, in two looks at each. The two that do not count were out within some seconds as well, and mined coal at the end: their scene was over early, with 39 and 40 goal lines in all, so three water steps weighed more than one in twenty. The measure stands as it was set.

**The water classes, three times each: 177 of 177.** LedgeStep, AirFirst, Cove, FallTop, LowTunnel, SeaShore, WaterExit; Pool, UnderAlready, OpenFall, SeenAir, BubbleColumn, DeepWalk, WaterBox. F-25c4fl's four put down two blocks, two, none and none each time, as on main.

## The gate

Run 52053783969, `102cfe128` against `c9e38f071`, three runs a side: **passes, nothing over a threshold.** Over all 498 scenes 114.3 failing a run with it, 114.7 on main, p 0.558; no kind of death near its bar; none of the 11 scenes run alone, ten times a side, is worse by the gate's test. No death within 200 ticks after one of its own lines.

**What I set before was wrong: three scenes of the corpus do have a shaft one wide,** and the rule spoke in each of them in all three branch runs. None died on either side.

| Scene (player) | Main, 3 | With it, 3 |
| --- | --- | --- |
| `Rb00a6f7_1` | out in 3, by F-25c4fl's block under its own body | out in 3, by a block under the ledge |
| `Rb012a34_1` | out in 3 | out in 3 |
| `Rfe97a78_1`, world 202, tick 108666 | waits to the scene's end in 3 | waits to the scene's end in 3 |

The last water line came 1 to 5 s in for the first two, on both sides alike: the new step costs no time there.

**The third is a shape this change does not help.** A lake under a roof of stone, one opening in the roof over the player: the water's top cell is under the roof, open water on three sides of it. A block would go in under the roof's edge, against the stone on the fourth side or the roof's underside. With its head out its eyes are over the roof's lower edge, so it sees neither, and a block goes only against a face it has seen. Two of the three runs said so ("sees no face for a block"), one that its ledge can't be dug. It has 94 cobblestone and three stone pickaxes. A way to try: dig the roof's edge first, then the stone behind is in sight. Read from the scene's blocks and the log, not tried: F-25c4gq1.

Main `24691c45c` (train 79) merged in: the five cases once, 5 of 5, and the unit tests, 2,034 with no failure.
