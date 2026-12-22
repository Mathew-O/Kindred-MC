# F-25c4eg: a placement refused with nothing placed is retried, bounded

Claude (MODES on MOVEMENT), `claude/movement-1222-stale-rule`, at the lead's word; built on main `a0b247e4` (train 50, which carries F-25c6i3g's #757). Pure tests and native fixtures; no live playthrough.

## The refusals

Two native actions check the whole inventory against a snapshot taken before their admission is written, and refuse before anything is taken or placed when it no longer matches (a drop picked up meanwhile):

| Action | Where it is raised | Text (now a constant) |
|---|---|---|
| `NativePlaceAction` | `validAuthorityAndPreconditions()` failing at admission READY, before `admission.take()` | `StaleRetry.PLACE` + "; no block placed" |
| `NativeBedAction` | `before.matches(body)` failing at admission READY, before `admission.take()` | `StaleRetry.BED` + "; nothing placed" |

Both close the admission and return the refusal only once the close is durable; a close that fails reads "Place close outcome uncertain" / "Bed close outcome uncertain" and is never matched. The texts are written once, in `StaleRetry`, and raised from those constants (`StaleRefusalTextTest` checks that no other main source carries them and that both sites build their refusal from them).

## What they cost on main (census)

E-40 rung c consoles `e40c10-5de0ed6` (×10 seeds) and `p11-f40904f` (×3), every stale refusal, what followed for the same player within 60 s (`count.py`, `cost.py`, kept in the scratchpad):

| Skill | Stale refusals | Same step done within 60 s | Notes |
|---|---|---|---|
| native_place | 245 | 146 | torch 64/64 done elsewhere; "Seal the shelter at" 20 same cell, 21 elsewhere; "Hole up: seal" 0 same cell, 7 elsewhere, 2 not done; crafting table 93/93, furnace 10/10, gravel 15/15 recover |
| native_craft | 156 | 156 | out of scope: recovers (stone pickaxe 130/130) |
| native_break | 141 | 30 | out of scope: a different family (a block-state check, mostly climbs' clears, "done elsewhere") |
| native_discard | 41 | 34 | out of scope: recovers |
| native_smelt | 37 | 37 | out of scope: recovers |
| native_swap | 31 | 30 | out of scope: recovers |
| native_bed | 10 | 4 | see below |
| native_bucket | 3 | 3 | out of scope |

The place-family cost is the set-aside: `PortalRunCampaign.taskFinished`'s general failure rule (`avoid`) set the refused cell aside a minute, so a seal was put up elsewhere or not at all, cover was left with nothing to aim at (F-25c6i3g), a frame's mould was stepped round (F-25c4ct). Only F-25c4ct's frame and F-25c6i3g's cover were exempt, and both retried without bound.

### The bed

All 10 stale bed refusals were under a goal. Four recovered within 4 s (101 Sol, 303 Kindred, 8675309 Echo 13:59, p11 Kindred). The other six were each a single refusal, with no further refusal, no count to give-up and no chain of backoffs: the bed chore counted it and waited its 200-tick backoff, the hole-up sealed, and the goal's step became "its shelter sealed for the night - Wait for daylight", which never offered the bed again:

| Case | Bed down after the refusal |
|---|---|
| 202 Sol | +121 s |
| 202 Echo | +129 s |
| 8675309 Echo 14:09 | +315 s |
| 8675309 Echo 14:03 | +673 s (a second stale refusal at +358 s) |
| p11 Echo | +735 s (its first retry at +403 s refused for its own body in the bed's cells) |
| 505 Sol | not within 15 min |

That last gap is not only about stale refusals; it is filed as F-25c4eh (Open).

### The build

`BuildRunner.finished` shuns the stance a failed place was issued from (`shunned.add(issuedFrom)`). In #745's job 157360495402 Mason's pasture ward's first block (0/424) was refused so as it picked up dirt, at the only stance it had (its own dug-out hole); `ConstructionPlanner.next` found no other, the cell's `refused` count stayed at 1, and the build waited "No way to reach minecraft:cobblestone … (standing at 12380072, -56, 5223326)" 982 times over 5 m 19 s. #720's pasture stop at 225/424 (run 50874850291, attempt 1) is not this: both its stale refusals (19:07:22, 19:07:31) completed within a second from the next stance; its stop is F-22c147's fence-line shape.

## The fix

`StaleRetry`: per cell, a refusal matching either constant is retried at once at most 2 times within 200 ticks; the next is set aside as any other refusal; a completed placement at the cell clears its count.

- `PortalRunCampaign.taskFinished`: in place of F-25c4ct's frame and F-25c6i3g's cover exemptions. Both lose their unbounded retry: a frame's mould or a cover refused so a third time within 200 ticks is set aside as before. A frame refusal for any other reason is now set aside, as it was before F-25c4ct.
- The bed chore (`bedTaskEnded`): such a refusal is not counted toward giving the night up and does not wait the backoff; the runtime's own-play path passes its reason too.
- `BuildRunner.finished`: such a refusal neither shuns the stance nor counts the cell refused; past the bound, as before.
- Each verdict is logged ("F-25c4eg: … tried again, not set aside" / "… refused so again, set aside"; "Build …: … tried again (F-25c4eg)").

## Fixtures (criteria first: `a96d2a97`)

`NativeStaleRetryGameTests` (STAGED). The pickup is staged: as the placement's (or bed's) inventory snapshot is taken, the test-only `PlaceSnapshotHook` (null in production; `NativeBedAction` gains it here) puts one flint in the inventory.

| Case | Scene | Fails when |
|---|---|---|
| SEAL | the creeper dead end (`goalWallsOffACaveItIsNoMatchFor`'s), portal goal | the passage not walled within 60 ticks of a stale "Hole up: seal" refusal |
| BED | a sealed pocket in stone, the iron stage's kit with its bed, night held, portal goal (`NativeBedRetryGameTests`' bedSealMine scene without the sheep) | the bed not down within 600 ticks of the stale refusal |
| BUILD | a one-block build whose only stance is the shaft it stands in | the block not placed within 200 ticks of the refusal |
| ENDLESS | `NativeBlazeHurtGameTests`' NO FOOD scene, every placement's snapshot stale | any one cell's placement started more than 3 times within 200 ticks |

Each also fails on a STAGING ERROR when its refusal is not staged (SEAL: the first refused placement no seal; ENDLESS: fewer than 3 refusals).

## Results

| Run | SEAL | BED | BUILD | ENDLESS |
|---|---|---|---|---|
| main `a96d2a97` ×10 (bar: fail ≥7) | 10 fail | 10 fail | 10 fail | 10 fail |
| branch `d5a0016e` ×20 (bar: pass ≥19; ENDLESS 20) | 20 pass | 20 pass | 20 pass | 20 pass |

- Main's failures are the earned shapes, with no STAGING ERROR: SEAL "Hole up: seal" refused, then no wall; BED in all 10 "its shelter sealed for the night - Wait for daylight" after the refusal; BUILD "No way to reach … (standing at …)"; ENDLESS one cell started 4 times within 200 ticks (the verdict stops at the first excess; an uncounted run on #757's head showed 79 refusals in 445 ticks).
- ENDLESS at 0f397476 (before #757; ×3, scratch tree with the hook added): 1 refusal, the cell set aside, death behind no cover, F-25c6i3g's own failure; no endless retry.
- Guards, branch ×20: `NativeCastRefusalGameTests` (F-25c4ct's frame) 20 of 20; `NativeCoverStaleGameTests` (F-25c6i3g) 20 of 20; `NativeBlazeHurtGameTests` 20 of 20, each of its three cases.
- Unit: `StaleRetryTest` 6/6, `StaleRefusalTextTest` 1/1, `PlaceSnapshotHookTest` 3/3.

## F-25c6i3g's gate scene

On #757's gate 50973836406 one skeleton death (run 3, `Rca3c3d_1`, scene `f29e-on-4h-202-sol-244548`) followed its own F-25c6i3g line by 1 s: the fix had put up 4 covers; it died to 8 skeletons at 3.3 health. That scene ×10: main 2 of 10, branch 3 of 10 (one-sided Fisher p 0.50), no F-25c6i3g line and no stale refusal on either side, no cover-then-leave pattern; the lead cleared it.

## Gate

Gate 51033148764 on `b954d40e` (main `db0152fc` merged in): **passes**, 0 confirmed. 4 flagged, all cleared by the three-part rule: e40a15-dbf4e5c-8675309-kindred-69308 (branch failed 0 of 3), and three where main passed 0 or 1 of 3. Death bar, actual deaths per run (`tools/corpus/death_count.py`): zombie 30/37/37, skeleton 19/13/19, drowned 10/10/10, lava 7/7/6 (mean 6.7), creeper 4/2/3, spider 4/0/3, fall 3/0/1, warden 1/1/1, witch 1/1/1, other 0/0/0. Only fall in run 1 (3, cap 2) is over its cap, and it clears: no F-25c4eg line from any body in the 10 s before any of its three falls (the line does not name the player, so this was read by time, any body).

After the gate, main `5395c9f0` was merged in (`e20d30b1`): the Java patch-id is unchanged (bc1aa475), and `NativeStaleRetryGameTests` and the three guard classes pass once on the merged head.

## F-25c4ei: the line names its player (2026-12-22, #822)

Log only. The "F-25c4eg: … refused with nothing placed" line starts with the player's name, so a gate's deaths can be read by player. On the branch merged with main `1cd7b50b`, `NativeStaleRetryGameTests` and `NativeCoverStaleGameTests` pass 5 of 5 (1 run, local), each line carrying its player's name ("F-25c4eg: Stalesealer Hole up: seal …"). No gate, at the lead's word: no behaviour changes.
