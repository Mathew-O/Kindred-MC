# Why Sol's walk to dig for stone was refused 39,031 times

2027-01-02. A read of the code (`c8967efe3`) and of run 53258313310's world 101 log (build `7bb93b7e`; `BuildRunner.java` is the same in both). Nothing was changed or run. The count is from [E-74](https://github.com/Mathew-O/Kindred-MC/blob/claude/e74-instant-loops-0102/docs/evidence/E-74-instant-loops.md).

## What happened

Sol stood at -456, 59, -294, four blocks under the floor of the cabin it had just begun at height 63. It had been mining and crafting there a second earlier. The cabin needed cobblestone.

- `BuildRunner.fetch` counts a player within four blocks of the site, up to four below its floor, as `nearSite`, and walks it to a spot off the site before it digs (`BuildRunner.java:893`).
- The walk could not start: `expanded 1, standing true; the goal standable true, on grass_block`. The navigator found no first step from where Sol stood. It walks; it neither digs nor pillars.
- The target was not the fault. `offSite` does aim at `box[1]`, not the floor, but here the two are the same height and the spot was standable.
- The way up that can dig and pillar (`backUp`) is not asked: before the branch it is skipped on a trip and near the site (`BuildRunner.java:546`).

## Why it was offered again every other tick

A step the build needs is not counted as its failure (`BuildRunner.finished`, lines 1103 to 1108). The runtime tells the campaign (`PlayerRuntime.buildTaskFinished`), which sets a step aside after three failures, but `BuildRunner` never asks what is set aside. So the next call builds the same walk from the same cell.

## What would repair it

**First, the means** (the real cause): a player below the floor that needs stone climbs out by `backUp` before it is sent on a walk, or digs its stone where it is if that is clear of the build. Which of the two is not chosen here.

**Then the general rule**, for walks that fail for other reasons: a project step that the campaign has set aside from this cell is not offered from it again, for a minute, and the runner is told, so that it tries another way or says it is blocked.

| Harm | When |
| --- | --- |
| Up to a minute lost | A mob, a player or the player's own fall blocked it for a moment |
| A player stands idle | The project has only one step it can offer |
| Builds that end early | If these failures are counted instead: eight end a build |

The rule would also cover Echo's refused pillar in the same game. It would not cover the walk to fallen food, which ends as completed.

## Not shown

The blocks round Sol were not read, so a staged shaft is a guess at the place, and only a full game will show whether the 39,031 are gone. Also not shown: how often either fault happens outside this game.

## The repair's bar (E-08c1), written before any repair

2027-01-02. Means only: a player below the floor that needs stone climbs out by `backUp` before it is sent on a walk. The retry rule is a separate change.

**Staged case** (`NativeBuildBelowFloorGameTests`): three cobblestone to build and none held; the player at the foot of a one-wide shaft, four below the floor and two out from the build. On `c8967efe3` it fails, 3 of 3 locally: the wall is never begun, and one run asks for the walk over 2,000 times.

| # | Measure | Bar |
| --- | --- | --- |
| 1 | Staged case on main, counted | fails at least 14 of 20 |
| 2 | Staged case with the repair | passes 40 of 40 |
| 3 | `NativeBuildGameTests` and `NativeBaseGameTests`, main and repair | no case fails more with the repair |
| 4 | In the staged case: blocks gone under the three wall cells | none |

**Against it:** the climb out breaks or digs under the build; or a builder working from a hollow beside its build (a crater, which line 546 leaves alone on purpose) now walks off and finishes later or not at all.

## The count, changed before any counted play

2027-01-02, after Engineering's read. No play had been counted.

**Repair, narrowed.** As first written it climbed out before every walk from below the floor. In a hollow with a step out, each stone mined left the builder a block down, and it went back to its build between blocks. It now climbs out only where the walk off the site has just failed from that very cell.

**Cases** (`NativeBuildBelowFloorGameTests`, 14): twelve shafts, two, three and four deep on each side of the build, two or three out; and hollows one and two deep with a step out. One local run of each on `c8967efe3`: all twelve shafts fail, both hollows pass. With the repair all fourteen pass.

| # | Measure | Bar |
| --- | --- | --- |
| 1 | Each shaft on main, 20 plays | fails at least 14; any that does not is named |
| 2 | The twelve shafts with the repair, 40 plays each | all pass |
| 3 | Both hollows, main and repair, 20 each | built 20 of 20; middle ticks no more than 1.25 times main's; no cell dug or placed that main does not dig or place |
| 4 | `NativeBuildGameTests` and `NativeBaseGameTests`, main and repair | no case fails more with the repair |
| 5 | Under the three wall cells, every case | nothing taken |

These replace the table above. Which block is mined off the site varies from run to run, so bar 3's cells are compared as the union over each side's plays, and a cell outside main's union is reported with what it was.

## The counted bar

2027-01-02, Engineering's change to save runner time, committed before any counted play: the twelve shafts are one cause twelve times. It replaces rows 1 to 4 above; row 5 stands.

| # | Measure | Bar |
| --- | --- | --- |
| 1 | Each shaft on main, 10 plays | fails at least 7; any that does not is named |
| 2 | The shafts with the repair, 20 plays each | at least 19 of 20 in each and 236 of 240 in all; every failure read and explained |
| 3 | Both hollows, main and repair, 20 each | as row 3 above |
| 4 | `NativeBuildGameTests` and `NativeBaseGameTests`, 10 runs a side | no case fails more with the repair |

Main's hollows are brought to 20 by ten further runs of a copy of the class holding only the two hollow cases.

## Counted

2027-01-02, [run 53281017113](https://github.com/Mathew-O/Kindred-MC/actions/runs/53281017113): main's code `f8ea7b37` (hollows also `9e4bc0c5`), the repair `2daf5065`.

| # | Result | Met |
| --- | --- | --- |
| 1 | Main fails 10 of 10 on each of the twelve shafts, 120 of 120, never having begun the wall | yes |
| 2 | The repair passes 20 of 20 on each, 240 of 240 | yes |
| 3 | Hollows built 20 of 20 on both sides; middle ticks 252 against 235 (1.07) one deep, 272.5 against 300.5 (0.91) two deep | yes |
| 3, cells | One deep: none outside main's. **Two deep: six cells dug that main never dug** in its 20 plays (`-4,-1,-1`, `-6,-1,-2`, `-6,-1,-3`, `-7,-1,-1`, `-7,-1,-2`, `-8,-1,-1`) | **not as written** |
| 4 | Build and base classes, 10 runs a side: none failed, 120 of 120 each | yes |
| 5 | Nothing taken under the wall in any play | yes |

**The six cells:** stone of the ground's top course, four to eight blocks west of the build, like the ones main mines there. In the repair's 40 hollow plays the walk off the site never failed and the climb was never asked, so the new branch ran in none of them and the code path there was main's. The bar did not allow for which stone is mined varying from play to play; it is recorded as missed as written.

**In the suite** only three shafts join (two deep to the west, three to the south, four to the east) with both hollows; the other nine are the evidence above.

## The guard counted again, its bar written before any of its plays

2027-01-02, Engineering: row 3's miss stands, and the guard is counted again from a better bar. Its fault was that it never asked how far main differs from itself. Both hollows with the repair, 20 fresh plays each; main is not played again.

| # | Measure | Bar |
| --- | --- | --- |
| G1 | The new branch (climbing out after a failed walk), read from its log line | in 0 of 40 plays |
| G2 | Built | 40 of 40 |
| G3 | Middle ticks against main's recorded 235 (one deep) and 300.5 (two deep) | no more than 1.25 times |
| G4 | Every cell dug, printed | natural ground off the build's site; none under the build, none of its own blocks, none next to its walls |

**A fault found in the code before these plays.** `offWalkFailedFrom` was set by any walk not completed, and a walk broken off by a threat or a meal also ends so: an interrupted builder in a hollow would have climbed on coming back. It is now set only where the walk found no walkable route. The 240 shaft plays stand: all 480 of their failed walks read `No walkable route`, so a walk that fails by itself is not touched. The suite's 20 plays of each shaft start again on the new code.

### The second count

2027-01-02, [run 53288768906](https://github.com/Mathew-O/Kindred-MC/actions/runs/53288768906), `bd1da83f`, the five suite cases 20 times each.

| # | Result | Met |
| --- | --- | --- |
| G1 | The climb after a failed walk ran in 0 of 40 hollow plays; it ran in 60 of 60 shaft plays, so the line is read | yes |
| G2 | Built 40 of 40 | yes |
| G3 | Middle ticks 252 against 235 (1.07) one deep, 277.5 against 300.5 (0.92) two deep | yes |
| G4 | Dug, one deep: `-6,-1,-1` `-7,-1,-1` `-7,-1,0` `-8,-1,0` `-9,-1,0`. Two deep: `-4,-1,0` `-6,-1,0..2` `-7,-1,0..2` `-8,-1,0..2` `-9,-1,0`. All the ground's top course (y -1), 4 to 9 west of the build; none under or beside the wall, none of its own blocks; placed, only the three wall blocks | yes |

The three shafts passed 20 of 20 each. With the first count's plays, each of the five suite cases has 40 of 40.
