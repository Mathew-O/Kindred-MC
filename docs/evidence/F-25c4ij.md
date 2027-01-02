# F-25c4ij: handed over by the record, and back in the giver's pack

2027-01-02, Intelligence. A count over the consoles on the corpus branches, the cause, a repair and its criteria. Found by F-25c4ih's guard.

**The word changes its meaning with this change.** Until now "handed over" meant tossed. From the commit that brings it, it means that the teammate has picked the piece up, and the line says so: "handed over ...: NAME picked it up after N ticks (F-25c4ij)". **Counts from before and after never go into one table.**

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

`NativeNoStepGameTests.whatIsHandedOverItsTeammateHas`, on F-25c4ih's stage: a promised sword in the pack, the teammate held still 30 blocks off along a way one wide. Good: the teammate has the sword within 200 ticks of the toss. The rule for hand-overs is main's. (It is on branch `claude/intel-tossed-back-0102`; the cases below took its place.)

| Start | Who had it |
|---|---|
| 0, 6, 9 | **red:** the giver again, about 35 to 40 ticks after the toss; the promise counted as kept |
| 3 | the teammate |

One play each, four in all: it can be staged, it is no count. In the three, the sword lay 0.8 to 1.0 from the teammate and 1.4 to 1.7 from the giver. A tossed piece can't be picked up for its first 40 ticks. As those ran out the giver had come to 0.4 to 0.8 of it, and had it first. In the fourth the giver had gone 3.5 off.

## The cause

**The giver fetches its own gift.** After the toss its plan sees a loose piece near and asks for "Pick up iron sword" (`PortalRunCampaign.pickUpLoose`). Nothing there knows that it has just given it away. In the consoles that step came between the toss and the pick-up in at least 20 of the 21 the giver took back, and in most of those the teammate got, who was quicker.

In F-25c4ih's count (#1305), with the same stage, the giver had the sword again in 40 of 60 plays.

The one of the 21 without that step: e40c17, 404 Kindred, climbing toward the surface for food. It walked over the sword. A player has what it touches, step or no step.

## The repair

`GiftsLeft.on` turns it off for a fixture's control; nothing else sets it.

1. **A gift is left lying** (`GiftsLeft`, asked by `pickUpLoose` and the search for food). What a player tossed to someone isn't its to fetch for 1,200 ticks, or until they have it, are dead or are gone. Then it is loose like anything else.
2. **Stacks.** The game merges stacks of one kind that lie together, and the one thrown may be the one that goes. So a gift is followed by its place: gone from there, the stack of its kind within a block and a half is the gift from then on, **all of it, as nobody can tell one ingot of a pile from another**. What of that kind lies by it or at the receiver's feet is left too: gone for, the giver would stand on its gift.
3. **Handed over is picked up** (`giftStep`). The receiver's own count of what it picked up has to rise by what was tossed, as `GiftWatch` has it for gifts asked for.
4. **The giver stands by** for that, 200 ticks at most, a step back if it is within 1.8 of the piece, as a person waits to see a thing taken. Its step is a team task like the walk before it: a fight or a flight comes first.
5. **Not taken,** it goes and takes the piece up again and begins anew. Six times not taken, the promise is let go, as after six failed steps.

Nothing is written on the item, no owner set.

**What only the server knows:** the receiver's picked-up count. A person sees the same: the piece is drawn to the player who takes it. Its teammate's full pack is not read.

**Not changed:** supplies brought to a person who asked (E-01) still count at the toss. Their gift is left lying too, and the giver stands by it.

## Criteria, written before the count, the scenes frozen

`NativeGiftLeftGameTests`, all STAGED: two players on a stone floor by day, the giver with a goal of its own, the other doing nothing and held where it stands. Both are in the world over 100 ticks before anything begins. Both arms from one commit, `KINDRED_TEST_GIFT_LEFT=off` for main's rule. **Forty starts** (`KINDRED_TEST_GIFT_START`): ten sides by four distances, 4 to 10 blocks. Main's twenty are every second one.

| Case | Rule off, 20 | Rule on, 40 |
|---|---|---|
| TEAM: the teammate has the sword within 200 ticks of the toss, and the record says so | 10 or fewer | 38 or more |
| GONE: its teammate killed as the sword flies: nothing recorded as handed over, the giver has it again | told | 20 of the 20 even starts, and told for all 40 |
| FULL: a teammate with no room: nothing recorded, six tosses, then let go | told | the same |
| STACK: five ingots brought to where three lie: all eight with the other, none with the giver | told | the same |
| FOUND: three ingots nobody gave it picks up within 400 ticks | 20 of 20 | the same |
| HUSK: a husk set five blocks off as it stands by: it fights or leaves within 30 ticks and before it is struck | 20 of 20 | the same |

- **Intervals:** 38 of 40 is 83.5 to 98.6%, 10 of 20 is 29.9 to 70.1% (95%, Wilson): they don't meet. Main had the piece with the teammate in 8 of 20 in F-25c4ih's count, so fewer than 10 can't be asked.
- **An odd start that fails** is not judged, but it is said in the summary and read before anything is merged: all four failures of the first count were such.
- **How long it stands by** is told: the middle and the longest, in all plays.
- How long six tosses take in FULL is told.
- The classes of hand-overs there are (`NativeHandOverCorner`, `NativeTeamShare`) pass, three times each.

## The second count, from zero: every bar met

2027-01-02, both arms from `f9e7ceca5`, 60 rounds of six plays, each round alone on its own server; none lost. The bar above was committed before the first.

| Case | Rule off, 20 | Rule on, 40 | Bar for the rule on |
|---|---|---|---|
| TEAM | **0** (0 to 16%), bar 10 or fewer | **40** (91 to 100%) | 38: met |
| GONE | 1; 19 recorded a hand-over to the dead | 40 | 20 of the 20 even: met |
| FULL | 0: all recorded, no room for it | 40 | the same: met |
| STACK | 4 | 40 | the same: met |
| FOUND | 20, bar 20 | 40 | the same: met |
| HUSK | 20, bar 20 | 40 | the same: met |

- **No play failed with the rule on,** judged or not. The four starts that failed the first count, 5, 9, 15 and 21, held.
- **How long it stands by:** 44 ticks in the middle, 46 at the longest, over the 40 plays of TEAM. The piece can't be picked up for its first 40. So a hand-over that goes well costs about two seconds.
- **Six tosses to a teammate with no room** take 1,361 to 1,450 ticks, 1,418 in the middle: over a minute before it lets go. FULL is rare and nothing else is lost by it, so it is left.
- **The husk:** it turns to it in 4 to 7 ticks with the rule, 3 or 4 without, unhurt in every play. It is a tick or two slower, as a step of standing by has to end first.
- **Neighbours with the rule on:** `NativeHandOverCorner` and `NativeTeamShare`, three times, 6 of 6 each.

**What it doesn't show.** Plain ground, by day, a teammate held still. No play has the teammate busy with work of its own, as it mostly is in a game.

Two faults found by Engineering in reading it, not mended here, as that would void the count; each is its own small change, once teamwork is taken up:
- **A toss at less than 0.001 blocks** returns before the gift is noted. The step then reads the last gift, which may be an old one, taken long ago.
- **A giver that dies while its gift lies there** forgets it. The piece picked up afterwards isn't counted, and is made a second time.

## Counted on Actions on the joined code: one red in 240, and a fault of the repair

2027-01-02, run [53288807282](https://github.com/Mathew-O/Kindred-MC/actions/runs/53288807282), `1b53dbbac`, 40 rounds, rule on. `NativeNoStep` 10 of 10 in all 40, the two neighbours 6 of 6 in all ten. This row's cases 40 of 40, **but FULL 39 of 40: start 26 tossed a seventh time.** The jobs read green as they only say that the rounds ran.

**It was no chance.** After six tosses nobody picked up, the promise is let go. What is let go is taken up again "once its teammate is within reach" (E-40a1a), written for a teammate that couldn't be reached. One with no room is within reach all along. So it was taken up at once, and a minute later tossed six times more, and so on for as long as the two stood together. In the other 39 plays, and in all 40 of the second count, the case ended in the tick or two before that and read as held. **So FULL's "let go" in the counts above says less than it seems.**

**Mended:** let go because it was not picked up, a promise isn't taken up again for being within reach, only once its teammate's kit changes or they come back from out of the team's range. **The case now watches on for 1,600 ticks** after the promise is let go, past the minute's wait. That makes it stricter; its other marks are as they were. Everything is counted again from zero, 40 rounds on Actions, and the case as it is now three times on the rule before the mend.

**Added to the bar before any play of the recount was read** (Engineering): in FULL no toss after the promise is let go, through the 1,600 ticks.

### That count: one red again, and a second fault

Run [53292872165](https://github.com/Mathew-O/Kindred-MC/actions/runs/53292872165), `56182cefa`, 40 rounds (a run before it, 53291757126, failed at the build: I had pushed the case without compiling it). On the rule before the mend the longer case is red 3 of 3: **that fault was there every time.** With the mend FULL 39 of 40, all else 40 of 40. And in the three plays on the old rule TEAM was red once, at start 0.

**Both reds are one fault, and it is main's own: [F-25c4ij1](#f-25c4ij1-a-toss-that-ended-and-was-never-booked).** Everything is counted again from zero with it mended.

(A run, [53295979590](https://github.com/Mathew-O/Kindred-MC/actions/runs/53295979590), was started before the bar for F-25c4ij1 below was written and before this count had its place. It was cancelled within two minutes; no play in it had ended.)

**The third count, from zero: every bar met.** Run [53299841589](https://github.com/Mathew-O/Kindred-MC/actions/runs/53299841589), `2718ad83b`, which is main `5d47c98a7` with this; 98 servers started and 98 judged, read from the result files.

| | Rounds | Held |
|---|---|---|
| TEAM, GONE, FULL, STACK, FOUND, HUSK | 40 each | **40 each** |
| `NativeNoStep`, ten cases | 40 each | 40 each |
| `NativeHandOverCorner`, `NativeTeamShare`, six cases | 10 each | 10 each |

FULL in all 40: no toss after the promise was let go, through the 1,600 ticks watched on. The counts before this one, 240 plays each, are not added to it.

## F-25c4ij1: a toss that ended and was never booked

A fault of its own, in main before this row and before F-25c4ih.

**What happens.** The toss ends, nobody books it, and the giver goes on to make the piece again; with no table by it, it waits a minute first. **About one hand-over in eight at such a start:** TEAM at start 0, again and again in one server, was not booked in 7 of 54: 2 of 24 with F-25c4ih's rule on, 5 of 30 with it off. So main has it without that rule. Whether that rule makes it rarer or commoner, those numbers don't say.

**Why.** A hand-over step's end was booked only if the step *last offered* still had its ID, and that ID holds the slot the gift lies in. These givers' only sword is the gift: taken to hand to be given, it can have another slot by the time the toss ends.

**Mended:** the step that is sent out is remembered as it is sent, and its end is booked by that. Tried at the same start: booked in 60 of 60. Those plays were for mending and don't judge.

**The bar, written 2027-01-02 before the first counted play.** A new check: TEAM at start 0 thirty times in one server, a fresh server for each thirty. A play is red if the toss ended and no hand-over was recorded, or the piece was made again.

| Arm | Plays | Bar |
|---|---|---|
| The same code with the mend alone taken out | 60 | red in 3 or more. At 7 in 54 that comes about 99 times in 100; with fewer the check doesn't show the fault and judges nothing |
| With the mend | 60 | red in none. Without a repair that would come about once in 4,000 |
| With the mend, F-25c4ih's rule on and off | 60 a side, two servers of thirty | told, not judged: the half of the question left open above |

**The result, the same run** (artifacts `ho-before`, `ho-with`, `ho-on`, `ho-off`):

| Arm | Red |
|---|---|
| The same code with the mend alone taken out | **21 of 60**: bar 3 or more, met |
| With the mend | **0 of 60**: bar none, met |
| With the mend, F-25c4ih's rule on | 0 of 60, told |
| With the mend, F-25c4ih's rule off | 0 of 60, told |

So with its end booked, F-25c4ih's rule on or off makes no difference here. Whether it made the fault rarer or commoner before the mend these don't say. The fault came more often than I had written, 35% on Actions against 13% on my machine; why isn't known.

## Joined with F-25c4ih

Both repairs change the same lines of `PlayerRuntime`, so this branch carries F-25c4ih (#1305, `e99691a07`) merged in, and main. Both rules stand as they were counted; only test hooks of the same name were made one.

**One case of F-25c4ih had to follow the new meaning.** `aHandOverUnderWayIsDoneBeforeAnyMove` asked for the record in the very tick its teammate had the sword, which was right while the toss was the record. Now the record comes on the giver's next pass after the pickup. Played on the joined version as it was, it was red, 1 of 1, with the sword in its teammate's pack and no early move. It now gives the record 20 ticks, and asks for both: the piece with its teammate, and the record. Before, a toss recorded and never picked up passed.

**Played on the joined version:** this row's class, `NativeHandOverCorner` and `NativeTeamShare` once each, 12 of 12. `NativeNoStep` with the case as it now is, three times, 10 of 10 each.

## The first count, stopped at 35 of 60 plays and not added to

Commit `3f823b6a9`. With the rule TEAM, GONE and FOUND held 23 of 23; without it TEAM was wrong in 12 of 12. But four plays with the rule failed, all at odd starts, which were told and not judged, and they showed faults of the repair. So it was stopped, mended, and is counted from zero:

| Play | What happened | Mended |
|---|---|---|
| FULL, start 9 | Asked once between the toss's end and its being seen to, the hand-over found no piece to make and waited a minute. The giver went 37 blocks off; the sword lay there and the promise stood to the end. | its gift comes before any wait |
| STACK, start 21 | It dug on where it stood after bringing supplies and walked over the pile. | it stands by what it brought too |
| HUSK, starts 5 and 15 | It "stepped back" while the gift flew, forward and past its teammate, and then stood by for 60 ticks with the husk 3.5 blocks off on the teammate's other side. It was not struck. | no step until the gift lies, and none nearer who it is for. Why it didn't turn to that husk isn't traced |

HUSK's mark was 60 ticks in that count and is 30 now, and before the first strike (Engineering).

Trial plays before this, single ones while the scenes were made, count for nothing. In them main's rule had TEAM wrong in 5 of 5. A guard for what it dropped itself was asked for and is left out: main leaves lying what a player threw down itself (`PortalRunCampaign`, a drop that has an owner), so there is nothing to keep.

**Read when teamwork is taken up** (owner, 2027-01-02: one player first). The next full games have one player each and can't show it. Then:

**What would count against it,** ten full games: a hand-over recorded that the teammate did not pick up, 1 or more; pieces left lying at a game's end, more than 2.
