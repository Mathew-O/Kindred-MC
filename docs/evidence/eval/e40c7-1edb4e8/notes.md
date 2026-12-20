# e40c7-1edb4e8: runner notes (rung c probe, ten seeds)

Date: 2026-12-19 (run 2026-12-16 to 2026-12-19)
Agent / branch: Claude RUNNER 2 / `claude/e40c7-1edb4e8-1219`
Status: a rung c probe on iteration 32's build. No code change, no release gate. It measures where rung c stands, not a
change.

## Setup
- **Build:** main 1edb4e88, 2026-12-15, iteration 32's jar, passed by `--jar` (sha256 5bccbce5…c9aa25, in full
  5bccbce578d3414c1ce7ce390fce8e9732b13bf623e20c16f011582424c9aa25). The jar was checked unchanged before the last
  pairs ran. It carries #526, #535 and #537 over e40c6's 6f26bec3, with #502 (the portal return) and #511 (the return
  after the rods).
- **Main's CI on 1edb4e88 was red** (iteration 32's filing, run 49607928324): two native gametests. This probe is on
  that jar as built.
- **Protocol:** e40c4's: the ten seeds, `goal=dragon; ticks=288000`, earned, strategist off, two at a time, replays
  on, run.py at 174e0b3. No `--keep-world`, as for e40c5 and e40c6, so no worlds are kept.
- **Completion:** 10 of 10 exit 0, 288,000 ticks each. Each seed counted is one uninterrupted run.
- **Consoles and eval-results:** on `claude/corpus-data-e40c7-consoles-1216` (bba84c34), each console checked by
  sha256 before its local copy was removed. They were unpacked from there for these counts.
- **Scoring:** score.py (`--no-metrics`, on `claude/eval-blocked-1116`) on the ten consoles.

## Cuts: environment losses, not engine results
Six cuts, every one re-run whole from its pair's start on the same jar and run.py. A cut pair's folders were removed
before its re-run; nothing from a cut run is counted or stitched in.

| Pair | Cut at (UTC, last console write) | Cause | Re-run |
| --- | --- | --- | --- |
| 1 (101, 202) | 12-16, before 14:23 | a worker restart | 14:23:44 |
| 1 (101, 202) | 12-16, about 14:28 | the container restarted; the chain was found dead at 19:22 | 19:22:25, done 20:53 |
| 2 (20261030, 303) | 12-16, about 21:28 | container reclaimed during an account usage-limit stop, watcher expired | 12-17 00:23:30, done 01:43 |
| 3 (31102026, 404) | 12-17, about 02:28 | container reclaimed during an account usage-limit stop, watcher expired | 05:23:38, done 06:45 |
| 4 (505, 606) | 12-17, about 07:28 | container reclaimed during an account usage-limit stop (the weekly limit), watcher expired | 12-19 02:23:40, done 03:56 |
| 5 (707, 8675309) | 12-19, 04:28 | container reclaimed during an account usage-limit stop, watcher expired | 07:22:43, done 08:33 |

The pushes: pair 1 at 2f450ee0, 2 at 77386c7b, 3 at 672f4f48, 4 at 8b6e7e4a, 5 at bba84c34.

## Rung c's stages, against e40c4

| Seeds reaching | e40c4-b23acc0 (10 seeds) | e40c7-1edb4e8 (10 seeds) |
| --- | --- | --- |
| The iron pickaxe | 10 of 10 (median 18.35 min) | 10 of 10 (median 18.4 min) |
| Obsidian | 10 of 10 (median 52.6 min) | 10 of 10 (median 39.8 min) |
| A portal lit | 9 of 10 (median 56.8 min) | **10 of 10** (median 49.25 min) |
| The Nether | 6 of 10 | 6 of 10 (202, 20261030, 303, 31102026, 606, 8675309) |
| A fortress | reached on 2 (303, 31102026) | seen on 2 (202 Sol, 303 Kindred) |
| Blaze rods | 1 of 10 (31102026 Sol, 7 rods) | **0 of 10** |
| Pearls | none | 2 picked up (31102026 Kindred, in the Overworld's iron stage; 707 Echo, from an enderman) |
| A safe return | 0 | 0 |

The e40c4 column is its filing's. e40c4 kept worlds and e40c7 did not; the build differs by many merges. No paired
test was run, and none of these differences is claimed as a change.

The Nether's seeds changed: 202 entered (not in e40c4), and 404 did not (it did in e40c4).

## Deaths and stuck time
- **Deaths:** 0.62 a game hour [0.25 to 1.5], 27 in all: zombie 7, skeleton 6, lava 3, suffocation 2, fire 2,
  drowning 2, and one each to a slime, an enderman, a piglin, a spider and a magma cube.
- **8 of the 27 were in the Nether** (e40c4: none). Damage is taken there since #502, so a crossing can now end in a
  death:

| Seed | Player | Entered at tick | First Nether death at tick (after) | Cause |
| --- | --- | --- | --- | --- |
| 202 | Sol | 215,640 | 216,253 (613) | tried to swim in lava to escape a piglin |
| 20261030 | Sol | 67,280 | 76,061 (8,781) | slain by an enderman |
| 20261030 | Kindred | 61,080 | 84,596 (23,516) | went up in flames |
| 303 | Kindred | 69,960 | 94,970 (25,010) | tried to swim in lava |
| 31102026 | Sol | 90,380 | 98,137 (7,757) | slain by a piglin |
| 31102026 | Kindred | 221,260 | 228,046 (6,786) | tried to swim in lava |
| 606 | Sol | 52,880 | 55,606 (2,726) | slain by a magma cube |
| 8675309 | Sol | 61,080 | 78,928 (17,848) | burned to death |

  606 Echo entered at tick 76,860 and did not die in the Nether.
  The ticks are eval-result's; a console death line gives its own tick, which differs (202 Sol: 216,415).
- **Stuck spells:** 2 [0 to 9], 34 in all (e40c4: 9 [2 to 25], 97): busy-work loop 13, hole or pit 11, mining for a
  find 6, no walkable route 2, hemmed in 2. Stuck game minutes 6 [0 to 27].
- **ERROR lines:** 0 on every seed. **Blocks for reconciliation:** 0.

## In the Nether

### The fortress
- **Seen on two seeds,** by the console's "sees a fortress" line: 202 Sol at 18, 64, 89, and 303 Kindred at 26, 43, -92.
- **303 Kindred** spent its Nether time on "Look for blazes about the fortress" (1,131 goal lines: walk to it, make a
  way to and onto it, explore south for blazes). It fought a blaze once: one "Fight blaze" goal, reported "The fight broke off" three times
  in the same second. No rod. It died in lava at tick 94,970.
- **202 Sol** saw its fortress 6 seconds after its Nether advancement and died 613 ticks after entry, in lava, escaping a
  piglin.
- **On the other four Nether seeds** the search for a fortress ("Cut through", "Make a way", "Explore", "Climb above the
  lava sea" for a fortress) ran until each crossing player's death (or to the end, 606 Echo) with no fortress seen.
  The longest is 606 Echo: over 5,000 "Make a way east for a fortress" goal lines and nearly 5,000 "Explore east".

### Returns home (#502, #511)
None: no "Back through the portal" line on any seed. No rod was picked up, so #511's return could not come into play.

### Teammates who don't cross
On three seeds a teammate walked toward the lit portal for much of the run and never crossed (goal lines "Through the
portal to the Nether - Walk to the portal" / "Make a way to the portal"):

| Seed | Player | Walk to the portal | Make a way to the portal |
| --- | --- | --- | --- |
| 303 | Echo | 10,325 | 6,414 |
| 8675309 | Echo | 2,426 | 2,475 |
| 20261030 | Echo | 549 | 191 |

On 303, Echo's next goals are "no way on from here - Climb to find another way" (over 6,000 lines). No cause is named
here.

## Not claimed
- No comparison with e40c4 is claimed as a change: no paired test, kept worlds in e40c4 only, and vanilla's per-run
  randomness (iteration 22's method note).
- The Nether deaths' causes are read from the death lines only; the fights and hazard spells before them were not read
  for this filing.
