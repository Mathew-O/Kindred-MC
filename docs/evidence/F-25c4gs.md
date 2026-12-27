# F-25c4gs: level with a tree it knows, it climbs on past it

Claude (LOOPS), 2026-12-27, at the lead's word. Filed and counted twice; **resting, no code: the second count is under the mark** (the lead agreed). F-25c4gs1, its log line, is at the end.

## What happens

An AI player under the ground that is after logs climbs to the open sky first. When the ground over it is high, it goes past trees it has already seen from the hillside, and on up. In e40c15's seed 20261030, Echo was level with trees it knew from Y 62 to 74 and climbed on to Y 104, by hand.

## The count: main-t76 and e40c15, twenty whole games

Counted from the first moment a player climbing for logs under cover was within 32 blocks of a log it knew and at most 6 above or below it, until it had a log, died or the game ended. "Known" is a log the player's own goal lines had named by then, not one read from the world.

| | Players | Minutes of game time |
| --- | --- | --- |
| All of that time | 26 | 429 |
| Of it, with a goal about logs | 10 with 3 or more | 168 |
| Of it, in the climb itself | 7 with 3 or more | 63 |

- **429 overstates it:** it runs on through the Nether and hunting where no log is got.
- **Much of it is no fault:** most of the 26 had a few blocks left to daylight, and climbing on was right. **Eight went 12 or more up past the tree:** 39, 28, 23, 21, 14, 14, 13 and 12 blocks.

The lead's mark for a row was two players and 30 minutes.

## Counted again: thirty whole games (2026-12-27, e40c16's two arms and e40c17)

At the lead's word, since F-25c4cr3 and F-25c6k33 have come in. The mark for building: 6 players and 30 minutes in the climb, F-25c4gz's climbs taken off. **For the climbs this rule could mend it is 4 players and 62 minutes: not met by players.** Script: `F-25c4gs-scripts/count.py`.

| Climbing for logs with a known log within 32 and at most 6 above or below | Climbs | Players | Minutes in the climb | Less F-25c4gz's | On the stuck clock |
| --- | --- | --- | --- | --- | --- |
| All that went 3 or more up | 129 | 68 | 317 | 178 | 31 |
| Of them 12 or more up past the tree | 19 | 17 | 153 | 124 | 23 |
| **The tree 6 or more across, and no farther across than the climb went up: here it could dig** | **9** | **7** | **80** | **62, by 4 players** | **9** |
| The tree under 6 across | 38 | 33 | 99 | 87 | not counted |
| The rest: the tree farther across than the climb went up, climbing was right | 82 | | | | |

- **55 of the 62 minutes are two players of one seed,** 202 Sol 42 and 202 Kindred 13, in arm B: oak logs at Y 22 to 28 set on stone, a mineshaft's by the look of it. The walk to them was refused, and they climbed 35, 25, 46 and 41 past them. Then e17's 606 Kindred, 6 minutes, and 8675309 Kindred, 0.4. From the first climb to a log it took the nine 119 minutes in all.
- **With no open sky known above the outline digs only 16 across.** Of the 62 minutes 13 are within that.
- **A tree under 6 across is not this fault.** Six of the 38 were read, 62 of the 99 minutes. In five the player stood under a trunk or leaves it had walked to, went a few steps back into the light and looked elsewhere; the minutes in the climb came later and in other places. The sixth, 404 Echo (arm A, tick 108,543), walked up to a log at Y -54, was 4 off it, and climbed 106 to the surface in 8 minutes; no line says why it left the log. One case. All such trees, reached and left, are read in [F-25c4hm](F-25c4hm.md).
- **F-25c4gz (#1149)** takes 138 of the 317 minutes, 18 of the 80. That is a ceiling: every climb for the shield's or chestplate's table after a life's first step toward iron is taken off, whether or not it had a table to take along.

**What differs from the first count.** That one began only at a climb "by hand", kept trees the player or a teammate had cut since, and read its clock from lines that can name a tick to come. Its 63 minutes for twenty games can't be set beside these. Counted here with the cut trees left in, the 129 climbs would be 153 and the 317 minutes 387.

**Limits.** The logs name only the trees a player's goal lines named. The minutes run to the next log, so a later climb in the same search is in them.

**So it rests with this table.** It comes back if whole games show 6 players with a tree 6 or more across that they climb past.

## The outline, accepted by the lead; last in LOOPS' order

- **It digs level toward the tree when that is the cheaper way.** A step across takes two blocks and a step up three. It digs level only if two for each block across comes to at most two thirds of three for each block up. 25 across under 30 of rock is 50 against 90: it digs. 20 across with the sky 12 up is 40 against 36: it climbs.
- **Where it knows of no open sky above,** only within 16 across.
- **Only toward a tree at most 6 above or below it,** and never over water, lava or a drop it has seen on that line.
- **Refused, or 32 blocks dug, it climbs as before.** One tree a climb.
- **A STAGED case:** at the bottom of its shaft in a hill, a tree it has seen some 20 off at its own height beyond the rock, 30 of rock above. Main must fail it 7 of 10. Two guards: the sky 6 up, it climbs; the tree 20 off and the sky 12 up, it climbs.

## F-25c4gs1: up, and asking for none of the trees it knows (log only)

F-25c4cr3 holds a tree whose walk was refused from under the player's own roof, and lets it go once the player is up. In the same twenty games it did so 123 times. Of the 121 that could be followed for some 600 ticks:

| Then | Climbs |
| --- | --- |
| Asked for a log or got one | 92 |
| Had another goal by then | 16 |
| **Still after logs, asked for none of those trees, and climbed on or explored** | **13** |

The hold is gone by then, so another of the gather's rules keeps those trees out, and the logs don't say which.

**The line,** once a climb: up, after logs, with its held trees let go and its gather empty, the rule that keeps out each of the three nearest trees it knows (`keptOut`, by the nearest log it knows of each).

**What it doesn't touch:** `upAndAsked` hands the gather's answer back as it came. `treesLetGoAt` is private, and read only there. It judges "under cover" without `logCovered`, which keeps where the player last stood up and so would move something the hold reads. No decision changes, so no count and no gate, by the lead's word.

**When it speaks:** at the end of the climb, not at the pass that lets the trees go. A stair opens to the sky a step or two before its top, and there the player is still "stranded" and climbing on. The first version spoke at once, and in F-25c4cr3's own case it was wrong: three trees "stranded", and the player asked for one of them 40 ticks later. So it waits while the player is under cover, stranded or its climb is held, and after 600 ticks, the window the 13 were counted in, it says so from where it is ("still climbing").

**What it doesn't say:** a tree asked for once and refused up there, as that climb did ask.

**Cases** (`NativeCoveredWalkGameTests`, STAGED):

| Case | Asks |
| --- | --- |
| Planks set against all three trunks once it climbs, so all three are "built in" at the top | the line once, with that rule three times |
| F-25c4cr3's own case, its trees free to take | no line |

Both, with `NativeKnownLogsKeptOutGameTests` and `NativeLogsKeptOutGameTests`: 4 of 4 tests in each of five plays, on main `2dd9f2885`. The line came 15 to 20 ticks after the trees were let go.

**Read (2026-12-27): twenty whole games of ten seeds, ten of e40c16 and ten of a trial of STRONGHOLD's (runs 52068583141 and 52070287297), all with this line.** Held trees were let go after 139 climbs. The line came four times:

| Player | Where, and when after the trees were let go | The nearest three trees it knew (of 11, 160, 83 and 98) | Rule |
| --- | --- | --- | --- |
| Sol | -42, 102, 82, 98 ticks | 108 to 110 blocks off, at y 4 and 5 | beyond 64 |
| Sol, in the other run | -34, 90, 64, 10 ticks | 90 to 93 off, the same trees | beyond 64 |
| Kindred | 115, 66, -222, 808 ticks, still climbing | 8, 21 and 46 off | stranded after three refused walks, twice; built in |
| Echo | 110, 97, 1, 10 ticks | 54 to 57 off | no landing under it; no trunk foot; no longer a log |

So no one rule keeps them out. Twice the trees were too far away and rightly not asked for. It is also rarer than the count had it: 4 of 139 climbs, not 13 of 121. Why the count, made from outside by the logs, had more was not looked into. **No mend comes of it, and F-25c4gs1 is closed.** F-25c4gs is not to be built on these four.
