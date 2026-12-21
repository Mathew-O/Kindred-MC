# e40c10-5de0ed6: runner notes (rung c probe, ten seeds, with the exit criteria)

Date: 2026-12-21 (run 2026-12-21)
Agent / branch: Claude RUNNER 2 / `claude/e40c10-5de0ed6-1221`
Status: a rung c batch on main 5de0ed68, all ten seeds. There is no code change and no release gate. This batch measures
where rung c stands, not a change.

## Setup
- **Build:** main 5de0ed68, 2026-12-21, built here and passed by `--jar` (sha256
  b8371d0a7ffccbc2e12ecbf45c361b63eed717ec6cfe5f75db2c210a81a68486).
- **Protocol:** e40c8's settings: `goal=dragon; ticks=288000`, earned, strategist off, two at a time, replays on,
  run.py at 4e17f917.
- **Kept worlds:** `--keep-world` was on for all ten at the lead's word. The worlds stay local (823 MB in all), with a
  disk check after each pair. Free space never went under 39 GB.
- **Completion:** 10 of 10 exit 0, 288,000 ticks each, each seed one uninterrupted run, with no hung stop and no error.
- **Consoles and eval-results:** on `claude/corpus-data-e40c10-consoles-1221` (0f1f1e3a). The eval-results are also
  here.
- **Scoring:** main's score.py with `--no-metrics`, over the ten seeds.

## Cuts: environment, not engine results

| Pair | When | Cause | Counted |
| --- | --- | --- | --- |
| 4 (505, 606) | 12-21, started 11:39:28, cut at about 11:41 | the container restarted (an account usage-limit stop) | no; re-run whole from 12:22:41 on the same jar and run.py |

The cut folders were moved out of the run and kept apart locally. Nothing from them is counted. Pair 3 (31102026, 404)
exited 0 at 11:39:28, before the stop.

## The exit criteria (ten seeds)

Stuck time is team stuck minutes over the run's 240 game minutes, as in e40c8 and e40c9.

| Criterion (bar) | e40c8-2933f74 (ten seeds) | e40c10-5de0ed6 (ten seeds) |
| --- | --- | --- |
| Seeds with stuck time under a tenth of the run (7 of 10) | 8 of 10: pass | 7 of 10: pass (303 71.2%, 707 41.2%, 505 23.8% over) |
| Median deaths a game hour (≤ 0.5) | 0.75: fail | 0.625: fail |
| Median first iron pickaxe, game minutes (< 30) | 18.75: pass | 18.8: pass |
| Lit portals (7 of 10) | 10 of 10: pass | 10 of 10: pass |
| The batch | fail (deaths) | fail (deaths) |

The Nether was entered on 5 of 10 seeds (e40c8: 3 of 10). No seed got a blaze rod.

## Per seed

| Seed | Rung a (iron pickaxe, min) | Rung b (portal lit, min) | Rung c | Stuck (team min, % of 240) | Deaths (a game hour) |
| --- | --- | --- | --- | --- | --- |
| 101 | 18.7 | 40.7 | the Nether (50.8 min); no fortress | 0, 0.0% | 3 (0.75) |
| 202 | 16.4 | 69.7 | the Nether (133.3 min); no fortress | 3, 1.2% | 2 (0.5) |
| 20261030 | 19.9 | 65.9 | no Nether | 6, 2.5% | 4 (1.0) |
| 303 | 31.5 | 41.6 | the Nether (98.0 min); blazes looked for about a fortress, 3 blaze fights, 0 rods | 171, 71.2% | 2 (0.5) |
| 31102026 | 29.5 | 61.6 | no Nether | 3, 1.2% | 1 (0.25) |
| 404 | 16.9 | 31.5 | no Nether | 6, 2.5% | 3 (0.75) |
| 505 | 18.9 | 40.7 | the Nether (149.9 min); no fortress | 57, 23.8% | 1 (0.25) |
| 606 | 16.8 | 65.6 | the Nether (70.9 min); no fortress | 9, 3.8% | 4 (1.0) |
| 707 | 22.8 | 29.1 | no Nether | 99, 41.2% | 3 (0.75) |
| 8675309 | 16.2 | 58.7 | no Nether | 3, 1.2% | 1 (0.25) |

- **The stuck time over the bar is slice (a)'s walk into a lit portal (F-25c6k3), chained a clock at a time.**
  - 303: 61 "leg made no headway: the walk to the portal" lines at -211, 72, 62..63, best 1.0 to 2.4 off. These come
    with the set-asides "Make a way to the portal: walk on" (Kindred 108, Echo 107) and "no way on from here: Climb to
    find another way" (Echo 80, Kindred 67).
  - 707: 36 such lines, 28 of them Echo's at 173, 65, 46, best 1.7 to 2.4 off.
  - 505: 8 such lines.
  - That walk has no set-aside, so it is F-25c6r's (NETHER LAVA), as in e40c9.
  - An offline read of 303's kept world (region files only, diagnosis only) finds the frame raised: the lowest portal
    cell is 1 to 3 blocks above the floor beside it.
- **F-25c6k3's set-asides:**
  - fortress 0, blaze 0, spawner 0;
  - enderman 1 (606, slice d's first live set-aside; below);
  - latched stuck minutes (`legLatchedMinutes`, slice e) 0.0 on all ten;
  - hoglin deaths 0 and edge deaths 0.
- **606: the pearl pick offers a fight its own guard refuses (filed as F-25c6k3i).**
  - In the Nether, hunting a fortress, Echo logged 7,251 "fight starts with enderman" lines: 6,862 at health 2.2 and
    385 at 4.2, all at food 15 and saturation 0.0.
  - 7,247 of them were cancelled at once: "native_fight CANCELLED: Badly hurt; break off the fight [Fight enderman]".
  - This ran from console 12:41:22 (line 31835) to 13:37:08 (line 88617), about 56 wall-clock minutes.
  - It ended at line 88618, "Echo leg made no headway: the fight for ender pearls, -, 3602 ticks, best -2.0 off
    (F-25c6k3)", and line 88619, "Echo sets aside 2 enderman(s) it could not get at: no headway in the fight for ender
    pearls; looks elsewhere (F-25c6k3)".
  - Food 15 gives no natural regeneration, so eating to 18 or more was the way out.
  - "best -2.0 off" is the fight's gains (two blows to a new low) printed as a distance. It is a log-only follow-up.
- **505: the fill-a-bucket step leaves water it is standing in to look for water (filed as F-25c4dz).**
  - Echo logged 6,149 "Iron: Fill a bucket with water" goal lines, all in the overworld (0 after its Nether entry),
    from console 12:34:17 (line 17434) to 13:14:03 (line 59703), about 40 wall-clock minutes. One fill came at the
    end, at -80, 62, 48.
  - The first climb-out line (line 20928, 12:37:02): "Echo goal at -88 25 19: Iron: Fill a bucket with water - Climb
    toward the surface for water: out from under the water: clear -89, 26, 19". It came straight after "Echo way up:
    depth 44 from its way in at -88, 25, 19; the staircase first (F-22c135)".
  - The kept world (end of run; region r.-1.0.mca read offline, diagnosis only), column x -88, z 19, going up:
    - y 24: stone; y 25: torch; y 26: air; y 27: stone;
    - y 28 to 52: source water;
    - y 53: diorite.
  - So Echo was one stone block under 25 blocks of source water.
- **Other churn read from the consoles' second halves (not filed):**
  - 31102026: Kindred's "Wood: Gather logs for sticks" (800 lines) after its iron pickaxe.
  - 404: End: Prepare's "Gather 48 blocks for the Nether trip" (Echo 1,113) and "Gather 12 food" (Sol 347), with
    WAITING lines showing HUNT with no task.
  - 8675309: Kindred's "Iron: Cast the portal frame from lava and water" (3,690) after its portal was lit.
- **Deaths by cause, all seeds:** zombie 8, skeleton 5, lava 3, magma cube 2, creeper 2, suffocation 1, wolf 1,
  blaze 1, spider 1.
  - By kind (F-26c): cornered 9, other 5, starving with a mob near 4, lava 3, dark melee 3.
  - The death bar is what fails, as in e40c8. On 606, three of the four deaths are Sol's in one night (ticks 68,134
    to 70,131: creeper, spider, skeleton; the last two at armour 0).
