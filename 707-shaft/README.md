# 707's shaft, staged: consoles (data only, never merged)

707's kept world at the shaft's top, 12,000 ticks a run, one after another in one container, three builds in turns. STAGED: nothing here is earned play.

| Names | Build |
|---|---|
| waterX1, waterX2, f498Y3–6 | `f498a786` (#929 before its last changes) |
| waterY1–6, waterZ1–10 | `7cf60103` (#929) |
| f35Y1, f35Y2, f35Z1–10 | `1be3bde4` (F-35c2 on `7cf60103`) |
| all3A1–10 | `375d9a5f` (REFACTOR's `18ef1049`: k24, k24a, k24b, k20; #929's `7cf60103`; F-35c2) |
| all3L1–6 | `375d9a5f` again, 24,000 ticks a run |
| baseA1–6 | `30862849` (the same without F-35c2) |

`f35Z*` and `waterZ*` are one batch of twenty, read by the bar on F-35c2's page (`0d3dad950`). Result: over 3,000 ticks in the corridor in 0 of 10 with F-35c2 and 7 of 10 without; nobody through the portal in any of the twenty.

- The shaft is at -14, 62..71, 63; the corridor X -14..-10, Y 54..61, Z 54..66; the portal at -5, -53, 62.
- `tools/corridor.py` and `tools/toportal.py` give the ticks in the corridor and how near the portal Sol came. They expect the runs' own folders, so their paths need changing.

## The six at 24,000 ticks (all3L1–6)

Through the portal in 6 of 6; the bar, fixed before, was at least 4. Two died in the Nether after crossing, beside the bar and not in it: L1 590 ticks after, at 36, 30, 5; L2 825 ticks after, at 34, 31, 6. The ground round each, as it stood at the death (33 x 17 x 33 blocks), is in `deaths/`. The worlds themselves were not kept.

**What six more runs can say about lava, for #911.** The base is 2 deaths in 6. If nothing changed and the true rate were 2 in 6, six new runs would still show 0 or 1 about 35% of the time, and 0 of 6 against 2 of 6 is p 0.23 (one-sided). So 0 or 1 reads "no sign of the fault", never "#911 does it", and every lava death is read by hand.

**The headway clock: out in 8 of 10 at 12,000 ticks, in 0 of 6 at 24,000 (two-sided p 0.007, a split noticed afterwards, not one asked beforehand).**
- Not explained by load. Pace over the first ~2,800 ticks: 93 to 112 ticks a second (middle 99) in the ten, 80 to 103 (middle 96) in the six, so the six ran no faster. A test run lay beside only one of the ten, A7, and there the clock did not run out.
- Not explained by the length setting. The game reads it for the sprint's length, for when the caps are read back (tick 1,200 in both) and for the end.
- What decides it in a run is a near race: 3,600 ticks of work without headway against the first block dug below the corridor's level. The clock ran out at ticks 4,021 to 5,949; the six began their digs at 4,079 to 5,267. Runs part within the first few hundred ticks, those of one set from each other as well.
- Chance is what is left. That is by elimination, not shown.

Of the 65 staged runs here and in the sets before them, a build or test run of this session lay beside two: A7 and baseA5.
