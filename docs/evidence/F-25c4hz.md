# F-25c4hz and F-25c4eh: a night under its frame costs a player neither its frame nor its bed

Date: 2026-12-28
Agent / branch: Claude, CI SPEED (claude/f25c4hz-dig-back-clock-1228), at the lead's word; from [F-22c266](F-22c266.md)
Build: main `a7ef2cc3d` (train 91) with this branch's change
Status: **counted, every bar met; the short gate passed;** CI to come

**A player that sat out the night in its pocket under its half-cast frame gave the frame up at dawn or before, though its way back up was open all the time. And one creeper near by at bedtime cost it its bed for the whole night.**

## 1. The clock (F-25c4hz)

The dig back up to the frame (F-25c4dm1), and the dig along to it (F-25c4bx2), fail after 600 ticks with nothing gained; the second failure gives the frame up. Those ticks ran on whatever the player was doing.

In the plays with a creeper by the bed the dig was asked every 1 to 5 ticks all night, 256 to 376 times. It offered the same good step each time and was never empty. The night's wait ranks above it, so the step was never taken: given up after 1,205 ticks. **Main's own red in CI (run 52253210032) has the same wait and the same last words. That it went the same way is inferred, not seen:** its log doesn't show the asks.

**The rule:** a tick counts only if the dig was asked at most 20 ticks before, and what the player was given was not a wait, a sleep or its bed, a fight or a flight, or its night's shelter. That goes by the kind of step and by the fight, the flight and the shelter as they stand, not by a label. A dig that is offered and set aside, or refused, still counts, so nobody stands under a frame for good. An answer with no cell to dig is a failure as before.

- **Only for a frame at most 16 above the player.** Farther up the clock is as it was: 101 Sol of e40c19 rightly let go of one 118 above. **16 is set, not measured.**
- **`alongTheFloor` uses the same clock.** The JUnit covers the clock for both; no scene shows it for the dig along.
- `DigBackClock`, companion-core, ten cases in `DigBackClockTest`. One log line a site, when a failure the old clock would have counted isn't one.

**In real games,** e40c18 and e40c19 ([noback.py](F-25c4hz-scripts/noback.py)): ten frames given up with "no way back up to it". Five had a night or a gap before it, 14.9 minutes till as much obsidian stood again. The console has the steps, not the asks.

## 2. The bed (F-25c4eh)

- **Its four tries were gone in seconds.** Each ask counted, not each time it lay down.
- **And its own shelter then shut the bed.** Refused, the night's seal set a block over the bed, and in a bed with ground over either half the game lets nobody lie ("OBSTRUCTED", logged). So a second try alone would not have helped.

**The rule:** a try counts only if the player lies in the bed as the step ends (`isSleeping()`; the step ends completed too where only the place to wake was set). One it wasn't let lie down in is tried again after 200 ticks, while it is night. Meanwhile its pocket is kept shut from there, the two cells over the bed left open. One log line a night, when it tries where it would have stopped.

**No stuck clock is started anew by it:** the bed is only offered in the shut shelter for the night, and there `PortalRunCampaign` holds the watchdog's clock at 0 with or without a try (`if (nightIn) … stuckClock = 0`).

**In real games,** fifty: 348 nights in the bed it carries, 9 in which sleep was never said, 3 of those waited over 600 ticks after, 15.2 minutes.

**The set-down half of the row, looked at only** ([beds.py](F-25c4hz-scripts/beds.py)): in the same fifty games 37 nights with a set-down refused. In 9 the bed never went down and nobody slept: **55.0 minutes of waiting for day.** 8 of the 9 for its own body in the bed's cells. Not built.

## KEPT_UP, STAGED

HOLE's moment ([F-25c4gb](F-25c4gb.md)), its own creeper held still and unhurt; **set down at tick 450, as the player makes room for its bed,** where the player stood as the moment was kept, 5.9 blocks off; **taken out of the scene at tick 900,** when main's tries are long spent. Passes as HOLE: one obsidian more, alive, within 3,000 ticks. HOLE beside it has the creeper as it was.

**Tried before any count, on the way to this staging:**

| | Plays | As meant | Frame given up | Kept, undecided |
|---|---|---|---|---|
| The creeper let go; main `eeaaa3816` | 10 | 3 | 7 | 0 |
| The same; the clock alone | 20 | 11 | 0 | 9 |
| The creeper held one block higher: out of the bed's reach, so nothing was staged | 10 | 10 | 0 | 0 |
| **As now; clock and bed** | 20 | **20,** at tick 1,543 to 1,667 | 0 | 0 |
| **As now; main `a7ef2cc3d`** | 10 | **0** | 10 | 0 |

The same staging with the bed tried again but its room not kept clear: 0 of 20, the frame kept in all.

## The count, its rules set before its first play

| Case | Bar |
|---|---|
| KEPT_UP, the change | 40 of 40 |
| KEPT_UP, main `a7ef2cc3d` | red in at least 14 of 20 |
| KEPT_UP, the clock without the bed | ten, told |
| HOLE, unchanged | 40 of 40, half of them on a server past 12,000 ticks |
| The casting classes, and every class in which a player sleeps, beds down or waits out a night | once, all green, the time told |
| Group 4 whole, on runners | ten on main, told; with the change not played, by the lead's word: HOLE is green ten times in ten there |
| One short gate for both | by [validation](../validation.md) |

A play lost to the machine is told and played again; any other red misses the bar.

**Before the count:** the 82 classes once, 409 of 409 (397 in one run of 55 minutes, 12 in another). Group 4 on main, ten of ten green (run 52268060502).

## The count, 28 December, at `48d7448b4`: every bar met

| Case | Result |
|---|---|
| KEPT_UP, the change | **40 of 40,** at tick 1,544 to 1,666; no frame given up for want of a way back |
| KEPT_UP, main `a7ef2cc3d` | **red 20 of 20,** the frame given up in all |
| KEPT_UP, the clock without the bed | red 10 of 10, the frame kept in all: the clock saves the frame, the bed the night |
| HOLE, unchanged | **40 of 40,** at tick 1,107 to 1,571; 30 of them past tick 12,000 |

- **In HOLE neither rule had to act.** Its creeper came within 16 blocks in 28 of the 40. So this HOLE shows that nothing is broken, not that the mend helps it. In one play the player let go of a frame it had begun, with no obsidian in it, "no way dug down to it", and cast on elsewhere.
- **The wait between two tries stands above the check for being hurt or attacked,** and is left so: the fight outranks it already. With a goal `holeUp` and `defend` are asked before the bed (`PortalRunCampaign`), and without one the bed isn't asked while a fight is on (`PlayerRuntime`, `!fighting`).
- Light reading of other logs ran beside it, no build and no game.

## The short gate, 28 December: passed (run 52286589839, `d95c2659b`, the counted code, against main `a7ef2cc3d`)

109.0 failing scenes a run against main's 112.7, p = 0.803; no death kind and no scene over its line. A pass says "no broad harm" and nothing more.

**Neither rule was seen to act in it:** none of their log lines in the three full runs.

**The two scenes it asks to be read,** ten plays alone a side:

| Scene | Failed, branch / main | p | What it is |
|---|---|---|---|
| `diag-factions303-079bdc2-303-echo-36120` | 7 / 3 | 0.089 | Stuck, no death. In the failed play read: out of the water, waiting for daylight, after logs |
| `e40a20-79a9aad-8675309-kindred-101520` | 5 / 1 | 0.070 | Stuck, no death. In the failed play read: mining for lava for its frame |

In all forty plays, failed or not, on either side: no line of the two rules, no dig back up or along to a frame, none said to have gained nothing, no bed and no sleep. The code of both rules begins at one of those, so the change isn't in these failures' course. That is read from the console, which has the steps given, not every ask.

## The marks, the lead's, for the first ten full games

- **The clock:** frames at most 16 above given up by "no way back up to it" with a night's wait or a gap before it: 0 done; any is read, with its cost.
- **The bed:** nights with its bed set down, no sleep, and over 600 ticks waited with no hostile within the game's own range at the end: 0 done; any is read. Before: 3 in fifty games.
