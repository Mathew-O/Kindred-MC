# F-25c4di1i — The pit in the open begun only once standing still, ground cover in its own cell cleared first

Date: 2026-12-22
Agent / branch: Claude, LOOPS / `claude/pit-still-1222`, from F-25c4di1h's head `1f4f78e0` (PR #750), at the lead's word
Build: the criteria are committed first, before any run
Design parent: F-25c4di1h (its gate's two live causes)
Status: in progress: criteria committed; no runs yet.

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

None yet.
