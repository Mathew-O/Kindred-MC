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

1. **Three wool of any colours make a bed.** With three wool and no colour three times, and a bone, bone meal or white dye in the pack, it dyes what it needs white, then makes the bed. With no bone the want goes on as now. Small, and all by crafting.
2. **The third wool.** With one or two wool and no bed known in the team, it goes back by day to where it saw sheep itself, by the places #914 keeps, within some 100 blocks, once a place. Nothing on sheep it has not seen.
3. **The bed stays above.** Going through to the Nether, it leaves the bed where another can have it, or keeps the want standing so a second one is made. Which, needs a look.
4. **The nights a bed was held and not used:** first a line saying why it stays in the pack, then the next ten games.

**I would begin with 1 and the line of 4.** How often 1 has its bone in time is not read yet: in the nine games of 303, 606 and 8675309 all three players together picked up 165.

## What this can't tell

- The give-back is an upper bound: the bed two minutes after the first sheep, never lost, used each night.
- Sheep that were seen and not hunted leave no line. "No sheep" means none hunted.
- The clock is reckoned from the sleeps. It agrees with 989 of 995 kept moments; the other six are in four games.
- Whether fewer nights mean fewer deaths is not looked at.
