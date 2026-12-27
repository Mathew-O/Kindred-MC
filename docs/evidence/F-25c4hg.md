# F-25c4hg: up by hand, one block dug instead of three

A read of the twenty e40c16 games (runs 52068583141 and 52070287297). No code, no game played. [Scripts](f25c4hg/count.py) ([sums](f25c4hg/sum.py)); the rules below
were written before any figure.
**Result: not decided.** The recordings show the bag for 15 of the 183 climbs that count, 7% of the minutes at stake.

## What is seen

With no pickaxe a climb digs a staircase by hand: the block over the head, the landing, the landing's head. Three blocks a step; a pillar would dig one and put one down.
`wayUpBy` asks `pillarOut` first, but that acts only boxed in with the block over the head already open.

## Rules

1. A climb: a player's run of "Climb ..." goals in one life with a dry block cleared by hand. A death ends it, or 1,200 ticks with no such goal.
2. A step counts by the blocks dug for it by hand. A pillar spares all but one of them, and their share of the time. Digging out from under water is left out.
3. The bag is the count of blocks `wayBlockSlot` takes (`SEALING`) in a kept moment of the same life, from 1,200 ticks before the climb to 1,200 after it.
   With no such moment the climb is out of both sides.
4. Spared: the first so many steps as there are blocks.
5. Taken out: climbs for logs for a crafting table (F-25c4gz) or the shield (F-25c4gy), and climbs with eight walks back or more (F-25c6k33).

**The lead's marks:** 100 minutes left or more, an outline; under 50, the row rests; between, it waits for ten games with F-25c4gz and F-25c6k33.

## Counted

| | Climbs | Steps | Digging, min | At most spared | Bag known: climbs | At most spared there | **Spared** |
|---|---|---|---|---|---|---|---|
| All by hand | 387 | 2,681 | 626.0 | 427.1 | 40 | 40.5 | **36.4** |
| with turns (F-25c6k33) | 149 | 1,265 | 272.6 | 185.6 | 21 | 26.4 | 24.8 |
| logs for a table (F-25c4gz) | 43 | 286 | 88.3 | 63.4 | 3 | 0.7 | 0.7 |
| logs for the shield (F-25c4gy) | 12 | 38 | 5.4 | 3.5 | 1 | 0.4 | 0.0 |
| **Left** | 183 | 1,092 | 259.7 | **174.6** | 15 | 13.0 | **10.8** |
| Left, every climb for logs out | 107 | 760 | 186.6 | 124.6 | 11 | 11.1 | 8.9 |

- **By the letter 10.8 minutes is under 50. It says little:** 161.6 of the 174.6 minutes are in climbs whose bag nobody recorded, all of the ten dearest among them.
- **The most it can be is 174.6** in twenty games. That is with a full bag every time.
- **Where the bag is known it is mostly enough:** in 9 of the 15 for every step, in 5 there was no block at all. With 6,000 ticks allowed instead of 1,200: enough in 28 of 37, none in 8, 37.4 minutes spared of 39.7.
  Were the others like these, some 145 to 164 minutes would be spared. That is a guess: a kept moment is made when a player is stuck, dies or respawns, so these climbs are no fair sample.
- **Stuck minutes:** of the 259.7 digging minutes left, at most 13.8 are in climbs that touch a stuck spell (taken as the 3,600 ticks before the watchdog's mark). So this would save time, and hardly show in the stuck columns.
- **Deaths:** 2 of the 183 climbs ended in a death within a minute.

The first figure given for this, 488 minutes, was by a looser rule: any step up after hand digging, with no edges to a climb, nothing taken out and no look at the bag. By the rules here the same thing is 427.1.

## What is not in it

Whether sand, gravel, water or lava over the head would have refused the pillar; it can only take away. Dirt dug by hand gives a block back; it can only add.

## What would decide it

One log line as a climb's first block is dug by hand: the blocks in its bag, its height, and what the climb is for. Then ten games with F-25c4gz and F-25c6k33 in give the figure with no bag missing.
