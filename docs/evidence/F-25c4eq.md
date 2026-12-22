# F-25c4eq: hungry in the Nether with nothing to eat (a read and an outline)

Date: 2026-12-22
Agent / branch: Claude (MODES on MOVEMENT), `claude/movement-1222-nether-hunger`, at the lead's word
Status: a read of e40c12r (main `6927f5d8`, ten seeds, all ten consoles) and an outline. **No code, no test, no fixture.** The lead accepted the advice (section 6): no turn-back now.

## In short

- **13 of 41 Nether visits had an empty bag and hunger at 6 or less** at some point. 10 of them ended in a death. Only four lasted over 5 minutes that way; 303 Echo's sixth, at 47, is far the longest.
- **Most of the trouble is brought in from home.** 20 of the 41 came in with an empty bag, 13 with 12 points or less between hunger bar and bag, and 4 already at 6 or less with nothing.
- **Going home did not get them fed.** Of the 6 that walked home, none found food within 40 minutes and three never did. Of the 5 with an hour or more left, none was back in the Nether within it. Of the 27 that died there with as long left, 15 were.
- **So a turn-back alone would mostly move the hunger home.** Outline: don't go in unfed; then one turn-back rule shared with F-25c6v; and neither before e40c14 shows whether F-25c4ej's slice B finds food at home.

## 1. The visits

Minutes are game minutes. "In with" is the hunger bar and the food points carried. "So for": from the first moment with an empty bag and the bar at 6 or less, to the visit's end. 0.0 means it got there as the visit ended.

| Seed | Player | In with | Visit | So for | Bar at the end | Fortress known | How it ended |
|---|---|---|---|---|---|---|---|
| 101 | Echo #1 | 2 + 0 | 4.5 | 4.5 | 1 | yes | lava |
| 20261030 | Kindred #1 | 6 + 0 | 4.9 | 4.9 | 4 | no | a piglin |
| 20261030 | Sol #1 | 4 + 0 | 4.9 | 4.9 | 2 | no | home |
| 20261030 | Echo #1 | 6 + 0 | 2.7 | 2.7 | 5 | no | home |
| 20261030 | Sol #2 | 8 + 0 | 19.4 | 15.4 | 3 | no | a piglin |
| 20261030 | Kindred #4 | 11 + 0 | 2.6 | 0.0 | 6 | no | lava |
| 303 | Sol #3 | 18 + 0 | 16.7 | 6.5 | 6 | yes | a piglin |
| 303 | Echo #5 | 19 + 0 | 13.6 | 1.8 | 4 | yes | a blaze's fire |
| 303 | Echo #6 | 20 + 5 | 55.3 | **46.9** | 0 | yes | its fire |
| 303 | Kindred #3 | 20 + 10 | 17.3 | 2.7 | 4 | yes | a piglin, on its way home for food |
| 31102026 | Kindred #1 | 20 + 0 | 9.2 | 0.0 | 6 | no | home |
| 31102026 | Echo #1 | 9 + 0 | 10.7 | 0.0 | 6 | yes | lava |
| 606 | Echo #1 | 9 + 0 | 21.6 | 15.8 | 0 | no | fire |

- **In all, 106 minutes:** 29% of the 363 spent in the Nether, 1.5% of play. Echo #6 is 47 of them.
- **None of these visits brought a rod home.** The one that dropped in the batch was Echo #6's, not picked up (CENSUS 2's page).
- **Hunger is not shown to have killed them.** It did not heal and could not sprint, but most deaths were lava, fire or piglins, as they were for fed players.
- 303 Kindred #3 is taken from CENSUS 2's page as knowing the fortress, from before; this read's own mark misses that.

## 2. What came of going home

| Player | Home with | Left to play | First food after | What it mostly did |
|---|---|---|---|---|
| 20261030 Sol #1 | 2 | 139 | 43 min, rabbit | hurt and out of food; back in at 105 min with 8 + 0, and died there |
| 20261030 Echo #1 | 5 | 124 | 93 min, mutton | hurt and out of food, 54 min |
| 31102026 Kindred #1 | 6 | 112 | 73 min, rabbit | hurt and out of food, 35 min |
| 31102026 Sol #1 | 9 | 77 | never | no way on, 28 min; hurt and out of food, 28 min |
| 202 Echo #2 | 16 | 67 | never | in water, 26 min |
| 202 Sol #2 | 17 | 11 | never | no way on |

**A death feeds a player:** it comes back with a full bar. Part of why the dead return sooner is that, and part may be which players walk home at all. Six is few. It is still a warning: on this build, home had no food to give.

## 3. The rule, in outline

**One measure: the hunger bar plus the points in the bag.** An empty bag on a full bar is about 40 minutes of walking about; on a bar of 6 it is none.

**A. Don't go in unfed (first, and the larger half).**
- Not into the Nether with bar and bag at 12 or less together. That is the turn-back line at the portal, 6, and as much again to work with, about 17 minutes. 13 of the 41 came in so.
- Slice B's floor asks for 12 points in the bag and looks for game, but goes through once its look is spent. This is the hard part under it.

**B. Turn back (one rule with F-25c6v).**
- At any stage in the Nether, its portal known: home once **bar + bag is at or under 6 + the walk home**. The walk is COMMS's measure: distance to its portal by its own rate, 0.025 a block until it has one.
- It then gets home at about 6, before it can no longer sprint.
- **Why not the bag alone, as F-25c6v has it:** 18 of the 41 came in looking for a fortress with 6 points or less in the bag. By the bag alone each turns round at the portal, four of them on a full bar.

**C. Home, and no game there either.**
- Held out of the Nether until bar and bag are over A's 12, not just over the line that turned it. Otherwise it goes in and turns round.
- While held: slice B's looks, at its own times (2 minutes in any 20), each on new ground; between them the trip's other work at home. Not a wait.
- **After an hour of play with no food found: open, the lead's to choose.** Held for ever, a player on a seed like 31102026 never tries again. Let in at 6 or less, it does what the four that came in so did: two died within 5 minutes, two went home. Suggested: let in if the bar is over 6, else stay and look on.

**Not cut short by B:** a rod or a pearl within reach, the way home with rods, and a fight. It is a next step, never a stop.

## 4. What it would cost

Nether time after each rule's line, given up if it turned there. Nothing is credited for what going home brings.

| Turn back at | Visits | At once on arrival | Minutes given up | Of play | Died after that point |
|---|---|---|---|---|---|
| Bag empty, bar 6 or less | 13 | 4 | 106 | 1.5% | 10 |
| **Bar + bag at 6 + the walk home** | 14 | 4 | 135 | **1.9%** | 11 |
| 8 + the walk | 17 | 5 | 154 | 2.1% | 14 |
| 10 + the walk | 21 | 9 | 170 | 2.4% | 17 |
| 12 + the walk | 23 | 13 | 183 | 2.5% | 17 |

- **Below: about 1.9% of play,** against slice D's 23.8%. It is small because players are in the Nether for 5% of their time.
- **At home: much more, and not priced.** The six above had 11 to 139 minutes left, and one crossed again. If home stays as empty as it was here, most turn-backs end that player's Nether for the run. That cost depends on slice B, which this build did not have.

## 5. In what order

1. **e40c14 first** (F-25c4ej's A and B in it). Run `tools/corpus/nether_hunger.py` on it. Two numbers decide: how many still come in at 12 or less, and how soon a player that goes home hungry has food.
2. **If home feeds them:** A with C, then B in one method with F-25c6v's.
3. **If it does not:** food at home is the row to work on, and a turn-back waits for it.

## 6. The lead's rulings (2026-12-22)

- **No turn-back now.** The order in section 5 stands.
- **F-25c6v's food turn-back comes here.** COMMS takes it and its hold out of the fortress search. The coverage search and the clock's turn-back stay with F-25c6v. **The code is kept, to be used again,** on `claude/f25c4eq-food-turnback-code-1222` at `62c81529`:
  - `StrongholdLeg`: `turnBack` (its food half and the measured walking rate), `carriedFood`, `reentryHeld` (its food half), and `MEAL`, `SPRINT_RATE`, `RATE_AFTER`. F-25c6v keeps the two methods for its clock, so the food rule goes back in as their second reason.
  - The FOOD case of `NativeNetherCoverageGameTests` (`withTooLittleFoodForTheWayHomeAndAMealItTurnsBackToItsPortal`), its helpers, and its Nether span, 128 each way, in `fixture-reach.json`. COMMS reports it passed all 7 rounds run on that head. It compares the bag alone; under bar and bag it needs its staging looked at.
  - F-25c6v's own case LEAN asks for no turn-back on one bread with a full hunger bar. Bar and bag are 25 there, so it can guard this rule too.
- **At home with no food found:** let in if the bar is over 6, else it looks on. How long it is held is taken from what e40c14 shows a look for food takes at home, not from the hour suggested above.
- **On e40c14, first of all: how many came in with an empty bag.** 20 of 41 here. Slice A is meant to bring it down.

## Limits

- One build, ten seeds, 41 visits; six homecomings. 303 has 13 of the visits.
- Hunger is read where a line says it and drawn straight between readings; where there is none after, it falls a point each 2.9 minutes. The starts of the hungry spells are good to a minute or two.
- The bag is rebuilt from what the crossing line says, pickups and meals. A meal the log does not name is taken as the best it held.
- "Would have turned" is a line crossed in a run that went on. It says nothing about what the player would have met instead.
