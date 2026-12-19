# e40c8-2933f74: runner notes (rung c probe, ten seeds)

Date: 2026-12-19 (run 2026-12-19)
Agent / branch: Claude RUNNER 2 / `claude/e40c8-2933f74-1219`
Status: a rung c probe on main 2933f74e, with the exit criteria scored. No code change, no release gate. It measures
where rung c stands, not a change.

## Setup
- **Build:** main 2933f74e, 2026-12-19, built here and passed by `--jar` (sha256 3a365c35…b83990, in full
  3a365c35ff8fceea9d62338a4898d9351628a4767b6d3b6e12d83bd7d2b83990). Over e40c7's 1edb4e88 it carries #542
  (`Threats`), #544 (the column flip), #545 (the pinched hold) and #552 (the crossing food log).
- **Protocol:** e40c7's: the ten seeds, `goal=dragon; ticks=288000`, earned, strategist off, two at a time, replays
  on, run.py at 174e0b3. No `--keep-world`.
- **Completion:** 10 of 10 exit 0, 288,000 ticks each. Each seed counted is one uninterrupted run.
- **Consoles and eval-results:** on `claude/corpus-data-e40c8-consoles-1219` (5b08bfe2), each console checked by
  sha256 before its local copy was removed. They were unpacked from there for these counts.
- **Scoring:** score.py (`--no-metrics`, on `claude/eval-blocked-1116`) on the ten consoles.

## Cuts: environment losses, not engine results

| Pair | Cut at (UTC, last console write) | Cause | Re-run |
| --- | --- | --- | --- |
| 2 (20261030, 303) | 12-19, 14:29 | container reclaimed during an account usage-limit stop, watcher expired (the 14:20 check-in was not delivered until 17:23) | 17:23:14, done 18:46 |

The cut pair's folders were removed before its re-run; nothing from the cut run is counted. The pushes: pair 1 at
f1f33bbc, 2 at 1e041f85, 3 at 825de689, 4 at db384112, 5 at 5b08bfe2.

## The exit criteria

Stuck fraction is the team's stuck game minutes over the 240-minute run (E-40's "under a tenth"). The iron pickaxe
is the team's first on each seed. The exit needs two consecutive batches to pass every line.

| Criterion (bar) | e40c7-1edb4e8 (previous) | e40c8-2933f74 |
| --- | --- | --- |
| Seeds with stuck fraction under 0.1 (7 of 10) | 9 of 10: **pass** | 8 of 10: **pass** |
| Median deaths a game hour (≤ 0.5) | 0.625: **fail** | 0.75: **fail** |
| Median first iron pickaxe, game minutes (< 30) | 18.4: **pass** | 18.75: **pass** |
| Lit portals (7 of 10) | 10 of 10: **pass** | 10 of 10: **pass** |
| The batch | **fail** (deaths) | **fail** (deaths) |

**Not met:** neither batch passes, so there are no two consecutive passing batches.

Stuck fraction per seed, e40c8: 101 1.2%, 202 5.0%, 20261030 0%, 303 1.2%, 31102026 7.5%, **404 12.5%**, 505 6.2%,
606 1.2%, 707 3.8%, **8675309 20.0%** (Sol, 15 spells).

## Rung c's stages, against e40c7

| Seeds reaching | e40c7-1edb4e8 | e40c8-2933f74 |
| --- | --- | --- |
| The iron pickaxe | 10 of 10 (median 18.4 min) | 10 of 10 (median 18.75 min) |
| Obsidian | 10 of 10 (median 39.8 min) | 10 of 10 (median 51.85 min) |
| A portal lit | 10 of 10 (median 49.25 min) | 10 of 10 |
| The Nether | 6 of 10 | **7 of 10** (101, 31102026, 404, 505, 606, 707, 8675309) |
| A fortress seen | 2 (202, 303) | 2 (31102026 Echo, 606 Echo) |
| A blaze fight won | 0 | 1 seed (606 Echo, 3 fights completed) |
| Blaze rods | 0 | 0 |
| Pearls picked up | 2 | 2 (303, 707) |
| A safe return | 0 | 0 |

No paired test was run, and no difference is claimed as a change. The Nether's seeds changed: 101, 404, 505 and 707
entered (not in e40c7); 202, 20261030, 303 did not (they did in e40c7).

## Deaths and stuck time
- **Deaths:** 0.75 a game hour [0.25 to 1.5], 34 in all: zombie 13, lava 5, skeleton 4, magma cube 2, fall 2, and
  one each to fire, a spider, a husk, a creeper, a blaze, a piglin, a drowned and an enderman.
- **9 of the 34 were in the Nether:** every player who crossed died there.

| Seed | Player | Entered at tick | First Nether death at tick (after) | Cause |
| --- | --- | --- | --- | --- |
| 101 | Sol | 85,080 | 85,977 (897) | tried to swim in lava to escape a magma cube |
| 31102026 | Echo | 70,340 | 77,482 (7,142) | tried to swim in lava to escape a ghast |
| 404 | Kindred | 89,840 | 100,676 (10,836) | slain by a magma cube |
| 404 | Echo | 91,840 | 91,964 (124) | slain by a magma cube |
| 505 | Sol | 61,080 | 66,164 (5,084) | tried to swim in lava |
| 505 | Echo | 70,400 | 73,861 (3,461) | tried to swim in lava |
| 606 | Echo | 73,900 | 89,419 (15,519) | fireballed by a blaze |
| 707 | Sol | 84,140 | 86,552 (2,412) | tried to swim in lava |
| 8675309 | Kindred | 92,280 | 98,322 (6,042) | slain by a piglin |

  The ticks are eval-result's; a console death line gives its own tick, which can differ.
- **Stuck spells:** 3.5 [0 to 16], 48 in all: busy-work loop 12, hemmed in 11, mining for a find 8, hole or pit 7,
  no walkable route 6, refused target repeated 2, waiting 1. Stuck game minutes 10.5 [0 to 48].

## A reconciliation block (606 Kindred)
- **The run's one ERROR line:** at tick 28,250 (19:48:23), "Native player … blocked: Native action outcome requires
  reconciliation". score.py's reason: "Bucket outcome requires reconciliation".
- **Just before it,** Kindred was in deep water at 293, 16, 28. In the same second its goals were "Fill a bucket … from
  the water", then gravel for flint; a gravel break was cancelled "In deep water; up for air first". The block followed
  "Set down gravel to dig for flint".
- **It never cleared:** 216.5 game minutes blocked, to the run's end; its last goal line is that one.
- No cause is named here.

## In the Nether
- **606 Echo, the blaze fight:** it saw a fortress at 194, 65, 229 and fought blazes. 3 "Fight blaze" completed;
  108 cancelled "Badly hurt; break off the fight"; 6 "The fight broke off". No rod was picked up. It died to a blaze's
  fireball at tick 89,419.
- **31102026 Echo** saw a fortress and died in lava escaping a ghast 7,142 ticks after entry.
- **No return home:** no "Back through the portal" line on any seed.

## Teammates who don't cross (F-25c6k)
Goal lines "Through the portal to the Nether - Walk to the portal", for players who never entered:

| Seed | Player | Walk to the portal |
| --- | --- | --- |
| 8675309 | Echo | 14,857 |
| 606 | Sol | 11,881 |
| 20261030 | Sol | 1,036 |
| 303 | Kindred / Sol / Echo | 418 / 284 / 362 (no one crossed) |

The refusals and the portals' depth were not read for this filing.

## Other
- **31102026 Sol** has no stage of its own recorded (it ran the "End: Prepare" steps on its teammates' progress), one
  death (a husk) and 6 stuck spells.
- **Pearls:** 303 and 707, one each.

## Not claimed
- No comparison with e40c7 is claimed as a change: no paired test, and vanilla's per-run randomness (iteration 22's
  method note).
- The Nether deaths' causes are read from the death lines only.
