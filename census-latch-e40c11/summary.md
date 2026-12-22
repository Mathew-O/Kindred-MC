# Prepare-latch census, e40c11 (97a9e8f), seeds 101, 202, 20261030, 303

Read-only census of the four gzipped consoles and eval-result.json files. Scripts: `census.py` (spells, `spells.csv`, `spells.json`) and `summary.py` (this file), in this folder.

## Definition of a latched spell

Taken from the source at 97a9e8f (`PortalRunCampaign.legHeadway`, `LegHeadwayClock`, `StrongholdLeg`):

* When the End trip's Prepare stage has no step that gives a task, its headway is `waiting for a feasible step (Prepare)`, target `-`, distance `-progressMarks`. After 3,600 ticks of *working* passes at that key with no new best, the leg logs `X leg made no headway: waiting for a feasible step (Prepare), -, 3601 ticks, best -N off (F-25c6k3)`, counts a stuck spell (its tick is the matching entry of eval-result `stuck[]`), and, since this stage is "one spell a stall", sets the clock spent (`spellCountedOnce`).
* **A latched spell starts at that line** and lasts while the key stays the same and no headway is made. While it lasts, every tick of a *working* pass (not a wait: dug in, a passive step such as "Climb to find another way", the leg's own move elsewhere, or another step of the plan with no headway of its own) is added to `legLatchedTicks`. It **ends** at the first headway (a new progress mark: a record gain in the tracked materials or a new 8x8x8 cell stood on outside the leg's move elsewhere) or a change of key / leg reset (another End stage with headway, another goal). **The end is never logged.**
* So each spell's latched ticks are fixed by counters, not by the end line: `leg still without headway 3601 ticks after its spell: ... N ticks latched in all` gives the run's cumulative total at a moment when the current spell had latched exactly the logged 3601 (worked == latched within a spell), and eval-result `legLatchedTicks` gives the final total. Blocks of spells between two such anchors have an exact total; a block of one spell is exact; inside a multi-spell block each spell is bounded by its wall window: the latch must end at least 3,601 ticks before the same player's next spell (it needs headway and then 3,601 more worked ticks), or by the run end (288,000), or when the player's goal lines leave `End: Prepare` (used as an upper bound; 2 spells).
* `minutes` = latched game minutes (latched ticks / 1200), exact or `lo-hi`. `end_tick` = `start+latched_lo .. upper bound`. Start ticks are the eval `stuck[]` ticks (all 51 matched within 400 ticks of the interpolated line time). Other line ticks are interpolated by wall clock between the `Evaluation run: thinking at tick N` lines (every 12,000 ticks); expect a few hundred ticks of error. 200 ticks of slack were allowed on wall windows (eval and campaign tick counters differ by ~160).

## Totals per seed and player

| seed | player | spells | latched min (sum of per-spell, lo-hi) | legLatchedTicks/1200 | anchors used | "waiting for a feasible step" goal-state time in windows (min, cross-check) |
|---|---|---|---|---|---|---|
| 101 | Kindred | 1 | 61.2-61.2 (blocks sum exactly to 61.2) | 61.2 | 1 "latched in all" lines + final | 61.3 |
| 101 | Sol | 4 | 53.7-79.8 (blocks sum exactly to 66.7) | 66.7 | 1 "latched in all" lines + final | 66.0 |
| 101 | Echo | 1 | 141.8-141.8 (blocks sum exactly to 141.8) | 141.8 | 1 "latched in all" lines + final | 141.8 |
| 202 | Kindred | 0 | 0.0-0.0 (blocks sum exactly to 0.0) | 0.0 | 0 "latched in all" lines + final | 0.0 |
| 202 | Sol | 1 | 0.0-0.0 (blocks sum exactly to 0.0) | 0.0 | 0 "latched in all" lines + final | 0.0 |
| 202 | Echo | 0 | 0.0-0.0 (blocks sum exactly to 0.0) | 0.0 | 0 "latched in all" lines + final | 0.0 |
| 20261030 | Kindred | 7 | 35.6-47.6 (blocks sum exactly to 41.4) | 41.4 | 3 "latched in all" lines + final | 47.5 |
| 20261030 | Sol | 3 | 85.4-85.4 (blocks sum exactly to 85.4) | 85.4 | 3 "latched in all" lines + final | 85.0 |
| 20261030 | Echo | 10 | 48.0-63.6 (blocks sum exactly to 54.9) | 54.9 | 4 "latched in all" lines + final | 55.2 |
| 303 | Kindred | 6 | 57.3-57.4 (blocks sum exactly to 57.3) | 57.3 | 3 "latched in all" lines + final | 62.2 |
| 303 | Sol | 11 | 24.3-91.0 (blocks sum exactly to 52.7) | 52.7 | 3 "latched in all" lines + final | 65.2 |
| 303 | Echo | 7 | 50.4-51.0 (blocks sum exactly to 50.7) | 50.7 | 6 "latched in all" lines + final | 53.1 |

The per-spell latched ticks are derived from the counters, so they sum exactly to `legLatchedTicks` by construction; every "latched in all" anchor was consistent (no block came out negative or above its wall window, except 101 Kindred: 73,382 latched against a 73,380-tick window from its stuck tick to 288,000, within the counters' offset). The independent cross-check is the time the player's goal line read `End: Prepare: waiting for a feasible step` inside the windows: it tracks the latched totals closely where the latch held to the window's end (101 Echo 141.8 latched vs ~141.8 in that state; 101 Kindred 61.2 vs ~61.3), and exceeds them where the latch probably ended early in the window (it counts wall time in that state after the latch too). Every latch line in these logs is the Prepare stage: no other stage made a `leg made no headway` line, so all of `legLatchedTicks` is Prepare latch. 202's three players: Kindred and Echo 0 (never latched), Sol 1 tick.

## Latched minutes by waited-on step

Steps are those of the spell's own `sets aside nothing ... its steps:` line (identical in every case to the `WAITING` line's "the End trip's" list, which is logged once per spell). A spell waiting on several steps is counted under each. Every status logged was `no task`. Ranges are the sums of per-spell lo/hi.

| step | spells | latched min | statuses |
|---|---|---|---|
| CRAFT "A spare pickaxe" | 47 | 520.0-635.7 | no task |
| HUNT "Food before going through" | 41 | 378.1-457.6 | no task |
| SEEK_FOOD "Food before going through" | 41 | 378.1-457.6 | no task |
| CRAFT "A sword" | 28 | 209.3-316.6 | no task |
| HUNT "Out of food" | 16 | 133.4-144.4 | no task |
| FOLLOW_UP "Craft 1 bed for the End fight" | 11 | 53.4-99.0 | no task |
| CRAFT "A shield against fireballs" | 7 | 50.4-51.0 | no task |
| CRAFT "A boat for crossing water" | 4 | 7.2-9.8 | no task |
| FOLLOW_UP "Gather 12 food for the Nether trip" | 1 | 0.0-0.0 | no task |

By combination (the exact list):

| combination | spells | latched min |
|---|---|---|
| CRAFT "A spare pickaxe" | 5 | 141.8-149.5 |
| HUNT "Food before going through" + SEEK_FOOD "Food before going through" + CRAFT "A spare pickaxe" + CRAFT "A sword" | 15 | 110.7-167.3 |
| HUNT "Food before going through" + SEEK_FOOD "Food before going through" + CRAFT "A spare pickaxe" | 4 | 118.4-118.4 |
| HUNT "Out of food" + HUNT "Food before going through" + SEEK_FOOD "Food before going through" + CRAFT "A spare pickaxe" + CRAFT "A sword" | 6 | 88.4-91.4 |
| HUNT "Food before going through" + SEEK_FOOD "Food before going through" + FOLLOW_UP "Craft 1 bed for the End fight" + CRAFT "A shield against fireballs" + CRAFT "A spare pickaxe" | 7 | 50.4-51.0 |
| HUNT "Out of food" | 3 | 37.8-43.1 |
| FOLLOW_UP "Craft 1 bed for the End fight" + CRAFT "A spare pickaxe" + CRAFT "A sword" | 2 | 0.0-28.5 |
| HUNT "Food before going through" + SEEK_FOOD "Food before going through" + FOLLOW_UP "Craft 1 bed for the End fight" + CRAFT "A spare pickaxe" + CRAFT "A sword" | 2 | 3.0-19.6 |
| HUNT "Out of food" + HUNT "Food before going through" + SEEK_FOOD "Food before going through" + CRAFT "A spare pickaxe" + CRAFT "A sword" + CRAFT "A boat for crossing water" | 3 | 7.2-9.8 |
| HUNT "Out of food" + HUNT "Food before going through" + SEEK_FOOD "Food before going through" + CRAFT "A spare pickaxe" | 3 | 0.0-0.1 |
| HUNT "Out of food" + HUNT "Food before going through" + SEEK_FOOD "Food before going through" + CRAFT "A boat for crossing water" + FOLLOW_UP "Gather 12 food for the Nether trip" | 1 | 0.0-0.0 |

## Animals in sight (the player's own lines only)

Evidence searched in each player's own lines: `Approach|Hunt <cow|pig|sheep|chicken|rabbit|...>` (goal lines, native task lines, food-floor lines), `To where it last saw game`, `Land, then back to where it saw game` (a remembered sighting), and the negative food-floor statuses. Start = within 1,200 ticks of the spell start; during = from the start to the window's upper bound (which can run past the unlogged latch end).

* Spells with no animal in sight at start and none seen during: **46 of 51**, latched 540.0-629.1 min.
* Of the 44 spells waiting on HUNT or SEEK_FOOD, with nothing in sight at start nor during: **40**, latched 398.1-466.2 min (all HUNT-waiting spells: 415.9-500.7 min).
* Spells with an animal logged:
  * 303 Kindred spell at 103860 (latched 0.0-0.0 min; latch ends between ~103860 and 107599): start: none logged; during: {'Approach sheep': 10, 'Hunt sheep': 8}; first: [06:13:33 ~t106996] Kindred goal at 48 103 59: End: Prepare: Gather 3 wool for the End fight - Approach sheep for wool (tried elsewhere 1 time)
  * 303 Sol spell at 155980 (latched 14.8-14.8 min; latch ends between ~173773 and 181159): start: none logged; during: {'Approach sheep': 103, '(remembered) To where it last saw game': 17, '(remembered) back to where it saw game': 7, 'Hunt sheep': 114}; first: [06:43:47 ~t176770] Sol goal at 141 118 109: End: Prepare: hurt and out of food - Approach sheep (tried elsewhere 1 time)
  * 303 Sol spell at 184760 (latched 3.0-17.5 min; latch ends between ~188361 and 205539): start: none logged; during: {'Approach pig': 75, '(remembered) To where it last saw game': 41, '(remembered) back to where it saw game': 13, 'Hunt pig': 58, 'Approach cow': 41, 'Hunt cow': 30, 'Approach sheep': 30, 'Hunt sheep': 29}; first: [06:56:50 ~t203000] Sol food floor: 0 of 3 edible, before going through; Approach pig (F-25c4ea)
  * 303 Sol spell at 228520 (latched 0.0-2.1 min; latch ends between ~228520 and 230859): start: [07:09:29] Sol food floor: 0 of 3 edible, before going through; Approach pig (F-25c4ea); during: {'Approach pig': 51, '(remembered) To where it last saw game': 18, '(remembered) back to where it saw game': 10, 'Hunt pig': 34, 'Approach sheep': 109, 'Hunt sheep': 87, 'Approach chicken': 9, 'Hunt chicken': 4}; first: [07:09:29 ~t228566] Sol food floor: 0 of 3 edible, before going through; Approach pig (F-25c4ea)
  * 303 Sol spell at 234460 (latched 0.0-15.2 min; latch ends between ~234460 and 252479): start: none logged; during: {'Approach cow': 127, 'Hunt cow': 103, '(remembered) To where it last saw game': 117, '(remembered) back to where it saw game': 64}; first: [07:19:59 ~t248422] Sol goal at -67 81 75: End: Prepare: hurt and out of food - Approach cow
  * So only 303 Sol at 228520 has an animal logged at its start (it went after a pig within a second); in the other four the first sighting may fall after the latch ended (303 Kindred at 103860 certainly does: its latch was at most 50 ticks).
* Why "HUNT ... no task" so often: the food floor's hunt (`Food before going through`) is not even offered out of daylight, below ground, in a pit or hurt; the food-floor line says which (`not offered (night|below ground|in a pit|hurt|its crossing held for food)`), and only `before going through; nothing: its one look spent` / `nothing: no game in sight` mean it looked and saw no game. Per-spell counts of these statuses are in the CSV (`animal_in_sight_start`, `animal_seen_during`). The `Out of food` HUNT is not logged when it finds nothing.

## Waiting on HUNT/SEEK_FOOD while holding edible food

Food held = the count in the food-floor line nearest the spell start (`food floor: N of 3 edible ...` / `holds N edible, the floor met`), used only within 1,200 ticks of the start. The floor steps are planned only below 3 edible held; `HUNT "Out of food"` only with 0 held and food level <= 14 (or hurt and < 18), and alone (the starving case) when hurt with 0 held and food level < 18.

* Spells waiting on HUNT/SEEK_FOOD while holding >= 1 edible item: **4**, latched 33.5-34.0 min: 303 Echo at 123600 (held 1, latched 11.2-11.5 min); 303 Echo at 156680 (held 1, latched 0.0-0.3 min); 303 Echo at 160420 (held 1, latched 14.7-14.7 min); 303 Echo at 204260 (held 1, latched 7.6-7.6 min).
* Waiting on them with 0 held: 38 spells, latched 344.7-424.1 min.
* No food line within 1,200 ticks of the start: 2 spells (20261030 Echo at 81760; 20261030 Echo at 171020); the step list itself bounds them (floor steps: < 3 held; `Out of food`: 0 held).
* Hunger (food level) is logged only in fight start/end lines, death lines and portal crossings, so for most spells the nearest value is many game minutes old (see `hunger_at_start`); it cannot be stated at the start of most spells.

## CRAFT steps: makings

* 48 spells wait on CRAFT (spare pickaxe in 47), latched 520.0-635.7 min.
* Spells with any makings line (`cannot make ... not the makings`, `F-25c6q6: not walking to its table for X: not the makings`, `sets no table down`, or a `native_craft COMPLETED`) in their window:
  * 101 Echo at 117080 (latched 141.8-141.8 min): {'cannot make stone_pickaxe at the table in reach: not the makings': 2, 'F-25c6q6: not walking to its table for stone_pickaxe: not the makings': 8545}; materials picked up: none
  * 20261030 Echo at 242920 (latched 0.0-0.5 min): {'native_craft COMPLETED [Craft spruce planks]': 3, 'native_craft COMPLETED [Craft stick]': 3}; materials picked up: {'spruce_log': 2}
  * 303 Sol at 132560 (latched 0.0-0.4 min): {'native_craft COMPLETED [Craft stone pickaxe]': 2}; materials picked up: {'cobblestone': 64}
* All other CRAFT spells (45): no makings line at all. `craft()` logs nothing when there is no crafting table within 16 blocks (or 4.5) and none carried to set down; then it cannot be told from the log whether the makings (3 cobblestone-type + 2 sticks) were held. Where the step list also had `CRAFT "A boat for crossing water"`, the planner held >= 5 planks (or planks + 4 x logs >= 5) at that pass, i.e. wood for sticks.

## Evidence line formats relied on

* `X leg made no headway: waiting for a feasible step (Prepare), -, 3601 ticks, best -N off (F-25c6k3)` - spell start (tick from eval `stuck[]`).
* `X sets aside nothing: no headway while waiting for a feasible step (Prepare); its steps: ACTION (why): status; ... (F-25c6k3)` - waited-on steps.
* `WAITING X at x, y, z tick N, spell N (its clock from N), End: Prepare, ...; steps: the End trip's: ...; the portal's: ...` - same list, campaign tick (about 160 ahead of eval ticks).
* `X leg still without headway 3601 ticks after its spell: ...; one spell a stall, N ticks latched in all, still stuck time (F-25c6k3)` - cumulative latched anchor.
* `X leg waiting N ticks: <task> (waiting for a feasible step (Prepare), -) (F-25c6k3)` - a wait at the key (not latched time); `X leg's move elsewhere to P ends after N ticks, not got there (F-25c6k3)`.
* `X goal at x y z: End: <stage>: ...` (only on change) - stage, stage changes, others' activity, time in the `waiting for a feasible step` state.
* `X food floor: N of 3 edible, not offered (<why>) | before going through; <task or nothing: ...> (F-25c4ea)`, `X food floor: holds N edible, the floor met` - food held, why the hunt was or was not tried.
* `fight starts/ends ...: health H, food F, saturation S`, `X died at ...: ... (tick N, ..., hunger N, ...)`, `steps through the portal ...: food F, saturation S, food held ...` - hunger.
* `Approach|Hunt <animal>`, `To where it last saw game at ...`, `Land, then back to where it saw game` - perception.
* `cannot make R at the table in reach: <why>`, `F-25c6q6: not walking to its table for R: not the makings`, `F-25c6q3: its table carried, none placed`, `picked up N minecraft:<item>` - CRAFT makings.
* `Evaluation run: thinking at tick N` - wall-clock-to-tick anchors; eval-result `stuck[].tick`, `deaths[].tick`, `legLatchedTicks`.

## What the logs cannot show

* The latch end (headway or key change) is not logged: per-spell latched minutes are exact only for spells alone between anchors (21 of 51); the rest are bounded.
* Progress marks (record gains, new ground) are not logged, so how a latch ended is inferred only as "headway before the next spell" or "left Prepare".
* Inventory is not dumped: food counts come from food-floor lines only (none at all for 101 Echo, whose steps never included food); stick/plank/cobble holdings for the spare pickaxe are unknown unless a makings line was logged.
* Hunger is logged rarely; values are often tens of game minutes old.
* "Animal in sight" is only what the player's own lines say; the `Out of food` HUNT's failed look and any sighting not acted on leave no line.


## Correction (2026-12-22, after a code read on main a0b247e4)

**The first reading was wrong.** CENSUS 2 first reported the food steps as the biggest lever on current main ("food below
ground"), because HUNT/SEEK_FOOD appear in 44 of 51 spells. They are **co-listed, not gates**:
- "Food before going through" (`FLOOR_THROUGH_HUNT`, `FLOOR_THROUGH`) is the F-25c4ea food floor, added in
  `StrongholdRunPlanner.plan` (lines 237–240 on a0b247e4) whenever edible food is below `FOOD_FLOOR` (3) in Prepare or the
  Nether. It is independent of the NETHER_TRIP give-up, which is why it stays listed after the give-up fires.
- "Out of food; hunt an animal in sight" (lines 207–208) is likewise independent of the give-up.
- Neither is a term of `prepared()` (line 300): `portalKnown && (pickaxes >= 2 || spareGivenUp) && swordTier >= 2 &&
  !due(NETHER_TRIP)`. That function is what holds the stage in Prepare.

So the latch is held by `prepared()`: the spare pickaxe (in 47 spells), the sword (in 28), `due(NETHER_TRIP)` before its
give-up, or `portalKnown`. The food-floor finding (40 of 44 spells with no animal in sight, mostly "not offered") says
what the player did not do meanwhile, not what latched it. The minutes by step above stand as counts of what each spell
listed. The "single change" reading now points at the spare pickaxe and sword, which #733 (F-25c6j5) and #747
(F-25c6k3j) address on current main, after this batch's build.

**The 3 food-only spells** (20261030 Echo, ticks 81760, 171020, 194920; 37.8 min), from the consoles:
- **The portal was known.** Echo said "The team's Nether portal is lit" at 05:49:27, before the first of them (06:04).
  Its WAITING lines carry a site (-76, -54, -148).
- **Its step list is cut short.** At 97a9e8f, `plan` returns right after HUNT "Out of food" when `starving` (hurt, no
  edible food, food level below `STARVING_BELOW`; line 204 there: `if (starving) return steps;`). So the gate steps
  were never listed. Echo was hurt and unfed (health 5.6 to 8.5 and food 3 to 5 in its fight lines before them).
- Its spell just before (tick 77432) listed CRAFT "A spare pickaxe", so the spare pickaxe is the likely gate. The
  consoles cannot show which of `prepared()`'s terms was false during these three.
- On main a0b247e4 the starving branch adds SEEK_FOOD (`HURT_SEEK_FOOD`, F-25c6k3j) before the same early return, so
  the list is still cut short there.

The next census (e40c12) names the false term of `prepared()` behind each spell directly.
