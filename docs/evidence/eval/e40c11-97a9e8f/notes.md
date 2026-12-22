# e40c11-97a9e8f: runner notes (rung c batch, stopped at six seeds; not a qualifying batch)

Date: 2026-12-22 (run 2026-12-22)
Agent / branch: Claude RUNNER 2 / `claude/e40c11-97a9e8f-1222`
Status: **not a qualifying batch.** Six of ten seeds, stopped early at the lead's word, because the build predates #733
(F-25c6j5) and #747 (F-25c6k3j), the two fixes aimed at the End leg's Prepare latch, which is most of this batch's stuck
time. There is no code change and no release gate.

## Setup
- **Build:** main 97a9e8f7, built here and passed by `--jar` (sha256
  713261ec708902e2564fb3b8755429071d6a4f149731e48bd27336b0447d57bb).
- **Protocol:** e40c8's settings: `goal=dragon; ticks=288000`, earned, strategist off, two at a time, replays on,
  run.py at f0dc4628, `--keep-world`. Seeds in e40c10's order; the activity cap was the product's default (2 h a UTC
  day, not set: the eval had no way to set it before E-40c12a).
- **Seeds run:** 101, 202, 20261030, 303, 31102026, 404. Not run: 505, 606, 707, 8675309.
- **Completion:** 6 of 6 ran 288,000 ticks, complete, 0 item violations, no hung stop.
- **Consoles, eval-results, death tables and the counting scripts:** on `claude/corpus-data-e40c11-consoles-1222`
  (fac570d7); the eval-results are also here.
- **Scoring:** main's score.py with `--no-metrics` over the six seeds ([summary](summary.md)).

## Cuts and stops: environment and queue, not engine results

| Pair | When | What | Counted |
| --- | --- | --- | --- |
| 1 (101, 202) | 12-22, started 02:21:31, cut at about 02:49 | the container restarted | no; folders set aside, re-run whole from 02:50:01 on the same jar |
| 3 (31102026, 404) | 12-22 07:48:52 | the batch driver stopped at the lead's word; the pair already running was left to finish | yes: both ran to 288,000 ticks (exit 0 in run.py's own output; the driver's exit line was not written) |
| 4, 5 (505, 606; 707, 8675309) | | not run | |

## The exit criteria (six seeds; not a qualifying batch)

Stuck time is team stuck minutes over the run's 240 game minutes, as in e40c8 to e40c10. **The bar figure leaves out
time out of allowance, from the numerator and the denominator alike** (the lead's ruling, 2026-12-22): stuck minutes
outside allowance-blocked time over (240 − out-of-allowance player-minutes ÷ 3). The raw figure stays beside it.

| Criterion (bar) | e40c10-5de0ed6, the same six seeds | e40c11-97a9e8f (six seeds) |
| --- | --- | --- |
| Seeds with stuck time under a tenth of the run | 5 of 6 (303 71.2%) | **0 of 6** (the bar figure; raw 0 of 6) |
| Median deaths a game hour (≤ 0.5) | 0.625 | **1.00** |
| Median first iron pickaxe, game minutes (< 30) | 19.3 | 18.3 |
| Lit portals | 6 of 6 | 6 of 6 |
| Nether entered | 3 of 6 | 5 of 6 |

### Per seed, e40c11

| Seed | Stuck raw, team min (% of 240) | Of it latched | Out of allowance, player-min | Stuck for the bar (% of active) | Deaths (a game hour) | Iron pickaxe, min | Portal lit, min | Nether entered, min |
|---|---|---|---|---|---|---|---|---|
| 101 | 290.7 (121.1%) | 269.7 | 0.0 | 290.7 (121.1%) | 1 (0.25) | 13.9 | 56.8 | 57.6 |
| 202 | 57.0 (23.8%) | 0.0 | 117.5 | 21.0 (10.5%) | 5 (1.25) | 26.0 | 111.5 | 164.1 |
| 20261030 | 241.7 (100.7%) | 181.7 | 0.0 | 241.7 (100.7%) | 4 (1.00) | 19.8 | 32.4 | 33.5 |
| 303 | 232.7 (97.0%) | 160.7 | 0.0 | 232.7 (97.0%) | 4 (1.00) | 16.8 | 41.7 | 114.1 |
| 31102026 | 74.3 (31.0%) | 32.3 | 0.0 | 74.3 (31.0%) | 3 (0.75) | 21.8 | 161.0 | - |
| 404 | 238.1 (99.2%) | 142.1 | 0.0 | 238.1 (99.2%) | 5 (1.25) | 15.2 | 71.9 | 73.1 |

seeds 6; stuck under 10% (bar figure): 0 of 6; median deaths/h 1.000; median first iron pickaxe 18.3 min; portals lit 6 of 6; Nether entered 5 of 6

### Per seed, e40c10 (the same six seeds, for comparison)

| Seed | Stuck raw, team min (% of 240) | Of it latched | Out of allowance, player-min | Stuck for the bar (% of active) | Deaths (a game hour) | Iron pickaxe, min | Portal lit, min | Nether entered, min |
|---|---|---|---|---|---|---|---|---|
| 101 | 0.0 (0.0%) | 0.0 | 0.0 | 0.0 (0.0%) | 3 (0.75) | 18.7 | 40.7 | 50.8 |
| 202 | 3.0 (1.2%) | 0.0 | 0.0 | 3.0 (1.2%) | 2 (0.50) | 16.4 | 69.7 | 133.3 |
| 20261030 | 6.0 (2.5%) | 0.0 | 0.0 | 6.0 (2.5%) | 4 (1.00) | 19.9 | 65.9 | - |
| 303 | 171.0 (71.2%) | 0.0 | 0.0 | 171.0 (71.2%) | 2 (0.50) | 31.5 | 41.6 | 98.0 |
| 31102026 | 3.0 (1.2%) | 0.0 | 0.0 | 3.0 (1.2%) | 1 (0.25) | 29.5 | 61.6 | - |
| 404 | 6.0 (2.5%) | 0.0 | 0.0 | 6.0 (2.5%) | 3 (0.75) | 16.9 | 31.5 | - |

seeds 6; stuck under 10% (bar figure): 5 of 6; median deaths/h 0.625; median first iron pickaxe 19.3 min; portals lit 6 of 6; Nether entered 3 of 6

e40c10 records no latched minutes (`legLatchedTicks` was 0 on all ten), so stuck time is not like for like: slice
(f)'s latch counts here and did not there.

## Where the stuck time is

- **The End leg's Prepare latch (F-25c6k3, slices e and f):** 786.5 of the 1,134.5 raw team stuck minutes. The planner
  steps the latch waits on, from the `WAITING … End: Prepare` lines: mostly HUNT with no animal in sight ("Food before
  going through", "Out of food"), then CRAFT "A spare pickaxe" without the makings. On 101, Echo sat on CRAFT (A spare
  pickaxe) from tick 113,497 to the end with about 700 cobblestone, 1 stick and 1 oak plank (its stall replay
  `Echo-117240`); `F-25c6q6` "not the makings" printed 8,545 times. #733 (F-25c6j5) and #747 (F-25c6k3j) aim at
  this; this build predates both. Sent to STRONGHOLD as #747's earned case.
- **Seed 202, out of allowance:** the product's default daily cap ran out at 05:03:14 (2 h 13 min of wall time).
  From then Kindred and Echo had every native step booked and expired (31,415 `F-22c101` drops; Kindred 16,024, Echo
  15,391) and Sol was blocked ("No allowance or eligible accounting interval"). Onsets: Kindred tick 239,806, Sol
  241,441, Echo 241,776; out of allowance 40.2, 38.8 and 38.5 game minutes; no player completed an action after its onset.
  12 of 202's 19 stuck spells fall after its onset (LOOPS's census; NETHER LAVA's diagnosis; F-22c101a). Its bar
  figure is 21.0 ÷ 200.8 = 10.5%, still over. No other seed reached the cap. Their runs took 1 h 33 min (101) to 2 h 24 min (404) of wall time, against 202's 2 h 34 min; the cap counts charged activity, not wall time, so 404 ran past 2 h 13 min without reaching it.
- **The walk to the portal:** 0 walk-to-portal spells and 0 "No route to portal" lines on all six (e40c10: 57 and 723
  on 303 alone), the F-25c6q family holding.

## Stuck time by cause, per seed

Stuck fell from 5 of 6 seeds under a tenth (e40c10) to 0 of 6, on the same seeds. Each seed's stuck minutes are split
into latched and unlatched.

**Latched (F-25c6k3, slice f), by the term of `prepared()` that held it.** This is CENSUS 2's method and data
(`claude/census-latch-e40c11-1222`, 837bab86 and 0822a8e9).
- At 97a9e8f, `StrongholdRunPlanner.prepared()` (line 300) is `portalKnown && (pickaxes ≥ 2 || spareGivenUp) &&
  swordTier ≥ 2 && !due(NETHER_TRIP)`. That is what holds the stage in Prepare.
- The food steps are listed beside it, not in it:
  - "Food before going through" is the F-25c4ea food floor.
  - "Out of food; hunt an animal in sight" is independent of the gate.
- Each spell's term is read off its own step list:
  - **spare:** CRAFT "A spare pickaxe" listed;
  - **sword:** CRAFT "A sword" listed;
  - **not shown:** the starving branch's early return (`if (starving) return steps;`, line 204) cut the list before
    the gate's steps.
- `portalKnown` and `due(NETHER_TRIP)` cannot be read from these lines.
- Pairs 1 and 2 are CENSUS 2's 51 spells, reproduced exactly by its `census.py`. Pair 3 (30 spells) is the same
  script with its seed list extended.
- Per-spell minutes are exact for spells alone between counter anchors and bounded (lo–hi) otherwise; the totals equal
  `legLatchedTicks`.

**Unlatched:** each stuck spell at 3 minutes, in score.py's own F-26c bucket from the player's lines before it.

| Seed | Latched / unlatched, team min | Latched by gate term, min | Unlatched, top three buckets, min |
| --- | --- | --- | --- |
| 101 | 269.7 / 21.0 | spare 203.0 (2 spells); spare and sword 53.7–79.7 (4) | hemmed in 6; busy-work loop 6; hole or pit 6 |
| 202 | 0 / 57.0 | not shown 0.0 (1 spell, 1 tick) | busy-work loop 48; hole or pit 6; mining for a find 3 |
| 20261030 | 181.7 / 60.0 | spare and sword 131.1–153.2 (17); not shown 37.8–43.1 (3) | hemmed in 39; hole or pit 15; busy-work loop 6 |
| 303 | 160.7 / 72.0 | spare 107.6–116.0 (17); spare and sword 24.3–83.3 (7) | hemmed in 33; busy-work loop 21; hole or pit 18 |
| 31102026 | 32.3 / 42.0 | spare and sword 20.0 (2); spare 7.3–20.6 (4) | hole or pit 24; hemmed in 12; busy-work loop 6 |
| 404 | 142.1 / 96.0 | spare and sword 89.2–107.1 (21); not shown 31.3 (1); spare 12.6–12.9 (2) | hemmed in 42; hole or pit 30; busy-work loop 18 |
| All six | 786.5 / 348.0 | spare 330.5–352.5 (25); spare and sword 318.3–443.3 (51); not shown 69.1–74.4 (5) | |

The spare pickaxe is listed in 76 of the 81 latched spells and the sword in 51. The 5 "not shown" spells are:
- 20261030 Echo ×3: by CENSUS 2's read, the portal was known, Echo was hurt and unfed, and its spell before listed the
  spare. The spare is likely.
- 404 ×1 (31.3 min).
- 202 Sol ×1 (1 tick).

**What the latched players were doing meanwhile (the co-listed food steps, not gate terms).** Spells listing each
step, with their latched minutes:
- HUNT and SEEK_FOOD "Food before going through": 67 spells, 504.0–606.8 min.
- HUNT "Out of food": 30 spells, 223.2–250.6 min.

CENSUS 2 found no animal in sight at start or during in 46 of its 51 spells. The food floor's hunt was mostly "not
offered" (night, below ground, hurt).

F-25c6q6's "not walking to its table for X: not the makings" lines, by player and item:
- 101: Echo stone_pickaxe 8,545.
- 303: Echo shield 224.
- 31102026: Echo stone_pickaxe 6, Kindred stone_pickaxe 7.
- 404: Sol stone_pickaxe 187, Echo stone_pickaxe 5, Sol iron_sword 1.
- 202 and 20261030: none.

### What the merged and open fixes aim at, by their own lines (not asserted to work)

This build has none of them. Each row names the lines to read in e40c12's consoles.

| PR | Aims at | Lines to look for in e40c12 |
| --- | --- | --- |
| #733 (F-25c6j5) | The spare term: the spare given up on its own clocks (then `prepared()` accepts one pickaxe); stone gathered only with a handle; crafting at a table | "goes on without, for the Nether trip: a spare pickaxe (F-25c6j5)"; the gather's "(F-25c6j5)" skips |
| #747 (F-25c6k3j) | The spare and sword terms' makings: the chain toward a stone pickaxe or sword. In the starving branch it adds SEEK_FOOD after HUNT, which by CENSUS 2's read still returns before the gate's steps | "F-25c6k3j:" per step taken and per look for animals; fewer q6 "not the makings" lines for stone_pickaxe |
| #772 (F-25c6k3l) | An iron sword's stick and table, for Prepare's "An iron sword for blazes and endermen" step. That step is not one of `prepared()`'s terms | "F-25c6k3j:" steps toward iron_sword (its adapter path is k3j's `prepareMakings`); q6 lines for iron_sword (1 here, on 404) |
| #768 (F-25c6l5) | A partial block or a block's edge over lava read as a lava floor (the hazard interrupt) | its marker when lava under the feet's cell is not counted. No stuck minutes here are traced to it |
| #776 (F-25c6k3j1, log only) | None. It prints the term that holds Prepare, which this batch can only infer | the "gate: portal t/f, spare t/f (pickaxes n, given up t/f), sword t/f (tier n), trip due t/f" prefix on WAITING lines |

## Seed 202 after its allowance ran out: players who could not defend themselves

From each player's onset (Kindred 05:03:14, Sol 05:03:57, Echo 05:04:06) to the run's end:
- **Kindred:** 711 fight starts (623 against drowned, 88 against skeletons), 713 `native_fight` requests "dropped, its
  reservation expired before acknowledgement (F-22c101)", 0 "fight ends" lines and no native action completed.
  - Its fight-start health held at 20.0 against the drowned from 05:14:26.
  - Then a skeleton: 17.0 at 05:15:05, 14.0, 11.0, 8.0, 5.0 at 05:15:12.
  - It died at 05:15:16, "Kindred was shot by Skeleton" (tick 267,969, night, under cover, armour 0, holding an iron
    pickaxe and a shield, its goal line "Iron: fight back - Fight skeleton (tried elsewhere 4 times)").
  - So: 1 death and 20 health of damage taken while blocked, in about 11 wall seconds, with its fight never run.
- **Sol and Echo:** no fight starts after their onsets, no damage seen, no deaths. Their only actions were cancelled
  (Sol native_break 1; Echo native_break 1, native_goto 2).
- **This is a safety finding in its own right:** a player out of allowance keeps choosing to fight and is attacked, but
  its fight is never run. CENSUS 2 to check it.

## The fights begun at health ≤ 6, each with its situation

The situation comes from the player's own last `goal at …: <stage> - <task>` line before the fight start:
- **blocked:** at or after the player's allowance onset;
- **in Prepare:** stage End: Prepare;
- **fleeing:** the task backs off, takes cover, holes up, retreats or flees;
- **other:** anything else, with its stage shown.

A fight restarts each second or so while it lasts, so the 26 starts are 7 encounters (by player, a few seconds apart).

| Seed | Wall time | Player | Mob | Health at start | Situation | Its last goal line | Mobs within 8 |
|---|---|---|---|---|---|---|---|
| 101 | 03:18:03 | Kindred | spider | 3.5 | other | Iron: fight back - Fight spider | {spider=1} |
| 202 | 04:32:49 | Kindred | cave_spider | 5.5 | other | Wood: fight back - Fight cave_spider | {cave_spider=4} |
| 202 | 04:32:50 | Kindred | cave_spider | 3.9 | other | Wood: fight back - Fight cave_spider | {cave_spider=4} |
| 202 | 04:32:50 | Kindred | cave_spider | 2.3 | other | Wood: fight back - Fight cave_spider | {cave_spider=3} |
| 202 | 04:55:18 | Echo | spider | 3.2 | other | Iron: fight back - Fight spider (tried elsewhere 3 times) | {skeleton=1, spider=1} |
| 202 | 05:15:12 | Kindred | skeleton | 5.0 | blocked | Iron: fight back - Fight skeleton (tried elsewhere 4 times) | {skeleton=1} |
| 202 | 05:15:13 | Kindred | skeleton | 5.0 | blocked | Iron: fight back - Fight skeleton (tried elsewhere 4 times) | {skeleton=1} |
| 202 | 05:15:13 | Kindred | skeleton | 5.0 | blocked | Iron: fight back - Fight skeleton (tried elsewhere 4 times) | {skeleton=1} |
| 20261030 | 05:46:33 | Kindred | magma_cube | 3.2 | other | End: Fortress: fight back - Fight magma_cube | {magma_cube=1} |
| 31102026 | 09:09:29 | Kindred | skeleton | 0.4 | in Prepare | End: Prepare: fight back - Fight skeleton | {skeleton=1} |
| 31102026 | 09:44:55 | Kindred | zombie | 3.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {zombie=1} |
| 31102026 | 09:44:56 | Kindred | zombie | 3.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {zombie=1} |
| 31102026 | 09:44:57 | Kindred | zombie | 3.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {zombie=1} |
| 31102026 | 09:44:57 | Kindred | zombie | 4.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {zombie=1} |
| 31102026 | 09:44:57 | Kindred | zombie | 4.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {zombie=1} |
| 31102026 | 09:44:58 | Kindred | zombie | 4.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {zombie=1} |
| 31102026 | 09:44:58 | Kindred | zombie | 4.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {zombie=1} |
| 31102026 | 09:44:58 | Kindred | zombie | 4.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {husk=1, zombie=1} |
| 31102026 | 09:44:59 | Kindred | zombie | 4.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {husk=1, zombie=1} |
| 31102026 | 09:44:59 | Kindred | zombie | 4.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {husk=1, zombie=1} |
| 31102026 | 09:44:59 | Kindred | zombie | 4.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {husk=1, zombie=1} |
| 31102026 | 09:44:59 | Kindred | zombie | 4.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {husk=1, zombie=1} |
| 31102026 | 09:44:59 | Kindred | zombie | 4.7 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {husk=2, zombie=1} |
| 31102026 | 09:45:00 | Kindred | husk | 2.2 | in Prepare | End: Prepare: fight back - Fight husk (tried elsewhere 2 times) | {husk=2, zombie=1} |
| 31102026 | 09:45:00 | Kindred | zombie | 2.2 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {husk=2, zombie=1} |
| 31102026 | 09:45:01 | Kindred | zombie | 2.2 | in Prepare | End: Prepare: fight back - Fight zombie (tried elsewhere 2 times) | {husk=3, zombie=1} |

By situation, the 26 starts are: in Prepare 17 (two encounters: Kindred on 31102026, one at 0.4 health, then 16
starts in 6 s against a zombie and husks); other 6 (101 Kindred, 202 Kindred x3 and Echo, 20261030 Kindred in the
Fortress); blocked 3 (202 Kindred, the skeleton above). None was flagged as fleeing by its goal line. 5 of the 7
encounters ended in a death:
- 202: Echo (spider, 3.2) and Kindred (skeleton, 5.0, blocked);
- 20261030: Kindred (magma cube, 3.2);
- 31102026: Kindred (skeleton, 0.4; then zombie, 2.2). Script: `lowsituations.py` on the data branch.

## F-25c4ea's pre-registration (#723), evaluated

F-25c4ea (merged 2026-12-22, in this build) pre-registered against e40c10 (`docs/evidence/F-25c4ea.md`). Six seeds,
not a qualifying batch: each item is read as written, on what ran.

| Measure | Regression to act on | e40c11 (6 seeds) | Result |
| --- | --- | --- | --- |
| First iron pickaxe, median | above 30, or above 23.8 (e40c10's 18.8 + 5) | 18.3 min (13.9 to 26.0) | met |
| Portal lit | under 7 of 10 | 6 of 6 | met |
| Deaths a game hour, median | above 0.625 (target 0.5 or under) | 1.00 | **triggered** |
| Food-group deaths (began hurt and out of food, or food 0) | against e40c10's 5 in 32 seed-hours (0.16/h) | 4 in 24 seed-hours (0.17/h) | about level; not the deaths' rise |

**The food group, counted explicitly.** A death counts when its death line's hunger is 0, it starved, or the player's
own goal line within 10 s before it reads "hurt and out of food" / "Out of food". This is a rule applied by script
(`foodgroup.py` on the data branch). It is broader than the e40c10 census's hand count, which put each death in one
group only, so it is applied to both batches on the same six seeds:
- **e40c11:** 4 of 22.
  - 202 Echo, spider, hunger 2, its goal line hurt and out of food.
  - 31102026 Kindred, skeleton at 0.4, goal line hurt and out of food.
  - 404 Kindred, enderman, food 0.
  - 404 Echo, skeleton, food 0.
- **e40c10, the same six seeds:** 8 of 15.
- The census's own count for e40c10, all eight of its seeds: 5 in 32 h.

So the deaths trigger is not carried by the food group. The 22 deaths against e40c10's 15 on the same seeds rose in:
- the Fortress and Nether stages: 6, against 4;
- armour 0: 8, against 4;
- seed 202's fights after its allowance ran out: 1 death.

**The lead's ruling (2026-12-22):** "Deaths trigger examined (lead, 2026-12-22). Food-group deaths didn't rise. By
foodgroup.py they were 0.17/h in e40c11 (4 deaths in 24 seed-hours), against 0.33/h on the same six seeds in e40c10 (8
of 15 deaths in 24 seed-hours). The e40c10 census's own hand count was 0.16/h over eight seeds. So the rise isn't
attributed to F-25c4ea. It sits in the Fortress and Nether stages (6 against 4, with the Nether entered on 5/6 seeds
against 3/6), in armour-0 deaths (8 against 4), and in the one blocked-player death (F-22c101b). F-25c4ea stands."

**For e40c12's census (the lead's word):** count the armour-0 deaths and, for each, whether iron was held unspent at
death. If armour is a lever, it gets a separate row.

## Deaths, classified

Each death: kind; tick and whether in the first 30,000; day or night and sky or cover; armour; in hand and any weapon in
the inventory (from its replay; "?" where there was none); health when the fight began (the last "fight starts"
line within about 4 s); the action and stage at death.

### e40c11 (22 deaths)

| seed | player | kind | tick | <30k | time, sky | armour | in hand | weapon in inv | health at start | action at death | stage |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 101 | Sol | tried to swim in lava to escape Magma Cube | 76928 |  | day, under cover | 6 | iron_sword | yes (iron_sword, stone_sword) | 9.0 (fight magma_cube) | native_lava_escape | End: Fortress: fight back - Take cover from magma_cube |
| 202 | Kindred | Cave Spider | 184733 |  | day, under cover | 6 | stone_sword | yes (bow, stone_sword) | - | Back off from cave_spider | Wood: fight back - Fight cave_spider |
| 202 | Sol | Piglin | 198139 |  | day, under cover | 6 | iron_sword | yes (bow, iron_sword, stone_sword) | 11.1 (fight piglin) | Back off from piglin the way it came | End: Blaze rods: fight back - Back off from piglin (tried el |
| 202 | Echo | Spider | 222807 |  | day, under cover | 6 | stone_sword | yes (bow, stone_sword) | 3.2 (fight spider) | Fight spider | Iron: fight back - Fight spider (tried elsewhere 3 times) |
| 202 | Kindred | Cave Spider | 229015 |  | day, under cover | 7 | stone_sword | yes (bow, stone_sword) | 10.5 (fight cave_spider) | Fight cave_spider | Iron: fight back - Back off from cave_spider |
| 202 | Kindred | Skeleton | 267969 |  | night, under cover | 0 | iron_pickaxe | yes (stone_sword) | 5.0 (fight skeleton) | Back off from skeleton | Iron: fight back - Back off from skeleton (tried elsewhere 4 |
| 20261030 | Kindred | Magma Cube | 42341 |  | day, under cover | 6 | cobblestone | yes (stone_sword) | 3.2 (fight magma_cube) | Fight magma_cube | End: Fortress: fight back - Fight magma_cube |
| 20261030 | Sol | Magma Cube | 64343 |  | day, under cover | 6 | stone_sword | yes (stone_sword) | 9.6 (fight magma_cube) | Back off from magma_cube the way it came | End: Fortress: inventory full - Drop surplus cobblestone |
| 20261030 | Echo | Zombie | 195535 |  | day, under the sky | 6 | cobblestone | ? | - | dig toward elsewhere: step down | End: Prepare: no progress here for a while - dig toward else |
| 20261030 | Kindred | Pillager | 197119 |  | day, under the sky | 0 | dirt | ? | - | native_goto | Interrupted: dig toward elsewhere: advance |
| 303 | Kindred | suffocated in a wall | 126915 |  | day, under cover | 6 | dirt | yes (bow, iron_sword, stone_sword) | - | make a way elsewhere: walk on | End: Prepare: no progress here for a while - make a way else |
| 303 | Sol | was burned to a crisp while fighting Ghast | 138487 |  | day, under cover | 6 | mutton | yes (stone_sword) | - | native_eat | End: Blaze rods: heal before going on (tried elsewhere 4 tim |
| 303 | Sol | Skeleton | 243534 |  | night, under the sky | 0 | dirt | no | 10.5 (fight skeleton) | Fight skeleton | End: Prepare: fight back - Fight zombie (tried elsewhere 5 t |
| 303 | Sol | Skeleton | 270138 |  | night, under the sky | 0 | dirt | no | - | native_place | End: Prepare: fight back - Take cover from skeleton |
| 31102026 | Echo | Skeleton | 46483 |  | night, under cover | 0 | nothing | yes (stone_sword) | - | Hole up: recover behind the wall | Iron: outmatched - Hole up: recover behind the wall |
| 31102026 | Kindred | Skeleton | 197311 |  | day, under cover | 6 | iron_sword | yes (iron_sword, stone_sword) | 0.4 (fight skeleton) | Fight skeleton | End: Prepare: fight back - Fight skeleton |
| 31102026 | Kindred | Zombie | 283127 |  | night, under cover | 0 | sand | no | 2.2 (fight zombie) | Fight zombie | End: Prepare: fight back - Fight husk (tried elsewhere 2 tim |
| 404 | Sol | tried to swim in lava | 38050 |  | night, under cover | 6 | water_bucket | yes (stone_sword) | - | native_retreat | Iron: Cast the portal frame from lava and water - Cast: fill |
| 404 | Kindred | Enderman | 88338 |  | night, under cover | 6 | stone_pickaxe | yes (stone_sword) | - | Hole up: back into the passage | End: Prepare: inventory full - Drop surplus raw copper |
| 404 | Echo | Skeleton | 91808 |  | day, under cover | 6 | cobbled_deepslate | yes (iron_sword, stone_sword) | - | Back off from skeleton | End: Fortress: inventory full - Drop surplus bone |
| 404 | Sol | Creeper | 168675 |  | day, under cover | 0 | stone_sword | yes (stone_sword) | 16.0 (fight creeper) | Fight creeper | End: Prepare: fight back - Fight creeper (tried elsewhere 2  |
| 404 | Echo | Skeleton | 199001 |  | day, under the sky | 0 | nothing | ? | - | Back off from skeleton | End: Prepare: fight back - Take cover from skeleton (tried e |

Night under the sky 2; armour 0, 8; no weapon in the inventory 3; a fight begun at health ≤ 6, 5; in the first 30k 0;
in a Nether stage (Fortress, Blaze rods) 6.

### e40c10, the same six seeds (15 deaths)

| seed | player | kind | tick | <30k | time, sky | armour | in hand | weapon in inv | health at start | action at death | stage |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 101 | Sol | Zombie | 30008 |  | day, under cover | 6 | stone_pickaxe | yes (bow, iron_sword, stone_sword) | - | Back off from zombie | Iron: fight back - Back off from zombie the way it came |
| 101 | Echo | tried to swim in lava to escape Ghast | 61388 |  | day, under cover | 6 | cooked_porkchop | yes (bow, stone_sword) | - | native_lava_escape | End: Fortress: heal before going on |
| 101 | Echo | Zombie | 241653 |  | day, under cover | 0 | dirt | yes (bow) | 8.5 (fight zombie) | Fight zombie | End: Prepare: fight back - Fight zombie |
| 202 | Kindred | Skeleton | 74563 |  | day, under cover | 6 | cobblestone | yes (stone_sword) | - | Back off from skeleton | Iron: outmatched - Hole up: recover behind the wall |
| 202 | Kindred | tried to swim in lava | 161187 |  | day, under cover | 6 | iron_sword | yes (iron_sword, stone_sword) | 20.0 (fight piglin) | native_lava_escape | End: Blaze rods: heal before going on |
| 20261030 | Sol | Wolf | 49545 |  | day, under the sky | 6 | nothing | yes (stone_sword) | - | Explore south for animals | Iron: hurt and out of food - Explore south for animals |
| 20261030 | Sol | Zombie | 81030 |  | day, under cover | 6 | stone_sword | yes (stone_sword) | - | Back off from creeper the way it came | Done: fight back - Fight zombie |
| 20261030 | Sol | Zombie | 86253 |  | night, under cover | 0 | spruce_sapling | no | - | Hole up: back into the passage | End: Prepare: fight back - Back off from zombie |
| 20261030 | Kindred | suffocated in a wall | 271232 |  | day, under cover | 6 | nothing | yes (bow, stone_sword) | - | Dig out of the wall at 25, 87, 12 | End: Prepare: stuck in a wall - Dig out of the wall at 25, 8 |
| 303 | Sol | Magma Cube | 124404 |  | day, under cover | 6 | stone_sword | yes (stone_sword) | 1.8 (fight magma_cube) | Fight magma_cube | End: Blaze rods: fight back - Fight magma_cube (tried elsewh |
| 303 | Kindred | Blaze | 196006 |  | day, under cover | 6 | dirt | yes (iron_sword, stone_sword) | - | Keep behind cover from blaze | End: Blaze rods: Keep behind cover from blaze (tried elsewhe |
| 31102026 | Sol | Zombie | 34580 |  | day, under cover | 0 | stone_sword | yes (stone_sword) | 1.0 (fight zombie) | Fight zombie | Wood: fight back - Fight zombie |
| 404 | Echo | Skeleton | 58526 |  | day, under cover | 0 | stone_pickaxe | yes (stone_sword) | - | Climb toward the surface for food: clear 24, 4, -13 | End: Prepare: fight back - Take cover from skeleton |
| 404 | Sol | Skeleton | 78770 |  | day, under the sky | 6 | stone_sword | yes (stone_sword) | 11.3 (fight skeleton) | Back off from skeleton | End: Prepare: fight back - Take cover from skeleton |
| 404 | Kindred | Skeleton | 240301 |  | day, under cover | 6 | stone_sword | yes (stone_sword) | 3.4 (fight zombie) | Explore west for animals | End: Prepare: fight back - Take cover from skeleton |

Night under the sky 0; armour 0, 4; no weapon 1; a fight begun at health ≤ 6, 3; first 30k 0; Nether stage 4.

## Fights begun at low health

From each console's "fight starts … health X" lines; a death counts as in such a fight when the last fight start before
it, within about 4 s, read health ≤ 6.

| Seed | e40c11: fights / begun ≤ 6 / deaths in one | e40c10: fights / begun ≤ 6 / deaths in one |
| --- | --- | --- |
| 101 | 14 / 1 / 0 | 50 / 0 / 0 |
| 202 | 802 / 7 / 2 | 24 / 0 / 0 |
| 20261030 | 19 / 1 / 1 | 38 / 0 / 0 |
| 303 | 47 / 0 / 0 | 35 / 4 / 1 |
| 31102026 | 43 / 17 / 2 | 35 / 1 / 1 |
| 404 | 20 / 0 / 0 | 38 / 1 / 1 |
| All | 945 / 26 / 5 | 220 / 6 / 3 |

202's fights split at its allowance onset: 91 before, 711 after (Kindred 748 of the 802); begun at ≤ 6, 4 before and 3
after.

## What follows

e40c12 runs on train 53's merge commit (with #733, #747, F-22c101a and E-40c12a), `cap=24`, the same seeds in the same
order, so the two compare directly.
