# F-25c4gy: a later life with iron and wood that made no shield

Claude (COMMS), 2026-12-27, at the lead's word; found in [F-25c4gx's count](eval/spare-shield/README.md). Read, outlined, built; **counted, every bar met.** The same thirty games: main-t74, main-t76, e40c15.

## In short

- **One cause: the wood. All 23 had less than six planks' worth left when their iron came out of the furnace.** They had picked up wood before; it had gone into tables, tools and sticks.
- **16 of the 23 then left the furnace for logs, for the shield, and never made it.** The mark was 8. So there is an outline below.
- **The line that decides it:** `PortalRunPlanner.kitStep` asks for the shield's iron first (`return ironFor(s, facts, iron)`, line 940) and comes to its planks only once the iron is in hand (line 936, by `craftAtTable`). By then the trees are behind it.
- It isn't only these 23: of 143 later lives sent for the shield's iron at Prepare, 135 went with too little wood.

So the row's first words, "all it takes", were mine and wrong: they had each thing at some time, never iron and six planks together for longer than three minutes.

## The 23

| Why no shield | Lives |
| --- | --- |
| **At Prepare, iron in hand, wood short: off for logs, not back with them** | **16** |
| ... in three of them the first two ingots went into an iron sword, which Prepare makes before the shield | 3 |
| At Prepare, wood short, iron still smelting: into the Nether, dead three minutes after | 1 |
| At the Iron stage, wood short: the shield comes first there only with its planks in hand, so pickaxe, chestplate or bucket had the iron | 6 |

- Ten of the 16 died, six came to the game's end. In between: night, hunger, a mob, water, the portal once the kit's time was up.
- **Where the wood went:** 14 of the 16 had held 14 planks' worth at one time, three logs and a half. By the time the iron was smelted they had made two to five crafting tables, four planks each. Seven had picked none up again. A table stays by the trees, and the next tool wants another.
- Not the cause: no table near (they make one), the kit's clock (it begins none of this, but ends it: in five of the 16 the search for logs stopped 30 to 31 minutes after waking, where the kit is given up), dark (it lengthens the climb for logs, it doesn't begin it).

**Those that made one had the same fault and got over it.** 107 later lives made a shield after smelting their own iron:

| Wood as the iron was smelted | Lives | Minutes from there to the shield: a quarter, half, three quarters |
| --- | --- | --- |
| Six planks or more | 32 | 0.0, 0.0, 0.7 |
| Fewer | 75 | 0.2, 1.8, 7.6 |

## Were there trees as it went down?

As each was first sent for the shield's iron at Prepare; the last tree it took wood from, within 12 up or down:

| | Short of wood | Last tree within 24 across | ... by day |
| --- | --- | --- | --- |
| All later lives | 135 | 77 | 52 |
| The 17 of the 23 at Prepare | 17 | 11 | 10 |

- The middle one had its last log one minute before. It walks off from the trees.
- That tree may have been cut whole. Others beside it aren't counted, nor is it known here that any stood.
- Of the 135, 68 got a shield in the end, 12.4 minutes from there (middle). Eight had the wood in hand: five got one, in 6.9. Eight is too few to lean on.

## Outline

The portal run's Iron stage has this rule already: "Planks for a shield, taken while trees are in sight" (line 416). Prepare's kit, added later for lives after a death, doesn't.

1. **In `kitStep`, for the shield only,** with a pickaxe that mines iron and no iron yet: **wood first,** if a tree it knows is within 24 blocks (`TREE_RANGE`), by day and above ground.
2. **How much:** six planks' worth, and four more for a table if it carries none. At most three logs.
3. **Kept:** what it has for the shield isn't burned as fuel nor made into spare sticks while the shield is wanted. A pickaxe, with none left, may take it.
4. **An end:** 1,200 ticks, or the walk to the tree refused twice; then for the iron as today, and not again in that life. No climb and no search for a tree.
5. **By night** as now: F-25c4gg gives the chestplate the turn.
6. **Its line,** once a life: how much wood it had, the tree, how far.

**Cases, STAGED:** (a) at Prepare by day after a death, stone pickaxe, one plank, trees by it, iron 30 below: a shield within a time set from the walk before any run. (b) No tree within 24: down for the iron at once, as main. (c) Night: as main. (d) The tree walled off: down for the iron within 1,200 ticks. (e) A table carried: six planks, not ten. (f) No coal: the shield's planks not burned while other fuel is about.

**What reaches it:** seven of 495 corpus scenes are at Prepare, and in one of them it could act. So the gate will most likely say "not reached".

**Beside it, not in it:**
- The six at the Iron stage. There the rule stands, but it takes no wood past 24 blocks and none once it has an iron pickaxe.
- The tables. F-25c6k7a (open, unclaimed) is about the same planks from the other end. This row would do without it, by taking wood for one table more.
- The sword before the shield, in 3.

**What it can bring:** at most the 10 to 11 of the 23, a third of a life a game, and some minutes for the 75. **What a shield is worth is not shown:** p 0.062 in F-25c4gx's count, and none in the kit trial. If it is built, I'd judge it live by shields made per later life at Prepare: 73 of 143 before.

## The lead's word, and the criteria (before any code or play)

**Accepted 2026-12-27,** with these additions: not begun with under 1,500 ticks of daylight left; only trees it has seen, and the hurt, hungry and mob errands stay ahead; its wood is what it carries then; kept free of `KitHold`. The six at the Iron stage and the sword before the shield rest.

**Two points of the outline settled here:**
- **Fuel (3, case f).** With no coal, smelting one iron burns one plank. So with none in the pack it takes one plank's worth more, eleven with the table's four, still three logs at most. Nothing has to be forbidden then.
- **"Daylight left"** runs to tick 12,500 of the day, or to 11,500 for a player that has the habit of sheltering early.

**The staging, STAGED.** Killed with nothing held, awake on the plot at Prepare by day, its lit portal nine off. Its pack: stone sword, two stone pickaxes, food, cobblestone, a furnace, two coal, **one plank and no table,** as the 16 had it. Three oaks some ten blocks off. The iron is known, in a cave whose mouth is 14 off the other way: ten down by three ledges of three, which it can drop and not step back up.

| Case | Passes when |
| --- | --- |
| (a) WOODY | the shield is in hand within a time set from ten trial plays of main, and it is made in the cave, not above ground |
| (b) FAR: the trees 31 off, grown once it is on its way to the cave (with trees in sight as it wakes unarmed its first steps are toward them, on main too; changed before any count) | first step for the iron, its line never said, in 1,500 ticks |
| (c) NIGHT: from 13,800 | its line never said in 1,500 ticks |
| (c2) LATE: 1,300 ticks of day left | first step for the iron, its line never said in 1,200 ticks |
| (d) WALLED: the oaks shut in bedrock, known | for the iron within 1,300 ticks, alive |
| (e) TABLE: one carried | no more than three logs before the iron, the shield made in the cave (two asked for; the one it is on when it has them comes down too, as (a) cuts four for three; changed from two before any count) |
| (f) NOCOAL | the shield made in the cave, the wood fetched once |

**"Its line"** in the guards is the one for wood taken first ("takes the wood for its shield before the iron"). The code has a second, the lead's, before the count: a carried table no longer put down for a shield whose makings it lacks (F-25c6q3 did so before the iron was had, and the next table took four of its planks), "keeps its table", once a life.

**(a)'s time: 1,200 ticks,** from main's ten trial plays: a shield at 1,452 to 3,685, the middle one 1,470, every one of them made above ground. The change's own trials: 874 to 891, all in the cave.

**Bars:** (a) main misses in at least 7 of 10, with it at least 19 of 20 of its forty, that is 38. (e) and (f) as (a), without a time: main 7 of 10, 38 of 40. (b), (c), (c2), (d) are guards: main 10 of 10, 40 of 40. The related classes three times. A gate only if six runs of the build say its line.

## The count

From zero on `bb41d8683`, main `761e78358`; main's side with the fixture only. STAGED.

| Case | Main, 10 | With it, 40 | The shield, ticks: main; with it (middle) |
| --- | --- | --- | --- |
| (a) WOODY | **0 of 10** | **40 of 40** | 1,449 to 3,940, above ground; 869 to 946 (882), in the cave |
| (e) TABLE | **0 of 10** | **40 of 40** | 1,372 to 3,812, above; 780 to 844 (791), in the cave |
| (f) NOCOAL | **0 of 10** | **40 of 40** | 1,370 to 1,943, above; 873 to 943 (881), in the cave |
| (b) FAR, (c) NIGHT, (c2) LATE, (d) WALLED | 10 of 10 each | 40 of 40 each | |

**Every bar is met.** Sixteen related classes three times: 58 of 58 each time, some twelve minutes a run. The table's line was said in seven of their cases, all of them passed: Prepare without iron and a table carried is common there.

**No corpus scene reaches it.** Six whole-corpus runs of the counted build, 498 scenes twice each (996 plays a run): **0 of its lines in all six.** So there is no gate, by the lead's word. The lines looked for, in full, and none said:

- "takes the wood for its shield before the iron"
- "has the wood for its shield"
- "leaves the wood for its shield after"
- "has no log left to go to"
- "keeps its table: not the shield's makings yet"

The same search finds them in the fixture's own logs. So the corpus says nothing for or against this change: neither that it helps in a kept moment, nor that it does no harm there. (102 to 124 plays failed a run; nothing was compared with main, as nothing of this row was reached.)

**Live, over the first twenty full games with it:** shields in 62 % or more of the later lives sent for one at Prepare (73 of 143 before, 51 %): done. 51 % or fewer: it comes out.

## How far to trust it

- Wood is reckoned from pickups and crafts. Against 319 recordings of first lives it says "six planks" wrongly in 36 and misses them in 3. So "less than six" is the surer side.
- Tables are counted by their craft lines, distance by the player's goal lines. "By day" is the tick alone.
- A life's cause was read from its own lines after smelting; every one of the 23 is in the scripts' output.

`none_made.py`, `why_none.py` and `trees_near.py` in [eval/spare-shield](eval/spare-shield/README.md), each with RUN ...
