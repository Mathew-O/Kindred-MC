# F-25c4du — Frame-site churn in E-40 iteration 31: a read, no code

Date: 2026-12-21
Agent / branch: Claude, LOOPS / `claude/site-churn-1221`, at the lead's word. Filed on 2026-11-28 as "F-25c4dt"; that ID has since
been used by F-22c134's fight-line row, so this read takes the next free one.
Build read: iteration 31's `0f30534`. Its consoles are on `claude/corpus-data-e40a31-consoles-1128`, and the 8675309 replay is on
`claude/corpus-data-e40a31r-tunnel-replays-1128` (`e40a31r-0f30534-8675309/Kindred-37140`).
Design parent: F-25c4cn (a site given up for a cell it cannot clear)
Status: done 2026-12-21, as a read. No code, no runtime test. The fixes are F-25c4du1, F-25c4du2 and F-25c4du3, at the lead's word.

## What was asked

- **(1)** Is each "cannot clear … (obsidian)" give-up the player's own cast? Is the site it re-chose overlapping, or a row off, the
  frame it was building?
- **(2)** Are the deepslate, tuff and ore refusals a tool tier, or a rule against mining them?
- **(3)** Why did 8675309's Kindred (replay Kindred-37140) have no frame site near (3, −17, 40) with lava and water in hand?
- **(4)** A fix direction for the lead's word.

## Counts (all 20 consoles of iteration 31, batches 1 and r)

19 sites were given up. The reason is the logged one:

| Reason | Count |
| --- | --- |
| cannot clear deepslate | 6 |
| cannot clear obsidian | 5 |
| cannot clear an ore (deepslate redstone ×2, gold ×2, diamond ×1) | 5 |
| no way back up to it | 2 |
| cannot clear tuff | 1 |

Players with a give-up, a refused walk to the stand, or more than 10 casts ("lit" = `native_ignite_portal COMPLETED`):

| Seed | Player | Obsidian cast | Sites given up | Walks to the stand refused | Lit |
| --- | --- | --- | --- | --- | --- |
| 505 | Sol | 19 | 6 | 0 | 1 |
| 606 | Kindred | 18 | 1 | 0 | 1 |
| 404 | Echo | 10 | 1 | 1 | 0 |
| 8675309 | Echo | 10 | 1 | 0 | 1 |
| 20261030 | Kindred | 11 | 0 | 0 | 1 |
| r 606 | Kindred | 26 | 2 | 2 | 1 |
| r 606 | Sol | 19 | 2 | 0 | 1 |
| r 20261030 | Echo | 24 | 3 | 1 | 1 |
| r 404 | Echo | 19 | 1 | 0 | 1 |
| r 202 | Echo | 16 | 0 | 1 | 1 |
| r 101 | Sol | 12 | 1 | 0 | 1 |
| r 8675309 | Echo | 3 | 1 | 0 | 0 |

The ten players who lit a portal cast 74 obsidian beyond the 10 a frame needs. 606r Kindred alone cast 26 for its one portal.

This read counts 606r Kindred's churn as 2 logged give-ups, plus 1 site dropped with no line (below), and 26 casts. The lead's
message counted 4 sites and 24 obsidian; I have not reconciled the two counts.

## (1) The obsidian give-ups: every one is its own cast, in the new site's front row

**Every one was cast by the same player,** 21 seconds to 2 min 47 s before:

| Seed | Player | Given up | Cell (obsidian) | Cast there |
| --- | --- | --- | --- | --- |
| 505 | Sol | 2, −51, 74 | 3, −51, 73 | Sol, 05:36:52 (given up 05:39:39) |
| 505 | Sol | 3, −50, 75 | 3, −50, 74 | Sol, 05:38:59 (given up 05:39:54) |
| r 20261030 | Echo | 166, −51, 21 | 166, −51, 20 | Echo, 07:00:26 (given up 07:00:48) |
| r 606 | Sol | 305, −54, 115 | 305, −54, 116 | Sol, 08:24:18 (given up 08:25:03) |
| r 606 | Kindred | 157, −51, 70 | 157, −51, 71 | Kindred, 08:25:48 (given up 08:26:09) |

**In all five, the cell is at the new site's floor level and one row off its plane, on the player's side: in its front row.**
- The site's clearing must open the front row (`clearPortalSite`'s first pass, `breakableNow`).
- Obsidian needs a diamond pickaxe, and these players carried iron or less. So each cell was refused, and `clearOrApproach` gave the
  site up from its stand and from the front row.
- Each re-chosen site is the frame it was building, shifted one row back. Its front row lies on the old frame's plane.

**How the old site was lost.** Two ways:
- **Dropped with no line** (r 606 Kindred and r 20261030 Echo).
  - `taskFinished` sets `portalSite = null` for any refused `native_goto` labelled "Cast: stand in front of the frame site" (PRC
    :1005 on `0f30534`). It logs no give-up, adds nothing to `abandonedSites`, and doesn't look at what is cast there.
  - r 606 Kindred's frame at 155–158, −51…−47, z 71 had 8 of 10 cast (bottoms 156 and 157; sides 155 and 158 at −50, −49, −48) and
    both top corners placed. At 08:26:08 its walk to the stand was refused ("No walkable route toward 156, −51, 73"), and the site
    was dropped.
  - On the same tick `choosePortalSite` took 157, −51, 70, one row back. Its clearing broke the old frame's bottom corner
    (158, −51, 71) and the top corner it had just placed (158, −47, 71), then gave the site up for 157, −51, 71.
  - r 202 Echo had the same drop with no give-up after it (16 casts).
- **Given up for another cell** (505 Sol twice, r 606 Sol). The site it cast in was given up for another cell (r 606 Sol's for
  the ore above its top row; 505 Sol's for deepslate and diamond ore), and the next site chosen within a few blocks overlapped
  the obsidian already cast.
  - 505 Sol gave up six sites in 17 seconds (05:39:37–05:39:54), each 1–3 blocks from the last.
  - `abandonedSites` keys a site by its exact origin and facing, so a site shifted by one block is a new site.

**Why a site over its own obsidian is chosen at all.** `portalSiteFrom` refuses only:
- fluid, a block entity, or an unbreakable block (hardness < 0) in the frame or front row;
- a stand that is not standable, or no ground under the frame;
- a cell beyond 4.4 from the stand's eye;
- lava within 3.

Obsidian (hardness 50) passes, as does any rock the player's tools cannot harvest.

## (2) Deepslate, tuff and ores: no rule against mining them; the line does not say which refusal it was

**The rules.** There is no rule against mining them. `RoamingEdits.breakDenial` refuses:
- unbreakable blocks and block entities;
- the spawner and portal blocks;
- gold with a piglin about (none in the overworld here);
- the block the player stands on;
- a block whose break would release lava.

`clearOrApproach` gives the site up when `clearableNow` fails from the stand and from the front row's nearest open cell. That covers
reach (4.5), sight (`aimPoint`), the harvest tier (`bestTool == -2`) and `breakDenial`. The log line names the block, not the reason.

**Where the cells were:**
- **5 of the 12 non-obsidian cells are directly above the frame's top row** (up 5 from the floor): deepslate ×3 (404, 505, 606),
  tuff (r 404), deepslate redstone ore (r 606, with an iron pickaxe).
  - The top cells' cast needs that cell open (`at[1] == 4 ? List.of(cell, cell.up(), front(…, 5))`), but `portalSiteFrom` checks
    only up 0–4. So a site is chosen without looking at it.
  - It is reached only once the bottom and sides are cast and both top corners placed. 606 Kindred placed its top corners at
    05:52:47–48 and gave the site up for 270, −46, −4 at 05:52:48.
  - From the stand under rock, the cell above a top cell shows only past the frame. Any pickaxe harvests deepslate and tuff, and an
    iron one redstone ore, so these are sight and reach, not tier. (F-25c4ai's shape, one row up.)
- **Ores below the top:**
  - deepslate redstone at 8675309 (Echo, its weapon line a stone pickaxe): tier, since redstone ore needs iron;
  - deepslate gold ×2 at r 20261030 (Echo, no pickaxe line in its console): likely tier, not shown;
  - deepslate diamond at 505 (Sol, iron pickaxe, which harvests diamond ore): sight or reach, at up 2 and 2 behind the plane.
- **The other deepslate:** two at the far end of the front row (505 Sol and r 8675309 Echo, about 2.5 from the eye) and one at the
  frame's floor beside it (505 Sol, about 1.8). Eye distances are from its feet on the first step after the give-up. Any pickaxe harvests deepslate. r 8675309 Echo's weapon line read wooden_pickaxe. These are sight, reach, or the lava
  rule; the log does not say which.

**Held tools** are read from each player's last "fight starts with … weapon" line before the give-up: what was in hand, not
necessarily its best pickaxe.

## (3) 8675309's Kindred: every candidate refused, on its own bridge over a cavern

The replay (r 8675309, Kindred-37140, tick 37140, a 33 × 17 × 33 slice from −13, −25, 24) and its console:
- 08:50:25–26: it filled a one-wide bridge of cobbled deepslate (−1, −18, 36 to 3, −18, 40) across an open cavern toward the lava at
  5, −18, 42.
- 08:50:27: it filled its bucket. Then it had no step: "waiting for a feasible step", then 1,201 ticks with "candidates=0", until
  its watchdog moved it at 08:51:16.

**The site search ran.** `castPortal` calls `choosePortalSite` when `portalSite` is null. I put the slice through `portalSiteFrom`'s
static rules for all 2,020 candidates (stands within 6, levels −1 to +1, four facings). **None passed:**

| Rule failed | Candidates |
| --- | --- |
| no ground under the frame | 1,945 |
| stand not standable | 1,888 |
| lava within 3 | 1,762 |
| fluid in the frame or front row | 225 |

Air outside the slice's listed blocks is taken as air. The route check (`navigator.find`, 600 nodes) was not run, and needs none.

**Why there was no step after that:**
- `noSiteFrom` keeps the search from being repeated from the same feet.
- `lavaAtOrBelow` was false: its feet were on its own cobble, not over lava.
- `tunnel(…, "Cast: look for room for the frame")` gave nothing from a bridge over a drop.

So "every candidate refused", not "no search" and not "no site found by a search that would have found one".

## The instant-arrival loops (from the lead's census, via CI GREEN)

Not re-derived here; their relation to the churn is:
- **"Cast: dig back up to the frame: to the wall":** 57 in 7 s (r 606 Kindred, 08:25:16–22, at 158, −53, 74), ending in that
  site's "no way back up" give-up at 08:25:23.
- **"Cast: step closer":** 24 in 3 s (606 Kindred, 05:53:16–22, at 268, −51, −3), 28 s after its up-5 deepslate give-up.
- **"Cast: dig toward the lava … advance":** 16 in 2 s.

Each is a `native_goto` that completes at once with its feet unchanged and is asked for again. They belong to the cast's own steps.
A fix there is its own row.

## (4) Fix direction, for the lead's word

1. **A site with its own obsidian is not dropped by a refused walk.** A refused "stand in front of the frame site" walk with any of
   its own cast obsidian keeps the site and tries its other stands and the dig back (F-25c4bx2/bx3/bx4). It gives the site up only
   through the logged give-up, which adds it to `abandonedSites`.
2. **A new site never overlaps a frame it has cast.** `choosePortalSite` refuses a site whose frame plane, interior, front row or
   up-5 row holds obsidian it cast (cells kept from its own `native_cast`). In the front row, obsidian can't count as the frame: that
   row must be open to pour from. The lead's wording, "own cast obsidian in a clear-set counts as part of the frame", fits the frame
   plane; for the front row, the rule is the refusal above.
   - A site whose frame plane holds its own obsidian in frame cells is preferred: that is the same frame, re-found.
3. **The cell above the top row is read when the site is chosen, and cleared with the site.**
   - `portalSiteFrom` checks up 5, and the front row's up 5, as it checks up 0–4.
   - `clearPortalSite` opens that row while the frame is still open from the stand, before the top corners shut it.
4. **The give-up line names its refusal:** reach, sight, tier or the rule `breakDenial` gave. It reads like the rest, with a field
   on the end.
5. **8675309's no-site:** with no candidate and no step, the cast walks back along its own bridge to rock before searching again.
   As a smaller first step, the "no site" case logs the candidates and their refusals once a spot, as this read had to do by hand.

The lead's word (2026-12-21): 1, 2 and 4 are F-25c4du1, next; 3 is F-25c4du2; 5 is F-25c4du3. Each has a staged fixture and
then the gate. F-25c4du1's bar is set before its code: a fixed criterion, with main failing at least 7 of 10 or the case parks.

## Remaining

- F-25c4du1, F-25c4du2 and F-25c4du3 (open rows).
- Not done here: the deepslate refusals at 2.5 from the eye were not resolved into sight, reach or the lava rule (the log does not
  say; direction 4 is for that). r 20261030 Echo's pickaxe is not shown in its console.
