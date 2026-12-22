# Evaluation summary: e40c9-94f945d

Runs: 4 seeds (101, 202, 20261030, 303), EARNED. Scenario: starters=Kindred,Sol,Echo; goal=dragon; edits=on; ticks=288000; sprint=on; strategist=off; voice=off; keep=none; lessons=on; atlas=on; rescue=on; advice=on.
Fewer than ten seeds: too few to compare with another build.

Medians, with the range across seeds in brackets.

| Measure | Median [range] (seeds) |
| --- | --- |
| The team's furthest stage (index in the list below) | 6.0 [6 to 7] (n=4) |
| Deaths a game hour, the team | 1.25 [0.0 to 2.75] (n=4) |
| The world's days over the run | 15.72 [12.0 to 19.35] (n=4) |
| Deaths a game day, the team | 0.34 [0.0 to 0.69] (n=4) |
| Stuck game minutes a game day, the team | 2.67 [0.62 to 4.5] (n=4) |
| Chunk-loads a game hour, the team | 5938.65 [3967.8 to 6735.2] (n=4) |
| Chunk-minutes a game hour, the team | 52014.0 [52006.8 to 52020.0] (n=4) |
| Bridge blocks a second, the team | 1.54 [0.97 to 1.64] (n=3) |
| Stuck spells, the team | 13.0 [4 to 24] (n=4) |
| Stuck game minutes, the team | 39.0 [12 to 72] (n=4) |
| Blocked for reconciliation, game minutes, the team (apart from stuck) | 0.0 [0 to 0] (n=4) |
| Blocks for reconciliation, the team | 0.0 [0 to 0] (n=4) |
| Rescue plans, the team (of them, out) | 0.0 [0 to 0] (n=4) (0.0 [0 to 0] (n=4)) |
| Rescues asked (rounds), the team | 0.0 [0 to 0] (n=4) |
| Rescue spells ended, the team (of them, out; rounds in them) | 0.0 [0 to 0] (n=4) (0.0 [0 to 0] (n=4); 0.0 [0 to 0] (n=4)) |
| Rescue recipes tried first, the team (spells out by a recipe) | 0.0 [0 to 0] (n=4) (0.0 [0 to 0] (n=4)) |
| Game seconds from a spell's last progress to its ask: each seed's median / every ask | - / - |
| Model tokens, the team | 0.0 [0 to 0] (n=4) |
| Lines spoken a game minute (between AI players, and said first to people) | 0.0 [0.0 to 0.0] (n=4) |
| Lines between AI players said / said first to people / meetings noted with nobody to hear | 0.0 [0 to 0] (n=4) / 0.0 [0 to 0] (n=4) / 0.0 [0 to 1] (n=4) |
| First to wooden_tool, game minutes (a seed not reaching it counted as later than all) | 1.55 [0.3 to 2.6] (reached on 4 of 4) |
| First to stone_tools, game minutes (a seed not reaching it counted as later than all) | 2.45 [1.1 to 4.0] (reached on 4 of 4) |
| First to iron_ingot, game minutes (a seed not reaching it counted as later than all) | 8.65 [7.9 to 10.6] (reached on 4 of 4) |
| First to iron_pickaxe, game minutes (a seed not reaching it counted as later than all) | 33.0 [18.6 to 41.4] (reached on 4 of 4) |
| First to diamond, game minutes (a seed not reaching it counted as later than all) | not reached [50.6 to not reached] (reached on 2 of 4) |
| First to obsidian, game minutes (a seed not reaching it counted as later than all) | 82.5 [62.0 to 105.1] (reached on 4 of 4) |
| First to portal_lit, game minutes (a seed not reaching it counted as later than all) | 84.85 [63.7 to 105.9] (reached on 4 of 4) |
| First to nether_entered, game minutes (a seed not reaching it counted as later than all) | not reached [175.7 to not reached] (reached on 1 of 4) |

Stages: 0 wooden_tool, 1 stone_tools, 2 iron_ingot, 3 iron_pickaxe, 4 diamond, 5 obsidian, 6 portal_lit, 7 nether_entered, 8 blaze_rods, 9 eyes, 10 stronghold, 11 end, 12 dragon.

Deaths by cause, all seeds: skeleton 7, cave_spider 4, zombie 3, witch 2, creeper 2, fall 1, piglin 1, lava 1.

Stuck spells by kind, all seeds (F-26c): water loop 1 (2%), no walkable route 18 (33%), hole or pit 17 (31%), hemmed in 11 (20%), waiting for daylight or a teammate 1 (2%), mining for a find 3 (6%), busy-work loop 3 (6%).

Deaths by kind, all seeds (F-26c): lava 1 (5%), fall 1 (5%), starving with a mob near 2 (10%), cornered 11 (52%), dark melee 1 (5%), other 5 (24%).

| Seed | Ticks run | Team furthest | Deaths/h | Per player: furthest, deaths, stuck spells, RunMetrics (done/blocked, worst repeat, recovered %, walks in vain) |
| --- | --- | --- | --- | --- |
| 101 | 288000 | portal_lit | 0.0 | Kindred: obsidian, 0, 3; Sol: portal_lit, 0, 0; Echo: iron_pickaxe, 0, 18 |
| 202 | 288000 | nether_entered | 1.25 | Kindred: portal_lit, 0, 0; Sol: nether_entered, 3, 3; Echo: obsidian, 2, 1 |
| 20261030 | 288000 | portal_lit | 1.25 | Kindred: iron_pickaxe, 2, 1; Sol: iron_pickaxe, 3, 4; Echo: portal_lit, 0, 0 |
| 303 | 288000 | portal_lit | 2.75 | Kindred: iron_pickaxe, 11, 2; Sol: portal_lit, 0, 22; Echo: portal_lit, 0, 0 |

## The server's load

Each seed's mean tick (over the run, from the server's own last-hundred mean once a game second), its worst tick and when it fell (ticks into the run), the ticks that took over 50 and over 200 ms, and its heap at most. A run from before these were kept shows a dash for them.

| Seed | Mean tick, ms | Worst tick, ms | Worst at tick | Over 50 ms | Over 200 ms | Heap at most, MB |
| --- | --- | --- | --- | --- | --- | --- |
| 101 | 15.65 | 2049.68 | 1 | 1484 | 14 | 1125 |
| 202 | 17.39 | 1549.73 | 135201 | 4181 | 33 | 1069 |
| 20261030 | 16.06 | 7406.99 | 7391 | 1922 | 402 | 1846 |
| 303 | 17.09 | 5121.86 | 40982 | 2381 | 441 | 1492 |
