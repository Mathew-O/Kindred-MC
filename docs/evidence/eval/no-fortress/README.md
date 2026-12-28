# Why some games never see a fortress: e40c18, e40c19 and e40c20

Claude (CENSUS 2), 2026-12-28, at the lead's word; F-25c6v2, a child of [F-25c6v](../../F-25c6v.md). A read: no code, nothing played. Runs 52176815722, 52234822854 and 52268017819, thirty games. A trip here is one into the Nether by a player that knows no fortress yet, up to its first sight of one: 119 trips, one of them with no goal of its own there and left out. Each trip: [trips.csv](trips.csv).

**Diagnosis only:** where the fortresses lie comes from the seeds, by `locate` on an offline server ([truth.py](truth.py), [fortresses.json](fortresses.json)). Nothing of it may reach the players' code.

## Both marks are met

- **The nearest fortress lies farther off in the 11 games: 295 blocks from the first portal in the middle, against 166 in the 19 with a sighting, 1.8 times** (1.5 was asked). So the question is first how long and how far a search goes, not where.
- **Home for food cut the search short in 33 of the 49 trips, in all 11 games** (12 in 6 were asked). 21 came home by it, in 8 games; 12 died after being told. 21 of the 33 had gone in with nothing to eat.
- **The 11 didn't search less.** They searched 19,375 ticks a game in the middle; the other 19 needed 8,289 up to their first sighting.
- **Over 280 blocks off, no game of the thirty saw one:** 0 of 6. All six are seeds 20261030 and 707. Up to 280 it is 19 of 24.

## By the nearest fortress's distance

| Off the portal | Games that saw one | Trips | Sightings | Search ticks | Search ticks a sighting | Told home for food |
| --- | --- | --- | --- | --- | --- | --- |
| 200 or less | 13 of 15 | 45 | 26 | 224,627 | 8,640 | 13 |
| 201 to 280 | 6 of 9 | 40 | 8 | 297,843 | 37,230 | 24 |
| over 280 | 0 of 6 | 33 | 0 | 152,310 | none | 23 |

Games go by their first portal, trips by their own.

**How far a search gets.** A fortress was seen from 104 blocks off in the middle, so at 295 a player has to get some 190 out, the right way; at 476 some 370.

| Search ticks in the trip | Trips that searched so long | Got out by then, middle |
| --- | --- | --- |
| 1,200 | 81 | 59 |
| 2,400 | 67 | 105 |
| 4,800 | 41 | 164 |
| 9,600 | 25 | 223 |
| 19,200 | 5 | 307 |

- **The told trips had searched 2,192 ticks in the middle when they were told:** about 100 blocks out. 190 out takes 5,000 to 10,000, and 370 more than any of these trips shows.
- **It is slow because it is dug.** "Make a way" and "Cut through" are 75% of the 11 games' search ticks and 83% of the others'; "Explore", the plain walk, is 6% and 9%.

## The two sets side by side

| | No sighting | A sighting |
| --- | --- | --- |
| Games; trips | 11; 49 | 19; 69 |
| Nearest fortress from the first portal, middle | 295 | 166 |
| Ticks a trip; of them searching (middles) | 4,126; 2,402 | 4,678; 3,441 |
| Search ticks a game, up to the first sighting | 19,375 | 8,289 |
| Got out from the portal, middle | 86 | 142 |
| The nearest it came to that fortress, middle | 286 | 138 |
| Trips that got 24 blocks out | 39 | 58 |
| of them within 45 degrees of the fortress's way | 3 (8%) | 17 (29%) |
| of them over 90 degrees off it | 28 (72%) | 27 (47%) |
| Ticks headed its way | 17% | 25% |

By chance 25% go within 45 degrees and 50% over 90. The two sets are parted by whether they found one, so the second must do better than the first here. All together 20 of 97 went within 45 degrees, 21%: **the search goes no better than blind, as it should while nothing has been seen.**

## What ended the 49

| First cause | Trips | Games | How they ended |
| --- | --- | --- | --- |
| **told home for food** | **33** | **11** | 21 home, 12 died |
| killed by a mob, not told | 7 | 5 | died |
| lava, not told | 5 | 3 | died |
| burned, not told | 2 | 1 | died |
| home for its own clock | 1 | 1 | home |
| the game's end | 1 | 1 | |

The 14 that died untold are in 8 games. Of all 26 deaths 14 were in lava or fire, in 5 games.

**Food going in, all 118 trips:**

| Food points | Trips | Told home for food | Saw one | Search ticks, middle |
| --- | --- | --- | --- | --- |
| none | 47 | 36 | 5 | 2,342 |
| 1 to 11 | 21 | 12 | 3 | 2,499 |
| 12 to 23 | 26 | 10 | 12 | 4,404 |
| 24 or more | 24 | 2 | 14 | 5,114 |

Who carries more is better off in other ways too, and lies nearer (180 off in the middle against 271 for the empty ones), so this doesn't show food as the cause.

## The 11 games

| Game | Off | Trips | Search ticks | Told for food | Went in empty | Died | Got out, most | Came nearest |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| e40c18 20261030 | 295 | 6 | 20,472 | 4 | 4 | 1 | 257 | 281 |
| e40c18 31102026 | 178 | 1 | 4,071 | 1 | 0 | 0 | 109 | 136 |
| e40c18 606 | 186 | 6 | 19,375 | 3 | 2 | 5 | 4 | 186 |
| e40c18 707 | 462 | 6 | 24,501 | 4 | 5 | 2 | 404 | 435 |
| e40c18 8675309 | 261 | 3 | 8,115 | 1 | 2 | 3 | 100 | 219 |
| e40c19 20261030 | 337 | 1 | 823 | 1 | 1 | 0 | 46 | 318 |
| e40c19 707 | 476 | 3 | 32,171 | 2 | 1 | 3 | 407 | 423 |
| e40c19 8675309 | 271 | 2 | 5,942 | 2 | 2 | 1 | 203 | 119 |
| e40c20 20261030 | 313 | 9 | 39,486 | 8 | 4 | 3 | 454 | 141 |
| e40c20 404 | 269 | 4 | 7,828 | 3 | 3 | 3 | 286 | 174 |
| e40c20 707 | 478 | 8 | 34,857 | 4 | 2 | 5 | 334 | 459 |

- **707:** the fortress lies west-north-west; of the 16 trips that got 24 blocks out none went within 90 degrees of it. Five got 300 or more out, the wrong way.
- **20261030:** it lies north-east; 9 of the 14 trips that got 24 blocks out went more than 135 degrees off it. One of them came near, to 141 (e40c20 Kindred), and died in lava.
- **e40c18's 606 is a thing apart:** none of the six trips got more than 4 blocks from the portal, with "no way on" over and over, 14,447 ticks of it in one trip. In e40c19 and e40c20 players got out from the same spot.

## Looked for and not found

- **Going the same way again.** What a crossing has seen is forgotten at the next (`coverage.clear()` on arrival). But of 14 pairs of trips by one player from one portal 4 went within 45 degrees of each other, about what chance gives; by two players 13 of 33. No cause at the mark.
- **Passing one unseen.** One of the 49 came within 128 blocks of the nearest fortress and didn't see it.

## F-25c6v's own live metric

Nether entry to the first fortress seen:

- **Games:** 19 of 30, 11.1 minutes on the game's clock in the middle. e40c18 5 of 10 (1.6 to 30.6 minutes), e40c19 7 of 10 (0.2 to 44.3), e40c20 7 of 10 (0.3 to 68.3).
- **Players:** 34 of the 75 that went in, 28 of them on their first trip; 3.9 minutes in the Nether in the middle. The 41 that never saw one had 7.9.
- **Its baseline,** e40c11: 2 of 5 players, in 2 of 4 games, both within a minute, the other three dead before 4 minutes. e40c10's two long searches, 12 and 58 minutes, found none. The builds differ in much else, so this isn't its effect alone.

## Outline, for the lead (no code)

1. **Food: no row of its own.** It is F-25c4ea9's cause, and this gives that row a second reason: besides the known fortress not reached, the unknown one not found. Its mark from here for e40c21: told home for food while knowing no fortress, 60 trips in thirty games, 20 in ten.
2. **Food alone won't do it on the two far seeds.** Their way out takes longer than most trips have, fed or not.
3. **The lever there is the pace:** three quarters or more of the search is digging and making a way. A read worth having next is what those ticks are: how much of it had open ground beside it that the search could see.
4. **Not proposed:** a change to where it heads. Nothing it has seen tells it better.

**The baseline for e40c21:** games with a sighting 6.3 of ten; up to 280 off 19 of 24, over it 0 of 6; told home for food 20 trips in ten games.

## What this can't tell

- Six of the 11 are two seeds. "Farther off" rests on them: the other five lie 178 to 271 off, inside the range of games that saw one.
- A distance is to the nearest piece of the fortress on level ground, not the way there. What lies between isn't known here.
- A searching tick is one with the search as its goal; a goal stands until the next.
- A place is a goal's or a hurt's, so between two of them a player may have been farther out or nearer.
- Two ways home had no line in the log and show only by the place; the trips are ended there.
- The nearest fortress isn't always the one that was seen.

## To run it

`JSON=ROWS.json python3 -I search.py RUN ... --json [--csv OUT] [-v]`, then `python3 -I figures.py ROWS.json`. RUN holds SEED/console.txt. `python3 -I truth.py SERVER_JAR WORKDIR OUT.json SEED ...` starts the offline server; fortresses.json is its output, cut to those within 864 blocks and to level ground.
