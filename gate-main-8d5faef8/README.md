# Baseline corpus gate on main 8d5faef8, 2026-12-20 06:22-08:02 UTC (three runs)

`tools/corpus/gate.sh 3`, alone on the cores, on a detached worktree of main 8d5faef8. results-1/2/3 (.xml, .log.gz) are
the three full-corpus runs; report.md is the gate's report (written 08:02, against the old 3354cb33 baseline).
The confirm stage that followed was stopped at its time limit (08:21, partway through confirm-main-2.5); its logs so far
are in confirm-partial.tar.gz. They are not needed for a baseline.

The only code difference from main eaf9697e is #570 (social clock per runtime, social code only).

Death counts (death_count.py): results-1 88, results-2 85, results-3 75.
| kind | 1 | 2 | 3 |
| --- | --- | --- | --- |
| zombie | 41 | 36 | 30 |
| skeleton | 14 | 16 | 16 |
| drowned | 9 | 8 | 9 |
| lava | 9 | 9 | 8 |
| spider | 8 | 8 | 3 |
| creeper | 3 | 4 | 5 |
| other | 2 | 2 | 2 |
| warden | 1 | 1 | 1 |
| witch | 1 | 1 | 1 |
