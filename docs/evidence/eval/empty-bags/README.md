# 59 trips went into the Nether with nothing to eat: did they know of food?

Claude (MODES on MOVEMENT), 2026-12-27, at the lead's word; F-25c6i32. A read, no code, nothing played. The 59 of [nether-company](../nether-company/README.md)'s 127 trips whose own line at the portal says "food held none": e40c16's two arms and e40c17, thirty games, the 59 in 22 of them. Each with its facts: [trips.csv](trips.csv).

- **Hardly ever. The mark is missed:** in 5 to 8 of the 59 had the player seen an animal within 96 blocks in the last 12,000 ticks, where 20 were asked. By the loosest count it is 14.
- **They were not let go early.** 55 of the 59 had been held, 12,747 ticks in the middle case, some 5,400 of them by day.
- **An empty bag costs the trip, and doesn't show in the deaths:** 7 of the 59 came to a fortress and 2 saw a blaze, against 41 and 21 of the 68 with food. In each trip's first ten minutes the deaths an hour are alike, 5.6 and 5.3.
- **Found on the way:** of 274 meals taken while a crossing was held for food, 113 were taken at 18 or 19 of 20. Kept back while hurt they would have changed 15 of 106 hungry holds at the sure count, where the lead asked for 25: it rests.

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

- **Why:** `SurvivalPolicy.worthEating` says yes to any food while the player is hurt and the bar is under 20.
- F-25c4ea1's kept meal is for the unhurt ones. **What would keeping the hurt ones' add?** The lead's mark, set before the count: 25 or more of the 106 holds that ended hungry would have ended with food. Then it is built, as F-25c4ea7.

| Of the 106 holds that ended hungry | Holds |
| --- | --- |
| had any meal at 18 or 19 | 28 |
| **one of them surely taken hurt, none said to be under 10 health** | **15** |
| ... and the player healed whole before the bar was at 17, by its health as last said | 4 |

- **Not met: 15, and it rests.** The log can't tell the other 12 or 13 either way. A hurt player is told by a health said within 600 ticks, or by a piece too big for an unhurt one to eat. Of the 113 meals 29 were surely hurt; their health is said at 11: 8.2 to 20, 17.5 in the middle.
- **And the game's own rule takes most of those away.** At a bar of 18 or 19 a player heals 1 health in 80 ticks, and each costs 6 exhaustion, one and a half of the bar (`HungerManager.update`, 1.21.1). So with no saturation left it heals 1 health from 18, or 2 from 19; then the bar is at 17 and it heals no more. It isn't slower without the meal, it stops. Short of more than that, it would eat the piece some 80 to 160 ticks later.
- **What it does not show:** that these players would have done better with the piece in the bag.

## e40c18 (2026-12-28): about half again

The next ten games, run 52176815722, by the same `hold.py`. What is on its way against it (F-25c4ea2, F-25c4ho and the mends of F-25c4ea1) was in none of them.

| | e40c16 A | e40c16 B | e40c17 | e40c18 |
| --- | --- | --- | --- | --- |
| Went in with nothing to eat | 22 of 49 | 21 of 46 | 16 of 32 | **29 of 58** |
| Held before that, middle, minutes | 10.7 | 6.7 | 12.0 | 10.3 |
| of it with no task | 1.5 | 2.0 | 8.2 | 8.3 |
| Of those trips: died | 12 | 6 | 8 | 8 |
| rods | 0 | 0 | 0 | 0 |

- **They get no further than before:** 7 of the 29 came to a fortress and none saw a blaze, against 16 and 10 of the 29 with food.
- **They still die about as often by the hour:** 4.5 against 3.7, p 0.38. The script says 19 deaths with food; two of those were in the Overworld, after a way home it did not see.
- **They still knew of hardly any food:** in 1 to 3 of the 29 an animal seen within 96 blocks in the last 12,000 ticks.
- Most of the hold is again spent with no task. That is F-25c4ea4, which rests by its mark.

## What this can't tell

- **What it saw and never said.** An animal is known here by the player's own lines: one it walks up to or hunts, one it goes back to, one it lists as it sets out. A herd it saw in passing and didn't name is missed.
- One it only walked up to counts, though it may have eaten it. So within its rules the count is a most.
- Food in chests, crops and berries: no line of them was looked for.

## To run it

`python3 -I hold.py RUN ...` (`-v` lists each trip, `--csv` writes trips.csv); `meals.py RUN ...` for the meals taken while held.
