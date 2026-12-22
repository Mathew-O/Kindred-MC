# F-25c4eo — Held at the top of a waterfall

Date: 2026-12-22
Agent / branch: Claude, RUNNER 2 (claude/no-pickaxe-figure-1222), at the lead's word
Build: the traces are from main `6927f5d8`
Status: open; filed, no code

## What happens

Seed 202, two separate runs of the same build, the same cell both times: **-94, 36, 46**.

| Run | Player | Ticks | How it ended |
| --- | --- | --- | --- |
| e40c12, container | Kindred | 36520 to 94623 (48 game minutes) | shot by a skeleton there |
| e40c12r, runner | Echo | about 243000 to 273716 (26 game minutes) | killed by a spider there |

Echo's whole stay round that shaft was 51 game minutes (ticks 212286 to 273716), half of it on this step.

- The step is "Get out of the water: to dry ground" throughout. Its targets are dry cells 13 to 15 below, at Y 21 to 23
  (-87, 21, 44; -92, 23, 45; -91, 23, 45; -90, 22, 45 and others, in turn).
- Each walk logs "stuck count 1 at -94, 36, 46 (no progress) (F-22c131)" and on, about every 80 ticks, then ends "Route to … is
  blocked" or "no progress after 0 local recoveries". The next is given at once.
- Kindred came to it on a walk "Back to where it saw iron ore at -100, 47, 40", which ended "In deep water; up for air first".
- Digging and walking there are not otherwise refused; no other step is offered while the water step holds.

## The ground

Both kept worlds agree. The slice at z = 46, x from -99 to -87; W is a source, w a flowing or falling cell, # rock:

```text
        -99 -98 -97 -96 -95 -94 -93
  Y 38   .   .   .   .   .   .   #
  Y 37   .   .   .   .   .   w   #     the spring is at -94, 37, 47 (z = 47)
  Y 36   .   .   .   .   .   w   #     <- the player
   ...   .   .   .   .   .   w   #     13 more cells of falling water
  Y 23   .   #   #   .   .   w   #
  Y 22   #   #   #   w   w   w   #
  Y 21   #   #   #   #   #   #   #
```

At z = 45, beside the fall, every cell from Y 23 up to at least Y 40 is air.

## The banks, and what each player had to place

| Case | The bank | To place | Tool |
| --- | --- | --- | --- |
| 202 Kindred, container | none at its height: rock to the east and south, open air to the west and north; the floor 13 to 15 below | cobblestone 100, gravel 23 (in its hands at its death there) | two stone pickaxes, a wooden one |
| 202 Echo, runner | the same cell | cobbled deepslate 57, dirt 27, gravel 7 (at its death there) | none seen |
| 31102026 Kindred, runner | sand cliffs 8 to 11 above the water, and a sand ledge level with it (Y 62 to 63) on the west side | sand 18 (tick 58340) | none, ever |

## The second shape: out of the water and straight back in

Added 2026-12-22 at the lead's word, from REFACTOR's reading. Seed 31102026, e40c12r, Kindred, near 161, 62, 75, ticks 3938 to
74176 (58 game minutes in and around the cove). It is **not** the waterfall's shape: the walk out works, and a second step undoes it.

At 15:51:20 to 15:51:22, about two seconds, the goal went back and forth some thirty times:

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

- "Get out of the water: to dry ground" was given 1,257 times to tick 76000. At 15:51:21 it completed, on the ledge at 159, 63, 75.
- Then "Climb toward the surface for logs: back the way it came" and "Explore ... for logs" walk back through the water.
- The way up it tried by hand was a notch in the sand cliff.

A bank and not a waterfall, so it may be a different fault: whoever takes the row can split it.

## What is not known

Whether the body keeps itself afloat (a swimmer at the top of a fall rises), or the route down is one it cannot follow. The
fixture should show which.

## Where the traces are

- Container: `claude/corpus-data-e40c12-consoles-1222`, `e40c12/e40c12-6927f5d-202-console.txt.gz`.
- Runner: `claude/corpus-data-e40c12r-consoles-1222` at `fdda545e`, `e40c12r/e40c12r-6927f5d-202-console.txt.gz`; the ground
  `e40c12r/portal-doorstep/202/r.-1.0.mca` (the same region holds both places).

- The second shape: the same branch and folder, `e40c12r-6927f5d-31102026-console.txt.gz`; the ground `e40c12r/water-31102026/r.0.0.mca`
  (as the run left it: some of the ledge was dug by the player).
- Snapshots: `e40c12r/snapshots/`.

## Remaining

A fixture with criteria first, then the cause, then the change. Nothing here was run natively.
