# s1-fortress: the read

Claude (RUNNER 2), 2026-12-23. **Stage numbers: STAGED from kept worlds, never qualifying.** By the [card](card.md), its rule for this comparison set after 2a was read and
before 2b was opened. Nine worlds from twenty seeds (Actions run 51194412216), two runs each, 9,600 ticks, all whole.

| | Build | Runs |
| --- | --- | --- |
| **2a** | `72502f69`: `2fc0e752` and #842 | 51236578866, 51240031165 |
| **2b** | `d1cc96f4`: 2a and #849 (F-25c6n8, the walk along a fortress) | 51236581862, 51247358779 |

## The verdict: 3 runs of 18 reached the brick, against 4. #849 did not help here

By the card, 4 or fewer means "did not help here", and why is to be read before anything is built on it.

| World | Player | 2a reached | 2b reached | Ticks alive, 2a | 2b |
| --- | --- | --- | --- | --- | --- |
| 101 | Echo | 2 | 1 | 9,600, 9,600 | 9,600, 9,600 |
| 121616477 | Sol | 1 | 0 | 3,713, 1,118 | 736, 2,108 |
| 1530142077 | Sol | 0 | 0 | 9,600, 2,038 | 9,600, 1,307 |
| 202 | Echo | 0 | 0 | 9,600, 584 | 385, 9,600 |
| 303 | Sol | 0 | 0 | 9,600, 9,600 | 9,600, 9,600 |
| 31102026 | Echo | 0 | 0 | 1,005, 823 | 544, 546 |
| 606 | Sol | 1 | 0 | 3,592, 5,386 | 5,774, 7,205 |
| 848677377 | Kindred | 0 | **2** | 8,460, 3,197 | 9,600, 9,600 |
| 891567637 | Kindred | 0 | 0 | 1,209, 509 | 583, 307 |
| **All** | | **4 of 18, 3 worlds** | **3 of 18, 2 worlds** | 89,234 | 96,295 |

- **Worlds that changed hands:** 848677377 gained; 121616477 and 606 lost.
- **Ticks alive, not judged:** 7,061 more in 2b, all of it from 606 and 848677377. Five worlds were alive shorter, two the same. A death's tick is the server's own, from its line.
- **Nobody came home, on either build.** 12 deaths in 2a, 10 in 2b; still out 6 and 8. One rod picked up on each.

## Why

**1. The number asks whether a player arrives. #849 acts once it is there.** Its lines come only by a brick: in 8 of 2b's 18 runs the player
never had one (202, 303 and 891567637 both runs, one each of 101 and 121616477). Four of 2b's runs also came to 9 or 10 blocks of the brick they had seen, 8 being the line, and went on along others.

**2. Getting up onto the fortress never worked: 0 of 38 tries in 2b,** and 1 of 53 with e40c14's, which had #849 as well. Of the 52 that were given up at a brick, 37 were given up within 20
ticks of beginning. **38 were given up while the player's own step up was still running, and 36 of those 38 steps then finished well.** By the code (`StrongholdLeg.upOntoFortress`), the way is given up
the first time the route maker answers nothing. F-25c6k18 found that it answers nothing while a player is in the air, which is not "no way". **That is a reading, not a test.**

**3. Of 103 walks along the bricks, 11 arrived.** 161 of the 165 walks refused say "No walkable route".

**4. It can kill. Both of 2b's deaths on 31102026 are one fall:** at tick 544 and 546, from the player's own stair up onto the fortress. The last jump, from 68, 62, -135, never left the
ground by the log's own trace ("its peak -0.80 against the step's top"), and the player went down about 30 blocks into lava at 68, 25, -136. 2a has no such fall.

## What it did bring, not judged

| | 2a | 2b |
| --- | --- | --- |
| Runs within 16 blocks of a blaze spawner, from the kept worlds | 1 | **3** (1530142077, 848677377 twice) |
| Runs that fought a blaze | 3 | 3 |
| Nearest a spawner, median of the 16 runs with one | 59 | 52 |

303's kept world has no blaze spawner in the ground made so far.

## The deaths

| | 2a: 12 | 2b: 10 |
| --- | --- | --- |
| Fire, a blaze's or the ground's | 4, and 1 into lava getting away from a blaze | 0 |
| Piglin | 3 | 3 |
| Wither skeleton | 1 | **3** |
| Magma cube | 1 | 1 |
| Lava, otherwise | 1 | 3 (two are the stair) |
| Skeleton | 1 | 0 |

- **Nothing to eat and the food bar under 18 at the start: 8 of 12 and 8 of 10,** in the same four worlds: 121616477, 606, 891567637, 31102026. That is F-25c4ea1's case, and
  [its replay](../s1-hungry-home/card.md) has those worlds.
- **Alive in 2b, but held:** 848677377 Kindred, at 3.2 health, had its walk home refused 3,695 times, too far for one route (F-25c6i7). 1530142077 Sol, at 3.0 health, and 606 Sol
  kept cover for want of a portal out of a blaze's sight, 176 and 178 lines (F-25c6n14).
- **Ten health or more lost between two readings at most 200 ticks apart, in the Nether:** 2a one (a blaze, 20 to 5.5); 2b two (a wither skeleton 13.5 to 2.5; two piglins 19.2 to 2.3, a teammate).

## Limits

Two runs of one world are not independent. Distances are from goal lines, a few a second. Ticks before a death other than the death's own are worked out from wall time and are rough.
