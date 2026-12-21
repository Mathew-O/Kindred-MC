# F-25c4dy — A portal a teammate lit, told as a heading

Date: 2026-12-21
Agent / branch: Claude, Session B (claude/f25c4dy-told-portal-1221), at the lead's word; from the Nether-ladder comms diagnosis
Build: this branch on main `b12e04f3`
Status: complete: fixture bars met from committed heads; the corpus gate passed. The criteria were committed before any code (`c0f59f9a`, `b2e7dd3d`).

## Why

In e40c10's seed 101 (`claude/corpus-data-e40c10-consoles-1221` at `39452464`):
- Echo lit a portal at 08:04:16 at -421, -54, -31.
- Sol was about 180 blocks off, mining iron. Echo entered the Nether at 08:07:45 and died there at 08:07:57.
- Sol then mined obsidian and lit a second portal at 08:16:57 at -502, 64, -352.

A lit portal is adopted today only in `PlayerRuntime.divideTheRun`. That needs a teammate within `TEAM_RANGE` (48 blocks), in the same world, alive, whose campaign has the portal begun and lit at that tick.

## The design (approved by the lead, 2026-12-21)

- **A team note, held in the runtime only (`TeamNotes`):**
  - It holds, per world, the latest portal a teammate lit, as {place, who, tick}.
  - It is written only by the player that lit it, from its own lit portal (`PortalRunCampaign.litPortal`).
  - It covers exactly whom `tellOfLava` tells: own AI players in co-op, with a goal, none in a match.
  - It lives in memory only and is never saved, so a restart clears it.
  - It is cleared when its finder sees its portal no longer lit, or a receiver arrives and sees it unlit.
- **A receiver takes it as a heading only:**
  - Only with no portal of its own begun, and no obsidian placed in a frame of its own.
  - Only within **256 blocks horizontal** of it.
  - It walks there, and adopts the portal only when it sees it lit itself. Arriving to find it unlit, or making no headway, it sets the heading aside and builds its own as now.
  - Past 256 blocks it builds its own as now, and says so once.
- **Why 256 blocks:**
  - It is the lead's default, kept because there is no measurement yet to argue for another.
  - The e40c10 consoles run at sprint speed, and their stage lines do not separate a cast's own steps, so they give no time for a cast.
  - What is known: a walk of 256 blocks is about a minute of game time at a player's walking speed (about 4.3 blocks a second), before detours. A cast of its own needs a bucket of lava, water and the casting steps.
  - The number is to be revisited once a run measures a cast in ticks.
- **The marker,** on the told walk only, at most once a second: `{} walks to the portal {} told it of at {} (F-25c4dy)`.

## Criteria (committed before code)

Fixture `NativeToldPortalGameTests`. Staged, and named in the evidence: the ground (`FixtureGround.keep`), the two players' kits and places, and day held.

| Case | Staged | Passes when | Main expected |
| --- | --- | --- | --- |
| TOLD | Lighter A with a portal's obsidian and flint and steel, on its portal goal; Walker B 100 blocks off (beyond `TEAM_RANGE`, within 256), on its portal goal, at the obsidian stage, no frame of its own | Within the budget, B reaches "Done: the team's Nether portal is lit" with no obsidian of its own placed, mined or cast, after the marker line | B makes its own portal (fails ≥7/10) |
| GUARD (broken) | As TOLD; once B is told and walking, the fixture breaks one block of A's frame (the portal goes out) | B sets the told portal aside, with its reason, and goes on to its own portal; it never claims A's | passes on main too (a guard) |
| CAP | As TOLD, with B 300 blocks off | B makes its own portal as main does, and logs once that the told portal is past 256 | passes on main too (a guard) |
| HALF-BUILT | As TOLD, with obsidian of B's own already placed in a frame of its own | B goes on with its own frame; it never walks to A's | passes on main too (a guard) |

**Bars:**
- main fails TOLD ≥7/10;
- ×20 on the branch at ≥19/20 for each case;
- classes ×3: the portal-campaign, cast, told-lava, trees and team-division classes;
- `./gradlew build`;
- one corpus gate on the head.

## Implementation (`c512fa51`)

- **core `team.TeamNotes` (new, pure):**
  - The team's note of a place, per world: {place, key, by, name, tick}.
  - `put` changes nothing for the same place.
  - `drop` (a teammate there found it gone) and `dropOwn` (its finder saw it out) act only while the note is still of that place, so a stale place never drops a newer note.
  - `TeamNotesTest`, 4 of 4: a drop for the note's place removes it; one for another place leaves it; a newer note isn't dropped by a stale place; the same place again changes nothing; only its finder drops it as its own; worlds are apart.
- **adapter `PlayerRuntime.teamPortalNote`,** each body's turn, beside `tellOfTrees` and `tellOfLava`:
  - writes its own lit portal (`portalBegun` and `litPortal`) to the note, in memory only;
  - drops it when the finder, there, sees it unlit (`dropOwn`), or when a teammate came and found none (`takeToldPortalUnlit`);
  - gives the note as a heading (`toldOfPortal`) to exactly whom `tellOfLava` tells: own AI players with a goal, alive, none in a match.
  - The note outlives the finder's death and its trip to the Nether, which was 101's case. A restart forgets it.
- **adapter `PortalRunCampaign`:**
  - `toldOfPortal` takes the heading only with no portal of its own begun and none taken up (`portalSite == null`), so never over obsidian of its own in a frame. Past 256 blocks across, it makes its own and says so once.
  - `toldPortal`, before `MAKE_OBSIDIAN`, `BUILD_PORTAL` and `CAST_PORTAL`, walks a leg at a time. It takes the portal up (`adoptPortal`) only on its own sight of it lit: within 24 blocks, loaded, and a line from its eyes meeting the portal block first.
  - It sets the heading aside on a refused or gainless walk, after two minutes with no ground gained, when it is there and sees it out, or when it is there with none in sight for 10 seconds. The last two also drop the team's note.
  - The marker, on the walk only and at most once a second: `{} walks to the portal {} told it of at {}, {} blocks off (F-25c4dy)`.
- **Adoption over the last 48 blocks:** once the walk brings it within `TEAM_RANGE`, the run's existing division (`divideTheRun`) may take the portal up before its own sight does. That is the existing rule; in the fixture's runs it is how TOLD often ended. Both read only what is near.

## The counts toward the bar (from committed heads, 2026-12-21)

| Run | Head | FAR | HALF_BUILT | BROKEN | TOLD |
| --- | --- | --- | --- | --- | --- |
| main ×10 | `f122508e` (main `b12e04f3` plus the fixture only) | 10/10 pass | 10/10 pass | 10/10 pass | **0/10 pass** (fails 10) |
| branch ×20 | `c512fa51` | 20/20 | 20/20 | 20/20 | 20/20 |

**The related classes ×3 on `c512fa51`** (22 classes, 159 tests: the cast ×10 classes, portal ×4, obsidian ×2, team ×3, told lava, trees and portal):
- passes 1 and 2: 159/159;
- pass 3: 158/159. `NativeToldLavaGameTests.toldWhereATeammateFilledItsBucketAPlayerShortOfLavaWalksThereNotMinesBlind` failed with "Walker mined blind for lava (1 steps) before its lava", in the full concurrent batch.
- That class alone, ×10 on main (`f122508e`) and ×10 on the branch: 40/40 cases pass on each side.
- Each fixture has its own `PlayerRuntime`, so its own team note, and the told-lava scene lights no portal. Nothing in this change reaches it.
- **No shared state (the lead's check):**
  - `grep -n 'static' companion-core/src/main/java/dev/kindred/core/team/TeamNotes.java` finds nothing.
  - `grep -n 'portalNotes\|TeamNotes' companion-server-adapter/src/main/java/dev/kindred/fabric/*.java` finds one holder, `PlayerRuntime.java:10654`: `private final ... TeamNotes<...> portalNotes = new ...`, an instance field. So there is one note per runtime, and a fixture's runtime is its own (`NativePaidSkillsGameTests.Fixture`: `new PlayerRuntime(...)`).
  - `PortalRunCampaign`'s told-portal statics are constants only: `TOLD_PORTAL_REACH`, `TOLD_PORTAL_SIGHT`, `TOLD_PORTAL_WALK` and `TOLD_PORTAL_LOOK`.
  - No note is shared between concurrent fixtures. If the told-lava miss shows on CI, it gets its own row.

## Preliminary counts (from the working tree; not toward the bar)

The first counts ran from the working tree, before any of the fixture or code was committed. They are kept here only as preliminary:

- **First ×20,** fixture sha256 prefix `79e91dc2` (= `54da1c48`'s fixture, the old check):
  - main ×10: TOLD fails 10, HALF_BUILT fails 4.
  - branch ×20: TOLD 14/20, HALF_BUILT 13/20.
  - Each failure was the check reading the goal's progress text, which its last line overwrites. In each, the told portal had been walked to and taken up, or its own frame lit.
- **Second ×20,** fixture prefix `18fb04b0` (= `f122508e`'s, the corrected check), code before `TeamNotes` moved to core: main ×10 TOLD fails 10, guards 10/10; branch ×20 all 20/20.
- **The correction (`f122508e`) is its own commit,** with its reason. The meaning is unchanged: the told portal is adopted, and a frame of its own begun is never abandoned. Only how "done" is read changed: from the progress line to the campaign's own state (`portalAdopted` or `portalBegun`, and `litPortal`).

## The corpus gate (Actions run 50829275566 on `74ad3a60`, 2026-12-21)

- **Verdict: passes.** 318 of 472 scenes pass over 3 runs. 0 confirmed blocks.
- **Flagged 4, all cleared by the gate's confirm runs:**
  - `e40a20-79a9aad-505-kindred-8833`: branch failed 1 of 3; main passed 3 of 3.
  - `e40c4-b23acc0-303-kindred-200600`: branch failed 3 of 3; main passed 0 of 3.
  - `f29e-on-1530142077-echo-83228`: branch failed 2 of 3; main passed 1 of 3.
  - `f29e-on-4h-20261030-sol-170874`: branch failed 0 of 3; main passed 3 of 3.
- **No changed line acted anywhere in the gate.** Across the three runs' logs: 0 `(F-25c4dy)` markers, and 0 of the told-portal steps ("Portal: walk to the portal", "Portal: look for the portal", "told of a portal"). The corpus replays one player a scene, with no teammate to tell.
- **The death bar, `tools/corpus/death_count.py`, actual counts (runs 1 / 2 / 3):**

| Kind | Bar | Counts |
| --- | --- | --- |
| zombie | 42 | 31 / 36 / 33 |
| skeleton | 22 | 17 / 19 / 13 |
| spider | 8 | 2 / 1 / 1 |
| fall | 2 | **3** / 2 / 0 |
| slime | 1 | 0 / 0 / 0 |
| creeper | 5 | 5 / 2 / 1 |
| other | 1 | 1 / 1 / 1 |
| drowned | 10 | 10 / 10 / 9 |
| warden | 1 | 1 / 1 / 1 |
| witch | 1 | 1 / 1 / 1 |
| lava | mean 7.0 | 6 / 6 / 9, mean 7.0 |

- **Fall, run 1 (3 against 2): the per-death 10 s check.** None of the three was on a told-portal step:
  - `f29e-on-4h-707-kindred-222518` died "Explore south for animals", at 0.9 health after a creeper fight, hungry.
  - `e40a20-79a9aad-31102026-sol-97112` died "Run from creeper", on the climb out for food.
  - `e40c1-eed2dc5-20261030-kindred-113934` died "Back off from spider", at night.
  - No step of this change appears in any run, so it clears on the 10 s rule.
