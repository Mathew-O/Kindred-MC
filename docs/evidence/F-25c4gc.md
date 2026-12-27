# F-25c4gc — Badly hurt with nothing to eat and no pickaxe, it makes one from its pack before it climbs

Date: 2026-12-26
Agent / branch: Claude, CI SPEED (claude/f25c4gc-pickaxe-first-1227; the read on claude/ci-speed-1226-hungry-climb), at the lead's word; found by COMMS (`zombies-t74.md`, claude/zombies-t74-1226)
Build: on F-25c6n31's head `75b10ef86` (#1133), which changes `pickaxeFirst`'s ground
Status: open (rule *a* built, read and accepted by the lead at `ec8ae18e3`; counted: one bar missed, MAKINGS 38 of 40)

## The rule first asked about, dropped

On the errand "hurt and out of food", below ground, with a pickaxe that lasts the height and blocks to spare: its own stair first, begun where it stands and shut behind it, and the walk back only if no stair can be begun. If fewer than half of the errand's deaths were on the walk back, the rule is a different one.

## What was read

Main-t72c (51928218500), main-t73 (51958795321) and main-t74 (51981105459), ten games each: every death by any killer whose errand was "hurt and out of food", before its last threat began or at its end. 79 of 301 deaths. Each with its replay, for what it carried: [deaths.csv](eval/hungry-climb/deaths.csv), by the [scripts](eval/hungry-climb/scripts), which need COMMS' `tl.py` and `sel.py`.

## 1. Where they were when the last threat began

| | main-t72c | main-t73 | main-t74 | All |
|---|---|---|---|---|
| **Walking back** | 3 | 8 | 13 | **24** |
| In its own cut | 2 | 2 | 7 | 11 |
| On top, looking for animals | 17 | 11 | 8 | 36 |
| At other work, the errand begun later | 3 | 2 | 3 | 8 |
| All | 25 | 23 | 31 | 79 |

- **Fewer than half were on the walk:** 24 of 79, and 13 of 31 in main-t74. Counted at any moment from the threat's start to the last errand step, 31 of 79.
- **On the climb alone, the walk is the larger part:** 24 of 35.
- **By killer, all 79:** skeletons 30, zombies 28 and a zombie villager, creepers 7, falls 8, spiders 3, a witch 1, a wall 1.

**The rule would have reached 2 of the 24 walkers.** 18 had no pickaxe at all, and 4 had one too worn for the height (three uses a block). Of the 2:

- **202 Kindred 196009 (main-t74)** was on its own stair already and dug from Y 18 to 28. The stair opened into a cave. There the errand and a walk to gravel, "on the way, for what comes later", took turns for some 150 ticks at 3 health. It turned to the walk back 9 ticks before the skeleton.
- **404 Kindred 287916 (main-t72c)** had 3 blocks to shut anything with.

That is how main is built: "its own way back" (F-25c6k16) is given only to a player without a pickaxe that lasts. With one, the stair already comes first unless the walk is at most three steps for each block of height.

## 2. Stair against walk

Measured over all climbs for food in the thirty games:

| | Hours | Ticks for each block of height, all | Median of the stretches that rose 4 or more |
|---|---|---|---|
| Stair with a pickaxe | 4.7 | 50 | 63 |
| Stair by hand | 8.6 | 436 | 351 |
| Walk back | 1.9 | 96 | 13 |

The all-in figure holds every stop and turn; the median only what went well. Ticks between two known ones are reckoned by lines. A walk's stretch is often short, so its median is rough.

- **For their median height, 27 blocks where it is known, a pickaxe's stair is about 1,350 to 1,700 ticks,** a walk that goes well about 350. Its wear is about 80 uses; a new stone pickaxe has 131.
- **By hand it is about 9,500 to 11,800 ticks.** For the 18 without a pickaxe the stair is no answer.
- The walkers had walked 0 to 3,854 ticks on the errand before the threat, the median 333.

## 3. What open rules hold

- **F-25c6k35** (two or more at once, by its dig): 3 of the 24 walkers and 2 of the 11 in their cut had two or more within 8.
- **F-25c6k30** (stopped to fight and given no fight): none of the 35 on the climb had five or more such stops in its last threat.
- **F-25c6k36** (the night's dig): 2 of the 79 died by night. The errand is not given at night.
- **F-25c4fz** (makes a pickaxe from its pack first) holds only on the way to the portal, not on this errand.

**[F-22c207](F-22c207.md)** (the stair and the walk back take turns) is another fault: 8 of the 79 had such a climb in their last 1,200 ticks, and the 5 walkers among them had no pickaxe.

## What might be a rule instead

None is built, staged or shown to save anyone.

| | Reaches, of 79 | What is not known |
|---|---|---|
| **a. No pickaxe held, a stone one's makings in the pack: make it before the climb** (F-25c4fz's own steps, asked on this errand too) | 10, of 41 without a pickaxe; 6 of them walkers | Whether the makings were there for long, and a table's room |
| **b. Its cut shut behind it,** dug by pickaxe or by hand | at most 9: of the 11 in their cut, those with 16 blocks or more. 8 of the 11 died to zombies | From which side the mob came |
| **c. The search on top** | 36, the largest group. 20 are seed 404 and 10 seed 707 | What a careful player would do there |

The turns taken by the gravel in 202 Kindred's climb are a fault of their own: other work takes the turn between two steps of the errand 1,801 times in the thirty games, 706 of them "inventory full" or going for something needed later. Whether that costs lives is not shown: only this one death was read so.

## Rule a: how long the makings had been there

The lead's bar: 200 ticks or more in at least 6 of the 10. **Met, 10 of 10.** By the last pickup or craft that a stone pickaxe needed, and the last sign of a pickaxe held:

| | Makings whole and no pickaxe, ticks before the death, at least | Errand begun, ticks before |
|---|---|---|
| main-t72c 404 Sol 192458 | 20,153 | 1,006 |
| main-t72c 707 Kindred 201683 | 6,184 | 9,793 |
| main-t72c 707 Echo 104559 | 8,574 | 8,576 |
| main-t73 101 Kindred 230886 | 547 | 796 |
| main-t73 20261030 Sol 177502 | 29,945 | 625 |
| main-t73 404 Kindred 264845 | 19,188 | 847 |
| main-t74 20261030 Kindred 199754 | 11,863 | 10,945 |
| main-t74 20261030 Echo 241710 | 9,377 | not said |
| main-t74 404 Sol 219432 | 69,178 | 4,022 |
| main-t74 606 Sol 56320 | 1,630 | 8,844 |

101 Kindred's lay 215 ticks before its last threat began, the shortest. Four of the ten died on top, their climb behind them. Whether a table had room is not known.

### Outline

- **Where:** in the errand, below ground, before `wayUp`: `StrongholdLeg.pickaxeFirst`, the one place that makes it. F-25c6n24 (CENSUS 2, claude/f25c6n24-way-home-1226) already has it called from the Nether by a thin call of its own and its line told apart by place; this would be a third call and no third maker. **It builds on F-25c6n24's form, so it waits for that to land.**
- **When:** what `pickaxeFirst` asks already (on the ground, not in water, none held, the makings in the pack, nothing after it within 16), and besides no fight, flight or hurt in the last 100 ticks.
- **Never** a walk, a gather or a block broken for it. If no step can be given, the climb goes on as today.
- **After it** the table back in hand, 200 ticks at most, as there. Then `wayUpBy` chooses as for anyone with a pickaxe.
- **Not touched:** the search on top, the night, the climbs for logs and water.

### Cases, STAGED, with bars

| Case | Ground | Bar |
|---|---|---|
| MAKINGS | a cave 20 below the sky with a way in; 5 health, food 8, nothing to eat; 2 logs, 13 sticks, 64 cobblestone, no pickaxe | main: no pickaxe in 1,200 ticks in at least 7 of 10; with it one within 200 and its table back within 200 more, 40 of 40 |
| A MOB AFTER IT (guard) | the same, a zombie coming for it from 12 off | nothing begun while it comes, 40 of 40 |
| A PLANK SHORT (guard) | the same, a plank short of its table | it climbs as today, 40 of 40 |
| A real one | 606 Sol 56320's or 101 Kindred 230886's kept moment, whichever still holds its makings some way before the death | a pickaxe in 10 of 10, none on main in at least 7 |

Then the classes three times and one gate. On the ladder: its own line, and the errand's deaths without a pickaxe that had the makings: 10 in these thirty games.

## Deaths for each block risen, at 10 health or less

| | Deaths | Blocks up, net | Ticks | Blocks for each death |
|---|---|---|---|---|
| Stair with a pickaxe | 6 | 5,227 | 282,600 | 871 |
| Stair by hand | 3, or 4 with one whose health is not known | 1,211 | 538,344 | 404 or 303 |
| Walk back | 21 | 770 | 124,427 | 37 |

**By hand comes out at a ninth to an eighth of the walk's deaths a block, but on 3 or 4 deaths.** Were it really a quarter, so few would still come up 6 to 13 times in 100. Too thin for a rule; left. A walk also goes along the level, which its blocks up don't show, and by hand a block takes 436 ticks.

## The search on top: rain, the hour, health, the killer

All 36, by the kept moment of each death.

- **Rain: 11 of 36 (31%),** none in thunder. Of all 753 kept Overworld moments 112 (15%) are in rain. By chance that would come 1 time in 77. It is more than a fifth, not far more. 707 has 5 of its 10, 404 5 of its 20, 606 1. How much of the *search* was in rain the log does not say.
- **Killers in rain:** zombies 4, skeletons 4, creepers 2, a fall 1. In the dry: skeletons 9, zombies 7, creepers 3, falls 4, a spider 1, a wall 1.
- **The hour stands out more: 18 of 36 died in the day's first 3,000 ticks,** which hold 20% of the time spent searching. **But it is one seed.** 404: 14 of its 20 deaths in 23% of its search, 13.6 deaths an hour searched against 1.7 later in the day. 707: 3 of 10 in 21%. The other eight seeds: 1 of 6 in 18%.
- That fits the errand's own rule: it is held through the night and given at first light, with the night's mobs still about. The hour was looked for after the fact.
- **By 500 ticks, at 10 health or less, it does not fall off by 1,500,** which was the lead's bar for a rule. No rule is filed; the next ten games are to be watched.

| Ticks from first light | 404: ticks searched | deaths | an hour | The other nine: ticks searched | deaths | an hour |
|---|---|---|---|---|---|---|
| 0 | 6,640 | 4 | 43.4 | 19,960 | 0 | 0 |
| 500 | 11,220 | 2 | 12.8 | 21,560 | 2 | 6.7 |
| 1,000 | 12,850 | 0 | 0 | 20,830 | 0 | 0 |
| 1,500 | 12,460 | 3 | 17.3 | 18,360 | 2 | 7.8 |
| 2,000 | 11,290 | 2 | 12.8 | 19,080 | 0 | 0 |
| 2,500 | 10,240 | 3 | 21.1 | 18,180 | 0 | 0 |
| 3,000 | 9,910 | 1 | 7.3 | 17,810 | 1 | 4.0 |
| 3,500 | 11,500 | 0 | 0 | 19,720 | 0 | 0 |
| 4,000 to 12,000 | 193,350 | 3 | 1.1 | 357,860 | 10 | 2.0 |

  In 404 the first 500 are the worst, but 1,500 to 3,000 (8 deaths, 16.9 an hour) are no better than 0 to 1,500 (6, 14.1); it falls off after about 3,000. In the other nine seeds the first 1,500 are like the rest of the day, 2.3 an hour against 2.0. 404's 14 are from 9 mornings. The deaths are all 36, whatever their health; three are later than the table: 404 Sol 276169 at 12,169, 707 Sol 60078 at 12,078, and 404 Sol 143995 at 23,995, five ticks before first light.
- **Health as the search began:** 0.3 to 10.8, the median 4.5, for the 34 where it is known.

## What this can't tell

- The step is the last one that was not a fight's, before a threat with no gap over 300 ticks. A script sorted them; two were read line by line.
- What a player carried is from its death's replay. A pickaxe that broke earlier on the same errand does not show.
- Hours on the errand with and without a pickaxe are not in the log, so the 41 of 79 has nothing to be set against.

## Rule a in e40c17's ten games, before it was built

Run 52113845892, main `e511f4021`: 70 deaths, 26 of them on this errand by the same script (the lead's 21 are those in the Overworld under 10 health with nothing to eat and too hungry to heal). 24 have their replay.

- **No pickaxe held: 13 of the 24. The makings beside it: 3,** two walking back and one on top:

| | Makings whole, last pickaxe seen, ticks before the death | In the pack |
|---|---|---|
| 20261030 Echo 213094, walking back | 28,506; 56,764 | 9 sticks, 2 planks, 2 logs, a table, 461 cobblestone |
| 606 Echo 197698, walking back | 38,897; 43,007 | 3 sticks, a plank, a log, 52 cobblestone |
| 20261030 Sol 229212, on top | 24,457; said to be without one at 45,899 | 25 sticks, 47 logs, 138 cobblestone |

- The two with no replay add none that is known: 202 Sol 140615 held a pickaxe 1,566 ticks before its death. 202 Kindred 142319 held one 674 before and dug by hand at the last; what was in its pack isn't known.
- The lead's line for building it was two or more. Ten in thirty games and three in ten are the same rate.

**The mark, set by the lead before the code, for the first ten full games with it:** deaths on the errand without a pickaxe though the makings were there: none, done; 3 or more, back.

## As built

- **Where:** the errand's branch below ground, before `wayUp`: `StrongholdLeg.pickaxeBeforeTheClimb`, a third call of the one `pickaxeFirst`. That now takes how its line tells the errand and the row; its other two callers' lines are as they were.
- **When:** `pickaxeFirst`'s own conditions, and quiet: no fight, flight or hit by a mob in the last 100 ticks. Once begun it goes on by `pickaxeFirst`'s own bounds.
- **Hunger's own hurt doesn't count as a hit.** At food 0 it hurts every 80 ticks, and a starving player would never have been quiet. So it goes by the attacker, which the game forgets 100 ticks after the hit.
- **Its line:** "makes a pickaxe before it climbs for food" with this row's number, once a pickaxe, only when it makes one.
- On top, by night, and on the climbs for logs and water nothing is asked.

## The cases, tried, not counted

`NativeHungryPickaxeGameTests`. The real one is neither of the two named in the outline: both are kept in the middle of their last fight. It is 606 Echo of e40c17, one of the three above, kept 20,558 ticks before its death, on one health and climbing by hand.

| Case | With it | `75b10ef86` without |
|---|---|---|
| MAKINGS | 10 of 10; made at 19 to 23 ticks, its table back by 114 | 0 of 3 in 1,200 ticks |
| A PLANK SHORT | 5 of 5, its wood untouched, climbing | 3 of 3 |
| A MOB AFTER IT | 5 of 5, nothing begun in 300 ticks | 3 of 3 |
| REAL, 606 Echo 177140 | 6 of 6; made at 22 to 179 | 0 of 3 in 1,200 ticks |

- The mob's case was staged anew after its first plays: with the stair there the player climbed off and the zombie lost it. It has no stair now, and the zombie is slowed and kept on it.
- Both changes, the real moment and the mob's case, were made before any counted play, and the lead accepted both. The outline asked for a moment some way before the death; its two named ones are not that.

**What it is worth:** 3 of e40c17's 70 deaths, one of them on top, where it would have had to act on the climb before. Two or three deaths in ten games are to be looked for from it, no more.

## The count, its rules set before the first counted play

- At the head this is committed at; the other side is `75b10ef86` with the cases laid in.
- MAKINGS, A PLANK SHORT and A MOB AFTER IT 40 of 40 each, REAL 10 of 10. Without the rule MAKINGS and REAL red in at least 7 of 10 each.
- Limits: MAKINGS a pickaxe within 200 ticks and its table within 200 more; REAL a pickaxe within 1,200. They don't move after the first play. A case any of whose plays comes within 10% of its limit is named.
- A play lost to the machine is told and played again; any other red misses the bar.

### The count, 27 December, at `21c116017`: 128 of 130, one bar missed

| Case | Passed | Ticks | Without the rule |
|---|---|---|---|
| MAKINGS | **38 of 40** | made by 23 in the 38, over with the table back by 114; at 570 and 629 in the two | red 10 of 10, none in 1,200 |
| A PLANK SHORT | 40 of 40 | watched 600 | |
| A MOB AFTER IT | 40 of 40 | watched 300 | |
| REAL, 606 Echo 177140 | 10 of 10 | made at 22 to 24 | red 10 of 10, none in 1,200 |

- **The miss:** in two plays of MAKINGS the player held itself to be on top from the goal's start, under 20 of stone, and looked for animals ("hungry and on top"); the rule is asked below ground only. It walked up the stair, was below ground to itself later, and made its pickaxe then.
- **Why:** `PortalRunCampaign.underground` goes by the sky's light at the player. The case lays its rock and starts the goal some ticks later, and the light of rock just laid comes after. `NativeCoveredWalkGameTests` and `NativeCensusReadsGameTests` wait for it; this case doesn't. A PLANK SHORT had one such start too, and passed. So it is read from the lines and the code; it has not been played with the wait.
- No case comes within 10% of a limit but the two that missed it.

### The cause, looked for in five uncounted plays

MAKINGS with the goal started in the very tick the rock is laid. The expectation was "hungry and on top" and a late pickaxe. **It did not come: all five made it in time,** at 19 to 34 ticks. In one of the five the sky's light at the player was still 15 as the goal started, under 20 of stone; in the other four it was 0 by then.

- **Shown:** the light can be behind as the goal starts.
- **Not shown:** the miss itself. In that one play the light had come by the first choice.
- **By the code nothing else gives it:** `underground` is false only if the sky is seen at the player's head, which is the light at 15, or if the player stands at the top of its column, which it did not.

The light at the goal's start is in the case's line from now on.

### The cause shown: 20 more uncounted plays, the light told

At the lead's word, up to 80 plays of MAKINGS as it stands, to stop at the second miss. The first batch of 20 had three, so it stopped there. They stand for nothing else; the count's 38 of 40 stays.

| The sky's light at the player as the goal starts, under 20 of stone | Plays | "Hungry and on top" and late |
|---|---|---|
| 15, the light of open sky | 7 | **3** (made at 541, 542 and 608) |
| 0 | 13 | **0** |

- By chance alone all three would fall among the seven 3 times in 100.
- In the three it chose its first look for animals before the light had come down. It was at 0 by tick 1 or 2, and by then the player held itself on top.
- So the misses come of the test starting before the light, not of the rule. The repair asked for, to start only once no sky's light is at the player, would take away the seven.

### The classes, three rounds, 27 December

By CI's shard logs every class in which "makes a pickaxe" or "Climb toward the surface for food" comes (17), `ReplayGameTests`, #1133's two new ones, and this row's cases but MAKINGS. **190 of 190, three times,** in 844, 842 and 855 seconds of play; this row's three took 6 seconds. Files were read on the same machine beside them; no build and no other game.
