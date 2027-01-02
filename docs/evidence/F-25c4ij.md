# F-25c4ij: handed over by the record, and back in the giver's pack

2027-01-02, Intelligence. A count over the consoles on the corpus branches, and a STAGED case. **No repair here.** Found by F-25c4ih's guard.

## What it does

A hand-over is a walk to the teammate and a toss. As the toss ends, the promise is completed and the console says "handed over ..." (`handOverStepEnded`). Nobody looks at who picks the piece up. So the record, and what the players say by it, can be false.

## How often: 21 of 58

Every "handed over" line in e40c9 to e40c22 and their re-runs, 154 games' consoles and one part of a console; 58 lines, in 26 games. For each, who picked up a piece of that kind first within 20 seconds of the server's clock.

| Batch | Handed over | Its teammate | The giver | Nobody seen |
|---|---|---|---|---|
| e40c10 | 2 | 2 | 0 | 0 |
| e40c11 | 2 | 2 | 0 | 0 |
| e40c11r | 7 | 3 | 4 | 0 |
| e40c13 | 2 | 0 | 1 | 1 |
| e40c15 | 4 | 3 | 1 | 0 |
| e40c16, two rounds | 18 | 14 | 3 | 1 |
| e40c17 | 7 | 2 | 5 | 0 |
| e40c18 | 4 | 1 | 3 | 0 |
| e40c19 | 2 | 1 | 1 | 0 |
| e40c20 | 2 | 1 | 1 | 0 |
| e40c21 | 5 | 1 | 2 | 2 |
| e40c22 | 3 | 3 | 0 | 0 |
| **All** | **58** | **33** | **21 (36%; 95%: 25 to 49%)** | **4** |

- The 21 are in 14 games. In 3 of them the teammate picked up a piece of that kind later in the game.
- 19 of the 21 came within 3 seconds, two after 8 and 10. The line tells the kind of piece, not which one, so a slow one could be another sword.

## The case, STAGED

`NativeNoStepGameTests.whatIsHandedOverItsTeammateHas`, on F-25c4ih's stage: a promised sword in the pack, the teammate held still 30 blocks off along a way one wide. Good: the teammate has the sword within 200 ticks of the toss. The rule for hand-overs is main's.

| Start | Who had it |
|---|---|
| 0, 6, 9 | **red:** the giver again, about 35 to 40 ticks after the toss; the promise counted as kept |
| 3 | the teammate |

One play each, four in all: it can be staged, it is no count. In the three, the sword lay 0.8 to 1.0 from the teammate and 1.4 to 1.7 from the giver. A tossed piece can't be picked up for its first 40 ticks. As those ran out the giver had come to 0.4 to 0.8 of it, and had it first. In the fourth the giver had gone 3.5 off.

## The cause

**The giver fetches its own gift.** After the toss its plan sees a loose piece near and asks for "Pick up iron sword" (`PortalRunCampaign.pickUpLoose`). Nothing there knows that it has just given it away. In the consoles that step came between the toss and the pick-up in at least 20 of the 21 the giver took back, and in most of those the teammate got, who was quicker.

In [F-25c4ih](F-25c4ih.md)'s count, with the same stage, the giver had the sword again in 40 of 60 plays.
