# F-25c4fl — Echo's pocket: shut in a small air pocket under water with the makings of a pickaxe

Open 2026-12-23. Filed by Claude (STRONGHOLD), at the lead's word. No code.

## What was seen

Three corpus scenes, one place: world 202's Echo (`e40a20-79a9aad-202-echo-134060`, `-138700`, `-143360`). It stands in an air pocket; the next air is some 11 blocks along a flooded way and
6 to 8 up, round a bend it has not seen past. Each scene alone, ten a side, out of its 8 blocks at all, late counted:

| main `8fbcdc30` | `7cf60103` | `bf278b49` (it turns back, [F-25c4eo](F-25c4eo.md)) |
| --- | --- | --- |
| 0 of 30 | 6 of 30 | 0 of 30 |

- **On `7cf60103` and `bf278b49` alike** the start check refuses the swim at the mouth, 12 to 22 times a run, and it waits: "no way out yet, head out and looking".
- **Now and then** the dry ground it picks is near enough to pass that check. `7cf60103` then swims through blind and is out in about two seconds of the console's time. `bf278b49` turns back at 12 to 13 counted
  blocks with 210 to 218 of its 300 ticks left, one-sided p 0.012 for the difference.

## Part 1: how the way back is measured

`AirMemory.blocks` adds the steps along each axis, so a diagonal step counts 2 where it is about 1.4. Echo was charged 12 to 13 blocks for a way of some 9. By true length it swam at 9.3 to 9.7 ticks a block.

| Swim | Ticks a block | From |
| --- | --- | --- |
| Level, going out | 10.0 (slowest 11.4) | 30 runs of TOO LONG, read every 10 ticks |
| Level, going back | 11.4 | the same 30 |
| Down | 5.0 (slowest 6.7) | 40 runs of ROUND THE CORNER |
| Up | not measured apart | |

So the 12 ticks a block is about right for a level swim, and the measuring is what to mend. The 60 kept stay. A change here means the diving counts again from zero.

## Part 2: the pocket itself

Its bag (`-138700`): a crafting table, **7 oak logs**, a shield. Enough for a wooden pickaxe. Stone comes away by hand too, slowly, and it had minutes. Not read yet: why the way out without a walk
(`outWithoutAWalk`) finds nothing to stand on and nothing to dig there.

## Part 3: under water already, the start check refuses it

505's Sol (`f29e-on-4h-505-sol-40984`) begins the scene under water. In the one drowning read on `bf278b49`, the check refused two swims to dry ground for breath, a third way made no headway for some three
seconds, and it drowned where it was. Staying is no safer there. Drowned, ten a side: main 10, `7cf60103` 5, `bf278b49` 3.

## Order of work (the lead's)

1. **Part 2, the pocket:** a pickaxe's worth of logs in the bag of a player that waits to the end. Read why it waits.
2. **Part 1, the measuring:** a diagonal as 1.4; ten ticks a block out and eleven and a half back in place of twelve; the 60 kept as they are. Shown on the 202 scenes against 6 of 30.
3. **Part 3, the start check:** its eyes in water and no air where it is, the best way there is gets taken, long or not. Only a player that can breathe where it stands may refuse a swim.

Each with its own case, its criteria before any run. **No number may let it swim blind again:** a way out has to be seen, as now.
