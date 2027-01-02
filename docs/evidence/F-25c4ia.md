# F-25c4ia: a retreat refused every tick from a carpet's edge (one test for the retreat's cell)

Date: 2026-12-28
Agent / branch: Claude (FACTIONS A), `claude/f25c4ia-carpet-retreat-1228`, at the lead's word; found by the lead in e40c20 (run 52268017819)
Base: main `a7ef2cc3d`
Status: in progress. Criteria and fixtures first (`75fa05987`); the code (`83d68f7ab`); counted, every bar met; the classes played once; the gate passed; merged with train 93 (#1234). Its mark is asked again over the next ten full games (below).

## What happened

e40c20's 404 Echo stood **102 stuck minutes, from tick 47,583 to the game's end,** at 100.21, -53.94, -91.11.
- **Where it stood:** its own cell (100, -54, -92) is open over lava. It was held up by the moss carpet of the cell west of it.
- **The hazard line** (console line 25668) called south (100, -54, -91), air over moss, "free". North, west and southwest were carpet cells, "no room (moss_carpet, air above)".
- **The refusal:** the retreat south was proposed every tick and refused every tick, "Retreat needs a clear, supported, loaded non-hazardous goal". The hazard spell never ended, and its goal's work was cancelled for good.
- **The cause:** `Retreat.safeGoal` (NativePlayerSkills) puts the goal at the start's height and reads its ground 0.05 under that. On a carpet that is -53.99: the free cell's own air, not the moss under it.
- **How often:** once in sixty games by that message. F-25c4am mended the same refusal for another cause.

## Where the two tests disagree (read on main, before building; sent to the lead)

`retreatRefusal` (PlayerRuntime; `cornerRefusal` on top of it) chooses the cell. `safeGoal` refuses it.

**Where `retreatRefusal` says free and `safeGoal` says no:**
1. **The player's height is 0.05 or more over its cell's bottom:** a carpet, a snow layer, a slab's top, soul sand, farmland or path, or bobbing in water. Every target with an ordinary floor is then refused. 404's case.
2. **The target holds a partial block** (soul sand, a bottom slab): `retreatRefusal` stands the player on its top; `safeGoal`'s box at the start's height is inside it.
3. **A raised start under a low ceiling:** `safeGoal`'s box is at the start's height. A part of 1.

**Where they agree or `safeGoal` is looser** (kept refused):
- lava over soul sand;
- corners: `cornerRefusal`'s "no way past the corner" is asked at the decision only;
- a carpet in the target cell: both refuse it ("no room"). Named, and left untouched (the lead).

## The change (the lead's terms)

1. **One test.** The retreat's goal cell is judged by `retreatRefusal` itself: the same checks, in the same order and words, so it can't allow a cell `retreatRefusal` refuses. The cell's own floor counts (its bottom, or a partial block's top), whatever low thing the body stands on.
2. **A step too high.** `retreatRefusal` refuses a partial block whose top is more than 0.6 over the body's own height, "a step of … up". The retreat never jumps, so it would push against it and end "no headway" after 10 ticks, then be offered the same side again for good. The next free side is taken instead.
3. **The corner.** `cornerRefusal` is asked once, as the retreat begins, from the feet it began at. Each tick's test asks only the goal cell.
4. **The goal's height** is the goal cell's floor. It moves only the level band and the log.
5. **Its line:** "F-25c4ia: … retreat … allowed on its floor …, the old test read …, a step of … down/up", once a retreat, only where the old test would have refused.

## Criteria (set before any counted run)

| Case | Stage | Passes when | Main | With the change |
| --- | --- | --- | --- | --- |
| KEPT | Echo-51080, 404 Echo's own moment (its vitals as kept) | on the ground off the cell it was caught in within 600 ticks, never less healthy than it began | red in 14 of 20 or more | 40 of 40 |
| CARPET | STAGED: its own cell over lava, held up by a carpet in the west cell, south a plain floor | on south's floor within 600 ticks, never hurt | red in 14 of 20 or more | 40 of 40 |
| SOUL | STAGED: on magma, soul sand in north (asked first), south a plain floor | on south's floor within 600 ticks, health 18 or more | red in 14 of 20 or more; if not, told, the case goes out and the limit stays | 40 of 40 |

**Guards, 40 of 40, unchanged:**
- the hazard and retreat classes: `NativeHazardEdgeGameTests`, `NativeSupportHazardGameTests`, `NativeRetreatHeadwayGameTests`;
- F-25c4am's case in `NativeSurvivalGameTests`.

**Then:** every class that touches the retreat once, with times; one short gate; the PR without the lead.

**`retreatRefusal`'s other caller:** PlayerRuntime's `hotFloorHeld` (line 3771 on main), on magma with none of the eight cells free.
- With a side refused for its height there, it is held one side sooner. It then walks off by F-25c6n15's way to the nearest floor that doesn't burn, which jumps where it must.
- Before, that side was offered to the retreat and refused every tick, as 404's was.
- In the counts and classes below, F-25c6n15's "no cell beside it to step to" came 127 times in the guards and 42 in the classes: the magma cases built for it, every one passing (`NativeHotFloorGameTests`' seven among them).
- Whether any of those holds was for the new reason can't be read: "a step of … up" is said only in a hazard spell's line, which comes when a task is cancelled. It came 0 times in these runs. SOUL's refused north side was not said either; its plays show it by the side taken.

**Mark, first ten full games:** hazard spells of over 600 ticks: 0 = done; any = read (1 in sixty games until now).

## The counts (Actions, run on the count branch `claude/f25c4ia-count-1228`, never merged)

**Base: main with the fixture, `75fa05987`** (run 52281859305, ×20):

| Case | Main |
| --- | --- |
| KEPT | red 20 of 20: "Replay 1: undecided after 600 ticks" |
| CARPET | red 20 of 20: standing at its own cell at 70.0625, "Retreat needs a clear, supported, loaded non-hazardous goal" |
| SOUL | red 20 of 20: burned on the magma, never stepping off |

All three reach the bar of 14. SOUL is red, so it stays.

**The change, `83d68f7ab`** (run 52282213790, ×40): **KEPT, CARPET and SOUL each 40 of 40.**
- Off in 3 to 9 ticks, 4 at the median.
- CARPET and KEPT never hurt. SOUL's lowest health was 20.
- The F-25c4ia line came in all 80 CARPET and KEPT plays, "a step of 0.06 down". It never came in SOUL, where the old test would not have refused the south side.

**Guards, the same run, ×40: every case 40 of 40 (20 cases):**
- `NativeHazardEdgeGameTests` (4), `NativeSupportHazardGameTests` (4), `NativeRetreatHeadwayGameTests` (4);
- `NativeSurvivalGameTests` (8), F-25c4am's case among them ("off the middle of its cell at a lava pool's edge it steps back to the solid cell").
- The F-25c4ia line came 0 times in them.

**Every class that touches the retreat, once, with times** (run 52282404784; 32 classes, 241 cases): **241 of 241.**

| Job | Classes | Cases | Took |
| --- | --- | --- | --- |
| a | `NativePortalCampaignGameTests` | 99 | 280 s |
| b | Companion, BackOffFlip, Bridge, Rescue, Survival, DefensivePrerequisites, Combat | 56 | 163 s |
| c | HotFloor, StairOverLava, LavaProbe, NetherLavaExplore, Gaze, Attention, UnreachedFoe, Movement | 43 | 156 s |
| d | AlightGoesOn, BubbleColumn, CarpetRetreat, FireColumn, FireEdge, HazardEdge, HazardSpellLog, HeldToFight, KnockbackLava, MagmaCorner, PortalLava, RefusedWall, RetreatHeadway, SoulStand, TacticalRefresh, ToldLava | 43 | 205 s |

**Where the new line came outside the cases:** once, in `NativeTacticalRefreshGameTests` ("Netherer").
- Knocked 0.79 into the air by a piglin and a hoglin, its retreat south was allowed where the old test read air.
- The retreat completed, and the case passed.
- That is case 1 of the list (a raised start) in a fight, not on a carpet.

## The gate: passed

Run 52282290253, `83d68f7ab` against main `a7ef2cc3d`:
- three runs a side, 498 scenes, then three more a side and eight scenes alone, ten a side;
- **107.0 failing a run with the change, 111.7 on main, p 0.854;**
- no death kind and no scene alone over a threshold (the nearest p 0.17).

**Its own line came 4, 3 and 5 times by run.** Six deaths came within 200 ticks after one, all in lava. Read by hand, each is a replay of a death that went the same way, and main fails the same scenes. Failed runs on the branch and on main:

| Scene | Branch | Main |
| --- | --- | --- |
| e40c12-6927f5d-303-sol-106935 | 1 of 3 | 1 of 3 |
| e40a22-d2389c9-707-kindred-51330 | 1 of 3 | 2 of 3 |
| f29e-on-292680596-echo-63513 | 3 of 3 | 3 of 3 |
| e40a20-79a9aad-505-kindred-60851 | 3 of 3 (alone, 4 of 10) | 1 of 3 (alone, 4 of 10) |

**What the line shows there, and what it means.** Its "a step of 0.7 to 0.9 down" is a player standing in lava one deep: its height is the lava's, over the cell's floor.
- The hazard retreat out of such lava, to a dry side `retreatRefusal` calls free, was refused before for the same reason as on the carpet. Now it runs.
- In f29e Echo 63513 it first stepped the player out of the lava it began in (the retreat completed).
- Later, at 0.9 health, F-25c6n34 asked "out of it first, a step east" and the step was allowed. It died in it, as it did in the recorded game and on main.
- So the change also lets the hazard retreat leave lava one deep by a side's step. That is what `retreatRefusal` meant, and no harm shows over the three runs, but it is wider than the carpet. The lead may want it in the PR's first lines, and it is there.

## The mark on e40c21 (run 52330729566, 2026-12-28)

**One hazard spell over 600 ticks.** Script: [e21marks.py](eval/e21marks.py).

**The spell:** 707 Echo at 68, 34, -454, 8,423 ticks, on a magma field.
- All eight retreat cells read "floor magma_block", the same refusal as on main.
- A hoglin fight was begun and cut by the hazard 2,784 times ("urgent retreat required"). Beside it, "on magma … crouches, and walks off" came 401 times.
- It moved one cell, began a new spell, and died on the magma about 200 ticks later (tick 108,350; kept moments Echo-108350 and Echo-108370).

**Read:** a fight begun and cut on magma. That is F-25c6i38's (CENSUS 2), not this rule's; no carpet or soul-sand step is in it.

**So the mark is asked again over the next ten full games,** leaving out spells of that kind until F-25c6i38 is in (the lead, 2026-12-28).

## KEPT again, with the three seconds after joining waited out

2027-01-02, Simulation, at the Engineering lead's word. Written before any run of it.

**Why.** The game lets nothing hurt a player for 60 ticks after it joins. KEPT was off in 3 to 9 ticks, inside them, and judges that it was never hurt. The counts above stand as they were; this one is beside them. F-25c6n34's kept moment changed when it was asked the same way.

**How it waits.** `"dryTicks": 80` in the scene: the player stands 80 ticks in a dry cell beside it, then is put where it was kept, with its kept health, pack and effects. Only the scene's blocks get 80 ticks more to settle.

**The count, one commit, unchanged pacing, each play a server of its own:**

| Side | Plays | Bar, as above |
| --- | --- | --- |
| As main is, waited out | 40 | 40 of 40 |
| This row's change taken out (the old test at the retreat's start and each tick), waited out | 20 | red in 14 or more |

A play lost to the machine is told and played again. CARPET and SOUL aren't played.

**Counted, 2027-01-02, [run 53278499044](https://github.com/Mathew-O/Kindred-MC/actions/runs/53278499044): both bars met.** One commit, one build a side, 60 plays, none lost to the machine.

| Side | Result | Bar | |
| --- | --- | --- | --- |
| As main is, waited out | **40 of 40**, began and ended at 10.33 health in every play | 40 of 40 | met |
| This row's change taken out, waited out | **red 20 of 20**, "undecided after 600 ticks" | red in 14 or more | met |

**So KEPT never rested on the three seconds.** The scene keeps its `dryTicks`, so that the next reader needn't ask.
