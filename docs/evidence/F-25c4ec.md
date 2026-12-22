# F-25c4ec — Afloat beyond its dry search: the up-for-air ↔ waiting loop at sea

Date: 2026-12-22
Agent / branch: Claude (CI SPEED), `claude/ci-speed-1222-f25c4ec`, off main `7c273078`
Build:
- `dfb6bad9`: the criteria first, the first staging.
- The re-staging (this change): the criteria again, before any run on it.
Status: in progress. The fixture is re-staged once at the lead's word; main ×10 on it comes next. If main does not fail at least 7 of 10, F-25c4ec parks (no third staging).

## Scope and implementation

**What a player does differently (wanted):** afloat in water wider than its dry-ground search reaches (16), with the shore in sight, it swims for the shore it has seen. It no longer goes "up for air" and "waiting for a feasible step" by turns. The fix uses perception only, with no reads of hidden world data. Marker: "F-25c4ec: swims for the shore seen at … (d off)".

**Changed so far:** gametest `NativeSeaShoreGameTests` (STAGED and CONTROL, new) and its entrypoint. No production code yet.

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

## Acceptance evidence

| Criterion | Check | Result | Evidence |
| --- | --- | --- | --- |
| Main fails STAGED at least 7 of 10 | first staging, `dfb6bad9` | **not met: 10 of 10 pass** | run 50943914848; above |
| Main fails STAGED at least 7 of 10 | the re-staging | not run yet | — |
| CONTROL passes at least 19 of 20 on main and the branch | `dfb6bad9`, main | 10 of 10 so far | run 50943914848 |
| The branch passes STAGED at least 19 of 20 | — | not run (no fix yet) | — |
| Water and swim classes ×3 a side; one gate with its death check (drowned ≤10) | — | not run | — |

Environment: GitHub Actions `ubuntu-latest`, Temurin 21, the wrapper, `:companion-server-adapter:runGametest` with the class alone.

## Remaining limitations and handoff

- **Next:** main ×10 on the re-staging. If at least 7 of 10 fail: the fix, the branch ×20, the classes, then the gate.
- **Otherwise:** F-25c4ec parks, with both counts and the lines.
- No user docs or manifest change so far.
