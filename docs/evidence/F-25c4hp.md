# F-25c4hp: a frame let go with most of it cast is taken up again

Date: 2026-12-27
Agent / branch: Claude, CI SPEED (claude/f25c4hp-frame-again-1227), at the lead's word; parts C and D of [F-25c4hk](F-25c4hk.md)'s outline
Build: on F-25c4hk's head, with F-25c4gb and F-25c4du2 in it; main `2ba6daad4`
Status: in review. Counted, every bar met; the joint gate with F-25c4hk, hp, hq and hs passed ([F-25c4hk](F-25c4hk.md), at its end)

Three frames of thirty games were let go with 7, 9 and 8 of ten cast, their players near them again with lava in hand, 3 blocks or more from where they had let go, within 37 to 738 ticks. 160,509 ticks went by to those players' next lit portals. Echo of 404 stood one block from nine obsidian and worked on another frame.

## The rule (`KeptFrames`, asked from `castPortal`)

- **Remembered:** a frame let go with 6 or more of its obsidian standing, two at most; a third pushes out the one with least. With it: where the player stood, why it was let go, the world.
- **Taken up again** in place of the frame it works on or looks for, asked once in 40 ticks, when all of this holds:
  - in the same world, within 8 of its stand, a walk of 24 steps at most to one of its stands;
  - lava and water in hand, no mob after it, 6 health or more;
  - 6 or more of its obsidian standing now, by the world and not by memory, and more than in the one it works on;
  - what let it go has changed: for no way, reach, sight or a mould it stands 3 or more from that place; for a block it couldn't harvest it holds a tool that does; for water in it, never.
- **A walk not found** isn't looked for again until it stands 3 or more off.
- **Once.** Let go a second time it is forgotten, its moulds with it.
- **The frame it leaves** is not given up. It is remembered only if it has 6 itself.
- **From its other side:** its own frame, or one beside it that stands on some of its obsidian, is still found first, as F-25c4du1 has it. That is the remembered frame's one time, and the moulds are its own to clear then.
- **No other new site across it:** its frame, opening, row in front or the row over them on the remembered frame's cells or the row behind. The dig for room for a frame keeps off them too: staged, it took a mould out.
- **No room:** no site found for 1,200 ticks, and the moulds are given free, the obsidian not.
- **Never while a teammate's told portal is walked to,** nor once one is lit: `toldPortal` stands before the cast, and with a lit portal nothing is cast.
- **Its lines:** "F-25c4hp keeps", "takes up again", "forgets", "gives the moulds free".

**Not as the outline had it: it doesn't outlast a restart.** The goal's memory is written into kept moments only; after a restart the campaign keeps none of its frames. A kept moment has them from now on.

## Cases (`NativeFrameAgainGameTests`; the rules one by one in `KeptFramesTest`)

| Case | Ground | Passes when | Bar |
|---|---|---|---|
| BESIDE | 404 Echo's kept moment, tick 53,360; the frame put in as let go from where it was, since a moment of that day holds none | the tenth cast in it within 300 ticks | 40 of 40; main red in 14 of 20 or more |
| OTHER SIDE (guard) | an open hall, eight cast, moulds behind; the player three behind it, as 202 Sol was; lava for sixteen casts in a corner | ten standing in one frame it has held, whichever, none of the eight lost, within 1,200 ticks | 40 of 40; its ticks told beside the other side's |
| ONCE (guard) | nine cast, no mould to be had | taken up once, let go, forgotten, not again to 2,400 | 40 of 40 |
| FEWER (guard) | six in the one let go, seven in the one it works on, side by side | the eighth cast in that | 40 of 40 |
| NO ROOM (guard) | shut in bedrock behind the frame | the moulds given free and a site held within 2,400 | 40 of 40 |
| FAR ROUND (guard) | bedrock between, six off by line and some forty steps round | it casts in one of its own, the old one not taken up, no more than 200 ticks later than main | 40 of 40 |

**The other side is F-25c4hk's head,** `6c4d03182`, not main: this row stands on F-25c4gb, and in OTHER SIDE main's players stop in the to and fro that F-25c4gb mends. There BESIDE is as recorded, and in the others the frame is held as its own with no site: what that side knows.

## The case that was wrong: a mould gone is not the player's loss

The first form of this case (MOULDS) passed when no mould was gone and the player had cast in another frame. The lead asked when a frame is *finished*. Ten plays a side, to ten in one frame, 2,400 ticks at most:

| Side | Finished | At tick | How |
|---|---|---|---|
| Main | 1 of 10 | 604 | nine stop in F-25c4gb's to and fro |
| F-25c4hk's head, without this row | 10 of 10 | 647 to 691, one 975 | nine by a frame beside the old one that stands on three of its obsidian; one took the old one from behind, let it go and did the same |
| This row as first built | 10 of 10 | 818 to 864 | a new frame six behind, from nothing |
| This row now, its own frame allowed from the other side | 10 of 10 | 650 to 672, four at 970 to 984 | as without it |

So the first form cost some 180 ticks. The four at some 975 against one are the second path, by where the player stands as it chooses; at ten a side that says nothing either way (p .15, one-sided), and the count will tell it.

## Tried, not counted

At `0f24466c5`, before that change, twenty plays a case: BESIDE 20 of 20, the tenth cast at tick 38 to 40, main red 20 of 20; ONCE, FEWER and NO ROOM 20 of 20 each; FAR ROUND 20 of 20 at 142 to 165, main at 149 to 163. The 22 casting classes, the four new ones and `ReplayGameTests`, once: 172 of 172. The adapter's unit tests: no failure.

After it: OTHER SIDE 12 of 12, NO ROOM 2 of 2, BESIDE, ONCE, FEWER and FAR ROUND once each. BESIDE on F-25c4hk's head red 3 of 3.

## The count, its rules set before its first play

40 plays each of BESIDE, OTHER SIDE, ONCE, FEWER, NO ROOM and FAR ROUND, 40 of 40 each. The other side is F-25c4hk's head `6c4d03182`: BESIDE 20 plays, at least 14 red; OTHER SIDE and FAR ROUND 20 each, for their ticks. **OTHER SIDE's median more than 100 ticks over the other side's: to the lead before anything else.** FAR ROUND no more than 200 later, by the medians. A play lost to the machine is told and played again; any other red misses the bar. The classes twice after it.

Told, no bar: in OTHER SIDE how many go the second way on each side, some 975 ticks; and in how many plays of each case the line "takes up again … by the site at" comes.

## The count, 27 December, at `6ea887c61`: one bar missed

| Case | With it | F-25c4hk's head `6c4d03182` |
|---|---|---|
| BESIDE | **40 of 40**, the tenth cast at tick 37 to 40 | red 20 of 20 |
| **OTHER SIDE** (guard) | **39 of 40: missed.** Median 668 | 19 of 20. Median 668 |
| ONCE, FEWER, NO ROOM (guards) | **40 of 40** each | |
| FAR ROUND (guard) | **40 of 40**, median 153 | 20 of 20, median 152 |

**The one play that failed stood still from tick 160 on,** 3 of ten cast in the frame it had taken. It set a corner of that frame while standing in the corner's place: "no effect or was obstructed (in the way: its own body)". The cell was set aside for that, no stand could do anything for it, and the player waited with four buckets of lava in hand. **The same happened in one of the other side's 20 plays,** so this row doesn't bring it. Nothing was changed or played again after it.

**The lead's limit is kept:** OTHER SIDE's median is the same on both sides.

**Told, no bar:** the second way, some 975 ticks, in 10 of 39 with it and 2 of 19 without. The line "takes up again … by the site at" stands in all 40 plays of OTHER SIDE and in none of the other cases.

**The classes twice after it,** 28 December: 172 of 172 both times, 538 and 525 seconds; light log reading and git went on beside them.

**What follows, the lead's word:** the cause of the one red is its own row, F-25c4hq (a frame's block refused for a body in its place is not set aside). With it, OTHER SIDE is counted again from zero, 40, unchanged; the other five cases 20 each. The 39 of 40 above stays.

**Counted again, 28 December, with F-25c4hq in it, at `411bbb0fb`: OTHER SIDE 40 of 40,** median 669.5, the second way in 10 of the 40; the other five cases 20 of 20 each. The fault of the first count didn't come up. [F-25c4hq](F-25c4hq.md) has the table.

**And once more, with F-25c4hk's condition, at `3c0b54b2d`:** all six cases 40 of 40, OTHER SIDE's median 669.

## The mark, the lead's, for its first thirty full games

Frames with 6 or more cast, let go, stood within 8 of again with lava in hand and not taken up: 0 done, 1 read, 2 or more back. Told beside it: ticks from letting go to that player's next lit portal, how often one was taken up, how often the moulds were given free.
