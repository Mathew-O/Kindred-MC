# F-25c4hq: a block of its frame refused because something stands in its place

Date: 2026-12-28
Agent / branch: Claude, CI SPEED (claude/f25c4hp-frame-again-1227), at the lead's word; from [F-25c4hp](F-25c4hp.md)'s count
Build: F-25c4hp's head `067a12d54` with this row's change
Status: in review. Counted, every bar met; the joint gate with F-25c4hk, hp, hq and hs passed ([F-25c4hk](F-25c4hk.md), at its end)

## What was wrong

A block that can't be set is set aside for 2,400 ticks. For most refusals that is right. For a body in the place it isn't: the body moves. With a corner of its frame set aside no stand can do anything for it, and the player waits before the frame.

- **F-25c4hp's count, OTHER SIDE, one of 40, and one of 20 on the side without that row:** the player hung over the edge of the corner's place. "In the way: its own body". It stood still from tick 160 to the end, four buckets of lava in hand.
- **202 Sol in e40c17, tick 96,140:** a bat in the corner's place at -195, -50, -108. It was never set again, the frame was given up 1,409 ticks later, and that player's portal came after 118,414 ticks. One such refusal of a corner in forty full games.

## What it does now

Only for a block the cast sets ("Cast: ..."), and only for the refusal "in the way" of a living body (`FramePlaceTaken`):

- **Its own body:** it steps to a stand of the frame that has the place in reach, then sets the block.
- **Another's:** again after 20 ticks.
- **Ten tries a cell in all,** then set aside as before. A block set starts its count again, another site every count.
- One line a frame: "F-25c4hq: ... steps off and sets it" or "... tries it again in a second".

**How it meets F-25c4gb:** the step off is the same `stepCloser` that row uses, with the same stands left out. That row counts pours refused for want of a mould, stand by stand; this one blocks refused, cell by cell. Neither touches the other's count.

## Tried, twenty plays a case, not counted

STAGED in `NativeFramePlaceTakenGameTests`: nine of ten cast, the first bottom corner wanting.

| Case | With it | Without (`067a12d54`) |
|---|---|---|
| STANDING: the player in the corner's place | 20 of 20, the tenth cast at tick 88 to 91 | red 20 of 20 |
| BAT: a bat in it, gone three seconds after the first refusal | 20 of 20, at 232 to 252, three tries | red 20 of 20 |
| FOR GOOD (guard): the bat stays | 20 of 20, ten tries and no more | 3 of 3, one try |

`FramePlaceTakenTest`: five cases of which refusals count and how often.

## The count, its rules set before its first play

- STANDING, BAT and FOR GOOD 40 plays each, 40 of 40. Without it STANDING and BAT 20 each, at least 14 red.
- **F-25c4hp's OTHER SIDE again from zero, 40 of 40, its case, bar and limit unchanged.** BESIDE, ONCE, FEWER, NO ROOM and FAR ROUND 20 each, 20 of 20.
- The casting classes and the new ones once before it and twice after.
- A play lost to the machine is told and played again; any other red misses the bar.

## The count, 28 December, at `411bbb0fb`: every bar met

| Case | With it | Without (`067a12d54`) |
|---|---|---|
| STANDING | **40 of 40**, the tenth cast at tick 88 to 91 | red 20 of 20 |
| BAT | **40 of 40**, at 230 to 271, three tries | red 20 of 20 |
| FOR GOOD (guard) | **40 of 40**, ten tries | |
| **OTHER SIDE of F-25c4hp, again from zero** | **40 of 40**, median 669.5 (668 in its first count) | |
| BESIDE, ONCE, FEWER, NO ROOM, FAR ROUND | **20 of 20** each | |

**The fault this row mends didn't come up in any of the last 140 plays:** no refusal for a body in the place. So OTHER SIDE's 40 of 40 doesn't show this row at work there; STANDING and BAT do.

**The classes:** 179 of 179 once before the counts and twice after. One head for all of it, `411bbb0fb`; no build and no other game beside them, log reading and git only.

## The mark, the lead's, for its first thirty full games

A frame's own block refused for something in its place and never set: 0 done, 1 = back.
