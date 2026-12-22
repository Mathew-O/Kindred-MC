# F-25c4di1i — The pit in the open begun only once standing still, ground cover in its own cell cleared first

Date: 2026-12-22
Agent / branch: Claude, LOOPS / `claude/pit-still-1222`, from F-25c4di1h's head `1f4f78e0` (PR #750), at the lead's word
Build: the criteria are committed first, before any run
Design parent: F-25c4di1h (its gate's two live causes)
Status: closed 2026-12-22, not shipped (the lead's ruling). The code stays on `claude/pit-still-1222` (`06437990`), unmerged.

## Why

In F-25c4di1h's gate (run 50949479417), 8 pits were begun and all 8 were given up: none was capped, none died. Two
causes, neither of which its staged fixture can show (its player stands still at its cell's middle, on bare grass):
- **6 were begun while it was still moving.** It left its own column 5 to 40 ticks later ("out of its column").
- **2 had their first dig refused for sight:** "the line to its middle meets Block{minecraft:snow}[layers=1]", and
  "… meets Block{minecraft:fern}". Ground cover in its own cell hid the block under it.

## The definition (stated before any run)

As F-25c4di1h, with two changes:
- **Begun only once standing still:** settled in its cell (its horizontal speed under a small bound and its body inside its
  own column). If it is still moving, it stops first (a step to its cell's middle), then begins.
- **Ground cover in its own cell is cleared before the dig:** a snow layer, a fern, grass and the like, by hand. Each is one
  "Hole up: clear …" step, labelled as a hole-up step.

Everything else is unchanged from F-25c4di1h: R = 12.6, the ground seen as it is laid open, the give-ups and their lines,
and the hole-up's end. Earned only: its own hand, its own dug block. Perception only.

## The fixture: two new cases in `NativeWakeInTheOpenGameTests` (STAGED)

Both are F-25c4di1h's scene (a grass field, night held at 18000, difficulty normal, the player as if just woken with
nothing, the End goal, two zombies and a skeleton 14 off, set down 40 ticks into the goal, target kept), with one change
each:
1. **Still moving:** from the tick the mobs are set down, for 10 ticks, the player's speed is set to 0.2 blocks a tick
   along X (about two blocks of walking). The 10 ticks are fixed in the fixture's commit, before any run.
2. **Ground cover:** its own cell, and every cell of the field, holds the cover. There are two variants, run as two tests:
   - (a) a snow layer (`snow`, layers 1) over the grass;
   - (b) a fern in the player's own cell and on the grass round it.

The staging check, pass and fail are F-25c4di1h's: within 200 ticks of the mobs' coming, one is within 8 and after it,
or "STAGING" (counts neither way); pass alive 4,000 ticks after they came; fail on its death.

**The numbers, stated before any run:**
- Main with F-25c4di1h (`1f4f78e0`, the base, plus the fixture only) ×10: **each of the three new tests** must fail at
  least 7 of 10, or that case is not shown and goes back to the lead.
- The branch ×20: each of the three new tests at least 19 of 20.
- F-25c4di1h's own test at least 19 of 20 on the branch (the old case stays green).

**Co-measures:** F-25c4di1h's 12 classes, one run, all required tests pass.

**Then one gate,** reported per pit as before: begun, capped, given up and why, died in a pit, and "no pit, as before".

**The lead's stop condition:** if this gate still shows pits almost never held live, iteration stops here, with no
F-25c4di1j. Night deaths go to the e40c11 death classification for a different approach.

## Results

### Main with F-25c4di1h (`1b05d972`, the fixture only) ×10

| Test | Fails | Reading |
| --- | --- | --- |
| Snow layer | 10 of 10 | Shown |
| Fern | 10 of 10 | Shown |
| Still moving | 2 of 10 | **Not shown** (under 7), so it goes back to the lead, as the criteria say. Not restaged. |
| F-25c4di1h's plain case | 0 of 10 (passes) | Unchanged |

No run was a staging failure.

### The branch's change, trials before any count (×4: 2 at the first try, 2 after a fix)

- **Snow, 0 of 4.** Clearing the snow layer in its own cell is refused: "No owned tool can harvest minecraft:snow". This
  was the slice's own error, found after: the clear asked to collect (`collect` defaults to true, and leaving it out in the
  second pair changed nothing), and the break action refuses only a collecting break of a block a hand cannot harvest. The
  pit is then given up at once, as F-25c4di1h's rule says, and it dies as main does.
- **Fern, 0 of 4.** The fern is cleared and the pit dug three down, but it dies in it, not capped, 234 to 243 ticks after
  beginning. At the cap step all three mobs were within 8 and the pit gave way to the fight. Under the cover the night's
  dig-in did not run first (its plan was "wait for daylight" from the scene's start), so the pit began from the surface,
  a step deeper than the plain case's start on its stair. With the clear, it takes longer, and the zombies reach the rim
  before the cap.
- **Still moving, 1 of 4.** It stops in its cell ("Hole up: stop in its cell"), begins, and in 3 of 4 dies in the pit,
  not capped. Main with F-25c4di1h passed this case 8 of 10.
- **F-25c4di1h's plain case:** 4 of 4 pass.

The counts were not run: the trials are far from 19 of 20. The work is at `claude/pit-still-1222` for audit.

## Closed, not shipped (the lead's ruling, 2026-12-22)

**Why it stops:** the race with R = 12.6. R was derived for F-25c4di1h's pit, about 96 ticks from beginning to cap, against
a zombie's walk of about 0.1165 blocks a tick and its reach. That leaves a zombie that starts 14 off about 2.8 off at the
cap, already thin. Each extra step this slice adds (stopping first, clearing the cover, starting from the surface rather
than from its night stair) lengthens the time to the cap, and the zombie reaches the rim first. That was 3 of the 4 fern
and moving deaths' shape. The snow case did not start at all, but that was this slice's own error, not the break action's. Its clear asked
to collect (the native break's `collect` defaults to true when the step does not name it), and `NativeBreakAction`
refuses "No owned tool can harvest" only for a break that collects. A bare-hand clear that keeps nothing is allowed, as
F-25c4bz's `clearableNow` clears snow layers. The "fix" tried in the second pair left `collect` out, which changed
nothing. With the clear corrected, the snow case would take the fern's extra step, which lost the race 4 of 4.

**A different bound or shelter goes to the e40c11 death classification,** not to an F-25c4di1j. F-25c4di1h lands alone
(#750). No break-action row is filed: a census of "No owned tool can harvest" in e40c10's ten consoles and p11's three
found 0 lines, and the refusal applies only to a break that collects (see above).
