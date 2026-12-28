# Why the fortress search turns: e40c18, e40c19 and e40c20

Claude (CENSUS 2), 2026-12-28, at the lead's word; F-25c6v4, after [the read of its pace](pace.md). No product code. The turns said to be for "no way on" in the 118 trips by players that know no fortress yet: 2,315 lines.

**Diagnosis only:** the ground was made offline from the seeds. Nothing of it may reach the players' code.

## The answer

**It asks for the way while it is in the air, and takes the silence for "no way on".** A search is asked again as it walks. Mid-jump or mid-fall `buildRoute` answers nothing, by its own first lines: "plan on landing". `explore` takes that nothing as a refusal, gives the heading up and turns.

- **In the test world, each reason logged: 104 of 164 real turns (63%) came in the air,** in all eight players.
- **In the thirty games: 464 of 1,085 (43%) had no floor under the player.** That is the least it can be: a jump with ground under it doesn't show.
- **From where it stood there was a way on:** at 96% of the 1,085 our own planner, asked on the made ground, finds a whole way 12 blocks or more straight on along the heading given up.

## First, a correction: more than half the lines are no turns

1,230 of the 2,315 come from players shut in on all four sides, who say it again and again without going anywhere. 718 are one trip's (e40c18 606 Sol, in its portal). That leaves **1,085 real turns,** in 92 of the trips.

[The page before](pace.md) had 81% of the given-up ways end in "no way on". Without the shut-in ones it is 66%: 1,085 of 1,641. Its 11 blocks from turn to turn come from the goals, not from these lines, and stand.

## The marks

| Mark | Asked | Of all 2,315 lines | Of the 1,085 real turns |
| --- | --- | --- | --- |
| 1. One cause | 40% | **shut in with lava at the step, 44%** (1,015), 1,004 of them in 606's portal in one game; in the air 23% (524) | **in the air, 43%** or more |
| 2. New ground in sight, 16 farther out, with a walk to it | 40% go on, under 20% rests | **16%** (371): rests | **33%** (358): between |

**The marks go by the letter, on the 2,316 they were set on (the lead): one isn't redrawn after the read.** So mark 1 names the players shut in with lava at the step, all but 11 of the lines from 606's portal in one game; it gets a row if e40c21 has it again. Mark 2 rests. No dry run (3).

**The build below doesn't hang on a mark.** It stands on a fault shown in the code and in the players' own state, 104 of 164.

## 1. What must fail together, and which did

At the first heading of a pass: no stand in the three columns, nothing from `tunnelStraight`, nothing from `makeWay`.

| | In the test world, 164 real turns |
| --- | --- |
| `makeWay` asked in the air | 104 |
| an earlier hopeless plan remembered, not planned anew | 39 |
| planned, and no step gets nearer | 21 |

With 93 of the 104 in the air the tunnel refused for a drop ahead: the player was over it, on its own way across or down.

**On the made ground, at the games' 1,085:**

| The tunnel | Turns | |
| --- | --- | --- |
| a drop ahead | 461 | 42% |
| would dig, or go on: refused for something the ground doesn't show | 382 | 35% |
| a step down under y 40 | 158 | 15% |
| lava at the step or by the block | 58 | 5% |
| other | 26 | 2% |

| The made way, with 64 blocks in hand | |
| --- | --- |
| whole, 12 blocks on or more | 96% |
| whole, and it begins with a walk | 67% |
| no step at all | 1% |

- **Not the node limit, and not the cost:** under 5% of the plans ran to 2,500 positions.
- **The later headings of a pass** are given up with `makeWay` never asked. In the test world 44 of the 164 gave up a second one so. The games' logs say only the first.
- With no block in hand 80% still have a whole way.

**What a turn in the air costs besides the turn:** the unseen ground it was after is counted as missed, and missed twice it is left out for 7,200 ticks (`coverEnded`).

## 2. What was in sight

Ground its eye had a line to, not within 8 blocks of where it had been on that trip, 16 blocks or more farther from its portal, with a walk there by our own `Navigator`:

- 358 of the 1,085 real turns, 33%; from 7% (606) to 68% (20261030), leaving out seeds with under ten turns.
- With no floor under it 44%, with one 25%.
- Such ground by a walk, in sight or not: 61%.

## What would mend it: F-25c6v5, for REFACTOR (the lead)

**While in the air on the fortress search, `explore` gives no new answer:** the step under way goes on, and it is asked again on landing. No heading given up, nothing counted as missed. F-25c6k18 has the same rule for another caller, and `inTheAir`'s own words ask for it: "A caller that takes that nothing as 'no way' asks this first."

- **It uses nothing the player doesn't know:** only whether its feet are on the ground.
- **What it is worth isn't known.** It takes away two real turns in five at least. How much farther out that brings a search the reading can't say; a STAGED case and the full games would.
- **What to watch:** a player that hangs in the air without landing (on a rim, in a vine) must not wait for ever.
- **Ground in sight (2) after that,** if at all: with the turns in the air gone the count would be another.

## What this can't tell

- "No floor under it" is the made ground with its own way so far laid in. A block it placed that no line places counts as none, so some of the 464 may have stood on one. The test world's 63%, read from the player's own state, says the share isn't too high.
- The test world's eight searches are not the games: other ground, and one player each.
- The bag's blocks at a turn aren't known; 64 is assumed.
- What a "would dig, or go on" was refused for (a cell set aside, a dead end of its own digging) isn't in the log.

## To run it

`noway.py find ROWS.json WORKDIR RUN ...`, then `java NoWay SEED.bin SEED.nw SEED.nwo` for each seed (compiled with Ground.java against companion-core), then `noway.py read WORKDIR`. WORKDIR/SEED.bin is terrain.py's. `airturns.py LOG` reads the throwaway log of [ticklog.patch](ticklog.patch).
