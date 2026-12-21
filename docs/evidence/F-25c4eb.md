# F-25c4eb — Cover goes where a block can go

Date: 2026-12-21
Agent / branch: Claude (MODES on MOVEMENT), `claude/movement-1221-cover-cell`, on main `05ba7ca5`, at the lead's word; from NETHER LAVA's e40c10 death census
Build: this PR's head
Status: the bar met. Product code (adapter campaign) and a new STAGED gametest.

## The finding: e40c10, consoles on `claude/corpus-data-e40c10-consoles-1221` (`4aae66f9`)

Read offline, for diagnosis only. Three of the four deaths the census named fit the pattern; one does not.

| Death | What happened |
|---|---|
| 31102026 Sol (tick 34580, minute 29) | "Take cover from zombie", then `native_place BLOCKED: Block placement produced no effect or was obstructed` twice at 10:40:06. Then "slain by Zombie" the same second, doing "Fight zombie", armour 0. |
| 404 Echo (minute 49) | A skeleton fight broken off "Badly hurt" at 5.7, with {skeleton=2} within 8. "Take cover from skeleton" BLOCKED (no effect) 3 times at 10:44:55–56, then one placed, then "Placement preconditions … no longer valid". Shot at 10:45:01, armour 0. |
| 202 Kindred (minute 62) | "Take cover from skeleton": completed, BLOCKED (no effect), completed, completed. Then "Hole up". Shot doing "Back off from skeleton". |
| 101 Echo (minute 201) | **Not this row's.** Its cover placed (08:59:51). "Back off from zombie" then ended BLOCKED "No walkable route", and it fought a zombie at 8.5 health with dirt in hand, armour 0. That is the weapon and back-off line, F-25c4dh8a. |

## The cause

The message without "(the cell will not take this block)" is `NativePlaceAction`'s NO_EFFECT branch: vanilla placed nothing in a cell `takesBlock` still says takes the block. That is vanilla's refusal of a block into a cell a living body's box is in.

`PortalRunCampaign.cover` puts the block in the first open cell on the line from its eyes to the mob, 0.5 to 1.75 out, passing over only its own two cells. So two things go wrong:
1. Standing within 0.3 of that cell's edge, its own box is in it.
2. A mob's box may be in it.

The next decision builds the same line to the same cell; F-22c77's memory of refused cells covers workstations only. The logs did not say the cell, so which of (1) and (2) applies to each death is inferred: Sol's zombie was adjacent.

## The fixture: `NativeCoverCellGameTests` (STAGED)

Committed with its criteria at `a3432a80`, before any run.

**Staging:**
- A stone corridor one wide and two high, east from a dead end, so a way back is refused and cover taken.
- The player in the dead end's cell, 0.25 from its east edge, so its own box is in the next cell east, the first cover cell on the line.
- Health 5, food 16, a stone sword and 32 cobblestone.

**Cases:**
- ZOMBIE: a zombie 6 east, set on it, slowed (STAGED) so it stays beyond 3.
- SKELETON: a skeleton with a bow 5 east, set on it.

These start beyond the reaches at which a mob is fought (`onFootInReach`: on foot under 3, a shooter under 2), so cover is taken. The zombie at 1.2 and skeleton at 1.8 first proposed would be fought, never covered from. Mechanism (2), a mob's box, cannot be staged reliably because the mob moves; the fix covers it as well.

**Each fails on** a death, two or more "Take cover from …" placements refused with the plain NO_EFFECT in 80 ticks, or no cover placed in 80 ticks.

## Main, before the change (×10, `a3432a80`)

| Case | Result |
|---|---|
| ZOMBIE | 10 of 10 fail |
| SKELETON | 10 of 10 fail |

Each run: two placements refused, none placed, alive at 5.0.

## The change (`145148e5`)

In `PortalRunCampaign.cover`:
- A cell any living body's box is in, its own included (`bodyIn`), is passed over, and the line goes on.
- A cell refused NO_EFFECT is passed over for 40 ticks (`coverRefused`, `COVER_REFUSED_FOR`). This is memory only, keyed by cell, cleared at a new hurt spell or a death.
- The refusal logs the cell: "F-25c4eb: … cover refused at <cell> (…); passed over 40 ticks", so the next census can tell (1) from (2).

Pillar-up as a fallback was not needed.

## The branch

| Run | ZOMBIE | SKELETON | Each run |
|---|---|---|---|
| ×10 | 10 of 10 | 10 of 10 | one cover placed, none refused |
| ×20 | **20 of 20** | **20 of 20** | — |

**24 related classes ×3** (cover, shelter, seal, back-off, fight and blaze):

| Side | Run 1 | Run 2 | Run 3 |
|---|---|---|---|
| Branch | 68 of 68 | 68 of 68 | 68 of 68 |
| Main with the fixture | 66 | 66 | 65 |

Main fails both cover cases each run. In run 3 it also fails F-25c6i3's NO FOOD, a blaze death after its cover was refused the same way: the second scene, as in #700's timing runs (2 of 5).

## The gate

To come.

## Remaining

The gate and the PR.
