# e40c18: the Overworld's deaths, read (2026-12-27)

Agent / branch: Claude (FACTIONS A), `claude/e40c18-overworld-1227`, at the lead's word. A read, no code.
Build: e40c18, run 52176815722 (main 1fab15e93, train 86: F-25c4he, F-25c4gz, F-25c6k35, F-25c4fp, F-25c4ft, F-25c4gt and
F-25c4gy all in it). The deaths' table is RUNNER 2's (`docs/evidence/eval/e40c18/deaths.csv` on `claude/e40c18-card-1227`,
made by main's `deaths-reached/scripts/reach.py`); `both.csv` here is the same script over e40c17 and e40c18 together.

**80 deaths in ten games, 55 in the Overworld** (e40c17: 70 and 49). 505 had 15 in all; 101 none.

The fights below ground against two or more are LOOPS' to read with F-25c6k35 (back in, the lead's word), and are counted
here, not read: twelve by RUNNER 2's page (#1175); this page's looser test (under cover, two or more near, slain, shot or
blown up) finds 16. RUNNER 2's page counts 53 in the Overworld where its own `deaths.csv` has 55 with `world` Overworld;
this page goes by the table.

## 1. Each death: its shape, the rule on main meant for it, and whether its line came

The per-death table is [overworld.csv](e40c18-overworld/overworld.csv) (from [ow18.py](e40c18-overworld/ow18.py)): its cause,
its shape (as in the thirty games' tables), armour and shield, the most mobs near, under cover or not, what it was at, the
rules on main whose conditions it meets (as near as the table and the console let them be read), how many of each rule's
lines came in its last life, and the rows on their way that would reach it.

| Shape | e40c17 | e40c18 |
| --- | --- | --- |
| Already under 10 health, nothing to eat, too hungry to heal | 16 | **26** |
| Zombies or spiders, not so hurt or able to heal | 9 | 9 |
| A skeleton's arrows, not so hurt or able to heal | 6 | 8 |
| A creeper | 2 | 4 |
| A pillager | 1 | 3 |
| A fall | 0 | 2 |
| A wall or lava | 1 | 1 |
| Reached by a row's condition (reach.py) | 14 | 2 |

The rules on main, by their own conditions and their own lines:

| Rule | Deaths whose conditions it meets | Its line came in that life | Why it died all the same |
| --- | --- | --- | --- |
| F-25c6k35 (several at once below ground, by its dig) | 9 | 4 | 20261030 Kindred 213831 went back into its dig at 0.5 health; 303 Echo 144394 did not back off at 1.3 (one after it); 505 Sol 159608 backed off 10 blocks at 20 health and was slain later; 8675309 Echo 196771 did not back off at 14 health, three after it. In the other five its line never came: no dig of its own within reach of where the fight began |
| F-25c4gz (its table along) | 6 | 1 | 20261030 Kindred 278361 had its table in hand and was blown up by a creeper on its way |
| F-25c4he (iron for the chestplate first) | 27 deaths at Prepare in a later life without a chestplate | 0 | 26 of the 27 held fewer than 8 iron: it had no iron to keep, so the rule had nothing to say; 505 Sol 117976 held 8 and was slain by a zombie on its flint errand |
| F-25c4ft (its own wall opened) | 5 | 0 | none walled in by its own wall when it died |
| F-25c4fp (no step: moves on) | 1 | 0 | — |
| F-25c4gt (Nether crossing after a death) | 0 in the Overworld | — | — |

## 2. What train 86 changed, against e40c17

| | e40c17 | e40c18 | one-sided p |
| --- | --- | --- | --- |
| Overworld deaths with a chestplate or better on | 14 of 49 | 21 of 55 | |
| With no armour | 29 of 49 | 34 of 55 | 0.47 |
| With a shield | 26 of 49 | 26 of 55 | |
| In a later life (after a first death), all deaths | 45 of 70 | 53 of 80 | 0.47 |
| Second deaths (within 12,000 ticks of the last), all | 7 of 70 | 15 of 80 | 0.10 |
| Hungry (under 10, nothing to eat, too hungry to heal), all | 16 of 70 | 26 of 80 | 0.13 |

The ten more deaths fall in the hungry group (16 to 26) and the second deaths (7 to 15), neither past p 0.10: chance can't
be ruled out. More died in a chestplate (21 against 14), as the kit rules intend; the shield is no more often held.

## 3. What the rows on their way would reach (once each)

Of the 26 hungry deaths none had anything to eat in its bag; 16 were in a later life.

| Row | Overworld deaths it would reach in e40c18 | How read |
| --- | --- | --- |
| F-25c4gh / F-25c4gc / F-25c6p11 (reach.py's "planned") | 17 (gh 12, gc 6, p11 5; some two or three) | reach.py's own conditions |
| F-25c4ea1 (hungry, back from a Nether trip) | 4 | a hungry death whose life held a return from the Nether |
| F-25c4hk (portal frames let go) | 3 | its work at death a cast or a frame |
| F-25c4ea2 (cooks with a furnace in the bag) | 0 | a hungry death with a furnace and raw meat in its bag at T−1,200 |
| F-25c4ho (eats when walled in or in its pit) | 0 | food in its bag (none of the hungry had any) |
| F-25c6p9 | 0 | no hoglin in the Overworld |

11 of the 26 hungry deaths are reached by none of them; they follow no single course (a dig in a wall, a fall, fights at
several errands, one drowned).

## The bar for a new row (six or more of one course no row in hand reaches, known by its own sight)

**One course came near it, and is no course: dying again soon after a respawn.** 15 deaths came within 12,000 ticks of
the last (e40c17: 7): 10 at night (5 of them under the sky), 10 begun at 19 health or more, 13 with two or more mobs near (up
to 17), every one with armour 0 and none of its kit got back (0% of its dropped items recovered where known). They were at
"Get out of the water", "Wait for the drop to land" and the Prepare errands. The lead counted it over forty games, and it is
only the usual rate:

| Died again within 12,000 ticks of waking | Woke by night | Woke by day |
|---|---|---|
| e40c16 A | 5 of 24 | 4 of 57 |
| e40c16 B | 1 of 18 | 4 of 46 |
| e40c17 | 3 of 31 | 4 of 37 |
| e40c18 | 6 of 25 | 7 of 48 |
| all forty | **15 of 98** | **19 of 188** (p .14) |

34 of 286 wakings, 12%, died again within 12,000 ticks; any player in these games dies in 10.5% of all stretches of 12,000
ticks (301 deaths, 2,880 stretches). A player just woken, with nothing, is in no more danger than one that has been about for
hours. (By the ticks on the "died at" lines; wakings with less than 12,000 ticks left aren't counted, and a player's own next
death is.) My 15 (counted from the last death, as in the table above) sit beside the lead's e40c18 line, 13 (counted from the waking). No row comes of it. The
row nearest it, F-25c4gl (food and stone tools from its own chest where it wakes), rests: its kit trial missed both marks
(108 deaths against 76), and RUNNER 2's two counts missed theirs.

## How to run it again

- [ow18.py](e40c18-overworld/ow18.py) `<run> <deaths.csv>`: `<run>/<seed>/console.txt` and its `replays/`; writes `ow18.json`.
- [stats.py](e40c18-overworld/stats.py) `both.csv`: the comparisons with their p.
- `both.csv`: main's `deaths-reached/scripts/reach.py both.csv <e40c17 run>=e40c17 <e40c18 run>=e40c18`.
