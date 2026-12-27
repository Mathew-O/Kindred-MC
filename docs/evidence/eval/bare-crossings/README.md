# Into the Nether after a death, with a chestplate and without

2026-12-27, by Claude (RUNNER 2) at the lead's word. Every crossing after a death in main-t74, main-t76 and kit-t76, thirty whole games. **kit-t76 is STAGED** (its players woke with food and stone tools), so it is shown apart as well.

**The mark, set by the lead before the count:** over the three batches together, the deaths an hour without a chestplate are at least twice those with one, one-sided p of 0.05 or less. Met: STRONGHOLD outlines a rule that holds such a crossing longer. Not met: it rests.

## Met: 5.00 deaths an hour without, 0.87 with, 5.8 times; p under 0.0001

| Batch | Without: crossings | deaths | hours | an hour | With: crossings | deaths | hours | an hour | without / with | p |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| t74r | 25 | 17 | 4.49 | 3.79 | 14 | 1 | 5.45 | 0.18 | 20.64 | 0.0000 |
| t76r | 15 | 10 | 1.58 | 6.33 | 7 | 5 | 5.06 | 0.99 | 6.40 | 0.0005 |
| kit76r | 39 | 35 | 6.32 | 5.53 | 6 | 4 | 1.00 | 3.98 | 1.39 | 0.3660 |
| **together** | 79 | 62 | 12.40 | 5.00 | 27 | 10 | 11.51 | 0.87 | 5.76 | 0.0000 |

By crossing: 62 of 79 without a chestplate ended in a death, 10 of 27 with one.

**It is no proof of a cause.** Those who cross without one are the ones who just died: they come sooner, and with less of everything else too. The table can't tell the plate from the rest.

**kit-t76 alone does not show it:** 1.4 times, p 0.37, on six crossings with a plate. main-t74 and main-t76 without it: 4.45 against 0.57, 7.8 times.

## Does a player who stands still make the difference?

It could: a stuck player gathers hours and seldom dies, and two stays with a plate last 113 and 162 minutes. So the count was made again on each stay's first minutes only, and with each seed left out. These were added after the first count and are not judged. The rate without stays at 4.4 times the other or more in every line.

| What is counted | Without: crossings | deaths | hours | an hour | With: crossings | deaths | hours | an hour | without / with | p |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| each stay's first 5 minutes only | 79 | 32 | 5.11 | 6.26 | 27 | 2 | 2.11 | 0.95 | 6.62 | 0.0009 |
| each stay's first 10 minutes only | 79 | 49 | 7.57 | 6.47 | 27 | 5 | 3.72 | 1.34 | 4.82 | 0.0000 |
| each stay's first 30 minutes only | 79 | 61 | 10.54 | 5.79 | 27 | 9 | 6.87 | 1.31 | 4.42 | 0.0000 |
| each stay's first 60 minutes only | 79 | 62 | 11.75 | 5.28 | 27 | 9 | 8.47 | 1.06 | 4.96 | 0.0000 |
| without seed 101 | 72 | 55 | 11.68 | 4.71 | 22 | 8 | 8.06 | 0.99 | 4.74 | 0.0000 |
| without seed 202 | 75 | 60 | 11.72 | 5.12 | 25 | 9 | 8.17 | 1.10 | 4.65 | 0.0000 |
| without seed 303 | 54 | 41 | 9.18 | 4.47 | 25 | 9 | 11.35 | 0.79 | 5.63 | 0.0000 |
| without seed 404 | 71 | 55 | 11.73 | 4.69 | 27 | 10 | 11.51 | 0.87 | 5.40 | 0.0000 |
| without seed 505 | 71 | 56 | 11.48 | 4.88 | 25 | 10 | 11.12 | 0.90 | 5.43 | 0.0000 |
| without seed 606 | 68 | 57 | 9.35 | 6.10 | 19 | 9 | 8.69 | 1.04 | 5.88 | 0.0000 |
| without seed 707 | 74 | 58 | 10.36 | 5.60 | 25 | 8 | 10.98 | 0.73 | 7.68 | 0.0000 |
| without seed 8675309 | 72 | 55 | 11.83 | 4.65 | 22 | 8 | 10.78 | 0.74 | 6.27 | 0.0000 |
| without seed 20261030 | 75 | 59 | 11.84 | 4.98 | 26 | 9 | 11.47 | 0.78 | 6.35 | 0.0000 |

## How it is counted

`python3 -I bare.py RUN [RUN ...]`; `--crossings` lists each one.

- A trip, its end and its hours are [nether-deaths](../nether-deaths/README.md)' `figures.py`. A trip still going at the game's end counts its hours and no death.
- **Armour is what the crossing's own line says** ("armour N piece(s) M point(s)", E-40u), as the player goes in. A plate made, found or lost inside is not seen.
- The line gives pieces and points, not names. With gold and iron armour each set in these games tells whether a chestplate is in it; none was in doubt. The logs name no diamond or chain armour, and in main-t74 leather boots.
- **The test,** fixed before the count: given all the deaths, those without a plate are binomial, with their share of the hours. It takes each death as its own, though one player crosses several times.
- **The two batches that gave the lead the idea are not in it.** Read by this script, crossings after a death only: main-t72c 4.50 without and 6.23 with (4 crossings), main-t73 10.57 and 4.94 (7 crossings). The lead's own count had 5.6 and 4.5, 10.4 and 3.3. Why they differ is not settled.
