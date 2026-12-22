# F-25c4di1k — A cover on the line to its bed's room is cleared first, not refused every tick

Date: 2026-12-22
Agent / branch: Claude, LOOPS / `claude/bed-cover-main-1222`, from main (`f2d3b442`; first stacked on F-25c4di1h's #750 at `ec1ab212`, moved at the lead's word), at the lead's word
Build: the criteria are committed first, before any run
Design parent: F-25c4di1 (its bed's room: F-25c4di1c, F-25c4di1d, F-25c4di1g)
Status: gated (2026-12-22); open until its live read: no corpus scene meets a cover on the line to its bed's room.

## Found

In F-25c4di1i's census of break refusals in the e40c10 and p11 consoles (e40c10 at `d21e944c`, ten seeds; p11 at
`308c4aea`, three), 1,226 of the 1,234 "native_break refused" lines come from one loop. It is p11, seed 303, Echo, about
00:00:15 to 00:00:33 console time:

> Echo native_break refused: Break target is out of reach or not visible: out of sight from -27, -53, 99: the line to its
> middle meets Block{minecraft:sculk_vein}[…east=true…] at -27, -52, 99 [Room for its bed at -26, -52, 99]

Sealed in for the night, it dug its bed's room east of its feet. The room's upper cell was behind a sculk vein in its own
head cell, on that cell's face, and "Room for its bed" was refused about once a tick for about 1,090 ticks. The server ran
about 61 ticks a second there: tick 60,000 at 23:56:39 and tick 72,000 at 23:59:57. The loop ended when inventory work
took over. No bed went down.

**The watchdog:** no stuck spell opened, because the loop was shorter than STUCK_TICKS (3,600). "Room for its bed" is
not a passive step, so a longer loop would be counted. A refusal loop is a waste of the player's time, not a hidden
spell, so no separate row is needed for it.

## The definition (stated before any run)

In vanilla a vein, lichen, vine or fern in front of a block is hit first and broken first. So: when a dig of its bed's
room is out of sight and the first block on the line from its eyes to the cell's middle is a cover a bare hand clears at
once, it clears that cover first, then digs the cell. The cover check reuses F-25c4bz's `clearableNow`: replaceable, no
fluid, hardness at most 0.2, in reach and in sight, its break allowed. The clear is by bare hand and keeps nothing.

It is not a looser sight check: the cell itself is still dug only when it is in sight. Otherwise nothing changes: a block
on the line that is not such a cover leaves the refusal as it is.

## The fixture: `NativeBedRoomCoverGameTests` (new, STAGED)

The torch test's pocket in `NativeBedPocketGameTests` (F-22c127): rock round it with no sky, its feet in a cell one wide
and two high, sealed, obsidian north, the bed's room dug east. Its bed, torches and stone tools are in its hotbar, there is
no home bed, the night is held and the portal goal is under way. One change: a cover in its head cell, on the east face
(the face of the room's upper cell, as 303 Echo's was). Two tests:
1. a sculk vein (`east=true`);
2. glow lichen (`east=true`).

**Staging check (latched):** the cover is in place at the start, and a "Room for its bed" step is given within the
watch. Otherwise the run fails "STAGING" and counts neither way.

**Pass:** its bed is down in its room within 600 ticks of night (the torch test's watch), alive.

**Fail:** no bed down by then.

**The numbers, stated before any run:**
- Main with F-25c4di1h (`ec1ab212`, plus the fixture only) ×10: each test must fail at least 7 of 10.
- The branch ×20: each test at least 19 of 20.
- **Co-measures:** NativeBedPocket, NativeBedRetry, NativeBedTakeUp, NativeWakeAtBed, NativeShelterSeal, NativeSnowSite,
  NativeNightShelter and NativePlaceGap, one run; all required tests pass.
- **Then one gate,** read on the death bar and the scene rule. Its marker: "F-25c4di1k: clears the <block> on the line to its
  bed's room at …".

## Results

**Not counted: the first main ×10.** Every run was marked "STAGING". The fixture's check read the action's last result,
which names only its phase, never the step, so it never saw "Room for its bed". The scene itself had reproduced: in
run 1, "Room for its bed at …" was refused behind the vein 1,382 times. The check was fixed to read the goal's own step
(`26f721e7`), with the criteria unchanged, and main was run again.

### Main with F-25c4di1h (`26f721e7`, the fixture only) ×10

| Test | Fails | Staging |
| --- | --- | --- |
| Sculk vein | 10 of 10 | 0 |
| Glow lichen | 10 of 10 | 0 |

Each run had about 2,700 to 2,760 refusals behind the covers (two tests a run): "Room for its bed" refused out of sight
about once a tick, the cover still there at the watch's end, and no bed down.

### Stopped, not counted: the branch at `1c7b5834` ×20, after 8 runs

Glow lichen passed 8 of 8; the sculk vein failed 8 of 8. The cover test required "replaceable", and in 1.21.1 a sculk vein
is not replaceable (its settings: `solid()`, `noCollision()`, strength 0.2), unlike glow lichen, a vine or a fern. So the
very block the census found was excluded. Fixed to "no collision, no fluid, hardness at most 0.2", then `clearableNow`.
In 2 trials both pass: the vein is cleared and the bed is down in 114 and 115 ticks, the lichen in 78 and 80. The ×20 runs
again from the fixed head, with the criteria unchanged.

### The branch at `07d745b9` ×20 (counted): 20 of 20 each

| Test | Passes | Bed down after (ticks) |
| --- | --- | --- |
| Sculk vein | 20 of 20 | 76 to 115 |
| Glow lichen | 20 of 20 | 76 to 111 |

Each run says "F-25c4di1k: … clears the <cover> on the line to its bed's room" once, then the room's cell is dug and the
bed goes down.

### Co-measures (`07d745b9`, one run)

NativeBedPocket, NativeBedRetry, NativeBedTakeUp, NativeWakeAtBed, NativeShelterSeal, NativeSnowSite, NativeNightShelter and
NativePlaceGap: all 17 required tests pass. No "F-25c4di1k" line appears in the run, so the change does not act in them.

### Moved onto main (the lead's word)

F-25c4di1k does not depend on F-25c4di1h's code, so it was moved off #750 so as not to wait on it. Its commits were
cherry-picked onto main `f2d3b442`, on `claude/bed-cover-main-1222`; the stacked branch `claude/bed-cover-1222` is left
as it was. The code's -U0 patch-id (main source and the fixture class) is the same both ways, `2d15ddfd`, so main ×10
(10 of 10 fail each) and the branch ×20 (20 of 20 each) stand. The stacked gate (50974426857) was cancelled: it gated
F-25c4di1h's code too. The co-measures and the gate are run again on the main-based head.

### Co-measures on the main-based head (`d649f3f3`, one run)

The 8 classes and `NativeBedRoomCoverGameTests`: all 19 required tests pass. The only "F-25c4di1k" lines are its own two
tests'.

## Corpus gate (run 50976000222, on `99a1e9bc`; baseline `33e90117`)

The gate's own verdict passes: 2 flagged (e40a15-dbf4e5c-303-kindred-17203, e40a20-79a9aad-8675309-kindred-130860), both
cleared (the branch failed 0 of 3 alone, main passed 3 of 3), 0 confirmed.

**Death bar, actual counts (runs 1, 2, 3):**
- Within cap: zombie 36/28/34, drowned 10/9/10, spider 2/0/1, creeper 3/2/3, warden 1, witch 1, fall 1/2/1. Lava 6/7/6,
  mean 6.33.
- **Skeleton 25 in run 2 (cap 22) and other 3 in run 2 (cap 1):** cleared on the marker rule. The change acted in no
  scene (no "F-25c4di1k" line in any run), so no over-cap death is a marked body's.

**Reading:** the death bar passes, 0 confirmed. The change acts in no corpus scene, so its live gain is read in a later
ladder run's consoles, against the census's loop.
