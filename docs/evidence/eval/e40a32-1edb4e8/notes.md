# e40a32-1edb4e8 and e40a32r-1edb4e8: runner notes

Date: 2026-12-16
Agent / branch: Claude RUNNER 2 / `claude/e40a32-1edb4e8-1216`
Status: two evaluation batches. No code change, no release gate.

**The read:** two identical batches of one jar, on iteration 31's flags exactly. They are read against iteration 30's
and 31's pairs. "Outside" a pair's band means both of 32's batches fall outside the range that pair's two batches
span. The lead asked for the four exit criteria per batch, then a count for each change merged since 31. For
comparison, 31's consoles (`claude/corpus-data-e40a31-consoles-1128`) were unpacked and counted by the same scripts.

## Setup, both batches
- **Build:** main 1edb4e88 (#537 merged), 2026-12-15. One jar was passed by `--jar` for both batches, with sha256
  5bccbce578d3414c1ce7ce390fce8e9732b13bf623e20c16f011582424c9aa25.
- **Main's CI on 1edb4e88 was red** (run 49607928324). Two native tests failed:
  - `nativeswimbackgametests.faroutwithnodrygroundinreachitswimsbacktowhereitstooddry`;
  - `nativetoldlavagametests.toldoflavaroundacorneritswalkendingnearandoutofsightitwalksonnotdigsblind`.
  - At the lead's word, the batches ran on this jar anyway: the red is #537's fixtures, not a broken build.
- **What it carries over iteration 31 (0f30534c):** 15 merges to main:
  - code: #516, #518, #522, #526, #527, #528, #529, #531, #532, #533, #534, #535 and #537;
  - other merges: #530 and the evidence filing #536.
- **The swim-back read is #537 as merged.** Its far-out case fails its own fixture (the first test above).
- **Harness and settings:** `tools/eval/run.py` at 174e0b3b. These are 31's flags: goal=nether, ticks=144000, earned,
  strategist off, ten seeds, parallel 3, replays on, no `--keep-world`. "Bases off" in the order means the Factions
  toggle, which does not apply to this scenario.
- **Order (UTC), as four calls of five seeds, run detached from the runner session:**
  - Part 1 (batch 1, 101 to 31102026): 2026-12-15 18:09 to 19:21.
  - Part 2 (batch 1, 404 to 8675309): started 19:21 and was cut at about 19:27 by a worker restart. Its partial
    folders were removed and it was re-run from scratch, 23:22 to 00:22.
  - Part 3 (batch 2, 101 to 31102026): started 00:22. A worker restart at about 01:15 cut it. By then 101, 202 and
    20261030 had finished, and 303 and 31102026 were at tick 96000. The three finished seeds were kept. 303 and
    31102026 were removed and re-run from scratch, 04:22 to 05:00.
  - Part 4 (batch 2, 404 to 8675309): 05:00 to 06:15.
- **Completion:** 20 of 20 exit 0, 144000 ticks each.
- **Consoles:** on `claude/corpus-data-e40a32-consoles-1215` (fadea9f2), gzipped, with each seed's eval-result.
  Each part was pushed and checked by sha256 before its local consoles were removed. For the counts below they were
  unpacked back into place.

## Exit figures

| Exit criterion | Threshold | Batch 1 | Batch 2 | 31's band | 30's band | Read |
| --- | --- | --- | --- | --- | --- | --- |
| Stuck under a tenth (under 12 game minutes) | 7 of 10 | 7 of 10 (not 31102026, 505, 8675309): yes | 6 of 10 (not 303, 404, 606, 8675309): no | 6 to 7 | 3 to 6 | inside 31's; overlaps 30's; met in batch 1 only |
| Deaths a game hour, median | 0.5 or less | 0.5 [0 to 2.5]: yes | 0.5 [0 to 2.5]: yes | 0.25 to 0.5 | 0.25 to 0.5 | inside both; met |
| First iron pickaxe, median | under 30 min | 20.9 (10 of 10): yes | 19.45 (10 of 10): yes | 18.35 to 19.35 | 18.4 to 18.7 | outside both, slower; met |
| Portal lit | 7 of 10 | 10 of 10: yes | 10 of 10: yes | 8 to 9 | 8 to 9 | outside both, more; met |

Batch 1 meets all four criteria. Batch 2 misses stuck under a tenth by one seed: 404 is at exactly 12 minutes,
which counts as not under, as in 31.

| | Batch 1 | Batch 2 | 31's band | 30's band | Read |
| --- | --- | --- | --- | --- | --- |
| Stuck game minutes, all seeds | 75 | 114 | 108 to 111 | 111 to 258 | overlaps both |
| Stuck spells | 25 | 38 | 36 to 37 | 37 to 86 | overlaps both |
| Deaths, all seeds | 15 | 19 | 9 to 15 | 14 to 15 | overlaps both |
| First portal lit, median | 45.4 min | 51.95 min | | | |

- **Per-seed stuck minutes:**
  - Batch 1: 101 9, 202 0, 20261030 0, 303 0, 31102026 18, 404 0, 505 27, 606 0, 707 0, 8675309 21.
  - Batch 2: 101 3, 202 9, 20261030 6, 303 24, 31102026 0, 404 12, 505 9, 606 27, 707 6, 8675309 18.
- **Deaths by cause:**
  - Batch 1: zombie 5, skeleton 4, lava 2, creeper 1, polar bear 1, enderman 1, stray 1.
  - Batch 2: zombie 8, lava 3, skeleton 3, spider 3, suffocation 1, witch 1.

## The changes since 31, counted
All the counts below come from `iter32-counts.py` (here). It counts console lines per seed, with numbers dropped
where lines are grouped, and reads deaths from each eval-result. The script was run on 31's consoles and 32's alike.

| Change | Line or measure | 31: batch 1 / 2 | 32: batch 1 / 2 | Read |
| --- | --- | --- | --- | --- |
| F-22c127 #523, F-22c127a #533: torch laps | place a torch, then the same player breaks that cell | 264 / 3 | 0 / 0 | none |
| F-22c128 #527: the cast's drain wait | goal lines naming "Cast: let the water drain" | 0 / 0 | 0 / 0 | never issued |
| F-22c128 #527: frame site given up | "gives up the frame site" lines (both reasons) | 9 / 10 | 8 / 7 | |
| F-25c4dq #528 | "F-25c4dq-marker" lines (a branch mine's legs laid toward ground it has not stood in) | 0 / 0 | 32 / 40 | new line |
| F-25c4do1 #526 | "F-25c4do1: the move elsewhere" lines | 0 / 0 | 1 / 5 | all "goes to" (up or turned); 0 "every heading toward water" |
| #535 (F-25c4ds) | "fills the lava … from where it stands" lines | 0 / 0 | 1 / 1 | new line |
| #535 | lava deaths (eval-result cause) | 1 / 1 | 2 / 3 | 32 above 31 in both |
| #537 (M-06 m3) | goal lines naming "Get out of the water: back to dry ground it stood on" | 0 / 0 | 1 / 0 | new label; one line in 40 runs |
| #537 | drownings | 1 / 0 | 0 / 0 | |
| #532 (dh5) | "heading turned for ground" lines | 0 / 0 | 47 / 45 | new line |
| #532 | deaths whose stage names "Back off" | 3 / 3 | 4 / 4 | |
| #534 (F-25c4bx2) | "F-25c4bx2-marker" lines | 0 / 0 | 2 / 2 | new line |
| #520 | "F-25c4dr-marker" lines | 45 / 44 | 43 / 63 | |
| #515 | WAITING lines | 34 / 37 | 29 / 36 | |

- **"Get out of the water: to dry ground"** (the older label) has 961 and 1351 lines in 31, and 3056 and 1803 in 32.
- **Torch laps:** none in either batch. 31's 263 on 20261030 batch 1 (Kindred, the cast's clear taking the torch
  "light the way" placed) is gone on that seed: 0 and 0.
- **The drain wait:** "Cast: let the water drain" never appears in 40 runs, 31's or 32's.

### #535's marker and lava deaths
Each batch has one F-25c4ds line, on 20261030 (batch 1) and 202 (batch 2). The lava deaths are on 707 and 8675309
(batch 1), and on 202 (2) and 707 (batch 2). In 31 they were on 606 (batch 1) and 101 (batch 2).

### #515's WAITING lines, by reason (32, both batches)

| Steps and refusals | Lines |
| --- | --- |
| CAST_PORTAL (Cast the portal frame from lava and water): no task | 10 |
| HUNT (Out of food; hunt an animal in sight): no task; CAST_PORTAL: no task | 9 |
| HUNT (Stock some food while animals are around): no task; MINE_IRON: no task | 8 |
| HUNT (Stock some food while animals are around): no task; CAST_PORTAL: no task | 7 |
| HUNT (Stock some food while animals are around): no task; GATHER_LOGS (for a table and a wooden pickaxe): no task | 6 |
| HUNT (Out of food; hunt an animal in sight): no task; MINE_IRON: no task | 5 |
| GATHER_LOGS (Gather logs for the trip below): no task | 3 |
| CAST_PORTAL: set aside until N [Cast obsidian at N, N, N] | 3 |
| CAST_PORTAL: set aside until N [Cast: walk toward the lava at N, N, N] | 3 |
| GATHER_LOGS (for a table and a wooden pickaxe): no task | 2 |
| HUNT (Out of food; hunt an animal in sight): no task; GATHER_LOGS (for sticks): no task | 2 |
| seven other groups, one line each (two of them a cast set aside for "Cast: mould") | 7 |

- **Totals:** 65 lines in 32 and 71 in 31.
  - 35 of 32's lines name CAST_PORTAL, 26 of them with no task (31: 39 with no task).
  - 13 name MINE_IRON with no task (31: 16).
- **Tunnel heading reasons, once per line:** a drop ahead 24, liquid 10, dug corridor 4, no step 4, set aside 2.
  31 had a drop ahead 19, liquid 15, no step 10, dug corridor 9 and set aside 8.
- **WAITING lines per seed:**
  - Batch 1: 31102026 8, 505 8, 8675309 5, 101 4, and 202, 20261030, 606 and 707 1 each.
  - Batch 2: 606 8; 303 and 404 5 each; 202, 505, 707 and 8675309 4 each; 20261030 and 31102026 1 each.

### "dig toward elsewhere": instant arrivals
31's figure of 573 is not reproduced by either rule below, so both rules are given, for 31 and 32 alike.

| Rule | 31: batch 1 / 2 | 32: batch 1 / 2 |
| --- | --- | --- |
| A "native_goto COMPLETED [dig toward elsewhere: advance]" with no goal line of that player since its previous one (an immediate re-issue) | 992 / 951 | 45 / 403 |
| The same completion, where that player's next goal line stands on the same block as the goal line before it (no move) | 86 / 88 | 58 / 135 |
| All "dig toward elsewhere: advance" completions | 1442 / 1569 | 263 / 951 |

- **The no-move rule, by seed:**
  - 32 batch 1: 8675309 40, 31102026 15, 505 3; the other seeds 0.
  - 32 batch 2: 303 39, 606 35, 404 16, 202 and 8675309 10 each, 505 13, 20261030 7, 707 5; the others 0.

### "Badly hurt" break-offs without a retreat
Counted with `iter32-badly-hurt.py` (here). A break-off is a "native_fight CANCELLED: Badly hurt" line. It counts as
without a retreat when none of that player's lines in the next 100 ticks is a native_retreat, a "hazard spell at",
or a goal naming Back off, Retreat, Flee, Take cover or Run. A run is a series of one player's consecutive break-offs
with no other goal step between them.

| | 31: batch 1 / 2 | 32: batch 1 / 2 |
| --- | --- | --- |
| Break-offs | 12 / 19 | 92 / 42 |
| Without a retreat | 6 / 5 | 55 / 33 |
| Longest run | 3 / 1 | 17 / 11 |
| Runs ending in a death within 200 ticks | 3 / 1 | 7 / 7 |

- **Without a retreat, by seed:**
  - 32 batch 1: 707 36, 31102026 7, 606 6, 101 4, 202 2.
  - 32 batch 2: 707 16, 202 6, 8675309 5, 505 3, 101 2, 404 1.
  - 31 batch 1: 707 3, 202 2, 8675309 1.
  - 31 batch 2: 505 2, 8675309 2, 707 1.
- **Read:** outside 31's band, more, in both batches. 707 carries most of them in both: 36 and 16.

### Told-lava's "Tunnel past liquid toward lava" lines, per seed

| Seed | 31 batch 1 | 31 batch 2 | 32 batch 1 | 32 batch 2 |
| --- | --- | --- | --- | --- |
| 101 | 48 | 62 | 100 | 1 |
| 202 | 10 | 99 | 59 | 14 |
| 20261030 | 1 | 2 | 3 | 22 |
| 303 | 29 | 75 | 0 | 0 |
| 31102026 | 2 | 210 | 12 | 43 |
| 404 | 16 | 12 | 1 | 34 |
| 505 | 0 | 1 | 96 | 320 |
| 606 | 6 | 40 | 18 | 5 |
| 707 | 40 | 0 | 5 | 331 |
| 8675309 | 196 | 158 | 46 | 31 |
| All | 348 | 659 | 340 | 801 |

- **Read:** totals overlap 31's band in batch 1 and are above it in batch 2. 505 and 707 batch 2 carry 651 of
  batch 2's 801.

## Scripts
- `iter32-counts.py` (here): the change-line counts, torch laps, instant arrivals, told-lava lines and deaths by
  cause.
- `iter32-badly-hurt.py` (here): the "Badly hurt" break-offs.
- From 31's folder: `iter31-counts.py`, which gives the WAITING groups and tunnel reasons.
- Exit figures from each `summary.json`; stuck minutes are 3 a spell, from each eval-result.

No cause is named. Batch 1 meets all four criteria. Batch 2 misses the stuck criterion by one seed.
