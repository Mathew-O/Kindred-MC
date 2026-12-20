# F-25c6k3 slice (c) corpus gate on b05fe5d1 (merge of main 8b9e74ad and #587), 2026-12-20

`tools/corpus/gate.sh 3`, alone on the cores. results-1/2/3 (.xml, .log.gz) are the three full-corpus runs; confirm.tar.gz
holds the 4 flagged scenes' confirm runs (branch and merge-base 8b9e74ad, each alone, x4 batches); report.md is the gate's report.
319 of 472 pass; Gate: passes (confirmed 0, cleared 4).
0 F-25c6k3 lines in every run and confirm, 0 "sets aside the fortress" lines, 0 "Walk to the fortress" / "Make a way to the
fortress" step labels, 0 "fortress" text of any kind: (c)'s change is unreachable in this corpus. No body enters the Nether
(the 22 "Build a Nether portal." goals per run end at "the Nether portal is built and lit"); no "stronghold"/"eye of ender"/
"portal room" line.
Death counts (death_count.py): results-1 81, results-2 84, results-3 91 (the bar, gate-main-8d5faef8: 88, 85, 75).
Over the per-kind bar by the letter: lava 9/9/9 (main mean 8.67), other 1/3/3 (husk in factions-...-kindred-20226, 0 to 2;
suffocation in e40a15-...-echo-87839, also on main), fall 1/0/1 (e40a15-...-kindred-38374, as in slice (b)'s gate);
see docs/evidence/F-25c6k3.md.
