# Evaluation summary: e40c6-6f26bec

Runs: 2 seeds (101, 202), EARNED. Scenario: starters=Kindred,Sol,Echo; goal=dragon; edits=on; ticks=288000; sprint=on; strategist=off; voice=off; keep=none; lessons=on; atlas=on; rescue=on; advice=on.
Fewer than ten seeds: too few to compare with another build.

Medians, with the range across seeds in brackets.

| Measure | Median [range] (seeds) |
| --- | --- |
| The team's furthest stage (index in the list below) | 6.5 [6 to 7] (n=2) |
| Deaths a game hour, the team | 0.38 [0.25 to 0.5] (n=2) |
| The world's days over the run | 12.62 [12.0 to 13.25] (n=2) |
| Deaths a game day, the team | 0.11 [0.08 to 0.15] (n=2) |
| Stuck game minutes a game day, the team | 4.49 [2.72 to 6.25] (n=2) |
| Chunk-loads a game hour, the team | 6991.1 [5450.2 to 8532.0] (n=2) |
| Chunk-minutes a game hour, the team | 52018.2 [52017.6 to 52018.8] (n=2) |
| Bridge blocks a second, the team | 1.97 [1.97 to 1.97] (n=1) |
| Stuck spells, the team | 18.5 [12 to 25] (n=2) |
| Stuck game minutes, the team | 55.5 [36 to 75] (n=2) |
| Blocked for reconciliation, game minutes, the team (apart from stuck) | 0.0 [0 to 0] (n=2) |
| Blocks for reconciliation, the team | 0.0 [0 to 0] (n=2) |
| Rescue plans, the team (of them, out) | 0.0 [0 to 0] (n=2) (0.0 [0 to 0] (n=2)) |
| Rescues asked (rounds), the team | 0.0 [0 to 0] (n=2) |
| Rescue spells ended, the team (of them, out; rounds in them) | 0.0 [0 to 0] (n=2) (0.0 [0 to 0] (n=2); 0.0 [0 to 0] (n=2)) |
| Rescue recipes tried first, the team (spells out by a recipe) | 0.0 [0 to 0] (n=2) (0.0 [0 to 0] (n=2)) |
| Game seconds from a spell's last progress to its ask: each seed's median / every ask | - / - |
| Model tokens, the team | 0.0 [0 to 0] (n=2) |
| Lines spoken a game minute (between AI players, and said first to people) | 0.0 [0.0 to 0.0] (n=2) |
| Lines between AI players said / said first to people / meetings noted with nobody to hear | 0.0 [0 to 0] (n=2) / 0.0 [0 to 0] (n=2) / 0.0 [0 to 0] (n=2) |
| First to wooden_tool, game minutes (a seed not reaching it counted as later than all) | 0.9 [0.8 to 1.0] (reached on 2 of 2) |
| First to stone_tools, game minutes (a seed not reaching it counted as later than all) | 4.5 [1.2 to 7.8] (reached on 2 of 2) |
| First to iron_ingot, game minutes (a seed not reaching it counted as later than all) | 10.2 [5.8 to 14.6] (reached on 2 of 2) |
| First to iron_pickaxe, game minutes (a seed not reaching it counted as later than all) | 27.7 [15.9 to 39.5] (reached on 2 of 2) |
| First to diamond, game minutes (a seed not reaching it counted as later than all) | 57.85 [43.5 to 72.2] (reached on 2 of 2) |
| First to obsidian, game minutes (a seed not reaching it counted as later than all) | 58.35 [46.6 to 70.1] (reached on 2 of 2) |
| First to portal_lit, game minutes (a seed not reaching it counted as later than all) | 60.2 [48.9 to 71.5] (reached on 2 of 2) |
| First to nether_entered, game minutes (a seed not reaching it counted as later than all) | not reached [72.3 to not reached] (reached on 1 of 2) |

Stages: 0 wooden_tool, 1 stone_tools, 2 iron_ingot, 3 iron_pickaxe, 4 diamond, 5 obsidian, 6 portal_lit, 7 nether_entered, 8 blaze_rods, 9 eyes, 10 stronghold, 11 end, 12 dragon.

Deaths by cause, all seeds: skeleton 2, hoglin 1.

Stuck spells by kind, all seeds (F-26c): no walkable route 6 (16%), hole or pit 28 (76%), hemmed in 1 (3%), waiting for daylight or a teammate 2 (5%).

Deaths by kind, all seeds (F-26c): starving with a mob near 1 (33%), cornered 1 (33%), other 1 (33%).

| Seed | Ticks run | Team furthest | Deaths/h | Per player: furthest, deaths, stuck spells, RunMetrics (done/blocked, worst repeat, recovered %, walks in vain) |
| --- | --- | --- | --- | --- |
| 101 | 288000 | portal_lit | 0.25 | Kindred: iron_pickaxe, 0, 25; Sol: portal_lit, 0, 0; Echo: obsidian, 1, 0 |
| 202 | 288000 | nether_entered | 0.5 | Kindred: obsidian, 1, 7; Sol: nether_entered, 1, 2; Echo: diamond, 0, 3 |

## The server's load

Each seed's mean tick (over the run, from the server's own last-hundred mean once a game second), its worst tick and when it fell (ticks into the run), the ticks that took over 50 and over 200 ms, and its heap at most. A run from before these were kept shows a dash for them.

| Seed | Mean tick, ms | Worst tick, ms | Worst at tick | Over 50 ms | Over 200 ms | Heap at most, MB |
| --- | --- | --- | --- | --- | --- | --- |
| 101 | 14.06 | 1563.55 | 1 | 649 | 44 | 1074 |
| 202 | 16.97 | 3206.19 | 86753 | 2037 | 47 | 1243 |
