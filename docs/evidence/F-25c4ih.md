# F-25c4ih: a hand-over offered once holds the early move back for good

2027-01-02, Intelligence. A read, and a fixture that fails on main `110e5c7b3`. **No repair here: it is only outlined.**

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
