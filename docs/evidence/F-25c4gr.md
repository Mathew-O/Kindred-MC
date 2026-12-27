# F-25c4gr — Would a clean slate free a player stuck in one place? A trial

Date: 2026-12-27
Agent / branch: Claude, CI SPEED (claude/f25c4gr-clean-slate-1227), at the lead's word; a child of F-25c4
Build: each game's own: main-t76 (run 52014239859) `4e109964`, e40c15 (run 52034793102) `2dd9f288`
Status: open (the way and the mark set; not played yet). No change to the mod.

## The question

In every batch a few players stand at one place to the game's end, each by another cause, and the watchdog's moves elsewhere don't help. Would they get away if all they had ruled out, held or used up there were forgotten once?

## Not simply a kept moment played again

The trial was asked for as the kept moment itself, "a fresh runtime on the real ground". **But a kept moment carries the goal's memory, and the replay puts it back** (F-27a, `restoreMemory`). Played as it is, nothing is forgotten. So each moment is played two ways:

| | Clean | As kept |
|---|---|---|
| Put back | what it knows: ores and trees seen, home, its portals and fortress, the portal it was casting | all the moment kept |
| Forgotten | cells and trees set aside, failures, approaches, places not reachable, cover held, tasks set aside, caves visited, its own digs, where it was stranded, its search's heading and stalls, the count of spells | nothing |

The portals must stay known: a player in the Nether with no memory at all takes the place where it stands for its portal home. The mark is read on the clean plays. The others show how many get away with nothing forgotten, on the same staged ground.

## Who

By the consoles ([who.py](eval/clean-slate/who.py)): three or more of the watchdog's spells ("Goal made no progress for ... ticks near ...") within 8 blocks of one place.

- **Main-t76, nine:** 101 Kindred (25 spells), 101 Sol (4), 202 Kindred (13), 202 Sol (4), 202 Echo (15), 303 Kindred (5), 606 Kindred (3), 707 Kindred (4), 8675309 Kindred (4).
- **e40c15, five:** 20261030 Kindred (3), 20261030 Echo (3), 606 Sol (7), 606 Echo (23), 707 Sol (60). Two spells of 20261030 have no name beside them and are not counted.
- **Named by the lead, with fewer than three spells at one place, five:** main-t76's 20261030 Sol, 404 Kindred, 31102026 Sol; e40c15's 101 Kindred, 404 Sol. Played as well, and counted.

**19 players.** For each the last moment the watchdog kept at that place; for the five named, the last it kept at all.

## How, and the mark: set before any counted play

- Three plays each way, 6,000 ticks each, one scene at a time on the server, on the game's own build: 114 plays. The replay is changed in a throwaway copy only: it plays on to 6,000 ticks and says each second where the player is ([make.py](eval/clean-slate/make.py)).
- **Out:** more than 16 blocks from its start, or within 2 blocks of a side of the kept ground or in its top layer, and never again within 6 blocks of its start; alive to the end ([read.py](eval/clean-slate/read.py)). The ground's floor is not an edge.
- **Mark (the lead's):** at least half of the players, 10 of 19, out in 2 of 3 clean plays = an outline. Fewer = the row rests, and the table says who is held by the ground and who by the code.
- Beside it, not part of the mark: the same count as kept. If as many get out with nothing forgotten, the forgetting isn't what freed them, and the page says so.

**Before the count** the changed replay was tried once, 600 ticks, on a moment of another game (main-t73's 606 Echo), to see that it writes its lines.

## What this can't tell

- The ground is the block kept round the player, 33 by 17 by 33, walled. What a player would do past its edge isn't seen.
- As kept, whatever it had set aside outside that block is not put back.
