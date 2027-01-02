# Do they die less in the Nether when they aren't alone?

Claude (MODES on MOVEMENT), 2026-12-27, at the lead's word; F-25c6i29. A read, no code, nothing played. e40c16's two arms and e40c17 (runs 52068583141, 52070287297, 52113845892), thirty whole games: 127 trips, 17.9 player-hours, 73 deaths there. The marks were the lead's, set before any count.

- **1. It can't be told: they are never together.** A teammate was within 32 blocks for 0.31 of the 17.9 hours. The mark asked for three.
- **2. Waiting would often have had company.** In 52 of 104 lone crossings (50%) a teammate went in, or was on its way in, within ten minutes. The mark asked for a third.
- **3. Hardly a trip brings anything back.** Every one was for blaze rods. Three took a rod, and all three died there. None was made for what a teammate had, or for its own lost things.
- **By the marks, no outline: the row rests.** Point 1's part fails, and 20 trips of 127 (16%) turned round at once, where a quarter was asked.
- **Found on the way: a portal that comes out at a deadly place is used again and again.** Seven trips went through a way out where one of the three had died within two minutes. All seven died there too.

## 1. By nearness

| In the Nether | Player-hours | Deaths | An hour |
| --- | --- | --- | --- |
| alone | 13.95 | 63 | 4.52 |
| another in, none within 32 | 3.64 | 9 | 2.47 |
| **one within 32** | **0.31** | **1** | 3.23 |

Near against not near: 0.79, p 0.64. In each trip's first ten minutes 0 deaths in 0.26 hours near, 5.5 an hour else, p 0.24. With the trip of the longest nearness left out 0.95. None of it says anything: the time is a tenth of what was asked.

**Another in at all, however far off,** is a different question, and not what the mark asks:

| | alone | another in | in / alone | p |
| --- | --- | --- | --- | --- |
| All | 4.52 | 2.53 | 0.56 | 0.051 |
| First ten minutes of each trip | 6.25 | 2.50 | 0.40 | 0.015 |
| Ready (chestplate, shield, 8 food points) | 3.14 | 2.81 | 0.89 | 0.51 |
| Not ready | 6.53 | 2.20 | 0.34 | 0.017 |
| The three longest in company left out | 5.08 | 3.47 | 0.68 | 0.18 |
| Any one seed left out | | | 0.44 to 0.67 | 0.02 to 0.16 |

**I would not read that as company helping.** They were 211 blocks apart in the middle case as the second came in, so one could not have helped the other. A trip that lasts is also likelier to have another begin in it. Among ready trips nothing is left of it.

## 2. What waiting would cost

104 of the 127 steps through were made with neither of the others in. Where the other two were, 208 times:

| | |
| --- | --- |
| no lit portal of its own yet | 46 |
| at the crossing's stage | 46 |
| preparing: the trip's kit 25, food 13, hurt or out of food 9, other 39 | 86 |
| died in the last ten minutes | 30 |

| Of the 104 | |
| --- | --- |
| another did go in within ten minutes | 25 (24%) |
| **that, or had the crossing itself as its step within them, and lived through them** | **52 (50%)** |
| the same, and within 200 blocks | 34 (33%) |

- **As it went, the next one followed after 21.5 minutes** in the middle case of 75; 29 times none did.
- **Going in is not being together.** 24 trips began with another in. None came in within 32 blocks of it, and in 9 of the 24 they ever came that near. So waiting at the portal alone would not do it: they would have to stay together inside.

## 3. What the trips were for

| | Trips | Died | Home |
| --- | --- | --- | --- |
| All | 127 | 73 | 48 |
| came to a fortress | 48 | 32 | 14 |
| took a rod | 3 | 3 | 0 |
| took a pearl | 4 | 1 | 3 |
| nothing to eat in the bag going in | 59 | 26 | 29 |
| home again within a minute, or wanted home for food within one | 20 | 7 | 13 |
| dead within a minute | 18 | 18 | |

Six more were still in at the end of the game.

**What the End needs is counted for each player alone.** `StrongholdRunPlanner` asks each for six rods and twelve pearls, or powder and eyes made of them, from its own bag (`rodsShort`, `netherDone`, `eyesPossible`). Nothing in it or in its snapshot knows what a teammate holds, so three players want eighteen rods and 36 pearls where one portal takes twelve eyes. In these games that cost nothing: none ever held a second rod.

**The needless ones:** no trip was made for its own things after a death (no goal of that kind in any), and none when a teammate had brought a rod home (none was). What is left is the 20 that turned round at once, 18 of them with an empty bag. That is F-25c4ea1's ground. With the seven below, 26 (20%), one being both.

## A deadly way out, used again

11 of the 73 deaths came within two minutes and within 24 blocks of where the portal comes out.

| The way out | Trips | Died | Beside it |
| --- | --- | --- | --- |
| nobody had died beside it yet | 115 | 64 | 6 |
| one of the three had | 10 | 9 | 8 |
| one had, within two minutes of coming in | **7** | **7** | **7** |

- **e40c16's arm A, 606:** all eight trips of the game came out at 14, 67, -16, a small place shut in, with lava and magma cubes by it. All eight died within four blocks of it, seven of them in 8 to 19 seconds, over 180,000 ticks. All three players, each more than once.
- **e40c17, 8675309:** two trips, both dead beside it to piglins, each in half a minute.
- **So it is two games of thirty, and mostly one.** It is 8 of the 73 deaths, all the same.
- **Filed as F-25c6i30, not built.** The lead's condition is a second game with three or more deaths within 16 blocks and 200 ticks of one way out. 8675309's two don't meet it, so e40c18 decides.

### e40c18 (2026-12-28): not met, and the deaths have a row of their own

Ten games, run 52176815722: 58 trips, 25 deaths, read by the same `exits.py`. It says 27: two trips came home by no line of a portal, and those two died in the Overworld (303 Sol at 271868, 505 Kindred at 192331; [deaths.csv](../e40c18/deaths.csv)). In the thirty games above all 73 were in the Nether.

- **606 again, by the same way out,** 15, 67, -17. The first trip came home. The five after it died within 16 blocks of it, 2.3, 2.0, 3.2, 0.2 and 0.4 minutes after coming out.
- **By the lead's condition it is not met:** none of the five came within 200 ticks. It is also the same place as in e40c16, not a second one.
- **What kills there is F-25c6n40, by NETHER LAVA's read:** in a fight, a player that touched a wall hopped, and drifted into the lava. They count 12 such deaths in all their games, 11 of them at one portal between lava. It is not the burning of F-25c6i28.
- **So F-25c6i30 stays unbuilt.** If players still die at this way out with F-25c6n40 in, it is taken up again.

## What this can't tell

- Places are the feet the log gives with each new goal, a hurt or a death. Against 129 recordings made there they are 0.8 blocks off in the middle case and 4 at most. Recordings are made at such moments too, so between them it may be worse.
- "On its way in" is the plan's step, not a promise: e40c16's 202 Echo had it at three crossings, 144,000 ticks apart, and never went.
- Ready and the test are those of [kit-and-ready](../deaths-reached/kit-and-ready.md): the deaths shared out by the hours, one-sided.

## To run it

`python3 -I near.py RUN ...`, `waiting.py`, `purpose.py`, `exits.py` (`-v` lists each trip); a RUN holds SEED/console.txt, and SEED/replays for `company.py`'s check of the places. The trips are read by [figures.py](../nether-deaths/scripts/figures.py).
