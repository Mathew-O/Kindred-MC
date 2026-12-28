# F-25c4ib: a last resort for a player that no longer moves

Date: 2026-12-28
Agent / branch: Claude (REFACTOR), claude/f25c4ib-last-resort-1228, at the lead's word
Status: **rests, by the lead's word of 28 December. e40c21 was over the mark to play it again (58.6 minutes a game), and it isn't played: its nine stays are four different causes, and each goes to a row of its own (below). Read, outlined and played as throwaway code; none of it is on this branch.**

Read over the sixty full games since e40c16: e40c16 and its second arm, e40c17, 18, 19, 20.

## In short

- **31 places held a player for ten stuck minutes or more: 1,754 minutes.** 13 of them to the end of the game, one till it died.
- **Four of the 31 are players the game had lost** (F-22c233, F-22c265, F-22c268): 543 minutes. They had left the server. No rule for a player that stands helps them.
- **The other 27: 1,212 minutes.** Nine never got out.
- **Water holds two thirds of it:** eleven of the 27, 795 minutes. In front of nearly all of them the way is one or two blocks of digging and a short swim, and every rule but F-25c4eo6 refuses to dig beside water.
- **Every one of the 21 whose ground was kept had a way out of its place with what it carried,** and none needed lava. That is by the kept ground, read whole: more than the player knew.
- **A clock at ten minutes would have had 942 minutes left to save,** 16 a game over the sixty, 48 a game in e40c20.

## What was counted

A stay: within 8 blocks of where it began, without dying, and ten or more of its minutes stuck by one of the four columns of `unclocked_stays.py`. Stays of one player within 14 blocks of each other are one place. 505 Echo's 89 minutes in e40c20 are not here: it went to and fro over more than 8 blocks (F-25c4hr's kind).

## The twenty longest that were in the game

"Way out" is the offline search on the kept ground: the least digging to 12 blocks off, or 4 or more up at the top of the kept box. "Dry" digs beside no water, "wet" may. All with blocks in the bag unless said.

| | Player | Min | To the end | What refuses | Had | Way out |
|---|---|---|---|---|---|---|
| 1 | c20 31102026 Sol | 170.5 | yes | a room of its own blocks in the sea, Y 19: "to the wall" refused 9,150 times, "up for air" between | 20 health, stone pickaxe | dry 4 |
| 2 | c20 8675309 Kindred | 155.9 | yes | water beside the cell over its head; its own pillar's block shuts its way down | 2.5 health, no pickaxe | dry 8, **wet 2** |
| 3 | c16 505 Echo | 150.8 | yes | digs a cell under the sea by hand and fills it again, 400 times | 5 health, no pickaxe | dry 2, level; up: wet |
| 4 | c20 404 Echo | 102.0 | yes | its middle over lava, on the edge of a moss block: "step up" and "try elsewhere" are given again and again, and it doesn't move | 10.3 health, pickaxe | **walk, 13 steps** |
| 5 | c16b 8675309 Kindred | 90.1 | yes | "out from under the water": advances, fills, steps aside, by turns | 2.6 health, no pickaxe | dry 9, **wet 1** |
| 6 | c19 8675309 Echo | 66.2 | out | turns back in its flooded shaft with no air seen ahead, 13 blocks from the last and 213 of 300 breath left, 280 times | 20 health, pickaxe | dry 14, **wet 1** |
| 7 | c20 101 Sol | 49.7 | out | the Nether, portal 95 to 102 off: "no walkable route", "look round", by turns | no pickaxe | not kept |
| 8 | c19 606 Sol | 47.8 | yes | held behind its wall by what it doesn't see | no pickaxe | not kept |
| 9 | c19 20261030 Echo | 45.1 | out | to the lava through a pond and "to dry ground" again, 300 times | 10 health, food 0, pickaxe | dry 1 to 6 |
| 10 | c16 303 Kindred | 42.5 | yes | "up for air first" cancels the walk to its portal; then "to dry ground" | 20 health, no pickaxe | dry 11, **wet 1** |
| 11 | c20 404 Sol | 34.0 | died | behind its wall and its seal by turns | 6 health, pickaxe | dry 2 to 5 |
| 12 | c16b 202 Kindred | 30.0 | yes | on a fortress: no walk down from its level (F-25c6n10), nothing to dig or build with | 20 health, 1 block, no pickaxe | dry 2 |
| 13 | c16b 101 Sol | 25.9 | yes | "to the wall", its way back, "to dry ground", by turns | 20 health, no pickaxe | **wet 0** |
| 14 | c17 606 Echo | 23.2 | out | behind its wall, then seals its climb and digs it again | 1 health, no pickaxe by then | dry 12 |
| 15 | c20 606 Kindred | 20.9 | out | in a pool under open sky: dives for its way to the portal, up for air, 180 times | 20 health, pickaxe | dry 3, wet 1 |
| 16 | c17 505 Sol | 18.0 | out | "out of the hoglin's reach: pillar up", nothing solid underfoot, 28,201 times (F-25c4ef) | 20 health, pickaxe | **walk, 13 steps** |
| 17 | c16 101 Sol | 15.5 | out | "to dry ground" in a flooded cave under the sea | 20 health, pickaxe | dry 5, **wet 0** |
| 18 | c20 505 Sol | 15.1 | out | digs in for the night, "closer in", for ten minutes | | not kept |
| 19 | c16b 303 Kindred | 14.6 | out | "head back up toward home" has no step; 592 blocks | 20 health, no pickaxe | dry 2 |
| 20 | c16 202 Kindred | 13.8 | out | behind its seal, a zombie outside | | not kept |

c16b is e40c16's second arm (run 52070287297). The seven after them hold 80 minutes: another two by F-25c4ef, one behind its wall, one under the sea, three in the Nether or with a spider.

**A handful, as the lead expected:**

| What refuses | Of the twenty | Minutes |
|---|---|---|
| Water over or beside it: no dig beside water, "up for air" and "to dry ground" take it back from every start | 10 (1, 2, 3, 5, 6, 9, 10, 13, 15, 17) | 783.4 |
| Mobs behind a wall, unseen | 4 (8, 11, 14, 20) | 118.8 |
| Lava under its middle | 1 (4) | 102.0 |
| No route: the target lies past what its search reaches, and nothing nearer is taken instead | 3 (7, 12, 19) | 94.3 |
| One step given for ever without effect | 2 (16, 18) | 33.1 |

**Why the nets didn't get them out.** The watchdog and F-25c4fp name a point some 24 blocks off and walk there. "No walkable route" ends it, and the plan is back. Or they walk, and the step that failed before takes the player back: neither holds the turn. F-25c4fp stops after three.

**Rules on main by now that would have had their turn:** F-25c4eo6 for 3 and 5, both of them its own counted cases. F-25c4hx (counted, its gate running) for 8 and 14, and by its rule only: neither was played. With F-25c4ia and F-25c4hg's veto, 4 and 2 as well. **That leaves 14 of the twenty, some 560 minutes, with nothing of their own.**

## The outline

**One clock.** Ten minutes at one place: within 8 blocks, nothing gained, every step counted, also those the stuck clock skips: "Get out of the water" and "by hand" are among them, and the water stays are full of both. Not counted: its sealed wait for daylight, healing that can heal, food held for at its portal, a mob it sees, a hand-over.

| Clock at | Stays | Minutes left after it | Out by themselves within 2 minutes |
|---|---|---|---|
| 5 min | 83 | 1,129 | 29 |
| 6 min | 68 | 1,054 | 23 |
| 8 min | 45 | 947 | 11 |
| **10 min** | 34 | **872** | 9 |

(By stay here, not by place, so the last row is lower than the 942 above.) Ten: earlier saves little more and moves players that would have gone on by themselves.

**One turn.** From an act's start to its end no other step of the plan is asked, as F-25c4eo6 has it. Its life goes before that: a mob it sees or a hit, its breath, lava. **This is the half that matters:** most of these players had begun the right step and were taken off it.

**The acts, in this order.** Each only where the one before had nothing to do or failed. Each has 1,200 ticks. It has worked once the player is 12 blocks from the place; back within 8 of it inside 1,200 ticks, the next act follows.

| | Act | By where they stood: of the twenty | Minutes |
|---|---|---|---|
| 1 | **To the middle of a solid cell** beside it, one step, no lava within one of that cell | 1 (4) | 102.0 |
| 2 | **What it put up itself, out again:** the pillar's block under it; its own wall, on the side away from what it last saw | 4 (8, 11, 14, 20) | 118.8 |
| 3 | **To the farthest cell its own search reached,** not to a point it can't | 1 for certain (16) | 18.0 |
| 4 | **Water:** full breath, a block in hand, dig the block over or beside it though water lies there, never lava; swim up, at most 20 to the air; stay up 1,200. It turns back and closes the hole as F-25c4eo6 does | 7 (2, 3, 5, 6, 10, 13, 17) | 546.9 |
| 5 | **A dry tunnel, level, 16 blocks,** the way with no water or lava seen, by hand if it must | 5 (1, 9, 12, 15, 19) | 281.1 |

Not placed: 7 and 18, 64.8 minutes; no ground kept.

**Its end.** Each act once at a place. All five failed: a line in the log with what each met, and nothing more there for a day. No act twice, so it can't become a loop itself.

**Held against the others:**

- **F-25c4eo6:** act 4 is its machinery with fewer conditions: healthy too, by night too, with a pickaxe too, but only after ten minutes. Its own case goes first, at 600 ticks. It counted 40 of 40 up in each of three cases without health lost.
- **F-25c4eo7's opening:** "up for air" and "to dry ground" are what takes a player back. Under the one turn they wait while it has breath. Nothing of theirs is changed outside it.
- **F-25c4hr** (steps that undo each other): its rule would act at 600 ticks with F-25c4fp's move, the one that failed here. This one comes after it.
- **F-25c4hx:** act 2 is its rule for those with a pickaxe too. Without one it has long acted.

**What can go wrong, and what I'd hold against it:**

- **Act 4 kills.** 2 and 5 have 2.5 health. A swim costs none, but what is up there may: F-25c4eo6 waits for the day when hurt, and so should this. Depth is known only by height: 20 at most below Y 62. **1 lies 43 under the surface: no act 4 for it.**
- **Act 5 under the sea** may open into water. Then it closes that cell and turns once. By the kept ground 1 has four blocks of dry digging before it, and I don't know what lies beyond the kept box.
- **It hides causes.** The line has the place, the step refused most and the act that worked, and the clock's ten minutes stay counted as stuck. No figure falls by a label.

## The lead's word, 2026-12-28

Three acts, in this order: its own blocks out again, through the water with full breath, a dry level tunnel. 404 Echo's step is F-25c4ia's; "to the farthest cell" is left out. The one turn ends once it is more than 8 blocks off for 600 ticks, as an act fails, or for a mob, breath, lava or fire. The stuck clock runs on. **Mark, first ten full games with it, by `scan.py`, lost players left out:** minutes past the ten-minute point, a game: 5 or fewer done, 12 or more back. Two deaths within 1,200 ticks of an act: to the lead. Told: how often it began, which act freed, minutes until then. Why a climb gives no step is to be CI SPEED's log line, part 1 of this row (`F-25c4ib-line.md`, on its branch).

**The clock starts at 12,000 ticks.** The rule was fixed before the count: at 7,200 if two thirds of the places that reach that reach 12,000 too. 35 of 56 do, 62%; by stay 34 of 68. (35 here and 27 above: here a place's short stays are added up too.)

## The throwaway plays, 2026-12-28

Run [52291696188](https://github.com/Mathew-O/Kindred-MC/actions/runs/52291696188), code on the count branch at 4d8558b06, on #1227's head. Sixteen kept moments, five plays each, 7,200 ticks. **STAGED:** the clock over as it starts; the kept ground carried on fourteen blocks further each way, water up to the sea's top; noon held; two blocks marked as its own (8675309 Kindred's pillar, 606 Echo's wall). With nobody there the water stood for 3,600 ticks in all fourteen Overworld moments.

**Out:** more than 8 blocks off and still so for the last 1,800 ticks, those with no step taken off, alive.

| Moment | Without | The lead's order | Dry tunnel first in a dry room | Ticks till off: without, the lead's order |
|---|---|---|---|---|
| 31102026 Sol, c20 | 0 | 0 | 0 | |
| **8675309 Kindred, c20** | 0 | 1, **one drowned** | 1, **two drowned** | –, 5,175 |
| 404 Echo, c20 (F-25c4ia's) | 0 | 0 | 0 | |
| **8675309 Kindred, c16b** | 0 (off, but too late) | **5** | **5** | 5,188, 153 |
| **202 Kindred, c16b, Nether** | 0, one dead in lava | **4** | 1 | –, 4,529 |
| 505 Echo, c16 | 5 | 5 | 5 | 1,046, 227 |
| 8675309 Echo, c19 | 5 | 4 | 5 | 3,203, 1,037 |
| 20261030 Echo, c19 | 4 | 5 | 5 | 444, 300 |
| 303 Kindred, c16 | 4, one drowned | 5 | 5 | 4,786, 266 |
| 404 Sol, c20 | 3, one dead | 3, two dead | 2, three dead | 1,820, 275 |
| 101 Sol, c16b | 5 | 5 | 5 | 162, 93 |
| 606 Echo, c17 | 5 | 5 | 4, one dead | 1,362, 1,375 |
| 606 Kindred, c20 | 3 | 5 | 5 | 3,823, 1,787 |
| 505 Sol, c17 (F-25c4ef's hoglin) | 2, one dead | 2 | 3 | |
| 101 Sol, c16 | 5 | 5 | 5 | 909, 82 |
| 303 Kindred, c16b | 5 | 5 | 5 | 1,631, 73 |
| **Of 80** | **46** | **59** | **56** | |
| Dead | 4 | 3 | 6 | |

The ticks are the middle one of the plays that got off and lived.

**When the game's own player got off, counted from the moment played** (each play took the middle one kept of a stay, 404 Sol's the first):

| Of the eleven main gets out of | Moment | In the game | In the play, main |
|---|---|---|---|
| 101 Sol, c16b | the only one | off after 321 ticks | 162 |
| 101 Sol, c16 | the only one | 387 | 909 |
| 8675309 Echo, c19 | the only one | 606 | 3,203 |
| 20261030 Echo, c19 | second of three | 955, and back | 444 |
| 606 Kindred, c20 | second of two | 1,652 | 3,823 |
| 404 Sol, c20 | first of two | 2,188, dead | 1,820 |
| 303 Kindred, c16b | third of five | 7,323 | 1,631 |
| 505 Sol, c17 | fourth of six | 17,942 | 2,440 |
| 606 Echo, c17 | the only one | 19,462 | 1,362 |
| 303 Kindred, c16 | the only one | not in 61,400, to the end | 4,786 |
| 505 Echo, c16 | the only one | not in 98,200, to the end | 1,046 |

**So there is no riddle.** In the first six the moment was kept at the end of the stay, and the play agrees with the game within two minutes or so. The other five are all from builds before e40c19: main has changed since. A play for this row has to take the first moment kept of a stay, from the newest batch.

**What it says:**

- **Main walks out of eleven of the sixteen moments by itself, in two plays of five or more.** In the game the same players stood there for 15 to 150 minutes. Either main has mended it since (seven of the eleven are from before e40c19), or what held them isn't in the kept moment. So these plays can show that the net is faster, not that it saves the minutes on this page.
- **Where main stays in, five moments:** the net frees two for certain (8675309 Kindred of c16b, 202 Kindred), one in one play of five, two never.
- **It drowns 8675309 Kindred of e40c20:** 3 of its 10 plays with a net, none of 5 without. 2.5 health, a hole one block wide: whatever it opens floods the hole to over its head, and every block by hand takes 750 ticks under water. It closes each opening at once, with 275 of 300 breath left or more, and still is caught under water later on.
- 404 Sol is killed by the mobs round it on every side of the trial, by a creeper with the net.

**The acts, by the lead's rule (half of the moments an act is meant for):**

| Act | Meant for | Freed them | |
|---|---|---|---|
| Its own blocks | 404 Sol, 606 Echo | none of the two by it; Kindred's pillar taken out led nowhere | **dropped** |
| Through the water | seven: both 8675309 Kindreds, 505 and 8675309 Echo, 303 Kindred, both 101 Sols | six of seven; in five of the six main gets out too, 1.7 to 18 times later | **holds** |
| Dry tunnel | 31102026 Sol, 202 Kindred; the other three it was meant for were off before its turn | one of two | **holds, by one moment** |

- The one place "its own blocks" freed, 303 Kindred of c16b, it freed without digging: a walk and a pillar to where the search led. That is act 3 of my outline, five of five, in 73 ticks for main's 1,631.
- 31102026 Sol stands in running water in a tower of its own blocks in the open sea. Every wall has the sea behind it, and its breath doesn't last to the top or through the bed. No form freed it.

**Prototype faults on the way, before these plays:** steps counted as failed while still under way; the search made anew at every ask, slow enough for claims to lapse; a dig carried on after the water had come in, which drowned Kindred; the turn given back with the hole still wet, where main opened the roof again and it drowned.

## The lead's word on the plays, and the mark

**Not built now.** Of the 13 plays the net gains, 9 come from two moments of e40c16's second arm. Most of what stood here has a row of its own by now: F-25c4eo7 (8675309 and 20261030 Echo, 606 Kindred), F-25c4ic (404 Sol), F-25c4ia (404 Echo), F-25c4hg's mend (8675309 Kindred), F-25c6n25 (202 Kindred).

**The mark, on e40c21's ten games,** by `scan.py`, lost players left out: minutes past the ten-minute point, a game.

- **5 or fewer:** the net rests.
- **12 or more:** played again, on e40c21's own moments, the first one kept of each stay, the hour as it was, main against the form below. Built if there are five moments or more in which main stays in (out in 1 play of 5 or fewer), the net frees at least half of them (3 of 5 or more), nobody drowns by an act, and deaths are at most main's plus one.
- **Between:** ten more games.

**The form for that day:** the clock at 12,000 ticks; the one turn; first a walk or a pillar without digging, then the water, then the dry tunnel. Its own blocks are out. **The water only from a room with three open floor cells or more;** from less nothing is opened beside or under water. That guard is a case of its own: 40 plays, nobody drowned.

## e40c21, the mark read

Run [52330729566](https://github.com/Mathew-O/Kindred-MC/actions/runs/52330729566), main `d51be9591`, ten games. **58.6 minutes past the ten-minute point a game,** over the 12 for playing it again; 48 in e40c20. No lost player. Nine stays, 676 minutes, six players in three games; seven games have none.

| Seed, player | Stuck min | What it says there | Kept moments, the first so many ticks in | Goes to |
|---|---|---|---|---|
| 606 Sol | 158.9, to the end | Nether, no pickaxe: "waiting for a feasible step", looks for the way back to the portal | 4, 4,469 | CI SPEED |
| 101 Kindred | 157.4, to the end | Nether, no pickaxe: digs and climbs by turns | 5, 4,259 | CI SPEED |
| 505 Echo | 110.4, 25.1, 10.9 | one water hole at -13, 56, -30, with a pickaxe | 1, 53,324; none; none | STRONGHOLD |
| 505 Kindred | 54.6 | the same hole | 1, 54,953 | STRONGHOLD |
| 101 Sol | 75.7, to the end | "Hole up: wait behind the wall", with a pickaxe | none | F-25c4ie, below |
| 505 Sol | 68.3 | "Out of the hoglin's reach: wait it out" | 23, 1,837 | FACTIONS A |
| 505 Kindred | 14.9 | the same, another hoglin | 5, 3,621 | FACTIONS A |

Past the ten minutes, by cause: no pickaxe in the Nether 296, the water hole 161, behind a wall 66, a hoglin 63.

**Not played, the lead's word:** the bar asked for five moments in which main stays in, and moments of four causes, two of them one hole, say nothing of one net. 606 Sol and 101 Kindred went up through solid netherrack by F-25c4hg's pillar by hand and stood under the Nether's bedrock (the lead's reading); F-25c6n25 may free them.

**It comes back** if ten full games show 12 minutes a game or more past the ten-minute point that belong to none of these rows.

## F-25c4ie: F-25c4hx's rule with a pickaxe too? Read, nothing built

**The question, the lead's:** F-25c4hx lets a player go after 1,200 ticks behind its closed wall with none of the mobs seen, but only one without a pickaxe. Would it have let 101 Sol go? Mark: 30 minutes or more over e40c19 to e40c21 that the rule would have ended, an outline; under 15, it rests.

**Why the condition is there:** with a pickaxe a player has a way out of its own by then. After the same 1,200 ticks it digs away from the mob on its own level (F-25c4au). The rule was for those who can't.

**The stays,** by `shut_in_minutes.py` with its pickaxe question turned round: 109 with a pickaxe, 173 stuck minutes. Two are of ten minutes or more.

| | 101 Sol, e40c21 | 404 Sol, e40c20 |
|---|---|---|
| Stuck minutes | 75.4, to the end | 33.5, till it died |
| Holds it | zombies after it, four when last counted | zombies, a zombie villager, a creeper |
| One seen from behind the wall | no line says so | none till its wall opened at the end |
| Health, food | 20, 20 as it shut itself in | 6, 16, no armour |
| The rule would have acted | at about tick 198,900, 74 minutes before the end | at about 184,950, 32 minutes before the end |

**By the letter the mark is met:** some 106 minutes. **It rests all the same, the lead's word:** the mark asked whether a rule would have ended the stays, and the read found what made them. Both players did begin to dig away, and shut each cell again at once. That is F-25c4ic's fault, mended by its own change.

- 101 Sol dug 26 cells away from a zombie, all at head height, and filled all 26 again. 404 Sol: six of six.
- In the thirty games 64 cells were dug so and 36 filled again; 28 of the 29 in e40c21.
- `d51be9591`, which e40c21 played, doesn't have F-25c4ic.
- 404 Sol's ground was played with a rule much like this one (F-25c4id): it freed nobody more.

**It opens again** with a stay of ten minutes or more behind its own wall with a pickaxe, in the first ten full games that have F-25c4ic, e40c22 on. By [slip.py](F-25c4ib-scripts/slip.py) and [with_pickaxe.py](F-25c4ib-scripts/with_pickaxe.py).

**Not known:** that a player let out so lives. F-25c4ic's cases have two zombies; 101 Sol had four after it.

## Limits
- The kept ground is 33 by 17 by 33 blocks. What is past it isn't known, and the offline search reads all of it, hidden rock too. It shows that a way was there, not that a player would find it.
- Where a stay has no kept moment, what refuses is from the console only.
- "Out" in the table is where the game got them out by itself, by whatever step.
- Scripts: [F-25c4ib-scripts](F-25c4ib-scripts/). `scan.py` needs F-25c4hx's `shut_in_minutes.py`, in `tools/eval`.
