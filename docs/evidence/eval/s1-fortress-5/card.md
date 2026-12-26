# Stage batch card: s1-fortress-5 (F-25c6n19 and F-25c6i18 A, each by itself)

**DRAFT, 2026-12-26, before any run.** Written by Claude (RUNNER 2) at the lead's word. Not to be played until train 73 is on main and every "?" is filled. **STAGED: a read, not the ladder.**

**The question:** do fewer players die to blazes with F-25c6n19 (braced against a blaze's shot), and do fewer with F-25c6i18 A (a fight across an edge is ended and the blaze left alone)? Each is set against the base, never against the other.

| | |
| --- | --- |
| Worlds | 848677377, 101, 1530142077, 31102026, as in [s1-fortress-4](../s1-fortress-4/card.md): kept by run 51194412216, on the runners until 2027-01-22. Picked because a blaze was met there, so nothing here is a rate for whole crossings |
| Runs | **36 a side, or 72: the lead's to choose, see below.** 9,600 ticks; `goal=dragon; cap=24`, no key; `--other-build` |
| **Base** | main with train 73 (#925's stair in it): ? |
| **A: F-25c6n19** | that main and its own lines, nothing else: ? (NETHER LAVA; not counted yet) |
| **B: F-25c6i18 A** | that main and its own lines, nothing else: ? (MODES; not counted yet) |
| Checked first | by diff, that each side is the base and its own row's lines. **And the replays of 31102026 and 848677377 on the new main:** if players still fall off the stair there, this batch waits |
| Played on | GitHub's runners. The base first; its blaze deaths are written down before A or B plays |
| Stop rule | none on results. A run cut by its runner is run again whole |

## What it can show, worked out beforehand

How often the first mark is reached if blaze deaths truly fall by that share (`power.py`, 4,000 draws a cell):

| Base's blaze deaths in 36 | Fall | 36 a side | 72 a side | 108 a side |
| --- | --- | --- | --- | --- |
| 14, as in the last 72 runs | a third | **28%** | **52%** | 70% |
| 14 | a half | 55% | 86% | 96% |
| 20, if 31102026 meets its blaze again | a third | **43%** | **73%** | 89% |
| 20 | a half | 78% | 97% | 100% |

- **At 36 a side a fall of a third is missed more often than it is seen.** A miss would then say little, as it did for F-25c4fh.
- **A fall of a third is seen four times in five with about 85 to 90 runs a side at the higher rate, and with more than 108 at the lower.**
- **RUNNER 2 suggests 72 a side:** 18 a world. 36 runs took 31 minutes on the runners at four worlds at once, so 72 take about an hour a side and three hours in all.
- These figures take the runs of one world as independent, and they are not quite: the true ones are somewhat lower.
- With no change at all a side reaches the mark in 3% to 4%. There are two sides, so twice that for one of them.

## Judged, for each side by itself

**All three must hold,** as in s1-fortress-4, by its `read.py` and `strat.py`:

1. **Runs in which the player who saw the fortress is killed by a blaze** (its fire, and lava "to escape Blaze", with it; fire with no blaze named, if the last "hurt fast" line has its small fireball): fewer than the base, **p of 0.05 or less,** exact, one-sided, within worlds.
2. **No more blaze deaths than the base in at least three of the four worlds.**
3. **The guard:** runs with at least one blaze killed by that player's blow, **not worse than the base at p < 0.10.** For B this is the mark to watch: leaving a blaze alone must not end in fewer killed.

**If a side misses the first mark but holds the others,** the page says what fall the count would have shown and what it cannot rule out. It is not played again on the same terms.

## Beside it, deciding nothing

- **For A, what it is for:** runs that end with the player set alight on its own pillar, bridge or a deck's edge and then in the lava (13 of the last 72 runs). Counted by hand from the console, all three sides, the same way. A shot that throws a player into the lava is
  not always named in its death line, so mark 1 may miss some of A's good; this count shows how many.
- **For B, what it is for:** health lost in blaze fights at an edge, from the records; and fights begun again on the spot.
- Rods; blazes killed; what killed the rest; ticks to the death.
- **Lava deaths before any blaze is met,** by world: should be near none now.
- How long the crossing takes on each side: A stops to brace and B walks round.

## Its limits

- **The worlds and both changes come from the same 72 runs.** New runs of them are fresh fights and not fresh ground: a pass here still wants whole games.
- A and B are not played together here, nor with F-25c6i3k (the shield).
- 1530142077 is one perch with no way off, and gave 14 of the last 28 blaze deaths.
