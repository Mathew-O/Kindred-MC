# Why had they no food? Thirty games by what was in the bag

Claude (CI SPEED), 2026-12-26, at the lead's word. Main-t72c, main-t73 and main-t74 (runs 51928218500, 51958795321, 51981105459), ten games each, 391 lives, 301 of them ended by a death. Read by script from the consoles: the bag's points are said each time they change (F-25c4ej). No code was changed and nothing replayed. It follows from [main-t74's deaths](../deaths-left/README.md) and [F-25c4gh](../../F-25c4gh.md).

## In short

- **A bigger stock is not shown to help. Not being empty is.** Below ground, players who went down with nothing died 0.84 times an hour, with anything at all 0.43. With 24 points or more it was 0.68, no better than with a few.
- **The bag is empty two thirds of all player time.** 121 of the 301 lives after a death never held any food at all.
- **In the Nether the bag makes no difference that shows.** *Put right on 28 December: too strong. Over fifty later games the empty died 5.39 times an hour and the others 3.37, by chance 3 in 100 ([food-into-the-nether](../food-into-the-nether/README.md)).*
- **At most this is worth about 0.2 deaths an hour of the 2.5.** It does not reach the bar by itself.

## Going down: deaths by what was held

A trip below runs from under Y 50 till back at Y 58, a death or the end. Points as it went down.

| Points | Trips | Hours | Deaths | An hour |
|---|---|---|---|---|
| 0 | 613 | 76.1 | 64 | **0.84** |
| 1 to 11 | 168 | 37.5 | 13 | 0.35 |
| 12 to 23 | 141 | 36.4 | 16 | 0.44 |
| 24 to 39 | 36 | 10.0 | 5 | 0.50 |
| 40 or more | 14 | 1.8 | 3 | too few |

- **First lives:** 0.50 empty, 0.31 with some. **Later lives:** 1.06 and 0.69. So it is not only that later lives are poorer.
- Shuffled within each game and kind of life, a difference this large comes 3 times in 1,000.
- **Not shown to be the cause.** A player with nothing to eat mostly has no armour and no luck either.
- **What it could be worth:** had the empty trips gone at the others' rate, first and later lives apart, 23 of the 301 deaths would be missing, some 0.2 an hour.

**The Nether:** 4.7 an hour empty, 3.5 with some; shuffled, that comes 7 times in 10. With 24 points or more they lived longer, a median of 8 minutes against 4.4, and 20 of 24 died all the same. Four trips of over an hour each make up two thirds of those hours.

**The lead's own count, which reads the bag five minutes before** and takes all Overworld hours of later lives, not only those below: 0.77 deaths an hour with nothing, 0.49 with something. The table above goes by the bag as the player went down, however long ago that was.

## The players in question

The 20 of main-t74, and the lives of those who got away from a mob hurt and hungry and never ate again: 56 meetings, 24 lives besides the 20.

| | The 20 | The 24 |
|---|---|---|
| Most points held at once in that life, median | 3 | 3 |
| Never held any food in that life | 7 | 10 |
| Ever held 24 or more | 1 | 1 |
| Last went below with nothing | 11 | 18 |
| ... with 1 to 11; with 12 or more | 3; 1 | 1; 2 |
| ... never went below | 5 | 3 |
| Bag empty before the last hurt, median | 7.6 min | 11.4 min |
| ... for over five minutes | 11 | 18 |

- **The lead's guess, a few pieces eaten to heal and hurt again, holds for some.** Where the health is told, four meals in five were eaten at 16 health or less. But 17 of the 44 had nothing to eat in that life to begin with.
- **Corrected:** the page on the deaths, and F-25c4gh's message, said that only 7 of the 20 had gone more than five minutes with an empty bag. That was reckoned from the food floor's lines, which are silent for much of the time. By the bag itself it is 11.
- **Fishing would have reached none of them.** Open water within 32 blocks, as the errand's own line has it, in 5 of the 20 and 14 of the 24. A rod or its makings in none of the 20 and 2 of the 24, and never both.

## What the plan asks for today

`PortalRunPlanner.FOOD_FLOOR` is **three edible items**, before the Iron stage's work below and before the End trip's work and crossing. `FoodStock` stocks to 24 points while game is at hand and has 12 as its low mark. The floor gives nothing at night, below ground, in a pit, under 12 health, or once its one look is spent.

Where the hours with an empty bag went:

| | First lives, 76.8 h | Later lives, 166.1 h |
|---|---|---|
| The floor silent, in the Iron stage | 32.0 | 15.3 |
| The floor silent, in the End trip's Prepare or on to the portal | 4.3 | 29.6 |
| Not offered: night | 3.3 | 29.7 |
| Not offered: below ground | 8.5 | 23.9 |
| Not offered: hurt | 1.1 | 11.4 |
| On the errand hurt and out of food | 7.1 | 20.3 |
| In the Nether | 10.6 | 13.1 |
| Offered, but its look spent or no game in sight | 0.5 | 9.8 |
| The Wood and Stone stages, others | 9.4 | 13.0 |

**The floor had a step to give in 1.7 of these 243 hours.** "Silent" is no line of it within three seconds; why, in the next section.

After a death the first food comes after 8.5 minutes at the median, for those who get any.

## Why the floor is silent

By the code, the floor is asked in two places only:

- **On the way to the portal (`PortalRunPlanner`):** when the next step is mining iron or diamonds, or a life's first dig (F-25c4ea, F-25c4ej slice E). On purpose not before the cast or the stage's other steps: a fish at a cast's own water once kept a player in a loop there.
- **On the End trip (`StrongholdRunPlanner`):** in Prepare and on to the portal, always. But whatever the plan or the campaign puts before it has the turn: a mob, the night, water, hurt and out of food, arming, being stuck.

By the log, the silent hours with an empty bag in the Overworld, sorted by the step under way. "Known": a place within 48 blocks where that player had seen game and not found it bare since, as far as the log tells. "Day, well": by day, 12 health or more.

| | Silent | Game known within 48 | ... by day and well |
|---|---|---|---|
| Iron stage, first lives | 33.4 h | 3.4 | 1.5 |
| Iron stage, later lives | 16.4 | 2.7 | 1.0 |
| End trip, first lives | 8.3 | 1.2 | 0.1 |
| End trip, later lives | 47.1 | 10.9 | 1.5 |
| **All** | **105.2** | **18.2** | **4.1** |

(More than the 81 told first: there the hours hurt and out of food stood apart.)

| Largest causes | Silent | Known, by day, well | Put there by |
|---|---|---|---|
| Hurt and out of food (End trip 21.5, Iron 2.5) | 24.0 h | 0 | F-25c4ea: hurt, the errand has it |
| The night (13.2 and 4.4) | 17.6 | 0.1 | F-25c4ea: by day only |
| Casting its frame, flint (Iron) | 14.6 | 1.1 | F-25c4ea, after a corpus scene's loop |
| Stuck, moved elsewhere (8.0 and 3.2) | 11.2 | 0.7 | none on purpose |
| Mining iron, coal, fuel, smelting | 11.7 | 0.5 | none on purpose for coal and fuel |

**The one look (F-25c6k10, F-25c4ej) is not among them:** spent, the floor still says its line. Nor is F-25c6x: it is parked, nothing of it is built.

**So where the floor is silent there is seldom anything to be had:** in 4 of 105 hours was game known near by, the player well, and the sun up.

### Against the mark

The lead's, set before the count: 15 of the 301 deaths with such a moment in the ten minutes before going down (or before the death, where it never went down) and one rule is outlined; under 15 it rests.

| | All 301 | The 64 who died below, gone down with nothing | The 20 |
|---|---|---|---|
| Any such moment | **31** | 8 | 3 |
| ... and nothing in the bag as it went down | 22 | 8 | 3 |
| ... not while a mob, the night, water, arming or its own drops had the turn | **13** | 6 | 1 |
| ... and ten seconds of it or more | 7 | 4 | 1 |

**By its letter the mark is met, 31. By the order the lead gave with it, own drops, hurt, arming, then this, it is not: 13,** and 7 where there was time for more than a glance. A rule that comes after all those could have spoken in 13 deaths at most. **The lead's ruling, the same day: the order was part of the mark, so it rests.**

**What "known" leaves out:** a player sees more than the log says. Game in its sight that it neither walked to nor struck is not counted. So these are low figures, by how much is not known.

## What food costs

| Steps | Hours, thirty games | Points got on them |
|---|---|---|
| With game at hand | 7.6 | 8,734: three seconds a point |
| Looking for game, by the floor or at the crossing | 21.0 | 283 |
| Hurt and out of food | 27.1 | 2,149 |

Food is cheap where there are animals, and looking is dear. Points got after a look has found game count in the first row, so the second looks worse than it is.

## What this can't tell

- Ticks between two known ones are reckoned by lines.
- Trips are of very different length, and one of three hours counts as one.
- Whether game was to be had where they stood is not in the log.
- Health at a meal is the lowest told in the minute before; for half the meals none is told.
