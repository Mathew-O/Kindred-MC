# F-25c4hk: is there a way back to the frame from somewhere else

Date: 2026-12-27
Agent / branch: Claude, CI SPEED (claude/f25c4du2-ore-over-frame-1227), at the lead's word; from [F-25c4hj](F-25c4hj.md)
Build: train 84's head `fcb06d92c`, unchanged; throwaway plays, not committed
Status: in review. Counted, every bar met; the joint gate first stopped by part B, passed with its condition

**A way back comes for two of the three frames. In one of them it leads to nothing: the player stands at its frame, lava in hand, and walks to and fro.**

## What was played

The three moments were kept 3,300 to 4,800 ticks after the frame was given up. So the plays ask whether a way comes from where the player stood later, which is what the outline would ask; not whether one was there when it gave up. Echo has a second kept moment, 3,780 ticks after the first.

- **As kept:** nothing changed. Does it get back by itself?
- **Given back:** its old frame set as its site again as the play starts. STAGED.
- **Stood elsewhere:** the same, and the player set by hand on another open floor near by. STAGED.

Ten plays each, 3,600 ticks. "A way" is the player within 1.5 of that frame's stand before the frame is given up again.

| The frame | From | From its stand | A way | An obsidian more | What ended it |
|---|---|---|---|---|---|
| B 404 Echo 46245, 9 of 10 | as kept | 5 | 0 | 0 | |
| | given back | 5 | 0 | 0 | given up after 640: no way back up to it |
| | the open cave above it, by hand | 11 | 0 | 0 | given up after 66 to 191: no way dug down |
| | a tunnel south, by hand | 11 | 0 | 0 | given up after 1,050: no way back up to it |
| | its own later moment, as kept | 1 | there already | **0** | |
| | its own later moment, given back | 1 | there already | **10 of 10, by tick 40** | |
| e40c17 202 Sol 97549, 8 of 10 | as kept | 18 | 0 | 0 | |
| | given back | 18 | **9** | **0** | the loop below |
| | north-west of it, by hand | 14 | **10** | **0** | the loop |
| | north-east of it, by hand | 13 | 4 | 0 | six given up: no way along or up to it |
| A 8675309 Sol 76332, 8 of 10 | as kept | 16 | 0 | 0 | |
| | given back | 16 | 0 | 0 | given up after 790: "reach" |
| | an open floor above, by hand | 10 | **10** | **10 of 10, by tick 493** | |
| | a tunnel west, by hand | 23 | 0 | 0 | given up after 1,560: "reach" |

**By the lead's bar,** a way from a second place in 7 of 10: 202 Sol yes, 8675309 Sol yes from one of three, 404 Echo no from a place at a distance. Two of three. Echo's later moment is counted apart: it stood beside its frame, so no way was needed.

## What else they show

- **By itself nobody goes back:** 0 of 40. Echo stood one block from its nine obsidian with lava and water in hand and worked on another frame. Given back, the tenth was cast within 40 ticks, 10 of 10.
- **The loop at 202 Sol's frame is F-25c4gb,** open and without code: "step closer" and "dig along to the frame: advance" by turns, some 125 times each in a play, till the play ends. It comes with the old frame and, as kept, with its new one, in 9 of 10. `alongTheFloor` takes a stand two or more from the middle one for no stand and walks back; the step closer goes out again. The same pair is named in two of 202 Sol's own stuck windows in e40c17 (98560 and 114800). So the outline alone would have brought 202 Sol nothing here.
- **8675309 Sol gives up in the plays as it did in the game:** some ten blocks off and three below its frame, "cannot clear … cobblestone, refused: reach", 20 of 20. The walk to the stand is refused, that counts as the stand tried, and the clearing gives the frame up. The dig back up, which the cast has for a player below its frame, is not asked.

## What this can't tell

- The plays stand in a box 33 wide and 17 high: a way round outside it is not there.
- The hand-picked places were chosen for being open floor near by, before the plays, and are not where a player would have been.

## How often it could have helped, in thirty games

35 give-ups, 17 of them with 6 or more obsidian standing; some are one frame given up again.

- **Beside it again before its portal was lit** (within 3.5 blocks): 14. Lava in hand then in 13, by the console's fills and casts. Water in hand is said for three of them; for the rest the console doesn't say. Three of the 13 were given up for an ore that F-25c4du2 now breaks: **10 left.**
- **Below its frame, given up for reach:** 2, one of them among the 14.
- **Never near it again:** 3. By the lead's word a way back from farther off is not built for these.

## The frames themselves: 11, of 8 players

A frame is a plane of obsidian, not a give-up ([frames.py](eval/slow-work/frames.py)); 6 or more of ten cast, its portal not yet lit.

| | Player | Cast | Given up for | Beside it again, lava in hand | What would have kept it |
|---|---|---|---|---|---|
| 1 | e40c16 A 31102026 Echo | 7 | rock over the last cells, out of sight | yes | C |
| 2 | e40c16 A 707 Kindred | 7 | a layer of snow, from five below | no | none here |
| 3 | e40c16 A 8675309 Sol | 8 | reach, 10.2, from three below | no | **A** |
| 4 | e40c16 B 20261030 Echo | 9 | reach, 8.0, from one below; no portal in that game | yes | **A**, C |
| 5 | e40c16 B 404 Echo | 9 | no way back up to it | yes | **C** |
| 6 | e40c17 202 Echo | 6 | reach, 4.4, near its stand | yes | **B**, C |
| 7 | e40c17 202 Sol | 8 | no way along to it; then its moulds taken out | yes | **C with D** |
| 8 | e40c17 202 Sol | 9 | no way along to it, after F-25c4gb's circle | yes | F-25c4gb |
| 9 | e40c17 8675309 Kindred | 9 | a gold ore over it | yes | F-25c4du2 |
| 10 | e40c17 8675309 Kindred | 9 | reach, 4.4, near its stand | yes | **B**, C |
| 11 | e40c17 8675309 Kindred | 6 | reach, 13.2 | no | **A** |

Nine are neither F-25c4du2's nor F-25c4gb's, of 8 players; eight of them are reached by a part below. "Would have kept it" is read from the console's words, not played.

## Outline

- **A. Not given up for reach from off its stands.** The walk to the stand refused counts today as the stand tried, and the clearing gives the frame up from wherever the player is: 8, 10 and 13 blocks off. In place of that the way back the cast already has is asked first, `backUp`: the dig up from below, along on its level. It ends as that ends today. *Frames 3, 4, 11.*
- **B. The frame's own room is cleared at a player's own reach,** the block's nearest point within 4.5 of the eyes and in sight, as F-25c4gb now does for a mould's place, in place of 4.3 to its middle. *Frames 6, 10.*
- **C. A frame let go with 6 or more of its obsidian is remembered, and taken up again when the player stands beside it:** within 3.5 of its stand, that stand walkable, lava and water in hand, no mob after it, and more obsidian in it than in the one it works on. **Once,** and for a refusal from a place (no way, reach, sight, a mould) only: what gave it up must have changed, which here is where the player stands. Never for a block it can't harvest unless its pickaxe has changed, nor for water in it. *Frames 1, 5, 7, and a second chance for 4, 6, 10.*
- **D. A remembered frame keeps its moulds:** no new site is chosen across them, as F-25c4du1 has it for the obsidian. *Frame 7.*

**Not in it:** going back from farther off (the lead); the choice of a site else; the clock.

### Cases, STAGED unless said, bars to be agreed

| Case | Ground | Passes when |
|---|---|---|
| BELOW (A) | 8675309 Sol's kept moment, its old frame given back; main 0 of 10 | the ninth cast in that frame within 3,000 ticks |
| OVERHEAD (B) | a frame with a stone over it 4.4 from the eyes at the nearest stand, 4.5 or less to its near side | cleared, and the next cast in that frame |
| BESIDE (C) | 404 Echo's later kept moment, its old frame remembered as let go; main, which can't remember it, 0 of 10 | the tenth cast in that frame within 300 ticks |
| MOULDS (D) | a frame let go in the open, its moulds standing | the next site clear of them |
| ONCE (guard) | BESIDE, the frame refused again | let go for good, no third try in 1,200 ticks |
| FEWER (guard) | BESIDE, the new frame with as many cast | it stays with the new one |
| FAR (guard) | 8675309 Sol off beyond 3.5 with nothing given back | as on main |

40 of 40 each; main red in at least 14 of 20 where it is a proof.

**A mark for its first thirty full games,** the lead's to set. In these thirty: 11 frames let go with 6 or more cast, 9 without F-25c4du2's and F-25c4gb's.

**The mark, set by the lead:** frames with 6 or more cast let go for "reach" in the first thirty full games: none done, 1 read, 2 or more back. Five in these thirty.

## C and D, their number: F-25c4hp

From letting go to that player's next lit portal, in ticks: frame 1 3,762; frame 5 38,333; frame 7 118,414. **160,509 together, against the lead's 36,000: they are to be built.** Beside them, not deciding: frame 4 no portal in that game, frame 6 3,038, frame 10 37,963.

## A and B as built

- **A, `backToItsStand`,** asked in `clearOrApproach` once the walk to the stand is refused: off every stand of its frame, obsidian of its own in it, the cell out of its reach, within 16 of its stand. A walk to any stand, else `backUp`. From farther it is given up as before: on the frame's own level `backUp`'s dig has no limit (F-25c4hl).
- **On its way it goes all the way.** The first build gave the frame up four blocks short of its stand, the cell by then in reach and not in sight.
- **No step for the moment is not "cleared":** `siteHeld` tells `castPortal` and `buildPortal` so, and neither pours nor places.
- **Its end:** no nearer in 1,000 ticks of asking, and the frame is let go with its reason. A move by legs, a night and a fight aren't counted; the move has an end of its own.
- **Back on a stand,** the stands tried from far off are forgotten, once a frame.
- **B, `clearableByReach`,** in both loops of `clearPortalSite` and in `clearOrApproach`; the row's own spots and `refusal` by the same measure, and F-25c4du2's block without a drop too.
- **Its lines:** "F-25c4hk back" once a frame, "F-25c4hk reach" once a cell, "F-25c4hk lets go".

### The cases as staged (`NativeFrameKeptGameTests`)

| Case | Ground | Passes when | Bar |
|---|---|---|---|
| BELOW | 8675309 Sol's kept moment, its old frame given back | a ninth obsidian in it, alive, within 3,000 ticks | 40 of 40; main red in 14 of 20 or more |
| OVERHEAD | nine cast; the floor of the row in front dug out, so that it stands in the row behind; stone over the last, its middle 4.37 from the eyes | the tenth cast within 1,200 | the same |
| ABOVE | eight cast; the player in a pocket six over the floor, eight from its stand | a ninth cast, or the frame let go with a reason; no pour off its stands, not on one block for over 1,200 ticks, within 4,000 | 40 of 40; main told |
| FAR (guard) | BELOW with nothing given back | no going back to that frame in 1,200 ticks | 40 of 40 |
| NONE (guard) | from three below, nothing cast | given up as before within 1,200, no going back | 40 of 40 |

BESIDE, MOULDS, ONCE and FEWER above are F-25c4hp's.

### Tried, twenty plays a case, not counted

| Case | With it | Main `2ba6daad4` |
|---|---|---|
| BELOW | 20 of 20, the ninth at tick 1,585 to 1,618 | red 20 of 20 |
| OVERHEAD | 20 of 20, at 27 to 30 | red 20 of 20, given up by tick 7 |
| ABOVE | 20 of 20, the ninth cast at 429 to 437, never let go | 20 of 20 by the case: let go with its reason at 20 to 26, eight cast in it |
| FAR | 20 of 20 | not played |
| NONE | 20 of 20, given up by tick 17 | not played |

The 22 casting classes, F-25c4gb's, F-25c4du2's and this one, once: 152 of 152.

### The count, its rules set before its first play

40 plays a case, 40 of 40 each. On main `2ba6daad4`, the one this branch stands on, BELOW and OVERHEAD 20 plays each, at least 14 red; ABOVE 20, told only. The classes once before it (above) and twice after, F-25c4gb's and F-25c4du2's own among them. A play lost to the machine is told and played again; any other red misses the bar.

### The count, 27 December, at `eebd7cc82`: every bar met

| Case | With it | Main `2ba6daad4` |
|---|---|---|
| BELOW | **40 of 40**, the ninth cast at tick 1,585 to 1,623 | red 20 of 20 |
| OVERHEAD | **40 of 40**, at 28 to 30 | red 20 of 20 |
| ABOVE | **40 of 40**, the ninth cast at 433 to 438, never let go | told: let go at 21 to 26 with eight in it, 20 of 20 |
| FAR | **40 of 40** | |
| NONE | **40 of 40**, given up by tick 17 | |

**On its way back,** the lead's question: no BELOW play lasted over 1,623 ticks from its first to the ninth cast, the lava fetched first within it. So under 3,000 in all.

**The classes,** F-25c4gb's and F-25c4du2's own among them: 152 of 152 three times, 454, 438 and 432 s, the first at `778e61d11` before the count, the same code. No build or other game ran beside any of it, only reading, writing and git.

## The joint gate, 28 December: stopped, by part B

Run [52213739983](https://github.com/Mathew-O/Kindred-MC/actions/runs/52213739983), F-25c4hk, hp, hq and hs together (`f6f851b8b`) against F-25c4gb and F-25c4du2 on the same main (`7891e7777`), three runs a side. All scenes together are even: 115.7 failing a run against 117.7, p = 0.691. **Two scenes stop it: `e40a20-79a9aad-20261030-kindred-77460` and `…-81060`, each 10 of 10 failed alone, 0 of 10 on the other side.** One player at one site, 3,600 ticks apart. It is not chance and it is this change.

**Of the four rows only B of this one acts in the whole gate:** "F-25c4hk reach", 28, 28 and 31 lines a run. No line of A, of F-25c4hp, F-25c4hq or F-25c4hs.

### What happens

The frame's site lies under water, nothing cast in it.

- **Without the change** a cell of the room is out of reach from where the player stands. It goes over to it, is sent up out of the water, stands 10.8 blocks from the cell, and gives the site up for reach at about tick 2,500. It takes a site eight blocks higher, dry, and begins its first cast there some 80 ticks later: 20 of 20 plays.
- **With it** the player clears those cells from where it stands: nine by the longer reach. The room is open by about tick 2,100, but the water in it doesn't drain. To fill it in it must step closer; it is sent out of the water; it steps closer again. That to and fro goes on to the end, some 200 ticks a round. No cast begun in 20 of 20.

So the site is given up on the other side for the wrong reason, and rightly. With B the reason is gone and nothing else ends it: the water's own count (F-22c221) goes up only when a fill goes in.

### The ticks, means of ten plays

| | 77460 with | without | 81060 with | without |
|---|---|---|---|---|
| Clearing the room | 1,600 | 1,294 | 1,604 | 1,294 |
| Out of the water | 694 | 581 | 804 | 594 |
| Letting it drain, filling it in | 480 | 304 | 494 | 285 |
| Dropping surplus | 180 | 157 | 180 | 149 |
| Stepping closer, going over | 180 | 110 | 202 | 116 |
| Corner, mould, cast | 0 | 13 | 0 | 21 |
| Read in all | 3,140 | 2,477 | 3,324 | 2,480 |
| Cells cleared; more than once | 60; 17 | 53; 13 | 60; 17 | 53; 13 |
| Obsidian standing | **0** | **1, or its pour under way, in 10 of 10** | **0** | **the same** |

Ticks between the log's own tick marks are reckoned from the lines. One cell is cleared up to five times on both sides.

### The third scene

`diag-holepit-079bdc2-8675309-echo-51440`, 5 of 10 against 0, p = 0.016, not over the limit: a branch mine for iron. No frame, no cast, no line of the four rows in any of its twenty plays.

Read with [read.py](F-25c4hk-scripts/read.py) and [where.py](F-25c4hk-scripts/where.py). No mend made; the lead decides.

## The lead's word, 28 December: B only for a frame with obsidian of its own in it

`ownReach`, in all four places the longer reach sits (the clearing, F-25c4du2's block without a drop, the row's own spots, the refusal's words): `frameObsidian(site) > 0`, the count A asks for. It counts obsidian in the frame's ten cells, cast by the player or not. With none the site is judged by the old 4.3 to a block's middle, as without B.

**The guard, WET** (`NativeFrameKeptGameTests`): 77460's kept moment, nothing given back, under open sky as in the gate. Passes once a cast is begun within 3,600 ticks.

**The to and fro at a fill it can't reach, counted in full games: never.** In e40c17's and e40c18's twenty games no player went to fill in water standing in its frame at all. In e40c16's twenty it came twice, one player, each filled at once and nobody sent out of the water for it ([fill.py](F-25c4hk-scripts/fill.py)). So no row: 20 player-minutes were asked. It is not F-25c4eo7's to and fro, which is on a walk through water.

### The count, its rules set before its first play

- **WET 40 plays, at least 38 as meant.** On the gated head `f6f851b8b`, without the condition, 20 plays, at least 14 red; the trial's ten are the first half of them.
- **OVERHEAD 40 of 40.** F-25c4hp's BESIDE, OTHER SIDE, ONCE, FEWER, NO ROOM and FAR ROUND 40 of 40 each, as its code stands on this row's in the same functions. F-25c4hq's and F-25c4hs's counts stand: none of their lines change.
- The casting classes with F-25c4gb's, du2's, hk's, hp's, hq's and hs's once, with times.
- A play lost to the machine is told and played again; any other red misses the bar.
- **Then the joint gate anew with all four, against `7891e7777`.** 77460 and 81060 are named beforehand, at p 0.05 each.

### The count with the condition, 28 December, at `3c0b54b2d`: every bar met

| Case | With it | Without the condition (`f6f851b8b`) |
|---|---|---|
| **WET** (guard) | **40 of 40,** the first cast begun at tick 2,530 to 2,595, median 2,575 | red 20 of 20 |
| **OVERHEAD** | **40 of 40** | |
| F-25c4hp's BESIDE, OTHER SIDE, ONCE, FEWER, NO ROOM, FAR ROUND | **40 of 40 each** | |

In the trial before it, twenty plays each: WET and OVERHEAD 20 of 20; WET without the condition red in 10 of 10, the first half of the 20 above. OTHER SIDE's median is 669 (668 and 669.5 before). F-25c4hq's fault didn't come up in the 240.

**The classes** once after it: 180 of 180, 546 seconds. The adapter's unit tests: 358, none failed. No build and no other game ran beside the count; log reading and git did.

**The mark, added by the lead:** how often B acts at all in the first ten full games. Never is "not seen", not "done".

## The joint gate anew, 28 December: passed

Run [52237144445](https://github.com/Mathew-O/Kindred-MC/actions/runs/52237144445), `ca6dc07fe` against `7891e7777`, three runs a side: **111.7 scenes failing a run against 112.7, p = 0.612.** Nothing over a threshold.

- **The two scenes named beforehand:** 77460 and 81060 0 of 3 failed on both sides. In all twelve plays the first cast is begun and the spell ends at tick 2,555 to 2,590.
- **None of the four rows printed a line in any of the runs.** So the gate says there is no broad harm, and nothing at all of what the four rows do: their counts do. The two scenes that B reached into with nothing cast are the only place where it had acted often, and it no longer does.

**On main with train 91 and F-25c4gb in it** (`b6bf28ee1`): the four rows' own lines are as gated but for one, the list of what a kept moment holds, where both sides had added a name. The adapter's unit tests pass and the casting classes are 180 of 180, 550 seconds.
