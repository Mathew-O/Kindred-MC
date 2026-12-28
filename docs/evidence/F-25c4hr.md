# F-25c4hr: two or three steps that undo each other on the spot

Date: 2026-12-28
Agent / branch: Claude (COMMS), claude/f25c4hr-by-turns-1228, at the lead's word; found by CI SPEED (`eval/slow-work/e40c18.md`); the sister of F-25c4fp
Read: the consoles of e40c16 A and B, e40c17 and e40c18, forty full games
Status: **closed without code on 28 December: the trial of one step keeping the turn missed its mark ([section 6](#6-the-trial-one-step-keeps-the-turn)).** What follows is the outline as it stood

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

## 6. The trial: one step keeps the turn

**Why it was tried.** The mark of section 5 was reached: e40c19 12 official stuck minutes in three games, e40c20 147 in seven (33 in six without 31102026 Sol). A move elsewhere had been half a cure, so the lead asked for another one, tried on kept moments before any code: of the two or three steps that take turns, each goes on alone for 600 ticks, first the one asked for most often that never ran. No fight, breath, lava or fire waits for it.

**The mark, the lead's, sent at 13:30 UTC while the kept turn was being played:** with a start at 2,400 ticks at most 8 of the 25 plays at the five places where main stays may still be in, over at least four of them; deaths over all 55 at most main's and one. The start at 600 is told and not judged. *I read that message after the table, at 13:43; its words are those of the first order, which I had before the runs.*

**Played:** eleven moments kept at the start of a stuck spell in e40c19 and e40c20, five plays each of 7,200 ticks, main `a7ef2cc3d` and the same with the throwaway rule. In = not more than 8 blocks off for the last 1,800 ticks, and nothing gained.

| Kept moment | In, main | In, from 2,400 | In, from 600 |
|---|---|---|---|
| e40c19, 8675309 Echo 285800 | 1 | 0 | 1 |
| e40c20, 101 Sol 206800 | 3 | 3 | 3 |
| e40c20, 202 Echo 75220 | 3 | 5 | 4 |
| e40c20, 505 Echo 62340 | 5 | 4 | 5 |
| e40c20, 606 Kindred 145460 | 5 | 5 | 3 |
| **These five, of 25** | **17** | **17** | **16** |
| The other six, of 30 | 0 | 0 | 0 |
| Plays in which a turn began, of 55 | - | 1 | 3 |
| Deaths, of 55 | 0 | 0 | 0 |

**Missed: 17 where 8 were allowed. The row is closed.**

- **The turn was hardly tried.** It began in 1 play of 55 from 2,400 ticks and in 3 from 600, so the differences in the table are chance, and the trial does not show what a kept turn does once it begins. In 101 Sol's plays with one, 2 of 3 stayed in.
- **Ten of main's 17 stays are not this picture.** 505 Echo waits for daylight in 59 or 60 of 72 looks, 606 Kindred fishes in 54 to 67. The other seven do change between steps, but the rule saw its picture in few of them.
- **A start at 600 has 12 false alarms in 100** over six batches (24 of 206), over the limit of 5; 2,400 has 3.3 (4 of 122) and misses 505 Echo's first stay at its portal in e40c20.

**Its limits:** a replay starts with an empty list of steps, so 2,400 of its 7,200 ticks pass before a turn can begin; the kept ground ends 16 blocks out; five plays a place. REFACTOR's run of main alone found five more places where main stays, four of them older than e40c19; the kept turn was not played there.

## What this can't tell

- Ticks are reckoned between console lines, to some tens.
- Which steps can undo each other is a list of words, mine.
- A move at 600 ticks is taken to do what one at 3,600 did.

**Scripts,** in [f25c4hr](f25c4hr): `load.py` (games in folders e40c16 A `c16a`, B `c16b`, `c17`, `c18`), then `rule.py`, then `spells.py`.
