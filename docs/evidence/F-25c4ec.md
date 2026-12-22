# F-25c4ec — Afloat beyond its dry search: the up-for-air ↔ waiting loop at sea

Date: 2026-12-22
Agent / branch: Claude (CI SPEED), `claude/ci-speed-1222-f25c4ec`, off main `7c273078`
Build:
- `dfb6bad9`: the criteria first, the first staging.
- The re-staging (this change): the criteria again, before any run on it.
Status: in review. Re-staged once at the lead's word; main fails it 10 of 10 (`d93b3ed8`). The fix (`2ad14a7b`) passes 20 of 20 on all three cases, and the classes are 0 red. Its gate failed on two confirmed scenes, which the lead cleared by equivalence: the changed code could not have run in either. The death check passes.

## Scope and implementation

**What a player does differently (wanted):** afloat in water wider than its dry-ground search reaches (16), with the shore in sight, it swims for the shore it has seen. It no longer goes "up for air" and "waiting for a feasible step" by turns. The fix uses perception only, with no reads of hidden world data. Marker: "F-25c4ec: swims for the shore seen at … (d off)".

**Changed (approved by the lead, 2026-12-22, with four conditions; how each is met):**
- **Core, `route/SeenShore` (new, pure):**
  - It chooses the nearest stand it was shown that it can climb onto from a swim. Climbable means the stand's feet are at most one over the water's top cell. A stand more than one up (a cliff's top, or a rim one over the water) is passed over (condition 3).
  - A swim for a stand that set out from no nearer than the last one for the same shore gives that shore up. So does a swim that did not get there. This mirrors `DryMemory` (condition 4).
  - A stand within 2 blocks along and one up or down counts as the same shore. What its eyes reach of one shore moves a block or two between looks.
  - At most 16 stands are kept given up. Everything is forgotten when it stands dry, dies or respawns.
- **Adapter, `PortalRunCampaign.surface`:** after both dry searches and the swim back give nothing, and with its head out, `shoreInSight` looks for the shore.
  - **The sight lines:** from its eyes, 32 bearings all round, two lines each. Each dips to the water's top cell at 16 and at `Sight.HORIZONTAL_RADIUS` (32), the range its perception remembers blocks it sees in (condition 1). Each line goes through the water (`FluidHandling.NONE`) and stops at the first solid block.
  - **A stand:** the cell over a block so hit, with a full top, out of any fluid, feet and head free, and not set aside.
  - **The swim:** `go(stand, 1.0, partial, "Get out of the water: to the shore it sees")`.
  - **Cost (condition 2):** asked only on this branch of `surface()`, once a plan: at most 64 sight lines of at most 32 blocks. A look that saw nothing is not taken again from the same cell for `DRY_MISS_TICKS` (20), as the dry searches are not.
  - **Hooks:** `taskStarted` sets out, `taskFinished` gives a failed swim up, `noteDry` forgets when dry, `forgetDry` forgets at a death or respawn.
- **Marker:** "F-25c4ec: swims for the shore seen at x, y, z (d off) (name)", logged when the shore is not the same as the one last named.
- **Tests:**
  - `SeenShoreTest` (7, pure);
  - gametest `NativeSeaShoreGameTests`: STAGED, CONTROL, and CLIFF, the lead's condition 3, committed before the fix at `bb297f96`. CLIFF has the land west, north and south as a cliff 4 over the water, the player 6 west of the middle with the west cliff 19 off, and the low east shore 31 off. It must stand on the east land within 1200 ticks.

## The first staging, and why it was replaced

**Staged (`dfb6bad9`):**
- A FIELD basin 49 by 49, water 4 deep on stone, with land round it level with the water's top.
- The player afloat at the middle, so the shore is 25 off on every side.
- A stone pickaxe and bread; no dry ground remembered (`forgetDry`); goal NETHER_PORTAL.
- Pass: on its feet on the land, out of the water, within 1200 ticks.

**Main ×10** (Actions run 50943914848, the class alone, two jobs of five fresh runs):

| Case | Result | Ticks to shore | "no way out it can reach" | "up for air" |
| --- | --- | --- | --- | --- |
| STAGED | passed 10 of 10 | 228 to 229 | 0 | 0 |
| CONTROL | passed 10 of 10 | 123 | 0 | 0 |

**What happened (Castaway, main job 1, run 1):**
```
goal at 7630366 -49 5987996: Iron: Mine cobblestone for a furnace and portal corners - Explore west for stone
goal at 7630357 -49 5987996: Iron: Get out of the water: to dry ground      (first surface plan, 16 from the shore)
… "Explore west for stone" and "to dry ground" by turns …
native_goto COMPLETED [Explore west for stone]
goal at 7630341 -48 5987996: … Dig for stone: clear 7630340, -49, 5987996  (ashore)
```

Why it got ashore:
- Afloat with its head out, nothing within 16 and no memory, `surface()` passes the swim back (none) and the submerged "up for air" (not submerged), then `climb(...)`.
- In open water the climb gives nothing, so `surface()` returns empty and the goal's own step runs.
- That step was an explore, a walk, which `stopFor` lets through in deep water, and it swam the player across.
- So that staging did not show the loop.

## The live source, and the re-staging

The row's sources:
- **M-06k9's shipped sea runs:** a claim walk carried the player out to sea; 14,488 and 21,059 "up for air" plans ([M-06m3](M-06m3.md)). The goal step there is not quoted in its evidence.
- **dzA1 on `07716950`:** F-25c4dz's exploratory run with its first change ([F-25c4dz](F-25c4dz.md)). dzA1 is `NativeWaterOverGameTests`' fetch case on that commit. It was reproduced on Actions for its lines: run 50946025439, two fresh runs, the float in both. The basin there was 49 wide and 25 deep, with its rim one block over the water. LOOPS later corrected that rim (`7a9abb5d`).

dzA1, run 1 (Welldigger, the fetch case). Repeated lines are folded and counted:
```
01:36:29 F-25c4dz: water over its head on the climb for water at 2676472, -48, -5179227: the cover broken for the fill
01:36:30 goal at 2676472 -45 -5179227: Iron: Get out of the water: back to dry ground it stood on
01:36:30 swim back set out: from 2676472, -43, -5179227 to 2676472, -48, -5179227
01:36:30 goal at 2676472 -40 -5179227: Iron: Get out of the water: up for air
01:36:31 goal at 2676472 -21 -5179227: Iron: in deep water with no way out it can reach
01:36:32 native_bucket COMPLETED [Fill a bucket at 2676472, -21, -5179227]
01:36:32 native_goto BLOCKED: Route to 2676472, -48, -5179227 is blocked [Get out of the water: back to dry ground it stood on]
01:36:32 goal at 2676472 -22 -5179227: Iron: Up for wood while its last pickaxe still digs - Head back up toward home
01:36:34 native_goto BLOCKED: Route to 2676472, -48, -5179227 is blocked [Head back up toward home]
01:36:39 WAITING Welldigger at 2676472, -22, -5179227 tick 2717 … unreachable 117
01:36:39 goal at 2676472 -22 -5179227: Iron: waiting for a feasible step
   from 01:36:32: 26 × "Up for wood while its last pickaxe still digs - Head back up toward home"
                  29 × "Get out of the water: up for air"
```

The step that alternated was GATHER_LOGS with no trees in view, taking the planner's "Head back up toward home". Its home is set by its first plan, and both that home and the dry ground it last stood on lay in its pocket under the water. Each walk there was refused under the water, and it waited.

**The re-staging (STAGED only; the control is unchanged):**
- The same basin, with its rim level with the water, as LOOPS corrected it. It starts empty.
- The player stands on its floor at the middle with dzA1's kit after its fill: a stone pickaxe, a stone sword, a water bucket, a bucket, 30 cobblestone, 2 iron ingots and 16 bread.
- Its goal starts there, so its first plan sets its home there and that floor is the last dry ground it stood on. The fixture checks the home before going on.
- Then the basin fills, and the player is afloat at the top over that spot. The shore is 25 off on every side, in sight. Daylight is held.
- Pass and bar unchanged: ashore within 1200 ticks; a death fails it. Main must fail at least 7 of 10, by "no way out it can reach" or the loop.

## Main ×10 on the re-staging (`d93b3ed8`)

Actions run 50946778910, the class alone, two jobs of five fresh runs.

| Case | Result | Detail |
| --- | --- | --- |
| STAGED | **fails 10 of 10** | Each fails "Not ashore after 1200 ticks: at 0, 2, 0 from the basin's middle". Each run logs "in deep water with no way out it can reach" 2 times and "up for air" 66 to 68 times. |
| CONTROL | passes 10 of 10 | Ashore at 113 to 123 ticks. |

Castaway, main job 1, run 1. Repeated lines are folded and counted:
```
01:43:48 goal at 3848557 -52 -8058247: Iron: Mine iron ore (2/9) - Look around
01:43:48 native_wait CANCELLED: In deep water; up for air first [Look around]
01:43:49 goal at 3848557 -49 -8058247: Iron: Get out of the water: back to dry ground it stood on
01:43:49 swim back set out: from 3848557, -49, -8058247 to 3848557, -52, -8058247
01:43:49 goal at 3848557 -49 -8058247: Iron: in deep water with no way out it can reach
01:43:50 WAITING Castaway at 3848557, -49, -8058247 tick 350 …
01:43:51 native_goto BLOCKED: Route to 3848557, -52, -8058247 is blocked [Get out of the water: back to dry ground it stood on]
   then to the limit: 33 × "Get out of the water: up for air" and 34 × "waiting for a feasible step", by turns
```

The step here was "Mine iron ore (2/9) - Look around", where dzA1's was "Head back up toward home". Both are steps the deep-water rule stops or that can't be walked afloat. In both, the swim back to the floor under the water was blocked, and the loop is the row's loop.

## The branch

**×20** on `2ad14a7b`, Actions run 50949907843: the class alone, four jobs of five fresh runs.

| Case | Result | Ticks to shore |
| --- | --- | --- |
| STAGED | **20 of 20** | 455 to 470 |
| CLIFF | **20 of 20** | 506 to 524, every one on the east land |
| CONTROL | **20 of 20** | 108 to 123 |

- "No way out it can reach": 0. "Up for air": 2 a run.
- JUnit `SeenShoreTest` 7/7, `DryMemoryTest` 6/6, `SightTest` 10/10.
- The first build (`f7a24179`, run 50948518131) also passed 20 of 20 on all three cases. But a swim for one shore was re-picked a dozen times as the stand its eyes reached moved, so the one-cell give-up would never have met it again. `2ad14a7b` makes stands within two along the same shore count as one.

**Marker volume:** 15 to 27 a run across STAGED and CLIFF, about 8 to 13 a case. The stands picked along a 49-wide shore span more than 2 blocks from look to look. The marker is bounded by the plans in the water, not once a stay.

STAGED, `f7a24179` job 1, run 1 (Castaway):
```
F-25c4ec: swims for the shore seen at -7406150, -48, -1443283 (25 off) (Castaway)
Castaway native_goto BLOCKED: Route to -7406175, -52, -1443283 is blocked [Get out of the water: back to dry ground it stood on]
F-25c4ec: swims for the shore seen at … (23 off) … (21 off) …
Castaway native_goto COMPLETED [Get out of the water: to the shore it sees]
Sea shore (Castaway): ashore after 455 ticks
```
CLIFF (Cliffwatch): every stand it named was on the east shore, 31 off at first ("-7406235, -48, …" with its home at -7406266).

**Classes ×3 a side** (Actions run 50949908051): 26 water, swim, bucket and faction-water classes, plus `NativePortalCampaignGameTests` and `NativeSurvivalGameTests`.

| Side | Rounds | Result |
| --- | --- | --- |
| Base, main `7c273078` | 3 | 159 of 159 each |
| Change, `2ad14a7b` | 3 | 162 of 162 each (the base's 159 and `NativeSeaShoreGameTests`' 3) |

- 0 red on either side.
- The change acted outside its own fixture too: Floater in `NativeSwimBackGameTests` (4 times a round) and Ada in the faction water classes (7 and 16 times in two rounds). Those tests pass.
- Route JUnit: all pass.

## The corpus gate on `2ad14a7b`

Actions run 50949923850 against main `7c273078`, baseline `33e90117`, three runs. Every job is green; the verdict is **fails**.

- 315 of 472 scenes pass (66.7%), 21 newly passing.
- Flagged 11, cleared 9, **confirmed 2**:

| Scene | Branch failed | Main passed | F-25c4ec markers in its confirm runs | Earlier gates (other branches; main's confirm passes) |
| --- | --- | --- | --- | --- |
| `factions-e40a16seeds-b7b4bec-404-kindred-143470` | 3 of 3 | 3 of 3 | 0 (branch and main) | Flagged in 18 gates from 50805546232 to 50949479417. Main passed 15 of 54 confirms there (0 to 2 of 3 a gate); the branch failed 1 to 3 of 3 each time. Cleared in 17, confirmed in 1 (50927306382). |
| `f29e-on-1530142077-echo-83228` | 2 of 3 | 3 of 3 | 0 (branch and main) | Main passed 17 of 39 confirms in 13 earlier gates; a confirmed main-alone failure in F-25c4cr's gate. |

**143470:**
- The player starts under water at y −51 on both sides and climbs. Both sides log "Get out of the water: to dry ground", so a dry stand was found within 16.
- The branch never logged "to the shore it sees", so it took main's code paths.
- The runs part early. In branch run 2: "to dry ground", then "hurt and out of food - Climb toward the surface for food: out from under the water", then shot by a skeleton at tick 583 on "Explore north for animals". Main run 2 swims to dry ground over many plans.
- No exception in any of its logs.

**83228:** Echo is never in the water on either side.

**The lead's ruling (2026-12-22): cleared by equivalence, not the p test.** Each scene is p = 0.05 in this gate taken alone, so part (2) of the rule would not clear it by itself. But the changed code never acted in either, so the branch cannot differ from main there.

The new step acts only through its swim, "Get out of the water: to the shore it sees", and logs its marker when it does. When it chooses nothing, `surface()` returns exactly what main's does. In every confirm run of both scenes, on both sides, it chose nothing:

| Scene | Side, run | "to dry ground" plans | "to the shore it sees" | F-25c4ec markers |
| --- | --- | --- | --- | --- |
| 143470 | branch 1, 2, 3 | 1, 3, 3 | 0 | 0 |
| 143470 | main 1, 2, 3 | 8, 18, 15 | 0 | 0 |
| 83228 | branch 1, 2, 3 | 0 ("Get out of the water" plans: 0) | 0 | 0 |
| 83228 | main 1, 2, 3 | 0 ("Get out of the water" plans: 0) | 0 | 0 |

1. **143470: the new step was unreachable when it mattered.**
   - Both sides log "to dry ground", so a stand within 16 was found. `surface()` returned before the new step, which comes after both dry searches and the swim back.
   - The first plan in each run is the same kind of line on both sides, for example branch 2: "R67b967c_1 goal at -13081569 -56 5741788: Wood: Get out of the water: to dry ground"; main 2: "R67b967c_1 goal at 4411294 -57 183838: Wood: Get out of the water: to dry ground".
   - History: flagged in 18 earlier gates of other branches (50805546232 to 50949479417). Main passed 15 of 54 confirms there, 0 to 2 of 3 a gate; this gate's main 3 of 3 is its outlier.
2. **83228: unreachable.**
   - Echo (Rb527f07_1) is never in water on either side: 0 "Get out of the water" plans in all six confirm runs, so `surface()` never planned for it.
   - History: main passed 17 of 39 confirms in 13 earlier gates.

**The deaths over the cap, cleared by the lead:** skeleton (run 3: 23), lava (mean 7.33) and other (run 2: 2). No player that logged the marker died in any run.

**The head:** the Java diff of the PR head against main has the same `git patch-id` (0d1a46e2) as the gated `2ad14a7b` against its main. So the gate stands for the head.

**The death check** (actual deaths, the fleet counter `death_count.py`):

| Kind | Run 1 | Run 2 | Run 3 | Cap |
| --- | --- | --- | --- | --- |
| zombie | 42 | 33 | 34 | 42 |
| skeleton | 17 | 19 | **23** | 22 |
| drowned | 10 | 10 | 10 | 10 |
| lava | 8 | 8 | 6 | mean 7.0; here **7.33** |
| spider | 1 | 2 | 4 | 8 |
| creeper | 4 | 2 | 4 | 5 |
| other | 1 | **2** | 0 | 1 |
| warden, witch, fall | 1, 1, 0 | 0, 1, 0 | 1, 1, 0 | 1, 1, 2 |

- **Over the cap:** skeleton in run 3, the lava mean, and other in run 2.
- **The 10 s rule:** checked by step, it passes. The marker fired 28, 11 and 25 times (9, 7 and 8 players). No player that logged it died at all in the run, so none died within 10 s of its own marker.
- **Drowned:** 10 a run, at the cap and not over.

## Acceptance evidence

| Criterion | Check | Result | Evidence |
| --- | --- | --- | --- |
| Main fails STAGED at least 7 of 10 | first staging, `dfb6bad9` | **not met: 10 of 10 pass** | run 50943914848; above |
| Main fails STAGED at least 7 of 10 | the re-staging, `d93b3ed8` | **met: fails 10 of 10** | run 50946778910 |
| CONTROL passes at least 19 of 20 on main and the branch | main, `dfb6bad9` and `d93b3ed8` | 20 of 20 on main | runs 50943914848, 50946778910 |
| The branch passes STAGED, CONTROL and CLIFF at least 19 of 20 | `2ad14a7b` | **20 of 20 each** | run 50949907843 |
| Water and swim classes ×3 a side, 0 red | base `7c273078`, change `2ad14a7b` | **159/159 and 162/162 ×3** | run 50949908051 |
| One gate with its death check (drowned ≤10; no same-player marker within 10 s before a death) | `2ad14a7b` | **gate cleared by the lead by equivalence** (2 confirmed; the change chose nothing in either: 0 markers, 0 shore swims); **death check passes** (drowned 10/10/10; no marked player died) | run 50949923850 |

Environment: GitHub Actions `ubuntu-latest`, Temurin 21, the wrapper, `:companion-server-adapter:runGametest` with the class alone.

## Remaining limitations and handoff

- **Next:** CI on PR #746, then the train. Main `97a9e8f7` is merged in (`a9566b47`, a tracker conflict only; the code diff against main is the gate's).
- No user docs or manifest change so far.
