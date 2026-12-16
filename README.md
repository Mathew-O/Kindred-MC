# F-35i2a measurements: 6406b1c1 plus the body-y counter (#541's change)

- **Seeds:** 20261030 (A) and 109 (B), two runs each.
- **Scenario:** `goal=none; mode=factions; ticks=144000`, 3 players.
- **Policy:** bases on, then bases off, two runs at a time, on one container. A first bases-off A pair died in a container restart and was re-run; it is not kept.
- **The baseline:** 6406b1c1 is the pre-F-35i2 main, the source of the 24 claims and 8/12 holders. Main has moved since: #526, #535, #537, #539 and #540 are not in this build.
- **The counter:** each faction walk's outcome line ends "(asked at y N, at|below the surface)". In this build, `atSurface` is 6406b1c1's own heightmap test, not current main's sky light.

`analysis/` holds the counts by `analysis/m2acount.py`.

## The F-35i2 arm (2026-12-16)

- **The build:** `eaa7a185`, #541's head: main `a5c07039` plus the counter, so the sky-light `atSurface`. To that, a temporary field not committed anywhere: "; column top: at|below", the heightmap test of 6406b1c1, so both definitions show on one run.
- **The runs:** bases on (the configuration sg10's ~2× was measured on), seeds 20261030 and 109, two runs each.
- **The counts:** `runs/f35i2a-eaa7a185-sky-and-column/`, counted by `analysis/m2bcount.py`.
