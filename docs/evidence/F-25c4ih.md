# F-25c4ih: a hand-over offered once holds the early move back for good

2027-01-02, Intelligence. A read, a fixture that fails on main `110e5c7b3`, a repair and its criteria.

**A narrow base.** 64 of 419 such stands in 7 of 50 games, and 57 of the 64 are one player in one game. **Without that one player: 7 stands in 50 games.**

**Not cured:** a hand-over offered on every pass and never chosen still holds the move. None is shown in a game.

**What would count against it,** in the next ten full games of more than one player, so once teamwork is taken up (owner, 2027-01-02): an early move by a player whose own hand-over's step is running or on offer; or hand-overs carried out falling to none. They were 4, 2, 2, 5 and 3 in ten games each (e40c18 to e40c22), so a fall is hard to see.

## What holds it

With no step in its plan a player moves on after ten seconds (F-25c4fp), unless it waits on purpose. One such purpose is "a hand-over under way", and that is `entry.handOverStepId != null` in `PlayerRuntime`.

- It is set as a hand-over's step is **offered** (`handOverStep`), chosen or not.
- It is cleared only as that very step **ends** (`handOverStepEnded`).
- Offered and never run (something else chosen, its teammate gone, the piece let go, its table out of reach), it is never cleared. Nothing is under way, and the move is held back.

## How often

Consoles already on the corpus branches, no new game. F-25c4fp's line is in e40c18 to e40c22 only; the older batches can't say.

| Batch, ten games each | Stands told | For a hand-over | In |
|---|---|---|---|
| e40c18 | 51 | 1 | 505 Kindred |
| e40c19 | 67 | 2 | 8675309 Sol |
| e40c20 | 122 | 2 | 202 Sol, 707 Echo |
| e40c21 | 59 | 1 | 606 Echo |
| e40c22 | 120 | 58 | 101 Kindred 57, 8675309 Sol 1 |

**64 of 419 stands, in 7 of 50 games, and 57 of the 64 are one player in one game: a narrow base.** Without that player it is 7 in 50 games.

None of the eight players' own last lines before it tells of a hand-over being carried out. Seven say the opposite: "cannot go on with ...", no table by it. 101 Kindred's is "takes up handing over an iron sword for Sol again", 1,074 seconds of the server's clock before. Which offer left it can't be told: an offer prints no line.

## The fixture, STAGED

`NativeNoStepGameTests.withAHandOverOnceOfferedAndNeverRunItGoesOnToo`: F-25c4fp's first stand (the kept ground, bag and memory of 8675309 Kindred), and one thing more, a hand-over's step put down as offered by a test hook. No teammate, no piece promised.

| One play on main | |
|---|---|
| The stand as F-25c4fp has it | moves on after 200 ticks, passes |
| With the offer left behind | **red:** "stands: a hand-over under way", 0.0 blocks off in 1,800 ticks |
| The class's other cases | pass |

The hook sets the state directly. That a game can come to it is the read above, not this case. The red's own line is in its console ("Still standing: no step of its plan done after 1800 ticks"); its result file names a later error of the same case's retry.

## The repair

In the routine pass, just before hand-overs are asked for, the step last offered is forgotten, unless it is the one sent out, running, or ended and not yet seen to be (`handOverStepUnderWay`). If the hand-over still stands it is offered again in the same pass and holds the move as before. `forgetsUnrunHandOver` turns it off for a fixture's control. Nothing else sets it.

While a hand-over "waits a minute" (no table by it, its teammate far off) nothing is on offer, so the player may move on in that minute. That is meant: three of the seven other stands were such waits.

## Criteria, written before the count, the scenes frozen

Both arms from one commit, `KINDRED_TEST_STALE_HAND_OVER=off` for main's rule. **Forty starts** (`KINDRED_TEST_NO_STEP_START`): ten places in its cell by four ways to look. Main's twenty are every second one.

| Case, all STAGED | Rule off, 20 | Rule on, 40 |
|---|---|---|
| A stale offer: a step of its plan done within 1,800 ticks | 2 or fewer | 38 or more |
| A promised sword in its pack, its teammate 30 blocks off along an open way, promised 150 ticks into the stand: no early move before its toss is done, and it is done | - | 40 of 40 |
| The same, its teammate shut off in rock, promised at 195 ticks: the walk is on offer and can't be made. No early move while the promise stands, and the hold told at least once | - | every play, at least 20 |
| The class's seven older cases | - | pass in every play |

- While it walks a hand-over its plan isn't asked at all, so the second case can't show the hold; the third does. With the hold broken on purpose it was red: an early move at 208 ticks, the promise standing.
- **Seen beside it, before the count, not touched:** in one play of five the giver picked its tossed sword up again itself. The game counts the hand-over as done at the toss. So "done" above is the toss, and whether the teammate has the piece is told.

## The count, 2027-01-02, commit `907f6fdf3`: three points met, one missed as written

| Case | Rule off, 20 | Rule on, 40 | Bar |
|---|---|---|---|
| A stale offer, a step of its plan done | **0 of 20** (95%: 0 to 16%) | **40 of 40** (95%: 91 to 100%) | met |
| A hand-over under way: no early move, its toss done | 20 of 20 | 40 of 40 | met |
| One on offer: no early move while the promise stands | 20 of 20 | 40 of 40 | met |
| The same, and the hold told at least once | 18 of 20 | **37 of 40** | **missed: "every play"** |
| The seven older cases, each | 20 of 20 | 40 of 40 | met |

**The miss, plays 23, 36 and 37.** The walk is refused six times and the promise let go, some 13 ticks after it was made. In these plays that was over at tick 209 or 210, as the hold falls due at about 208. So in 23 and 37 the hold was never due while the promise stood. In 36 the console has it told, and the case looked a tick late. Main's rule shows the same in 2 of 20. It is the scene's timing, and no player moved early in any of the 60. **The bar said every play, so it stands as missed;** whether that holds the repair back is Engineering's to say. No play was left out or run again.

**Whether the teammate has the piece, told and not judged:** after the toss it had the sword in 12 of 40 with the rule and 8 of 20 without. In all the other 40 of 60 the giver had picked it up again itself. That is F-25c4ij.

## The on-offer case counted again: its timing and bar fixed before the first play

At Engineering's word, once. **Only when the promise is made changes: at tick 200, not 195.** Read from the sixty plays above: a stand has its ten seconds full at tick 207 to 211, and a promise made at 196 was let go at 209 to 213, so the two could miss each other. Made at 200 it should stand to about 214.

**The bar, unchanged, and one more:** with the rule, no early move while the promise stands and the hold told at least once, in **40 of 40**. Without the rule the hold told too, in **20 of 20**: else the case doesn't test the hold. From zero, the same forty starts. If it misses again, it goes back to Engineering; there is no third scene.

The other points stand on the count above, as the game's own code is the same: `git diff 907f6fdf3 -- companion-server-adapter/src/main companion-core/src` is empty.

### Counted 2027-01-02, commit `483aff783`: met

| The on-offer case | Rule off, 20 | Rule on, 40 | Bar |
|---|---|---|---|
| **First count,** promise at tick 195: the hold told in every play | 18 of 20 | **37 of 40** | **missed** |
| **Second count,** promise at tick 200: the hold told in every play | 20 of 20 | **40 of 40** | met |
| Second count: no early move while the promise stands | 20 of 20 | 40 of 40 | met |

The promise stood from tick 201 to 213 to 218, and the hold was told in 3 to 11 of those ticks. No play was left out or run again. The second count doesn't undo the first: that bar was missed, by the scene.

The class's other cases were played along, from zero too, and came out as before: the stale offer 40 of 40 with the rule and 0 of 20 without, the rest without a failure. The teammate had the piece in 7 of 40 and 3 of 20 (F-25c4ij).
