# F-25c4ee: unarmed and held to fight, it keeps away first

Claude (MODES on MOVEMENT), `claude/movement-1222-unarmed-held`, at the lead's word; built on main `94524236` (train 55). Pure tests and native fixtures; no live playthrough. Part (a) of F-25c4ee only: unarmed, out of reach. Part (b) is [F-25c4ee1](../feature-spec.md).

## The cause read (e40c12 pair 1)

RUNNER 2's consoles (`claude/corpus-data-e40c12-consoles-1222`, seeds 101 and 202), read against `PortalRunCampaign` at main `5395c9f0`: 12 fights begun at 6 health or less, 7 deaths. A1's gainless hold (`backOffGainlessUntil`, F-25c4dh / F-25c4dh7) gave 8 of them (#3 to #8, #10, #12) and 4 of the deaths.

While held, `defend()` skips its low-health block. That block tries a way off, then cover from the nearest hunter, then a pinched hold, and with no mob in reach it returns nothing rather than fight. The unarmed keep-away after it has one way for a mob on foot, the back-off. When that way had just failed, the player fought with whatever it held.

Three of the 12 were unarmed (gravel, after a respawn): #7, #8 and #12. Only #8 had no mob in reach at the decision. #7 and #12 were in reach; (a) leaves them as they are.

#8 (seed 202, 11:32:29, Kindred):
- 131 s after a respawn; armour 0; gravel in hand and no weapon anywhere; health 1.0; food 16, saturation 0.
- Mobs within 8: a skeleton and a spider; light 12 at Y 62.
- "Back off from spider" BLOCKED: "No walkable route toward -108, 62, 108".
- "F-25c4dh7: Kindred held to fight at 1.0 health, the mob 5.5 off", then "Fight spider".
- Shot by the skeleton a second later ("under cover"). Its passage hole-up and its cover from the skeleton had worked 8 to 15 s before.

Ways out, against e40c12's 8 A1 cases and e40a22's 5 A1 deaths: no way out held against a zombie in reach at 6 health or less in 13 cases. That share is (b), filed as F-25c4ee1, not built here.

## Criteria (committed before any counted run)

**The change, (a):** while A1's hold is on, a player with no weapon in hand and no mob on foot in reach first takes the ways it has under six health today: a back-off, cover from the nearest hunter, a pinched hold and the passage hole-up. Each step is given at most once per hold. It fights only when every way is spent. With a weapon in hand, or a mob in reach, the hold is as before at every health.

**Bug fixture:** `NativeUnarmedHeldGameTests.unarmedAndHeldWithTheSpiderNotYetOnItItKeepsAwayRatherThanFightWithGravel`. It is STAGED, with #8's recorded values:
- **Ground:** a stone room under a roof, at night (time 14000), with a passage one wide and two high into its west wall.
- **Player:** health 1.0, food 16, saturation 0, armour 0, gravel ×16 in hand and nothing else.
- **Spider:** at (+4.0, 0, +3.8), 5.5 off. That is out of reach (3.0) and inside A1's box of 4.
- **Skeleton:** at (-5.0, 0, +4.0), 6.4 off, behind a stone wall, out of the player's sight.
- **Both mobs:** AI off, held at their places, each set on the player with `setTarget`.
- **Goal:** the portal's.
- **Fixture-only hooks:**
  - the hold (`backOffGainlessForTest`, as a back-off that ended gainless sets it);
  - the failed back-off (`backOffFailedForTest`, new, as a blocked "Back off" walk sets it in `taskFinished`).

**Verdicts:**
- **FAIL:** its first goal step after the hold is a fight while the spider is out of reach.
- **PASS:** a keep-away step comes first (Take cover, Back off, Hole up, Run from).
- **STAGING ERROR:** it dies first, the spider is in reach first, or no step comes within 60 ticks.

**Bar:**
- Main fails at least 7 of 10.
- The branch passes at least 19 of 20.

**Guard:** `NativeBackOffFlipGameTests` (A1's own fixture, e40a22). Main passes at least 9 of 10, and the branch at least 19 of 20. If main dips under 9 on `brokenOffAtTwoHealth…` alone, it goes to the lead before any branch run.

**Armed path:** a pure test shows the new rule never applies with a weapon in hand or with a mob in reach, at any health.

**Gate:** one corpus gate on the PR head; death bar as for every MOVEMENT change.

**Live check:** to be reported in e40c13. It counts unarmed fights begun at 6 health or less, against e40c12's 3.

## The F-25c6k7 overlap

#7, #8 and #12 were unarmed after a respawn. F-25c6k7 (CENSUS 2's kit work) gates only the Nether crossing, so the overworld unarmed window after a respawn stays (a)'s.

## Staging check (main `94524236`, before the criteria)

- **First form** (the skeleton in sight, no failed back-off): passed on main ("Take cover from skeleton" first). `defend`'s shooter cover comes before the hold is read, and the unarmed back-off was free.
- **As above:** fails on main. Its log reads "F-25c4dh7: Gravelhand held to fight at 1.0 health, the mob 5.5 off", then "Fight spider", as in #8.

## Restaged (before any counted run)

Main ×10 at e04dedb6 on GitHub runners (throwaway run 51073412413, both classes per run) passed 10 of 10, each "Back off from skeleton" or "Back off from spider" first. That is a staging defect, not a result, and it is not counted:
- The hooks set the hold and the failed back-off from the campaign's last turn. Before its first turn that is 0. On a server thousands of ticks in (another class's tests first), both had expired by the next decision.
- The mobs were placed before the goal's first turn, so that turn backed off from them under neither. The back-off then ran on into a sprint-jump, and cover cannot be placed from the air.

Run alone locally, the fixture had held by luck of small tick numbers.

Restaged with no other change to the criteria:
- The goal starts with no mob about (night, its first step a wait).
- Once its turn is current to the server's tick and it is on its feet, the fixture sets the two hooks, places the mobs where they were, and interrupts the wait. The first goal step decided after that is judged.

With `NativeBackOffFlipGameTests` run first in the same server, main fails ("Fight spider", the spider 5.5 off) and the branch passes ("Take cover from spider"), 1 of 1 each.

## The change

- `UnarmedHold` (new; pure): `applies(held, armed, mobInReach)`, and each step's label given at most once per hold.
- `PortalRunCampaign`:
  - The goal's hole-up is allowed under the hold when unarmed with nothing in reach, each step once.
  - In `defend`, while held, unarmed and with nothing in reach, it tries in order: cover from a shooter, a back-off, cover from the nearest hunter whose line a block can still close (`coverFromAnyHunter`), a pinched hold. Each step is given once per hold, with an "F-25c4ee: … first" line. With all spent it fights ("F-25c4ee: … every way spent, it fights", once per hold), and the unarmed keep-away is not asked twice.
  - Armed, or with a mob in reach, both paths are as before (`UnarmedHoldTest`).
- **Cover from any hunter:** in a restaged run with the player displaced a cell, the nearest hunter was the skeleton behind its wall, its line already closed, so cover from the nearest gave nothing and the spider was never covered from (one local run, branch). The unarmed-held path now covers from the nearest hunter whose line is open. `coverFromHunters` is unchanged elsewhere.

## Runs

GitHub runners, throwaway run 51081312121 (branch `claude/movement-1222-unarmedheld-reps`, never merged). Both classes ran in one server per run, `NativeBackOffFlipGameTests` first:
- **Main side:** `0f7c6362` (main `94524236`, the criteria and the restaged fixture, no change).
- **Branch:** `73379505`.

| | Main ×10 | Branch ×20 |
|---|---|---|
| `NativeUnarmedHeldGameTests` | fails 10 of 10, first step "Fight spider" at 5.5 off | passes 20 of 20, first step "Take cover from spider" |
| `NativeBackOffFlipGameTests` (guard, 11 tests) | passes 10 of 10, every test | passes 20 of 20, every test |

**Re-run at `99441518`** (a hold extended while it runs is the same hold; throwaway run 51085200311): the branch ×20 passes `NativeUnarmedHeldGameTests` 20 of 20 ("Take cover from spider" each time) and the guard's 11 tests 20 of 20 each. The main side is unchanged.
- **Why the fix:** "once per hold" had been keyed on the hold's end. A1 extends that end at each turn a mob is in reach after a back-off, and F-25c4dh12's refused back-off would too, so each extension gave the ways again.
- **Now:** only a hold begun after the last one ran out gives its ways again (`UnarmedHoldTest`).

Bars: main at least 7 of 10 failing, met (10); the branch at least 19 of 20, met (20); the guard on main at least 9 of 10, met (10), and on the branch at least 19 of 20, met (20). `UnarmedHoldTest` passes.

**Entry markers (log only, after the counted runs):**
- Each unarmed-held branch says it was entered (`defend`, `hole-up`), at most once a second each, whether or not it gives a step.
- Each step given names its way: cover from the shooter, back-off, cover from any hunter, pinched hold, hole-up.
- Before, the two covers read alike, a way skipped as already given said nothing, and "every way spent" was said once in a hold that can be extended past ten seconds. A gate could not read from that whether the change acted before a death.

**Reported cases (not staged, not counted):** two moments from F-25c4dh12's gate (`c470f1f7`, STRONGHOLD's read, passed on by the lead):
- 190720: "back-off withheld (unarmed)" at 4.0 health among a skeleton, a spider and two zombies; slain 1 s later.
- Rc170d84_1, run 3: held or withheld near a zombie, then shot by a skeleton.

Both are unarmed and held. The fixture does not cover "held, unarmed, a skeleton in the line of fire, a zombie 3 to 5 off": its skeleton is out of sight and its other mob is a spider 5.5 off. It is not widened for them.

## The corpus gate (run 51093071347, PR head `65ccff60`)

**The corpus showed no benefit.** The change acted in 16 scenes. In those, over all three runs, the branch died in 35 of 48 and main in 69 of 96 (72.9% against 71.9%, one-sided p = 0.53). In the 26 scene-runs where it acted, 22 died against about 17.7 expected from main's rate. Its evidence is its fixture. Merged in train 59 (#814, main `2fc0e752`).

Deaths by kind, held to the mean of the three runs (`death_count.py`, actual):

| Kind | Runs 1/2/3 | Mean | Cap |
|---|---|---|---|
| zombie | 39/34/37 | 36.7 | 42 |
| skeleton | 13/19/23 | 18.3 | 22 |
| creeper | 7/5/5 | **5.67** | 5 |
| drowned | 10/10/10 | 10 | 10 |
| lava | 6/8/6 | 6.7 | 7.0 |
| spider | 3/3/5 | 3.7 | 8 |
| fall | 3/0/1 | 1.3 | 2 |
| warden, witch | 1 each | 1 | 1 |
| other | 0/0/1 | 0.3 | 1 |

Creeper was the only kind over, and cleared by the lead: no F-25c4ee line anywhere in the scenes of its 17 deaths.

**Two extra checks,** outside the bar:
- Rcef7f04_1, run 3, shot by a skeleton: three lines within 10 s, none giving a step ("every way spent, it fights"). Main dies in 2 of 6 runs of this scene, the branch in 3 of 3: too few to call. Cleared by the lead, since no step was given.
- Rc170d84_1: slain by a zombie in all three runs; main too by a zombie in 4 of 6.

**Live check:** still to come, in e40c13, the first batch with it.

**From e40c14,** five cave deaths with a mob already on the hurt player: 404 Kindred 147829, 707 Echo 168106, 8675309 Kindred 243100, 8675309 Sol 149934 (no weapon, two zombies, 584 ticks) and 707 Sol 229341 ([F-25c4ey](F-25c4ey.md), "The nine who died climbing out"). Not read further here.
