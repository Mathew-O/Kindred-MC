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
