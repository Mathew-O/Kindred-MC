# How many stuck minutes lie where a change in hand has its condition met

Claude (REFACTOR), 2026-12-26, at the lead's word. Read from the consoles and recordings by [`tools/eval/stuck_by_change.py`](../../../../tools/eval/stuck_by_change.py), beside [`causes.py`](../e40c15/causes.py), whose minutes and causes it uses. To be run again on main-t73.

**main-t72c:** main `624e3df2d`, run 51928218500, ten games of 288,000 ticks: [every stay](main-t72c.csv). The bar is under 24 stuck minutes a game.

**A condition met is counted here as a player freed.** So these are upper bounds, not forecasts. A stay is counted whole where a change's condition is met at all, and a player freed from one thing may be held by the next.

| Seed | Stuck now | Left, conditions met | Left, and the stays played free | Left, and all other deep water |
|---|---|---|---|---|
| 101 | 102.6 | 59.3 | 59.3 | 59.3 |
| 202 | 33.7 | 21.0 | 21.0 | 18.0 |
| 20261030 | 35.8 | 18.2 | 18.2 | 18.2 |
| 303 | 65.7 | 18.0 | 18.0 | 18.0 |
| 31102026 | 108.4 | 27.5 | 27.5 | 18.5 |
| 404 | 29.7 | 24.1 | 24.1 | 24.1 |
| 505 | 162.7 | 24.0 | 24.0 | 21.0 |
| 606 | 47.2 | 30.1 | 30.1 | 30.1 |
| 707 | 18.1 | 15.0 | 15.0 | 15.0 |
| 8675309 | 253.4 | 243.7 | 18.0 | 12.0 |
| **A game** | **85.7** | **48.1** | **25.5** | **23.4** |
| **Under 24** | **1 of 10** | **4 of 10** | **5 of 10** | **7 of 10** |

- **Best case today: 25.5 a game, 5 games of 10 under the bar.** The "played free" stays are two on 8675309, Echo's 186 and Sol's 40 minutes, which came out 5 of 5 on #929, #989 and #1005 ([the list](main-t72c-played.json)).
- **The last column is a wish, not a reading.** It frees every other stay with deep water in it, and nobody has played those.
- "Stuck now" holds the to-and-fro at the portal that the official figure leaves out ([`circles.py`](../after-train/circles.py)); all of it is counted as freed, by F-35c2 and F-35c3.

**main-t73**, run again on the train after: 60.1 minutes a game now, 41.3 with every condition met. [Its unread stays](main-t73-unread.md), [every stay](main-t73.csv).

**main-t74:** 93.2 minutes a game in all four columns. [Every spell of three minutes or more, what reaches it and what does not](main-t74-spells.md).

**e40c17:** 67.9 minutes a game in the same columns; 30.1 if every row in hand works wholly, and still 2 games of 10 under the bar. [Every window, what reaches it and what does not](e40c17-spells.md).

**Thirty games, e40c16's two arms and e40c17:** 81.3 minutes a game; 25.4 and 17 of 30 under the bar if every row in hand works wholly. [Every window by cause, and three proposals](thirty-games.md).

**e40c18:** 57.4 minutes a game; 32.8 and 2 of 10 under the bar if every row in hand works wholly. [By row, and why the nights held for food are three times as many](e40c18-rows.md).

**e40c19:** 69.5 minutes a game; 23.8 and 7 of 10 under the bar if every row named works wholly, most of them not built. [By row, with the stays the clock does not count](e40c19-rows.md).

## The conditions

| Change | Its condition | Minutes it covers | Of them, no other change does |
|---|---|---|---|
| F-25c6n20 | at least 20 walks "Back through the portal for food" refused to one place | 36.0 | 36.0 |
| F-25c6k31 | at least 20 digs "Dig its feet out" cancelled to fight back | 36.0 | 0.0 |
| F-25c6k30 | at least 20 of the leg's moves elsewhere cancelled to fight back | 51.3 | 12.3 |
| F-25c4fz | before the Nether, no pickaxe, and a recorded bag that makes a stone one | 100.7 | 0.0 |
| F-35c2 | walk to the portal and make a way to it take turns 6 times or more, a tenth of the stay | 153.9 | 0.0 |
| F-35c3 | climb to find another way and the way to the portal take turns 6 times or more, a tenth of the stay | 155.2 | 0.0 |
| F-25c6k25 | before the Nether, a farther start for its dig given up in this life | 0.0 | 0.0 |
| F-25c4ey | hurt and out of food a tenth of the stay, an animal hunted within 256 blocks before | 76.1 | 18.1 |
| F-25c4ev | at least 50 back-offs completed | 0.0 | 0.0 |
| F-25c4ej | waits in the Overworld with every step of a look more than 192 from home (#918; these minutes only) | 44.5 | 3.1 |

A stay can meet more than one, so the rows don't add up. None of these changes is in the build that was run.

## What it leaves out

- **Water no stuck figure sees: 134 minutes, 13 a game.** The bot's stuck clock takes "Get out of the water" for a safety step and doesn't run during it (`passive`, `PortalRunCampaign`). 202 Echo was in one place under that step for 71 minutes to the end of the run, 505 Kindred for 26, 707 Sol for 15, and none of that is in the official figure, in [`missed_stuck.py`](../../../../tools/eval/missed_stuck.py)'s or in the table above. STRONGHOLD found the first two. The narrower rule the lead set for the bar gives 18 a game, [with both batches read again](clock-not-running.md).
- **F-25c6i18:** it acts by how long a player stands at an edge in a fight, which no console line says, so it isn't counted. Its hop out of sight is still open.
- **Changes known only by their row:** those whose condition prints no line and shows in no recording.
- **What a freed player does next,** and what a change costs elsewhere.
- **Conditions are thresholds I chose** (20 refusals, 50 back-offs, 6 turns). They tell a stay a change speaks to from one it brushes; another number would move the edges.
- **#918 is counted by its own minutes only,** and only where every step of a look is over 192 from the player's first goal. The ground may still refuse the walk it now allows. **5.5 of its 44.5 minutes on main-t72c aren't its own** (STRONGHOLD): 20261030 Sol, tick 166680, was at Y 43 under a lake with no pickaxe and asked for a climb out, never for a look. So 39.0 meet it. The sums stay as they are, since another change's condition covers that stay.
- Ticks between two known ones are reckoned by lines, so a minute is about a minute.

## To run it on another build

```
python3 tools/eval/stuck_by_change.py <run dir> --landed F-25c6n20,F-35c2 --csv docs/evidence/eval/stuck-by-change/<name>.csv
```

`--landed` names the changes already in that build; their conditions are then not counted. With both F-35c2 and F-35c3 landed, the to-and-fro at the portal stays in "left" too. Without `--played`, deep water stays in "left".
