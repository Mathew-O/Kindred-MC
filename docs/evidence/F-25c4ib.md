# F-25c4ib: a last resort for a player that no longer moves

Date: 2026-12-28
Agent / branch: Claude (REFACTOR), claude/f25c4ib-last-resort-1228, at the lead's word
Status: **read, with an outline for the lead. No code, nothing played.**

Read over the sixty full games since e40c16: e40c16 and its second arm, e40c17, 18, 19, 20.

## In short

- **31 places held a player for ten stuck minutes or more: 1,754 minutes.** 13 of them to the end of the game, one till it died.
- **Four of the 31 are players the game had lost** (F-22c233, F-22c265, F-22c268): 543 minutes. They had left the server. No rule for a player that stands helps them.
- **The other 27: 1,212 minutes.** Nine never got out.
- **Water holds two thirds of it:** eleven of the 27, 795 minutes. In front of nearly all of them the way is one or two blocks of digging and a short swim, and every rule but F-25c4eo6 refuses to dig beside water.
- **Every one of the 21 whose ground was kept had a way out of its place with what it carried,** and none needed lava. That is by the kept ground, read whole: more than the player knew.
- **A clock at ten minutes would have had 942 minutes left to save,** 16 a game over the sixty, 48 a game in e40c20.

## What was counted

A stay: within 8 blocks of where it began, without dying, and ten or more of its minutes stuck by one of the four columns of `unclocked_stays.py`. Stays of one player within 14 blocks of each other are one place. 505 Echo's 89 minutes in e40c20 are not here: it went to and fro over more than 8 blocks (F-25c4hr's kind).

## The twenty longest that were in the game

"Way out" is the offline search on the kept ground: the least digging to 12 blocks off, or 4 or more up at the top of the kept box. "Dry" digs beside no water, "wet" may. All with blocks in the bag unless said.

| | Player | Min | To the end | What refuses | Had | Way out |
|---|---|---|---|---|---|---|
| 1 | c20 31102026 Sol | 170.5 | yes | a room of its own blocks in the sea, Y 19: "to the wall" refused 9,150 times, "up for air" between | 20 health, stone pickaxe | dry 4 |
| 2 | c20 8675309 Kindred | 155.9 | yes | water beside the cell over its head; its own pillar's block shuts its way down | 2.5 health, no pickaxe | dry 8, **wet 2** |
| 3 | c16 505 Echo | 150.8 | yes | digs a cell under the sea by hand and fills it again, 400 times | 5 health, no pickaxe | dry 2, level; up: wet |
| 4 | c20 404 Echo | 102.0 | yes | its middle over lava, on the edge of a moss block: "step up" and "try elsewhere" are given again and again, and it doesn't move | 10.3 health, pickaxe | **walk, 13 steps** |
| 5 | c16b 8675309 Kindred | 90.1 | yes | "out from under the water": advances, fills, steps aside, by turns | 2.6 health, no pickaxe | dry 9, **wet 1** |
| 6 | c19 8675309 Echo | 66.2 | out | turns back in its flooded shaft with no air seen ahead, 13 blocks from the last and 213 of 300 breath left, 280 times | 20 health, pickaxe | dry 14, **wet 1** |
| 7 | c20 101 Sol | 49.7 | out | the Nether, portal 95 to 102 off: "no walkable route", "look round", by turns | no pickaxe | not kept |
| 8 | c19 606 Sol | 47.8 | yes | held behind its wall by what it doesn't see | no pickaxe | not kept |
| 9 | c19 20261030 Echo | 45.1 | out | to the lava through a pond and "to dry ground" again, 300 times | 10 health, food 0, pickaxe | dry 1 to 6 |
| 10 | c16 303 Kindred | 42.5 | yes | "up for air first" cancels the walk to its portal; then "to dry ground" | 20 health, no pickaxe | dry 11, **wet 1** |
| 11 | c20 404 Sol | 34.0 | died | behind its wall and its seal by turns | 6 health, pickaxe | dry 2 to 5 |
| 12 | c16b 202 Kindred | 30.0 | yes | on a fortress: no walk down from its level (F-25c6n10), nothing to dig or build with | 20 health, 1 block, no pickaxe | dry 2 |
| 13 | c16b 101 Sol | 25.9 | yes | "to the wall", its way back, "to dry ground", by turns | 20 health, no pickaxe | **wet 0** |
| 14 | c17 606 Echo | 23.2 | out | behind its wall, then seals its climb and digs it again | 1 health, no pickaxe by then | dry 12 |
| 15 | c20 606 Kindred | 20.9 | out | in a pool under open sky: dives for its way to the portal, up for air, 180 times | 20 health, pickaxe | dry 3, wet 1 |
| 16 | c17 505 Sol | 18.0 | out | "out of the hoglin's reach: pillar up", nothing solid underfoot, 28,201 times (F-25c4ef) | 20 health, pickaxe | **walk, 13 steps** |
| 17 | c16 101 Sol | 15.5 | out | "to dry ground" in a flooded cave under the sea | 20 health, pickaxe | dry 5, **wet 0** |
| 18 | c20 505 Sol | 15.1 | out | digs in for the night, "closer in", for ten minutes | | not kept |
| 19 | c16b 303 Kindred | 14.6 | out | "head back up toward home" has no step; 592 blocks | 20 health, no pickaxe | dry 2 |
| 20 | c16 202 Kindred | 13.8 | out | behind its seal, a zombie outside | | not kept |

c16b is e40c16's second arm (run 52070287297). The seven after them hold 80 minutes: another two by F-25c4ef, one behind its wall, one under the sea, three in the Nether or with a spider.

**A handful, as the lead expected:**

| What refuses | Of the twenty | Minutes |
|---|---|---|
| Water over or beside it: no dig beside water, "up for air" and "to dry ground" take it back from every start | 10 (1, 2, 3, 5, 6, 9, 10, 13, 15, 17) | 783.4 |
| Mobs behind a wall, unseen | 4 (8, 11, 14, 20) | 118.8 |
| Lava under its middle | 1 (4) | 102.0 |
| No route: the target lies past what its search reaches, and nothing nearer is taken instead | 3 (7, 12, 19) | 94.3 |
| One step given for ever without effect | 2 (16, 18) | 33.1 |

**Why the nets didn't get them out.** The watchdog and F-25c4fp name a point some 24 blocks off and walk there. "No walkable route" ends it, and the plan is back. Or they walk, and the step that failed before takes the player back: neither holds the turn. F-25c4fp stops after three.

**Rules on main by now that would have had their turn:** F-25c4eo6 for 3 and 5, both of them its own counted cases. F-25c4hx (counted, its gate running) for 8 and 14, and by its rule only: neither was played. With F-25c4ia and F-25c4hg's veto, 4 and 2 as well. **That leaves 14 of the twenty, some 560 minutes, with nothing of their own.**

## The outline

**One clock.** Ten minutes at one place: within 8 blocks, nothing gained, every step counted, also those the stuck clock skips: "Get out of the water" and "by hand" are among them, and the water stays are full of both. Not counted: its sealed wait for daylight, healing that can heal, food held for at its portal, a mob it sees, a hand-over.

| Clock at | Stays | Minutes left after it | Out by themselves within 2 minutes |
|---|---|---|---|
| 5 min | 83 | 1,129 | 29 |
| 6 min | 68 | 1,054 | 23 |
| 8 min | 45 | 947 | 11 |
| **10 min** | 34 | **872** | 9 |

(By stay here, not by place, so the last row is lower than the 942 above.) Ten: earlier saves little more and moves players that would have gone on by themselves.

**One turn.** From an act's start to its end no other step of the plan is asked, as F-25c4eo6 has it. Its life goes before that: a mob it sees or a hit, its breath, lava. **This is the half that matters:** most of these players had begun the right step and were taken off it.

**The acts, in this order.** Each only where the one before had nothing to do or failed. Each has 1,200 ticks. It has worked once the player is 12 blocks from the place; back within 8 of it inside 1,200 ticks, the next act follows.

| | Act | By where they stood: of the twenty | Minutes |
|---|---|---|---|
| 1 | **To the middle of a solid cell** beside it, one step, no lava within one of that cell | 1 (4) | 102.0 |
| 2 | **What it put up itself, out again:** the pillar's block under it; its own wall, on the side away from what it last saw | 4 (8, 11, 14, 20) | 118.8 |
| 3 | **To the farthest cell its own search reached,** not to a point it can't | 1 for certain (16) | 18.0 |
| 4 | **Water:** full breath, a block in hand, dig the block over or beside it though water lies there, never lava; swim up, at most 20 to the air; stay up 1,200. It turns back and closes the hole as F-25c4eo6 does | 7 (2, 3, 5, 6, 10, 13, 17) | 546.9 |
| 5 | **A dry tunnel, level, 16 blocks,** the way with no water or lava seen, by hand if it must | 5 (1, 9, 12, 15, 19) | 281.1 |

Not placed: 7 and 18, 64.8 minutes; no ground kept.

**Its end.** Each act once at a place. All five failed: a line in the log with what each met, and nothing more there for a day. No act twice, so it can't become a loop itself.

**Held against the others:**

- **F-25c4eo6:** act 4 is its machinery with fewer conditions: healthy too, by night too, with a pickaxe too, but only after ten minutes. Its own case goes first, at 600 ticks. It counted 40 of 40 up in each of three cases without health lost.
- **F-25c4eo7's opening:** "up for air" and "to dry ground" are what takes a player back. Under the one turn they wait while it has breath. Nothing of theirs is changed outside it.
- **F-25c4hr** (steps that undo each other): its rule would act at 600 ticks with F-25c4fp's move, the one that failed here. This one comes after it.
- **F-25c4hx:** act 2 is its rule for those with a pickaxe too. Without one it has long acted.

**What can go wrong, and what I'd hold against it:**

- **Act 4 kills.** 2 and 5 have 2.5 health. A swim costs none, but what is up there may: F-25c4eo6 waits for the day when hurt, and so should this. Depth is known only by height: 20 at most below Y 62. **1 lies 43 under the surface: no act 4 for it.**
- **Act 5 under the sea** may open into water. Then it closes that cell and turns once. By the kept ground 1 has four blocks of dry digging before it, and I don't know what lies beyond the kept box.
- **It hides causes.** The line has the place, the step refused most and the act that worked, and the clock's ten minutes stay counted as stuck. No figure falls by a label.

## What I'd do, and what I ask

1. **Act 4 with the clock and the one turn first:** 547 of 1,132 minutes, on machinery that is counted.
2. Then 1, 2 and 3, small. Then 5, the least sure.
3. **Before any case is written, throwaway plays on the kept moments:** the 16 of the twenty that have one, five plays each, with the act and without. An act that frees fewer than half of those it is meant for is dropped.
4. 2 and 4 have mends of their own on the way. They stay in the plays, to see whether the net holds without them.

**Asked of the lead:** the form, the ten minutes, the word for the throwaway plays, and the mark.

## Limits

- The kept ground is 33 by 17 by 33 blocks. What is past it isn't known, and the offline search reads all of it, hidden rock too. It shows that a way was there, not that a player would find it.
- Where a stay has no kept moment, what refuses is from the console only.
- "Out" in the table is where the game got them out by itself, by whatever step.
- Scripts: [F-25c4ib-scripts](F-25c4ib-scripts/). `scan.py` needs F-25c4hx's `shut_in_minutes.py`, which is on that branch and not on main yet.
