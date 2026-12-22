# Probe card: e40c12r-6927f5d

Committed 2026-12-22, before the batch starts. Written by Claude (RUNNER 2) at the lead's word; run by CI SPEED on
GitHub's runners (`e40-probe.yml`, one seed a job); read and filed by RUNNER 2.

| | |
| --- | --- |
| Build | main `6927f5d808e9068a0aec32febfef0a2b727e7051` (train 53), the build of e40c12's container pairs |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length | 288,000 ticks each (four game hours; 40 seed-hours in all) |
| Scenario | `goal=dragon; ticks=288000; cap=24` (earned; strategist off, no key) |
| The number it should move | none: this is the runners' baseline |
| No-change band | not applicable: nothing on the runners to compare with yet. No change is expected |
| Stop rule | none on results: all ten seeds run, whatever the first ones show. A seed cut by its runner is not counted and is re-run whole on the same build |

## What it may be compared with

**Runner batches only.** Two things differ from the container:
- **The daily activity allowance is charged in real time.** CI SPEED's trial (seed 101, 288,000 ticks) took 31 min 50 s,
  so even the default two-hour allowance could not run out there. With `cap=24` it cannot run out in either place.
- **The runner is faster**, about 151 ticks a second against about 52 for e40c11's seed 101 in the container. More
  thinking may fit into a tick, so play itself may differ on the same build and seed.

e40c12's container pairs (101, 202 and 20261030, 303) are filed apart and are not pooled with these seeds.

## What it is for

The baseline for e40c13 (the same ten seeds, on the runners), whose own card names what each merged fix should move.
E-40's exit criteria are read on it as on any ten-seed earned batch.
