# What the fortress search's ticks go to: e40c18, e40c19 and e40c20

Claude (CENSUS 2), 2026-12-28, at the lead's word; F-25c6v3, the read asked for on [the page before](README.md). No product code. The same 118 trips by players that know no fortress yet, 673,732 searching ticks.

**Diagnosis only:** the ground was made offline from the seeds. Nothing of it may reach the players' code.

## The answer

**A search moves at half a walk's pace, and four fifths of what it covers doesn't take it farther out.** The second costs more than the first, and most of that is lost at the turns, not in the digging.

| In 1,000 searching ticks | Blocks |
| --- | --- |
| a plain walk | 216 |
| what it covers, up and down included | 109 |
| of that, away from its portal | 42 |
| back toward it | 22 |
| **farther out in the end** | **20** |

- **It turns every 11 blocks in the middle,** after 128 ticks on a heading: 1,904 turns. Of the ways it gave up 2,316 of 2,872 (81%) ended with "no way on", 424 seen out, 132 with no headway. **Corrected the same day:** 1,230 of the 2,316 are shut-in players saying it over again; without them it is 66% ([turns.md](turns.md)).
- **From turn to turn it gets on straight for 62% of what it covers;** of those stretches put end to end only three tenths are left as ground gained.
- In trips that searched 2,400 ticks it had covered 247 blocks and got 105 out; at 9,600, 1,087 and 223.

## The marks

| Mark | Asked | Found | |
| --- | --- | --- | --- |
| Open ground in sight while it digs | 40% an outline, under 20% the ground is like that | **24%** (1,311 of 5,460) | between: to the lead |
| Within 104 blocks of a fortress, unseen, for want of a view | 6 trips | **0** (3 trips unseen; all three had a long view) | missed |
| Digging's ticks neither breaking, setting nor walking | a third | **17% measured, 24 to 27% reckoned for the games** | missed |

**The 24% are its walks, not its digging.** More than half of what goes by "Make a way" and "Cut through" is walking:

| Step | Share of the ticks so named | Open ground in sight ahead |
| --- | --- | --- |
| a block to clear, dig, bridge or climb | 43% | **5%** (109 of 2,278) |
| its walks between | 57% | 38% (1,202 of 3,182) |

So where it really digs or bridges there is no open way ahead. By that finer count the ground is like that; it was drawn after the read and moves no mark.

## 1. On what terms it digs (from the code, `StrongholdLeg.explore`)

A pass asks in this order:

1. **Below y 40:** "Climb above the lava sea".
2. **For 16 passes after a walk that failed or gained under 2 blocks,** or till it is 12 blocks on: "Make a way" (the cheapest way 12 to 24 blocks straight on, with digging, bridging and pillaring priced against walking), then "Cut through". No walk is asked for in that time, whatever opens up.
3. **"Explore", the walk:** only to a stand in one of three single columns, 24, 16 and 10 blocks straight ahead, up to 6 higher or lower. One block to the side doesn't count.
4. "Cut through" straight on; then "Make a way".
5. Another heading, "no way on"; with none left, a look round.

**The costs:** "Cut through" weighs nothing: it is taken whenever the three columns hold no stand and the rock ahead can be dug. Only "Make a way" compares.

**How often each is the reason.** The log names the turns' reasons, not these. From the ground, of the ticks spent on each:

| | None of the three columns had a stand | One had, and no walk leads there | One had, and a walk does |
| --- | --- | --- | --- |
| Cut through | 77% | 6% | 16% |
| Make a way | 32% | 33% | 35% |

The last column is mostly the 16 passes after a failed walk, or a walk there already named otherwise. The log can't part the two.

## 2. Where the ticks go (from the logs)

| | Ticks | Share | Blocks covered in 1,000 ticks | Farther out in 1,000 |
| --- | --- | --- | --- | --- |
| Make a way | 283,468 | 42% | 124 | 21 |
| Cut through | 259,934 | 39% | 89 | 22 |
| Explore | 53,840 | 8% | 137 | 12 |
| Climb above the lava sea | 47,074 | 7% | 163 | 26 |
| Look round | 20,379 | 3% | 10 | 0 |

- **The plain walk gets it no farther out than digging does.** It lasts 5 ticks in the middle before another step is named.
- **A block of netherrack costs 8 to 9 ticks and 2 to 3 of them are mining.** Measured, tick by tick: 1 to begin, 3 waiting for its record to be written, 2.5 to 4 mining, 2 till the next step begins. The games' own 8.2 ticks a block agree.
- **Why the wait:** each break is written down twice before it and once after, and each is waited for. With the step's own beginning and end that is 6 ticks, measured at 5 ms a tick; the games ran at about 10 ms, so the writes take them no more ticks than that.
- **Measured how:** eight searches of 6,000 ticks on the Nether's own ground in the test world, each tick logged by a throwaway line ([ticklog.patch](ticklog.patch)). Of 32,493 ticks so named 75% moved, 7% mined and 17% did neither. The games clear about twice as many blocks a tick, which gives the 24 to 27%.

## 3. On the ground

Every 100th searching tick, 6,739 of them, on ground made from the seeds, with the player's own way so far cut into it. The walk is our own: `Navigator.moves`, lava and drops as it counts them, up to 48 blocks off. In sight: a straight look from the eye to the place meets no rock.

**The ground is right:** where they mined nether gold on five seeds, 167 of 168 places are nether gold ore in it.

| While digging | Of 5,460 |
| --- | --- |
| open ground in sight, 16 blocks on or more, within 45 degrees of its heading (**the mark**) | 24% |
| the same, and 16 blocks farther from its portal | 14% |
| in sight 16 off or more, any way at all | 67% |
| in sight, any way, and 16 blocks farther from its portal | 27% |
| the same, and nowhere it has been | 21% |
| a walk ahead, in sight or not | 42% |

By seed the mark's figure is 6% (606) to 42% (303, 48 samples); by trip 24% in the middle, half of them between 9% and 36%.

## 4. What it can see

- **26% of all searching ticks have no view over 32 blocks;** 25% while digging. 606 has the most, 49%.
- **Three trips came within 104 blocks of the nearest fortress and never saw it:**

| Trip | Ticks within 104 | Nearest | Middle of the longest views | Samples with none over 32 |
| --- | --- | --- | --- | --- |
| e40c19 505 Kindred | 4,559 | 43 | 127 | 3 of 37 |
| e40c20 404 Kindred | 2,164 | 73 | 128 | 0 of 2 |
| e40c18 202 Kindred | 785 | 67 | 89 | 0 of 1 |

- Of those that did see one, nine had been within 104 for 1,800 ticks or more first, the longest 15,211. In none of the nine had more than half the samples no view over 32. One with 1,761 ticks did (e40c19 31102026 Kindred, 11 of 14).

## For the lead

1. **No outline by the marks.** The digging is what the ground asks for; seeing is not the trouble; the waits are under a third.
2. **What stands out is outside them: the turns.** 81% are "no way on", after 11 blocks in the middle. The search goes only north, east, south or west, looks for a stand on one line, and turns when that line ends. In 27% of the digging's ticks it saw open ground leading 16 blocks farther out, in any direction.
3. **A read that would settle it:** at each "no way on", what ended the way (the step, the drop, the lava), and whether open ground in its sight led farther out. The ground for it is made.
4. **The waits are no fault (the lead).** A person's client waits 5 ticks after each block it breaks: in 1.21.1's `ClientPlayerInteractionManager` `blockBreakingCooldown` is set to 5, looked up again here. With 2 to 3 ticks for netherrack that is 7 to 8 a block. Ours take 8 to 9; much faster would be faster than a person can.

**The lead's word, 2026-12-28:** accepted, and the row rests. Why the search turns is F-25c6v4.

## What this can't tell

- A tick is told by the lines round it, some 20 ticks apart, so a single step's length is rough; the sums are not.
- Water, mobs and other players' edits aren't in the made ground, nor what one player dug on an earlier trip.
- "In sight" is one line to one point; a player sees ground it isn't looking at by this count.
- The 24 to 27% are reckoned: 21,561 blocks at 6 ticks, and the measured 3.5% of other waits. The measured ground was the test world's, not the games'.

## To run it

`steps.py ROWS.json STEPS.json RUN ...` (ROWS.json from search.py); `terrain.py SERVER_JAR ROWS.json STEPS.json WORKDIR SEED ...`; `java -cp <companion-core's classes> Ground.java SEED.bin SEED.txt SEED.out` for each seed; `ground.py WORKDIR`. `ticks.py LOG` reads a log made with ticklog.patch.
