# F-25c4fz — With no pickaxe and the makings of one in its pack, it goes on by hand

2026-12-26. Claude (STRONGHOLD), claude/f25c4fz-pickaxe-first-1226, at the lead's word. Found reading F-25c4fm's circle in e40c14. In review (#998): read by the lead, counted, its gate passed.

## What was seen

Three players of e40c14 went to and fro on the way to their portal, digging by hand, with a stone pickaxe in pieces in their packs. By the replays of their stuck spells:

| Player | Tick | In its pack | Made its pickaxe |
| --- | --- | --- | --- |
| 202 Sol | 128,560 | 2 logs, 17 sticks, 105 cobblestone | 172,998, once over its portal |
| 606 Kindred | 167,560 | 2 logs, 3 planks, 13 sticks, 185 cobblestone | 172,288 |
| 505 Echo | 141,120 | 1 log, 9 sticks, 344 cobblestone | 142,735 |

None picked up a log or plank in between.

## Why

**Giving up the *gathering* for a spare pickaxe also gives up *making* one.** F-25c6j5 ends the wait in Prepare for wood that is not to be had, by one flag for the rest of the trip. With it set, no step of Prepare makes a pickaxe, whatever the pack holds. 202 Sol's was set at 101,271 ("gathering for a spare pickaxe has
stalled; goes on without"), some 440 ticks before its circle began; 505 Echo's at 111,614 and 606 Kindred's at about 86,291. After that only the dig down to the portal asks for a pickaxe (F-25c6k6), and that only within twelve blocks across of it.

Without the flag the staged case passes on main: Prepare makes the pickaxe.

## The change

`StrongholdLeg.pickaxeFirst`, asked on the way to its portal before any walk, made way or climb: in the Overworld, on the ground, not in water, no pickaxe held, no mob after it within 16, and the pack makes a stone one (`DigBudget.makesOne`). The steps are Prepare's own (`makingsFor`); a walk, a gather or a block
to break is not taken. After it, its table back in hand, asked for 200 ticks at most. One line as it begins.

**Not covered:**
- A table it knows within 16 blocks and cannot reach counts as at hand, as it does in Prepare; it then makes none of its own. It says so once until it holds a pickaxe again (log only), so that the next batch shows whether it matters.
- The Nether, where the same flag stops the same making.

The flag itself stays as it is: opened, it would also make spares that nobody needs (the lead).

## Criteria, before any counted play

1. **MAKINGS** (STAGED): red at least 7 of 10 on the same head without the call; 40 of 40 with it: a pickaxe within 200 ticks, the table in its pack within 200 more.
2. **A PLANK SHORT** and **USES LEFT** (STAGED, guards): 40 of 40, so that they can join CI; the lead's bar for them was 20 of 20.
3. **202 Sol's own ground** (`Sol-128560`, brought in on a throwaway branch, not into the corpus), ten a side: without it no pickaxe in the scene's 3,600 ticks in at least 7; with it all ten have one within 800. The lead's first figure was 400, changed at the lead's word before any count, for the hole one wide: see below.
4. The classes x3; one short gate.

## Plays so far, not counted

- The three staged cases: 3 of 3, twice; the pickaxe made at tick 23 in the one looked at. Without the call MAKINGS red, 0 of 1, and the guards pass.
- `Sol-128560` without the call: no pickaxe, still in its spell after 3,600 ticks (1 play). With it: one made, out of the spell after 635 ticks (3 plays of 3).
- **Why 635:** it stands in a hole one wide, with no room for a table. Prepare makes the planks and the table, then two blocks are cleared by hand, some 150 ticks each, before the table can be set down. 

## The count, on `76af94cf` (51905070161, 2026-12-26)

| Criterion | Result | |
| --- | --- | --- |
| MAKINGS without the call | 0 of 10 | met |
| MAKINGS with it | 40 of 40 | met |
| A PLANK SHORT and USES LEFT with it | 40 of 40 each | met |
| `Sol-128560` without the call: no pickaxe in 3,600 ticks | 10 of 10 have none, all still in the spell | met |
| `Sol-128560` with it: one within 800 | 10 of 10, out of the spell after 632 to 637 ticks | met |
| The classes x3 | 895 of 897 | two reds, below |

**Both reds are one case that is known to fail on main:** `NativeClosedShelterGameTests.withNothingOnAStoneLedgeItDigsInUntilOneSideIsOpen` (F-22c186), once shot dead at tick 880, once not closed in within 1,200. Its player never says this change's line; it is in the Wood stage, with no portal.

**Its gate passed** (51912470196, on `a995cb0a` against main `69a580f0`): 130.7 failing scenes a run against 139.3, p 0.971. None of its lines was printed in any run, so it shows no harm and nothing of the change at work.

**The line about a table out of reach came falsely** and was mended after the count and the gate, log only: seen in CI on `c34621ad` (2026-12-26), where Unpicked said it for one pass as it set its own table down, and then made its pickaxe. It is now said only while no making is under way.
