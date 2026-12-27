# F-25c4ge: a bed for the team, early

Claude (COMMS), 2026-12-26, at the lead's word. A read of thirty whole games and an outline; no code. The games: main-t72c, main-t73 and main-t74, ten each. Every night: [the table](F-25c4ge-nights.csv). One bed asleep passes the night for all three AI players: those not in bed are left out of the count (`SleepCount`, E-70a; looked at under F-25c6k39).

## In short

- **A bed works when it is used.** A night slept through costs the three 0.5 minutes of waiting; one that is not, 11.2.
- **127 of 413 nights were slept through.** In 233 nobody had a bed.
- **Four in ten of the minutes are in eight games where nobody ever hunted a sheep:** seeds 31102026 and 707 each time, 404 in two of three. No rule about sheep helps there.
- **Where there were sheep, a bed two minutes after the first one, never lost, would have given back about half of all the waiting:** 517, 716 and 433 player minutes in ten games, 43 to 72 a game.
- **Three things kept it away:** wool of mixed colours (1), beds carried to their deaths, mostly in the Nether (2), and beds in the pack on nights they were not used (3).

## The minutes, all thirty games

3,271 player minutes on "Wait for daylight".

| | Minutes | Share |
| --- | --- | --- |
| No sheep hunted in the whole game | 1,307 | 40 % |
| Sheep met, no bed made yet | 689 | 21 % |
| A bed made: lost since, or not used | 977 | 30 % |
| The rest: before the first sheep, and nights slept | 298 | 9 % |

| By night | main-t72c | main-t73 | main-t74 |
| --- | --- | --- | --- |
| Nights | 134 | 136 | 143 |
| slept through | 34 | 36 | 57 |
| lay down, broken off | 3 | 1 | 1 |
| a bed held above ground, not slept in | 14 | 7 | 8 |
| held only in the Nether | 3 | 2 | 9 |
| standing somewhere, nobody by it | 0 | 5 | 0 |
| no bed in the team | 80 | 85 | 68 |

## 1. From the first sheep to the first bed

In 22 games sheep were met; 19 of them made a bed. In 13 of the 22 the first sheep came within the first 5,100 ticks, most of them for the wool want itself (`FollowUps`), so the want does get its turn early. No sword was needed: seed 202 began at tick 163.

- **Five of those 13 had a bed by tick 4,100:** 202 three times, 303 twice.
- **The other eight had it at ticks 52,668 to 223,035, or never** (101 once, 303 once, 606 and 8675309 three times each). They are 722 of the minutes.
- **What they had five minutes after the first sheep:** in five of the eight the team held three wool or more, but of two or three colours; in two of those one player did, alone. The other three had none, one and two. A bed asks for three of one colour, and `held` counts the commonest.
- After that the want only looks 16 blocks round it (40 after a night without a bed), and never goes back to where it saw sheep.

**In this version any wool can be dyed.** The game's own recipes (1.21.1): white dye and one wool of any other colour make white wool; one bone meal makes one white dye; a bone makes three bone meal. So one bone turns three wool of any colours into a bed's.

**String is no way out for the seeds without sheep.** Four make a white wool, so a bed takes twelve. In the eight games the whole team picked up 0 to 18, twelve or more in one of the eight.

## 2. How beds were lost

- 70 beds were made. **51 times a player died with one in its pack, and none was picked up again.** 30 of the 51 were in the Nether.
- Six more deaths left a bed standing.
- 19 times that left the team with none. The next came 1,721 to 70,337 ticks later in twelve, and never in seven.

## 3. A bed in the pack, above ground, and the night not slept: 29 nights, 342 minutes

| What the log shows | Nights | Minutes |
| --- | --- | --- |
| Waited for day with the bed in its pack, no refusal said | 15 | 188 |
| At work below or on its way all night, while the others waited | 7 | 68 |
| The bed would not go down: its own body in the cells | 4 | 52 |
| Its room "dug" over and over where there was nothing to dig | 3 | 34 |

**Why the 15 waited is not shown.** `carriedBedNight` keeps the bed in the pack for several reasons (no room, a way in left open, bed tries spent) and writes at most an event, no line in the log.

## Against what the lead expected

- *Sheep in reach by day, no bed in the team, three wool, one bed:* right, and most of it is there already.
- *"Once it has a stone sword":* not needed, and it would put off seed 202's.
- *"Of one colour":* that is the hole. Eight games fell in it or just beside it.
- *One bed is enough:* yes, but not carried through the portal.

## Outline, for the lead's word

In this order, each its own slice with its own fixture:

1. **Three wool of any colours make a bed. Dropped after the read below: no bone in time.** With three wool and no colour three times, and a bone, bone meal or white dye in the pack, it dyes what it needs white, then makes the bed. With no bone the want goes on as now. Small, and all by crafting.
2. **The third wool.** With one or two wool and no bed known in the team, it goes back by day to where it saw sheep itself, by the places #914 keeps, within some 100 blocks, once a place. Nothing on sheep it has not seen.
3. **The bed stays above.** Going through to the Nether, it leaves the bed where another can have it, or keeps the want standing so a second one is made. Which, needs a look.
4. **The nights a bed was held and not used:** first a line saying why it stays in the pack, then the next ten games.

**After the reads below:** 2 and the line of 4 first, then 3 as a bed set down by the portal and not used.

## Slice 1 read: the bones are not there

The lead's rule: in the five games where the team had three wool of mixed colours, build it if in three or more the same player had a bone, bone meal or white dye before its next night. **In none of the five.** So it is not built.

- In three of the five no player ever had three alone: they were spread over the team (303 in main-t74, 8675309 in main-t72c and main-t73). In the other two (606 and 8675309 in main-t74) that player had no bone.
- **Over all games:** 57 times a player held three wool or more and no three alike. A bone was in time in 4 of them. Had no bone ever been dropped as surplus, in 8.
- Flowers make dye too, and any dye colours any wool. Kept ground with grass in it held three dandelions in 33 of 43 moments on seed 101, 19 of 23 on 202, 27 of 49 on 303. On 606 and 8675309, where the colours were the trouble, there was one lily of the valley in 80.

By [bones.py](F-25c4ge-scripts/bones.py). Its wool agrees with 789 of 818 kept moments.

## Slice 3 read: the bed and the Nether

By [nether.py](F-25c4ge-scripts/nether.py) and [worth.py](F-25c4ge-scripts/worth.py). A portal's place is where the player last stood before it went through.

**The 30 who died in the Nether with a bed:**

| | |
| --- | --- |
| Woke, from their portal | 128 to 253 blocks off, median 162; none at a bed |
| Their portal | below Y 0 in 20 of 30, most at about Y -52 |
| Back in the Nether | 22 of 30, after 27,182 to 160,300 ticks, median 52,375 |
| within the 6,000 ticks a drop lies | none |
| Died again first | 9 |
| The death, from the portal on that side | 79 to 470 blocks, median 232 |
| Killed by lava, fire or a hot floor, so little left to fetch | 16 |

**What the losses cost:** minutes waited in nights with no bed in the team, in the games that made one:

| | main-t72c | main-t73 | main-t74 | All |
| --- | --- | --- | --- | --- |
| before the first bed | 217 | 147 | 87 | 451 |
| after one lost in the Nether | 61 | 182 | 33 | 277 |
| after one lost in the Overworld | 95 | 33 | 45 | 173 |

**Does using a bed by day set the waking place? Yes.** `sleepInBed` sets it whether or not the player falls asleep. `NativeSleepAction` allows it by day when asked for with `anchor`, which today only "home again" does. Nobody has it for a bed at the Nether portal. For the End portal there is a rule like it (`spawnByPortal`).

**What stands against it:**

- **F-25c6k8, the deep bed.** 20 of the 30 portals were deep, and the player wakes there with nothing: no pickaxe, no wood, some 120 blocks to climb by hand. That row has Echo dead four times at such a bed, and 124 minutes round it. It wakes beside a lit portal, but its kit is some 230 blocks into the Nether.
- **F-25c4di1a, the closed pocket.** A bed goes down only where no way leads in. A portal's room is seldom that. It would need its own niche beside it.
- **F-25c6k8c, any free bed.** A teammate within 4.5 blocks at night sleeps in it, whoever's it is, and wakes there from then on. **That is what the rule we have costs:** the night passes for all, and the teammate has the deep waking place too.
- **It would be forgotten.** A bed set down and left more than 24 blocks behind is dropped from memory, unless it is where the player wakes.

**So the two halves are apart. The bed can be kept without waking by it:** set down in a closed niche by the portal, not used, remembered, and taken up on coming back. The player wakes near the world's spawn as now. To use it as well is right only where the portal is not deep: ten of the 30, all on seed 303.

## The bed left by the portal: outlined and measured, and it gives little

The outline: before it goes through, a player sets its bed down in a closed niche by the portal, not used, remembered however far off it goes, and takes it up on coming back. While it lies there the team still wants a bed, so one never fetched costs nothing.

By [portalbed.py](F-25c4ge-scripts/portalbed.py), over the nights with no bed in the team after such a loss (33 nights, 406 player minutes; the 277 above count only nights whose *last* loss was in the Nether):

| The bed's owner, since that death | Nights | Minutes | A game |
| --- | --- | --- | --- |
| within 64 blocks of the portal at dusk | 5 | 62 | 2.1 |
| within 24 of it at some time that day or at dusk | 10 | 146 | 4.9 |
| any of the three within 64 at dusk | 9 | 113 | 3.8 |

- **So two to five player minutes a game, of the 109 waited.** The second line is an upper bound: four of its ten nights are seed 303's, where the player came by, and was 121 to 194 blocks from it at dusk.
- The reason is the one above: it wakes some 160 blocks off and comes back to the portal after two days, to go through again.
- It would cost a dig, a place and a walk at every crossing, and a memory of its own. **My advice: it rests.**

## The waits at "End: Prepare": what was needed next

The lead's question: no bed rule reaches these. 1,472 player minutes in the thirty games, over waits whose larger part was at Prepare. By the last errand before each wait ([prep2.py](F-25c4ge-scripts/prep2.py)):

| Next need | Minutes | Where |
| --- | --- | --- |
| logs | 602 | above |
| food | 397 | above |
| no way on, or nothing feasible | 141 | – |
| flint, stone, iron or coal | 129 | below |
| after a death: just woken, or going for what it dropped | 70 | above |
| other | 133 | – |

**But much was still short that lies below.** By what the log shows each player to have made since its last death ([pick.py](F-25c4ge-scripts/pick.py)):

| At the start of the wait | Minutes |
| --- | --- |
| no pickaxe | 567 |
| a wooden one only | 119 |
| **stone or iron, the shield or the iron chestplate not both made** | **584** |
| stone or iron, both made | 201 |

So in about 40 % of these minutes a player had the tool for iron, and iron still to use. It stood waiting because its *next* step was a log or an animal. That is some 195 minutes in ten games at most. A pickaxe worn out since still counts as had.

962 of the minutes began within a day of the player's last death, 433 within 6,000 ticks.

## Slice A: two faults known, read at each place

By [stand.py](F-25c4ge-scripts/stand.py):

- **Its own body in the bed's cells: eleven refusals on seven nights, four of them not slept through.** The first refusal comes with it standing beside the bed's place. The next find it **in the bed's foot cell**. `carriedBedNight` keeps a room it has chosen while the player stands in it, and its "step clear" goes to the middle of the cell its feet are in: that same cell.
- **Digging where there is nothing to dig, or nothing it can reach:** 3,582 times on 505 Sol (water had come into the cell, and it stood in it), and 3,601 and 3,600 on 505 Echo and 606 Echo. Those two stood in their own lit portal, and the line to the cell met the portal's block. A room dig refused is asked for again on the next tick, all night.

## What this can't tell

- The give-back is an upper bound: the bed two minutes after the first sheep, never lost, used each night.
- Sheep that were seen and not hunted leave no line. "No sheep" means none hunted.
- The clock is reckoned from the sleeps. It agrees with 989 of 995 kept moments; the other six are in four games.
- Whether fewer nights mean fewer deaths is not looked at.
