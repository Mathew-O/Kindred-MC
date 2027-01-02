# The 80 piglin meetings of e40c18 and e40c19, split by what the player had when first told (a read, 2026-12-28)

Claude (FACTIONS A), at the lead's word. No code.

**The meetings are NETHER LAVA's** (`F-25c6n45-scripts/pigf.py` on `claude/f25c6n42-last-look-1228`, and its page `docs/evidence/eval/e40c19/nether-deaths.md`):
- fights of one player less than 600 ticks apart make one meeting, its first fight begun on a piglin;
- a meeting is a death when a death follows within 600 ticks of its last fight;
- that gives 80 meetings and 14 deaths, and every one of the 14 is the meeting's own player.

[pigsplit.py](piglin-meetings/pigsplit.py) counts them again from the two runs' recordings and consoles (e40c18 run 52176815722, e40c19 run 52234822854) and adds four things, read at the first fight's first frame. Every meeting is in [meetings.csv](piglin-meetings/meetings.csv).

**The question (the lead's):** is there one split where at least 6 of the 14 deaths lie and at most a quarter of the meetings (20)?

## The splits

| Split, at the first tell | Meetings | Deaths |
| --- | --- | --- |
| **piglins:** one | 71 | 9 |
| two | 4 | 1 |
| three or more | 5 | 4 |
| **health:** 18 or more | 54 | 11 |
| 10 to 18 | 16 | 2 |
| under 10 | 10 | 1 |
| **gold worn** | 1 | 0 |
| none | 79 | 14 |
| **a portal within 16** | 0 | 0 |
| none (the nearest 51.5 off, the median 172) | 80 | 14 |

**How each column is read:**
- **Piglins at the first tell:** those within 8 on the player's fight line within 40 ticks of the meeting's start, plus the one it was told of when that one is 8 or more off. A recording holds only the mob fought, so piglins 8 to 16 off are not counted.
- **Gold worn:** from F-25c6p8's "crosses with gold on" until the player's next death.
- **Portal:** where any player of that game first stood in the Nether after coming through, by then.
- **A block to stand behind:** can't be read. Only a death keeps the ground round it (the replay's box), so the other 66 meetings have no world to look at.

**Answer: no split at the first tell reaches 6 deaths.**
- The nearest is "told with 2 or more piglins": 5 of the 14 deaths in 9 meetings. With 3 or more it is 4 of 5.
- Health, gold and the portal split nothing:
  - 11 of the 14 began at 18 health or more;
  - gold was worn in one meeting, which ended alive;
  - no meeting began within 16 of a portal, the nearest 51.5 off.

**Over the whole meeting, 2 or more piglins does reach the numbers: 7 of the 14 deaths in 19 meetings.** "Over the whole meeting" means the piglins fought, or the most within 8 on any of its fight lines. But that is what came after, not what was there when first told:
- in 17 of those 19 the second piglin was first fought 41 to 452 ticks after the start;
- in the other 2, both deaths, no second was fought at all: one had 3 within 8 when first told, the other 2 within 8, 379 ticks in;
- 3 piglins or more over the meeting: 5 deaths in 9.

So by the lead's terms (what the player could have done otherwise when first told), it rests with this table. F-25c6p11 stays what there is, with the owner.

**If the lead reads the whole meeting as the split,** the decision it would rest on is "leave when a second piglin comes". That is a different rule from anything at the first tell, and these meetings don't say whether leaving was open to the player then: the ground can't be read.

## How to run it again

The layout is pigf.py's: `zc18/<seed>/<seed>/` holds that game's folder (replays, `usercache.json`) and `zc18x/<seed>/` its unpacked `encounters.tar.gz`; the same for `zc19`. The two consoles are read from the runs given:

```
python3 pigsplit.py <e40c18 run> <e40c19 run>
```
