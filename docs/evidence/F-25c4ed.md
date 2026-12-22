# F-25c4ed — inside a wall in deep water, it gets out before it goes up for air

Date: 2026-12-21 to 2026-12-22
Agent / branch: Claude (CI SPEED), `claude/ci-speed-1221-f25c4ed` from main f40904fc
Build: fix 21e441c4 (fixture fc9555b6 first, NATURAL dropped at 9be4cfe9)
Status: complete (merged as #735 in train 46, #739; main `97a9e8f7`)

All native runs are GitHub Actions runs of `:companion-server-adapter:runGametest` on `ubuntu-latest`, JDK 21 (Temurin), with the manifest's pinned Minecraft and Fabric. Each is the class alone, five fresh runs a job, unless a class batch is named. The throwaway workflows ran on `claude/ci-speed-1221-logskeptout-reps`, never merged. No local build was possible (Maven Central 429), so no local result is claimed.

## The death, read

Gate scene `e40a15-dbf4e5c-8675309-echo-87839`, main's own. It died at ticks 615, 655 and 758 in gate 50917651107, and in run 2 of gate 50867719103.

The source was run 2 of gate 50867719103: the log, and the kept world (`corpus-world-2`, region r.-18332.15626, read offline).
- On "Cast the portal frame from lava and water" it dug down beside a pocket of flowing water.
- It mined coal ore with gravel over it ("Take the coal in view"). The gravel came down into the cell its eyes reached, and the mine stopped with "Mine coal ore … CANCELLED: Stuck in a wall; dig out first".
- Then "Dig out of the wall at …893, -51, …842 → CANCELLED: In deep water; up for air first", then "in deep water with no way out it can reach", and it suffocated.
- The kept world shows flowing water at its feet and head, with gravel in the cells beside it.

**Cause, in `PortalRunCampaign.stopFor`:** the wall rule lets "Dig out of …" through, and the deep-water rule then stops it. That rule's exemptions are the walk, the climb, the gather, the bucket and the fight.

## The change

1. **`stopFor`:** a running "Dig out of …" is not stopped for air while the player is inside a wall in deep water. Every other rule still applies.
2. **`PlayerRuntime`'s hazard interrupt:** it leaves the same dig-out running only when all four hold:
   - the dig-out is running;
   - the player is inside a wall;
   - it's in deep water;
   - it's neither in lava nor under a creeper's threat.
3. **`digOut`:** in deep water, with the wall beside its own cell (not in it) and no falling column, it takes the existing step to the middle of its own cell, `centre_within` 0.15, instead of the break (`survival.WallEscape.stepToMiddle`). A wall in its own cell still takes the break, and the falling column's own way out is unchanged.
4. **Markers:**
   - "F-25c4ed: inside a wall in deep water, digging out before air (skipped: stopFor | hazard interrupt; retreat cells with room: …)" on every exemption;
   - "F-25c4ed: steps to the middle of its cell out of the wall beside it" once a stay.

## Criteria and fixture

`NativeWallInWaterGameTests` (STAGED and CONTROL). Its criteria were committed first, at fc9555b6.

- **STAGED:** a shaft one wide and four deep, full of water and open to the sky. Gravel sits in the cell north of its head, on stone. The player stands at the bottom, 0.36 north of its cell's middle, with its eyes in the gravel, under water. It passes once the same body has been out of the wall and alive for 40 ticks, within 400; a death fails it. This matches 87839: in the first failing branch log, the wall cell is north of the player's own (…255 against …254).
- **CONTROL:** under water and out of any wall, `stopFor` still returns the deep-water stop for a "Clear the way to …" break at full breath, and for a "Mine …" gather short of breath. So the exemption stays the dig-out's alone.
- **NATURAL** (coal under two of gravel beside flowing water, with its own mine bringing the gravel down): **dropped**. It failed 10/10 on main and 20/20 on the branch in run 50927767761, but never for this cause. The plan never mined the coal ("Gather logs for sticks - Climb toward the surface for logs"), and no gravel came down.

## Counts, in order

| Run | Build | STAGED | CONTROL | Note |
| --- | --- | --- | --- | --- |
| 50927767761 main | fc9555b6 (fixture on f40904fc) | **10/10 fail** | 10/10 pass | "in deep water with no way out it can reach", died in the wall |
| 50927767761 branch | 35aef67f (`stopFor` only) | 0/20 | 20/20 | the hazard interrupt cancelled the dig-out ("urgent retreat required" ×51, every retreat cell "no room") |
| 50928855116 branch | 9be4cfe9 (both guards) | 0/20 | 20/20 | the dig-out ran uncancelled; the gravel's break, under water and afloat, ran about 2 s without finishing; it suffocated at tick 397 |
| 50929638544 branch | 21e441c4 (+ the step to its cell's middle) | **20/20** | **20/20** | one "steps to the middle" a run; out of the wall after 50 ticks |

## Classes, JUnit, gate

**Classes ×3 per side** (run 50930273784): 42 classes, covering every water, wall, cast, lava, hazard, swim, flood, gravel and falling-column class, plus PortalCampaign and Underground.
- base f40904fc: 202/202 each round;
- change 21e441c4: 204/204 each round, 0 red.
- F-25c4ed markers: 10 a change round, all from `NativeWallInWaterGameTests`' STAGED case.

**JUnits:** `WallEscapeTest` 3/3 (a wall in its own cell still takes the break, in water and out; a falling column unchanged). Route and survival 79/79.

**Corpus gate**, run 50932386444, on 21e441c4440d3803b59b39f3946065b25fb1d513:
- 314 of 472 scenes pass (66.5%) over 3 runs: 73 failing, 85 intermittent. 24 newly passing against the baseline.
- Flagged 8: 6 cleared by the gate, 2 "Confirmed (blocks)". The lead cleared both on all three parts of the rule:
  - `e40a20-79a9aad-8675309-kindred-127220`: branch failed 3 of 3, main failed 1 of 3, one-sided Fisher p = 0.20, **0 F-25c4ed markers in every run**. The failures were "still in its stuck spell after 3600 ticks" and "died again, as it did (no progress for 3600 ticks)".
  - `factions-110-d5057a4-110-kindred-190720`: branch failed 2 of 3, main failed 1 of 3, p = 0.50, 0 markers. Both failures were "died again, as it did (Kindred was shot by Skeleton)".
- **Marker census:** 10 in run 1 and 0 in runs 2 and 3. All 10 are the 87839 player's (R4939af3_1). Every path of the change logs a marker each time it acts, so it acted in no other scene.
- **87839:** passes 3/3 on the branch.
- **Death check:** no death in any of the three runs has an F-25c4ed marker from the same player within 10 s before it. The one player with markers didn't die.

## Remaining limitations and handoff

None for this row's criteria. The slow break of a block beside its eyes under water is now avoided by the step, not made faster. A wall in its own cell under water still takes the break, as before.

## Done

Merged as #735 in train 46 (#739), main `97a9e8f7`.
