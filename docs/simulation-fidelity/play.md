# The simulator's play, mended by its largest class

2027-01-02 · Simulation · branch `claude/sim-explore-heading-0102`, on top of #1311 and the join shield
Status: the water mended, the obsidian tried and not; deaths next. At the Engineering lead's order. **Old scenes, not held out.** Rust–Java 417 of 417 strict at every step.

Each step was scored by itself, by both label sets: `baseline.json` of 22 December and `labels-main-a7ef2cc3d.json` of 28 December. Failures caught, then passes called pass, then balanced accuracy.

| Step | Spells, 22 Dec | Spells, 28 Dec | Deaths, 22 Dec | Deaths, 28 Dec |
| --- | --- | --- | --- | --- |
| The verdict alone (#1311) | 9/19, 46/67, 0.580 | 5/10, 55/74, 0.622 | 25/35, 108/161, 0.693 | 20/31, 121/174, 0.670 |
| 1. The [join shield](join-shield.md) | 8/19, 46/67, 0.554 | 5/10, 55/74, 0.622 | 22/35, 112/161, 0.662 | 19/31, 128/174, 0.674 |
| 2. It explores one way at a time | 7/19, 46/67, 0.527 | 5/10, 56/74, 0.628 | 22/35, 115/161, 0.671 | 17/31, 131/174, 0.651 |
| 3. A look refused isn't its whole step set aside | 7/19, 47/67, 0.535 | 5/10, 57/74, 0.635 | 22/35, 114/161, 0.668 | 18/31, 131/174, 0.667 |
| 4. Ground under the scene | 6/19, 50/67, 0.531 | 4/10, **62/74**, 0.619 | 22/35, 115/161, 0.671 | 17/31, 131/174, 0.651 |
| 5. It looks only toward ground it can see | 6/19, 51/67, 0.538 | 4/10, 62/74, 0.619 | 23/35, 119/161, 0.698 | 18/31, 134/174, 0.675 |
| 6. A climb begun goes on up to the rim | 5/19, 53/67, 0.527 | 2/10, **66/74**, 0.546 | 23/35, 119/161, 0.698 | 18/31, 134/174, 0.675 |

**What it says so far: the simulated player does more of what the native one does, and for stuck spells it is a worse judge than before.** By the 28 December labels it gets out of 66 of the 74 spells the native player gets out of, where it was 55. It also gets out of 8 of the 10 it should not, where it was 5. With ten failures each scene is five points of balanced accuracy. For deaths it is about where it began.

**The ceiling, by the 28 December labels:** one native run in the simulator's place scores 0.94 to 1.00 on spells and 0.92 to 0.98 on deaths ([ceiling.md](ceiling.md)). The gap to it is the simulator's, not the game's luck.

**No movement of this size is shown either way.** 95% intervals: failures caught, 22 December, 9 of 19 (27 to 68%) to 5 of 19 (12 to 49%); 28 December, 5 of 10 (24 to 76%) to 2 of 10 (6 to 51%). Passes called pass, 28 December, 55 of 74 (63 to 83%) to 66 of 74 (80 to 94%).

### The failures no longer caught

Five scenes: four of the 22 December failures, three of the 28 December ones, two in both. What held the simulator, against the native runs' own lines:

| Scene | What held the simulator | What holds the native player | The old catch |
| --- | --- | --- | --- |
| `e40a20-79a9aad-404-kindred-135240` | It fell to its death 34 times, digging in for the night with no ground under the scene | Digs in for the night and makes a way elsewhere, by turns, without getting away | Accident |
| `diag-holepit-079bdc2-404-echo-28260` | Up and down its own stairs, looking for water | Nothing: all six runs of 28 December get out | Accident |
| `e40a20-79a9aad-31102026-echo-106260` | Afloat with no ground below, no step at all | Works all along: a branch mine for lava, a cut west for water, shelter | Accident |
| `e40a23-3115b1c-101-sol-120520` | Reached the top, walked back down to another corner, and waited there for day | At 2 health and hungry it climbs for food, and digs in for the night five blocks up. Out of the 8 blocks for its last 241 ticks only | Accident, though night stops both |
| `e40c4-b23acc0-303-kindred-200600` | Reached the top and walked back down to start a second climb | Digs its way up by hand for most of the time, then cuts north along the top | Accident |

**In none was it stuck where and how the native player is. So the lower figure is the truer one.** The 9 and the 5 counted faults of the simulator that happened to fall on scenes the native player fails. Nothing is tuned to win them back. What the native player does there and the simulator can't: climb for food when hurt, cut straight through, and make a way elsewhere.

## The water

Of the eight spells where the native player got out and the simulated one stayed, fetching water, five get out now. What was wrong:

- **It wandered.** Looking for water it walked to a place at random within 20 blocks, and as often as not back to where it began. The campaign keeps to one heading, 28 blocks at a time, and turns only where there is no way on. Step 2.
- **It stood.** One walk refused, and the whole step was set aside for 30 seconds; the campaign gives up that place alone and looks another way at once. Step 3.
- **Its scenes stood on nothing.** The native replay puts stone under an Overworld scene (F-27a10). The simulator had air to the bottom of the world. In three of the eight the native player got out not by water but by a log for spare sticks, from a tree whose foot the box cuts off: with no ground under it that was no tree. Step 4 puts four layers of stone and one of bedrock under every Overworld scene, as the test world has. The depth of four is mine, from the flat test world, not measured.

The climbs from deep down were two more faults, and both get out now:

- **It went back down its own stairs.** At the top it "explored" toward the floor beside the kept box, 16 below, which it could not see from there; the nearest it could get was the foot of its own climb. In one scene it did so 25 times. The campaign takes the ground's height ahead only where it sees it, and otherwise keeps its own. Step 5.
- **It stopped three blocks short.** It left off climbing as soon as it saw sky, in a slot with walls all round. The campaign goes on, once begun, while the ground beside it is two or more over its feet. Step 6.

None of the eight is left.

## The obsidian: tried, and taken out again

Four of the spells the simulator wrongly gets out of are casts for the portal frame. It cast wherever it stood; the campaign chooses a site four wide, five high and with room to stand before it, and clears it first. Built so, a block a step: **nothing moved** (spells 6/19, 50/67 and 4/10, 62/74; deaths 22/35, 114/161 and 17/31, 130/174). Clearing costs some hundreds of ticks of the 3,600. Taken out again.

The four are not one fault. From the native runs' own lines:

| Scene | What holds the native player |
| --- | --- |
| `diag-holepit-079bdc2-8675309-kindred-85640` | Looks for room for the frame, and then has no step at all |
| `e40a20-79a9aad-404-kindred-108100` | Clears its site, over and over, and digs in for the night |
| `e40a20-79a9aad-606-echo-70440` | Finds no way to the lava, and mines for other lava, hurt and hungry |
| `e40a20-79a9aad-404-kindred-54260` | Fishes, and drops surplus from a full pack |

The simulator has no full pack, no fishing and no such hunger for the work's sake. To copy each would be to fit four scenes one at a time.

## Left

- Deaths: 53 of 205 by the 28 December labels are wrong: 40 native passes die, 13 native deaths live. See [the join shield's page](join-shield.md).
- With ten failures in the newer labels, no mend for spells can be told from chance. What would help most is more native failures: more old scenes, or labels by the share of runs passed and not only where all six agree.
