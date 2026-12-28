# The Overworld deaths of thirty games, by where each began (a read, 2026-12-28)

Claude (FACTIONS A), at the lead's word. No code. Beside NETHER LAVA's Nether by beginnings (#1232).

**Data:** RUNNER 2's `deaths.csv` for each batch:
- e40c18: 55 of 80 deaths in the Overworld;
- e40c19: 36 of 61;
- e40c20: 34 of 70, its table from #1226, copied here as [e40c20-deaths.csv](overworld-beginnings/e40c20-deaths.csv).

**125 deaths in all,** each in [beginnings.csv](overworld-beginnings/beginnings.csv).

**Where a death began** ([begin.py](overworld-beginnings/begin.py), over the consoles):
- **When:** the tick its trouble began, the death's tick less RUNNER 2's `ticks_of_trouble`.
- **What it was doing then:** the player's last goal at or before that tick that was not a fight, a hurt or a hunger step. The trouble itself begins with the first fight, so "fight back" would say nothing.
- **Its first foe:** the first mob it fought or was hurt by from 100 ticks before.
- **Day or night, and its cover:** by the death's own line.
- **Grouping:** [groups.py](overworld-beginnings/groups.py) groups by that goal; the hungry ones come first, by RUNNER 2's shape.

## The groups

| Began | Deaths | Games | e40c18 / c19 / c20 | Health, food at the beginning (medians) | Ticks to death (median); 200 or more | At night | First life | Rows that reach it (planned, reached) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **already under 10 health, nothing to eat** | 54 | 22 | 26 / 19 / 9 | 3.9, 8 | 129; 25 | 14 | 17 | F-25c4gh 25, F-25c4gc rule a 16, F-25c6p11 10; none 23. Known: counted, not read again |
| **at iron, obsidian or a cast, below** | 20 | 13 | 6 / 7 / 7 | 20.0, 19 | 354; 16 | 9 | 8 | F-25c6p11 3, F-25c4gg 1; none 16 |
| **getting out of the water** | 11 | 7 | 6 / 3 / 2 | 17.5, 16.5 | 676; 10 | 4 | 4 | F-25c4hy (closed); none 10 |
| **climbing toward the surface** | 9 | 6 | 2 / 2 / 5 | 17.5, 17 | 400; 8 | 3 | 1 | F-25c6p11 2, F-25c4gg 1; none 6 |
| **at the surface: logs, a table, a sword, a shield, food** | 9 | 6 | 4 / 0 / 5 | 18.0, 13 | 1,007; 7 | 3 | 1 | F-25c4gg 1; none 8 |
| night: waiting for daylight, digging in, a bed | 7 | 5 | 2 / 2 / 3 | 16.8, 15 | 721; 6 | 5 | 0 | F-25c4gh 2, F-25c4gg 2; none 5 |
| gathering flint, string, gold, gravel | 5 | 2 | 5 / 0 / 0 | 12.7, 13 | 693; 4 | 1 | 2 | none 4 |
| back for what it dropped at its death | 4 | 4 | 2 / 1 / 1 | 20.0, 20 | 878; 4 | 2 | 0 | none 4 |
| other or not read | 3 | 3 | 0 / 2 / 1 | 17.7, 14 | 741; 3 | 0 | 0 | |
| held: no progress, no way on, stuck in a wall | 2 | 2 | 1 / 0 / 1 | 17.1, 6 | 1,823; 2 | 1 | 1 | |
| its pack full: dropping surplus | 1 | 1 | 1 / 0 / 0 | 14.0, 1 | 1,443; 1 | 1 | 1 | |

**First foes,** where one was told: zombies 33, skeletons 14, spiders 6, creepers 6, others 8. Not told in 57, mostly the hungry, whose trouble begins in a fight already under way.

## The mark

**The lead's mark:** a group of eight or more in at least five games, with no row built, waiting or resting by its own numbers, and at least half of them with 200 ticks or more between the beginning and the death = an outline.

- **The hungry:** F-25c4gc rule a and F-25c4gh wait for the owner. Counted only.
- **Getting out of the water:** F-25c4hy, closed. Not reopened.
- **At iron below, climbing toward the surface, and at the surface** pass the mark by their numbers, but each is a place, not a beginning. Read one by one, they hold one beginning across all three, and a smaller one:

### Across the three: after a death, unarmoured, out for the Nether trip's kit

**15 deaths in 11 games, not hungry, at "Prepare: The Nether trip's kit: iron chestplate" or "… shield"** (iron to find, walk to or dig for, or the table for it):
- **Where they were grouped:** 10 at iron below, 2 climbing toward the surface, 2 at the surface, 1 other.
- **Every one in a later life (2 to 7), every one with armour 0.**
- **Health and timing:** median health 18 at the beginning; 14 of the 15 with 200 ticks or more to the death (median 329); 6 at night.
- **What killed them:** zombies 6, skeletons 4, witches 2, a creeper, a pillager, a slime.
- **Rows planned for them:** F-25c4gg 2 and F-25c6p11 1; none for the other 12.
- **With the hungry ones it is 20 deaths in 12 games.**

**The nearest row is F-25c4he, and it is built** (on main since e40c18). But it orders what a later life's iron goes to (the chestplate before a sword, helmet and boots). Its line came 0 times in all twenty of these lives: it acts where there is iron to choose for, and in these lives it never did. So it is built, but not for this.

**So by the letter this group has a row built. By what the row does, it has none.** It meets the rest of the mark: 15 in 11 games, 14 with 200 ticks or more. **To the lead:** whether F-25c4he counts here. If it does not, it is an outline: a player in a later life, unarmoured, out for iron for its kit, as what it does first or instead.

### The lead's two questions (2026-12-28; F-25c4he doesn't count: it never acted in these lives)

**1. The state, or only the time spent in it?** Overworld hours and deaths an hour, not hungry ([hours.py](overworld-beginnings/hours.py)):
- **The state:** a step is the player's goal; its life is counted from its deaths.
- **Armour:** by its last line naming it ("armour N", or "… piece(s) M point(s)"), 0 from each death. Those lines come in fights and crossings, so the armour is known only that often.

| State | Hours | Deaths | An hour |
| --- | --- | --- | --- |
| (a) a later life, armour 0, at its kit's steps | 26.9 | 15 | **0.56** |
| (b) a first life, armour 0, out for iron (the Iron stage's iron steps) | 17.3 | 4 | 0.23 |
| (c) a later life, its chestplate on (armour 6 or more), anywhere | 47.1 | 6 | **0.13** |
| (c) the same, at its kit's steps | 0.7 | 0 | |

**The mark** ((a) at least twice (b) or twice (c), with 5 deaths or more in the one held against): **met against (c).**
- (a) is 4.3 times the rate of a later life with its chestplate on, and (c) has 6 deaths.
- Against (b) it is 2.4 times, but on only 4 deaths, so that comparison doesn't qualify.
- **So it is the state, not only the time in it:** an unarmoured later life dies four times as often an hour as one with its chestplate.

**2. What each of the 20 had when its first foe came** ([kit20.py](overworld-beginnings/kit20.py)).
- **Read from:** the kept moment of each death (its pack 1,200 ticks before), the box's blocks, and its console: the step, the fight line's weapon and light, and its goals in the 200 ticks after.
- **The order of the kit in the code now:** `StrongholdRunPlanner`, F-25c6k7. After a death the kit is **a shield, then an iron chestplate**, each until made or its clock gives it up.
  - **F-25c4gy:** the shield's planks before its iron, while a tree is in range: 135 of 143 lives went for that iron with too little wood.
  - **F-25c4he:** a sword, helmet and boots only from iron beyond the chestplate's eight (nine with a shield wanted).
  - **F-25c4gg** gave the chestplate the turn by night; it was taken out (closed 2026-12-27).
  - **F-25c4gt** (open, counted) holds the crossing until both are made.
  - **F-25c6k11** arms a player with no weapon first.
  - **The shield comes first because it is cheap:** one iron and six planks, against eight iron.
- **The lead's guess** (an iron and the wood for a shield, and no shield, 200 ticks or more before the death): **0 of 20. Not met; the order isn't the thing.**

**What the 20 have in common instead:**

| At the step | Deaths | Ingots | Raw iron | A shield carried | Planks' worth (planks + 4 a log) |
| --- | --- | --- | --- | --- | --- |
| the shield | 10 (2 hungry) | 0 in all | 1 in one, else 0 | 1 | 0 to 14; 6 or more in 2 |
| the chestplate | 10 (3 hungry) | 0 in all | 0 to 8 (median 1.5) | 9 | 0 to 7 |

- **Short of the step's iron, every one:** no ingot at all. At the shield step no iron to speak of; at the chestplate step a median of 1.5 raw against eight.
- **A stone sword in the bag:** 18 of the 19 with a kept moment.
- **Below ground:** 15 of 19 died under Y 50, and the fight lines' light was 0 to 4.
- **Night:** 9 of the 20.
- **A table within 8:** 2.
- **In the 200 ticks after the first foe:** most often walled in (6) or ran (2). 9 had no goal line in those ticks: the fight held the turn.

**So:** the kit's iron is the long step after a death, and it is walked unarmoured, below ground, with a stone sword. A cheaper shield first changes nothing here: they had no iron for it. **The first question is met; the second isn't.**

### The third cut: the same 26.9 hours, by how the player goes for its iron (2026-12-28)

The goal steps are sorted into four ways by [split.py](overworld-beginnings/split.py):
- **Own dig:** Dig down toward iron, Branch mine for iron, Tunnel past liquid toward iron, Clear the way to iron ore.
- **Open cave:** Explore the cave toward iron, Walk to iron ore, Back to where it saw iron ore, below Y 50 by the goal line's Y.
- **On top or on the way down:** those three at Y 50 or above, and the steps for logs (Climb toward the surface for logs, Cut through for logs, Walk to logs).
- **The rest:** the furnace, a table, coal and stone.

Two rules for the counts:
- "Mine iron ore at" keeps the way that brought the player there.
- **Raw iron** is one for each ore broken in it (stone pickaxe or better). The "picked up" lines mostly come under "Wait for the drop to land", outside the kit's steps, so they undercount.

| Way | Hours | Deaths | An hour | Raw iron | An hour |
| --- | --- | --- | --- | --- | --- |
| own dig | 10.0 | 3 | 0.30 | 205 | 20.4 |
| open cave | 2.2 | 2 | 0.92 | 119 | 54.8 |
| on top or on the way down | 9.7 | 8 | 0.82 | 34 | 3.5 |
| the rest | 5.0 | 2 | 0.40 | 3 | 0.6 |
| open cave, its three steps at any Y (`--any-y`) | 4.1 | 7 | 1.71 | 149 | 36.4 |
| on top, then (logs only) | 7.8 | 3 | 0.39 | 4 | 0.5 |

The goal line's Y is the player's when the step began. A walk to ore seen below, begun at Y 50 or above, counts as on top even as it goes down into a cave. That is why the table gives the any-Y reading too.

**The 15, with the way each was in when its first foe came** (its last kit step before the trouble). The cell count is from its kept box at the **death spot**, not at the first meeting ([open15.py](overworld-beginnings/open15.py)): air of the 7×5×7 cells around it, and the longest open straight line out.
- **Own dig, 3:**
  - e40c20 202 Kindred, zombies at light 0, Y 19: shut in (37 air, line 3). It was met in its own tunnel.
  - e40c19 202 Sol (zombie, light 2, Y 31) and e40c19 707 Sol died in the open (150 and 217 air): out of their dig by then.
- **Open cave, 2:** e40c19 202 Sol (skeleton, light 0, Y 27) and e40c20 606 Sol, in the open.
- **On top or on the way down, 8:**
  - 5 were walking to ore they had seen below: e40c18 202 Echo, e40c18 8675309 Echo, e40c19 707 Echo, e40c20 202 Sol, e40c20 303 Sol. Their first foes were a zombie at Y 45, a spider at Y 39 and a zombie at Y 13, all at light 0 or 1.
  - 3 were going up or across for logs.
  - All but one died in open ground (one has no kept moment).
- **The rest, 2:** e40c18 20261030 Kindred was shut in (mining stone); e40c18 505 Kindred was digging to a cave.

**THE MARK: not met.**
- **The open cave holds 2 of the 15** (7 at any Y), against 8 needed.
- **Deaths an hour:** the cave's rate is 3.1 times the own dig's (5.7 at any Y). That part is met, but on 2 deaths.
- **Iron an hour:** the own dig brings 0.37 of the cave's iron an hour (0.56 at any Y), against 0.6 needed.

So no outline. **The kit-iron group rests with its table.**
- **What would bring it back:** over the next ten full games, a later life with no armour at its kit's steps dies 0.56 times an hour or more, with 8 deaths or more.
- **A kit put by while the player is well off** (F-25c4gl, counted twice) is not taken up again.

### A smaller one: "a weapon first" after a death

**6 deaths in 5 games** (climbing toward the surface for logs 4, at the surface 2), every one in a later life with no weapon:
- F-25c6k11's "one first" is the rule they were on;
- under the mark's eight, so it stays in the table.

## Closed, not reopened

F-25c4hy's cut climbs out of the water; F-25c6k35 (two or more, below ground); F-25c6k41; "second deaths soon after waking".

## How to run it again

From [overworld-beginnings/](overworld-beginnings/), with each run's consoles as `<run>/<seed>/console.txt` (or `<run>/<artifact>/<seed>/console.txt`), and RUNNER 2's three `deaths.csv`:

```
python3 begin.py <e40c18 run> <e40c19 run> <e40c20 run> e40c18.csv e40c19.csv e40c20-deaths.csv
python3 groups.py
python3 hours.py <e40c18 run> <e40c19 run> <e40c20 run>
python3 kit20.py
python3 split.py <e40c18 run> <e40c19 run> <e40c20 run> [--any-y]
python3 open15.py
```
