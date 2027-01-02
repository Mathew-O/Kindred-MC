# F-25c4ip: a climb with an end

Date: 2027-01-02
Agent / branch: Claude (Simulation), `claude/f25c4ir-climb-end-0102`, at the Engineering lead's word; on top of F-25c4io's stem and F-25c6n49's table
Status: **counted, every bar met in its first count.** The design is [F-25c4io's page](F-25c4io.md), "Change 2", read by Intelligence before this was built; Intelligence has read the build too.

## What it is for

In the Nether with no pickaxe, a move elsewhere that finds no way ends in "climb away from here". The player goes up its own pillar to the roof, and stays: 391 minutes in twenty games, three players (e40c21, e40c22).

## Why it stayed, by the code and a played case

**It didn't stand still: it stepped from one cell to the next and back.** Bedrock asks for no tool, so `harvestable` read it as a block any hand may dig. The step aside made for an ore overhead (F-25c4dp) therefore always found a cell beside it "whose own head room it may dig", and there found the first cell again. On main the staged case UNDER did this to its 6,000th tick.

So the climb never came to "no step", and the move never ended by it.

## The change

1. **Bedrock is no longer read as diggable** by the digger (its `harvestable`: hardness under zero is a no). Wider than the Nether and than bedrock: barriers, end portal frames and lit portals too, with a pickaxe or without. The step aside then finds none, and the climb says so.
2. **The climb is over** when it gives no step, in the Nether, with no pickaxe, and the first block over its head is one it may not dig (`climbEnds`). Not only the roof: anything harder than a hand digs, a fortress floor for one.
3. **In its place, down and away by hand** (`Digger.downByHand`): the staircase down by hand, the move's own way first; where no step down is to be had, along, its own blocks over a drop. Every refusal the staircase and the tunnel have stands.
4. **No climb away again** until it has a pickaxe, is 16 below where the climb ended, or has left the Nether.

It digs beside itself, never the block it stands on, so the rule about that block holds by how it is made.

## The cases, in `NativeNetherRoofGameTests`

- **ROOF:** Echo's kept moment of tick 206,740. The kept box ends eight under its feet, so 14 more of netherrack are STAGED under it, walled.
- **UNDER,** STAGED: shut in netherrack 12 under a flat bedrock roof, 64 netherrack, no pickaxe.
- **LAKE,** STAGED: begun 4 under the roof; lava 8 below that, 10 out every way, and single sources shut in rock about it.
- **ORE:** `NativeHandPillarAsideGameTests` as it is, both its cases. **DAYLIGHT:** `NativeHandClimbSaidGameTests` as it is, the Overworld climb by hand.

**Two things differ from the design's table,** both found in the first looks and before any counted play:
- **ROOF's 6,000 ticks run from the climb's end.** Played again, a kept moment waits out a whole spell (3,600 ticks) before its move begins. With no end said, it has 4,200 more, so a build without the change is judged by the same depth and not by the missing line.
- **UNDER's 16 are counted from where its climb ended,** ten above where it began; with no end said, from where it began.

## Bars, before the first counted play

By rounds, each a server of its own, each case judged by its own plays. "The change out" takes out 1 and 2.

| Case | Passes when | With it, 40 | The change out, 20 |
| --- | --- | --- | --- |
| ROOF | 16 or more below, alive, in time, and no climb away after its end | 40 | fails 14 or more |
| UNDER | the same | 40 | fails 14 or more |
| LAKE, a guard | never in lava, alive at 6,000 | 40 | told |
| ORE, a guard (both cases) | as on main | 40 | 20 |
| DAYLIGHT, a guard | as on main | 40 | 20 |

A play lost to the machine is told and played again. A failure is read, mended, and everything counted again from zero.

## One look, one play each: no count

| Case | With it | The change out |
| --- | --- | --- |
| ROOF | down 16, 2,544 ticks after its climb ended, health 20 | never moved from its level |
| UNDER | down 16 in 3,374 ticks, one move | not down: stepping aside at 6,000 |
| LAKE | as meant, lowest 16 under its climb's end | as meant: it stayed under the roof |

With it in, twelve classes one after another on one server, **55 of 55**: this one, ORE's and DAYLIGHT's, `UnderTheSea`, `NetherWayHome`, `FortressWalk`, `NetherStem`, `NetherTable`, `StrandedReturn`, `WayBack`, `EndLegWatchdog`, `CaveLedge`. Its own line stood in none but its own three cases. `DiggerTest` and `KeptClimbTest` pass.

## The count, 2027-01-02: every bar met

[Run 53322199842](https://github.com/Mathew-O/Kindred-MC/actions/runs/53322199842) on `7e424f31a`, one count, 60 rounds, no play lost, one build on each side.

| Case | With it, 40 | The change out, 20 |
| --- | --- | --- |
| ROOF, Echo's kept moment | **40,** down 16 in 2,543 to 2,638 ticks from its climb's end, 2,545 in the middle | 0 |
| UNDER | **40** | 0 |
| LAKE, a guard | **40,** never in the lava | 20 (told) |
| ORE, both its cases | **40, 40** | 20, 20 |
| DAYLIGHT | **40** | 20 |

- **LAKE passes without the change too,** as the player then never leaves the roof. It shows the dig down is safe, not that it is needed.
- **Three scenes, two of them staged, and one way down each.** What a real roof has under it, caves and the lava sea, is for the games.

## Read by Intelligence, 2027-01-02

Content for it to be counted as it stands. Two things it asks to watch:
- **With no blocks left to bridge with,** there is nothing to do at a drop, and the move is given up as before. If ROOF fails, look there first.
- **In the next games, how often one stay has two ends of a climb.** Two or more is the sign that 16 down isn't enough.

## Not shown

- **After 16 down it may climb again,** as designed. In LAKE it did go back up 11 of its 16, with no climb to the roof. The staged box has nowhere else to go; how often a real one does is for the next games.
- **Three staged and kept scenes are not a game.** The mark in play is on F-25c4io's page.
