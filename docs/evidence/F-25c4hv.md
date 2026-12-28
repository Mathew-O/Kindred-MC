# F-25c4hv: hungry on top and no food found

Date: 2026-12-28
Agent / branch: Claude (COMMS), claude/f25c4hv-hungry-on-top-1228, at the lead's word; from the causes nobody has in e40c18's rows (#1177)
Read: e40c18's fourteen windows, and all looks for animals and all fishings of e40c17 and e40c18, twenty full games. No code, nothing played
Status: **read. Two causes, each over the lead's mark; an outline for each, with the lead**

## What decides it

The mark: one cause behind 15 of the 45 minutes, in two games or more.

| | Minutes of e40c18's 45 | Games | In e40c17 too |
|---|---|---|---|
| **Fishing: it catches fish, and the watchdog doesn't count food as a gain** | 18 of 21 | 3 | 2 windows, 2 games |
| **Animals: it looks over the same ground again and again** | 21 of 24 | 2 | 46 minutes in 5 games, stuck or not |

It is a habit in both, not two players.

## 1. Fishing: the fish are there

| Window | Cod and salmon landed, at tick | Then |
|---|---|---|
| 202 Echo 46,900 (two spells), Y 20 | 839, 1,454; 6,762 | moved off by the watchdog, twice |
| 202 Echo 75,240, Y -20 | none: a pufferfish, a bone | moved off |
| 202 Echo 88,880 | 120, 412, 2,069, 2,756, 3,487 | moved off |
| 202 Echo 95,980 | 184, 1,592, 2,557, 3,497 | moved off |
| 606 Kindred 278,160 | 513, 1,327, 2,170, 2,865, 3,596 | moved off, fishing again after some 900 |
| 707 Kindred 195,380 | 938, 1,413, 1,917, 2,333, 2,921 | moved off |
| e40c17: 202 Echo 276,880 | 18, 1,602, 2,565 | moved off |
| e40c17: 20261030 Echo 225,820 | 725, 1,408, 2,763, 3,422 | moved off |

- **A catch isn't a gain.** The watchdog's list has tools, blocks, ores and buckets, no food (`gainedSomething`). So a player that lands a fish every 700 ticks is "stuck" after 3,600, **and is then walked off its water, in all nine of these spells.**
- **A bite comes at the game's own pace.** On top 688 ticks of fishing a fish (209 fishings, 114 fish). Raw, each fish is two points of food.
- **In a cave it takes twice as long,** 1,441 ticks a fish (38 fishings, 13 fish, 3 games): where the hook has no open sky over it, the wait counts down only every second tick on average. The two cave windows are 202 Echo's. At the second it was full (19 of 20), fishing for the Nether trip's stock, and a zombie and a creeper it could not get at broke off three of its casts.
- **A cast that lands wrong is small:** three in a row at 46,900, 532 ticks. Nothing was cast under a roof on top.
- **A window of e40c17 that looked like fishing isn't:** 505 Echo's two are "Pick up food" with a full pack, F-25c4bi2; 404 Echo's is a climb under water.

## 2. Animals: the same ground

| Window | Ground it was on, blocks | Chunks, of them stood in in the 12,000 ticks before | Walked | Saw an animal | Next ate |
|---|---|---|---|---|---|
| 20261030 Echo 149,520 | 10 by 69 | 7, 6 | 323 | no | |
| 154,920 | 20 by 3 | 2, 2 | 336 | no | |
| 160,720 | 3 by 56 | 3, 3 | 474 | no | |
| 166,680 | 25 by 7 | 2, 2 | 183 | no | |
| 172,920 | 23 by 72 | 6, 5 | 248 | no | |
| 190,120 | 5 by 49 | 4, 4 | 438 | no | **at 247,724** |
| 8675309 Kindred 175,420 | 10 by 14 | 2, 1 | 368 | no | 17,954 later |
| 31102026 Sol 97,760 | 13 by 14 | 3, 1 | 125 | no, on its way back to a rabbit's place 150 off, two thirds of the window | |

- **20261030 Echo ate its last chicken at 145,697, on this strip, and looked for the next one there for some 50,000 ticks.** Its food went from 12 to 0; it ate again after 102,000 ticks: rotten flesh.
- **There were animals:** between 162,900 and 170,100 its teammates took pork, beef and mutton 179 to 378 blocks from it. It had no rod, and picked up its first string at 243,449.
- **Why it stays:** a look goes 28 blocks along its heading and turns when that way ends on open water, is refused, or stalls twice (`explore`). It keeps nothing of the ground it has looked over. After four turns it is where it began.

**All looks of twenty games, minute by minute** ([ground.py](f25c4hv/ground.py)): minutes in which half the steps or more look for animals.

| Chunks it stood in, new to it for 12,000 ticks | Minutes | Struck an animal in it or in the next | In official stuck windows |
|---|---|---|---|
| **None** | **101** | **2, 2 %** | 32 |
| One | 63 | 4, 6 % | 3 |
| Two or more | 323 | **54, 17 %** | 2 |

- **101 minutes, five a game,** in 13 of the 20 games: 46 in e40c17, 55 in e40c18, 24 of these Echo's.
- **32 of the 37 stuck minutes** with such looks are on old ground.
- **The table shows no cause and effect by itself:** a player that can get away also finds new ground. 707 Sol and 8675309 Kindred of e40c17 turned on one spot a hundred times and more, unable to leave it.

## Outline A, for the animals: a look goes to new ground

- **Which way:** of the four, one whose ground ahead it has not stood in for 12,000 ticks goes first. As a branch mine lays its legs already (F-25c4dq).
- **None new:** it doesn't turn at 28 blocks but goes on over the old ground along the way it began, until it is on new ground, 128 blocks at most. Then as above.
- **As before:** open water, a refused way, the reach round its home, an animal in sight, night, and what it knows of herds and water, all come first.
- **Case:** 20261030 Echo's moment nearest 149,520, if kept, else STAGED: a strip of old ground 70 long, new ground past its end. On new ground within 2,400 ticks: main in none or few of 10, the change 40 of 40. **Guards:** an island with no new ground, no walk into the water; a cow in sight on old ground is hunted.
- **Mark, first ten full games with it:** looks with no new ground at most 2 minutes a game, done; 4 or more, back (4.6 and 5.5 now). Beside it, told: animals struck per minute of looks, 12 in 100 now.
- **To be watched:** deaths on the errand. Farther off it meets more mobs. By F-25c4ey the chance of dying does not climb with time or distance.

## Outline B, for the fishing: food got is a gain

- **When:** while it looks for food, hungry or stocking for the trip: its food bar and the food it carries, added up, are two or more above what they were when the clock last began.
- **What:** the watchdog's clock starts again. A fish eaten counts once, for the bar rises as the bag falls.
- **What it would have done here, reckoned:** five of the seven spells of e40c18 not begun, 15 minutes, and both of e40c17's. Not 202 Echo's second at 46,900 (its fish came at 3,162 of 3,600) nor 75,240.
- **It makes the official figure smaller by counting, not by playing.** What the player gets is that it isn't walked off its water. So its mark is not in stuck minutes: **walked off water where it landed a fish in the 2,400 ticks before: 8 of 9 spells now, none or one in ten games with it.** And the card says how many minutes the count took out.

## Which first

**A.** It is five minutes a game, most of them not in the official figure, and a player that starves for a third of its game. B is small and sure, but changes a measure all cards are read by, so that is the lead's to weigh.

## Against F-25c4ha and #1168

- **F-25c4ha** (nobody was fed where neither game nor water was in sight): the same from the other side. Here nobody is fed where it has looked already.
- **#1168's rod** helps only a player with string. Echo here had water 7 blocks off and none.

## What this can't tell

- Ticks are reckoned between console lines, to some tens. A fish is told by what was picked up within 60 ticks of the reel.
- "Struck an animal" is the hunt's own blow, not a meal.
- Whether new ground would have fed Echo: 179 blocks lay between it and the nearest beast a teammate took.
