# F-25c4fg — cover and backing off by turns, with a skeleton shooting

Date: 2026-12-23
Agent / branch: Claude CENSUS 2, at the lead's word; found in [F-25c4ey2](F-25c4ey2.md)'s trials. **A read of consoles and code; nothing built.**

Status: open. The reads are done; whether it is worth building is the lead's to say.

## Why it leaves its blocks, by the code

`PortalRunCampaign.defend`: cover is given for a shooter that has the player as its target **and sees it** (`shooter`). Once the block stands and the skeleton sees it no longer, there is no shooter. The next rule down, for a player under 6 health,
is `backOff`: away from any mob that has it as its target within 16, seen or not. So the block that works is what makes it walk out, into the skeleton's sight again, where cover is given again.

## In play

Spells of "Take cover from skeleton" and "Back off from skeleton", 100 ticks apart at most, with three turns or more. The rows on cover left count every spell, those with one or two turns too:

| | e40c13 | e40c14 |
| --- | --- | --- |
| Spells | 34 | 31 |
| Died in the spell or within 100 ticks | 7 | 4 |
| Cover left for backing off, times, in all spells | 137 | 133 |
| ... a block set, then left | 58 | 51 |
| ... left before any block was set | 66 | 73 |
| ... the block refused | 13 | 9 |
| Spells with a set block left at least once | 24 | 25 |

- "Left before any block was set": most likely the same flip, while a walk from before still carries it in and out of the skeleton's sight. That is a reading; the consoles do not say whether the skeleton saw it.
- The row's 32 spells on e40c14 are 31 here, and its deaths differ by a few: this count ends a spell at a death.
- **Getting behind cover sooner did not help** (F-25c4ey2: 10 of 40 died with the walk ended at once, 8 of 40 without).

## What it costs

In the spells with three turns or more alone:

| | e40c13 | e40c14 | Both |
| --- | --- | --- | --- |
| A set block left | 40 | 45 | **85** |
| Dead within 100 ticks of it | 4 | 1 | **5** |
| ... shot by a skeleton | 3 | 1 | **4** |
| Health as the spell began, known in | 16 of 34 | 13 of 31 | 29 of 65 |
| ... median | 8.3 | 5.5 | |
| ... under 3 | 1 | 0 | 1 |
| ... 3 to under 6 | 7 | 8 | 15 |
| ... 6 or more | 8 | 5 | 13 |

- **Most did not begin nearly dead,** where it is known: 28 of 29 at 3 or more. Of the 11 that died it is known for 8: 3.0, 4.3, 4.5, 4.6, 5.0, 5.5, 5.6 and 12.5.
- **The health is the nearest reading** within 200 ticks before the spell or 20 after, from a fight's line or "badly hurt"; between those the console gives none.
- **How many were hit again after leaving a block can't be read from these consoles:** they have no line for a hit. E-40t's line, on main since train 66, says it for the next batch.

## If it is built: the terms, fixed before any code (the lead, 2026-12-23)

- **After fishing (F-25c4ey3), and after e40c15 is in.** E-40t's line gives the hits these consoles lack. If a hit within 100 ticks of leaving a block is rare, the row closes without being built.
- **What staying means:** it stays behind the block while the skeleton is where it last saw it and the player is under a health still to be chosen, **and it has an end.** Without one, five deaths saved become minutes stuck.
- **Judged as F-25c4ey2's AHEAD was:** 40 runs a side, by who is alive, one look at 20, the bars as they stood there. Not better there, it closes.
