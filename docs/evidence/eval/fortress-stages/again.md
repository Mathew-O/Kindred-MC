# Where trips to a fortress stop now: e40c18, e40c19 and e40c20

Claude (LOOPS), 2026-12-28, at the lead's word; F-25c6i37. A read, no code, nothing played. The stages and trips of [the read before](README.md), its scripts, on thirty newer games (runs 52176815722, 52234822854, 52268017819), with two stages more. Each trip: [trips-e40c18-20.csv](trips-e40c18-20.csv).

- **More come to a fortress, and more get a rod home:** 86 trips in 19 games against 48 in 14; 8 trips in 5 games brought a rod home, one of them picked out of a dead player's things, against none.
- **Food still turns most of them, and before any blaze.** 48 of the 78 with no rod home were first turned by "home for food", 33 of these before they saw a blaze.
- **The mark is met:** home for food, with the fortress only known and not walked on yet: **21 trips in 12 games** (12 in 8 asked). 15 of the 21, in 9 games, went in with nothing to eat.
- **Those are mostly a round, not a trip.** Of 26 that went in empty 18 had come home hungry from their last visit, and 13 of the 18 had not picked up one piece of food since. They are held at the portal, let through hungry by a clock, and turned at once.
- **With 24 food points or more none was turned before a blaze,** and 17 of 19 saw one.
- **No other cause comes near:** killed, by stage and beginning, 5 at the most.

## How far they got

| Stage | Reached, before | Reached, now | Furthest for, before | Furthest for, now |
| --- | --- | --- | --- | --- |
| a fortress known | 48 | 86 | 12 | 29 |
| walked on it | 35 | 54 | 13 | 14 |
| a blaze seen | 23 | 42 | 4 | 7 |
| fought | 19 | 35 | 7 | 11 |
| hit | 12 | 24 | 5 | 2 |
| down | 7 | 22 | 3 | 8 |
| its rod seen lying | 4 | 12 | 1 | 5 |
| the rod in the bag | 3 | 10 | 0 | 2 |
| **the rod out of the fortress** | 3 | 8 | 3 | 0 |
| **the rod home** | **0** | **8** | 0 | 8 |

"Out" is 24 blocks clear of every brick it walked to and of where it picked the rod up. **Before, all three died on the way home with it; now all eight that came out came home.** Two died in the fortress with a rod, both by a wither skeleton.

By batch: e40c18 23 trips, 5 games, 1 rod, none home; e40c19 31, 7 games, 3 home; e40c20 32, 7 games, 5 home. So 5 of the thirty games had a rod home, and 11 never came to a fortress.

## The first thing that turned or killed the 78 with no rod home

| First cause | At the stage | Trips | Games | Came home | Died |
| --- | --- | --- | --- | --- | --- |
| **told home for food** | **a fortress known** | **21** | **12** | 15, in 6 games | 5 |
| | walked on it | 12 | 9 | 8, in 6 | 4 |
| | a blaze seen or fought | 7 | 6 | 1 | 6 |
| | hit, down, or its rod lying | 8 | 8 | 3 | 5 |
| killed | a fortress known | 9 | 6 | | 9 |
| | walked on it | 3 | 2 | | 3 |
| | a blaze seen | 5 | 4 | | 5 |
| | fought | 6 | 5 | | 6 |
| | down, or its rod lying | 3 | 3 | | 3 |
| | with the rod in the bag | 2 | 2 | | 2 |
| home, not told; the game's end | a fortress known | 1; 1 | | 1 | |

- One of the 21 was still in at the game's end.
- **By the lead's stricter ruling of the read before** (only a trip that came home by it counts) the one stage has 15 trips in 6 games, short of 8 games. Both stages before a blaze together have 23 in 10 games, against 10 before.
- **Before, by the same count:** told at "a fortress known" 10 trips in 6 games, at "walked on it" 9 in 7.
- **The killed ones by how each began** ([nether-beginnings](../nether-beginnings.md), taken over): off an edge 13, the fortress's mobs 13, piglins 7, its own footing shot off 6, unfed on the way home 4, others 5; that is all 48 that died, 20 of them told home before. At one stage no beginning has more than 5 (piglins, a fortress known).

## Food at the crossing

| Food points going in | Trips | Told home before a blaze | Saw a blaze | A rod in the bag |
| --- | --- | --- | --- | --- |
| none | 26 | 21 | 7 | 1 |
| 1 to 11 | 12 | 5 | 4 | 0 |
| 12 to 23 | 29 | 9 | 15 | 5 |
| **24 or more** | **19** | **0** | **17** | **4** |

The told ones here are 35, as two of them brought a rod home all the same. In the read before 10 of the 16 with 24 points or more saw a blaze, and 13 of the 32 with less. **It isn't shown that food is the cause:** who has more is better off in other ways too.

**What was raw.** 37 of the 60 with food had raw meat in the bag, 702 points of all they held, 1,405 had it been cooked. 22 of the 37 would have gone from under 24 points to 24 or more. Of the 33 told home before a blaze 7 had raw meat.

**What they had to cook with** (the 27 of them that died, by the bag kept at the death, not at the portal; `rawcook.py`):

| | With fuel | Without |
| --- | --- | --- |
| a furnace held | 2 | 3 |
| stone for one, and a table or the wood for it | 8 | 1 |
| stone for one, no table | 7 | 5 |
| no stone for one | 1 | 0 |

## Those that went in with nothing

| How it came to be empty | Trips | No food picked up since |
| --- | --- | --- |
| home hungry from its last visit | 18 | 13 |
| died on its last visit | 3 | 1 |
| its first visit | 5 | 0 |

- **They were held, and to no use.** 25 of the 26 were let through hungry by one of the hold's clocks or limits, after 600 to 23,394 ticks.
- **10 of the 26 went in at food 6 or less.** The rule for a player let in hungry sends it home at 6 or less (`HungryTrip.LET_IN_FOOD`), so the hold lets through what the next rule turns back. They were told home at once or within 2.1 minutes, after 125,000 ticks held between them.
- **Most of a hungry hold passes with no task:** 68% of the ticks in the 69 holds ended for nothing gained in 1,800 ticks of daylight, mostly by night. That is F-25c4ea4, which rests.

## Outline, for the lead (no code)

**The cause has a row already: F-25c4ea9,** taken up after e40c20: at 13 or less with an empty bag the hold doesn't end, and looks farther, as the food later found lay 190 blocks from the portal in the middle and the holds had looked 78 off. From this read:

1. **It is the right place.** 15 of the 21 went in empty. Of the 26 empties 18 are the same round again: home hungry, nothing found near the portal, through again.
2. **At 6 or less it shouldn't end by any clock,** whatever is chosen at 7 to 13: such a crossing is turned back on arrival by the other rule.
3. **A mark for it from here, on e40c21's ten games:** trips told home for food before a blaze, 33 in these thirty, 11 in ten. 5 or fewer: it did it. 9 or more: it didn't.
4. **Beside it F-25c4ea8,** a furnace made at the portal for raw meat and fuel. It rests, as 5 of 14 had a table or the wood where 8 were asked. Here it is 8 of the 15 with fuel and stone and no furnace. It reaches few of the empty ones, but would lift most of the 22 over 24 points.
5. **Not proposed: asking for 24 points before any crossing.** The table speaks for it, but it says who does well, not why, and what the hold would cost is not known. A trial would show it.

## What this can't tell

- A stage is reached at the first line that shows it, as before. A trip that knows the fortress from an earlier visit has the first stage as it steps through: 60 of the 86.
- One player's round makes several trips; the games are counted beside them for that.
- The two sets are different builds with much between them. That more get further isn't any one change's doing.
- 19 of thirty games had a fortress.

## To run it

`python3 -I again.py RUN ... [-v] [--csv OUT]`, `empties.py RUN ...`, `rawcook.py TRIPS.csv DIR`. RUN holds SEED/console.txt.
