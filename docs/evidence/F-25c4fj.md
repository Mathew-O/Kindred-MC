# F-25c4fj — A fight's record says where the foe was, and who killed it

Date: 2026-12-23
Agent / branch: Claude (NETHER LAVA), claude/f25c4fj-fight-records-1223, at the lead's word
Build: on main 3e5bfac1
Status: in review; built, log only, counted 40 of 40; #943

## What was missing

The fourth fortress batch compares two builds by blazes killed and by why a healthy player can't get at one (F-25c4fh, F-25c4fi). A fight's record (E-41a) could answer neither:

- it held how far the foe was, not its height or side;
- a won fight ends "The target was defeated or is gone", which is also what it says of a foe that despawned or that something else killed;
- it did not hold the fire on the player, which goes on hurting it after the fireball.

## The change (log only)

| Where | What |
| --- | --- |
| each frame, the foe | `dx`, `dy`, `dz`: from the player's feet to the foe's, in blocks, east, up and south; null while the player does not see it. Whether it sees it was there already (`visible`) |
| each frame, the player | `fireTicks`: how long it will go on burning; 20 cost one health |
| events | `killed target=<id>`, in the frame of the player's own blow that lands and leaves the foe dead |

No decision reads any of them. Fields are added and none changed, so the schema stays 1. A record still holds only a fight's last 1,200 frames, and a player's newest 50 fights. `killed` is not written for a declared opponent's fight in its fixed style, whose blows were never in the events, nor for a blow struck outside a fight.

## Checks, fixed before any counted run

`NativeEncounterGameTests`, STAGED, 40 of 40 each:

- **A zombie fought and killed:** the event is there once, in the record's last frame.
- **A blaze four blocks up, taken away in mid-fight:** the fight ends in the same words, and no frame says killed; the place written is where the blaze was, within 0.01, in every frame the player sees it.

`EncounterRecorderTest`: the line as written, and no place for a foe out of sight.

## Results

First trial: the zombie's case passed. The blaze's failed by its own staging, hung in the roof of the test ground and so never seen; it now hangs under it. No counted run had begun.

**The count: 40 of 40, both cases, no failure** (4d63a4c1a; `EncounterRecorderTest` passes).
