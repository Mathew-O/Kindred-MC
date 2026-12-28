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
```
