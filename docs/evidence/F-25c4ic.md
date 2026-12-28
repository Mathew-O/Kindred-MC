# F-25c4ic and F-25c4id — The hole it digs away by is filled again, and mobs it doesn't see keep it shut in

Date: 2026-12-28
Agent / branch: Claude CENSUS 2, `claude/f25c4ic-dug-away-1228`, at the lead's word; found reading e40c20's stuck minutes
Status: F-25c4ic in review: counted, every bar met; its gate passed, 52309313511, not reached there. F-25c4id rests, no code

## What was seen

e40c20's 404 Sol stood 34 minutes behind its own blocks at 65, 50, -55, at 6 health with nothing to eat, two pickaxes in its bag, mobs outside it didn't see. After 1,200 ticks behind its wall a player with a pickaxe is to dig away from them. It dug six cells and filled each again at once, and died there. **In the ten games nine of 24 cells dug so were filled again, all nine at head height.**

**Why:** in `PortalRunCampaign.holeUp` the way out is found by the level alone (`digAwayFrom`), but which open cells are "toward the mob", and so to be shut, was asked with the height in it. With the mob higher up, the cell at the player's head counts as toward it on every side but the one right away from it.

## F-25c4ic: the rule

`faces`: an open cell beside the player is toward the mob by the level alone, as `digAwayFrom` has it. **The one over its head by the height, as before,** or it would stay open under a mob higher up (the lead's point). Only while it digs away; before that every opening is shut, as before.

**`digAwayFrom` measures from the middle of the player's cell too.** It measured from the cell's corner: with a mob in the same row, up to half a block off the middle, the one could dig as away what the other calls toward it, the same slip sideways (the lead's reading). One line, no case.

Its line, once a cell, and only where the old test would have filled it: "F-25c4ic: X leaves … open, dug away from the zombie N higher up, N off on the level".

## F-25c4ic: the cases and the criteria, set before any counted play

STAGED, `NativeDugAwayGameTests`: a dead end two long in solid stone, two zombies in a closed cell of their own by it, their target set on the player each tick; two stone pickaxes, cobblestone, no shield, nothing to eat, 14 health. It lives its 1,200 ticks behind the wall through.

| Case | The zombies | It is meant to |
| --- | --- | --- |
| HIGHER | two and three across, three up | be 8 blocks off within 2,600 ticks of its first wait, no cell it dug filled again before it has stepped on, and what lies behind it shut |
| LEVEL, guard | four and five across, on its level | the same |
| OVERHEAD, guard | as HIGHER; as it first digs away the cell over its head is broken open (STAGED) | the same, and that cell shut within 100 ticks |

- **Main** red on HIGHER, by a cell filled again, in 14 of 20 or more. LEVEL green on main. OVERHEAD is red on main too, by the same fault as HIGHER; told, not a bar.
- **The change** 40 of 40 on all three.
- **Half of the forty on a server older than 12,000 ticks,** by `f25c4hv/NativeAgedServerGameTests.java`, as the wait behind the wall is a memory.
- **A play red only by a cell filled again, its player away in time,** stops the count and goes to the lead.
- **OVERHEAD red in 7 of 10 or more** with the cell over its head asked by the level alone too.
- The related classes once a side with times, then one short gate.

**The mark, the lead's, the first ten full games with it:** cells dug away and filled again from the same spot: none is done, any is read. By [refilled.py](f25c4ic/refilled.py).

Uncounted, one play a side as it stands: main fills two cells in HIGHER and is never away; with the change 8 away after 1,605 ticks; the level alone leaves the cell over its head open. An earlier form of the case counted what the player shuts behind itself as filled again.

## F-25c4ic: the count

On `d8282648b` against main `a7ef2cc3d`, every bar met. Ticks from its first wait behind the wall to 8 blocks off: the median, and the range.

| Case | Main, 20 | With it, 20 on a young server | With it, 20 past tick 12,500 |
| --- | --- | --- | --- |
| HIGHER | **red 20 of 20:** what it dug filled again, never away | 20 of 20, 1,568.5 (1,558–1,613) | 20 of 20, 1,571 (1,560–1,583) |
| LEVEL, guard | 20 of 20, 1,573.5 (1,561–1,616) | 20 of 20, 1,574 (1,561–1,616) | 20 of 20, 1,573.5 (1,565–1,583) |
| OVERHEAD, guard | red 20 of 20 by the same fault | 20 of 20, 1,586 (1,575–1,591) | 20 of 20, 1,578.5 (1,570–1,590) |

- **OVERHEAD's own cell** was shut 4 to 21 ticks after it was broken open.
- **With that cell asked by the level alone too,** OVERHEAD was red 10 of 10: it stood open. HIGHER and LEVEL were green there.
- Nobody died on any side, and no play was red by a filled cell with the player away in time.

**Related classes:** 56 with 357 cases, those that name a wait behind the wall, a seal or a mob it is no match for, once a side. **357 of 357 with it;** main red on HIGHER and OVERHEAD only. The 354 older cases took 1,937 s with it and 1,878 on main; the largest rise is 16 s, in a fortress search. The rule's line came in none of the older cases.

**The unit tests:** core 1,681 and adapter 365, all green, on `d8282648b`.

**With main merged in,** train 92 with F-25c4hx in it, which changes the same step: `NativeDugAwayGameTests`, `NativeShutInGameTests`, `NativeFightsFromDigGameTests`, `NativeOwnShelterGameTests` and `NativeMealBehindWallGameTests` once, all green.

## F-25c4ic: the corpus gate

**52309313511,** `d8282648b` against main `a7ef2cc3d`: **passes,** nothing over a threshold and nothing to read. Three runs a side, 498 scenes: 101.7 failing a run with it, 115.7 on main. Of the seven scenes played alone none is over its threshold.

**It isn't reached there:** no player on either side digs away from a mob, and the rule's line never comes. So the 14 fewer are not its doing, and the gate says nothing of what it does in play.

## F-25c4id: a wider rule, tried and at rest

Its own cover is kept from every dig for up to 2,400 ticks, and its wall for 6,000, while a hostile is near, seen or not (`holdCover`; the set-aside of "Hole up: seal"). F-25c4id would let a player go on the far side after 1,200 ticks shut in, too hungry to heal, with none seen and no hit.

**Throwaway plays, 2026-12-28, on the three kept moments inside those stays,** the mobs in all three; five plays a ground, 3,600 ticks. Freed: 8 blocks from where it stood within 2,400. The lead's mark: an arm frees 10 or more of 15 where main frees 5 or fewer, with at most two deaths more.

| Arm | Freed | Dead | 404 `Sol-223120`, freed / dead | 202 `Echo-275540` | 606 `Echo-272980` |
| --- | --- | --- | --- | --- | --- |
| Train 92 (`ed8704e23`) | 4 of 15 | 12 | 1 / 4 | 2 / 3 | 1 / 5 |
| with F-25c4ic | 8 | 6 | 4 / 2 | 3 / 1 | 1 / 3 |
| with F-25c4ic and F-25c4id | 7 | 8 | 4 / 1 | 2 / 2 | 1 / 5 |
| Main `a7ef2cc3d` | 8 | 6 | 3 / 2 | 4 / 1 | 1 / 3 |

- **By the mark neither.** F-25c4id isn't built.
- **F-25c4ic had nothing to do there.** Its line came in none of its plays, and no player in any arm came to dig away: the moments were kept as the watchdog's own move began. So the first two arms and main are the same behaviour, and 4 against 8 is spread.
- **F-25c4id acted in 606 Echo's five plays only.** A mob saw the player 40 to 55 ticks after it began to leave, and all five died, four by tick 1,552; without it 11 of 15 died there, nearly all after 2,290.
- **It comes back** with a player freed so that lives: a moment kept after 1,200 ticks behind its own blocks, by day, over 10 health or with something to eat near.
