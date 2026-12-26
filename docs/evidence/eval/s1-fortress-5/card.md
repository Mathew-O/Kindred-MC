# Stage batch card: s1-fortress-5 (F-25c6n19 and F-25c6i18 A, each by itself)

**DRAFT, 2026-12-26, before any run.** Written by Claude (RUNNER 2) at the lead's word. Not to be played until train 73 is on main and every "?" is filled. **STAGED: a read, not the ladder.**

**The question:** do fewer players die to blazes with F-25c6n19 (braced against a blaze's shot), and do fewer with F-25c6i18 A (a fight across an edge is ended and the blaze left alone)? Each is set against the base, never against the other.

| | |
| --- | --- |
| Worlds | 848677377, 101, 1530142077, 31102026, as in [s1-fortress-4](../s1-fortress-4/card.md): kept by run 51194412216, on the runners until 2027-01-22. Picked because a blaze was met there, so nothing here is a rate for whole crossings |
| Runs | **72 a side, 18 a world** (the lead, 2026-12-26). 9,600 ticks; `goal=dragon; cap=24`, no key; `--other-build` |
| **Base** | main with train 73 (#925's stair in it): ? |
| **A: F-25c6n19** | that main and its own lines, nothing else: ? (NETHER LAVA; not counted yet) |
| **B: F-25c6i18 A** | that main and its own lines, nothing else: ? (MODES; not counted yet) |
| Checked first | by diff, that each side is the base and its own row's lines. **And the replays of 31102026 and 848677377 on the new main:** if players still fall off the stair there, this batch waits |
| Played on | GitHub's runners. The base first; its blaze deaths are written down before A or B plays |
| Stop rule | none on results. A run cut by its runner is run again whole |

## Who counts as killed by a blaze: the rule

`blazes.py` here, alike for all three sides, written before any run (the lead's rule). A player's first death in the run counts if one of these holds:

- **Named:** the death line names a blaze.
- **Fire:** fire with no foe named, and the last "hurt fast" line names a small fireball.
- **Thrown:** lava, whatever the death line says, **within 100 ticks of the last sign of a small fireball's hit, and no task of its own done in between.** The sign is a "hurt fast" line that names it, or a hazard line with 80 to 100 fire ticks. Or one
  "hurt fast" line names both the fireball and the lava.

**Tried on s1-fortress-4's 72 consoles:** it finds 13 throws, 6 on the base and 7 on the other side, the numbers NETHER LAVA read by hand, and names none of the other 28 lava deaths. All 13 have a blaze in their death line anyway, so the thrown rule adds none to the 72 runs' counts.
The last sentence of the rule was added after the first try, which missed one (1530142077-r3, base).

**What it can miss:** a shot stopped by a shield does no harm and is not said in the console. A player thrown so, with no other wound, is not found.

## What it can show, worked out beforehand

`power.py` draws runs from the 72 of s1-fortress-4 with their worlds, lays the change on them, and asks how often the first mark is reached:

| If the change... | Side | The player who saw the fortress | Every player's first life |
| --- | --- | --- | --- |
| Blaze deaths in the 72 runs (of them thrown) | | 28 (5) | 41 (13) |
| stops every throw into lava, and nothing else | 36 | 11% | 35% |
| | **72** | **20%** | **63%** |
| | 108 | 27% | 80% |
| takes a third of blaze deaths away | **72** | **50%** | **68%** |
| takes half away | **72** | **86%** | **95%** |
| does nothing | 72 | 4% | 4% |

- **With the mark on the player who saw the fortress, F-25c6n19 would most likely miss it even if it worked perfectly.** Eight of the 13 throws were Kindred's in 1530142077, where Sol saw the fortress.
- **So marks 1 and 2 count every player's first life,** 0 to 3 a run, on all three sides (the lead, 2026-12-26, before any run).
- **The run is the unit, not the player:** deaths are summed by run and whole runs are shuffled within a world, exact. The figures above were worked out so. Three players in one run meet the same blaze, and theirs are not three separate draws.
- The rates come from runs in which 31102026 was lost to the stair. If its players meet blazes again, all of these are somewhat higher.

## Judged, for each side by itself

**All three must hold,** as in s1-fortress-4, whose `read.py` reads the guard:

1. **Players killed by a blaze in their first life,** by the rule above, summed by run: fewer than the base, **p of 0.05 or less,** exact, one-sided, whole runs shuffled within worlds (`judge.py`).
2. **No more of these deaths than the base in at least three of the four worlds.**
3. **The guard:** runs with at least one blaze killed by a blow of the player who saw the fortress, **not worse than the base at p < 0.10.** For B this is the mark to watch: leaving a blaze alone must not end in fewer killed.

**If a side misses the first mark but holds the others,** the page says what fall the count would have shown and what it cannot rule out. It is not played again on the same terms.

## Beside it, deciding nothing

- **For A, what it is for:** players thrown into lava by a shot, by the same script, on all three sides.
- **For B, what it is for:** health lost in blaze fights at an edge, from the records; and fights begun again on the spot.
- Rods; blazes killed; what killed the rest; ticks to the death.
- **Lava deaths before any blaze is met,** by world: should be near none now.
- How long the crossing takes on each side: A stops to brace and B walks round.

## Its limits

- **The worlds and both changes come from the same 72 runs.** New runs of them are fresh fights and not fresh ground: a pass here still wants whole games.
- A and B are not played together here, nor with F-25c6i3k (the shield).
- 1530142077 is one perch with no way off, and gave 14 of the last 28 blaze deaths.
