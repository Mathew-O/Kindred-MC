# e40c19's Overworld deaths beside e40c18's (a read, 2026-12-28)

Claude (FACTIONS A), at the lead's word. No code.

**Data:**
- e40c19: ten games on main `3ffc8587d` (run 52234822854); consoles on `claude/corpus-data-e40c19-1228` at `2df3da7ed`; deaths from RUNNER 2's `deaths.csv` in #1213, copied here as [e40c19-deaths.csv](e40c19-overworld/e40c19-deaths.csv).
- e40c18: run 52176815722; deaths from [the e40c18 read](e40c18-overworld.md)'s `both.csv`, its e40c18 rows copied here as [e40c18-deaths.csv](e40c19-overworld/e40c18-deaths.csv).

Every count below is one of the scripts in [e40c19-overworld/](e40c19-overworld/), run over the two batches' consoles.

## 1. Which kind fell, and why

| Overworld deaths ([shapes.py](e40c19-overworld/shapes.py)) | e40c18 | e40c19 |
| --- | --- | --- |
| all | 55 of 80 | 36 of 61 |
| already under 10 health, nothing to eat, too hungry to heal | 26 | 19 |
| zombies or spiders, not so hurt | 9 | 4 |
| a skeleton's arrows, not so hurt | 8 | 5 |
| a creeper | 4 | 2 |
| a pillager | 3 | 0 |
| a fall | 2 | 1 |
| a wall or lava | 1 | 2 |
| reached by a row (F-25c4gg, F-25c6k35) | 2 | 3 |

RUNNER 2 counts the hungry ones 27 and 19; the one apart is e40c18's F-25c4gg-reached death, counted here as reached.

**Not fewer hours near a mob** ([expo.py](e40c19-overworld/expo.py), the Overworld by the portal and death lines):

| | e40c18 | e40c19 |
| --- | --- | --- |
| player-hours in the Overworld | 113.2 | 109.7 |
| fights begun there | 856 (7.6 an hour) | 1,134 (10.3 an hour) |
| of them begun with 2 or more mobs within 8 | 111 | 184 |
| begun under 10 health (nearly all also under 18 food) | 104 | 74 |
| begun at food 6 or less | 134 | 38 |

The hours are the same and the fights a third more. So the fall is not fewer hours near a mob.

**Split by the hours** (one-sided, Poisson):
- all Overworld deaths: 55 against 36, p 0.041;
- the hungry ones: 26 against 19, p 0.22;
- the rest: 29 against 17, p 0.064.

**By its lines, no one rule shows for it:**
- **The rest.** A fight costs about the same: 1.23 health lost from its start to its end in e40c18, 1.08 in e40c19. Fights losing 6 or more fell from 4.6% to 4.1% ([fights2.py](e40c19-overworld/fights2.py)).
  - The new line seen most in Overworld fights is F-25c6i33's strike at arm's reach, in 143 of the 1,134.
  - Those 143 lost 0.93 a fight, and 3 of them (2.1%) lost 6 or more, against 43 of 990 (4.3%) without it.
  - It is too few to carry 12 deaths.
- **The hungry ones.** Fewer fights were begun weak and unfed: 103 against 68 under 10 health and under 18 food. Deaths per such fight are no different: 26 of 103 against 19 of 68.
  - "hurt and out of food" lines halved: 21,180 against 10,765.
  - Meals rose from 969 to 1,121, and smelts from 1,242 to 1,452.
  - The new rows' food lines came: F-25c4ea2 "has its meat cooked" 43 times, F-25c4ho "eats in its wait" 18 times.
  - They don't follow the fall game by game. 8675309 halved its "hurt and out of food" lines with no F-25c4ea2 cook, and 404's lines rose with 5 cooks.
- **Told, not proposed.** The hungry fall is the build's, through fewer weak-and-unfed fights, and not pinned to one row. The rest's fall is under p 0.1, with no line to carry it.

## 2. The 19 hungry ones: F-25c4gc rule a and F-25c4gh

By the `planned` column of RUNNER 2's `reach.py`:

| | e40c18 | e40c19 |
| --- | --- | --- |
| hungry | 26 | 19 |
| F-25c4gc rule a | 6 | 7 |
| F-25c4gh | 12 | 9 |
| either | 13 | 10 |
| both | 5 | 6 |
| F-25c6p11 alone | 2 | 1 |
| none | 11 | 8 |

So the two rows reach about half the hungry deaths in both batches, as the lead said.

## 3. What is left with nobody's row

**20 of e40c19's 36 have no row reaching or planned (e40c18: 37 of 55).**

**Skeletons first: 15 here.**
- 9 were hungry; 7 of those are reached by F-25c4gc, F-25c4gh or F-25c6p11.
- 2 not hurt are reached by F-25c6p11.
- 1 more is reached by F-25c4gg (20261030 Kindred).
- That leaves 5 with no row:
  - 2 hungry: 31102026 Sol and Echo;
  - 3 not hurt, no two of one sort: eating at the water's edge (20261030 Echo), running from a creeper in water (404 Kindred), going up for logs before daylight (707 Echo).
- No four of one sort.

**One sort reaches the bar: the way out of the water cancelled for a fight, again and again, then death** ([water.py](e40c19-overworld/water.py)).
- **What happens:** the player is on "Get out of the water: to dry ground". The walk is cancelled with "A hostile mob is attacking; fight back first" three times or more. It backs off from, runs from or fights mobs in or at the water, and is killed there.

| | e40c18 | e40c19 |
| --- | --- | --- |
| such deaths | 4 | 5 |
| with no row | 4 | 4 |
| grounds (one player's deaths at one water counted once) | 4 | 3 |

- **The deaths:**
  - e40c18: 31102026 Sol (23 cancels; shot by a pillager), 404 Echo (12; skeleton, at 20 health), 505 Sol (3; zombie), 505 Echo (4; a fall escaping a skeleton).
  - e40c19: 20261030 Echo (7; zombie), 404 Kindred three times in 12,000 ticks (5, 11 and 19 cancels; spider, skeleton, skeleton; the last is reached by F-25c4gh), 707 Kindred (9; zombie).
  - The cancels counted are in the last life only; most never got out between them (0 to 2 walks out completed).
- **Over the bar:** 8 with no row over both batches, on 7 grounds; 4 with no row in e40c19 alone, on 3 grounds.
- **Its own sight:** the cancel line is the player's own, and the mobs are ones it fights.
- **It is a named limit of a done row:** F-25c4cg (done 2026-11-08) keeps the walk out going while in deep water or wading two deep, and says "in shallow water the fight still comes first". Nothing in hand reaches it:
  - F-25c4af, open, is about air;
  - F-25c4em is one stuck cell;
  - F-25c4gi rests: a way up blocked, under water.
- **Example, e40c19's 404 Kindred, tick 110324.** At 20 health and 20 food, at night, in the spawn's water:
  - "Get out of the water" was cancelled for a fight ten times or more;
  - it backed off from a zombie and ran from a creeper;
  - it bobbed up "still getting out" and was shot by a skeleton, never having reached dry ground.
- **Filed as [F-25c4hy](../F-25c4hy.md) at the lead's word; its first look rests with its table.** What was offered here: Neither batch says whether a rule would save these, so this is a sort, not yet a course. A first look would be:
  - whether the mob cancelling the walk was in reach;
  - whether dry ground was within a few blocks at the first cancel;
  - and what the player did between cancels.

**Fleeing a creeper and killed by another mob** comes close: 5 in e40c19 (4 skeletons), 1 in e40c18. But 2 are reached by F-25c4gc and F-25c4gh, and 2 of the remaining 3 are also water deaths above (404 Kindred, 707 Kindred). Under the bar on its own.

## How to run it again

From this folder, with `<run>/<seed>/console.txt` for each batch:

```
python3 shapes.py
python3 expo.py <e40c18 run> <e40c19 run>
python3 fights2.py <e40c18 run> <e40c19 run>
python3 water.py <e40c18 run> <e40c19 run>
python3 last.py <run> <seed> <player> <tick> <lines>
```
