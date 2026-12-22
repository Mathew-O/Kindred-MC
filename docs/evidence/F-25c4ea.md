# F-25c4ea — A food floor before going deep or through

Date: 2026-12-21
Agent / branch: Claude (NETHER LAVA), `claude/food-floor-1221`, at the lead's word; from the e40c10 deaths census ([e40c10-deaths.md](e40c10-deaths.md))
Build: this PR's head (main `b12e04f3` underneath)
Status: in review (the cost line measured on e40c11)

## The case

The census of e40c10 pairs 1–4 found 20 deaths over 32 seed-hours. Five of them began hurt and out of food (deaths 1, 6, 9, 15 and 20), the largest preventable group (0.16/h of 0.625).

Each of the five had gone below ground for its work, or through to the Nether, with no food:
- **Below:** the Iron stage wanted six before the work below, but only as a hunt of an animal already in sight (`PortalRunPlanner`, "Stock some food while animals are around"). With none in sight it went down with what it had.
- **Through:** the End trip's gate wants 12, then "goes on without" when its gathering stalls, even with nothing.
- **What followed:** once below and hurt, the only food path was "hurt and out of food" at under 10 health. That is a hunt at low health, the very cause in deaths 6 and 15.

## The change

- **Core.**
  - `PortalRunPlanner.FOOD_FLOOR` = `FOOD_STOCK` = 3.
  - Under it, while `belowGroundWork` holds and the route's step is the mining for ore (MINE_IRON or MINE_DIAMOND, never a cast), `plan` adds SEEK_FOOD "Food before going below: look for animals" after the existing hunt of game in sight and before that step.
  - `StrongholdRunPlanner.plan`, in the Overworld at PREPARE or NETHER under the floor, adds HUNT "Food before going through: hunt an animal in sight" and SEEK_FOOD "Food before going through: look for animals" before its chunks and its stage's step.
- **Adapter, `PortalRunCampaign.foodFloor`.**
  - **When it is offered:** in the Overworld, out of the ground and out of a pit, by day, not while a frame is cast (a cast site or generator), and at `FLOOR_HEALTH` (12) or more. Otherwise it gives nothing, so food at hand, healing and the climb for food stay first, as they were.
  - **What it does:** game in sight or lately seen, then fish at water close by. For the look step, one look for animals a floor spell, walked to its end. None found: the floor is spent until the player holds more food, and the work goes on.
- **No clock of its own.** The floor is the condition itself. It lifts once the player holds 3, said once.
- **Earned food only:** animals hunted, fish, its own raw meat cooked. The code has no crop-harvest or chest-take action, so none is added.
- **Markers, `(F-25c4ea)`, each at most once a second:**
  - "… food floor: N of 3 edible, before going below|through; <task>";
  - "…; nothing: no game in sight | nothing: no game, water or ground to look on | nothing: its one look spent", when it gives no step;
  - "… not offered (hurt|night|below ground|in a pit|casting its frame|no sky here)";
  - "… its one look for animals ended at …, none found; on with …";
  - "… holds N edible, the floor met".

## Acceptance evidence

### Pure tests (companion-core)

| Check | Result |
| --- | --- |
| `PortalRunPlannerTest.underTheFoodFloorBeforeTheWorkBelowItLooksForFoodFirstAndAtTheFloorItDoesNot` | pass |
| `StrongholdRunPlannerTest.underTheFoodFloorBeforeTheTripsWorkOrItsCrossingItLooksForFoodFirst` | pass |
| `StrongholdRunPlannerTest.inAHurtSpellNoBlazeIsSoughtAndUnfedItGoesHomeForFood`: its "unhurt, no hunt at 16" assertion now excepts the floor's own hunt, and asserts it is there | pass |

With the change, the full core suite (1,132 tests) had one failure, that assertion, before its edit. After the edit both planner classes pass. A full core run on the PR head follows.

### `NativeFoodFloorGameTests` (STAGED, criteria committed before any counted run)

The scene:
- A flat field open to the sky, a ring wall with one-wide ways out, still cows out of sight beyond it, day held, no hostile mobs.
- **(a) Below:** the iron's kit and no food.
- **(b) Through:** the End goal at its own lit portal, the crossing kit but one bread, the trip's gathering given up. Its field is closed by walls so the portal walk's search stays small (F-25c6q1's case is not this one's).
- **(c) Control:** as (a), with no animals anywhere.

The fixture's staging was corrected twice before any counted run:
- the plot had no sky;
- open ground's portal walk hit F-25c6q1;
- a glass roof read as below ground, and a ring at four as a pit.

Each correction is its own commit.

| Case | Main `b12e04f3` ×10 | Branch ×20 |
| --- | --- | --- |
| (a) Below: under 3 at the iron's first work step | 10 fail (all began at tick 1 holding 0) | 0 fail (began at 209–259 ticks holding 6–8) |
| (b) Through: crossed under 3 | 10 fail (crossed at 91–92 ticks holding 1) | 0 fail (crossed at 199–260 ticks holding 3–5) |
| (c) No game: never began its work, or died | 0 fail (began at tick 1) | 0 fail (began at 75–80 ticks, after its one look) |

**The control's cost:** with no food to be had, the floor costs one look, 75–80 ticks against main's 1. Nothing was held and there were no deaths.

### Classes ×3 a side

FoodFloor, PortalCampaign, Stronghold, SealedPortal, CoopPace, FollowUp, BranchMine, FortressWalk, PortalAbove:

- **Main `b12e04f3`:** 2 failures each run, FoodFloor's (a) and (b).
- **Branch `7711240c`:** 126/126, 125/126, 126/126.
- **Branch `8ce01ed7`** (final): 126/126, 126/126, 125/126. Markers 16–19 a run.
- **The one failure each time** is `NativeSealedPortalGameTests.aFortressItSawAndCanNeverReachStillEndsInAStuckSpell` (Walled).
  - That case is in the Nether, where the planners never give the floor's steps.
  - It has no F-25c4ea line, under the marker that says every act.
  - SealedPortal alone: branch ×3 8/8 each; main ×9 8/8 each.
  - In all, Walled failed 2 of 9 branch runs and 0 of 12 main runs (one-sided Fisher p = 0.17). The floor took no act in it.

### Fixture on the final head (`8ce01ed7`, ×20)

- (a) 0 fail (began at 182–394 ticks holding 6); (b) 0 fail; (c) 0 fail (began at 75–80 ticks).
- Full core suite passes.

### Corpus gate

- **50857168234 on `7711240c`:** red, 2 confirmed.
  - **`e40a20-79a9aad-404-kindred-127500`**, branch stuck 3/3 against main's 0/3, was this change's. The floor fished at water by its portal cast site, met the floor in 6 s, and the cast then held in its standing-water loop for the spell.
  - **Fixed in `aa9c2d1a`:** the floor before going below comes only before the mining for ore (MINE_IRON / MINE_DIAMOND), never before or during a cast. The adapter also refuses it while a cast site or generator is active.
  - **`e40a20-79a9aad-8675309-kindred-112700`** (known intermittent): 0 F-25c4ea lines.
- **50875079540 on `8ce01ed7`:** red, 1 confirmed of 10 flagged. 127500 is no longer flagged. 112700 cleared (branch 0/3).
  - **The confirmed scene:** `e40a14-80b7150-707-echo-51759` (known intermittent), branch 2/3 against main's 0/3.
  - It has 0 F-25c4ea lines in all six of its confirm logs, under the marker that says every act. It clears by equivalence (the lead's rule for 112700).
- **Deaths (actual), runs 1/2/3,** against the bar:

| Kind | Run 1 | Run 2 | Run 3 | Bar |
| --- | --- | --- | --- | --- |
| zombie | 35 | 35 | 41 | 42 |
| skeleton | 20 | 19 | 17 | 22 |
| drowned | 10 | 9 | 10 | 10 |
| spider | 3 | 3 | 2 | 8 |
| creeper | 3 | 4 | 4 | 5 |
| other | 2 | 0 | 1 | 1 |
| fall | 0 | 1 | 0 | 2 |
| lava | 6 | 8 | 7 | mean 7.0 |

  - Lava mean 7.0. Over the bar: other 2 (run 1); zombie 41 (run 3) meets the safeguard's by-step check.
  - **By step:** in each run one death had an F-25c4ea line within 10 s before it, the same scene (`Rab431d7_1`, drowned). The line is a refusal, "2 of 3 edible, not offered (below ground)": the step gave nothing, and the death is the scene's own drowning. No other death has a line within 10 s.

### #723's CI: the crossing conflict with F-25c6j1 (run 50918307227)

**The failure.** `NativeHungryCrossingGameTests.hungryWithAnAnimalUpItsStairItEatsBeforeGoingThrough` (Forager, job 157180318673) failed with "Ate before going through". The floor acted in it.
- Its crossing steps come ahead of ENTER_PORTAL, so they ran alongside the trip's own hungry hold (F-25c6j1: no food held, food 6 or less).
- The floor's one look ("Explore for animals, food before going through") was offered whenever the player read as out of the pit. The hold's "Climb out to look for animals: back the way it came" ran whenever the rim check (F-22c135c) flipped it back to "in a pit".
- Each walked it back from the other's way at its stair top, from 22:59:36 to 22:59:40. The hold then gave up ("600 climbing ticks without gain") and it went through at food 6.

**The fix (`5848e970`).** The floor's crossing steps are not offered while the hold has the crossing (no food held and food at `StrongholdLeg.HUNGRY_CROSSING` or less). This is logged "not offered (its crossing held for food (F-25c6j1))". The floor before going below is unchanged.

**The support check.** F-25c4ea's checklist item now follows F-25c4e's (`support.py tracker`: out_of_order []).

**The counts.** `NativeHungryCrossingGameTests` ×20, run three at a time (so under load):

| Head | All 4 passed | Forager's floor acts a run |
| --- | --- | --- |
| `ab34c17a` (before) | 20 of 20 | 8–16 |
| main `406749ef` | 20 of 20 | 0 |
| `5848e970` (the fix) | 20 of 20 | 5–10 |

- CI's failure did not repeat here on `ab34c17a`; its cause was read from CI's own log, above.
- On `5848e970` the floor's crossing offer was refused 63 times across the 20 runs, wherever the hold had the crossing. Its remaining offers came once Forager had eaten past food 6, when the hold no longer has the crossing.
- `NativeFoodFloorGameTests` ×20 on `5848e970`: (a), (b) and (c) 0 fails each.

**The old gate stands by equivalence.** The new branch acts only where the floor's crossing offer and the hold meet. In gate 50875079540's three run logs, the bodies that logged a floor "before going through" line and an F-25c6j1 "crossing held: hungry" line were 0, 0 and 0, with 0 of each kind on its own. So no new gate.

### The cost line

The corpus gate records no stage times. The iron-pickaxe and portal-lit times are e40's eval-result stages; e40c11, which waits on this row, measures them.

**The definitions** (`tools/eval/score.py:480`): each seed's first player to the stage, then the median over seeds.

**e40c10 pairs 1–4** (main `5de0ed68`):
- first iron pickaxe per seed 18.7, 16.4, 19.9, 31.5, 29.5, 16.9, 18.9, 16.8: median **18.8 min**;
- first portal lit per seed median about **51.6 min**, lit on 8 of 8;
- deaths **0.625/h**.

**Pre-registered against e40c10:**

| Measure | Regression to act on | Target |
| --- | --- | --- |
| First iron pickaxe, median | above 30, or more than 5 min above e40c10's (23.8) | — |
| Portal lit | under 7 of 10 | — |
| Deaths a game hour, median | above 0.625 | 0.5 or under |

Also counted as the census counts them: deaths that began hurt and out of food, or with food 0, against e40c10's 5 in 32 h.

### Death 20 (e40c10 606 Echo)

My F-25c6h1 acted in this one: "does not back off from magma_cube toward the lava it sees … fights it where it stands". It fought at 2.2 health with food 0 and died.

The food floor is checked only at the Overworld side of the crossing. Echo crossed long before with what its gathering had given it, and starved in the Nether. With F-25c4ea it would have crossed holding at least 3 if game or fish was to be had by day, or after one look if not. Whether that would have kept it fed to minute 224 in the Nether is not shown here. The floor does not reach into the Nether (F-25c6i3a's home-for-food does).

Environment: Linux x64 cloud container, OpenJDK 21. Classes ran with the gametest entrypoints narrowed, then restored.
