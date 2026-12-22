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
- A cell another living body's box is in (`bodyIn`) is passed over, and the line goes on, with a log line "F-25c4eb: … passed over <cell>: <body>". Its own box is not counted (`882a1382`, below): its own cell is tried, refused and struck off.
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

## The gate on `76880ca5`: red, cleared

Gate 50857918706: 2 confirmed failures, the same two scenes as #700's data-only gate (e40a15 …-8675309-kindred-37265; factions-e40a16seeds …-echo-43234). Deaths over the bar: skeleton 18, 18, 23 (cap 22), drowned 11, 10, 10 (cap 10).
- Drowned, run 1: 11 of 11 clear, no F-25c4eb line and no cover in the 10 s before death.
- Skeleton, run 3: 13 of 23 clear; 10 had a cover in the 10 s before death and could not be judged, since that build had no pass-over line. It is logged now.

Confirms ×10 on committed heads:

| Scene | Branch `882a1382` | Main `0b9c79d3` |
|---|---|---|
| 37265 | 5 of 10 fail | 5 of 10 fail |
| 43234 | 6 of 10 fail | 6 of 10 fail |

Main fails alone and the branch is not worse (one-sided Fisher p 0.67, 0.68). The lead cleared both. Branch runs 6 to 10 of an earlier confirm used uncommitted code in the tree and were thrown out.

## A regression claim, withdrawn

Stacked on F-25c6i3e, ALIGHT went 11 of 20 with the first change and I said passing over its own box left the cover cell empty against the blaze. Wrong: after (b) below there were no pass-overs and the cover-less deaths stayed 7 of 20. They come from the hold's bare wait with the blaze out of view (F-25c6i3g) and the attack interrupt cancelling the hold (F-25c6i3f), not from this change. The claim is withdrawn.

(b), `882a1382`, kept at the lead's word: `bodyIn(world, cell, self)` leaves out its own box, so its own cell is tried, refused and struck off; only other bodies' cells are passed over. Branch ×20 at `882a1382`: `NativeCoverCellGameTests` 20 of 20 each case.

## The control: `NativeCoverBlazeCloseGameTests` (STAGED)

The first version (`82dcda5c`) was invalid: 13 of 20 failed on both sides; the fight made a 60-tick window a coin flip and its own box was seldom on the line. Re-staged, criteria before any run (`35b91f0a`; on main as `claude/f25c4eb-main-control` `6e241f94`): no weapon, health 5, food 16, the blaze on the player's floor 2 east with its AI off. At the first "Take cover from blaze" it latches whether its own box is in the first cell cover's line tries, then wakes the blaze. Fails on a staging error (box not in that cell), a death, no cover taken, or no cover within 60 ticks of the first cover step.

| Side | ×20 | Staging | First cover after the step | Refused |
|---|---|---|---|---|
| Branch `35b91f0a` | **20 of 20** | true every run | 33 to 37 ticks | 0 to 1 |
| Main `6e241f94` | **20 of 20** | true every run | 34 to 41 ticks | 0 to 1 |

Bar: each side 19 of 20. Met.

## The gate on the final head

Gate 50923747157 on `eb5249ef`: passes. 5 flagged, 0 confirmed, 5 cleared (37265 among them: branch failed 0 of 3); 31 newly passing.

Death bar, actual counts by run:

| Kind | Run 1 | Run 2 | Run 3 | Cap |
|---|---|---|---|---|
| zombie | 34 | 37 | 37 | 42 |
| skeleton | 19 | 15 | 22 | 22 |
| spider | 4 | 4 | 0 | 8 |
| drowned | 10 | 10 | **11** | 10 |
| other | **4** | **2** | 1 | 1 |
| lava | 8 | 7 | 6 | mean 7.0 |
| creeper, fall, warden, witch | 2, 1, 1, 1 | 3, 0, 1, 1 | 4, 2, 1, 1 | 5, 2, 1, 1 |

The over-cap deaths (other: endermen, suffocation, a bogged; drowned) were checked by step: no F-25c4eb line from the same body in the 10 s before any of them. F-25c4eb lines per run: cover refused 5, 3, 3; passed over 125, 44, 63.

`1c815ab9` merged main `f40904fc` (a tracker conflict only). Its code diff against main has the same `git patch-id` as `eb5249ef`'s (d7b9b276), so the gate stands for it. CI at `1c815ab9`: green on all 8 after one re-run of gametests (2); the red was `NativeBlazeHurtGameTests`' NO FOOD, F-25c6i3g's hold, which fails on main too.

## Done

Merged as #713 in train 45 (#737), main `70d70091`.
