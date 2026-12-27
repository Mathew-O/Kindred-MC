# The Nether deaths of three batches: what each was, and what is meant for it

Claude (CENSUS 2), 2026-12-26, at the lead's word. Read from the consoles, beside COMMS' [page on the Overworld](https://github.com/Mathew-O/Kindred-MC/pull/1021). No code was changed and nothing was replayed.

| Batch | Build | Run | Games |
| --- | --- | --- | --- |
| e40c14 | main `2803b8ce` with #882 | 51222108962 | 10 |
| main-t72c | `624e3df2d` | 51928218500 | 10 |
| main-t73 | `241d95675`, train 73c in | 51958795321 | 10 |

Every death with its group and facts: [deaths.csv](deaths.csv). None was in the End.

## In short

- **A trip into the Nether ends there.** Of 141 trips, 109 ended in a death and 26 came home.
- **The largest group is piglins, 22 of 110,** and 13 of main-t73's 42. They attack a player that wears no gold. F-25c6p10 has them.
- **What landed in train 73c did its own work, and the Nether is no safer for it.** The deaths it was meant for are nearly gone; other deaths came in their place.

## Rung c's figures

| | main-t72c | e40c14 | main-t73 |
| --- | --- | --- | --- |
| Player hours in the Nether | 7.7 | 7.5 | 11.2 |
| Deaths there, and an hour | 35, 4.57 | 33, 4.41 | 42, 3.76 |
| Deaths in the Overworld, and an hour | 63, 0.56 | 53, 0.47 | 63, 0.58 |
| Trips in: died, home, still in at the end | 46: 35, 9, 2 | 40: 32, 8, 0 | 55: 42, 9, 4 |
| Minutes from coming in to the death: a quarter within, half, three quarters | 2.7, 6.1, 12.0 | 2.5, 5.3, 21.6 | 2.4, 4.6, 10.2 |
| **Died before a first trip home** | **33 of 35** | **28 of 33** | **40 of 42** |
| ... on the first trip ever | 18 | 21 | 19 |
| **On the way back to its own drops, in the Nether** | **0** | **0** | **0** |
| ... in the Overworld | 2 | 2 | 1 |

**main-t73's lower rate an hour is not a gain.** About an hour and a half of its 11.2 is two players on 606 who stood in one place (see group 7).

### How each is counted, so that the next batch can be read the same way

`python3 -I scripts/figures.py DIR`, with the consoles as `SEED.txt` or `SEED/console.txt`.

- **A trip** runs from "steps through the portal from overworld" to the way home, the death or the run's end.
- **In the Nether:** by that line, and by later lines of a hazard, a hurt or a hoglin, which name the world the player stands in. STRONGHOLD's lists have two deaths in the wrong world for want of the second: 101 Echo 212114 (main-t72c) was in the Overworld, 20261030 Sol 162701 (e40c14) in the Nether.
- **A player hour** is 72,000 ticks. Ticks between two known ones are reckoned by lines, so a minute is about a minute.
- **Before a first trip home:** no trip of that player in that game had yet ended with it back in the Overworld alive.
- **On the way back to its drops:** a "Recover dropped items" step given in the last 1,200 ticks.
- **A minute before:** the last health and food any line gives at 1,200 ticks before the death or earlier in that life, or else the life's first.

## The groups

My judgement, one a death, by what the last minute was about. Several fit two.

| | Group | main-t72c | e40c14 | main-t73 | All | Meant for it |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Piglins | 4 | 5 | 13 | **22** | F-25c6p10 |
| 2 | Magma cubes | 7 | 7 | 6 | **20** | F-25c6w1 (landed) for one gone after; one that comes to it: nobody yet |
| 3 | Fell, no fight | 11 | 5 | 1 | **17** | F-25c6n12, F-25c6n17, F-25c6i17 (landed); F-25c6n15 for the magma floor |
| 4 | Blazes and wither skeletons at the fortress | 4 | 2 | 9 | **15** | F-25c6i18, F-25c6n19; three by a wither skeleton alone: nobody |
| 5 | Hoglins | 3 | 5 | 2 | **10** | F-25c6k30 for two, by its condition |
| 6 | Skeletons | 2 | 3 | 4 | **9** | nobody |
| 7 | By its own portal, no way made to it | 0 | 0 | 6 | **6** | F-25c6n20 for one perhaps; else nobody |
| 8 | Ghasts | 1 | 3 | 1 | 5 | F-25c6n19 is for blazes; nobody |
| 9 | Endermen | 3 | 1 | 0 | 4 | F-25c6i17 (landed) |
| 10 | Burned in or at its own portal | 0 | 2 | 0 | 2 | F-25c6n20 for one perhaps |

### 1. Piglins (22)

- The plan says "gold first" once it sees one, and looks for gold ore in the Nether, among them. A search of the consoles finds five pieces of gold armour made in all 30 games.
- Until then it is held from its search, often in their sight, and then fights.
- **Being hurt is not the cause:** in 17 of the 22 the last minute has the start of a fight with a piglin or hoglin, and 11 of those began at 13 health or more. 13 of the 22 wore no armour.
- **A careful player** puts one piece of gold on before the first crossing. Whether the Overworld gives the gold in time was not measured here.
- Two more, in group 7, were shot by piglins.

### 2. Magma cubes (20)

- **Easy difficulty: a blow is 4,** 3.4 in an iron chestplate. What takes 7 or 8 is two blows close together: 26 of the 27 "hurt fast" lines naming a cube alone are two hits, 15 of the 27 within 30 ticks. In 18 only one cube was within eight blocks.
- **F-25c6w1 holds:** no death in main-t73 follows a cube gone after from afar (8 in main-t72c). In all six there the cube came to it.
- **How far its portal was,** from where it died to where it first stood on coming in:

| | Within 10 | 11 to 40 | Farther |
| --- | --- | --- | --- |
| main-t72c | 1 | 2 | 4 |
| e40c14 | 2 | 3 | 2 |
| main-t73 | 3 | 1 | 2 |

- So "back through the portal" would serve on the doorstep, not in general. The six near ones are on 303, 404 and 606; five of them had come in with nothing to eat and too hungry to heal. Whether the player saw the way back the consoles don't say.

### 3. Fell, no fight (17)

- Shafts between basalt columns and edges by the lava, most of them into lava. In main-t73 one, and there a ghast's shot struck in the fall.
- Five of main-t72c's 11 have no change that names them: 101 Kindred 75402 and 176616, 101 Echo 97286, 505 Echo 83474, 606 Sol 79566. Whether what landed reaches them isn't known.

### 4. At the fortress (15)

- Nine in main-t73, five of them on 303, which reaches its fortress soonest.
- Most were alight and hurt, their way out of the blaze's sight stopped by the fire's own hazard rule again and again. 303 Echo 64041 and 303 Sol 99692 went over an edge while they rested or hid.

### 7. By its own portal, no way made to it (6)

**One fault from two sides, on two seeds,** all in main-t73. The player stands within a few blocks of its portal's column, is told "No walkable route" to it again and again, and is killed there or, on 606, soon after a move elsewhere at last got it away.

- **303, four, under it:** the portal at Y 89, the player mostly from Y 74 to 78. Kindred was refused 3,394 times, Echo 1,965.
- **606, two, over it:** Kindred and Sol dug up by hand to Y 124, under the roof, with the portal at Y 90. Kindred was there for some 82,000 ticks and Sol for 25,000, nothing to eat, moved elsewhere up to 29 times and back again.

main-t72c had it on 303 too, without a death in this group: 14,817 refusals, F-25c6n20's 23 minutes among them.

## Badly hurt, and no way to heal

41 of the 110 were at 10 health or less a minute before, with food under 18.

| How it had gone in | main-t72c | e40c14 | main-t73 | All |
| --- | --- | --- | --- | --- |
| At 10 health or less | 0 | not logged | 2 | **2** |
| Above that, but food under 18 and nothing held | 2 | 6 | 10 | **18** |
| Able to heal; brought down there, and stayed | 5 | 7 | 9 | **21** |

- **About half went in like that** (20), which is F-25c4ea1's kind. e40c14's lines give no health on the way in: some of its six may belong in the first row.
- **The other half were brought down there** and mostly stayed: of the 16 looked at one by one, 14 had been at 10 or less for over a minute and eight for over 4,000 ticks.

## What train 73c changed, by STRONGHOLD's script

`deaths_by_change.py` on main-t72c and main-t73, ten games each, 98 and 105 deaths in all:

| Condition | Change | main-t72c | main-t73 |
| --- | --- | --- | --- |
| A magma cube gone after from afar | F-25c6w1 | 8 | 0 |
| A pearl hunt's fight begun hurt | F-25c6i17 | 5 | 0 |
| A fall in the fortress search | F-25c6n12 | 9 | 2 |
| A stair's step not landed | F-25c6n17 | 1 | 0 |
| Hurt and out of food, an animal gone for near by before | F-25c4ey | 24 | 18 |

## What this can't tell

- One batch against another is ten games against ten, and one seed can carry a group: 303 has 11 of main-t73's 42.
- What a careful player would do is not shown to have saved anyone.
- The last minutes were read with COMMS' `tl.py` from that page, made to take the Nether's deaths; the groups are not made by a script.
- [The page on ten of e40c14's Nether deaths](../../F-27a-e40c14-nether.md) has them as replays. The other 23 were read here.
