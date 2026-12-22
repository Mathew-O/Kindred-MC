# F-25c4ep — Out of the water and straight back in

Date: 2026-12-22
Agent / branch: Claude, RUNNER 2 (claude/no-pickaxe-figure-1222), at the lead's word; found by REFACTOR's reading
Build: the trace is from main `6927f5d8`
Status: open; filed, no code

## What happens

Seed 31102026, e40c12r (runner), Kindred, near 161, 62, 75, ticks 3938 to 74176: 58 game minutes in and around one cove, with no
tool from start to end. **Two steps take turns, several times a second, each undoing the other:**

1. "Get out of the water: to dry ground", which walks it toward the bank;
2. "Gather logs for a table and a wooden pickaxe", either "Explore <direction> for logs" or "Climb toward the surface for logs:
   back the way it came", which walks it back into the water.

About two seconds from 15:51:20:

```text
161 62 76  Get out of the water: to dry ground
161 62 75  Gather logs ... - Explore east for logs
161 62 74  Get out of the water: to dry ground
163 63 73  Gather logs ... - Explore south for logs
163 62 73  Get out of the water: to dry ground
165 63 71  Gather logs ... - Explore north for logs
168 63 68  Gather logs ... - Climb toward the surface for logs: back the way it came
168 62 68  Get out of the water: to dry ground
```

- The first step was given 1,257 times to tick 76000 and held about 28% of the stay. The walk out works: at 15:51:21 it
  completed, on the ledge at 159, 63, 75. The next log step then left the ledge through the water.
- Nights took much of the rest ("wait for daylight before going up for logs").

## The bank

Sand cliffs 8 to 11 above the water on the west and north, and a sand ledge level with it (Y 62 to 63) on the west side. Higher
rock to the east. Kindred had 18 sand to place at tick 58340, and flint; it had never made a tool. The only way up it tried by hand
was a notch in the sand.

## How it differs from F-25c4eo

There the player never gets out: it is held at the top of a waterfall by one step. Here it gets out and a second step undoes it.

## Where the trace is

`claude/corpus-data-e40c12r-consoles-1222` at `0de0e4cb`, in `e40c12r/`: `e40c12r-6927f5d-31102026-console.txt.gz`; the snapshot
`snapshots/31102026-Kindred-58340/`; the ground `water-31102026/r.0.0.mca` (as the run left it: some of the ledge was dug by the player).

## Remaining

A fixture with criteria first: a player with no tool in such a cove is out, and stays out, within a bound. Then the change.
Nothing here was run natively.
