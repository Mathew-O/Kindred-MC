# F-25c4ea — A food floor before going deep or through

Date: 2026-12-21
Agent / branch: Claude (NETHER LAVA), `claude/food-floor-1221`, at the lead's word; from the e40c10 deaths census ([e40c10-deaths.md](e40c10-deaths.md))
Build: this PR's head (main `b12e04f3` underneath)
Status: in progress (the corpus gate and its cost line remaining)

## The case

The census of e40c10 pairs 1–4 found 20 deaths over 32 seed-hours. Five of them began hurt and out of food (deaths 1, 6, 9, 15 and 20), the largest preventable group (0.16/h of 0.625).

Each of the five had gone below ground for its work, or through to the Nether, with no food:
- **Below:** the Iron stage wanted six before the work below, but only as a hunt of an animal already in sight (`PortalRunPlanner`, "Stock some food while animals are around"). With none in sight it went down with what it had.
- **Through:** the End trip's gate wants 12, then "goes on without" when its gathering stalls, even with nothing.
- **What followed:** once below and hurt, the only food path was "hurt and out of food" at under 10 health. That is a hunt at low health, the very cause in deaths 6 and 15.

## The change

- **Core.**
  - `PortalRunPlanner.FOOD_FLOOR` = `FOOD_STOCK` = 3.
  - Under it, while `belowGroundWork` holds, `plan` adds SEEK_FOOD "Food before going below: look for animals" after the existing hunt of game in sight and before the route's step.
  - `StrongholdRunPlanner.plan`, in the Overworld at PREPARE or NETHER under the floor, adds HUNT "Food before going through: hunt an animal in sight" and SEEK_FOOD "Food before going through: look for animals" before its chunks and its stage's step.
- **Adapter, `PortalRunCampaign.foodFloor`.**
  - **When it is offered:** in the Overworld, out of the ground and out of a pit, by day, and at `FLOOR_HEALTH` (12) or more. Otherwise it gives nothing, so food at hand, healing and the climb for food stay first, as they were.
  - **What it does:** game in sight or lately seen, then fish at water close by. For the look step, one look for animals a floor spell, walked to its end. None found: the floor is spent until the player holds more food, and the work goes on.
- **No clock of its own.** The floor is the condition itself. It lifts once the player holds 3, said once.
- **Earned food only:** animals hunted, fish, its own raw meat cooked. The code has no crop-harvest or chest-take action, so none is added.
- **Markers, `(F-25c4ea)`, each at most once a second:**
  - "… food floor: N of 3 edible, before going below|through; <task>";
  - "… not offered (hurt|night|below ground|in a pit|no sky here)";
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
- **Branch:** 126 of 126 in runs 1 and 3. Run 2 failed one, `NativeSealedPortalGameTests.aFortressItSawAndCanNeverReachStillEndsInAStuckSpell` (Walled). That case is in the Nether, where the floor is never offered, and its log has no F-25c4ea line. Rerun on both sides below.
- **Markers:** 17–19 F-25c4ea lines a run.

### Corpus gate and the cost line

In the PR. Against main: the iron-pickaxe and portal-lit medians, and deaths/h.

### Death 20 (e40c10 606 Echo)

My F-25c6h1 acted in this one: "does not back off from magma_cube toward the lava it sees … fights it where it stands". It fought at 2.2 health with food 0 and died.

The food floor is checked only at the Overworld side of the crossing. Echo crossed long before with what its gathering had given it, and starved in the Nether. With F-25c4ea it would have crossed holding at least 3 if game or fish was to be had by day, or after one look if not. Whether that would have kept it fed to minute 224 in the Nether is not shown here. The floor does not reach into the Nether (F-25c6i3a's home-for-food does).

Environment: Linux x64 cloud container, OpenJDK 21. Classes ran with the gametest entrypoints narrowed, then restored.
