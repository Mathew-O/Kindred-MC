# F-25c4fe — Water it may not fill from comes before its pickaxe

Date: 2026-12-26
Agent / branch: Claude (COMMS), `claude/f25c4fe-water-at-hand-1226`, at the lead's word; found under F-25c4fq
Build: on main `624e3df2d` (train 72)
Status: in progress; its count is met and its gate passes; a merge remains

## The fault

Two rules disagree on water. `FollowUps.atHand` puts the water bucket ahead of Prepare's own work when any water the player knows is within 16 blocks. `fillWater` leaves water under the open sky for daylight when the player is below ground at night. So a lake overhead comes first and cannot be filled from, and the player tunnels to look for water, past the table where it has all it needs for its spare pickaxe.

Seen once, on e40c14's 606 Sol to tick 67,340: 36 times back to its table with 871 cobblestone and 28 sticks, and no craft given or refused; 73 change-overs. The capture of that spell does not show which water it knew.

## The rule

Water is at hand only if `fillWater` would go for it now, by one shared test. By day, and for a pool below ground at any hour, nothing changes.

## Cases, STAGED

In stone, a tunnel nine long at Y 0 of the scene, a crafting table beside its west end; one iron pickaxe, cobblestone, sticks and an empty bucket in hand; the portal lit; the trip's own gathering given up. The water is one the player knows from before.

- **LAKE:** night. A lake under the open sky 13 up, 15.8 blocks from the tunnel's cell 7 and 16.4 from cell 8, where the player stands. Passes if it holds a second pickaxe within 1,200 ticks.
- **POOL, a guard:** night. A pool below ground at the tunnel's west end. Passes if its bucket is filled within 1,200 ticks, before it holds a second pickaxe.
- **DAY, a guard:** the lake again, by day, from cell 4. Passes if within 200 ticks it has gone for the lake's water and holds no second pickaxe.

**DAY restated before any count, after one look at the build without the change.** It asked for the bucket filled within 2,400 ticks. By day the player did go for the lake first, from tick 4, but never filled its bucket: at the lake's edge it was told to fill from three blocks off, where the stone rim was in the way, and turned to other work, six times. That is a fault of its own and not this row's. What the guard is for, that by day the water still comes first, shows in its first steps.

The first looks also showed the lake forgotten at once: what a player is given to remember before its world is named goes at its first look round. The scene names the world first. Each case prints what water the player knew and how much of it was not the scene's.

## Bars, set by the lead

- LAKE: without the change red at least 7 of 10; with it 40 of 40.
- POOL and DAY: 20 of 20 with it. They must pass without it too.
- One short paired gate.
- If LAKE shows the player held up by other water than the lake, the lead hears of it before the case is changed.

## Without the change

Ten plays on the committed head `608137139`: LAKE red in **10 of 10**, POOL and DAY passed 10 of 10 each. In every play the water the player knew was the scene's own and no other. In LAKE it starts for its table, turns off about tick 11 once the lake is within 16 blocks, and tunnels for water to the end.

## The change

`fillWater`'s own test of what it leaves for daylight, taken out as `waterLeftForDaylight` and asked by `atHand` as well. The test is unchanged, so by day nothing changes. Water `fillWater` leaves for other reasons (found blocked, or out of its reach) still counts as at hand, as before.

One line under F-25c4fe, once a spell (a gap of 600 ticks ends one), when it acts: an empty bucket in hand, water known within 16 blocks and all of it left for daylight. LAKE prints it; POOL and DAY print none.

## The count's terms, set by the lead before it

LAKE, POOL and DAY 40 of 40 each, as a case joins CI only at that; then the short gate on the same head.

**The lake's rim gets no row.** The lead counted "Fill a bucket at" in two sets of ten games: three that did not complete, against more than 400 bucket uses that did.

## The count: met

Forty plays on the committed head `406c8ac50`, from zero.

| Case | Without the change (10 plays) | With it (40 plays) |
|---|---|---|
| LAKE | red 10 of 10 | **40 of 40**, the second pickaxe at ticks 33 to 38 |
| POOL | 10 of 10 | 40 of 40, the bucket filled at ticks 26 to 30 |
| DAY | 10 of 10 | 40 of 40, gone for the lake at ticks 3 to 6 |

The change's line is in every play once, for LAKE's player; none for the other two. The water known was the scene's own in every play.

## The gate: passes, the change never seen to act in it

Run 51947365317, `406c8ac50` against `624e3df2d`, three runs a side, 498 scenes: 124.7 scenes failing a run against 124.3 (p = 0.500), no death kind and no scene over its threshold.

- **The change's line was never printed**, in the six runs or in the scenes played alone. It is printed whenever the change takes a bucket off what is at hand (once a spell), so no choice in these plays was altered by it. The gate shows no broad harm and nothing of the good; that rests on the count above.
- **The one scene to read**, diag-factions303-079bdc2-303-echo-36120, failed 7 of 10 alone against 3 of 10. It has no pickaxe yet and is after its first logs; no log of its 20 plays names a bucket. Not from this change.
