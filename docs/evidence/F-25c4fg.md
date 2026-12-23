# F-25c4fg — cover and backing off by turns, with a skeleton shooting

Date: 2026-12-23
Agent / branch: Claude CENSUS 2, at the lead's word; found in [F-25c4ey2](F-25c4ey2.md)'s trials. **A read of consoles and code; nothing built.**

Status: open. The first read is done; health at each spell's start is still to read; no definition yet.

## Why it leaves its blocks, by the code

`PortalRunCampaign.defend`: cover is given for a shooter that has the player as its target **and sees it** (`shooter`). Once the block stands and the skeleton sees it no longer, there is no shooter. The next rule down, for a player under 6 health,
is `backOff`: away from any mob that has it as its target within 16, seen or not. So the block that works is what makes it walk out, into the skeleton's sight again, where cover is given again.

## In play

Spells of "Take cover from skeleton" and "Back off from skeleton", 100 ticks apart at most, with three turns or more. Each time cover was left for backing off:

| | e40c13 | e40c14 |
| --- | --- | --- |
| Spells | 34 | 31 |
| Died in the spell or within 100 ticks | 7 | 4 |
| Cover left for backing off, times | 137 | 133 |
| ... a block set, then left | 58 | 51 |
| ... left before any block was set | 66 | 73 |
| ... the block refused | 13 | 9 |
| Spells with a set block left at least once | 24 | 25 |

- "Left before any block was set": most likely the same flip, while a walk from before still carries it in and out of the skeleton's sight. That is a reading; the consoles do not say whether the skeleton saw it.
- The row's 32 spells on e40c14 are 31 here, and its deaths differ by a few: this count ends a spell at a death.
- **Getting behind cover sooner did not help** (F-25c4ey2: 10 of 40 died with the walk ended at once, 8 of 40 without).

## Remaining

1. The health each spell began with. If most begin low, the thing to mend is earlier than the cover (the lead).
2. Then a definition.
