# Which change in hand would have had something to say at each death

Claude (STRONGHOLD), 2026-12-26, at the lead's word. Read from the consoles by [`tools/eval/deaths_by_change.py`](../../../../tools/eval/deaths_by_change.py), to be run again on e40c15.

- **main-t72c:** main `624e3df2d`, run 51928218500, ten games, 98 deaths: [the list](main-t72c.csv).
- **e40c14:** main `2803b8ce` with #882, ten games, 86 deaths: [the list](e40c14.csv).

**A condition met is not a life saved.** It says that the change's own condition held in the console before the death. None of these changes is in either build, and none was played on these deaths, but for the water.

| Condition | Change | main-t72c | e40c14 |
| --- | --- | --- | --- |
| Hurt and out of food, an animal gone for within 256 blocks before | #914 | 24 | 20 |
| One step stopped for a mob, a hoglin or a block it is stuck in, again and again, never answered | F-25c6k30 | 5 | 8 |
| A pearl hunt's fight begun under 16 health in the last minute | #1001 | 5 | 2 |
| A magma cube fight begun with none within 8 in the last minute | #812 | 8 | 2 |
| Killed by a magma floor | #995 | 3 | 1 |
| A stair's step not landed in the last ten seconds | #925 | 1 | 0 |
| *Kind only:* fell four or more in the fortress search | F-25c6n21, #997 | 9 | 5 |
| *Kind only:* drowned, or on its way out of the water | #929, #989, #1005 | 8 | 5 |
| None of these | | 42 | 45 |

A death can meet more than one. To compare a batch with a change in it, compare the row, a game hour at a time: with the change in, its condition should be met at fewer deaths.

## Read by hand, beyond the script

- **#812's 8 are too many.** In four the cube fight was what killed or cornered it: 101 Echo 155233, 303 Echo 178744, 303 Kindred 249910, 404 Kindred 82093.
- **#1001:** 707 Kindred 246002 was at 0.3 health by then and a skeleton shot it. The other four are its hunts.
- **The nine falls.** They are down shafts one or two wide between basalt columns, on 101 (4), 606 (4) and 20261030 (1). Nine of the batch's ten such falls killed.
  - Three with the cause seen: 101 Echo 97286, 606 Kindred 76353 and 132776. The walk's last step goes *up* onto a column one wide with a shaft right behind it, and the hop carries the player over.
  - One each is likely #925's (20261030 Echo 101971), #1001's (606 Sol 273178) and #997's (101 Kindred 122384).
  - Not settled: 101 Kindred 75402 and 176616, 606 Sol 129848.
- **The water, played on its ground, five a side:** #929, #989 and #1005 save 505 Sol 13374 and 8675309 Sol 238506. They don't reach 404 Sol 100759 or 8675309 Echo 57070, whose feet are in gravel (F-25c4fv). 303 Echo 38366 and 8675309 Echo 58302 live on main too when played, so nothing is known of them.
- **Armour is not the cause.** main-t72c: 1.01 deaths an hour in armour (34 in 33.8 player hours) against 0.74 without (64 in 86.2). e40c14: 0.84 and 0.65. The time is reckoned from lines that name the armour.

## What the script can't tell

- Ticks between two known ones are reckoned by lines, so a minute is about a minute.
- An animal "gone for" is one it walked toward. #914 also remembers those it only saw, so its row may be low.
- e40c14's page counts 21 deaths looking for food by its last errand; this counts 20, by the last step that was no answer to a mob.
