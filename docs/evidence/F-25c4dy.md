# F-25c4dy — A portal a teammate lit, told as a heading

Date: 2026-12-21
Agent / branch: Claude, Session B (claude/f25c4dy-told-portal-1221), at the lead's word; from the Nether-ladder comms diagnosis
Build: this branch on main `b12e04f3`
Status: in progress. The criteria below were committed before any code.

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
