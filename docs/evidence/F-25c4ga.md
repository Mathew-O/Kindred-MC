# F-25c4ga — A cast's step closer goes to and fro between stands that see nothing

Date: 2026-12-26
Agent / branch: Claude (REFACTOR), `claude/f25c4ga-cast-stands-1226`, on main `241d95675`, at the lead's word
Status: counted, every bar met. The gate, one with F-25c6k32 and F-25c6l2a, and CI are to come.

## The fault

303 Kindred on main-t72c (`624e3df2d`, run 51928218500) stepped closer to its portal's frame 712 times, from about tick 86,500 to 97,920, with a bucket of lava and one of water in hand and five blocks of the frame cast.

- **What it wanted:** a sculk vein cleared from a cell behind the frame, where the mould for a later cell's water goes.
- **None of the places it can stand in front sees that vein.** `within` finds it in reach, has nothing to do for it, and asks `stepCloser` for another stand. `stepCloser` passes over the one it stands on and those a pour has failed from (`castFailedStands`), and gives the next. From there the same, and the first is free again.
- **Each walk completes,** so nothing counts as failed.

No pour is refused here, as I had read it at first from the code. The stands fail for a mould's cell, before any pour.

## The change

A stand it has stood on, in reach, with nothing to do for that cell, is remembered for that cell, and `stepCloser` doesn't go back to it for that cell. With every stand tried, the mould's cell is left, as the code already does when it can't be cleared, and the cast goes on. The memory goes with any cast step that changes the ground: a pour, a refill, a block cleared or placed for the cast. So two bad stands and a good cast between them cost one round again, and no more.

## The case, STAGED

`NativeCastStandsGameTests`: the recording of 303 Kindred at tick 90,080, its ground, bag and memory. The hour is held and stone lies under the recorded ground. It passes once one more block of the frame is cast, alive, within 1,200 ticks.

| | Casts on | Steps closer |
|---|---|---|
| Main, counted | 0 of 10 | 160 to 172 a play |
| With it, counted (`977d73cca`) | **40 of 40**, after 20 to 45 ticks | 2 a play, once 1 |

The cast's classes, thirteen of them with this one: three times, no failure.

## Not in it: a second circle (F-25c4gb)

8675309 Sol made 449 steps closer on the same batch, ticks 42,000 to 51,000. There "step closer" and "Cast: dig along to the frame: advance" take turns. Its recording at tick 51,080:

| | Plays | Still circling |
|---|---|---|
| Main | 2 | 2 |
| With this change | 2 | 1 |
| With the lead's further mend: on a stand, the cell in reach and nothing to do for it from any, nothing is given instead of the dig along | 4 | 1, with 123 steps closer |

The further mend isn't enough for 40 of 40, so it is left out and the circle has a row of its own.
