# F-25c4gp — At a lake's edge, with no pickaxe, it digs on by hand

Date: 2026-12-27
Agent / branch: Claude, CI SPEED (claude/f25c4gp-lake-edge-1227), at the lead's word; from main-t76's run 52014239859; a child of F-25c4
Build: main `4e109964` (train 76), then `2dd9f288` (train 77) taken in before the count, `c9e38f07` (train 78) after it and before the gate
Status: in review (counted, every bar met; the gate against main passed, its line not reached there)

## What was seen

202 Kindred stood at 99, 57, -16 in the Overworld from tick 92,248 to the end of its run at 288,154: some 196,000 ticks, 163 player minutes by the ticks. (Main-t76's own page has 95: that counts the official and missed stuck minutes, this the whole stay.) No pickaxe, 20 health, 20 food, some 750 cobblestone, a table, one plank, no stick.

- It had dug itself out from under a lake by hand, "out from under the water", block by block along one level.
- At that cell its ceiling is andesite with three gravel on it, air on top of the gravel, and the lake's water beside the topmost gravel.
- After that its climb gave no step. Only its own shelter's seal was still dug.

**Why, by the code:** `Digger.climb` refuses a ceiling by `liquidNear`, which also looks beside the sand or gravel resting on it (`liquidOverColumn`, F-25c4bg). But it counts as under the water, and digs on along, only with water on *top* of that column. So the ceiling was refused for water, and not taken for under the water. Each pocket it might dig beside it is refused the same way.

Neither F-25c4gc's rule a (it was well, and had no makings) nor F-22c207 (which needs a pickaxe) would have freed it.

## How often, in forty games

Main-t72c, t73, t74 and t76, by the consoles ([stays.py](eval/lake-edge/stays.py)): a dig by hand "out from under the water" that ends, and then no dig or climb of its own for 600 ticks or more within eight blocks.

| | Stays | Player minutes |
|---|---|---|
| All | 11 | 179 |
| Of them begun with the night's shelter: a wait for day, not this | 7 | 12 |
| **202 Kindred, main-t76** | **1** | **163** |
| 606 Echo, main-t73, twice at one place: no gravel on its ceiling, by the moment kept there | 2 | 2.9 |
| 20261030 Sol, main-t72c: no moment kept there, not known | 1 | 1.2 |

**One sure case in forty games, and a long one.** The lead builds it for that one.

## The rule (the lead's)

A cell refused for water beside the sand or gravel on it counts as under the water, in the three places of `Digger.climb` that set `waterOver`. Water only: lava beside any of it, and it never counts. `liquidNear` stays as it is. So do the way's own ends: its reach, its stalls, "gave up here".

As built, in the lead's order of 27 December:
- `waterBesideColumn`, asked where a cell of its step is refused and where the block over the landing is. The lead's third place, the ceiling with sand or gravel on it, is left as it was: a cell comes there only with no liquid near, so the rule could never act there.
- **At the edge alone it comes late.** What a player has there today comes first: a pocket beside it with a dry ceiling (F-25c4bd), a hole overhead (F-25c4be), blocks of its own beside the water (F-25c4bf). Then on along under the water, and only then the walk to a wall, which could lie back down its own tunnel. With water on top nothing moves.
- For that the way along under the water is a method of its own now, `alongUnderTheWater`, its lines moved and not changed.
- One line a spell of 600 ticks, "climb: under the lake's edge at ... (F-25c4gp)", only when it gives a step.

## Cases and bars, set before the count

| Case | Bar |
|---|---|
| Core, `DiggerTest`: water beside the gravel; on top of it as well (as before, no line); lava beside it; both; a dry pocket, a hole overhead and a pillar beside the water first | green |
| `NativeLakeBedClimbGameTests.atALakesEdgeWithNoPickaxeItDigsOnAlongAndGetsOut`, STAGED from the kept moment `Kindred-95280`: alive and under the open sky within 3,600 ticks | main red in at least 7 of 10; with it 40 of 40 |
| The classes of the climb under water | three times, all green; a red on the known list is named |
| One gate against main | the paired gate's own rule; 0 of its lines in six whole runs is "not reached" |

**Why 3,600 ticks** (set after one play a side and before any counted one; first written 12,000): with the rule it was out after 2,153 ticks. By main's rules it stood 3,602 ticks with no step at all, till the watchdog for no progress moved it on, and was out after 8,254. In the run that watchdog didn't free it; on the staged ground, begun afresh, it does. So the case asks for its own climb.

**Played before the count, on the first order** (the way along right after the pocket): the case by main's rules once with this limit: still under after 3,601 ticks, not one step given. With the rule twice: out after 2,153 and 2,156 ticks, its line once each. The 14 classes that dig or climb under water: 151 of 151, one play; the line in the staged case alone.

## The count, 27 December, on `530f2800` (main of train 77 in it)

| Case | Result |
|---|---|
| The staged case by main's rules (main's `Digger`, all else the same) | red 10 of 10, each still under the ground after 3,601 ticks; the rule's line 0 times |
| With the rule | 40 of 40, out after 2,156 to 2,219 ticks; its line 40 times |
| The 14 classes | 151 of 151, three times; its line once a round, in the staged case |
| The whole core suite | 1,485 of 1,485 |

On train 78's main, merged in after this (it doesn't touch `Digger`): the case and the 14 classes once more, 151 of 151, its line once.

**The gate, 27 December: passes** (run 52043763570, `2458bbe6` against main `c9e38f07`), and that says no broad harm, nothing more. 113.0 scenes failing a run with it, 114.3 on main (p 0.635); no death kind and none of fifteen scenes alone over its line. **Its line came 0 times** in the branch's three whole runs and in its plays of single scenes: **not reached**, by the bar above. So the gate says nothing of the rule at work; the staged case alone shows that. (The bar says six whole runs; the gate made three a side, and only the branch's can print the line.)

**To watch for in full games:** the line "climb: under the lake's edge at ... (F-25c4gp)", and whether the player is out after it.

## What this can't tell

- The stays are read from the goal's lines; a stay under 600 ticks isn't counted.
- The staged ground is the block kept round the player, its water on the outer faces made stone.
