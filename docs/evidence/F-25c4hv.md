# F-25c4hv: hungry on top and no food found

Date: 2026-12-28
Agent / branch: Claude (COMMS), the read claude/f25c4hv-hungry-on-top-1228, the build claude/f25c4hv-new-ground-1228 on main with train 87, at the lead's word; from the causes nobody has in e40c18's rows (#1177)
Read: e40c18's fourteen windows, and all looks for animals and all fishings of e40c17 and e40c18, twenty full games. No code, nothing played
Status: **built and counted, every bar met; its classes clean; its gate passed and read** (28 December, last section). Open: CI, ten whole games. B is not built in that form; what is left of it is F-25c4hw, which rests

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

## What turned them: the 101 minutes on old ground (the lead's question)

The ground was made from each of the nine seeds by a plain server of the pinned game, 416 blocks round the origin, and read offline, for diagnosis only ([gen.sh](f25c4hv/gen.sh), [terrain.py](f25c4hv/terrain.py), [why.py](f25c4hv/why.py)). New ground: dry, more than 32 blocks from every line the player had walked in 12,000 ticks, 64 columns of it at least, by a way of at most 128 steps over the surface, one up, three down, no water.

| | Minutes | In stuck windows | Players | What turned its looks, times |
|---|---|---|---|---|
| **New ground to be walked to, 1,000 columns or more of it inside the reach from home** | 46 | 3 | 19, 707 Echo of e40c17 the most with 9 | else 94, a walk refused 34, reach 13, water 10 |
| **New ground to be walked to, but nearly all past the reach** | 26 | 11 | 3: 20261030 Echo 20, 8675309 Echo 5, 707 Echo 1 | water 76, **reach 30**, else 3 |
| Below ground, in a hole or a cave | 16 | 12 | 6 | else 241, water 105, a walk refused 23, reach 5 |
| Shut in by cliffs and water | 13 | 6 | 6 | else 18, a walk refused 11, water 6, reach 2 |

**1. In 72 of 101 minutes there was dry new ground within 128 blocks by a way it could walk: the mark for A is met.** Water shut it in for 13 at the most, so crossing water is not the cure.

**2. But for 20261030 Echo it is the reach from home, not the ground.** Its strip is no island. East, north and north-west is water; **in the south it joins dry land,** 34 blocks wide and more from Z 184 on, to the west and the south. Its home is at 5, 7, and a look may not lead more than 192 from there (`EXPLORE_RADIUS`): from Z 170 on, 28 further south is past it. So it turned at the neck, each time.
- As outlined at first, A keeps to that reach and does nothing for these 26 minutes.
- **The look of the food floor has this right already** (F-25c4ej, slice E): its reach is 160 round where the look began. The errand's look, hurt and out of food, still goes by home.

**3. In 19 of the 46 minutes nothing turned:** one way on, not yet at new ground, or a climb and its way back by turns. There A changes nothing.

**4. "Else"** is a place set aside after a walk to it was refused, or a top it doesn't see. The console doesn't say which. 27 minutes, mostly on heights: 20261030 Sol at Y 118 to 122, 8675309 Sol at 114.

**What this can't tell:** the ground is as the seed makes it, without what players dug or built. A tree's trunk counts as a wall. Water by the seed is not always water the player had seen.

## Outline A, for the animals: a look goes to new ground

- **Which way:** of the four, one whose ground ahead it has not stood in for 12,000 ticks goes first. As a branch mine lays its legs already (F-25c4dq).
- **None new:** it doesn't turn at 28 blocks but goes on over the old ground along the way it began, until it is on new ground, 128 blocks at most. Then as above.
- **The reach** of a look on the errand, hurt and out of food, is 160 round where the look began, as the food floor's look has it, and no longer 192 round home (changed after the lead's question).
- **As before:** open water, a refused way, an animal in sight, night, and what it knows of herds and water, all come first.
- **Case:** 20261030 Echo's moment nearest 149,520, if kept, else STAGED: a strip of old ground 70 long, new ground past its end. On new ground within 2,400 ticks: main in none or few of 10, the change 40 of 40. **Guards:** an island with no new ground, no walk into the water; a cow in sight on old ground is hunted.
- **Mark, first ten full games with it:** looks with no new ground at most 2 minutes a game, done; 4 or more, back (4.6 and 5.5 now). Beside it, told: animals struck per minute of looks, 12 in 100 now.
- **To be watched:** deaths on the errand. Farther off it meets more mobs. By F-25c4ey the chance of dying does not climb with time or distance.

## Outline B, for the fishing: food got is a gain

- **When:** while it looks for food, hungry or stocking for the trip: its food bar and the food it carries, added up, are two or more above what they were when the clock last began.
- **What:** the watchdog's clock starts again. A fish eaten counts once, for the bar rises as the bag falls.
- **What it would have done here, reckoned:** five of the seven spells of e40c18 not begun, 15 minutes, and both of e40c17's. Not 202 Echo's second at 46,900 (its fish came at 3,162 of 3,600) nor 75,240.
- **It makes the official figure smaller by counting, not by playing.** What the player gets is that it isn't walked off its water. So its mark is not in stuck minutes: **walked off water where it landed a fish in the 2,400 ticks before: 8 of 9 spells now, none or one in ten games with it.** And the card says how many minutes the count took out.

**By the lead's word (28 December) not built:** it would take 15 minutes out of the figure with the player doing nothing differently, and what counts as stuck is the owner's.

## F-25c4hw: walked off its water while it catches

The lead's form: where it landed a fish in the last 2,400 ticks and is still short of food, the move isn't begun; the spell is counted as now. **What the walk-off costs, first** ([walkoff.py](f25c4hv/walkoff.py)), ticks from the move until it fished again or ate, the nine spells in order: 732, 809, 113, 2,013, 368, 497, 2,314, 183, 569. **The median is 569, and nobody died in it.** The mark was over 2,400, or a death. **It rests.**

## What A would do, as it is now

By the table: 53 of the 101 minutes had new ground to go to and a look that turned, 27 inside the reach and 26 past it. The other 48 had none, or nothing turned them.

## Against F-25c4ha and #1168

- **F-25c4ha** (nobody was fed where neither game nor water was in sight): the same from the other side. Here nobody is fed where it has looked already.
- **#1168's rod** helps only a player with string. Echo here had water 7 blocks off and none.

## What this can't tell

- Ticks are reckoned between console lines, to some tens. A fish is told by what was picked up within 60 ticks of the reel.
- "Struck an animal" is the hunt's own blow, not a meal.
- Whether new ground would have fed Echo: 179 blocks lay between it and the nearest beast a teammate took.

## What is built, and its criteria (28 December, before the fixture and the code)

**The lead's word,** in place of outline A above:
1. **The ring.** The errand's look for animals, hurt and out of food, reckons its reach from where the look began, 160 round (`LookRing`), as the food floor's does. Nothing else that uses `explore` changes, neither logs nor water.
2. **New ground first, for animals only.** Of the ways open to it, one whose ground ahead it has not stood on for 12,000 ticks goes first. While the way it is on still leads to new ground, it keeps to it. With none new: as before.
3. **Dropped:** going on for 128 blocks over old ground. `explore` keeps its heading already.
4. **New ground a walk could not reach counts as stood on** (the lead's, on reading the code): else the way to it would go first again and again. Counted so is the ground 56 along the refused way and 24 to each side, not the walk's end alone. Only where the walk itself found no way, "No walkable route" or "Route to … is blocked" (the lead's): cut short by a mob, a fall, no weapon in hand or its death, 44 of the 152 walks that did not complete in e40c18, it says nothing of the ground (`StoodGround.noWay`, by unit test).
5. **A line once a look:** which way, and whether the ring or the new ground decided it.

**Cases,** STAGED (`NativeNewGroundLookGameTests`), at 6 health and food 10 with a stone sword, by day. Judged by what the player gets, the cow struck, and not by the way it went.

| Case | What is laid | Passes | Bar |
|---|---|---|---|
| **NECK** | a strip 13 wide and 50 long, water on three sides, its south end open to a meadow, a cow there 74 from the start; home 150 behind the start, 185 from the neck; the strip stood on already | the cow struck within 1,200 ticks | main red in 14 of 20 or more; 40 of 40 |
| **NEW** | a field 109 across, stood on already but for its west, a cow there 54 off; its look on its way south | the cow struck within 500 ticks (800 at first; in a first uncounted play without the change it came to the cow round the edge of the field at 647) | the same |
| ISLAND, a guard | an island 61 across, all of it stood on, water round it | 1,200 ticks alive and never in the water | 40 of 40; main 18 of 20 |
| SEEN, a guard | NEW, and a cow in sight 14 off on the old side | that cow struck within 400 ticks | 40 of 40; main 18 of 20 |
| LOGS, a guard | NECK, the player well and fed with nothing in its bag | 1,200 ticks no farther than 195 from home, and a look for logs given | 40 of 40; main 18 of 20 |
| BARRED, a guard (the lead's, added before the count) | NEW's field, a wall of bedrock four high right across it; new ground only behind the wall, its look on its way there; a cow on old ground out of its sight, that main finds by its turning | that cow struck within 2,000 ticks: main's slowest of eleven uncounted plays took 1,341 | main 20 of 20; 40 of 40 |

- **Told, no bar: Echo's kept moments.** There are ten between 101,860 and 256,717, none nearer than 153,280. Each is a box 33 by 33: it ends before the neck, so whether Echo gets out can't be judged on it. Not played.
- The classes in which its lines come, and a gate, as the lead orders them.

**The mark, set before the count, first ten full games:** minutes of looks with no new ground, by `ground.py`: 3.0 a game or fewer, done; 4.5 or more, back (4.6 and 5.5 now; 2.4 of them it can't reach). **Told beside it:** animals struck per minute of looks (12 in 100 now), and by name each death on such a look more than 192 from home; three of these go to the lead.

### Trials before the count: what BARRED showed

| | Plays | The cow struck at |
|---|---|---|
| Main's way | 11 | 250 to 1,341, the middle one 683 |
| New ground first, nothing done about a refused walk | 4 | 1,074 to 2,256 |
| The refused walk's end counted as stood on, one line | 7 | 251 to 2,629, one not in 3,000 |
| **The ground behind it counted, 56 along and 24 to each side** | 8 | **253 to 1,243** |

- **The lead's fear was right:** it went back to the wall time after time, 27 to 54 looks where main took 3 to 14.
- **One line was not enough.** The end alone covers 16 blocks round it; a few steps to the side the ground behind the same wall was new again.
- The last row is on the staging as it is counted: at first the ground past the field's own edges was new too, so the player went to try those walls as well (250 to 2,020 in seven plays). New ground is behind the one wall alone, as the lead has it.
- **How the walks to the wall ended:** every refused walk in BARRED's trial plays, 162 in all, by "No walkable route". None was cut short.
- A count begun on `614b5a182` was stopped before its first round had ended, for the condition above. It counts for nothing.

## The count (28 December), on `dd2d4fb35`

From zero, two worktrees side by side, one play of each case a server, none in the Nether. Without it: main `ab824b7d4` with this fixture only. STAGED.

| Case | Without it, 20 | With it, 40 | With it: ticks, least, middle, most |
|---|---|---|---|
| **NECK** | **0 of 20** in 1,200 | **40 of 40** | 231, 234, 235 |
| **NEW** | **0 of 20** in 500 | **40 of 40** | 221, 224, 225 |
| ISLAND | 20 of 20 | **40 of 40** | never in the water in 1,200 |
| SEEN | 20 of 20 (44 to 50) | **40 of 40** | 45, 46, 49 |
| LOGS | 20 of 20 | **40 of 40** | within the reach in 1,200 |
| BARRED, limit 2,000 | 20 of 20 (247, 685, 1,180) | **40 of 40** | 251, 689, 1,340 |

Every refused walk to BARRED's wall, 103 in the count, ended by "No walkable route".

**What the count can't show:** the ground is flat and laid by the fixture, no mob is about, and the old ground is told to the player, not walked.

**The classes** ([the list](f25c4hv/classes.txt)): 31, 218 cases, those in whose CI logs (#1154's green run 52196468734) a player explores for animals. Once: **218 of 218,** in two halves side by side, 576 and 586 seconds. The same classes once on main `ab824b7d4`: 218 of 218, 647 and 648 seconds. Batch by batch, by the clock, none of the 179 is more than 4 seconds slower with the change; in all 1,087 seconds against 1,135. The new line came 203 times in them: no new ground open to it 120, new ground there 58, turned to it 25.

## The gate (28 December)

**Paired gate [52214213699](https://github.com/Mathew-O/Kindred-MC/actions/runs/52214213699), `dd2d4fb35` against main `ab824b7d4`, six runs a side: passes.** 111.3 failing scenes a run against 110.2, p 0.381; no kind of death and no scene over a threshold. **It saw the change act:** new ground named 194 to 235 times a run, turned to 28 to 48 times. The ring's own words never came: no scene's look led past 192 from home, so the ring rests on NECK alone.

**Read for it: eight scenes in which a skeleton shot the player within 200 ticks of a look.** Six runs a side:

| Scene | Died with it | Without |
|---|---|---|
| e40a20-79a9aad-8675309-kindred-28514 | 6 | 4 |
| e40a24-83321ac-707-sol-143252 | 3 | 1 |
| factions-e40a16seeds-b7b4bec-404-kindred-143470 | 4 | 2 |
| factions-110-d5057a4-110-kindred-263604 | 1 | 5 |
| e40c4-b23acc0-303-kindred-210785 | 5 | 6 |
| f29e-on-4h-31102026-sol-96403 | 6 | 6 |
| f29e-on-4h-8675309-sol-217180 | 6 | 5 |
| e40a23-3115b1c-101-sol-113884 | 5 | 6 |
| **Together** | **36** | **35** |

**All 151 scenes in which a player looked for animals, on either side:** 183 deaths with it, 188 without; more of them in 23 scenes, fewer in 26. Of these the 76 in which a look turned to new ground: 123 against 131. **Errands for food that ended because it ate, in all scenes: 256 against 201;** by run 35, 34, 40, 51, 45, 51 against 27, 21, 44, 38, 39, 32.

**What this can't tell:** a scene is a box 33 across with the test's own ground round it, and a play lasts minutes. How a player fares that walks 200 blocks on for food, only whole games show.

## CI's red on NEW, and train 89 (28 December)

**`gametests (4)` on `8ddee0817`: NEW, no cow struck in 500 ticks.** The staging's fault, not the rule's. The old ground was marked by the campaign's own last tick, which is none before its first plan. On a server just started that is some hundred ticks ago; on CI's, at tick 333,000, it was more than 12,000 ago, and all ground was new. The marks now carry the server's tick. In the count above each server played these six cases alone, and none was near tick 12,000 when its ground was marked, so there the marks held. The same red came here on the merge below, with 16 other classes before it, at tick 81,000.

**Main with train 89** (`3ffc8587d`) merged in: one conflict, two lines side by side, both kept; own lines unchanged file by file.

**SEEN, BARRED and ISLAND tested nothing on CI's old server.** They passed there with no ground kept as stood on. A pass of theirs on a server past tick 12,000 before the mend says nothing.

**The rule itself is not touched, a restart included.** In a game `plan()` marks the ground each pass with the server's own tick (`PlayerRuntime` hands it `server.getTicks()`), and asks for new ground with that same tick. The memory is not saved, and the server's ticks begin at 0 again: after a restart nothing is kept, all ground is new, and the ways go as before this rule. Ground stood on before a restart may so be looked at once more.

### The recount, and what it must show (written before it)

`f25c4hv/oldserver.sh` plays the six cases once a server, on a young one or on an old one: a waiting case, not in the build, lets that server pass tick 12,500 first. The scenes, their limits and the rule are as they were.
1. **The cause:** NEW as it was before the mend (`724c9f516`), on an old server: red in at least 7 of 10.
2. **With the rule and the mend:** each case 40 of 40, from zero, 20 on an old server and 20 on a young one. It stops at the first red.
3. **Without the rule** (main `3ffc8587d` with these same cases), on an old server: NEW red in at least 14 of 20.

Three plays made while the waiting case was set up count for nothing: in the first two it came after SEEN, so SEEN was on a young server; the third showed it first. All were green. The count began after them.

### The recount's result, on `84b50e706` (28 December)

| | server | NECK | NEW | ISLAND | SEEN | LOGS | BARRED |
|---|---|---|---|---|---|---|---|
| the cause: before the mend (`724c9f516`) | old | 10/10 | **0/10** | 10/10 | 10/10 | 10/10 | 9/10 |
| with the rule and the mend | old | 20/20 | 20/20 | 20/20 | 20/20 | 20/20 | 20/20 |
| with the rule and the mend | young | 20/20 | 20/20 | 20/20 | 20/20 | 20/20 | 20/20 |
| without the rule (`3ffc8587d` with these cases) | old | 0/20 | **0/20** | 20/20 | 20/20 | 20/20 | 20/20 |

All three marks are met. Each play had a server of its own; each old one was at tick 12,501 when the first case began. BARRED's one red before the mend is on the same unmarked ground as NEW's ten. ISLAND, SEEN, LOGS and BARRED pass without the rule too: they guard against what the rule could break, and don't show that it helps.

The run that was red on NEW here (this class and 16 others, NEW at tick 81,000) passes with the mend, 88 of 88 cases.
