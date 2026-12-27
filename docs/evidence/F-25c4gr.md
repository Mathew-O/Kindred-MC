# F-25c4gr — Would a clean slate free a player stuck in one place? A trial

Date: 2026-12-27
Agent / branch: Claude, CI SPEED (claude/f25c4gr-clean-slate-1227), at the lead's word; a child of F-25c4
Build: each game's own: main-t76 (run 52014239859) `4e109964`, e40c15 (run 52034793102) `2dd9f288`
Status: rests (played 27 December; **both halves of the mark missed:** 6 of 19 out on the clean plays where it asked 10, and 7 as kept). No change to the mod.

## The question

In every batch a few players stand at one place to the game's end, each by another cause, and the watchdog's moves elsewhere don't help. Would they get away if all they had ruled out, held or used up there were forgotten once?

## Not simply a kept moment played again

The trial was asked for as the kept moment itself, "a fresh runtime on the real ground". **But a kept moment carries the goal's memory, and the replay puts it back** (F-27a, `restoreMemory`). Played as it is, nothing is forgotten. So each moment is played two ways:

| | Clean | As kept |
|---|---|---|
| Put back | what it knows: ores and trees seen, home, its portals and fortress, the portal it was casting | all the moment kept |
| Forgotten | cells and trees set aside, failures, approaches, places not reachable, cover held, tasks set aside, caves visited, its own digs, where it was stranded, its search's heading and stalls, the count of spells | nothing |

The portals must stay known: a player in the Nether with no memory at all takes the place where it stands for its portal home. The plays as kept show how many get away with nothing forgotten, on the same staged ground.

## Who

By the consoles ([who.py](eval/clean-slate/who.py)): three or more of the watchdog's spells ("Goal made no progress for ... ticks near ...") within 8 blocks of one place.

- **Main-t76, nine:** 101 Kindred (25 spells), 101 Sol (4), 202 Kindred (13), 202 Sol (4), 202 Echo (15), 303 Kindred (5), 606 Kindred (3), 707 Kindred (4), 8675309 Kindred (4).
- **e40c15, five:** 20261030 Kindred (3), 20261030 Echo (3), 606 Sol (7), 606 Echo (23), 707 Sol (60). Two spells of 20261030 have no name beside them and are not counted.
- **Named by the lead, with fewer than three spells at one place, five:** main-t76's 20261030 Sol, 404 Kindred, 31102026 Sol; e40c15's 101 Kindred, 404 Sol. Played as well, and counted.

**19 players.** For each the last moment the watchdog kept at that place; for the five named, the last it kept at all.

## How, and the mark: set before any counted play

- Three plays each way, 6,000 ticks each, one scene at a time on the server, on the game's own build: 114 plays. The replay is changed in a throwaway copy only: it plays on to 6,000 ticks and says each second where the player is ([make.py](eval/clean-slate/make.py)).
- **Out:** more than 16 blocks from its start, or within 2 blocks of a side of the kept ground or in its top layer, and never again within 6 blocks of its start; alive to the end ([read.py](eval/clean-slate/read.py)). The ground's floor is not an edge.
- **Mark (the lead's, its second half added on 27 December before any play):** at least half of the players, 10 of 19, out in 2 of 3 clean plays, **and at least 5 players more than as kept** = an outline. Else the forgetting isn't what frees them and the row rests; the table says who is held by the ground and who by the code.

**Before the count** the changed replay was tried once, 600 ticks, on a moment of another game (main-t73's 606 Echo), to see that it writes its lines.

## The result: a clean slate frees nobody

114 plays, all to their 6,000 ticks, nobody died.

| | Out in 2 of 3 or more |
|---|---|
| Clean | **6 of 19** (the mark: 10) |
| As kept | **7 of 19** (the mark: clean at least 5 more) |

The six out clean are out as kept too; 707 Kindred is out only as kept. **So what a player had ruled out isn't what held it.** Nothing outlined; the row rests.

| Player | Clean | As kept | What it did in the clean plays |
|---|---|---|---|
| t76 101 Sol, 20261030 Sol, 303 Kindred, 606 Kindred; e40c15 20261030 Kindred | 3 of 3 | 3 of 3 | out |
| t76 31102026 Sol | 3 | 2 | out |
| t76 707 Kindred | 1 | 2 | up to 16 blocks and more off and back again; night, no food |
| t76 202 Echo | 1 | 0 | looks for a fortress, digs east; to 22 blocks once, else within 2 |
| e40c15 20261030 Echo | 1 | 1 | looks for animals, to 18 blocks and back |
| t76 202 Sol | 0 | 0 | looks for blazes, to 11 blocks and back |
| **Held by the code** | | | |
| e40c15 606 Sol, 606 Echo | 0 | 0 | in a lit portal with lava on most sides, some 400 to 600 blocks in the pack: "Look round for a way on" 271 times, "no way on", pillar refused ("the cell it stands in is not open"); it never goes back through |
| e40c15 707 Sol | 0 | 0 | afloat in a flooded cave with two stone pickaxes: up for air, "waiting for a feasible step"; it doesn't dig into the wall |
| t76 404 Kindred | 0 | 0 | on a ledge with two stone pickaxes and some 600 blocks: its one dig toward its portal refused, tall grass on the line; then "waiting for a feasible step" |
| t76 101 Kindred | 0 | 0 | in a pocket under a lake, some 500 blocks, no pickaxe: its climb's walls refused; by night "Room for its bed" on a cell with nothing solid in it, 4,110 times in one play |
| t76 202 Kindred | 0 | 0 | at the lake's edge: F-25c4gp frees it (#1088) |
| e40c15 404 Sol | 0 | 0 | under a lake, no pickaxe: digs on along, a level lower, back; within 7 blocks |
| **Held by the ground and its means** | | | |
| e40c15 101 Kindred | 0 | 0 | on a wall in the Nether, no pickaxe, 2 blocks, 4.6 health, no food |
| **Not told by these plays** | | | |
| t76 8675309 Kindred | 0 | 0 | shut in by nightfall; the 6,000 ticks are nearly all night |

"By the code" is a reading of one play each and of the ground drawn round it ([hold.py](eval/clean-slate/hold.py), [ground.py](eval/clean-slate/ground.py)): it had tools or blocks for a way, and gave no step. That such a way would hold is not tried.

**The bed's room, seen in a full game too:** main-t72c's 505 Sol, 3,582 times. `carriedBedNight` asks for a cell that isn't air, and the break answers "Nothing solid to break"; water in the cell would do that. In the staged play the cell was dirt with water beside it when the scene began; what was in it later wasn't looked at.

## A look after it: "Look round for a way on" (the lead's question, no code)

Main-t76's 202 Sol stood again and again with only that line, and main-t73's 202 Echo.

**Where:** 202 Sol at two places in the Nether, 31, 40, -42 (twelve stays) and 18, 67, 88 above the fortress (six), 19.4 player minutes in all. Netherrack round it, a cave's drop on some sides, 370 to 490 blocks in the pack, **no pickaxe**. 202 Echo at 25, 40, -40: one stay of 0.6 minutes, the rest under 15 waits each; no pickaxe either.

**Why, by the code:** with no walk and no made way on, the explorer cuts straight on through the rock (`Digger.tunnelStraight`). That clears a cell only if a tool harvests it (`breakableNow`). By hand it digs only on its way out from under water (`tunnelByHand`, F-25c4bu). So with no pickaxe netherrack is "cannot break", each of the four ways, and it waits a second and asks again.

**In fifty games** (main-t72c, t73, t74, t76, e40c15), stays of 15 waits or more:

| | Player minutes |
|---|---|
| In 606's portal, lava round it (F-25c6n26) | the most by far; not looked at here |
| Elsewhere, with a pickaxe | 8.9 |
| **Elsewhere, no pickaxe:** six players, ten places | **39.0** |
| Of them, at a place where the way straight on has netherrack to dig by hand and no drop or liquid at it ([byhand.py](eval/clean-slate/byhand.py)) | **28.9**, six places |
| Of them, a drop or open ground on every side | 10.1, four places |

**So one reason for most of it: an explorer with no pickaxe doesn't dig netherrack by hand.** Not shown: that the way dug leads out. The kept moment is the nearest one, up to 11 blocks off.

## The seven held by the code, again on train 81's main (27 December)

The same moments as kept, three plays each, 6,000 ticks, on `970e8b5d`. Before, none of them was out in any play. For a few seconds of these plays a build ran beside them.

| Player | Out | The mend |
|---|---|---|
| e40c15 707 Sol | 3 of 3 | F-25c4gq |
| e40c15 606 Sol | 3 of 3 | F-25c6n26, F-25c6n22 |
| t76 202 Kindred | 3 of 3 | F-25c4gp |
| t76 404 Kindred | 3 of 3 | F-25c4go |
| e40c15 606 Echo | 1 of 3; off its portal in all three, 23 blocks, and back near it in two | F-25c6n26, F-25c6n22 |
| e40c15 404 Sol | 1 of 3 | rests (F-25c4eo6) |
| t76 101 Kindred | 0 of 3; its bed's loop is gone (F-25c4gw), the climb out from under its lake still finds no step | none |

## What this can't tell

- The ground is the block kept round the player, 33 by 17 by 33, walled. What a player would do past its edge isn't seen.
- As kept, whatever it had set aside outside that block is not put back.
