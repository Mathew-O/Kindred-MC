# F-25c4ia: a retreat refused every tick from a carpet's edge (one test for the retreat's cell)

Date: 2026-12-28
Agent / branch: Claude (FACTIONS A), `claude/f25c4ia-carpet-retreat-1228`, at the lead's word; found by the lead in e40c20 (run 52268017819)
Base: main `a7ef2cc3d`
Status: in progress. Criteria and fixtures committed first; the base to count next; no code yet.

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

**`retreatRefusal`'s other caller:** PlayerRuntime's `hotFloorHeld`, on magma with none of the eight cells free. With a side refused for its height there, it is held one side sooner, and walks off by F-25c6n15's way to the nearest cool floor. It is told on this page once read.

**Mark, first ten full games:** hazard spells of over 600 ticks: 0 = done; any = read (1 in sixty games until now).
