# F-25c4fv — its feet in gravel, its head under water, a player drowns with air close by

Date: 2026-12-26
Agent / branch: Claude (STRONGHOLD), `claude/f25c4fv-feet-held-1226`, at the lead's word; from [main-t72c's drownings](F-25c4eo.md)
Stands on F-25c6k31's head `da5ed7c82` and the three water changes (#929, #989, #1005) with main `241d95675`.

Status: counted, every bar met; its gate passes. It lands after F-25c6k31 (#1024). Open until a live read.

## What happens

Gravel comes down round a player's feet in flowing water. Two of main-t72c's five drownings, each with air two or three blocks off:

- **404 Sol, tick 100,759,** and **8675309 Echo, tick 57,070:** each drowned while the plan said "in deep water with no way out it can reach".

**The cause:** the plan asks for "Dig its feet out" (F-25c4ew) before it asks for a way out of the water. The deep-water stop ends that dig on its first tick, so it is thrown away, and the way out is never asked for. Logged on the kept
moments: thrown away in all seven traced plays that drowned, in none of the three that lived.

## What was tried first, and dropped

Uncounted, on F-25c6k31's branch before main was in it, the two kept moments whole:

| | 404 Sol | Echo, some 10 ticks of breath, as kept |
| --- | --- | --- |
| As it was | 0 of 20 | 7 of 20 |
| The dig let through the deep-water stop alone | 0 of 5 | 1 of 5 |
| The way out of the water asked for first | 15 of 15 | 7 of 15 |

The first idea was the second row. With little breath left the drowning alarm ends the dig all the same. A body with its feet in gravel can swim out of it, which the second row takes for impossible.

## The change

- **The way out of the water first,** with its head under and only its feet held.
- **The dig when the swim gets it nowhere:** twenty ticks in one cell, and the dig has its turn, once a spell, 150 ticks at most. Neither the deep-water stop nor the drowning alarm ends it then. After that, the swim again.
- **Only for a dig it can be given.** A block it may not or can't break never takes the swim's turn.
- **In the dig's turn a mob in its blow's reach is fought first,** as F-25c6k31 has it on dry ground. STAGED, a drowned beside Echo, five a side, uncounted: before this it was never struck and the dig stopped to fight back in all five; after, fought in all five.
- **A break doesn't tread water at the block its own feet are in** (`NativeBreakAction`). Treading lifted the body until it had no line to the block, and the dig was dropped at every bob. The two cases passed without this, by another way out.
- One line a spell: "F-25c4fv: … its feet held in gravel, its head under water: …".

On dry ground nothing changes.

## Criteria, before the code

`NativeFeetHeldUnderWaterGameTests`, STAGED: both grounds cut from the kept moments, a shell of bedrock round them, the player where it drowned with a kit named in the class. It passes alive with its breath back to 250 within 600 ticks.
Committed at `cb30ee2c2`.

- **Sol,** 40 ticks of breath and 17 health: without the change at least 7 of 10 fail, with it 40 of 40.
- **Echo,** its breath whole: the same. Meant for a guard; three uncounted runs without the change had all drowned.
- **Guards:** `NativeFeetInGravelGameTests` and F-25c6k31's `NativeStopAndPlanGameTests`, 20 of 20.

## Counted: met (Actions 51960671216)

"Without" is the same head with this change's code taken out, `e8a94704f`.

| Case | Without | With |
| --- | --- | --- |
| Sol | 0 of 10 | **40 of 40**, in 94 to 95 ticks |
| Echo | 0 of 10 | **40 of 40**, in 173 to 175 ticks |
| Feet in gravel on dry ground, two cases | | 40 of 40 each |
| F-25c6k31's four | | 40 of 40 each |

Over the 40 runs the dig of its feet got through 120 times and was dropped none. Sol gets out by the swim alone; Echo's body never leaves its cell in the swim, and it gets out by the dig.

## Not mended

**Echo with some ten ticks of breath,** the whole kept moment: 5 of 10 live with the change. In the one death traced, on the build before the last two fixes, the swim took the body out of the gravel in some 12 ticks and to one breath (116 of 300). Then it went back under in a cell of water beside, and stayed on one spot (local 0.83, 0.60, a block under the top of the low way) for some 340 ticks until it drowned,
"Get out of the water: up for air" given all the while. **To find it again:** "F-25c4eo: … keeps to the low way at …, not swum up over it", then "Route to … is blocked [Get out of the water: up for air]", the goal eight blocks straight up. What holds it there is not known. By the lead's word it rests.

## Its gate: passes (51981218807, 2026-12-26)

On `44eb785d5`, train 74 and F-25c6k31 in it, against `96bead76d`, the same with this change's code taken out: F-25c6k31 was not on main yet, so the other side was named (`confirm_ref`) and the two differ in this change alone. The lead agreed. That side's game code is #1024's at `949c5bb37`, file for file.

112.7 scenes failing a run against 115.0 (p 0.719), 498 scenes, three runs a side. No kind of death over its line; water 3 against 3. Nine scenes alone, none near 0.01.

**It says nothing of what the change is worth:** the change acted once in the three runs. A player had cast obsidian into the cell its own feet were in, under water, 297 of 300 breath left: "its feet held in obsidian", given the way to dry ground, and its scene passed the same moment. No death within 200 ticks of a line.

## Remaining

- A live read: its line, and whether anyone still drowns with its feet held.
