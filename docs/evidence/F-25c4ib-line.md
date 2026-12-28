# F-25c4ib, part 1: a climb with no step to give says why

Date: 2026-12-28
Agent / branch: Claude, CI SPEED (claude/f25c4ib-climb-says-why-1228), at the lead's word; the row and its read are REFACTOR's
Build: main `a7ef2cc3d` with this branch's change
Status: built; log only, no gate

In e40c20 three players stopped amid a climb for some 1,780 ticks, and nothing said why ([food-into-the-nether](eval/food-into-the-nether/README.md), last section). The line, once a place and not again there within 1,200 ticks:

`NAME digs (diagnostic): climb: no step from X, Y, Z [LABEL], N pickaxe(s): WHY; WHY; ... (F-25c4ib)`

`N pickaxe(s)` is `no pickaxe` without one. What follows is in the order the climb asks: the pillar by hand, then each side, then the other ways out. A side begins with its name.

| Word | The rule |
|---|---|
| `NORTH nothing to climb onto at` cell | that side is open; the cell is the empty one |
| `its landing refused before,` / `a portal at` cell | a walk there was refused, or it is a portal's foot |
| `set aside` cell | a block given up on, or kept from digs (its frame's) |
| `water by` / `liquid by` cell | `water by`: water over it or beside it (lava may be there as well); `liquid by`: lava, or another liquid, with no such water seen |
| `the island's edge` cell | over the void |
| `sand or gravel on` cell | it would come down on the player |
| `can't be broken from here, by tool or hand,` cell | no tool for it, out of reach or sight, or not allowed |
| `sand or gravel over its landing, on a block it may not dig,` cell | the same, up there |
| `no pillar by hand,` then one of: `a pickaxe held or no block to spare`; `off the ground`; `its head room shut`; `liquid by its head room`; `its head room open to a side`; `in a liquid`; `something falling over it`; `refused twice here`; `no side to dig by hand` | the pillar on a block of its own (F-25c4hg). Nothing is said where a side can be had without digging by hand: there the stair is tried |
| `no block for a pillar up the hole over it`; `no block for a pillar` | |
| `no hole over it`; `no pocket beside it`; `no pillar beside the water` | the ways aside gave nothing |
| `no way along under the water`; `the water too wide to go along under`; `no way along under the lake's edge` | |
| `no wall within four to go to`; `the walk to its wall refused before`; `no way up found before by the wall at` cell; `just stepped aside from the wall at` cell; `just out from under the water by the wall at` cell | |

- **The words are written where the rule refuses,** in `Digger.climb`; the conditions joined by "or" are asked one by one in the same order to know which it was. Nothing reads them, no choice changes. Where it was said lately nothing is written at all.
- **It isn't "no way out":** after an empty climb the caller may still give a walk back or a pillar.
- **JUnit,** `DiggerTest`, four cases: shut on every side, said once in 50 asks, again after 1,200 ticks; the word is that of the rule that refused; a climb is the same told or not told; and 4,000 random places, three asks each, where every question put to the body and the world, with its answer, is written down: told and not told the list is the same, in the same order. Among them are players with and without a pickaxe, a block for the pillar by hand, and two pillars refused; every word of that pillar is met but `something falling over it`, which these places do not have. The same 4,000 were also played once against main's `Digger`: the same steps, the same questions (that copy is not in the branch). A first draft asked one more look, whether a liquid was water only; the case fails on it, and it is gone.
