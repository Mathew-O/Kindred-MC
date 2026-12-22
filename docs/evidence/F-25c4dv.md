# F-25c4dv — The mould is judged by the pour's own rule for a face: leaves behind the water cell are cleared while they can be seen

Date: 2026-12-21
Agent / branch: Claude, LOOPS / `claude/pour-face-1221`, at the lead's word
Build: the claim `f440415e`; the extraction `e79d3987`; the fixture `c5d8f37e`, its corrections `9d5c510f`, `f014f7de`,
`fbbae47d`, `8b463604` and `7ca18cd9`; main `5de0ed68` merged in `afc9d7d5`; the change `d1087d89`
Design parent: F-25c4dm1 (the pour from its stand)
Status: in progress (2026-12-21), gated; open until its live read. Narrowed to the leaves case at the lead's word; the rail case
waits on F-25c4dx.

## The read (E-40 iterations 31 and 32)

**Census:** `native_cast` refused "No reachable face to pour against", all 40 consoles.

| | Iteration 31 | Iteration 32 |
| --- | --- | --- |
| Refusals / cells | 29 / 26 | 73 / 38 |
| Cells cast later | 26 (median 0 s, max 49 s) | 35 (median 0 s, max 5 s) |
| Never cast / site given up uncast | 0 / 0 | 2 / 1 |
| Refusals at the top side cells (+3 over the feet) | 16 | 43 |

**(A) A +3 cell cast from straight in front.** From a floor-level eye, the line to the mould's face behind it, or to its water
cell's supports, runs through the +2 obsidian just below. It resolves within 5 s by casting from one to the side (done/refused from
straight in front 6/12 and 6/19; from one to the side 12/2 and 18/3), through `castFailedStands` and `stepCloser`. No fix (the lead).

**(B) Two cells carry 35 of iteration 32's 73.** Both are confirmed from their spell replays (RUNNER 2,
`claude/corpus-data-e40a32-replays-1221` `a966fb9d`).
- **r 303 Kindred, −198, 74, 57** (Kindred-47460 and -51120, the same in both): a surface frame in a birch tree, the cell its frame's
  (0,3).
  - The target has faces: obsidian below, and the cobblestone mould behind.
  - Its water cell −198, 75, 57 has birch leaves above, behind and outside it, and air in front and inside.
  - `NativeCastAction.aimAt` skips a `FluidFillable` support for the water (a bucket waterlogs leaves rather than pouring beside
    them), so no face exists from any spot. Leaves have collision, so the mould step took the cell behind for a face and placed
    nothing.
  - Refused 21 times with 2 stuck spells; the site given up with 9 of 10 cast, a new frame lit 4 minutes after the first refusal.
- **r 8675309 Sol, −17, −49, 57** (Sol-36620): **the frame's (3,2), two over its floor at −51.** The 2026-12-21 read said +3; it is
  +2.
  - Its water cell's mould cell −17, −48, 56 holds `rail{shape:north_south}`, a mineshaft along y −48.
  - A rail has no collision, so `passable()` took the cell for open and the mould was asked for; no block can be put there, and it
    was refused "occupied by a non-replaceable block" 9 times.
  - The cast was refused 14 times with 3 stuck spells at the frame, and Sol lit no portal in the run's last 29 minutes.

**The root:** the mould step judged a back cell by collision (`passable`); the pour judges faces by `aimAt`.

## Scope and implementation

**User-visible behavior:** an AI player building its portal frame from lava and water in the crown of a tree cuts the leaf behind
the spot its water will go, while it can still see it, puts its block there and pours, rather than standing refused and giving the
frame up.

**Changed files:**
- **`NativeCastAction.pourFace` (new, `e79d3987`):** `aimAt`'s two checks on a support (loaded and solid; for the water, not
  `FluidFillable`) as one static predicate. A pure extraction: `aimAt`'s behaviour is unchanged.
- **`PortalRunCampaign`'s mould step (`d1087d89`):**
  - A back cell is judged by `pourFace`: the target's back as the lava's, the cell over it as the water's.
  - A face already: as before. Open and replaceable (air, water): the mould is placed, as before.
  - Neither (leaves behind the water, or a block with no collision that is not replaceable): cleared through `clearableNow` and
    `clearAt`, with sight, reach and `RoamingEdits.breakDenial` as for any cell; its drop is its own. What it may not clear is left,
    as before.
  - **On a side cell two or less over the floor, the next cell's water mould too** (the back of the cell two up), while this cell is
    still open. Once this cell is cast, that mould cell is out of sight from the floor (below).
- **The marker,** once a cell: "F-25c4dv-marker: <name> clears <block> at <pos> for a mould: no face for the pour's <water|lava>".
- **A second marker** (log-only, after the gate, at the lead's word), once a cell and at most once a second: "F-25c4dv-marker: <name>
  moulds a cell ahead at <pos>: the next cell's water, while this cell is open". The gate below counted that placement from the mould
  lines instead; the next gate counts it directly.

No new clock, no threshold changed. No saved keys.

**Gametest:** `NativeCastMouldFaceGameTests`, one case.

## Acceptance evidence

**The fixture, the leaves case, STAGED:**
- open ground on a stone floor; the frame along east, facing north, its bottom corners cobblestone;
- four of its ten obsidian cast (the bottom two, and the lowest of each side), so the next cell is (0,2);
- cobblestone moulds behind the cast cells and the cell over each, as its casts left them;
- persistent birch leaves behind, above and outside (0,4), the water cell of (0,3);
- the frame taken as the player's own; the cast route's kit and three buckets of lava; daylight held; the player in the row in front.

It fails if (0,3) is not obsidian within 1,600 ticks, or if the frame site is given up.

**Its staging, corrected before any baseline counted** (each in its own commit, all STAGED):
- `9d5c510f`: moulds only where casts leave them. The first version filled the back up to +3 behind the opening too, which shadowed
  the side spot a real frame leaves open.
- `f014f7de`: staged one cell earlier, at the lead's word (below). The failure criterion is unchanged.
- `fbbae47d`, `8b463604`: two more buckets of lava. Three casts reach (0,3), the far side's (3,2) between, and the scene has no lava;
  with one bucket both cases went to look for lava.
- `7ca18cd9`: the leaves case only (below). The rail case, with its stone under the rail (`f014f7de`), moves to F-25c4dx.

**Why one cell earlier: the case the floor cannot recover.** First staged with six of ten cast (the next cell (0,3)) and the first
form of the change (clear the bad mould cell when the cast reaches it). On the corrected moulds it failed on both sides:
- main: the rail "Placement location is already occupied by a non-replaceable block"; the leaves "No reachable face to pour against"
  from spot after spot;
- the change: the clear refused "Break target is out of reach or not visible: out of sight from …: the line to its middle meets
  Block{minecraft:obsidian} at" the +2 cell, from both front-row spots; the leaf broken once, no mould after it.

Once the side below is cast, the mould cell behind the next water cell is out of sight from any floor-level eye. Hence the change
prepares it a cell ahead. That version is not kept as a test, which would fail on both sides (the lead). With the change, play
should not reach it unless the clear a cell ahead was refused; if it is ever seen in a corpus or eval, it becomes a row then.

**Why narrowed: the rail is never seen from the floor.** With the change, the rail case chose its clear and on the next tick
"step closer" instead, between two front-row spots, 105 times; the break never started. `NativePlayerBody.aimPoint` sights a block
at its full cube's centre and face middles. A rail's outline is an eighth of a block high, so from a floor-level eye it is seen
only on a grazing tick, and `canMine` (so `clearableNow`) flips. That is the body's sight, not the mould rule: F-25c4dx.

| Check | Build | Result |
| --- | --- | --- |
| The extraction alone | `e79d3987` | the cast classes 119 of 119 (`NativeCastFloor`, `NativeCastFloorAlong`, `NativeCastWaterLost`, `NativeCastPool`, `NativeCastRefusal`, `NativeCastTable`, `NativeHalfCastFrame`, `NativeObstructedPortal`, `NativeCastWalkBack`, `NativeCastWalkUp`, `NativePortalCampaign`) |
| Before, leaves ×10 | `8b463604` (main `5de0ed68`, the fixture, the extraction) | fails 10 of 10: (0,2) and the far side's (3,2) cast, then (0,3) refused "No reachable face to pour against" 6 times and "waiting for a feasible step" to the budget's end |
| After, ×3 | `d1087d89` (pushed as `0da4ae59`) | 1 of 1 ×3: the marker "clears birch_leaves … for a mould: no face for the pour's water" while (0,2) is open, (0,3) cast after 62 / 63 / 67 ticks |
| The cast classes ×3 a side | `8b463604` / `d1087d89` (run 3 on `0309cc70`, the log-only marker) | 122 of 122 in each run on each side: `NativeCastFloor`, `NativeCastFloorAlong`, `NativeCastWaterLost`, `NativeCastPool`, `NativeCastRefusal`, `NativeCastTable`, `NativeHalfCastFrame`, `NativeObstructedPortal`, `NativeCastWalkBack`, `NativeCastWalkUp`, `NativeCastOwnSite`, `NativePortalCampaign` |

## Corpus gate

Actions run `50765579189` on `0da4ae59717ca457e6ace5c48398d80dc71e671a` (main `5de0ed68` with this row), the new bar (baseline
`33e90117`, deaths on actual counts).

**The workflow's verdict:** "Gate: fails". 5 flagged, 3 cleared by the workflow (e40c4-b23acc0-303-kindred-235741,
f29e-on-707-echo-28809, f29e-on-891567637-kindred-93075), and 2 confirmed:
- factions-e40a16seeds-b7b4bec-404-kindred-143470: branch failed 2 of 3, main passed 2 of 3;
- factions-e40a16seeds-b7b4bec-707-kindred-88286: branch failed 2 of 3, main passed 2 of 3.

Both clear by the three-part rule: main failed each alone once, one-sided Fisher p = 0.5, and no changed line acted in either
(below).

**Where the change acted.**
- **The marker** fired once a run, all from one body, R17b590a_1 (e40a20-79a9aad-20261030-kindred-126860): "clears spruce_leaves …
  for a mould: no face for the pour's water". That scene fails on the baseline, the pour refused from its stand, and **passes 3 of 3
  here**. 0 markers in every confirm run.
- **One change has no marker:** a mould placed a cell ahead into an open cell (the back of the cell two up). Counted as a mould line
  two over the cell cast next, by body: 8, 8 and 4 lines a run, in four bodies, and 0 in any confirm run. The same count on
  F-25c4du1's gate (main before this row) is 0, 0 and 0, so these are this change's.

| Scene | Body | Lines | Branch runs | Baseline |
| --- | --- | --- | --- | --- |
| e40a20-79a9aad-20261030-kindred-126860 | R17b590a_1 | marker, ×1 a run | P P P | fail |
| diag-holepit-079bdc2-404-echo-49188 | Re5fe137_1 | moulds a cell ahead | P P P | pass |
| e40a17-7bc5b42-707-echo-36256 | R669308_1 | moulds a cell ahead | P P P | pass |
| e40a22-d2389c9-707-kindred-134636 | Rfecba24_1 | moulds a cell ahead | P P P | pass |
| e40a22-d2389c9-707-kindred-51330 | R7f4c177_1 | moulds a cell ahead | P P P | pass |

None of the flagged scenes is among them.

**Deaths, actual counts** (main's `death_count.py`; caps a run, lava's a mean):

| Kind | Runs 1 / 2 / 3 | Cap |
| --- | --- | --- |
| zombie | 36 / 35 / 31 | 42 |
| skeleton | 18 / 17 / 22 | 22 |
| drowned | 8 / 10 / 10 | 10 |
| lava | 7 / 8 / 6 (mean 7.0) | 7.0 mean |
| creeper | 4 / 3 / 3 | 5 |
| spider | 3 / 3 / 2 | 8 |
| other | 3 / 0 / 0 | 1 |
| fall | 0 / 3 / 2 | 2 |
| warden | 0 / 1 / 1 | 1 |
| witch | 0 / 1 / 1 | 1 |

Spider and zombie stay under the 4 and 41 safeguard. Over the cap in one run, each death checked by step:

| Run | Scene | Body | Death | A changed body | Mould or marker lines from it within 10 s before |
| --- | --- | --- | --- | --- | --- |
| 1 | e40a20-79a9aad-505-echo-52752 | R8358c74_1 | slain by Enderman | no | 0 |
| 1 | e40a17-7bc5b42-303-kindred-108090 | Rf7435a6_1 | a sonically-charged shriek | no | 0 |
| 1 | e40a15-dbf4e5c-8675309-echo-87839 | R4939af3_1 | suffocated in a wall | no | 0 |
| 2 | e40a20-79a9aad-31102026-sol-97112 | R5cf63fb_1 | fell from a high place | no | 0 |
| 2 | e40c1-eed2dc5-20261030-kindred-113934 | R1e1b683_1 | hit the ground too hard | no | 0 |
| 2 | factions-e40a16seeds-b7b4bec-8675309-echo-106722 | R6fb1641_1 | hit the ground too hard | no | 0 |

All six clear.

## Remaining limitations and handoff

- **The rail case:** after F-25c4dx, as a follow-up on top of it.
- **The mould cell already out of sight** (the side below cast before the change could act, as on a frame begun before it): not
  recovered from the floor.
- **The live read, E-40's next iteration:** the marker fires, and refusals at the top side cells fall.
