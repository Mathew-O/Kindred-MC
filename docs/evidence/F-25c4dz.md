# F-25c4dz — The climb for water does not turn away from the water over its head; it does not seek

Date: 2026-12-21
Agent / branch: Claude, LOOPS / `claude/water-over-1221`, at the lead's word
Build: the criteria below committed before the fixture or any change
Design parent: F-35n / F-25c4cq (the climb's way out from under water)
Status: in progress (2026-12-21), gated; open until its live read. The fixture: main fails (a) 10 of 10, the branch passes all three 20 of 20; the F-35n box corrected and its dz case counted (main failing it 10 of 10, the branch passing 20 of 20); the classes as below; the gate passes, 0 confirmed.

## The read (e40c10, seed 505, Echo)

Main `5de0ed68`; consoles on `claude/corpus-data-e40c10-consoles-1221` (`e40c10-5de0ed6-505-console.txt.gz`).

- **The goal:** Echo was on "Iron: Fill a bucket with water" from 12:34:17.
- **The climb:** at -88, 25, 19 its climb for water ("Climb toward the surface for water", through `waterUp`, `wayUp` and the core's `Digger.climb`) logged "way up: depth 44 … the staircase first".
- **The turn:** at 12:37:02 the climb's step turned to "… : out from under the water: clear / advance", along its own level, away from the water.
- **Over the whole run:**
  - 1,567 goal lines carry "out from under the water".
  - The climb gave up 7 times ("the water over its tunnel at … too wide to get out from under … the climb handed back").
  - It logged "no way up for water at …" 411 times, and tunnelled for water instead.
  - One fill, at 13:14:03 (-80, 62, 48).
- **The world:** RUNNER 2's offline read of the kept world shows stone at y=27 over that column, then source water from y=28 to y=52. That read is diagnosis only.

**The cause:**
- **The refusal:** core `Digger.climb`. A cell of its step (the head room `feet.up(2)`, the landing, the cell over the landing) with water above or beside it (`liquidNear`) is refused, and the water over the column marks `waterOver`. With `waterOver` and not swimming, the climb takes the under-water branch: along its own level, then a level lower, "out from under the water" (F-25c4ah, F-35g/F-35n, F-25c4cq). That branch treats water over its head as a hazard to get away from, whatever the climb is for.
- **Why the water fetch is caught by it:** the adapter's `waterUp` asks the same climb for the fill-a-bucket step. Its guard against climbing away from water covers only water it has seen within 16 (`WATER_NEAR`), and this water was behind the stone, unseen.

## The fix (approved shape, with the lead's framing)

**The framing.** `waterOver` reads the water behind the stone before any break, so it is a safety refusal, not something the body has seen. The fix does not use it to find water. It only stops the climb for water from turning away. The climb for water does not turn away; it does not seek.

- **The flag:** with the water fetch's flag set (`wantsWaterOver`, set by `waterUp` around its climb only), a step cell refused only for water above or beside it is dug as the climb would dig it anyway.
  - It is the same cell, the step's own, in the climb's own order; no other target, no steering toward the water.
  - It is refused as before when any of these hold: lava is on any side or in it; sand or gravel holds the water (`liquidOverColumn`); sand or gravel rests on it; it is set aside; it is an island's edge.
- **Only after the break,** with the water in sight, does the fill step's own seen-water search take the source.
- **The guards, in the adapter:** the flag is set only for the water fetch's climb, with an empty bucket in hand, full air, and at least half health.
- **Every other climb** (food, logs, home, and the water fetch when a guard fails) keeps the under-water branch, byte for byte.
- **Marker:** "F-25c4dz: water over its head on the climb for water at <feet>: the cover broken for the fill", once a place, at most once a second; and "F-25c4dz: sealed its own opening at <cell>", at most once a second.

### The shape, amended at the lead's word: fill, then seal

An exploratory run with the first change (the climb breaking its head room and nothing more) filled at 355 ticks, then floated in the middle of the 49-wide basin until the limit. It went "Get out of the water: up for air" and "waiting for a feasible step" by turns, and logged "in deep water with no way out it can reach": its dry-ground search reaches 16, and the shore was 24 off. That float loop is filed apart as F-25c4ec.

The lead chose fill, then seal, as a player does:
- **The cover is broken:** the same cell, the climb's own head room.
- **The bucket is filled** from the source then in sight over the opening, from where it stands, with no swim up.
- **A block of its own is put back** into the cell its own climb broke: from its own stock, keyed to its memory of its own break, not to world data.
- **The tunnel is let drain.**
- **With nothing placeable it does not break in at all** (`WaterOverGuard`).
- **One marker for the seal,** at most once a second.

These are F-35g's own steps (`waterOverhead`, `overhead`: open, fill, reseal, drain), which it already takes for water it has seen over its head. F-25c4dz begins them from the climb for water's own step. No sighting is asked there, the water being the climb's own refusal of that cell. Every other condition of F-35g is kept.

## The bar (committed before the fixture and the change)

1. **A STAGED fixture**, `NativeWaterOverGameTests`, with three cases as below.
   - Main must fail (a) at least 7 of 10 fresh runs, or the case parks.
   - The branch must pass all three cases at least 19 of 20.
2. **A pure test** in core's `DiggerTest`:
   - with the flag, a step cell with water over it is dug, the same cell;
   - without the flag, the under-water branch as before;
   - with lava beside it, refused either way.
3. **The marker,** at most once a second.
4. **The classes ×3 on each side:** water and bucket, the cast, the climb, under water. Stop at any class worse at one-sided Fisher p < 0.10.
5. **One corpus gate.** Its report lists drowned deaths per run, each with the by-step check against the dz marker, even inside the cap.

### The fixture's criteria

**Staged** (STAGED, after e40c10 505's Echo):

- **Ground:** a block of stone raised clear of the world's floor. Corrected below: the basin 49 wide, with its rim level with the water.
- **The player:** in a closed pocket, its feet and head cells open, one block of stone over its head.
- **The water:** over that block, a basin of source water 25 deep, walled in stone, 7 by 7. It is not seen: the pocket is closed, and nothing of the water is in its knowledge.
- **The kit,** as the reserve-bound fixture's:
  - a stone pickaxe and a stone sword;
  - cobblestone, two iron ingots and bread;
  - an iron chestplate and a shield;
  - and, per case, below.
- **Daylight held.** Goal: the Nether portal.

**The cases:**

- **(a) The water fetch.** Two empty buckets, no water bucket, so its plan is "Fill a bucket with water". Full health and air.
  - **Passes when,** within 2,400 ticks, all of these hold (amended at the lead's word, before any counted run: fill, then seal):
    - the bucket is filled;
    - the cell over its head that it broke is sealed again;
    - it is alive, dry in its pocket or on its stair (touching no water, below the basin), with full air;
    - no "Get out of the water: up for air" was shown after the fill.
  - **Fails when:** any of those does not hold within the limit, or it dies.
- **(b) Control: under half health.** As (a), with health 9 of 20. Corrected below to the climb for food: under half health, no food and hungry.
  - **Passes when,** for 1,200 ticks: the stone over its head is not broken into the water (the cell stays stone, and no water enters its pocket), and a step "out from under the water" is shown.
- **(c) Control: a climb that is not the water fetch,** under the same column.
  - The kit as (a), but with a water bucket and one empty bucket, and no sticks or wood. Its plan is then the reserve turn's climb for logs ("Up for wood while its last pickaxe still digs"), at full health and air.
  - **Passes as (b).**
  - It is a climb for logs, not for food: the climb for food is asked only below 10 health, which is under half health, so the guard alone would keep it, and it would show nothing that (b) does not.

**Staging check:**
- in (a), a step of the water fetch's own completes (its climb for water, its tunnel for water, F-35g's "Water over its head: …" steps, or a fill), latched on the campaign's record of completed tasks. Measurement correction at the lead's word, after the counts: polled on the panel's label, the check raced the label's turn in 1 run of 20 on the branch (run 19, every pass criterion held), so it is latched on the event. Main ×10 and the branch ×20 are re-run on the corrected head. Before that: the water fetch's step ("Fill a bucket with water") is shown. Amended with fill, then seal: the climb's own first step is then taken by F-35g's steps ("Fill a bucket with water - Water over its head: open"), not shown as a climb step; on main "Fill a bucket with water - Climb toward the surface for water";
- in (b), the water fetch's step is shown;
- in (c), the reserve turn's step is shown.

### Staging corrections (approved by the lead, before any counted run)

**1. The basin 49 wide, not 7** (`13fb443a`).
- At 7 wide, the exploratory run on main (`9948a10a`) passed (a): the climb went "out from under the water" three blocks past the basin's edge, up its stone wall, and filled from the top at 1,896 ticks.
- The water over Echo was "too wide to get out from under", wider than the climb's reach along under water (`Digger.UNDER_WATER_REACH`, 20). 49 wide puts that reach inside the water on every side.
- At 49 wide, main's exploratory run (`dzX1`) failed (a) as Echo did: "out from under the water", then "Tunnel for water (on along its own)", with no bucket at 2,400 ticks. (b) and (c) passed.

**2. (b) is the climb for food** (`13fb443a`).
- As first written (health 9, bread, food level 20), the plan never climbed. Below 10 health, with food in hand or a full belly, `healHere` rests it to heal before anything, and (b) stood at "heal before going on" (exploratory run `dzB0`, its staging check failed).
- The campaign climbs under half health only when it has no food and is hungry, and that climb is the climb for food ("hurt and out of food"). So the water fetch's health guard is defensive: under 10 health the water fetch is not reached.
- (b) is staged at health 9 (held there), no food, food level 6, under the same column. Its staging check is any "Climb toward the surface".
- The guard is covered by a pure test of its predicate (`WaterOverGuardsTest`).

**3. The basin's rim level with the water, and (a)'s end read strictly** (`7a9abb5d`).
- A rim one block over the water held a swimmer out of reach of any shore.
- (a)'s end check had read "out of the water" as not submerged, which passed a body afloat with its head out. It now reads as not touching the water, as the criteria say.

## Acceptance evidence

| Criterion | Check | Result | Evidence |
| --- | --- | --- | --- |
| Main fails (a) at least 7 of 10 | `NativeWaterOverGameTests`, 10 fresh runs on main `1a83096a` with the fixture at its corrected staging check (`9838f4f1`) | **fails 10 of 10** | no bucket at 2,400 ticks in every run, "out from under the water" then "Tunnel for water (on along its own)"; (b) and (c) pass 10 of 10. The first 10, before the staging check was latched, also failed 10 of 10 |
| The branch passes (a), (b) and (c) at least 19 of 20 | the same, 20 runs on the branch at `9838f4f1` | **passes 20 of 20** | (a) filled at 41 to 44 ticks, resealed, drained, dry below the basin at full air, no "up for air" after the fill; each run "F-25c4dz: water over its head …" and "F-25c4dz: sealed its own opening at …" once. Before the latch (`7f2084b1`): 19 of 20, the one failure (a)'s staging check alone (run 19: the polled label had turned before the first sample, every pass criterion held) |
| `DiggerTest`: with the flag the same cell dug; without, the under-water branch; lava refused either way | `DiggerTest` (core), `WaterOverGuardsTest` (adapter) | **20 of 20; 2 of 2** | three new `DiggerTest` cases (the head room dug with the flag, the under-water branch without, lava beside or gravel under the water refused either way); the guards: an empty bucket, a block to put back, full air, half its health or more |
| Classes ×3 per side (water and bucket, cast, climb, under water) | 36 classes, 69 tests, main `1a83096a` with the fixture and the branch | 35 classes pass ×3 on each side; `NativeWaterBoxGameTests` (F-35n) failed ×3 on the branch | the F-35n box's premise ("no bucket can be filled here") made false by dz wherever a block can be put back: corrected at the lead's word (below), and the box class given a dz case; both counted ×10 and ×20 below |
| Corpus gate, drowned deaths per run with the by-step check | Actions run 50860226211 on `9838f4f1`, 3 runs, baseline `33e90117` | **passes, 0 confirmed** | below |

### The F-35n box and its dz case (at the lead's word)

**The conflict.** `NativeWaterBoxGameTests.boxedInUnderWaterItsClimbHandsBackAndDoesNotComeBack` (F-35n, staged after e40a21 505's Kindred under an aquifer) failed in all three class runs on the branch, with "1: the climb did not hand back in 600 ticks". It passed on main.
- Its documented premise is: "The water over and round the tunnel is behind stone it never sees through, so no water it knows of is in reach and no bucket can be filled here."
- With dz, the climb for water opened the water over its own ceiling, filled, resealed, and went on to the cast's lava search, so it never had to hand back.

**Correction 1, a premise correction** (`0ed4fc1e`, STAGED):
- The box is blackstone, not stone, and its kit holds no blocks. Stone's cobble would give it a block to put back after its first dig; blackstone, as hard as stone, drops nothing it spends.
- A staging check at setup fails loudly ("STAGING: …") should blackstone or any item of its kit come into `SEALING`.
- Every F-35n assertion is unchanged. `PortalRunCampaign.SEALING` was made package-private for the check, with no behaviour change.

**Case 2, a dz case in the same box** (stone, the original kit with 64 cobblestone; criteria `2f7c7450`, a watcher fix `96b1a7a7` that left the criteria unchanged, then tightened before any count `31cd8715`). Within 2,400 ticks:
- a water bucket is in its inventory;
- the cell it opened is sealed again;
- no step out from under the water follows the reseal.

Then, within `STUCK_TICKS` + 600 of the reseal, its feet leave the box (past its stone eight each way, or over its lake), or the watchdog opens a spell.
- After the fill, the cast's lava search finds every face of the box water. It logs "WAITING … CAST_PORTAL: no task, tunnel: … liquid by …" and waits, with a one-cell "Tunnel past liquid … advance" about every 1,200 ticks.
- Those one-cell steps do not keep resetting the watchdog. In the exploratory run on the branch, it filled at 38, resealed at 45, and the watchdog opened its spell at 3,956, within the bound.

**Counts** (main ×10 at least 7 failures of case 2, the branch ×20 at least 19 passes, the F-35n case passing on both sides), on `31cd8715`:

| Side | F-35n case | Case 2 |
| --- | --- | --- |
| Main (`1a83096a` with the fixture and `SEALING`'s visibility), ×10 | **passes 10 of 10** | **fails 10 of 10** (no bucket within 2,400) |
| The branch, ×20 | **passes 20 of 20** | **passes 20 of 20** |

On the branch, case 2's watchdog opened its spell 3,555 to 3,756 ticks after the reseal in every run, within `STUCK_TICKS` + 600.

## Corpus gate

**Run:** Actions run 50860226211 on `9838f4f1` (main `1a83096a` merged in), baseline `33e90117`, 3 runs. Every job is green.

**Verdict:** passes. 316 of 472 scenes pass (66.9%), with 70 failing and 86 intermittent.

**Flagged:** 6 scenes. The confirm stage cleared all 6, so none is confirmed:

| Scene | Branch failed | Main passed |
| --- | --- | --- |
| `diag-holepit-079bdc2-8675309-echo-51440` | 0 of 3 | 3 of 3 |
| `e40a15-dbf4e5c-8675309-kindred-69308` | 0 of 3 | 3 of 3 |
| `e40a20-79a9aad-8675309-kindred-127220` | 1 of 3 | 2 of 3 |
| `f29e-on-707-echo-28809` | 1 of 3 | 3 of 3 |
| `factions-e40a16seeds-b7b4bec-20261030-echo-43234` | 1 of 3 | 2 of 3 |
| `factions-e40a16seeds-b7b4bec-707-kindred-88286` (known intermittent) | 0 of 3 | 3 of 3 |

**Newly passing against the baseline:** 23.

**The change in the corpus:** once a run, every time the same replayed body, `R2cf0174_1`.
- It logged "F-25c4dz: water over its head on the climb for water at …: the cover broken for the fill", then "F-25c4dz: sealed its own opening at … (its bucket filled)" in the same second.
- No "held for reconciliation" in any run.
- That body did not die in any run.

**Deaths on actual counts** (main's `tools/corpus/death_count.py`; per-run caps, lava a mean of 7.0):

| Kind | Cap | Run 1 | Run 2 | Run 3 |
| --- | --- | --- | --- | --- |
| zombie | 42 | 35 | 34 | 33 |
| skeleton | 22 | 18 | 15 | 18 |
| drowned | 10 | 8 | 9 | 10 |
| lava (mean 7.0) | 7.0 | 8 | 7 | 7 |
| spider | 8 | 0 | 5 | 3 |
| creeper | 5 | 4 | 3 | 3 |
| fall | 2 | 1 | 0 | 2 |
| other | 1 | 1 | 0 | 1 |
| warden | 1 | 1 | 1 | 1 |
| witch | 1 | 1 | 1 | 1 |

- **Lava:** the mean is (8 + 7 + 7) / 3 = 7.3, over its 7.0.
- **Spider:** 5 in run 2, over 4, so the 10-s by-step check applies.
- **Clearing:** neither the lava deaths nor run 2's spider deaths are of the marked body, so each clears by the rule (an over-cap death clears if no marker from the same body came within 10 s before it). Every other kind is within its cap.

**Drowned deaths per run, each by-step checked against the dz marker** (the lead's ask, even inside the cap). None is the marked body, so none had a dz marker from the same body within 10 s before it; all clear.

| Run | Drowned (by drowning) | Killed by the Drowned mob | Nearest in time to the marker |
| --- | --- | --- | --- |
| 1 | `Rea7a3fa_1`, `Rd508fc5_1`, `R9385adc_1`, `Rab431d7_1`, `Rd5e1fbd_1`, `Refd4bc9_1`, `R4a694f6_1`, `Rfe97a78_1` | `R688ff40_1` | marker at 18:11:13, of `R2cf0174_1`, which did not die |
| 2 | `Rd508fc5_1`, `R9385adc_1`, `Rab431d7_1`, `Rd5e1fbd_1`, `Refd4bc9_1`, `R4a694f6_1`, `Rfe97a78_1` | `Rba1af37_1`, `R688ff40_1` | `R688ff40_1` at 18:05:00, 24 s before the marker at 18:05:24 |
| 3 | `Rd508fc5_1`, `R9385adc_1`, `Rab431d7_1`, `Rd5e1fbd_1`, `Refd4bc9_1`, `R4a694f6_1`, `Rfe97a78_1` | `Rba1af37_1`, `R6bc1429_1`, `R688ff40_1` | `R688ff40_1` at 18:07:03, 21 s before the marker at 18:07:24 |

The same bodies drowned in each run, as replays of deaths by water. Their death_count tallies are 8, 9 and 10.

## Remaining limitations and handoff

Remaining: the PR's CI, then the live read in the next E-40 iteration (505's Echo, or any climb for water under water it was refused for).
