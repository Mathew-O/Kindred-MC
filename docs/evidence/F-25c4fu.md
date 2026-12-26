# F-25c4fu — Stuck on its way to the End, it moves elsewhere again and again

Date: 2026-12-23
Agent / branch: Claude (REFACTOR), at the lead's word, on `claude/f25c4fu-moves-on-again-1223`, on F-25c6k24d's branch
Build: `674f002cc`, the travel class on it with its new assertion; without it the same with the move-again branch switched off (`953c59ac2`)
Status: every bar met; open until a live run shows it

## 1. The fault

A stall on the way to the End is counted as one stuck spell (F-25c6k3a1), and that spell brings one move elsewhere. In CI SPEED's longR1 on 707's kept world the player then went round over its portal for some
13,000 ticks. The clock saw it: the time is in its stuck minutes, and a line said once that it was still without headway. Nothing more was done about it.

## 2. The rule

- For each further 3,600 ticks of work at the step with no headway, another move elsewhere. The move's own time doesn't count towards the next, but it stays in the stuck minutes (the lead's): the stall isn't over for it, and up to half of a long one
  would drop out of them. The move at the spell itself is as before.
- Each takes the next of the four headings, on from the dig's heading at the spell, so three more go all the way round whatever turns the dig meanwhile.
- It holds for every step with one spell a stall: the walk to a portal, the travel to the stronghold, the dig there, the search for its room, and waiting for a feasible step.
- What the step had set aside is given back, as at its spell: with F-25c6k24d, the starts it never stood at.
- No further spell is counted, and headway ends it all.

## 3. The proof, set before any count

**STAGED** (`NativeMovesOnAgainGameTests`): a dig down to a portal, then the player shut in a cell within reach of it and unable to step in, with one passage out. The move for its spell goes another way.

| | without it ×10 | with it ×40 | Bar |
|---|---|---|---|
| 12 blocks down the passage within 12,000 ticks of its spell, counted stuck once, that move's time latched | **0 of 10** | **40 of 40**, 10,858 to 10,860 ticks after its spell, on the third further move | without it fails 7, with it 40 of 40 |
| The same, its dig's heading turned about while it is stuck | **0 of 10** | **40 of 40** | as above; before the mend it fails too |
| The classes of the steps it holds for (sealed portal, End leg watchdog, stronghold, room seen, fight for a drop, round the water) ×3 | – | **99 of 99** | as before |
| `NativeStrongholdTravelGameTests` (travel, dig, room search, nothing to do), its new assertion | – | **20 of 20 each** | 20 of 20 each |

Units: `LegHeadwayClockTest` (two new: a move for each of three clocks, none while one is under way, no spell; and a further move's time latched, none of it toward the next).

**Trials, uncounted:** the first scene's passage had a floor of barrier, which no route goes over, so it was made of bedrock. Then one run each: with it, down the passage 10,859 ticks after its spell, on the
third further move; without it never more than 5 down it.

**A first count is void** (`a88a178ba`: 23 of 24 when it was stopped; 0 of 10 without). In run 13 the third further move went the first one's way again, and the open way was never tried: each move turned on from
the dig's heading of that moment, and that had been turned in between. The stall keeps its spell's heading now. The second case turns the dig on purpose: on `a88a178ba` it goes as run 13 did. Counted from zero since.

**"Without it"** is the same head with the one branch that moves again switched off: the case reads the clock's count of moves, which the code before has not got.

**No gate (the lead's):** cleared as not reached. Its first line is "leg made no headway: …", 0 times in the six whole runs of 51300496632 and in 30 more (CI SPEED's). That line wants 3,600 ticks without headway,
so no corpus gate could reach this: the counts here carry all of it.

**One assertion changed, by the lead's ruling.** `NativeStrongholdTravelGameTests`' four cases watch two more clocks after the spell. They asked "set aside once", which was the old rule: one move, one thing set aside, then
nothing. On this change they failed for that alone, 0 of 12, and that is what the row mends. They ask now for one or two further moves, never one a tick, and one set-aside for the spell and one for each further move. One stuck
spell, one "Goal made no progress" move, never across, and all else stay as they were.

**The room search's further move comes right at the end of the two clocks:** in 6 of 20 runs 1 to 5 ticks after them. The spell's own move can take a clock by itself, and the next is due a clock of work after that. The case's last
step is asked again each tick, and waited for it.

## 4. Not claimed

- That a move elsewhere gets a player out of a pit like longR1's. It gives another chance every few minutes; the starts themselves are F-25c6k24d's, and a portal with none left is slice B's.
