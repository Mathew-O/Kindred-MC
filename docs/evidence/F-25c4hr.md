# F-25c4hr: two or three steps that undo each other on the spot

Date: 2026-12-28
Agent / branch: Claude (COMMS), claude/f25c4hr-by-turns-1228, at the lead's word; found by CI SPEED (`eval/slow-work/e40c18.md`); the sister of F-25c4fp
Read: the consoles of e40c16 A and B, e40c17 and e40c18, forty full games
Status: **an outline, no code. It rests on its mark (section 5), by the lead's word of 28 December**

## What decides it

- **False alarms: 10 of 109, 9 %,** with one condition more than the outline had: for the last 300 ticks it has stood in no cell new to these steps. Without it 18 of 121, 15 %.
- **What is left is small.** In e40c18 45 official stuck minutes lie in such spells; **33 of them have "its own way back" in them, F-25c6k48's ground. 12 do not.** In e40c17 9 of 12, so 3 do not.
- **The move is half a cure.** In 40 spells the watchdog or F-25c4fp began a move: out for good within 1,200 ticks in 21.

**So: not now.** After F-25c6k48 it would have some 15 stuck minutes in these twenty games to work on, and end about half of its spells.

## The rule read here

It acts at the first step at which all of this holds:
- 20 steps, 600 ticks, all within 5 blocks along each axis, of three kinds at most, taking turns (one in ten may repeat);
- at least two of the kinds, three times each, can undo each other (below);
- nothing gained since the first of them;
- no cell stood in during the last 300 ticks that it had not stood in before in these steps;
- no move elsewhere under way. Once in 1,200 ticks.

**1. Gained:** anything picked up but what it digs or had dropped itself; something crafted, smelted or eaten; a stage. Height and new ground are in the box and the cells. **Health is not in the consoles step by step:** in code a gain of two would count, here it could not be asked.

**Never one of a pair:** a clear (with its advance or step), a cast and its fill, set and strike, a branch mine, cutting through, a place, a craft, a wait, a fight or a flight, Dig in, seal, fishing, a hunt, the frame's own steps, "Walk to", "Clear the way to" and "Mine" of one thing, and the pillar out of a hoglin's reach with its jump down.

## 2. False alarms over forty games

A false alarm: main was out by itself within 1,200 ticks, over 5 blocks off and not back for 1,200, with no move and no death. A spell: such steps at one place with no more than 3,000 ticks between.

| Steps, ticks, new cells allowed | Spells | Out by itself | Minutes from there till out, the rest |
|---|---|---|---|
| 20, 600, any | 121 | 18, 15 % | 621 |
| **20, 600, none** | **109** | **10, 9 %** | **606** |
| 20, 1,200, two | 95 | 9, 9 % | 548 |
| 30, 1,200, two | 79 | 6, 8 % | 474 |

Till out is counted for 12,000 ticks at most. Longer or more steps gain little and lose minutes.

**What the move would have cost in the ten:** main was out in 166 to 1,019 ticks. After F-25c4fp's 40 early moves in e40c18 the next step of the plan came at 137 ticks at the median, three in four within 393, the longest 1,327; none was followed by a death within 1,200. So some ten seconds each. A reckoning, not a replay.

## By batch and kind

| | Spells, out by itself | Minutes till out | Official stuck minutes in them |
|---|---|---|---|
| e40c16, twenty games: a block dug and filled under the water | 27, 0 | 270.0 | 3 |
| e40c16: own way back in it | 12, 1 | 44.5 | 21 |
| e40c16: else | 40, 3 | 212.3 | 54 |
| e40c17: own way back in it | 3, 0 | 7.5 | 9 |
| e40c17: else | 4, 1 | 4.2 | 3 |
| e40c18: own way back in it | 13, 2 | 48.1 | 33 |
| e40c18: else | 10, 3 | 19.0 | 12 |

- **e40c16's first line is F-25c4gv's fault,** two players, 505 Echo and 8675309 Kindred. None in e40c17 or e40c18.
- **Most of it is not counted as stuck:** till out and stuck are different clocks, and new ground or a gain of any kind resets the second.
- CI SPEED's 18.8 and 49.7 are of a like measure, read inside the stuck windows alone and with fewer things counted as gained.

## 3. The pair afterwards

- **The same steps again within 6,000 ticks of the first move: 6 of 40 spells;** none of the 21 that were out within 1,200. CI SPEED has 11 of 36 windows within five minutes, by its own measure.
- **Which of the two to set aside has no general answer.** One walk of the pair, and one only, that ends in the same one or two cells time after time: 29 of 99 spells. Two or more: 24. None: 46.
- So, if built, **nothing is set aside the first time.** A second act at the same place within 6,000 ticks sets that one walk aside for 1,200, where there is just one. Never a step out of the water, out of danger, or a dig.

## 4. Its limits

- **F-25c4fp:** a player with no step. Here it always has one. "Waiting for a feasible step" may be one of the three.
- **F-25c6k48:** by its own [measure](https://github.com/Mathew-O/Kindred-MC/blob/claude/f25c6k48-own-way-back-1227/docs/evidence/f25c6k48/turns.py) 6 stays and 18.0 minutes in e40c18, three games; in e40c17 the 5 and 15.0 of its page. **Three of the six are 31102026 Echo's, with "Get out of the water" by turns in them.** REFACTOR ran them through its rule: it acts there, at about the tenth to twelfth asking, on the dry cell at 10 or 11, 63, 160. Whether the climb from there gets Echo out is not shown; if not, F-25c4eo10 opens.
- **F-25c4gb:** the frame's steps are left out here.
- **A move elsewhere that goes to and fro itself** ("make a way elsewhere", "dig toward elsewhere": 505 Echo and 505 Sol of e40c18) is not this rule's: it would begin the move that is failing. 13 spells in forty games: [F-25c4hu](F-25c4hu.md).

## 5. The mark

**To build it,** by [spells.py](f25c4hr/spells.py) over the first ten full games with F-25c6k48: 15 official stuck minutes or more without "its own way back", in three games or more. At 6 or fewer it is closed. Between, ten more games. (e40c17 3, e40c18 12.)

**If built:** those minutes halved over the next ten.

## What this can't tell

- Ticks are reckoned between console lines, to some tens.
- Which steps can undo each other is a list of words, mine.
- A move at 600 ticks is taken to do what one at 3,600 did.

**Scripts,** in [f25c4hr](f25c4hr): `load.py` (games in folders e40c16 A `c16a`, B `c16b`, `c17`, `c18`), then `rule.py`, then `spells.py`.
