# Probe card: e40c16, and beside it the trial of F-25c4gt

**Read 2026-12-27.** The trial meets its three marks; arm A by itself does not pass. [The read](notes.md).

**Arm A's build was filled in before its first game (run 52068583141), arm B's before its own.** Written by Claude (RUNNER 2), 2026-12-27, from the lead's words of that day, before either arm plays. Marks are the lead's or the row's own page's, each set before these games. No mark moves once a game has started.

| | |
| --- | --- |
| **Arm A, e40c16** | main with train 80 (`498b50187`) and #1058: `7f304b2f627f5eb4f84787968f08e582f750fe96` |
| **Arm B, F-25c4gt's trial** | the same head and the trial's own lines, never to be merged: `a5357e58d14daa7d26ca34c6fe90c60845cf0ebd` (FACTIONS A). After a death no crossing without a shield and an iron chestplate, however long; first crossings, and the clocks of food, blocks, weapon and pickaxe, as today |
| Checked before the start | #1072 (F-25c4gg), #1081 (F-25c4ea1) and #1058 (F-25c6n26, n22) are in both; B is A and the trial's lines by diff |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309, the same in both: twenty games |
| Length, scenario | 288,000 ticks; `goal=dragon; ticks=288000; cap=24`, and in B `; holdkit=on`. No key |
| Played on | GitHub's runners, twenty jobs |
| Stop rule | none on results. A game cut short is no figure and is played again whole. **Void** if #1058's own CI goes red by its own code while they play (the lead). Nothing is read before all twenty are in. The arms start apart, A first (the lead): B's build came later |

**Known since, in both arms:** F-25c4ea3's fault. At a crossing held for food a player's own look for food never began. Its mend is in train 81 (the lead, 2026-12-27).

## The trial: B against A

Sums over the ten games of each arm.

| Mark | Built | Dropped |
| --- | --- | --- |
| Deaths, B of A | at most 75% | 90% or more |
| Portals lit in B | at least 8 of 10 | |
| Stuck minutes, four columns, B of A | at most 115% | |

- **Built needs all three.** Deaths between 75% and 90%: ten more games of each. Deaths at 75% or less with one of the other two missed: not built, and to the lead as it is.
- **The warning mark** (the lead, 2026-12-27, before the games): **games in which a player goes into the Nether again after a death, B against A** ([again.py](again.py)). Fewer than half of A's: the trial has bought its lives by staying at home, and it goes to the lead whatever the deaths say. Main-t74, main-t76 and e40c15 had 8 such games each, with 39, 22 and 24 crossings.
- **What it can't show:** ten games an arm move much by themselves. Between main-t74, main-t76 and e40c15 deaths were 98, 76 and 85, and stuck minutes 93, 110 and 82 a game.

**Told beside it, not judged:**
- **First, how long the kit is held** (the lead): from its gate's opening to "has both", and from "would have crossed", by the trial's own lines; and the lives in which it never had both. "Would have crossed" means that the kit's own clock ran out; the trip's food may still have held the player on main.
- Crossings, crossings ready ([kit-and-ready.md](../deaths-reached/kit-and-ready.md)), hours in the Nether, and deaths by world and life. **A fall in deaths from fewer hours in the Nether is told as that.**
- Seeds that entered the Nether at all, and seeds that went back after a death.

## Arm A by itself

**The exit table:** stuck under 24 minutes on 7 of 10 seeds, four columns as on [e40c15's card](../e40c15/card.md); deaths a game hour, median 0.5 or less; first iron pickaxe, median under 30 minutes; portals lit, 7 of 10. Beside main-t76 and e40c15.

| Row | The count | Its mark |
| --- | --- | --- |
| F-25c4gg, 1 | player nights with its line "passes its … over till day" that end in a death before tick 3,000 of the next day; base 4 of 80 | **too dear** from 4 of 20 nights, 5 of 30 or 40, 7 of 60: out. Under 20 nights: twenty games first |
| F-25c4gg, 2 | those nights that end at dawn with no pickaxe that mines iron | more than a quarter: to the lead |
| F-25c4gg, 3, and F-25c6k7c | chestplates made at Prepare after a death (`kit_plates.py`) | 5 or more done; 1 or fewer out, and k7c to the lead; between, twenty games |
| F-25c4gg, 4 | iron swords missing at the crossing | told |
| F-25c4ea1 | Nether deaths of players that went in under 18 food with nothing to eat; 18 in 28 games before | 1 or fewer: done. 4 or more: it comes back |
| F-25c4ea1 | climbs in the hold rested on their first pass (NETHER LAVA reads it) | 10 or more: a mend of its own |
| F-25c6n26, n22 | a player penned in its Nether portal: searches out of it "expanded 1, standing false", by game; 84 in e40c15, 82 of them on 606 | none set; told |
| Its own walk into lava or over an edge | deaths a Nether visit, read by hand as on [e40c15](../e40c15/notes.md), **both batches together** (1 certain and 3 open of 47 there) | 7.5% or fewer |
| F-25c4ff | walks after an animal that end and begin again on the spot; 138 spells in e40c14 | its page's |

B is not read for these marks: its rule changes the same step.

**Deaths expected.** By [the 161 deaths](../deaths-reached/README.md), F-25c4gg and F-25c4ea1 working wholly would leave e40c15's games with some 5 a game. The bar is two: arm A is not expected to meet it.

## Read with

`docs/evidence/eval/after-train/page.py`, `e40c15/{causes,counts}.py`, `deaths-reached/scripts/{reach,kit}.py`, `tools/eval/{unclocked_stays,kit_plates}.py`, all as they stand in arm A's build. For F-25c4gg's nights: [nights.py](nights.py), written before the games.
