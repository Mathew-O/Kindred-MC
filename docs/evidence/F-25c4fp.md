# F-25c4fp — A player with no step to take does not stand till the watchdog moves it

Date: 2026-12-23
Agent / branch: Claude (COMMS), `claude/f25c4fp-no-step-1223`, at the lead's word; from e40c14's one-offs (#952)
Build: main `125f8881f` (train 68) merged in; first looks on `5b54557e`
Status: in progress; criteria below committed before the fixture and the code

## The fault

When its plan gives no step ("waiting for a feasible step"), a player stands until the watchdog's three minutes are up, and is then moved on by a move that was open to it all along. In e40c14 54 of the 157
official stuck spells were at least half such standing, 162 of their 471 minutes; after 46 of the 54 there was no further spell within four minutes.

## The rule (the lead's, agreed before code)

- **No step for 200 ticks on end, and nothing it waits for on purpose:** the watchdog's own move is begun early, as F-35k begins one for a player pacing a ledge (`relocateFor`, `relocateStep`,
  `relocateEarly`). It runs to its end; a fight, a back-off and the other safety steps cut in as on any walk.
- **The purposes, one list, in core (`NoStep`):** dug in for the night; night under the sky; a hostile near; healing, only while it can heal (food 18 or more, or food in the bag); its own furnace burning in reach;
  a portal's cooldown; a hand-over under way. Lava or a drop beside it holds it too. **The Fortress and Blaze rods stages stay out of this version.** A plan left empty in any other words is said as a wait not on the
  list, and it stays.
- **The measuring stays honest.** An early move is no spell and does not reset the stuck clock, nor does ground stood on in it. Only a gain, or new ground on a step of the plan, resets it, as before.
- **No model call and no rescue from it.**
- **At most three on end** without progress; then the watchdog's own time.
- **An errand refused** three times is set aside for a minute, as before, and is not asked again from the cell it was refused in for 6,000 ticks (the lapse added at the lead's
  word while the count ran: no case lasts that long; by unit test, `RefusedHereTest`). As an early move ends, the walks refused where it began are let go.
- A line each time, and one when a purpose holds it, once each.

## Cases

**On their own ground (STAGED as every replay is):** the game's own capture of each spell, with the player's kit, health, food and memory (run 51222108962's records). Home, outside the captured box, is set where the log has it.

| Case | As it was | Pass |
| --- | --- | --- |
| **KINDRED**, 8675309 at 266,080 | Y 51, one plank and two sticks, 13.4 health, food 15, nothing to eat | having stood 200 ticks with no step, a step of its plan (not of the move) ends COMPLETED, within 1,800 ticks |
| **ECHO**, 707 at 166,520 | Y 19, 8 health, food 6, nothing to eat: it cannot heal, so it should move | the same |

**Guards, STAGED,** a player with no step and each purpose in turn: it does not move for it. Dug in for the night; night under the sky; a hostile near; hurt with food in the bag; its furnace burning; lava beside it. The portal's
cooldown and the hand-over by unit tests, with every purpose, the 200 ticks and the three.

**The clock:** with an early move made and no progress, the watchdog's spell is counted at 3,600 ticks and no later.

## Bars

- KINDRED and ECHO: main fails at least 7 of 10 of each; the change passes 40 of 40.
- Each guard and the clock: 40 of 40.
- The classes ×3 whose source names a move elsewhere, the watchdog's clock or its spells, or a plan with no step (`relocat`, `stuckTicks`, `stuckSpells`, `elsewhere`, `waiting for a feasible`,
  `no progress here`), but for this row's own and the replay classes: `NativeAskedTwice`, `NativeBranchAway`, `NativeBranchMine`, `NativeCastFloor`, `NativeCastWalkBack`, `NativeCavernLedge`, `NativeClosedShelter`, `NativeCornersInHand`, `NativeCoveredWalk`, `NativeEndLegWatchdog`, `NativeFactionRefusedLogs`, `NativeFightForDrop`, `NativeFortressBelow`, `NativeFortressLeash`, `NativeFortressWalk`, `NativeHerdPair`, `NativeLogsKeptOut`, `NativeNether`, `NativeNightWalk`, `NativeObsidianSiteSeen`, `NativeOnceATick`, `NativePortalCampaign`, `NativePortalNightfall`, `NativePrepareMakings`, `NativePrepareSpare`, `NativeRanch`, `NativeRelocateColumn`, `NativeRelocateUp`, `NativeRescue`, `NativeRescueRounds`, `NativeRoomForCraft`, `NativeSeaShore`, `NativeSeabedWater`, `NativeSealedPortal`, `NativeSpire`, `NativeStrandedReturn`, `NativeStrongholdTravel`, `NativeStuckSpellReplay`, `NativeSwimBack`, `NativeTableLoop`, `NativeToolsFirst`, `NativeTunnelPocket`, `NativeWakeAtBed`, `NativeWaterBox`, `NativeWeaponGiveUp`.
- A paired gate, its deaths and spells read.
- **e40c15's mark:** standing with no step in official spells from 162 minutes to 50 or less (`one-offs/idle.py`).

## The four miners (asked by the lead)

Four of the one-offs were branch mining counted as stuck, and the watchdog moved each player off. **They lost little:** each was mining again from the new place within about 800 ticks of the spell, and had its next iron 850
to 2,700 ticks after it (303 Kindred 1,532; 606 Kindred 853; 20261030 Kindred 1,453; 8675309 Sol 2,688). Nothing to mend.

## Why these two stood (found with the fixture; before any count)

**They had walled themselves in.** Hurt and outmatched, each put blocks beside and over itself ("Hole up: seal"), and the campaign sets such a block aside for 6,000 ticks so that nothing takes the wall down
(`taskFinished`). 8675309 Kindred's four went up at 260,616 to 260,640; its capture at 266,080 has the same four cells aside with 536 to 554 ticks left. So the stair up may not be cut through them, the walk home finds no way, and
there is no step long after the danger is past and the healing is done. 707 Echo's four are the same. **Of the other five of the seven, 505 Kindred has one cell of its stair aside after a refused step; the other four have
none by them:** their climb gave nothing for another reason, not looked into here.

**So the fixture plays each capture as its stand began, not as it ended:** what the player had set aside has 3,400 ticks more. As captured the walls' time was all but out, and main was back at its climb after 360 and 574 ticks (one
run each, not counted).

## The fixtures as they stand (settled before the count)

- **The two stands:** each capture's box, 33 by 33 and 17 high, is laid into stone 80 by 80 with six blocks of it over the box and open sky over that. A move elsewhere is 24 long; alone the box ended it at the test's own walls.
- **Guards, on Kindred's ground with one thing more, over 700 ticks:** MOB (a zombie that cannot move, walled in four off), FURNACE (its own, burning, beside it), EDGE (a drop of ten beside it), HEALING (2 health, food 18, eight bread: it
  stands until it is well, and only then moves on).
- **CLOCK:** the watchdog's time set to 600 ticks: its spell is counted then, in the middle of an early move and the new ground it stands on.
- **By unit test only (`NoStepTest`):** dug in for the night, night under the sky, a portal's cooldown, a hand-over, the Fortress, and three on end. **Dug in for the night cannot come up with an empty plan as it is:** the plan gives
  "Wait for daylight" there. The entry is on the list for the day it does.

## Found by the classes, and mended while the count ran

`NativeRescueGameTests.inThePitItAsksWithinAMinuteItsOwnMoveUnderWayAndTheReportSaysWhereItCanWalk` failed in the first round, for this change's doing: in a pit with no way out the three early moves are each refused and
their places set aside; the rescue's own move, begun at a minute, then took one of those headings and ended as it began. **A place set aside by an early move's own refused walk is open again when that move ends,** its failures
counted as before, so the watchdog's move and a rescue's find what they would have found with no early move. A place set aside before the move began stays aside.

The first mend tried, a heading none of them was refused at, was not enough and is not in: with all four headings refused, a rescue's rounds came one straight after another, three asks where main makes one
(`aPlanOfSevenStepsIsRefusedWithNothingMoved` and `aPlanWithAnUnknownStepIsRefusedWithNothingMoved`, one run each).

## The other four whose climb gave nothing (asked by the lead)

**Water, all four.** None had a cell set aside. Read from each capture's blocks and the console before it:

- **606 Echo, 149,120, at 199, 44, -4:** it had cut north and west over its head by hand; both landings have a lake's water beside them, and east and south there is nothing to climb onto.
- **8675309 Sol, 179,440, at 93, 33, 95:** the block over its head has water beside it, so every way up from there is refused.
- **606 Sol, 172,300, at 211, 45, -94:** "the water over its tunnel ... too wide to get out from under: 1 blocks along under it, no farther in 27 steps"; the climb handed back.
- **404 Kindred, 59,060, at -42, 59, -132:** the same line, 20 steps.

So of the seven, four stood by water, two inside walls of their own and one (505 Kindred) had a stair cell aside. **The refusals are right:** each of those cuts lets the lake in. What is missing is a way round: another place to climb
from. The early move gives them one; whether it gets them out is for the gate, as neither stand staged here is by water.

## The fixture's ground was wrong, and every count on it is void (2026-12-23, 15:30 UTC)

**A capture leaves its air out, and the fixture filled the box with stone before placing it.** So every open cell was rock: 0 open cells in either box, the player's own two among them, checked block by block. The counts made on it, main 0 of 10 of each
stand and the change 40 of 40 twice over, were of a player buried in rock, not in its pocket with the cave and its tunnels round it. The guards and the clock stood on the same ground. **None of them counts.** Found on F-25c4ft's first look, where a guard passed
for the wrong reason.

**Mended:** the box is emptied before the capture is placed. It has 1,746 open cells for 8675309 Kindred and 1,888 for 707 Echo, as many as each capture leaves out; the fixture counts them each time and refuses to run if they are not as many as the capture leaves out, or if the player's own two cells are not open. That check stays. (The lead asked for one open neighbour besides; the pocket, walled in on every side, has none, so the whole box is asked for instead.) Nothing else in it
is changed, nor any bar. Main ×10 and the change ×40 are counted again from zero on it.

**Not touched by this:** the reading of the consoles and captures, the unit tests, and the classes, none of which use this ground.

## The count, on the right ground (2026-12-23)

From zero, on `d25930523` (code `985a74682`), against main `125f8881f` (train 68) with this fixture and its test hooks only. The box had as many open cells as its capture leaves out in every case.

| Case | Main | This change |
| --- | --- | --- |
| **KINDRED** | 0 of 10: 1,800 ticks where it stood, no step | **40 of 40** |
| **ECHO** | 0 of 10: the same | **40 of 40** |
| **MOB, HEALING, FURNACE, EDGE** | not a bar: main has no such rule | **40 of 40 each** |
| **CLOCK** | not a bar | **40 of 40** |

A step of its own plan was done 1,088 to 1,106 ticks in. No case made a second early move in the forty.

**The classes, 45, ×3** (244 cases a round, on `985a74682`; none uses the ground above): 243, 243 and 244 passed. Both reds are `NativeClosedShelterGameTests`:

- **The stone ledge** (its own bar was 19 of 20): shot dead by its penned skeleton at tick 512, before any early move. On CI it fails 4 of 113 plays, on four branches without this change (CI GREEN's count).
- **The ledge with its old cell set aside:** not closed in within 900 ticks. No early move and no line of this change in that run. On CI 0 of 113. **So it is compared, 10 runs of the class a side, before it is called not this change's.** The class has since become a row of its own, F-22c186.


## The paired gate stops it (51394980720, 2026-12-24), and what its two scenes show

`8443cc773` against main `125f8881f`, three runs a side: 136.0 failing scenes a run here, 140.0 there, p = 0.815, no kind of death over. **Stopped by two scenes played alone:** `diag-holepit-079bdc2-202-kindred-74540`, 10 failed against 0, and `e40a20-79a9aad-707-echo-80020`, 9 against 2.

**Both sides of both scenes read, all 40 plays.** In each the player branch mines for lava at Y -54 until it comes to the wall of the replay's box, 16 blocks off, where there is nothing it may dig and its plan has no step.

| Scene | Main's passes | This change |
|---|---|---|
| 202 Kindred | 10. **9 end standing at the wall with no step,** for 400 to 1,320 ticks, to the end; 1 at work | moved off the wall in 10 of 10, at tick 2,521 to 3,136; within 8 of its start again 65 to 140 ticks later, at work to the end |
| 707 Echo | 8, **all 8 standing at the wall with no step** for some 1,540 ticks to the end | moved on in 10 of 10; in 9 its mine brings it within 8 of its start by tick 3,826 to 4,029; 1 passed |

**A replay of a stuck spell passes** when its goal gains something, or when the player is more than 8 blocks from its start for the last 1,800 ticks (`ReplayGameTests`, F-27a). Standing still at the wall is 16 off, so it passes; working on, past where it began, does not. **So the change does there what the row is for, and is failed for it.** A live
game has no such wall.

**The excess is this change's all the same:** it acted in every one of the 19 failed plays. So the verdict stands as **stopped**.

**The lead's ruling (2026-12-26):** the judge changes, not the player: F-27a21, CI SPEED's, as it was this change the judge stopped. This code stays as it is. With F-27a21 on main: main in, and one new gate, with no new count if its own Java is the same by patch-id. If that gate stops it, for any scene, it is stopped.

Of the other scenes where it acted: `e40a20-79a9aad-8675309-kindred-94280`, 9 failed against 6 (p = 0.15), of the same shape in part; `e40a14-80b7150-101-echo-75842`, acted in 5, none of them failed, 5 against 8.

## The one new gate stops it for one scene, and the rule written for that (52100006509, 2026-12-27)

`81e01fc52` (main in, own Java lines unchanged) against main `970e8b5d8`: 118.7 failing scenes a run here, 119.0 there, p = 0.556, no kind of death over. **Stopped by `diag-holepit-079bdc2-202-kindred-74540` alone, 9 failed of 10 against 0.** The other eight scenes played alone are even; `707-echo-80020` isn't among them any more.

**The lead's rule of 26 December, for this scene and no other:** it may be settled by 20 plays alone a side. Cleared if the branch's median of ticks with no step is at most half of main's and its deaths are not more. Otherwise the stop stands and the row closes. No third gate.

**How it is played and counted, written before any of the forty:**
- **The gate's own two commits,** unchanged, 20 plays each, side by side on one machine: `KINDRED_CORPUS_ONLY=<the scene>` with `runCorpus`, each from an empty corpus world, 3,600 ticks a play, as the gate plays it. A play whose server ends before its verdict is made again and named here.
- **A tick with no step:** from the console line "<player> goal at ...: ... waiting for a feasible step" to its next "goal at" line that says anything else. That line is written each time those words change. The clock is the test server's own, one line every 20 ticks.
- **The spell:** the whole play, from "made in" to its verdict. Every play counts, passed or failed; those that pass are told apart as well.
- **The script:** [standing.py](f25c4fp/standing.py). Tried on the gate's own twenty plays of this scene, which are not among the forty: within 20 ticks of the judge's own number in all ten of main's. There main's median was 1,310 and this change's 200, so what the forty will show is half known already.

### The forty plays: cleared by that rule

| | Main, 20 | This change, 20 |
|---|---|---|
| **Ticks with no step, median** | **1,290** (0 to 1,640) | **200** (0 to 200) |
| of the plays that pass | 990 (16) | 0 (4) |
| of the plays that fail | 1,560 (4) | 200 (16) |
| **Died** | **0** | **0** |
| Failed by the judge | 4 | 16 |

200 is under half of 1,290, and no deaths on either side. None of the forty was lost or made again. **The judge itself would still stop it:** 16 failed against 4.

| Play | Main: no step | Judge | This change: no step | Moves on at | Judge |
|---|---|---|---|---|---|
| 1 | 1440 | passes | 200 | 2320 | fails |
| 2 | 980 | passes | 200 | 2320 | fails |
| 3 | 1620 | passes | 0 | - | passes |
| 4 | 1500 | fails | 200 | 3420 | fails |
| 5 | 1520 | fails | 0 | - | passes |
| 6 | 1600 | fails | 0 | - | passes |
| 7 | 1640 | fails | 200 | 2940 | fails |
| 8 | 1520 | passes | 200 | 2320 | fails |
| 9 | 0 | passes | 200 | 2500 | fails |
| 10 | 1000 | passes | 0 | - | passes |
| 11 | 0 | passes | 200 | 2480 | fails |
| 12 | 0 | passes | 200 | 2240 | fails |
| 13 | 1220 | passes | 200 | 2500 | fails |
| 14 | 1580 | passes | 200 | 2660 | fails |
| 15 | 0 | passes | 200 | 2180 | fails |
| 16 | 0 | passes | 200 | 2340 | fails |
| 17 | 1520 | passes | 200 | 2480 | fails |
| 18 | 0 | passes | 200 | 2240 | fails |
| 19 | 1360 | passes | 200 | 2700 | fails |
| 20 | 940 | passes | 200 | 2300 | fails |

**Is it standing under another name? No.** By [doing.py](f25c4fp/doing.py), over the last 1,400 ticks of a play, when both have come to the wall of the box (medians):

| | Main | This change |
|---|---|---|
| Blocks broken | 4 | 20.5 |
| New places its goal lines name | 2 | 35 |

- It goes back to the room it began in, digs a new tunnel out of it, looks through the cave there and digs down again. That is why it fails: it is within 8 blocks of its start.

**What speaks against it:**
- It gains nothing by it here: the box holds no lava, and part of the ground is ground it has been over.
- By the judge itself it would be stopped again, 16 failed against 4, as it works within 8 blocks of its start. A later gate has this change on both sides; a weekly run that sets this week's main against last week's may name the scene once, and this is why.
- "Look around", also a wait, is 223 ticks a play against main's 146. The count doesn't include it. With it added this change is still far under half.
- What the forty would show was half known, from the gate's own twenty plays: 1,310 against 200.

**The lead's word (2026-12-27): cleared, the PR for train 84.**

## The mark, set before it lands: whole games

Minutes a player stands with no step, by [live.py](f25c4fp/live.py): the same rule as above, stands of 200 ticks and more, every player of a game together. e40c16's twenty games, before this change (A, B: its two arms):

| Game | Minutes stood | Stands | The longest, minutes, whose |
|---|---|---|---|
| A 101 | 9.8 | 33 | 2.9, Sol |
| A 202 | 11.6 | 14 | 1.7, Sol |
| A 303 | 5.7 | 9 | 1.0, Sol |
| A 404 | 12.4 | 10 | 3.0, Echo |
| A 505 | 27.0 | 16 | 3.5, Echo |
| A 606 | 13.4 | 17 | 1.3, Kindred |
| A 707 | 9.3 | 10 | 3.0, Sol |
| A 8675309 | 14.1 | 24 | 1.9, Sol |
| A 20261030 | 7.0 | 7 | 3.0, Sol |
| A 31102026 | 4.4 | 7 | 1.0, Echo |
| B 101 | 10.8 | 13 | 2.1, Sol |
| B 202 | 7.3 | 11 | 1.0, Sol |
| B 303 | 18.9 | 45 | 1.0, Kindred |
| B 404 | 8.3 | 11 | 3.0, Sol |
| B 505 | 23.6 | 39 | 2.9, Kindred |
| B 606 | 8.5 | 11 | 3.7, Echo |
| B 707 | 5.9 | 4 | 2.5, Kindred |
| B 8675309 | 97.7 | 137 | 3.0, Kindred |
| B 20261030 | 20.1 | 27 | 2.0, Sol |
| B 31102026 | 7.2 | 7 | 3.1, Sol |

20 games: 322.9 minutes, 16.1 a game, median 10.3

**The mark:** over the first ten full games with it, at most half as many minutes a game, **8.1**: done. Four fifths or more, **12.9**: it comes back. Between the two: told, and pooled with the next ten.

**To read it by:** one game, B 8675309, holds 98 of the 323 minutes, its Kindred sealed in under the sea (F-25c4eo6 is about that). Without it the other nineteen have 11.9 a game. So the median, 10.3, is to be told beside the mean. The ticks are read between the console's own anchors, so a stand is not exact to the tick.

## A real fault, found by CI on #1127 (2026-12-27), and its mend

`NativeObsidianSiteSeenGameTests`, "every mine of its obsidian cancelled, it is given up and made elsewhere", red on CI. Alone: main `e511f4021` 6 of 6, this change (`0fe73e605`) **1 of 6**.

- **Main:** its mine is set aside for 1,200 ticks. It stands beside the pool that long, lets go of the mine for good, fills its bucket from its own poured water at its feet, and makes the obsidian at the second pool.
- **This change:** after 200 ticks it moved on 24 blocks, its bucket empty and its only water behind it, and looked for water to the end of the case.

**The mend, the lead's: one more purpose to stand for,** `OWN_WATER`: the water it poured for obsidian still a source it sees in reach, none in a bucket, and a step at its obsidian set aside. That ends by itself; the ten seconds then begin again. A unit test has both ends. Tried first and dropped: taking the water along before it moves on, 4 of 5 (moved on all the same 200 ticks later, it didn't find the second pool once).

**Why the count hadn't shown it:** the class was among the 45 played three times on `985a74682` (23 December), but with five cases. This one came with F-22c180, committed on 26 December, after that count. So the list above is right, and what was missing is a round of those classes on the head that was to land.

**Trials of the mend:** 4 of 4, with this row's own seven cases beside it, 4 of 4. In those seven its line isn't said. Then the class twenty times a side: **20 of 20 on main `e511f4021`, 20 of 20 on the mended head `959f4e032`.** (Between the two its distance is asked before the water's cell is read; nothing else.)

## A second red case from the same CI: Hotgap

`NativeHazardEdgeGameTests`, "on magma too, a corner's cell between two walls is never stepped to through the gap" (F-25c6n15's): main 5 of 5, the mended head 2 of 5.

**What happened:** the player dug itself off the magma by its own stair, as on main, and stood on top of the ground two up. Main stands there to the end when its plan has no step. This change moves on after 200 ticks, over the top of the wall and down into the corner's cell, unhurt. The case asks only that the player is never in that cell while both walls stand, and the cell was open from above and from outside.

**The ground was changed, not the judge** (the lead's word): netherrack two over the corner's cell and on its two outer sides, two high. Now only the gap leads there.

| Hotgap on the new ground | |
|---|---|
| With the rule that refuses the gap taken out (`cornerRefusal`, "no way past the corner") | **red 10 of 10:** it is sent at the gap, doesn't fit through, and dies on the magma |
| Main `e511f4021` | **20 of 20** |
| The mended head | **40 of 40** |

A third red case of that run, `NativeBedRetryGameTests` "over a step it has dug", is not this change's: F-22c213b, mended in #1121; 5 of 5 on both sides here, and none of this row's lines in it.

## The classes in which this row speaks

Not the list of 23 December but the lead's rule for such lists from now on: every class in which one of this row's lines came in #1127's five CI shards, 43 of them, three times on the mended head, 294 cases a round.

| Round | Cases passed | Head |
|---|---|---|
| 1 | **294 of 294** | `959f4e032`, Hotgap on its old ground |
| 2 | 293 of 294, the one red being Hotgap on its old ground | the same |
| 3 | **294 of 294** | `14a35b600`: main `f40b54b92` (train 83) in, Hotgap on its new ground |

Round 3 was first begun on the old head and cut off by a time limit of the machine it ran on, not by a failure. It was played again whole, in two halves side by side. `NativePrepareSpareGameTests`, found last and not among the 43, is beside them: its four cases three times with Hotgap's, the obsidian and this row's own classes, 23 of 23 each time, and once more with round 3.
