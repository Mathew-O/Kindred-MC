# F-25c4fr — Two things made ready never share one hotbar slot

Date: 2026-12-23
Agent / branch: Claude, CI SPEED (claude/ci-speed-1223-hotbar-slots), at the lead's word; found by COMMS (e40c14's one-offs, group E)
Build: main `5b54557e` and this change
Status: counted, every bar met; its gate and CI to come

## The finding

In e40c14 a player digging gravel over for flint readied its crafting table and its gravel by turns in one hotbar slot.
Counted again from the consoles (one finished "Ready X" followed within a few lines by "Ready Y"):

| Player | Pair | Turns in the whole console |
| --- | --- | --- |
| 606 Sol, from tick 9,260 | crafting table, gravel | 1,077 |
| 8675309 Sol, from tick 12,620 | crafting table, gravel | 538 |
| 20261030 Sol, near tick 266,082 | crafting table, furnace | 135 |

**Why.** Both are wanted "on the way". The table is readied, and where it stands has no room for it, so the next errand,
flint, readies the gravel. `PortalRunCampaign.handSlot` gives a block to the same slot each time: with no slot empty or
holding a loose thing, "the last block, while another block stays". The gravel puts the table back in the backpack, the
table is readied again before its room is looked at, and so on. F-25c4dk cured the same for a torch and a block, but only
where no slot at all could be given up.

## The rule (the lead's)

A thing made ready goes into an empty hotbar slot, or one the running errand does not need. The errand's own two things never
share one. If every slot is needed, the one used longest ago goes. A sword, or a tool in use, is never put away.

In this change "needed" is: made ready within the last 600 ticks and still on the hotbar. The choice, in order:

1. an empty slot;
2. one holding nothing kept to hand and nothing needed;
3. a block not needed, while another block stays;
4. of what is left and not needed, the one used longest ago: tools and the like first, then a torch, the last block or the only
   food, and last the only water bucket (in the Nether, where water does not stay poured, the bucket goes first);
5. with everything needed, the one made ready longest ago.

A sword, the only sword or axe, and the tool in the player's hand are left out of all five; only a hotbar of nothing else gives
one up.

**The water bucket and the food (the lead's addition, before the count was run).** "Used longest ago" is nearly always the
water bucket, and a fall is broken with water only from the hotbar (E-07d). Main gave up slot 8 whatever it held, so it lost
the bucket now and then; the first form of this change would have nearly every time. The only food on the hotbar: a meal while
hurt readies itself from the bag (`PlayerRuntime`), but a meal eaten to outlast a fire is taken from the hotbar alone (F-25c6n5),
and so is a rescue plan's. So it goes with the torch and the last block, not with the tools.

**Left as it is:** the meal's own swap and `NativeBreakAction`'s choose their slot by rules of their own, and may still take the
bucket's: filed with what else keeps the bucket in the bag as [F-25c4fs](F-25c4fs.md).

## Bars, fixed before any run

- **Units** for the choice: each of the five, a sword and a tool in hand never put away, and (added before the count) the only
  water bucket last in the Overworld and first in the Nether.
- **One case,** `NativeHotbarSwapGameTests`: a full hotbar, table and gravel carried, both wanted on the way, no room for
  the table where it stands. Main: at least 7 of 10 circle, that is, more than 5 changes between the same two. This
  change: 40 of 40 with the flint had and no more than 5 changes.
- **The case that stands** (F-25c4dk's torch and block) still passes, 40 of 40 with it.
- **A gate** if any corpus scene reaches a choice that differs from main's; the code logs each one ("F-25c4fr"). One gate.

## Results

**On one machine, before the count (`8a06a338`; not counted):** the case on main's `PortalRunCampaign` circled 3 of 3, 404 to
408 turns in 2,400 ticks. With the change it had its flint by tick 88 with one turn, and F-25c4dk's case passed beside it, 1 of 1.

**The case's goal is the End portal's,** not the portal's as first tried: flint and a bow for later are wanted on the way only by a
goal past the Nether portal. The two tries before that, a goal that wanted neither and one the fixture refuses, are not counted.

**The count: every bar met** (`cfc758ca8`, run 51333267889 on GitHub's runners; main's side is the same commit with `5b54557e`'s `PortalRunCampaign`).

| | Main ×10 | This change ×40 | Bar |
| --- | --- | --- | --- |
| Table and gravel: circled, more than 5 turns | **10** | 0 | main at least 7 |
| Table and gravel: flint had | 0 | **40** | 40 |
| F-25c4dk's block and torch | 10 | **40** | 40 |

Main took 403 to 406 turns in 2,400 ticks, to the end. With the change it was one turn each time, with flint by tick 84 to 92.
A first count, begun on `8a06a338` (run 51332684416), was cancelled for the bucket's rule before any result was read; this one began from zero.

**Its gate is one with F-25c4fs's:** see [there](F-25c4fs.md). Run 51354710176.

**A gate is needed.** In two of main's whole corpus runs (gate 51255227068) 95 to 98 players readied something, and 4 to 8 readied two different
things within 30 seconds. None took turns there. It follows the count, if that meets its bars.
