# Evaluation summary: p11-f40904f

Runs: 3 seeds (303, 505, 707), EARNED. Scenario: starters=Kindred,Sol,Echo; goal=dragon; edits=on; ticks=288000; sprint=on; strategist=off; voice=off; keep=none; lessons=on; atlas=on; rescue=on; advice=on.
Fewer than ten seeds: too few to compare with another build.

Medians, with the range across seeds in brackets.

| Measure | Median [range] (seeds) |
| --- | --- |
| The team's furthest stage (index in the list below) | 7 [7 to 7] (n=3) |
| Deaths a game hour, the team | 1.75 [0.25 to 2.0] (n=3) |
| The world's days over the run | 13.79 [12.0 to 18.03] (n=3) |
| Deaths a game day, the team | 0.58 [0.06 to 0.58] (n=3) |
| Stuck game minutes a game day, the team | 7.32 [5.88 to 11.84] (n=3) |
| Chunk-loads a game hour, the team | 5438.5 [4157.5 to 6211.8] (n=3) |
| Chunk-minutes a game hour, the team | 52010.4 [40668.3 to 52011.6] (n=3) |
| Bridge blocks a second, the team | 1.35 [1.27 to 1.4] (n=3) |
| Stuck spells, the team | 10 [9 to 13] (n=3) |
| Stuck game minutes, the team | 106.1 [101.0 to 142.1] (n=3) |
| Blocked for reconciliation, game minutes, the team (apart from stuck) | 0 [0 to 156.9] (n=3) |
| Blocks for reconciliation, the team | 0 [0 to 1] (n=3) |
| Rescue plans, the team (of them, out) | 0 [0 to 0] (n=3) (0 [0 to 0] (n=3)) |
| Rescues asked (rounds), the team | 0 [0 to 0] (n=3) |
| Rescue spells ended, the team (of them, out; rounds in them) | 0 [0 to 0] (n=3) (0 [0 to 0] (n=3); 0 [0 to 0] (n=3)) |
| Rescue recipes tried first, the team (spells out by a recipe) | 0 [0 to 0] (n=3) (0 [0 to 0] (n=3)) |
| Game seconds from a spell's last progress to its ask: each seed's median / every ask | - / - |
| Model tokens, the team | 0 [0 to 0] (n=3) |
| Lines spoken a game minute (between AI players, and said first to people) | 0.0 [0.0 to 0.0] (n=3) |
| Lines between AI players said / said first to people / meetings noted with nobody to hear | 0 [0 to 0] (n=3) / 0 [0 to 0] (n=3) / 0 [0 to 1] (n=3) |
| First to wooden_tool, game minutes (a seed not reaching it counted as later than all) | 1.1 [0.8 to 3.8] (reached on 3 of 3) |
| First to stone_tools, game minutes (a seed not reaching it counted as later than all) | 2.5 [1.9 to 4.3] (reached on 3 of 3) |
| First to iron_ingot, game minutes (a seed not reaching it counted as later than all) | 8.0 [4.5 to 15.6] (reached on 3 of 3) |
| First to iron_pickaxe, game minutes (a seed not reaching it counted as later than all) | 20.6 [17.3 to 26.9] (reached on 3 of 3) |
| First to diamond, game minutes (a seed not reaching it counted as later than all) | not reached [69.8 to not reached] (reached on 1 of 3) |
| First to obsidian, game minutes (a seed not reaching it counted as later than all) | 49.0 [33.3 to 62.5] (reached on 3 of 3) |
| First to portal_lit, game minutes (a seed not reaching it counted as later than all) | 63.7 [34.1 to 104.3] (reached on 3 of 3) |
| First to nether_entered, game minutes (a seed not reaching it counted as later than all) | 112.0 [35.1 to 163.9] (reached on 3 of 3) |

Stages: 0 wooden_tool, 1 stone_tools, 2 iron_ingot, 3 iron_pickaxe, 4 diamond, 5 obsidian, 6 portal_lit, 7 nether_entered, 8 blaze_rods, 9 eyes, 10 stronghold, 11 end, 12 dragon.

Deaths by cause, all seeds: zombie 7, skeleton 5, lava 1, piglin 1, spider 1, hoglin 1.

Stuck spells by kind, all seeds (F-26c): no walkable route 1 (3%), hole or pit 2 (6%), hemmed in 17 (53%), mining for a find 3 (9%), busy-work loop 9 (28%).

Deaths by kind, all seeds (F-26c): lava 1 (6%), starving with a mob near 3 (19%), cornered 6 (38%), dark melee 5 (31%), other 1 (6%).

| Seed | Ticks run | Team furthest | Deaths/h | Per player: furthest, deaths, stuck spells, RunMetrics (done/blocked, worst repeat, recovered %, walks in vain) |
| --- | --- | --- | --- | --- |
| 303 | 288000 | nether_entered | 0.25 | Kindred: iron_pickaxe, 0, 4; Sol: nether_entered, 1, 4; Echo: portal_lit, 0, 1 |
| 505 | 288000 | nether_entered | 2.0 | Kindred: nether_entered, 4, 2; Sol: portal_lit, 2, 4; Echo: nether_entered, 2, 4 |
| 707 | 288000 | nether_entered | 1.75 | Kindred: obsidian, 3, 2; Sol: iron_pickaxe, 1, 4; Echo: nether_entered, 3, 7 |

## The server's load

Each seed's mean tick (over the run, from the server's own last-hundred mean once a game second), its worst tick and when it fell (ticks into the run), the ticks that took over 50 and over 200 ms, and its heap at most. A run from before these were kept shows a dash for them.

| Seed | Mean tick, ms | Worst tick, ms | Worst at tick | Over 50 ms | Over 200 ms | Heap at most, MB |
| --- | --- | --- | --- | --- | --- | --- |
| 303 | 17.72 | 1454.12 | 76492 | 7439 | 14 | 1476 |
| 505 | 14.90 | 1208.38 | 125236 | 583 | 17 | 1042 |
| 707 | 12.98 | 3327.89 | 1 | 1215 | 19 | 1181 |
