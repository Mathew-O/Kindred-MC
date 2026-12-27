# F-25c4gv: the step down it digs under a lake is taken, not filled and dug again

Date: 2026-12-27
Agent / branch: Claude (LOOPS), claude/f25c4gv-own-step-down-1227, at the lead's word; found in main-t77's ten games (e40c15); a child of F-25c4
Build: on F-25c4gp's head `7cf62fd84` (#1088, train 79's main in it), which changes the same method
Status: **in review** (counted 2026-12-27, every bar met; the classes three times, red only where the same is red without the rule; its gate passed, 52100073300; open until whole games show it)

## What was seen

606 Kindred, no pickaxe, was under a lake for the last 25,000 ticks of its game. **For some 7,400 of them, six minutes, it stood at 177, 51, -74 and dug one block of dirt at 178, 50, -74 and put it back, 260 times** (ticks 276,945 to 284,312). In the other nine games such a fill came twice, once each.

**Why, by the code** (`Digger`): on its way out from under the water it asks for a tunnel along its own level first, and for a step a level lower where every way along is refused.
1. The level is refused. It digs the floor ahead for the step down: "a level lower: clear".
2. Asked again, the tunnel comes first. It sees an open cell it dug itself over a drop, here its own old stair, and fills it as "a pit it dug itself".
3. With the floor back, the level is refused again.

## The rule (the lead's outline)

- **A step a level lower that the way out from under the water has dug is not filled by the same way's tunnel.** It is remembered until that way begins afresh: a step up taken, or 600 ticks without asking for it.
- **Kept while the step down is given, too.** The first version forgot it as the step was given. Asked again before the player had set off, the tunnel filled it once more: one of two plays failed so.
- **A step it can't take after all is let be:** the staircase turns to the next side, as it does for any side refused.
- **As before:** a pit of its own that isn't such a step is filled, under the water and in every other tunnel.
- **It says so once a spell of 600 ticks:** "climb: its own step a level lower at ... left open under the water, not filled (F-25c4gv)".

## Cases and bars, before the count

| Case | Bar |
| --- | --- |
| Core, `DiggerTest`: the step dug is taken and never filled, also when asked again before it has set off; one it can't take is neither filled nor dug again; a pit of its own is filled as before, under the water and over a cave | green |
| `NativeLowerStepGameTests.theStepDownItDigsUnderTheLakeIsTakenAndNotFilledAgain`, STAGED from the kept moment `Kindred-280300`: more than two blocks from that cell within 1,200 ticks, alive, no cell round it filled twice | main's `Digger` red in at least 7 of 10, by one cell filled three times; with the rule 40 of 40 |
| The classes that dig or climb under water | three times, all green; a red on the known list is named |
| One gate against main | the paired gate's own rule |

**STAGED in four points:** the player stands where it stood for the loop, two blocks from where the recording begins; the hour is held; the water on the box's outer faces is stone; what lay dropped is left out. Its bag, hunger, health and its goal's memory are the recording's.

**Played before the count:** by main's `Digger` twice, red both times, one cell filled three times within 110 ticks. With the rule six times: gone down the step after 63 to 66 ticks, no cell filled.

## The count: every bar met (2026-12-27, Actions run 52067853175, c325e6bc9)

| | With the rule, 40 plays | The same tree with F-25c4gp's `Digger` (7cf62fd84), 10 plays |
| --- | --- | --- |
| The staged case | **40,** gone down the step after 62 to 70 ticks | **fails 10,** one cell filled three times within 100 to 105 ticks |
| Cells filled | none | - |
| Its line | once in each | never |

## The classes, three times (2026-12-27)

31 classes that dig or climb, under water or up a stair, the staged case among them. **Two tests were red in every round, and red as well without the rule:** both of `NativeSeabedWaterGameTests`, "It saw the sea over its tunnel from the shore: 136 water seen".

| | Rounds | Red |
| --- | --- | --- |
| With the rule | 3 | those two each time, nothing else |
| 7cf62fd84, without it (30 classes) | 2 | the same two each time, nothing else |
| `NativeSeabedWaterGameTests` alone, with the rule | 2 | none |

They fail as their ground is set, before a block is dug, and only in company with other classes of this list. Eight of the classes together are enough, either four of them are not; there the player sees water within eight blocks and none beyond, however often it looks. It is not this rule's: the game keeps the shape of the first still water it is asked about, for the whole run, and there the first lay under more water (F-22c226, found and mended since, #1113).

## The gate (2026-12-27, Actions run 52100073300): passes

480f7ab16 against main 970e8b5d8 (train 81), six runs a side, 498 scenes; neither side has F-22c226.

| | With the rule | Main |
| --- | --- | --- |
| Scenes failing a run | 122.8 | 116.7 (p 0.036; it stops at 0.03) |
| Killed by zombies, all runs | 224 | 196 (corrected p 0.216, to be read at 0.35) |
| Ten scenes alone, ten plays a side | 35 failed | 39 |

**The rule acted in none of the six runs:** its line came 0 times. The first time it leaves a step unfilled it always says so, and until then the `Digger` decides as main's does. So the two sides played the same decisions, and the difference in the table is not this rule's. By the same fact the gate shows no harm and no good of it: the staged count and whole games do.

## What it does not do

**It doesn't free a player from under the lake.** The staged ground played on for 7,200 ticks, once a side, uncounted: by main's `Digger` it never left the cell and filled the one block 148 times. With the rule it went down, came up on two other sides, stood waiting for a step and moved about under the water, and was still under the lake at the end, seven blocks lower. The lake itself is F-25c4gq's and F-25c4eo5's.

**Nor 505 Echo from under the sea (e40c16, read 2026-12-27).** In twenty more games the same loop came to two players: 505 Echo at -92, 47, -49, one block filled 734 times, 155 minutes in filling and clearing and 174 at that place, to the game's end; and 8675309 Kindred at 250, 54, 234, 279 times, 45 minutes. Echo's kept moment (`Echo-189800`), staged as 606's and played for 7,200 ticks, three times a side at the lead's word, uncounted (a first pair gave the same):

| | With the rule | Without it |
| --- | --- | --- |
| In filling and clearing | 360, 733, 886 ticks | 5,986, 5,991, 5,986 |
| One cell filled, at most | 1, 2, 1 times | 17 each |
| Waiting for a step | 4,796, 3,341, 1,200 ticks | some 1,200 each |
| Farthest from where it stood | 3, 4, 5 blocks | 1 |
| **Out: more than 12 blocks off, or at a step of its goal, at the end** | **0 of 3** | 0 of 3 |

It stands in a hill on the sea's floor with water on every side; the way out is up and a swim, which this rule does not give. So those minutes are not this rule's to win; F-25c4hb (COMMS) takes them up.

**303 Kindred's kept moment (e40c16, tick 226,600), played by STRONGHOLD** with this rule merged into main 498b50187, ten plays of some 4,150 ticks: "fill" 0 times, where main has some 140 a play; its line once in each. Still under the sea in 9 of 10, dry, two blocks lower; one came out. Those nine then open and seal their shelter by turns, some 20 times a play; not read yet, and not known to be this rule's doing. What gets Kindred out there is a change of STRONGHOLD's own, on trial (F-25c4hc). Without this rule that change digs and fills the one block some 140 times too, until "try elsewhere" sends it off after 3,600 ticks (STRONGHOLD, 2026-12-27); so both are wanted there.

## Read next

Whole games with it on main: no cell filled more than twice "out from under the water", and where a player with this line stands 1,200 ticks later.
