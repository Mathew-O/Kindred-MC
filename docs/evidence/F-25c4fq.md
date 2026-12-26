# F-25c4fq — Two errands by turns: a rule tried on paper

Date: 2026-12-26
Agent / branch: Claude (COMMS), `claude/f25c4fq-paper-1226`, at the lead's word
Build: none; the consoles of e40c14 (`7e487ead`, ten seeds)
Status: at rest, no code; the second batch does not meet its terms either

## The rule tried

Once the same two errands of the trip's own step loop (`StrongholdLeg`) have changed over three times within 1,200 ticks with no gain, the one that took over is kept. The lead's test: if it begins more often where nobody was stuck than in stuck spells, it is not built.

## The furnace's loops are not this row's

Of the 11 stuck spells it reaches, 7 (20261030 Sol, 303 Echo, 404 Sol and one short one of 606 Sol) change between the shield's two steps. For the first three the consoles show the wait at the furnace just before, and the iron never taken out: counted as held within 16 blocks of the furnace and not beyond. F-25c6k7b, on main since, takes it out first. Not replayed on main. The short one of 606 Sol was not traced.

## The rest, by [the script](F-25c4fq/changeovers.py)

Of the batch's 157 stuck spells, the shield's own pairs left out:

| Change-overs to begin | Stuck spells | Minutes left in them | Begins elsewhere | Of those, a minute or more with no gain |
| --- | --- | --- | --- | --- |
| 3 | 4 | 9.7 | 142 | 17 |
| 3, within 8 blocks | 4 | 8.9 | 120 | 15 |
| 6, within 8 blocks | 3 | 7.1 | 34 | 9 |
| 10, within 8 blocks | 2 | 5.4 | 12 | 4 |
| 20 | 2 | 4.9 | 2 | 1 |

With them in, three change-overs give 11 spells and 26.6 minutes, and 174 begins elsewhere. **So the rule as set fails its test.** The 20 was picked with this table in view and would need another batch.

Limits: gains are the pick-ups, crafts and smelts a console prints; a tick between two dated lines is estimated; "elsewhere" is outside a recorded spell, not proof that all was well.

## The second batch: its terms, set by the lead before any of its consoles

RUNNER 2's ten games on main (`main-t72c`), by the same script with `20 8`: twenty change-overs of the same two errands within 1,200 ticks and 8 blocks, with no gain. It is built only if it begins in at least three stuck spells, leaves at least ten minutes in them, and begins elsewhere no more often than in spells. Otherwise the row stays at rest. The same run says whether the furnace's loops are gone.

### Read: the terms are not met, and the row rests

Run 51928218500, main `624e3df2d`, ten games of three players, 132 stuck spells. The same script gave the first batch's figures again beside it.

| `20 8` | Asked | Found |
|---|---|---|
| Stuck spells it begins in | at least 3 | **2** (202 Echo, 101 Kindred) |
| Minutes left in them | at least 10 | **3.5** |
| Begins elsewhere | no more than in spells | 2 (505 Kindred, 202 Echo) |

- 202 Echo and 505 Kindred change between the shield (down for iron) and food (up for animals); 101 Kindred between a sword (up for logs) and blocks (down for stone).
- **The furnace's loops are gone from this batch:** no change between the shield's own two steps, by `20 8` or by the lead's first rule (`3 0`), where the first batch had 7 spells of it. F-25c6k7b's line is in 9 of the 10 consoles.
- The first rule, for comparison: 2 spells, 5.1 minutes, and 117 beginnings elsewhere.

## The two left

- **505 Kindred, 209,860:** the iron's stair has no next step at Y 42, over water as far as can be told, and food's climb takes it up one, where the stair has its step again.
- **606 Sol, 67,180: a plain fault of its own, two rules that disagree on water.**
  - `FollowUps.atHand` puts the water bucket ahead of the pickaxe when any water it knows is within 16 blocks. `fillWater` leaves water under the open sky for daylight when the player is below ground at night. So such water comes first and cannot be filled from, and the player tunnels to look for some.
  - What the capture of the spell shows: its table at 186, 49, -53, in reach along its own tunnel (x 187 to 194), with 871 cobblestone, 28 sticks and one pickaxe in hand. It came back to the table 36 times and no craft was ever given, nor refused. So at the table another step was ahead of the pickaxe. At x 194 that step fell away and the pickaxe had its turn.
  - The sea's surface there is at Y 62. A cell of it at x 184 is 15.8 blocks from x 193 and 16.4 from x 194, which is where the choice turns.
  - Not shown: which water cell it knew then. The capture lists none, but its box ends at Y 57, below that surface. A staged case has to show it.
