# 59 trips went into the Nether with nothing to eat: did they know of food?

Claude (MODES on MOVEMENT), 2026-12-27, at the lead's word; F-25c6i32. A read, no code, nothing played. The 59 of [nether-company](../nether-company/README.md)'s 127 trips whose own line at the portal says "food held none": e40c16's two arms and e40c17, thirty games, the 59 in 22 of them. Each with its facts: [trips.csv](trips.csv).

- **Hardly ever. The mark is missed:** in 5 to 8 of the 59 had the player seen an animal within 96 blocks in the last 12,000 ticks, where 20 were asked. By the loosest count it is 14.
- **They were not let go early.** 55 of the 59 had been held, 12,747 ticks in the middle case, some 5,400 of them by day.
- **An empty bag costs the trip, and doesn't show in the deaths:** 7 of the 59 came to a fortress and 2 saw a blaze, against 41 and 21 of the 68 with food. In each trip's first ten minutes the deaths an hour are alike, 5.6 and 5.3.
- **Found on the way:** of 274 meals taken while a crossing was held for food, 113 were taken at 18 or 19 of 20. A player that is hurt eats at once whatever it finds, and is then still held for want of food.

## What held them, and what let them go

| Let go by | Trips | Held, middle | of it with no task | Died | Home |
| --- | --- | --- | --- | --- | --- |
| 1,800 ticks of daylight with nothing gained | 32 | 8,008 | 2,369 | 15 | 17 |
| 12,000 ticks of daylight held | 12 | 21,629 | 9,079 | 1 | 9 |
| its meal eaten, and a look since that found no more | 10 | 4,858 | 419 | 6 | 2 |
| its meal eaten, and its bar burnt down again | 1 | 12,910 | | 1 | 0 |
| no hold said in that life | 4 | | | 3 | 1 |

- Four more were still in at the end of the game.
- **None was let go by its bar being full enough.** The bar as they were let go ran from 0 to 20, eleven at 20.
- They went in 2.8 minutes after, in the middle case. 44 of the 55 were let go by a clock of daylight, so by day.
- **13 of the 20 that went in at food 6 or less were out again, or dead, within a minute.**

## What food they knew of as they were let go

| Animals seen within 96 blocks | Trips |
| --- | --- |
| **in the last 12,000 ticks, less those since hunted or found gone** | **5 to 8** |
| the same, with none taken off | 14 |
| at any time, less those hunted or found gone | 33 |

- "5 to 8" is by how two sightings close together are counted. The five by the narrow count are named in the table.
- **Of the five, none knew of more than one of a kind,** by the lines that say how many.
- **What they had seen was long ago:** 33 against 8. It is what F-25c4ey goes back to, and mostly finds gone.
- **Fish:** 10 had a line of water or of fishing in the last 12,000 ticks. Where a line tells of a rod, 11 trips, it says none.
- **Raw meat elsewhere:** no line tells of any. In the bag there was none, as that is what makes these the 59.

## What became of them

| | Trips | Died | Home | Hours | Deaths an hour | Fortress | Blaze | Rod |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **Nothing to eat** | 59 | 26 | 29 | 5.1 | 5.12 | 7 | 2 | 0 |
| **Something** | 68 | 47 | 19 | 12.8 | 3.66 | 41 | 21 | 3 |
| ... and ready | 45 | 32 | 12 | 10.4 | 3.07 | 30 | 16 | 3 |
| ... not ready | 23 | 15 | 7 | 2.4 | 6.23 | 11 | 5 | 0 |

- **The deaths don't tell them apart:** p 0.11 over all, 0.46 in the first ten minutes. Without the three longest trips the ones with food died 5.17 times an hour. It is what [food-stock](../food-stock/README.md) found.
- **Longer in:** 6.2 minutes against 2.7. With food they get to the fortress, and die there.
- None of the 59 can be ready, as ready asks for 8 food points.

## Eaten while held

119 holds in the thirty games: 106 let through hungry, 13 went through with food. 68 of them had a meal.

| The bar before the meal | Meals |
| --- | --- |
| under 17 | 104 |
| 17 | 57 |
| **18 or 19** | **113** |

- **Why:** `SurvivalPolicy.worthEating` says yes to any food while the player is hurt and the bar is under 20. At 18 it heals without a meal, more slowly.
- **What it might mean:** a pig found while held is eaten at 19 for one point of the bar, and the bag is empty again. Of the 59, 13 had such a meal in their hold.
- **What it does not show:** that these players would have done better with the piece in the bag. By the table above more of them would have come to the fortress; nothing says more would have lived. And a hurt player heals faster for the meal.

## What this can't tell

- **What it saw and never said.** An animal is known here by the player's own lines: one it walks up to or hunts, one it goes back to, one it lists as it sets out. A herd it saw in passing and didn't name is missed.
- One it only walked up to counts, though it may have eaten it. So within its rules the count is a most.
- Food in chests, crops and berries: no line of them was looked for.

## To run it

`python3 -I hold.py RUN ...` (`-v` lists each trip, `--csv` writes trips.csv).
