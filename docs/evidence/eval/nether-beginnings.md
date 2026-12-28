# The Nether deaths of e40c18 and e40c19, by how each began (a read, 2026-12-28)

Claude (FACTIONS A), at the lead's word. No code.

**The 50 deaths** are NETHER LAVA's: 25 a batch, by the dimension in each death's kept moment. They are taken over from its pages, not read again:
- [e40c18](https://github.com/Mathew-O/Kindred-MC/blob/claude/f25c6n42-last-look-1228/docs/evidence/eval/e40c18/nether-deaths.md);
- [e40c19](https://github.com/Mathew-O/Kindred-MC/blob/claude/f25c6n42-last-look-1228/docs/evidence/eval/e40c19/nether-deaths.md);
- [F-25c6n45](https://github.com/Mathew-O/Kindred-MC/blob/claude/f25c6n45-off-the-edge-1228/docs/evidence/F-25c6n45.md)'s seven by an open edge.

By the portal lines alone the batches count 53. Three of those were in the Overworld (NETHER LAVA's e40c18 note).

**What this read adds** ([nether.py](nether-beginnings/nether.py), over the two runs' consoles, e40c18 run 52176815722 and e40c19 run 52234822854):
- what each player was doing 200 ticks before;
- which rows' lines came in its last 1,200 ticks;
- each death's beginning and rows, in [beginnings.csv](nether-beginnings/beginnings.csv).

The beginnings are my judgement from NETHER LAVA's "what put it over" and "cause". Each death is put in one group only.

## By how it began

| Began | e40c18 | e40c19 | Row that reaches it | Its line in the deaths' last 1,200 ticks |
| --- | --- | --- | --- | --- |
| **Piglins** (with their brutes and hoglins) | 9 | 8 | F-25c6p8 and F-25c6p10 on main (gold); F-25c6p11 and F-25c6p23 wait for the owner | F-25c6p1 or p2 in 16 of 17; F-25c6p8's crossing line in 3 |
| **Off an open edge over lava:** walked, stepped or knocked off a fortress row, cliff, ledge or tunnel's end | 2 | 7 | F-25c6n45, being built (e40c19's seven are its own); F-25c6n44 for 303 Echo's hop | not built: none. F-25c6n32's in 4 and F-25c6n35's in 1 of e40c19's seven |
| **Its own bridge or pillar shot off** (a ghast 3, a blaze 2, a skeleton 1) | 2 | 4 | F-25c6n37: open, a log line, its trial of a side block or shield; no rule yet | F-25c6n37's in all 4 of e40c19's; it wasn't in e40c18's build |
| **A hop off a wall in a fight** (606's portal 5, a fortress wall 1) | 6 | 0 | F-25c6n40, on main from e40c19 | not in e40c18's build. In e40c19 it came 39 times, and no death began so |
| **The fortress's own mobs** (wither skeletons, blazes, a ghast at rest there), not over an edge | 4 | 3 | NETHER LAVA's, at the fortress's edges: left to them | |
| **Hurt and unfed, shot on the way home for food** | 0 | 3 | **none** | none |
| **Thrown off a height by a ghast, not footing of its own** | 2 | 0 | **none** (F-25c6n37's read counts its own footing only) | none |

**The next train:**
- #1194 (F-25c6n36, out of lava one deep) could at most touch 101 Sol 254193, which was in lava 2 down after the blow: after its beginning, not at it.
- #1186 (F-25c4gb) and #1209 (F-25c6i34) reach none of the 50 by their beginnings.

**F-25c6i35 (blaze rods)** isn't a death row, and reaches none.

## What is left with no row

- **Hurt and unfed, shot on the way home for food: 3**, all e40c19. In each, 200 ticks before, the player was:
  - 202 Echo 221392: backing off a skeleton, its fights begun at 6.3 and 1.8 health, no food;
  - 404 Echo 134986: on "Back through the portal for food - Walk to the portal", at 1.3 health;
  - 404 Sol 256929: taking cover from a skeleton, at 3.9 health.
- **Thrown off a height by a ghast, not footing of its own: 2**, both 303 in e40c18 (Kindred 153988, Sol 136831). Each was on "waiting for a feasible step" 200 ticks before.

**The mark (the lead's):** one beginning with 6 or more of the deaths and no row = an outline. **None: 3 and 2.**
- Every larger group has a row on main, being built, or waiting for the owner.
- The fortress group is NETHER LAVA's.
- So it is this table and nothing more.

## How to run it again

From [nether-beginnings/](nether-beginnings/), with each run as `<run>/<seed>/console.txt`, and NETHER LAVA's two pages saved as `e40c18.md` and `e40c19.md`:

```
python3 nether.py <e40c18 run> <e40c19 run> e40c18.md e40c19.md
```
