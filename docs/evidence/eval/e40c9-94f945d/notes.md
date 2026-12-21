# e40c9-94f945d: runner notes (rung c probe, four seeds, stopped)

Date: 2026-12-21 (run 2026-12-21)
Agent / branch: Claude RUNNER 2 / `claude/e40c9-94f945d-1221`
Status: a rung c probe on main 94f945d9 (F-25c6k3 slices a to c, with slice e's latched stuck time), four seeds of ten.
No code change, no release gate, no verdict: the other six seeds were stopped at the lead's word, to run on a later main
as the next iteration. It measures where rung c stands, not a change.

## Setup
- **Build:** main 94f945d9, 2026-12-21, built here and passed by `--jar` (sha256
  a3037fbd6b2bd8e73c7bf92cf624bf751d4adaaab2851155ed8c30ee7da77d19).
- **Protocol:** e40c8's: `goal=dragon; ticks=288000`, earned, strategist off, two at a time, replays on, run.py at
  4e17f917. No `--keep-world`.
- **Completion:** pairs 1 (101, 202) and 2 (20261030, 303), 4 of 4 exit 0, 288,000 ticks each (4,581 s, 5,086 s, 4,713 s
  and 5,013 s), each seed one uninterrupted run.
- **Consoles and eval-results:** on `claude/corpus-data-e40c9-consoles-1221` (42e6d3f4); the eval-results also here.
- **Scoring:** score.py `--no-metrics` (main's) on the four seeds.

## Cuts and stops: environment and the lead's word, not engine results

| Pair | When | Cause | Counted |
| --- | --- | --- | --- |
| 3 (31102026, 404) | 12-21, started 05:46, its consoles end 05:53 | the container restarted (an account usage-limit stop) | no |
| 3 again | 12-21, 07:24 to 07:25 | stopped at the lead's word: the remaining seeds run on a later main | no |

The cut and stopped folders were moved out of the run (kept apart locally); nothing from them is counted. Pairs 4 (505,
606) and 5 (707, 8675309) did not run on this build.

## The exit criteria (four seeds; the bar is ten)

| Criterion (bar) | e40c8-2933f74 (ten seeds) | e40c9-94f945d (four) |
| --- | --- | --- |
| Seeds with stuck fraction under 0.1 (7 of 10) | 8 of 10: pass | 2 of 4 (101 26.2%, 303 30.0% over) |
| Median deaths a game hour (≤ 0.5) | 0.75: fail | 1.25 |
| Median first iron pickaxe, game minutes (< 30) | 18.75: pass | 33.0 |
| Lit portals (7 of 10) | 10 of 10: pass | 4 of 4 |
| The batch | fail (deaths) | not judged: four seeds |

## Per seed

| Seed | Rung a (iron pickaxe, min) | Rung b (portal lit, min) | Rung c | Stuck (team min, % of 240) | Deaths (a game hour) |
| --- | --- | --- | --- | --- | --- |
| 101 | 25.9 | 73.8 | no Nether | 63, 26.2% (Echo 54 min, 18 spells) | 0 (0.0) |
| 202 | 41.4 | 105.9 | the Nether (Sol, 175.7 min); no fortress, 0 rods | 12, 5.0% | 5 (1.25) |
| 20261030 | 18.6 | 63.7 | no Nether | 15, 6.2% | 5 (1.25) |
| 303 | 40.1 | 95.9 | no Nether | 72, 30.0% | 11 (2.75) |

- **303's stuck time is mostly slice (a)'s clock, now counted.** Sol logged 21 "leg made no headway: the walk to the
  portal … (F-25c6k3)" spells, at best 1.4 to 5.1 off (12 at 1.7): within reach of its portal and never stepping in,
  spell after spell, where e40c8 counted none (its watchdog was off in the leg). The walk into a portal within reach
  has no set-aside, unlike slices (c) and (d), so it chains a spell a clock. Stuck time across F-25c6k3 is not like for
  like (E-40).
- **The Nether:** one crossing in four, Sol on 202 at 175.7 min, killed by a piglin ("Back off from piglin").
- **F-25c6k3's set-asides:** fortress 0, blaze 0, enderman 0 (no fortress reached, no blaze fought); no rod or pearl
  hunt left with no mob; latched stuck minutes (`legLatchedMinutes`, slice e) 0.0 on all four; hoglin deaths 0.
- **Deaths by cause, all seeds:** skeleton 7, cave spider 4, zombie 3, witch 2, creeper 2, fall 1, piglin 1, lava 1.
  By kind (F-26c): cornered 11, other 5, starving with a mob near 2, lava 1, fall 1, dark melee 1.
