# F-25c4di1h — Woken with nothing at night in the open, mobs coming: it holes up in its own column before they reach it

Date: 2026-12-21 (closed 2026-12-22)
Agent / branch: Claude, LOOPS / `claude/respawn-spiral-1221`, from main `0b9c79d3`, at the lead's word
Build: the definition and criteria are committed first, before any run
Design parent: F-25c4di1 (the respawn loop's deaths: what it does on waking)
Status: complete (2026-12-22), landed as is at the lead's word: safe (0 deaths in a pit; live, 8 of 8 pits given up), the base for F-25c4di1i. The live gain is not shown.

## The census: e40c10's consoles

The census is from `claude/corpus-data-e40c10-consoles-1221` at `d21e944c`, `e40c10-5de0ed6-606` and
`e40c10-5de0ed6-20261030`. All three deaths are in the Overworld, after a respawn, at night, with armour 0.

| Seed, body | Console time (tick) | Death | Since its last death | What led in |
| --- | --- | --- | --- | --- |
| 606 Sol | 12:37:51 (69595) | spider, at 153, 66, 18, under the sky, holding nothing | 72 s of game time (1,441 ticks) after a creeper death underground at 271, 23, 4 | Respawned at 187, 78, -6 with nothing. Its dig-in stopped one step down, which counted as a shelter ("depth 1 from its own sky"). It had no block to seal with, so it waited there open. A zombie came 3 s later. "Dig in for the night" was then started at 4 places and cut each time within a second, "A hostile mob is attacking; fight back first". Back-offs from a zombie, then a spider, took it 35 blocks off, into water, then a creeper. Dead at 3.4 health. |
| 606 Sol | 12:37:59 (70131) | skeleton, at 159, 69, -11, under the sky, holding dirt | 27 s (536 ticks) | Respawned at 183, 75, -10. It dug its stair 5 down; the dig was cut "fight back first" by a zombie. It backed off out of the stair, then fought a zombie and a skeleton with dirt in hand: "21 hits, 21 critical", the zombie killed, 2.8 health left. Shot. |
| 20261030 Sol | 09:39:09 (86253) | zombie, at -9, 118, -11, under cover, holding a sapling | 4.4 game minutes (5,203 ticks) after a zombie death at 80, 82, 8 | Woken by day with nothing. It dug for stone on a hillside until nightfall, then fought back and backed off from a zombie and a skeleton by turns. The dig-in it began was overtaken by back-offs. "Hole up: back into the passage" outmatched, dead. |

**What the two 606 deaths share:** woken with nothing (no weapon, no armour, no block), at night, under the sky, with
mobs coming. Its night's dig-in is cut by the first mob that comes for it, before the mob is in reach. The back-off then
takes it out of what it has dug, into the open, and it starts over. It never gets sealed in. With fists and no armour,
two mobs kill it.

**20261030 Sol is outside this slice's definition:** it woke by day and died after nightfall, under cover on a hillside,
carrying dirt from its own dig for stone. It is counted in the census and in the gate's reading, not claimed here.

**The seam with F-25c6n5b** (agreed with NETHER LAVA, 2026-12-21): this slice owns from the respawn on; F-25c6n5b
owns any fall or lava death and the steps into it. F-25c6n5b's census is three Nether lava-fall deaths on e40c10, none
after a fresh respawn. No body or time is in both.

**A sibling, not this slice:** F-25c4dh8 (held to fight unarmed and unarmoured among three or more hunters: compare
holing up) is about the fight once a mob is in reach. This slice is about the time before any mob is in reach.

## The definition (the claim, stated before any run)

**Woken with nothing at night in the open, mobs coming:** when all of these hold,
- it is in the Overworld, at night, under the sky (not `underground`),
- it has no weapon, no armour and no block to seal with,
- a hostile on foot is after it, but none is in reach,

it holes up in its own column: it digs straight down two by hand, drops in, and puts back over its head the block the
dig gave it. Its steps are labelled "Hole up: …", so a mob after it but not in reach does not stop them (the existing
hole-up rule). A mob in reach is fought or backed off from, as now. Once sealed, it waits for daylight there, as the
night's shelter does now.

**Its end (the lead's tightening, before any counted branch run):** the hole-up ends at day, or once no hostile has been
seen within 16 for 200 ticks, by sight only. Its pit is then the plan's: by day it climbs out through its own block, and at
night its existing night-shelter rule keeps it there until daylight, as for any night's shelter. Ended, it begins no new
pit for 400 ticks. A mob in reach, or one come into the pit's top before the cap, is fought or backed off from as now, and
the pit is taken up again after.

**The watchdog (stated, not changed):** the stuck clock runs only while the step before was not a passive one
(`lastActive`), and every "Hole up …" step is passive, as are "Wait for daylight", fights and back-offs; dug in for the
night (`dugInForTheNight`) it is set to 0. This is main's watchdog, untouched by this slice, so in its pit no spell can
open. Each run's spells ("Goal made no progress for …") and what the player did after each are recorded below. Whether
the hole-up should count as stuck time is the lead's to rule; this slice does not change it.

**Otherwise, unchanged:** armed, armoured, carrying blocks, underground, by day, or with nothing after it.

**Earned only:** it digs with its own hand, and seals only with a block it picked up from its own dig. No block is
granted. It sees only what the existing threat checks see (a mob's target and its own sight), never an unseen mob's
position.

## The fixture: `NativeWakeInTheOpenGameTests` (STAGED)

The fixture is STAGED, and says so in its javadoc.

**The scene:**
- A flat field, 41 by 41: grass over five of dirt over stone, open to the sky. The night is held at 18000, the
  difficulty normal.
- The player at its middle as if just woken: inventory empty, no armour, no off-hand, health 20, food 20. The dragon
  End goal (find the End portal) is started, so its stage is Wood, as in the census.
- At tick 40 after the goal starts, two zombies and a skeleton are spawned 14 blocks off, on three sides, AI on and
  persistent, each set to target the player.

**Staging check (latched):** within 200 ticks of the mobs' spawning, at least one of them is within 8 of the player and
targeting it. A run where this never happens fails with "STAGING" and counts neither way.

**Pass:** the player is alive 4,000 ticks after the mobs spawn, with the night held all that time. Why 4,000: 200 s,
about 2.8 times the census's longest survival after a waking (606 Sol's first, 72 s), and longer than the watchdog's
STUCK_TICKS (3,600), so a spell that could open would.

**Fail:** the player dies.

**The numbers, stated before any run:**
- main `0b9c79d3` ×10: at least 7 must fail, or the slice is not shown and goes back to the lead.
- The branch ×20: at least 19 must pass.

**Co-measures (the branch, one run of each class):** NativeNightShelter, NativeNightShelterDepth, NativeShelterSeal,
NativeShelterWay, NativeNights, NativeNightWalk, NativeNightMeanwhile, NativeRespawn, NativeRespawnCave,
NativeKitBeforeNight, NativeWakeAtBed, NativeFactionShelter. All their required tests must pass.

**Corpus gate:** the usual death bar (#630). The marker line for where the change acts:
"F-25c4di1h: woken with nothing in the open, a mob coming: holes up in its own column at …".

**Changed before any counted run** (a staging fix, not the pass rule):
- The field is 41 by 41, not 25: at 25 the mobs, 14 off, would have stood off it. The ground is grass over five of dirt.
- The goal is the End goal, not the dragon goal. The test server refuses the dragon goal ("The dragon fight is off on
  this server"), so the first main run failed at "Goal accepted", before the scene. That run was stopped and is not
  counted. From scratch both goals' stage is Wood.

## Results

**Every branch count, in order** (main and the fixture unchanged throughout):

| Head | Result | Stands? |
| --- | --- | --- |
| `88d23923` | 19 of 20 | No: no end condition yet |
| `d9650ef6` | 20 of 20 | No: the end condition never ran (once capped, main's underground hole-up took over) |
| `cf3011e7` | 18 of 20 | No: below the bar (it fought from the pit's floor with a mob on the rim) |
| `144ca4e5` | 19 of 20 | No longer: it met the bar, but live the pit was capped in 1 of 7 tries (its gate, below), so the lead ruled a fifth iteration |
| `289b228a` | 20 of 20 | No: superseded before its gate by the ranged rule (its gate, 50943080959, cancelled after it had started) |
| `b9d6a68c` | 20 of 20 | No: superseded. The ranged rule was withdrawn by the lead and reverted; this ×20 finished before the withdrawal reached me. The rule did not fire in it (the skeleton was out of sight behind the stair's wall; the zombies at 14.0 were beyond 12.6). Gate 50946374683: cancelled, ranged rule withdrawn |
| `56d6f017` | 19 of 20 | **Yes: the count that stands** (the ranged rule reverted; a pit only on ground it sees, given up on a refused dig) |

The branch changes after main ×10 only add conditions and fixes to the branch's own code. Main and the fixture are as
they were, so main's 10 failures stand. `6d2209f1` adds ticks to the markers and the fixture's last line, log only, for
the lead's measure; its ×20 gives the per-run figures below and is not a further count.

### main `79be12b1` (main `0b9c79d3` and the fixture only) ×10: 10 of 10 fail

Every run died on the scene, 330 to 388 ticks after the mobs came, none a staging failure: 6 killed by a zombie, 4 by
the skeleton. Each one the same way as the census: "Dig in for the night" cut "A hostile mob is attacking; fight back
first", then cover from the skeleton, a back-off from a zombie, and an empty-handed fight. Run 1: "fight starts with
zombie: health 20.0 … weapon air", then "11 hits, 11 critical", then dead. The pass rule did not change with the
tightening, so these stand.

### Not counted: the branch at `88d23923`, before the tightening, ×20: 19 pass

These ran before the lead's tightening was committed (no end condition), so they are not counted. One finding from them:
run 16 died. A zombie came into the pit's top before the cap went on, and the cap step, its cell not free, waited "for its
block" with dirt in hand while the zombie hit it from inside the pit. Health was 11 at 200 ticks, then it died, 267 ticks
after the mobs came. Fixed with the tightening: with a mob in reach or in the pit's top, the pit gives way to the fight.
No "Goal made no progress" line appears in any of the 20 runs.

### Not counted: the branch at `d9650ef6` ×20: 20 pass, but the end condition never ran

All 20 passed at health 20 with 0 spells, but "ends its hole-up" appeared in none. Once capped, the pit counts as
underground, and main's underground hole-up took over (with its "dig away from the skeleton" churn, 4 to 7 times a run,
each cell sealed again), so the end check never ran. Not counted, as the lead's end condition was not in effect.

**Fixed after, before the counted runs:**
- The pit owns the hole-up, capped or not, until its end. Ended, its column is its night's shelter, and the underground
  hole-up is not taken up there again until a hostile is seen within 16.
- The cap waits until it has landed and its head is clear of the cap's cell. A trial run's cap was "obstructed" under a
  second after the pit began, long before any mob 14 off could be there. This fits its own falling body being in the way;
  run 16 of the first set failed the same way. With a block in hand and the cap still refused, it logs why and the plan
  goes on, rather than waiting.
- The give-up for taking too long applies only before the cap.

### The branch at `cf3011e7` ×20 (counted): 18 pass, 2 fail; below the bar of 19

Runs 2 and 15 died, 287 and 268 ticks after the mobs came. Each was three down, its cap step chosen, when a zombie on the
pit's rim counted as "in reach" (`onFootInReach`: within 3 and in sight). The pit gave way to the fight, as its rule then
said, and it fought from the bottom of its open pit and was killed. Three down, a mob on the rim cannot strike it. The
other 18 passed at health 20, 0 spells each, each hole-up ended "no hostile seen within 16 for 200 ticks".

**Fixed after:** from two down, only a mob inside the pit's top makes it give way; a mob in reach still does before then.
The ×20 is run again from the fixed head, the criteria unchanged.

### The branch at `144ca4e5` ×20 (counted): 19 of 20 pass; the bar is met

- **The 19 passes:** each alive at health 20, 4,000 ticks after the mobs came, all three mobs alive outside. Each one: the
  marker, three digs by hand, the cap, "Hole up: wait in its pit", then "ends its hole-up … no hostile seen within 16 for
  200 ticks", then waiting for daylight in its shelter.
- **Spells (the watchdog, unchanged):** 0 "Goal made no progress" lines in all 20 runs. No spell opened, so no rescue
  was asked. Main's `passive()` covers every "Hole up" step and the night's wait, and `dugInForTheNight` sets the clock to 0.
- **Run 1 died,** 247 ticks after the mobs came. Its cap was refused "obstructed" after it had landed, with a mob then in
  the pit's top. It gave way to the fight from the bottom, as its rule says for a mob in the pit, and a zombie killed it.
  This is the open edge left: a mob that reaches the pit's top before the cap.

### The figures run: `6d2209f1` ×20 (log only over `144ca4e5`): 20 of 20 pass

The lead's measure: per run, the di1h hole-up's ticks (its start marker to "ends its hole-up") and the night-shelter ticks
after it in the same column (to the fixture's end, the night held, so no shelter ever ended by daylight). All 20 hole-ups
ended "no hostile seen within 16 for 200 ticks".

| Run | Result | Hole-up ticks | Night-shelter ticks after (to the scene's end) | Spells |
| --- | --- | --- | --- | --- |
| 1 | pass | 297 | 3694 | 0 |
| 2 | pass | 217 | 3773 | 0 |
| 3 | pass | 218 | 3772 | 0 |
| 4 | pass | 294 | 3698 | 0 |
| 5 | pass | 295 | 3695 | 0 |
| 6 | pass | 216 | 3774 | 0 |
| 7 | pass | 295 | 3695 | 0 |
| 8 | pass | 217 | 3775 | 0 |
| 9 | pass | 295 | 3695 | 0 |
| 10 | pass | 217 | 3774 | 0 |
| 11 | pass | 217 | 3773 | 0 |
| 12 | pass | 218 | 3772 | 0 |
| 13 | pass | 217 | 3774 | 0 |
| 14 | pass | 217 | 3773 | 0 |
| 15 | pass | 217 | 3773 | 0 |
| 16 | pass | 217 | 3773 | 0 |
| 17 | pass | 295 | 3696 | 0 |
| 18 | pass | 217 | 3774 | 0 |
| 19 | pass | 296 | 3696 | 0 |
| 20 | pass | 296 | 3694 | 0 |

- **Totals:** hole-up 4968 ticks (mean 248, range 216 to 297); night shelter after it 74843 ticks (mean 3742).
  Together that is 3991 ticks a run, nearly all of the fixture's 4,000-tick window, and all of it passive to
  the watchdog: 0 spells in 20 runs. This is F-25c4di1h1's measure; the watchdog is unchanged, as the lead ruled.
- **The two hole-up lengths:** 216 to 218 ticks, or 294 to 297. Both are 200 unseen ticks plus the dig and cap; the longer
  ones saw a hostile again about 78 ticks into the wait. That reading is from the figures only: no sighting line is
  logged.

### Co-measures (the branch at `144ca4e5`, one run)
NativeNightShelter, NativeNightShelterDepth, NativeShelterSeal, NativeShelterWay, NativeNights, NativeNightWalk,
NativeNightMeanwhile, NativeRespawn, NativeRespawnCave, NativeKitBeforeNight, NativeWakeAtBed and NativeFactionShelter:
all 26 required tests pass. No "F-25c4di1h" line appears in the run: their players are armed, armoured, carry blocks or
meet no mob coming, so the change does not act in them.

## Corpus gate (run 50929698096, on `6d2209f1`; baseline `33e90117`)

The gate's own verdict is "fails": 8 flagged, 3 confirmed. Read on the death bar (#630) and the three-part scene rule:

**Death bar, actual counts** (runs 1, 2, 3; caps from #630):

| Kind | Run 1 | Run 2 | Run 3 | Cap |
| --- | --- | --- | --- | --- |
| zombie | 31 | 36 | 37 | 42 (by-step over 41) |
| skeleton | 21 | 17 | 20 | 22 |
| drowned | 10 | 10 | 9 | 10 |
| spider | 1 | 1 | 6 | 8 (by-step over 4) |
| creeper | 5 | 5 | 4 | 5 |
| fall | 1 | 0 | 0 | 2 |
| other | 1 | 1 | 1 | 1 |
| witch | 1 | 1 | 1 | 1 |
| warden | 1 | 1 | 1 | 1 |
| lava | 7 | 6 | 9 | mean 7.0 |

- **Lava mean 7.33, over 7.0:** cleared on the marker rule. The three bodies the change acted on (below) died only by a
  zombie and a skeleton, so no lava death had a marker from its body.
- **Spider 6 in run 3, over 4:** checked by step for the same reason. No spider death is a marked body's, so it clears.
- Every other kind is within its cap.

**The three confirmed scenes,** each with the branch failing 2 of 3 and main passing 2 of 3:
- e40a14-80b7150-101-echo-5557 (known intermittent)
- e40a20-79a9aad-8675309-kindred-127220
- factions-e40a16seeds-b7b4bec-20261030-echo-43234

Each clears on all three parts of the scene rule:
- Main failed it alone once.
- The one-sided Fisher p is 0.5 (1 of 3 against 2 of 3).
- No "F-25c4di1h" line appears in any branch confirm, nor are any of these the bodies the change acted on in the full
  runs.

**Reading: the death bar passes, 0 confirmed.**

**Where the change acted** (7 pits in 3 bodies). The ticks are from the markers; a give-up line carries no tick, so a
pit given up has no figure.

| Run | Scene (baseline) | Pit begun (tick) | Then | Hole-up ticks | Shelter ticks after | Scene |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | factions-110-d5057a4-110-kindred-190720 (pass) | 21438 | died in its open pit, two down, to a zombie, after backing off and fighting between digs | 164, to the death | - | fail |
| 1 | factions-110-d5057a4-110-sol-115671 (intermittent) | 92686 | given up: out of its column, 2 off | no tick | - | pass |
| 2 | factions-110-d5057a4-110-sol-115671 | 93977 | capped; ended, no hostile seen | 415 | 85 (out of its column) | pass |
| 2 | e40a22-d2389c9-707-kindred-136143 (intermittent) | 139952 | given up: out of its column | no tick | - | pass |
| 3 | factions-110-d5057a4-110-sol-115671 | 91750 | two dug, the third refused "Nothing solid to break"; backed off from a skeleton, shot (hunger 0) | 388, to the death | - | fail |
| 3 | e40a22-d2389c9-707-kindred-136143 | 137217 | given up: out of its column | no tick | - | pass |
| 3 | e40a22-d2389c9-707-kindred-136143 | 137627 | given up: out of its column | no tick | - | pass |

- **Totals with a figure:** hole-up 967 ticks (3 pits), night shelter after 85 ticks (1 pit). There are 4 give-ups
  without a tick.
- **Live, the pit rarely finished:**
  - 1 of 7 was capped.
  - 2 died in the open pit. One was a scene the baseline passes 3 of 3: factions-110-kindred-190720, failed 1 of 3,
    not flagged by the 2-of-3 rule.
  - 4 were given up when it was put out of its column.

  In both deaths a mob was already near as the pit began, the open edge seen in the fixture's run 1. The gate's rule
  does not flag this; it is recorded here for the lead.

## The fifth iteration (the lead's ruling after the gate): `289b228a`

**What changed:**
- **A pit is begun only with no hostile seen within R = 12.6,** straight-line, by sight. R is derived from the design:
  - the dig to the cap takes 95 to 96 ticks (its own cap marker, the staged fixture ×3);
  - a zombie on the ground gains 0.23 × 0.23 = 0.0529 a tick against friction 0.546, so 0.0529 / 0.454 ≈ 0.1165 blocks a
    tick, and 96 × 0.1165 ≈ 11.2 blocks;
  - it strikes from 0.3 + (√2.04 − 0.6) + 0.3 ≈ 1.43 between centres;
  - 11.2 + 1.43 ≈ 12.6.

  With a hostile seen within R it does as main does (no pit), and says so in one line: "a hostile seen within 12.6 …:
  no pit, as before".
- **Ticks on every di1h line:** begin, cap, end, give-up and shelter left, and a new line for a death in the pit (capped or
  not).

**Main and the fixture are unchanged,** so main's 10 of 10 failures stand.

### `289b228a` ×20 (counted): 20 of 20 pass

Per pit: 20 begun, 20 capped (92 to 99 ticks after beginning), 0 given up, 0 died in the pit. There are no "no pit, as
before" lines: the mobs start 14 off, outside R. There are 0 spells.

| Run | Result | Cap | Hole-up ticks | Night-shelter ticks after (to the scene's end) | Spells |
| --- | --- | --- | --- | --- | --- |
| 1 | pass | capped at 97 | 296 | 3694 | 0 |
| 2 | pass | capped at 94 | 216 | 3774 | 0 |
| 3 | pass | capped at 94 | 217 | 3774 | 0 |
| 4 | pass | capped at 97 | 296 | 3694 | 0 |
| 5 | pass | capped at 99 | 217 | 3774 | 0 |
| 6 | pass | capped at 95 | 294 | 3697 | 0 |
| 7 | pass | capped at 94 | 293 | 3697 | 0 |
| 8 | pass | capped at 93 | 292 | 3699 | 0 |
| 9 | pass | capped at 97 | 296 | 3695 | 0 |
| 10 | pass | capped at 98 | 297 | 3695 | 0 |
| 11 | pass | capped at 94 | 217 | 3773 | 0 |
| 12 | pass | capped at 94 | 293 | 3697 | 0 |
| 13 | pass | capped at 95 | 217 | 3773 | 0 |
| 14 | pass | capped at 97 | 216 | 3774 | 0 |
| 15 | pass | capped at 93 | 217 | 3773 | 0 |
| 16 | pass | capped at 95 | 218 | 3773 | 0 |
| 17 | pass | capped at 92 | 215 | 3776 | 0 |
| 18 | pass | capped at 98 | 297 | 3694 | 0 |
| 19 | pass | capped at 99 | 217 | 3774 | 0 |
| 20 | pass | capped at 97 | 217 | 3774 | 0 |

## The ranged rule (the lead's ruling): `b9d6a68c`

One of the gate's two deaths in a pit was a skeleton's shot, which the walk-speed R does not cover. Now no pit is begun with
a skeleton's kind seen within its own shot. The range comes from the game's goals (Minecraft 1.21.1, yarn build 3, read
from the mapped jar):
- **Skeleton, stray and bogged:** `AbstractSkeletonEntity` builds its `BowAttackGoal` with a max range of 15.0. Bogged
  changes only its fire intervals.
- **Pillager:** `PillagerEntity`'s `CrossbowAttackGoal` is 8.0. That is under R, and a pillager walks in too, so it is held
  to R = 12.6.

Melee mobs keep 12.6, and the same "no pit, as before" line names the kind and its bound. 289b228a's 20 of 20 was
superseded by this before its gate, and that gate (50943080959) was cancelled after it had started.

**The fixture under this rule:** its skeleton is set down 14 off on open ground, in sight: within 15. So the pit is not
begun, and the run does what main does. That is not staged around; the ×20 below is the honest result.

### `b9d6a68c` ×20 (counted): 20 of 20 pass, and the rule as written does not fire in the fixture

- **Per pit:** 20 begun, 20 capped (94 to 99 ticks after beginning), 0 given up, 0 died in the pit.
- **No "no pit, as before" line in any run,** and 0 spells.
- **Why the skeleton does not stop the pit,** checked with a temporary log, not committed, on 2 more runs. At each pit's
  start the skeleton was 14.2 off, within its 15, but `canSee` was false: the player stands one step down its night's
  stair, whose wall hides the skeleton. The zombies, at 14.0 and in sight, are outside 12.6. By sight only, as ruled, the
  pit begins. So the fixture does not test the ranged rule; that is the gate's to show live.

| Run | Result | Capped (ticks after begun) | Hole-up ticks | Night-shelter ticks after (to the scene's end) | Spells |
| --- | --- | --- | --- | --- | --- |
| 1 | pass | 95 | 294 | 3698 | 0 |
| 2 | pass | 94 | 219 | 3771 | 0 |
| 3 | pass | 96 | 217 | 3774 | 0 |
| 4 | pass | 96 | 217 | 3773 | 0 |
| 5 | pass | 96 | 295 | 3695 | 0 |
| 6 | pass | 97 | 218 | 3773 | 0 |
| 7 | pass | 97 | 296 | 3694 | 0 |
| 8 | pass | 96 | 295 | 3695 | 0 |
| 9 | pass | 94 | 293 | 3697 | 0 |
| 10 | pass | 95 | 217 | 3773 | 0 |
| 11 | pass | 94 | 216 | 3774 | 0 |
| 12 | pass | 96 | 295 | 3697 | 0 |
| 13 | pass | 98 | 217 | 3773 | 0 |
| 14 | pass | 99 | 217 | 3773 | 0 |
| 15 | pass | 96 | 218 | 3772 | 0 |
| 16 | pass | 97 | 297 | 3694 | 0 |
| 17 | pass | 95 | 294 | 3698 | 0 |
| 18 | pass | 96 | 215 | 3775 | 0 |
| 19 | pass | 96 | 218 | 3772 | 0 |
| 20 | pass | 95 | 217 | 3775 | 0 |

## The ranged rule withdrawn; ground it sees and a refused dig (the lead's ruling): `56d6f017`

The lead withdrew the ranged rule. In the fixture, with a skeleton 14 off, the pit was begun and capped in 92 to 99
ticks, 20 of 20. The live skeleton death (115671, the first gate) came of a pit left open after a refused dig, not of the
range. b9d6a68c is reverted, and R = 12.6 stays.

**Now:**
- **Begun only on what it can see:** the block it stands on must be dirt of a kind a hand digs quickly and that gives
  the cap's block. A player does not see the cells under that, so each is checked as it is laid open. Anything else
  there, and the pit is given up at once, with a line naming the block.
- **A refused dig in the pit gives it up at once,** with a line naming the runtime's reason. Then it does what main does.
- **The refusal at 115671 was a dig of a cell already open:** dug, not yet dropped into, and dug again ("Nothing solid to
  break"). No dig is now issued for an open cell: it waits to drop in, or steps off the pit's rim into it.

### `56d6f017` ×20 (counted): 19 of 20 pass; the bar is met

**Per pit:** 20 begun, 19 capped (95 to 98 ticks after beginning), 0 given up, 1 died in its pit. There were no "no pit,
as before" lines and 0 spells.

**Run 19 died in its pit, not capped,** 238 ticks after it began. At its cap step all three mobs were within 8, and a
zombie was in the pit's top. The pit gave way to the fight, as its rule says, and it was killed two to three down.

This is the open edge seen before, and R = 12.6 leaves it by design: a zombie 14 off at the start is about 14 − 96 ×
0.1165 ≈ 2.8 off at the cap.

| Run | Result | Pit | Hole-up ticks | Night-shelter ticks after (to the scene's end) | Spells |
| --- | --- | --- | --- | --- | --- |
| 1 | pass | capped at 97 | 216 | 3774 | 0 |
| 2 | pass | capped at 96 | 295 | 3696 | 0 |
| 3 | pass | capped at 97 | 296 | 3694 | 0 |
| 4 | pass | capped at 98 | 294 | 3696 | 0 |
| 5 | pass | capped at 96 | 295 | 3695 | 0 |
| 6 | pass | capped at 95 | 216 | 3774 | 0 |
| 7 | pass | capped at 96 | 295 | 3694 | 0 |
| 8 | pass | capped at 97 | 216 | 3775 | 0 |
| 9 | pass | capped at 97 | 297 | 3693 | 0 |
| 10 | pass | capped at 96 | 295 | 3696 | 0 |
| 11 | pass | capped at 97 | 296 | 3694 | 0 |
| 12 | pass | capped at 96 | 295 | 3695 | 0 |
| 13 | pass | capped at 95 | 294 | 3696 | 0 |
| 14 | pass | capped at 96 | 295 | 3695 | 0 |
| 15 | pass | capped at 96 | 295 | 3696 | 0 |
| 16 | pass | capped at 96 | 216 | 3774 | 0 |
| 17 | pass | capped at 98 | 217 | 3773 | 0 |
| 18 | pass | capped at 98 | 217 | 3774 | 0 |
| 19 | **fail** | not capped: died in its pit after 238 ticks, a zombie in its top | - | - | 0 |
| 20 | pass | capped at 97 | 296 | 3694 | 0 |

## Corpus gate on `34473d64` (run 50949479417; code `56d6f017`; baseline `33e90117`)

The gate's own verdict is "fails": 9 flagged, 1 confirmed. Read on the death bar (#630) and the three-part scene rule:

**Death bar, actual counts (runs 1, 2, 3):**
- Within cap: skeleton 17/22/18 (cap 22), drowned 10/10/10, spider 1/2/3, creeper 2/2/3, witch 1, warden 1/0/1, fall
  2/0/1, slime 1/0/1. Lava 6/6/7, mean 6.33 against 7.0.
- **Zombie 43 in run 1, over 42:** cleared on the marker rule. None of the three bodies the change touched in run 1 died by
  a zombie.
- **Other 2 in run 2, over 1:** a husk, a suffocation and a warden's shriek. Only the husk death was a marked body's
  (factions-e40a16seeds-b7b4bec-31102026-kindred-22521); its last di1h line came 803 ticks (40 s) before, so it clears.

**Confirmed: e40a15-dbf4e5c-8675309-kindred-37265** (branch failed 2 of 3, main passed 3 of 3; baseline pass). Its body
has no di1h line in any run, so the change did not act in it, and the one-sided Fisher p is 0.2. But main did not fail
it alone in this gate. In the earlier gate's confirms (50929698096) main failed it alone 2 of 3 and the branch passed
3 of 3. **Cleared (the lead's ruling, 2026-12-22): the rule's first part is met by history.**
- 50929698096: main failed it alone 2 of 3; the branch passed 3 of 3.
- This gate, 50949479417: main passed 3 of 3; the branch failed 2 of 3.
- 50950878074 (F-25c6k3j's gate, at 536e9c5a; read from its verdict): main passed 0 of 3, so failed alone 3 of 3.

With p = 0.2 and 0 di1h lines in its body, it clears.

**Where the change acted (per pit):**

| Run | Scene (baseline) | Pit (tick) | Then | Ticks |
| --- | --- | --- | --- | --- |
| 1 | factions-110-d5057a4-110-sol-115671 (intermittent) | 93473 | given up: out of its column, 2 off | 10 |
| 1 | factions-e40a16seeds-b7b4bec-20261030-echo-41484 (intermittent) | 97315 | given up: out of its column | 10 |
| 2 | factions-e40a16seeds-b7b4bec-31102026-kindred-22521 (intermittent) | 24250 | given up: out of its column | 5 |
| 2 | factions-110-d5057a4-110-sol-115671 | 95128 | given up: out of its column | 10 |
| 2 | e40a22-d2389c9-707-kindred-136143 (intermittent) | 141065 | given up: out of its column | 40 |
| 2 | e40a22-d2389c9-707-kindred-136143 | 142005 | given up: its dig refused, the line to the block underfoot meeting a snow layer in its own cell | 37 |
| 3 | factions-110-d5057a4-110-sol-115671 | 89629 | given up: its dig refused, the line meeting a fern in its own cell | 0 |
| 3 | e40a22-d2389c9-707-kindred-136143 | 135530 | given up: out of its column | 10 |

**"No pit, as before," 4 times:** a spider at 5.3, a zombie at 4.6, a spider at 10.3, a skeleton at 7.3.

**Totals:** 8 pits begun, 0 capped, 0 died in a pit, 8 given up (6 out of its column after 5 to 40 ticks, 2 on a refused
dig). Hole-up ticks 122 in all. There was no night shelter after any pit. No scene died in a pit, and no flagged scene is
one where the change acted.

**Reading:** the death bar passes, cleared on the marker rule; the one confirmed scene is the lead's to rule on. Live, the
pit now does almost nothing: it gives itself up at once. Two causes are seen here, and the staged fixture tests
neither:
- **Begun while still moving:** it leaves its own column within 5 to 40 ticks. The fixture's player stands still, at
  its cell's middle.
- **Ground cover in its own cell (fern, snow layer):** this blocks the sight line to the block under it, so the dig is
  refused at once. The fixture's grass has no cover.

## p11, seed 707: Echo's deaths #5 and #7 (the lead's question)

From `claude/corpus-data-p11-1222` at `1962e70a` (`p11/p11-707-deaths.txt`, and the console
`p11/p11-f40904f-707-console.txt.gz`). Neither is a fresh waking: #5 came about 98,500 ticks after Echo's previous
respawn, and #7 about 126,000.
- **#5 (tick 159561): no.** It carried dirt, so the "no block" condition fails, and a zombie was in reach.
- **#7 (tick 285529): no.** This is the di1h pattern: at night under the sky, unarmed, armour 0, "Dig in for the night"
  cut every second or two by a back-off from a zombie. But the zombie was on it the whole minute, so a hostile was seen
  within 12.6 and the pit is not begun. It does what main does.

Both are fights at low health or unarmed: MODES's.

## At the PR's head (`101f0d3f`: `e1b2532e` with main merged in)

**Co-measures again, one run:** the same 12 classes and the di1h fixture, all 27 required tests pass. Its only di1h lines
are the fixture's own (begun, capped 96 ticks after, ended). It does not act in any of the 12 classes.

## Summary as landed

- **Fixture:** main 10 of 10 fail; the branch at `56d6f017` 19 of 20. The open edge is a zombie in the pit's top before
  the cap.
- **Co-measures:** pass.
- **Gate 50949479417:** death bar passes, 1 confirmed cleared on the rule.
- **Live (that gate):** 8 pits begun, 0 capped, 0 died in a pit, 8 given up (6 out of its column while still moving, 2 on
  a refused dig, ground cover in its own cell).

It is safe, but the live gain is not shown. Both live causes went to F-25c4di1i, closed not shipped: each fix lengthens the time to the cap past what R = 12.6 allows. A different bound or shelter goes to the e40c11 death classification.

**Hole-up and night-shelter time (the lead's measure; F-25c4di1h1's):**
- the ×20 at `56d6f017`: hole-up 215 to 297 ticks a pit, night shelter after it 3,693 to 3,775 (to the fixture's end,
  the night held);
- the gate: hole-up 122 ticks in all, no night shelter.

## The open edge on CI, and the lead's one bounded try (2026-12-22)

**On #750's CI** (run 50968770228 at `ec1ab212`), gametests (4) failed this PR's own test: "died in its pit … not capped,
after 278 ticks". A zombie was in the pit's top before the cap went on. This is the open edge seen locally about 1 in 20
(the counted ×20 at `56d6f017`, run 19). It was not re-run, as landing would put a test failing about 1 in 20 on main.
The lead ruled one bounded try, measured first, with the bar WakeInTheOpen ×40 with 0 failures, plus the co-measures
and one gate. If it fell short, F-25c4di1h would close as not shipped.

**Measured first:** `NativePitReachGameTests` (new, STAGED; a 1×1 pit three deep in stone, a player at its floor with no
goal, night, difficulty normal), ×3, the same each time. In Minecraft 1.21.1, `MobEntity.isInAttackRange` is
`getAttackBox().intersects(target.getHitbox())`, and `getAttackBox` is the mob's box `.expand(ATTACK_RANGE, 0,
ATTACK_RANGE)`, widened sideways only (read from the mapped jar).

| Case | Struck in 200 ticks | Where the zombie was |
| --- | --- | --- |
| A zombie held in the pit's top cell (the cap's), its target the player three down | 0 | Feet at −46.00, above the player's hitbox top at −46.20 |
| A zombie set on the rim beside the open pit, let fall in | 7 (health 20 → 2.3) | Fell to the pit's floor (feet −48.00, the player's own), overlapping the player |

So holding at the bottom is no shelter, and the pit has to be capped before a zombie gets in.

**The change (`c7ea0c96`): capped at the first depth it can be.** Two down, the player's hitbox top is already below the
cell over its head. With a face to set the cap against there (a pit begun a step down its night's stair has one), it caps
at two down rather than dig a third: 64 to 68 ticks after beginning, against about 95. Three down is kept for a pit with
nothing to set the cap against at two.

### WakeInTheOpen ×40 at `c7ea0c96`: 40 of 40, 0 failures (the bar)

Per pit: 40 begun, 40 capped (64 to 68 ticks), 40 ended "no hostile seen within 16 for 200 ticks" (216 to 222 ticks).
None given up, none died in a pit, no "no pit, as before" lines, 0 spells.

### Co-measures at `c7ea0c96` (one run)

The 12 classes, `NativeWakeInTheOpenGameTests` and `NativePitReachGameTests`: all 29 required tests pass. The only
F-25c4di1h lines are WakeInTheOpen's own (begun, capped, ended).

**#750's CI at `c7ea0c96`:** green on all 8 checks. Main ×10 (10 of 10 fail) stands, as main and the fixture are unchanged.

## Corpus gate on `c7ea0c96` (run 50988582684; baseline `33e90117`)

The gate's own verdict is "fails": 8 flagged, 1 confirmed.

**Death bar, actual counts (runs 1, 2, 3):**
- Within cap: zombie 35/35/34, skeleton 21/15/17, creeper 5/3/2, other 0, warden 1, witch 1, fall 0/1/0. Lava 7/7/7,
  mean 7.0, against 7.0.
- **Drowned 11 in run 2 (cap 10):** cleared on the marker rule. No marked body died by drowning.
- **Spider 5 in run 1 (over 4, the by-step check):** not cleared by the rule's letter. One spider death is a marked body's
  within 10 s: factions-e40a16seeds-b7b4bec-31102026-kindred-22521 (baseline intermittent; failed 3 of 3 here) was killed
  by a spider at tick 23737, 199 ticks after "gives up its pit … out of its column, after 9 ticks" (tick 23538). That pit
  was given up 9 ticks after it began, and what it did after was main's.

**The lead's ruling:** 199 ticks is inside the 10 s window, and beginning a pit is acting. So it gets a targeted run, as the
rule provides for an over-cap kind with an acting marker.

**Bar, committed before any run:** factions-e40a16seeds-b7b4bec-31102026-kindred-22521 ×10 a side, the scene alone in a run of
its own (`KINDRED_CORPUS_ONLY`, the world emptied each time, as the gate's confirms run it), alternating branch and main.
The branch is #750's merged head (`ce6a19bb`'s code); main is `a0b247e4`. It clears if both hold:
- the branch's spider deaths are not worse than main's at one-sided Fisher p < 0.10;
- the branch's scene failures are not worse than main's at one-sided Fisher p < 0.10.

Each spider death is logged with the body's last F-25c4di1h line before it and the tick gap. If it misses the bar, it is a
real regression, and the cost of the 9-tick pit start is looked at.

**Confirmed: factions-e40a16seeds-b7b4bec-404-kindred-143470** (baseline pass; branch failed 3 of 3, main passed 3 of 3;
p = 0.05).
- Its body (R67b967c) has no F-25c4di1h line in any run or confirm, and all its deaths are by day: shot by a skeleton
  while backing off, at the Wood stage.
- Every F-25c4di1h path needs night. By day `holeUp` returns what it did before.
- The rule's first part is met by history: main failed it alone 2 of 3 in 50949479417's confirms.
- Its second part is not, here.
- A likelier cause than this change is the branch's base. The gate's "main" confirms run today's main, and this branch
  last merged main at `101f0d3f`. F-25c4di1k's gate, on a newer main, did not flag this scene. That is a note, not the
  clearance.

**Cleared on unreachability (the lead's ruling, 2026-12-22):** F-25c4di1h cannot act in it. Line numbers are at the
merged head `ce6a19bb`, `PortalRunCampaign.java`:
- **Every way into the pit is gated on night.** `pitTop` is set only in `pitInTheOpen` (12012) after `pitWanted` (12160),
  whose first line (12163) returns false unless it is the Overworld at night (`night(world)`). Setting it always logs the
  "holes up in its own column" line. `pitEnded` is set only from `pitTop` (12029).
- **By day, with `pitTop` and `pitEnded` null, `holeUp` does what main does.**
  - Main's lines: not underground, `holedUpSince = -1` and return empty.
  - The branch (11902 to 11907): not underground, `holedUpSince = -1`, then `pitInTheOpen` returns empty at once on its
    day check (12016). Its only other effects there are `pitTop = null` and `shelterLeft`, a no-op with `pitEnded` null.
    Then it returns that empty.
  - Underground, the new branch is skipped and `inEndedPit` (12217) returns false with `pitEnded` null.
- **The other two hooks act only on a pit:** the refused-dig give-up in `taskFinished` (934) needs `pitTop` set, and
  `died` (1312) logs only with `pitTop` set. Its `pitEnded = null` is a no-op when it is already null.
- **No F-25c4di1h line from its body (R67b967c)** in any of the 6: runs 1, 2 and 3 (their di1h lines are R627ef30's,
  Rfed9039's, R884c3ab's and R65fc281's only), and branch confirms 1, 2 and 3 (no di1h line at all). So its `pitTop` and
  `pitEnded` stayed null throughout, and every changed path returned main's result.
- **All its deaths are by day,** shot by a skeleton while backing off at the Wood stage.

Main ×10 and the ×40 are unaffected by the merge of main (`ce6a19bb`): the -U0 Java patch-id against the base is
`de94ef3a` before and after.

**Where the change acted (per pit):**

| Run | Scene (baseline) | What | Ticks |
| --- | --- | --- | --- |
| 1 | factions-e40a16seeds-b7b4bec-31102026-kindred-22521 (intermittent) | "no pit, as before" (spider at 12.0); then begun, given up out of its column | 9 |
| 1 | e40a22-d2389c9-707-kindred-136143 (intermittent) | "no pit, as before" (zombie at 4.9); then begun, given up out of its column | 10 |
| 2 | factions-e40a16seeds-b7b4bec-31102026-kindred-22521 | "no pit, as before" twice (spider at 3.1, husk at 8.0) | - |
| 2 | factions-110-d5057a4-110-sol-21363 (passes 3 of 3) | begun, **capped** (71 ticks), ended "no hostile seen"; scene passed | hole-up 203 |
| 3 | factions-110-d5057a4-110-sol-115671 (intermittent) | begun, given up out of its column | 10 |
| 3 | e40a22-d2389c9-707-kindred-136143 | begun, given up out of its column | 10 |
| 3 | e40a22-d2389c9-707-kindred-136143 | begun, given up: its dig refused for sight | - |

**Totals:** 6 pits begun, 1 capped, 5 given up (4 out of its column after 9 to 10 ticks, 1 on a refused dig), 0 died in a
pit; 4 "no pit, as before" lines.

**Live, the pit still mostly gives itself up:** it begins while moving and leaves its column within 10 ticks, the cause
F-25c4di1i took and closed, not shipped. The one capped pit's scene passed.

### The targeted spider run (factions-e40a16seeds-b7b4bec-31102026-kindred-22521, ×10 a side): **the bar is missed**

The scene was run alone on an emptied world each time, alternating #750's merged head (`ce6a19bb`'s code) and main
`a0b247e4`. The kind is the scene's player's first death in the run.

| Side | Spider | Husk | Lived | Scene failures |
| --- | --- | --- | --- | --- |
| Branch | 7 | 1 | 2 | 8 of 10 |
| Main | 3 | 5 | 2 | 8 of 10 |

- **Spider deaths:** branch 7 against main 3, one-sided Fisher p = 0.089, under 0.10. **This half of the bar fails.**
- **Scene failures:** 8 against 8, p = 0.71. This half holds.
- **Each branch spider death against the body's last F-25c4di1h line:**
  - Runs 1, 3 and 4: no di1h line, so the change did not act.
  - Run 2: 443 ticks after "no pit, as before (spider at 6.2)".
  - Run 8: 461 ticks after "gives up its pit … out of its column".
  - Run 9: 78 ticks after "no pit, as before (spider at 5.1)".
  - Run 10: 259 ticks after "gives up its pit … out of its column".
- The change acted in 6 of the branch's 10 runs (2, 5, 6, 8, 9, 10): 4 spider deaths, 1 husk death, 1 lived. In the 4 runs
  where it did not act: 3 spider deaths, 1 lived.

**As the lead's rule says, this is a real regression, and what the pit's start costs is looked at.** A likely cost: R =
12.6 was derived from a zombie's walk (0.23 × 0.23 a tick against friction, about 0.1165 blocks a tick). A spider's
movement attribute is 0.3, so by the same arithmetic it makes about 0.3 × 0.3 / 0.454 ≈ 0.198 blocks a tick, about 19
blocks in the dig's 96 ticks, and it climbs the pit's walls. So the bound does not cover a spider, and a pit begun or
given up with one near costs the player the ticks in which it would otherwise fight or back off. This is a reading, not
yet measured. No change is made without the lead's ruling.

## The bounded fix for the spider regression (the lead's ruling, 2026-12-22): R from each seen hostile's own speed

**The change (stated before any run):** R is derived for each hostile the player sees, from that mob's own movement-speed
attribute (visible, not hidden knowledge) and its own width, instead of the zombie constant 12.6. The dig's 96 ticks,
the friction and the margin are kept, and nothing else is widened:

    v = a × a / (1 − 0.546)        (a: its movement-speed attribute)
    reach = its half width + (√2.04 − 0.6) + 0.3
    R = 96 × v + reach

For a zombie (a 0.23, width 0.6) this gives 12.6 as before. A spider (0.3, 1.4) gives about 20.9, and a baby zombie (0.345,
0.3) about 26.4. Skeletons (0.25) and anything else fall out of the same rule.

**No climber rule, and why:** a spider is 1.4 wide and cannot enter a 1×1 pit. Its attack box (0.9 high, widened sideways
only) cannot reach a player two down from the rim, so its wall-climbing gives it no way at the pit. What it costs is the
open ground before the pit, and a speed-based R covers that. A cave spider (0.7 wide) can enter like a zombie, and its
speed (0.3) gives it a spider's R.

**The criteria, committed before any run:**
- **A unit test of R** (`PitClearTest`, a pure class): a zombie, a spider and a baby zombie. A spider at 15 gives "no pit"
  on the fix; on main's R (12.6) it gives a pit.
- **WakeInTheOpen ×40,** fresh on the new head, with 0 failures.
- **The co-measures:** the same 12 classes, PitReach and WakeInTheOpen, one run; all required tests pass.
- **factions-e40a16seeds-b7b4bec-31102026-kindred-22521 ×10 a side,** fresh on the new head, alternating with main, with the
  same bar as before: spider deaths not worse at one-sided Fisher p < 0.10, and scene failures not worse at p < 0.10.
- **One new gate** on the new head, the death bar step by step.

If it fails again, F-25c4di1h closes as not shipped, with its evidence kept.

### Results at `ed60b896` (the fix; criteria unchanged from `41030f33`)

The change: a new pure class `PitClear` (`radius(speed, width)`), and `pitWanted` holds each seen hostile to its own R
(`pitClearOf`: its movement-speed attribute and width; a 32-block search box only). The zombie constant `PIT_CLEAR` is gone.
The "no pit, as before" line now names the mob's own R.

- **`PitClearTest`:** 3 of 3 pass. A zombie 12.6, a spider 20.9, a baby zombie 26.4. A spider at 15 gives no pit on the
  fix, and a pit on main's 12.6.
- **WakeInTheOpen ×40 (STAGED), fresh:** 40 of 40 pass. It capped every time, 62 to 68 ticks after it began. No "no pit"
  line: the fixture's zombies at 14.0 are beyond a zombie's R, as before.
- **The co-measures (one run):** the 12 classes, PitReach and WakeInTheOpen: all 29 required tests pass. The only F-25c4di1h
  lines are WakeInTheOpen's own (begun, capped, ended).
- **factions-e40a16seeds-b7b4bec-31102026-kindred-22521 ×10 a side,** alternating with main `a0b247e4`, actual counts
  (`tools/corpus/death_count.py`):

  | | Spider deaths | Other deaths | Scene failures |
  |---|---|---|---|
  | Branch `ed60b896` | 4 (runs 1, 2, 5, 9) | 2 (runs 4, 6) | 6 of 10 |
  | Main `a0b247e4` | 6 (runs 1, 2, 3, 6, 8, 9) | 3 (runs 5, 7, 10) | 9 of 10 |

  One-sided Fisher, branch worse: spider deaths p = 0.91, scene failures p = 0.98. Not worse, so the bar is met. The
  change acted in 1 of the branch's 10 runs (run 7: one "no pit, as before" line, a husk at 5.4; that run lived). It began
  no pit in any of them. Before the fix (the run above) it began or gave up pits in 6 of 10.
- **The gate:** run 51005438609 on `ed60b896` (baseline `33e90117`). Its own verdict is "fails": 11 flagged, 1 confirmed.

### Corpus gate on `ed60b896` (run 51005438609)

**Death bar, actual counts (runs 1, 2, 3):**

| Kind | Cap | Run 1 | Run 2 | Run 3 |
|---|---|---|---|---|
| zombie | 42 | 34 | 34 | 35 |
| skeleton | 22 | 20 | **23** | **25** |
| drowned | 10 | 10 | 10 | 10 |
| spider | 8 | 2 | 2 | 3 |
| creeper | 5 | **8** | 2 | 3 |
| fall | 2 | 1 | 2 | 0 |
| warden / witch / slime / other | 1 each | 1 / 1 / 0 / 0 | 1 / 1 / 0 / 0 | 1 / 1 / 0 / 0 |

Lava 6, 6, 7 (mean 6.3 against 7.0). Zombie ≤ 41 and spider ≤ 4 in every run, so no by-step check for them.

**Where the change acted:** F-25c4di1h lines in 3 bodies (8 pits begun, 8 given up, 0 capped, 0 deaths in a pit; 2 "no
pit" lines). The over-cap deaths, step by step:
- **Skeleton, runs 2 and 3:** one skeleton death came from a body with a marker. R65fc281_1 (factions-110-d5057a4-110-sol-115671)
  run 3 was shot at tick 93619, 368 ticks after its last marker (93251, "gives up its pit … out of its column"). Outside
  200 ticks, so it clears. No other skeleton death came from a marked body. Both runs clear.
- **Creeper, run 1:** 8 deaths. 7 came from bodies with no F-25c4di1h line, and they clear. **One does not clear:**
  R65fc281_1 (the same 110 sol scene) was blown up at tick 92442. That was **98 ticks** after it gave up its pit at tick
  92344: "its dig refused (Would remove the block the player stands on), after 2 ticks". It was starving (hunger 0),
  bare-handed, and fighting the creeper when it died. Its scene records "doomed to fall by Phantom". The scene failed
  in runs 1 and 3 and passed in run 2, so it was not flagged. A dig refused for "the block the player stands on" is
  seen in no earlier gate log of this change (0 in the 3 runs and 48 confirm logs of gate 50988582684).

**Scenes:** 1 confirmed, factions-e40a16seeds-b7b4bec-404-kindred-143470. The branch failed runs 1 and 2 and passed run 3,
then failed 3 of 3 confirms. Main failed 1 of 3 confirms alone. One-sided Fisher (branch 5 of 6 against main 1 of 3) p =
0.23. Its body R67b967c_1 has no F-25c4di1h line in the 3 runs or the 6 confirms. It is shot by a skeleton each time,
as at `c7ea0c96`. **It clears on the scene rule:** main failed it alone, p ≥ 0.10, and no changed line acted in its body.
The 10 others were cleared by the gate itself.

**Reading:** the death bar does not pass as is. One over-cap death (creeper, run 1) had a marker from its body 98 ticks
before it. This goes to the lead. The proposal is the same check as for the spider: the scene alone, ×10 a side, against
main.

### Why its dig was refused: the replay's gap under the scene, not a plan of the player's floor (the lead's question)

The lead asked whether the plan can include the cell under the player's feet (a defect), or whether the player moved onto the
cell after the plan was made. **Neither, as asked.** Digging down by hand in its own column always breaks the cell it
stands on: that is how a pit goes down. The task asks for it with the `underfoot` leave (`PortalRunCampaign`, the pit's
`native_break` with `"underfoot", "true"`). The break action's guard (`RoamingEdits.breakDenial`) allows that only when
the cell below it is a landing: a full solid top, with no lava beside it. Otherwise it refuses with "Would remove the block
the player stands on". Its plan is by sight (the lead's ruling): `pitWanted` checks only the block it stands on, and the
cells under that are checked as each is laid open. The landing it cannot see is left to the guard.

**Its lines (run 1), in order.** It did not move between the plan and the refusal:

    F-25c4di1h: R65fc281_1 woken with nothing in the open, a mob coming: holes up in its own column at 929486, -58, 3631517 (tick 92342)
    R65fc281_1 goal at 929486 -58 3631517: Wood: outmatched - Hole up: dig down at 929486, -59, 3631517
    R65fc281_1 native_break refused: Would remove the block the player stands on [Hole up: dig down at 929486, -59, 3631517]
    F-25c4di1h: R65fc281_1 gives up its pit at 929486, -58, 3631517: its dig refused (Would remove the block the player stands on), after 2 ticks (tick 92344)
    R65fc281_1 died at 929486, -58, 3631517: R65fc281_1 was blown up by Creeper (tick 92442, …)

**What was under it.** The scene's test position, its structure block, is at (929454, −60, 3631517). The structure's corner
is one above, at y −59 (ReplayGameTests: "the structure's corner is (0, 1, 0)"). The player was made at (929470.5, −51,
3631533.5), which is "at" (16.3, 8, 16.3), so the corner is (929454, −59, 3631517). The pit's cell (929486, −59, 3631517)
is the structure's own corner cell (32, 0, 0), grass_block in `factions-110-d5057a4-110-sol-115671.snbt.gz`. Run 1's
saved world (artifact corpus-world-1, region r.1815.7092, read block by block) holds, under the scene:

| Cell | Block |
|---|---|
| (929486, −58, 3631517), its feet | air |
| (929486, −59, 3631517), the cell dug | grass_block |
| (929486, −60, 3631517), the landing | **air** |
| (929486, −61, 3631517) | stone |
| (929460, −60, 3631530), (929440, −60, 3631510), (929470, −60, 3631540), (929487, −60, 3631517), (929486, −60, 3631516) | air |
| (929454, −60, 3631517) | structure_block |

Every scene in the replay sits on a one-block gap of air at y −60, under its lowest captured layer. The recorded world
below that layer was not captured. A pit begun on the lowest layer is therefore refused by the guard at its first dig, in
any replay, whatever the world held. The guard did its job: the pit was given up after 2 ticks, and from then it did as
main does. **No change is made.** Leaving the floor cell out of the plan would mean no pit at all, and checking the landing
before it is laid open would be hidden-world knowledge. So the targeted check runs on `4e50356b`.

### The targeted check on factions-110-d5057a4-110-sol-115671 (the lead's ruling, 2026-12-22; committed before any run)

- **The scene alone, ×10 a side,** fresh, alternating the branch at `4e50356b` with main at `e15023a3` (the main that
  `4e50356b` merges). Counts from `tools/corpus/death_count.py`.
- **Bar:**
  - creeper deaths not worse, one-sided Fisher p < 0.10;
  - scene failures not worse, one-sided Fisher p < 0.10.
- **Also recorded:** where the change acted in each branch run (its lines and their ticks), and every death within 200 ticks
  of a marker.
- **On a pass,** the run 1 creeper death is read as cleared by measurement, and the row goes back to the lead for its close.
  **On a fail,** F-25c4di1h goes back to the lead.

**Results** (branch `4e50356b`, main `e15023a3`, alternating; actual counts):

| | Creeper | Zombie | Skeleton | Lived | Scene failures |
|---|---|---|---|---|---|
| Branch | 1 (run 10) | 6 (runs 1, 3, 4, 6, 7, 8) | 0 | 3 (runs 2, 5, 9) | 7 of 10 |
| Main | 0 | 7 | 3 (runs 3, 4, 9) | 0 | 10 of 10 |

One-sided Fisher, branch worse: creeper deaths p = 0.50, scene failures p = 1.0. **Not worse on either, so the bar is met.**

**Where the change acted** (branch runs):
- Every run has "no pit, as before" lines (a zombie at 3.2 to 12.5, a skeleton at 4.7 to 10.7 against its 14.6).
- Pits were begun in 7 of 10 runs (1, 2, 3, 5, 8, 9, 10). All 7 were given up, 0 were capped, and 0 deaths came in a pit:
  - 5 were given up out of its column, after 4 to 124 ticks;
  - 2 were given up at once, on the first dig refused "out of sight": the line meets a fern. That is F-25c4di1i's live cause, closed not shipped.
- No dig was refused for "the block the player stands on". This run has no gap under the scene's layer in its way.

**Deaths within 200 ticks of a marker:** three zombie deaths:
- run 1: 153 ticks after a give-up;
- run 3: 86 ticks after;
- run 8: 152 ticks after.

All three are zombie deaths, and zombie is under its cap in the gate (34, 34, 35 against 42). Run 10's creeper death came 310 ticks after its marker. The run 1 gate's creeper death is not reproduced in this scene alone: main 0, branch 1, and that one outside the window. Read as cleared by measurement. **The row goes back to the lead for its close.**

## Closed 2026-12-22 (the lead's ruling)

The bar is met: creeper deaths 1 against 0 (p 0.50), scene failures 7 of 10 against 10 of 10 (p 1.0), no pit deaths and
no "stands on" refusals. Every marker-window death was a zombie, under its cap. The one creeper death came 310 ticks after
its marker. The record: gate 51005438609 on `ed60b896`; the targeted check's criteria at `4e346657` and its results at
`64173bf6`; the replay's air gap above, which the lead ruled goes into a row of its own (filed separately, next on this queue).

**On #750's CI at `4e346657`:** `gametests (2)` failed on
`NativeObsidianSiteSeenGameTests.aPoolWhoseDropItSawLostIsSetAsideAndItsObsidianMadeElsewhere`. That is F-22c153's test,
an open intermittent. The shard has 0 F-25c4di1h lines. The head was superseded before a re-run.
