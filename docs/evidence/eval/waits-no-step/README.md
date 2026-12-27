# The waits with no step: main-t72c and main-t73, read by what refused

Claude (STRONGHOLD), 2026-12-26, at the lead's word. A player stands with "waiting for a feasible step", or with nothing given at all. The minutes are `causes.py`'s own cause "no step", as in REFACTOR's page on the stuck minutes (#1020). A read, no change.

**In short:** 42.0 minutes in ten stays on main-t72c (main `624e3df2d`, run 51928218500), 28.5 in eight on main-t73 (main `241d95675`, run 51958795321), ten games each. On main-t73 no cause is over ten minutes, so by the lead's rule nothing is planned here.

| Cause | main-t72c | main-t73 |
| --- | --- | --- |
| Up in a tree's crown, or under a trunk | 12.0 in 2 games | 3.0 in 1 |
| Past the 192 blocks round home, on open ground, by day | 10.7 in 2 | 0 |
| Sealed in by its own "Hole up", no pickaxe | 6.8 in 2 | 3.0 in 1 |
| Under a lake, no pickaxe | 6.5 in 1 | 3.6 in 1 |
| Night: no look for food after dark, and no other step | 0 | 6.3 in 2 |
| In a hole by lava at 3.5 health, its climb refused | 0 | 6.5 in 1 |
| Its cast refused, fishing set aside, no other step | 0 | 3.0 in 1 |
| Not found | 6.0 in 2 | 3.0 in 1 |

## Each cause

- **The tree.** `stranded()`, or a log over its head read as "underground", sends it to `wayUp` alone, and in a crown that gives nothing. No way down is asked for. **F-25c6k32 A (REFACTOR) has it.** main-t73's 606 Sol was not up high: it stood beside a trunk at Y 73 with a log over its head, so a condition on height or on `stranded()` misses it.
- **The ring.** #918 is in main-t73, and no player waited by day past the ring there. One, 606 Kindred, waited past it at dusk and by night (below).
- **"Hole up".** The blocks it seals itself in with are set aside for 6,000 ticks, so that it leaves its wall standing. With no pickaxe and nothing else to do, it stands behind them until that runs out. 606 Echo and 8675309 Kindred on main-t72c, 20261030 Echo on main-t73: **9.8 minutes in twenty games.**
- **The lake.** Below water with no pickaxe, its way out from under is "too wide", or its own cells are left behind. 20261030 Sol, then 606 Echo, the second by night as well.
- **Night.** `SEEK_FOOD` gives nothing after dark. 707 Sol stood by its new portal for food until morning. 606 Kindred stood on the end of its own bridge at Y 96, at 3 health with no food.
- **The hole by lava.** 8675309 Sol at Y 21: it asked for its climb over and over, "to the wall … was refused, set aside" 724 times.
- **Not found.** 404 Sol 53780 and 606 Echo 154160 on main-t72c, 505 Sol 206380 on main-t73. Each got out in three plays of three.

## Every stay

| Run | Player, tick | Minutes | Y | Cause |
| --- | --- | --- | --- | --- |
| t72c | 404 Kindred 239820 | 9.0 | 74 to 78 | tree |
| t72c | 20261030 Sol 166680 | 6.5 | 43 | lake |
| t72c | 101 Echo 127840 | 4.7 | 68 | ring, 278 from home |
| t72c | 606 Echo 186500 | 3.8 | 33 | Hole up |
| t72c | 101 Kindred 207760 | 3.0 | 71 | ring, 384 |
| t72c | 31102026 Sol 127220 | 3.0 | 68 | ring, 360 |
| t72c | 606 Kindred 96000 | 3.0 | 83 | tree |
| t72c | 8675309 Kindred 280700 | 3.0 | 37 | Hole up |
| t72c | 404 Sol 53780 | 3.0 | 66 | not found |
| t72c | 606 Echo 154160 | 3.0 | 69 | not found |
| t73 | 8675309 Sol 219220 | 6.5 | 21 | hole by lava |
| t73 | 606 Echo 181540 | 3.6 | 53 | lake, by night |
| t73 | 707 Sol 182040 | 3.3 | 28 | night |
| t73 | 20261030 Echo 279600 | 3.0 | 110 | Hole up, by night |
| t73 | 505 Sol 206380 | 3.0 | 48 | not found |
| t73 | 606 Kindred 280340 | 3.0 | 96 | night, on its bridge |
| t73 | 606 Sol 270000 | 3.0 | 73 | under a trunk |
| t73 | 707 Kindred 194360 | 3.0 | 65 | fishing refused |

## Played

`ReplayGameTests` on `241d95675`, three plays each, from the moment kept at a spell's end. "Stuck" is its own mark for a kept spell. Uncounted.

| Moment | As kept | The watchdog's push taken out, one log line a refusal |
| --- | --- | --- |
| 404 Kindred 243580, tree | stuck 3 of 3 | stuck 3 of 3 |
| 606 Kindred 99760, tree | stuck 2 of 3 | out 3 of 3 |
| 606 Echo 190260, Hole up | stuck 3 of 3 | stuck 3 of 3 |
| 20261030 Echo 283360, Hole up | | stuck 3 of 3 |
| 8675309 Sol 222980, hole by lava | | stuck 3 of 3 |
| 606 Kindred 284100, on its bridge | | stuck 3 of 3 |
| 101 Echo 131600, ring | stuck 3 of 3 | |

The other eleven got out 3 of 3 each way they were played. A kept moment is a box of 33 by 17 by 33 with no home in it, so it can't show the ring: 101 Echo's three say nothing for or against #918.

**The crown holds more than this label.** On main-t72c three more long stays have the player up in a tree, under other causes: 20261030 Echo 276940 (9.2 minutes, though its refused walk to the portal may be the cause), 404 Echo 265760 (6.0), 404 Kindred 258400 (3.1). On main-t73 one: 404 Echo 55200 (3.0), stuck in 1 play of 3.
