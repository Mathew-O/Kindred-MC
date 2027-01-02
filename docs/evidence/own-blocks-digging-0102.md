# F-22c250a: a player breaks what it built

2027-01-02, World & Social. A case and a read of the code at `7ae3df2b`; nothing mended.

## The case

`NativeClosedPenStandsGameTests`: the ranch builds its 7x7 pen with no animal about and ends; the player's goal goes on and digs. In 3 of 3 local runs on main the goal asks to break a fence of that pen (`native_break`, `oak_fence`); in 1 of 3 the fence is gone within the watched 400 ticks. Not counted on Actions.

## Is it the pen alone?

**By reading, no.** The goal's digging consults no record of what the player built. The campaign knows its own crafting tables (`placedWorkstation`) and what it has set aside for a while; bases, halls, pens and plots are recorded by the runtime and never handed to it. `mayWork` asks only the world's and a faction's rule. **Not shown:** that a house wall or a store's room is in fact broken in play; only the pen has a case.

## Why this stops at the page

A rule that covers what the player knows it built needs: one set of built cells, kept up from the build records of every kind and over a restart, and consulted wherever a block is chosen for breaking (`mayWork` is called from some two dozen places, and not every chooser goes through one gate). That is more than an hour's work, so it waits for the lead's word. A rule for the pen's cells alone would be small, and would test fences.
