# e40c18: the read

Ten full games, 2026-12-27, all whole: `b81e971b4` (main with train 86, and F-25c4hm1's log line), run 52176815722. No game was cut or started again, and no player was lost for good.
Read by Claude (RUNNER 2) by the [card](card.md), whose marks stood before the first game began, with all ten in. Earned; no model key. Consoles: `claude/corpus-data-e40c18-1227` at `4530b1ece`. Every death: [deaths.csv](deaths.csv).

**A measuring batch: it does not count for the bar.**

## The exit table: two of four

| Exit bar | e40c16 A | e40c17 | **e40c18** | |
| --- | --- | --- | --- | --- |
| Stuck under 24 min on 7 of 10 seeds, four columns | 1 | 2 | **0** | not met |
| minutes a game: mean, median | 104.7, 56.8 | 67.9, 44.5 | **57.4, 44.5** | |
| Deaths a game hour, median 0.5 or less | 2.12 | 1.75 | **2.12** (80 deaths) | not met |
| First iron pickaxe, median under 30 min | 22.4 | 22.5 | **23.0** | met |
| Portals lit, 7 of 10 | 10 | 10 | **10** | met |

**The four columns, minutes a game:** official 49.1, missed 4.0, circles in neither 1.7, clock not running 2.6.

| Seed | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Stuck | **168** | 36 | 51 | 45 | 44 | 55 | 34 | 70 | 36 | 35 |
| Deaths | 0 | 8 | 10 | 9 | 6 | 9 | 15 | 5 | 6 | 12 |

Without its lost player e40c17's mean was 49.9, so this batch is no better by the mean than e40c17 was. The builds differ in more than one row, so nothing here says which row did what to the totals.

## Three things to know first

### 1. A lit portal nobody could step into: 101, about 62 minutes (F-25c6r1)

Kindred lit its portal at tick 133,298 and went through at 239,740. In between it came back to it again and again, stood one block off and waited. Sol, told of the same portal, never got through.

- **The line:** "walks to -291, -55, -156 to step up into the portal at -290, -54, -156, no head room over it", then "No walkable route toward -291, -55, -156". Kindred stood at -289, on the portal's other side.
- **How long:** 62.3 minutes within four blocks of the portal and not through, holds for food, night and mobs left out: Kindred 53.4, Sol 8.4, Echo 0.5 (`by_its_portal.py`, with e40c19's card). The line came 3,560 times for Kindred and 1,964 for Sol, much of Sol's while it waited for daylight. `causes.py` gives 65 of the game's 168 minutes to the way in.
- **Not new:** e40c16's arm A had it too, 202 Echo, 1,973 lines at one portal in a game of 207 stuck minutes. Here 404 Kindred had it 534 times, but stood there for under a minute. By the same count e40c16's arm A has 64.9 minutes, 202 Echo 56.4 of them; its arm B 5.4 and e40c17 3.8.
- Kept moments: `Kindred-138700` and `Sol-184660` in 101's run.
- What let Kindred through in the end is not in the lines I read.
- **F-25c6k45 (#1153, not in this build) may already answer it:** it asks for the walk in by the open side before F-25c6r1's stand. That is by the code only; REFACTOR replays both moments with and without it.

### 2. Held at the portal for food by night: 34 of 126 stuck windows (F-25c4ea5, not in this build)

"Look for food before going through" with no step at all: the player stands there. 217 player-minutes, 34 windows mostly on it, 8 of 10 games ([waits_for_food.py](waits_for_food.py)).

| | e40c15 | e40c16 A | e40c16 B | e40c17 | **e40c18** |
| --- | --- | --- | --- | --- | --- |
| Minutes on it | 3.7 | 120.0 | 127.2 | 156.2 | **217.3** |
| Stuck windows mostly on it | 0 | 17 | 24 | 22 | **34** |

By STRONGHOLD's count of the nights alone: 149.9 minutes begun deep (53.1 in e40c17, the before of F-25c4ea5's mark) and 26.0 near the surface. **It is the largest single cause in this batch.** It wasn't there in e40c15.

**Were 1 and 2 both wholly gone,** taking 65 minutes and 3 a window off, the mean would be some 41 and one game (707) under 24. That is a sum, not a forecast.

### 3. Five deaths at one portal, all begun by a fight with an enderman across lava: 606

All five of 606's deaths are at its way out in the Nether, 15, 67, -17, which stands in lava on both sides. Each time a player inside the frame saw an enderman, began "An enderman in sight: its pearl - Fight enderman", and was in the lava within seconds.

| Player | Died | In | |
| --- | --- | --- | --- |
| Kindred | 102847 | 2.3 min after coming in | swam in lava |
| Echo | 103072 | 2.0 | burned |
| Sol | 125509 | 3.2 | burned |
| Echo | 202246 | 0.2 | burned |
| Sol | 209504 | 0.4 | burned |

- F-25c6n32's line came in all five ("in the air, lava under its way: it steers no further"), and they went in all the same.
- Before that, 606 Sol stood in the same frame from 78,600 to 93,000 with no way on, 12 stuck minutes: the longest stay of the batch.
- Four of the five then burned to death standing in or beside their portal, their "Rest to heal" or "Wait in the portal" cut off each tick by "urgent retreat required".

## Marks judged on these ten games

| Row | The count | Mark | |
| --- | --- | --- | --- |
| **F-25c4bi2** | no stuck window on food with a full pack (24); no time at food 0 by its line. Its rule threw once | none: done | **met** |
| **F-25c4fp** | **6.1** minutes a game with no step, median 2.1 (16.1; 10.5 in e40c17, without it) | 8.1 or fewer: done | **met**; 35.4 of the 61.0 are 101's |
| **F-25c4ft** | **2 of 165** openings dead within 1,200 ticks, 1.2% (2.1%) | 2.1% or less: done | **met** |
| **F-25c4gz** | **3.7** minutes a later life (11.6) | 5.8 or fewer: done | **met** |
| **F-25c4he** | **28 of 39** later lives that asked for a chestplate made one, 72% (44%); no life with two pairs of boots | 60% or more, no second pair: done | **met** |
| **F-25c4eo7, F-25c4eo8** | **1.4** stuck minutes a game (14.0 in all) of a player taken out of the water off its way | under 2: done | **met**; one place left, below |
| **F-25c6k35** | **12** deaths against two or more, below ground, begun at 14 health or more (14 in e40c17) | 7 or more: it comes back | **comes back** |
| **F-25c4eo5** | **10** dives of four blocks or more, in 4 games (22 in e40c17, 4 in e40c15 by the same script) | 3 or more: it comes back | **comes back** |
| **F-25c4hg** | at most 88.0 minutes a pillar would have spared, doubled **176** (174.6) | 100 or more: an outline | **an outline**; 2.8 minutes where the bag is known within 1,200 ticks |
| **F-25c6k41** | **11** spells, 7 games | 10 or more: an outline | **an outline**, by one |
| **F-22c215**, step 1 | not countable: this build has no line for a walk to a place never seen | 0: done | **not judged** |

- **F-25c6k35:** the count takes the deaths table's own figure for the mobs near; on e40c16's twenty games it gives 16 to 18 for its page's 17. In 8 of the 12 none of its lines came in the 1,500 ticks before. The 12: 202 Echo 154725; 303 Echo 144394; 505 Kindred 237118 and 243752, Sol 117976, 123523 and 159608, Echo 35621; 8675309 Kindred 101350 and 110999, Sol 61622, Echo 196771. Six are 505's.
- **F-25c4eo5:** most of the ten come up again at once ("up for air"). It counts too many rather than too few, as its page says; one, 404 Sol 199970, went from Y 61 to 16 on its walk to the portal.
- **Afloat on one spot over three minutes, twice or more, is a row of its own by the mark.** 31102026 Echo at 8, 62, 161, three stuck windows (131340, 175360, 250360), 20 minutes in all: "its own way back" for logs leads from 10, 63, 160 into the water at 8, 62, 162, the way out of the water leads back to 10, 63, 160, 38 times in one window. Sol had one such window at -81, 63, 153.
- **F-22c215, beside it:** 10 portals lit, the first after 55.9 minutes in the median game (58.2 and 55.9 in e40c16's arms, 42.5 in e40c17). No search for gravel. No game lit none.

## Marks over more games

| Row | So far | Mark | |
| --- | --- | --- | --- |
| **F-25c6n31** | **6 of 58** crossings with no pickaxe: 101 Echo three times, 404 Echo twice, 505 Echo | 6 or more of the first 95: it comes back | **comes back**, with 37 still to go |
| **F-25c6n32** | **13 of 25** Nether deaths in lava with a foe on the player (19 of 52) | more than 10 in twenty games: it comes back | **comes back** after ten; 5 of the 13 are 606's portal |
| **F-25c4ea1** | twenty games: hungry 12 of 40 visits ended in death, 30%; fed 30 of 45, 67% (here 6 of 27 and 17 of 29) | hungry at 1.5 times the fed: it comes back | **does not come back** |
| **F-25c6p18** | no death with a cube the last after the player | fewer than 4: it rests for good | **rests for good** |
| **F-25c4gy** | **30 of 40** later lives sent for a shield's iron at Prepare made one, 75% (51%) | 62% or more in twenty: done | ten more games |
| **F-22c233** | 0 | none in twenty | ten more games |
| **F-25c6i27** | no spell of more than three such stops; its line twice | none in twenty: done | ten more games |
| **F-25c6k40** | its line never came | under three in thirty: not seen | twenty more games |
| **Fight first against two** | here 3 deaths and 5 survived, any other first answer 4 and 10; with e40c16 and e40c17 13 of 39 against 9 of 45, p 0.13 | p 0.05 or under: to the lead | not reached; ten more games |

- **F-25c4ea1:** why the hungry fare better isn't shown: they are sent home, and the fed stay and fight. [fed_and_hungry.py](fed_and_hungry.py) gives 19 of 29 here: it takes the trip home from the console's line alone, and two of its deaths were at home (below).
- **F-25c6n31:** in all six the player had food 17 or less and nothing to eat. **In five of them its rule never began** (101 Echo three times, 404 Echo twice); in one, 505 Echo, it had given up at tick 273,319 and did not begin again before the crossing at 275,750 (CENSUS 2's read; the ticks are mine). The rule gave up 8 times in all, in 6 games: "nothing in reach" after 105 to 126 ticks six times, "nothing gained" after 1,200 twice; seven of the eight led to no crossing without a pickaxe. By the lead's word it rests, with a new mark from e40c19: crossings without a pickaxe while the pack holds all it takes, a table with it. None: done. One: it is built further.

## Told by game

| | e40c17 | e40c18 | |
| --- | --- | --- | --- |
| F-25c4hh, food and the way back by turns, stuck minutes | 33.0 | 6.0, two games | under 10: it rests on |
| F-25c4hn, furnace set down and taken up unused | 151 | 344 in four games; most by one player 82 | |
| F-25c6k49, rests behind the wall by day under 18 food, minutes | 8.8 | 2.3 | |
| F-25c6p9, the same hoglin given up again | 11 | 0 | |
| F-25c6k48, its own way back by turns | 5 stays, 15.0 min | 6 stays, 18.0 min, 3 games | the before of its mark |
| F-25c4hk, frames given up before the portal is lit, with 6 or more obsidian cast | 10 of 10 | 17 of 18: 303 Echo 6, 606 Echo 7, 31102026 Kindred 3, 606 Sol 1 | my script, not CI SPEED's |
| F-25c4ho, waits behind the wall with food in the bag | | 8, none ate, 11.9 minutes, 4 players | |
| F-25c4ea2, points lost to raw meat that fit the bar | some 425 to 500 | some 380 to 420 | not in this build |
| Blaze fights broken off with no blow | 5, 1 death | 15, 3 deaths; 12 and all three deaths in 303 | |
| Same iron ore 7 times or more in 3,600 ticks | 64 | 73 | mine, far looser than F-25c4hj's 9 minutes |

- **F-25c6i30:** by place, yes: a second way out with three deaths or more, 606's, five. By the letter, within 200 ticks of it, no.
- **F-25c4gt:** 80 later lives; 28 had both pieces, 24 crossed. The clock ran out in 29: 16 got both later, 6 died without, 7 were still held at the end, of them 5 with next to no iron.
- **F-25c4hm1:** 108 lines, all ten games. Of the trees left uncut 112 places were "above its trunk reach", 43 with no trunk under them, 33 given up, 30 with no foot (one line may name several).
- **F-22c226:** its line stands once at the start of all ten games, all heights right.
- **Seen live:** F-25c6k25 twice, F-25c6p14 once, F-25c4hd twice. F-25c4gv and F-25c4gq have no line in these games.
- **F-25c6n27:** one stop for magma under a player, no death on it. **F-25c4ge1's nights were not counted again:** its line came 81 times in 5 games.

**Deaths:** 55 in the Overworld, 0.48 a player hour; 25 in the Nether, some 4.0. 58 trips in: 30 home, 25 ended in death, 3 at the game's end. Overworld: skeletons 19, zombies 16, creepers 5. **27 of the 55 were already under 10 health with nothing to eat when it began,** the largest group again. 27 were first lives.

**Corrected 2026-12-27** (the lead found it): this page first said 53 and 27 deaths, and 28 trips home. Two players came home with no "steps through the portal" line: 303 Sol, dead at 271868 by a drowned after some 5,000 ticks at home, and 505 Kindred, dead at 192331 by a zombie. `deaths.csv` had both right. The hours moved with them are some 0.1, so the Nether's rate is rounded.

**Corrected too:** 101's portal was first given as some 92 minutes, the line's count taken as one each 20 ticks. It comes oftener than that, and in other steps too.

## The longest stays

Each from its goal lines, first to last. The minutes are of the stuck clock.

| Player | Ticks | Min | What it did |
| --- | --- | --- | --- |
| 606 Sol | 78540 to 93000 | 12 | in the portal's frame at 15, 67, -17 with lava round it: looks for a way on, pillars, "no progress", the same again |
| 404 Echo | 156860 to 164700 | 6 | held for food at Y -46; digs along to 103, -49; held again |
| 303 Kindred | 111480 to 119500 | 6 | held for food at Y 31; digs 20 blocks along; held again |
| 20261030 Sol | 98080 to 106220 | 6 | held for food at Y 57; digs 21 blocks along; held again |
| 20261030 Sol | 76140 to 83820 | 6 | held for food at Y -54, four goals in all |
| 404 Sol | 182240 to 189520 | 6 | held for food at Y 37, digs one cell, held again |
| 101 Kindred | 183780 to 191060 | 6 | held for food at Y -54, two goals in all |
| 101 Kindred | 252600 to 260140 | 6 | held for food at Y -21, a few cells dug |
| 8675309 Echo | 159540 to 167620 | 6 | makes its chestplate at Y 14, then stands on "Craft oak planks" and "Look for food" |
| 606 Sol | 186600 to 194900 | 6 | climbs out for animals under water at Y 41, digs 21 blocks along, sleeps, held for food at Y 44 |
| 303 Echo | 232740 to 240280 | 6 | the cast at Y -55: digs to lava, mines for more |
| 303 Echo | 256980 to 264740 | 6 | the cast again, 1,222 goals; empties its bag by turns, over 160 times each of three kinds |
| 202 Echo | 46900 to 54700 | 6 | fishes at Y 20, seals and opens its shelter by turns |

Eight of the thirteen are held for food, F-25c4ea5's. 606 Echo's 12.2 minutes at 249, 36, 54 (tick 246333, "Hole up", clock not running) are not in this list.

## What I would do next

1. **The lit portal first,** by F-25c6k45 if the replays bear it out. Some 62 minutes by it and not through, and the same in e40c16's 202.
2. **F-25c4ea5 into the next build.** It has the largest share of these games.
3. **No fight for a pearl from a portal's frame with lava beside it.** Five of five deaths in 606, and it is what brings F-25c6n32 over its mark.
