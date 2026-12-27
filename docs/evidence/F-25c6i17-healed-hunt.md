# F-25c6i17 — A pearl hunt is begun, and begun again, only at 16 health

Date: 2026-12-23
Agent / branch: Claude (LOOPS), claude/f25c6i17-healed-hunt-1223, at the lead's word; the find, the scene and the first figures are Claude's (RUNNER 2), in `F-25c6i17.md` on #972.
Build: on main `69a580f09` (train 71).
Status: **in progress.** Counted on 2026-12-26, two bars missed, and the lead's rulings on them below. **Its gate passed.** Open until e40c15, or the batch after, shows it.

**No death saved that was measured; fewer near-deaths (4 of 80 against 28); and in the Pearls stage most second endermen are let go:** 2 of 56 held-off hunts were begun after all. That last is F-25c6i17b's to mend, before the players go for rung d.

## In short

- **Our own plan picked the fight.** "An enderman in sight: its pearl" asked for a weapon and for no hurt spell (under six health), not for health. In e40c14, 606 Kindred was given it at 12.3 beside two endermen and died of it; in e40c13, 20261030 Echo at 14.2, 10.4, 10.4 and 6.5, and died of it.
- **Now a hunt is begun at 16 health or more,** the first and every one after it. 16 is where a hurt spell ends too, so there is one number.
- **What decides it is the second enderman,** begun at once and hurt from the first.
- **Untouched:** a hunt under way is never cut by this, and fighting back is no hunt and is as before.

## What it rests on

STAGED, on main with F-25c6i11's look in; easy, as all 495 recordings are; open flat ground in a closed box; a stone sword and an iron chestplate unless said; 20 plays a case, 480 in all; on one machine, by a fixture that was never pushed. **"Bad" is dead, or under six health at some moment.** With company the play runs on for 600 ticks; alone it ends with the enderman.

| | Plays | Bad | Dead |
| --- | --- | --- | --- |
| One enderman, begun at 16 to 20 (stone, iron, unfed, no armour) | 200 | 4 | 0 |
| One enderman, begun at 12 or 14 | 100 | 3 | 0 |
| One and three magma cubes, 12 to 20 | 60 | 1 | 0 |
| **Two endermen, 12 / 16 / 20** | 60 | **13 / 6 / 3** | 5 / 0 / 0 |
| Two and the cubes, 12 / 16 / 20 | 60 | 8 / 2 / 2 | 2 / 0 / 1 |

In the 120 plays with two endermen, by the health at which the plan began the next hunt:

| Next hunt begun | Plays | Bad | Dead |
| --- | --- | --- | --- |
| At 16 or more | 22 | **0** | 0 |
| **Under 16** | 52 | **26** | **7** |
| Not begun by the plan | 46 | 8 | 1 |

**What speaks against it:**
- For a *first* hunt on a lone enderman these figures hardly tell 12 from 16. That half rests on the real games: of the three meetings a hunt opened at 12 to 15, two ended in death; of 21 at 16 or more, none (e40c13 and e40c14, 40 and 65 enderman fights, before F-25c6i11's look).
- 16 was picked on these same plays, so they can't prove it as well. The cases below are played afresh.

**Left out, with the lead's yes:** a condition on company (cubes cost next to nothing, and a second enderman did no harm begun healed) and one on food (unfed it can't get back to 16, so it isn't begun again).

## What it does

- `PearlHunt.may(health, underWay)`: 16 or more, or a hunt's own fight running. Going home with rods (F-25c6i8) comes first: no hunt then, and none counted as held off. The planner's one new condition beside the hurt spell's.
- **Held off, the stage's own next step has the turn,** as in a hurt spell now. It heals on the way if fed; under ten the campaign's rest is as before. **No new rest:** the outline had one for the Pearls stage, up to 40 seconds with an enderman in sight. None of the 76 hunts of e40c13 and e40c14 was begun in that stage, and there is no way to rest there today but standing in the open or digging in. In the Pearls stage it therefore goes on looking, and may walk away from the enderman it left.
- **Three lines** (`F-25c6i17: <name> pearl hunt …`), each with health, food, meals and endermen in sight: "held off", once a meeting, with what it does instead; "begun after all"; "never begun, the meeting over", 1,200 ticks after the last one in sight.

## The cases (STAGED) and the bars, written before the count

`NativeHealedHuntGameTests`. The new cases join CI, so 40 of 40 each on the code they land with; main 10 plays each, and at least 7 of them failed where main is to fail.

| Case | Staged | Criterion | Main |
| --- | --- | --- | --- |
| **Huntheals** | 13 health, fed, one enderman that never strikes | None begun under 16; held off said; begun after | fails |
| **Huntunfed** | The same, food 6 and nothing to eat | None begun in 600 ticks; never more than 100 ticks on end with nothing under way | fails |
| **Hunttwoa, Hunttwob** | Two endermen, begun at 16 and at 20 | A hunt begun; none under 16 in 1,000 ticks | fails |
| Huntwella, Huntwellb | One enderman, at 16 and at 20 | The hunt begun, as before | passes |
| Huntgoing | At 16, set to 12 once the fight is on | One fight, to its end; the plan's step never another | passes |

**The outcome, on the two cases with two endermen: 80 plays a side** (40 at 16, 40 at 20). Bar: fewer bad than on main, one-sided p of 0.05 or less. **No fixed number, and why 80:** at 16 and 20 above, 9 of 40 were bad on main, all nine with a hunt begun under 16. In the 45 plays at those healths with none begun so, the cubes' included, 1 was bad, and in one enderman's fights 4 of 200. So 2 to 5 in a hundred are to be expected, 2 to 4 of 80. The outline's "at most 2 of 40" would fail about one time in three at 5 in a hundred. At 80 a side the bar is met nine times in ten.

**The recorded scene, 606-kindred-176897, 20 a side:** no hunt begun under 16; killed by an enderman fewer than on main, p of 0.05 or less; deaths of any kind not more than on main. Cubes, magma and lava kill there whatever the enderman does.

**Then** the fight and pearl classes three times over, and a gate.

## A mark for e40c15, not a rule

A player with no food at 13 health waits for its hunt until it finds some. Right for a day, wrong for ever. **Of the meetings held off, how many were never begun later, and for want of what.** More than half, or fewer pearls a game than e40c14, and the row reopens.

## The count (2026-12-26, Actions run 51882731322)

`f2b552f55` against main `69a580f09`, main played with the branch's own cases and none of its code.

| Case | Branch | Main | Bar |
| --- | --- | --- | --- |
| Huntheals, Huntunfed | 40 of 40 each | 0 of 40 each | met |
| Hunttwoa (from 16) | 40 of 40 | 3 of 40 | met |
| **Hunttwob (from 20)** | 40 of 40 | **20 of 40** | **missed: main was to fail 7 in 10, and failed 5 in 10** |
| Huntwella, Huntwellb, Huntgoing | 40 of 40 each | 40 of 40 each | met |
| Two endermen, plays gone badly | **4 of 80** | **28 of 80** | met, p 0.000001 |
| The scene: hunts begun under 16 | 0 | 44 | met |
| **The scene: killed by an enderman** | **4 of 20** | **7 of 20** | **missed: p 0.24, the bar was 0.05** |
| The scene: deaths of any kind | 16 of 20 | 16 of 20 | met: not more |
| 39 fight and pearl classes, three times (one machine) | 111 of 111 each | - | met |

- **Hunttwob:** from full health a player on main often still has 16 left after the first enderman, so half its plays never put the question.
- **The scene:** main itself killed 7 of 20 by enderman here, where it was 13 of 20 on `4dfc95039`, before train 71. **The four on the branch were read.** In three the hunt was begun healed, at 16.7, among four to six cubes; it was hit from 16.7 to 5.3, broke off, was refused every way off or was caught on it, and in two of them "fight back" was then given and cancelled until it was dead. In the fourth no hunt was begun: it was struck at 15.7. **What kills there now is the fight turned bad, F-25c6i17a.**
- **The price, in the two cases with two endermen:** the second one was killed in 23 of 80 plays, on main in 68. Held off in 56 meetings, the hunt was begun after all within the 1,000 ticks in **2**. Those cases are in the Pearls stage, where the next step is to look for endermen, and it walks away from the one it left. In the scene, in the Fortress stage, 14 of 20 were begun after all. None of the 76 hunts of e40c13 and e40c14 was in the Pearls stage.

**The lead's rulings (2026-12-26):**
- **The scene's bar stays missed.** In this scene the change saves no one: 16 of 20 died on either side. The gate all the same, for a smaller reason than deaths; e40c15 doesn't wait for it. The scene is F-25c6i17a's bar, 40 plays a side.
- **Hunttwob stays in the count and is not in CI:** taken out of the class after the count; Hunttwoa stands for both.
- **The price is F-25c6i17b,** after F-25c6i17a, not before this one's gate.
- **e40c15's mark, by stage,** if it is in by then, or the batch after: in the Fortress stage at least half of the meetings held off begun within 1,000 ticks, else the row reopens; in the Pearls stage counted, not judged, until F-25c6i17b is in. And whether hunts begun under 16 still kill where it isn't in.

## Its gate (run 51894233524, 2026-12-26)

`14cf06912` against main `69a580f09`, three whole runs a side: 128.7 scenes failing a run against 131.7, p 0.767. **It passes.** No kind of death stands out (every corrected p is 1).

- **It acted for few players:** "held off" 1, 1 and 2 times, "begun after all" once. The recorded scenes hold few endermen a player is short of.
- **e40a22-d2389c9-202-kindred-54486,** alone 8 against 2 of 10 (p 0.0115, stops at 0.01), was read: none of its lines in the twenty plays, and no enderman in sight or fought in any. Its players are killed by drowned.
- **e40c14-7e487ea-606-kindred-84922, run 3:** dead one tick after "held off", at 5.8 health and already falling ("doomed to fall by Magma Cube"). Under six the hunt was withheld before this change as well (F-25c6k3i, its line stands just above).

## So far, uncounted

- On the branch: each case met in every play (3 or more), with the hurt-pearl, enderman-fight and stronghold classes beside it three times over, 16 of 16 each time.
- On main, one play: Huntheals, Huntunfed, Hunttwoa and Hunttwob failed, each by a hunt begun under 16; the three guards passed.
- With train 71 merged in, twice more with F-25c6i8's class beside them: every case met. One case of that class, `badlyHurtWithARodThenHealedItStillGoesHome`, once found no room for its hall between bedrock floor and roof; it stages itself before any of this is asked.
- **With the exception for a hunt under way taken out,** the fight still ran to its end: the runtime doesn't drop a running fight for the plan's new answer. But the plan then turned to another step for 73 ticks of it, which Huntgoing holds.

## Remaining limitations and handoff

- A fight that turns bad (broken off under six, walked away from, blinked after) is F-25c6i17a, after this one's figures and only if enough such fights are left.
- **Open: the Pearls stage loses the enderman it leaves** (the price above).
- Not tested: hard and normal; a second enderman that attacks by itself while the player heals beside it, but for what the two cases show.

## F-25c6i17a: a losing enderman fight, measured (2026-12-26)

No rule yet; a measuring branch, `claude/f25c6i17a-measure-1226`, never to be merged. STAGED: a passage one wide and three high in solid stone, an enderman beside the player and after it, brought back when it blinks out; easy; stone sword, iron chestplate, food 17 and nothing to eat; 20 plays each from 5, 9 and 13 health, 900 ticks (runs 51896333553 and the two after it).

| What it does | Died, from 5 / 9 / 13 | Enderman killed | At most one more blow |
| --- | --- | --- | --- |
| As now (two sets) | 6 / 15 / 16 and 8 / 11 / 16 | 3 of 120 | - |
| Fights on, never breaks off (two sets) | 1 / 0 / 0 and 3 / 0 / 0 | 116 of 120 | 54 of 60 in the second |
| Walls itself in | 0 / 0 / 0 | 0 | 20 / 19 / 19, but closed in 16 / 4 / 8 |
| One block overhead, stands still | 0 / 0 / 0 | 0 | 60 of 60 |
| **Low all round, and strikes at what it sees of it** | **0 / 0 / 0** | **60 of 60,** in some 165 ticks | **60 of 60;** one blow in all |

**In the recorded scene,** taken up at 9.5 health or less with an enderman after it, 20 plays each, deaths of any kind: as now 13, fights on 13, one block overhead 8, low and standing still 5, **low and strikes 13.** With any of them none was killed by an enderman; as now 2 were.

- **The 5 are not saved players.** They stood in their hole until the play was over, the enderman beside them. An earlier reading here, "5 against 13", took them for saved.
- **The 13 die after the enderman is gone:** at some 9 health, nothing to eat, food 17, the next step is the search for a fortress, among four to nine magma cubes and lava. That is F-25c6i17c.

**From the game's own code:** a mob strikes only what it sees, its eyes to the player's, and a roof two high is in between when it stands beside. An enderman does not forget: a blow's anger ends after 300 ticks unseen, but once it sees the player its other goal takes over, which asks neither for sight nor for time; only day under open sky ends it. It carries off dirt kinds, sand, gravel, clay and both nyliums; not cobblestone, stone or netherrack.

**The bars for the rule, set by the lead before any count:** the staged cases, 40 each at 5, 9 and 13 health: killed in at least 36, dead in none. The scene is a guard only, 40 a side against F-25c6i17: stopped if deaths of any kind, or by an enderman, are more at one-sided p of 0.10 or less. Magma cubes and slimes don't keep it from its roof; how often one strikes it under there is counted. F-25c6i17b goes into the same rule.

### The rule, F-25c6i17a and b in one (in work, uncounted)

**In one sentence: losing to an enderman, or too hurt to hunt the one whose pearl it wants, a player puts a low roof over itself and kills the enderman from under it: in the last five plays of each case 15 of 15 in a passage from 5, 9 and 13 health, 15 of 15 in a cave room, on soul sand and for a pearl, and nobody dead.**

- **When:** an enderman after it and under 10 health, however little the enderman has left; or, in the Pearls stage, one in sight under the 16 health a hunt is begun at (F-25c6i17b). A fight it is winning goes on.
- **What:** a block over its head and over each of the eight cells beside it that an enderman fits in; a kind an enderman can't carry off first. Then it stands and strikes what it sees of the enderman. One that isn't after it yet it looks in the eye, and it comes.
- **Only a whole roof:** with blocks enough for every cell and something to set each against. Read from the ground at each decision, so what can't be had in the open is had in the tunnel two steps on. Under open sky there is nothing for the block overhead, and it is as before.
- **As before too:** with another mob on foot in reach, cubes and slimes excepted, or one that shoots after it and in sight. Hurt under its roof by anything but an enderman or a cube, it leaves it and puts up none within two blocks of there. In water, or stuck in a wall, none.
- **Given up** for two minutes after 400 ticks with no blow landed, or 100 of looking at one that doesn't come.
- **It says so:** "F-25c6i17a: ... goes under a low roof, losing to an enderman | for its pearl", how it ended, the ticks and the blows taken there, and each blow of a cube or slime under it.

**The figures before 11:15 on 2026-12-26 started too kindly, here and in the measured table above.** The game lets nothing hurt a player for 60 ticks after it joins, and the cases began about 20 after: the roof went up while no blow counted, and main's players had the same. The cases now wait it out. What was said from them and doesn't stand on its own any more: 107 of 108 killed; main 1 of 30 and 18 dead; the 60 of 60 and the 35 of 60 of the measure.

STAGED, easy, five plays a case on one machine, the shield waited out; not the count, and main not yet played so:

| Case | Killed, dead of 5 | |
| --- | --- | --- |
| In a passage, 5 / 9 / 13 health | 5, 0 each | its blow lands in the first tick, before the player's first decision (5 becomes 1.2), and no other in any of the 15 |
| A cave room 17 by 17, nine cells, 9 health | 5, 0 | one more blow in 2 |
| On soul sand, 9 health | 5, 0 | |
| Pearls stage, 13 health, two endermen not after it | 5, 0 | no blow |
| A nearly dead enderman, 9 health | 5, 0 | a guard: main killed it in 8 of 10 with the kind start |
| Hurt under its roof by something else (one point of magic) | 0, 0 | leaves it there in all 5 |
| Three blocks for the cave room | 0, 5 | no roof |
| A zombified piglin beside it | 0, 5 | no roof with it in reach |
| A skeleton shooting at it | 0, 4 | no roof with it in sight |
| A fight begun whole, iron sword and armour | 3, 0 | no roof above 10 health |

- **No exception for a nearly dead enderman, and all nine cells,** by the lead's word: with the exception 2 of 21 players died and 4 were left at 1.4 health; with five cells at most 40 of 41 died in the cave room (both with the kind start).
- **Mended on the way:** knocked up by a blow the player wasn't "on the ground" when asked, so its other plans broke its own roof. It now strikes back from where it is.
- **Once, from 13 health,** the enderman stood 7.6 blocks off for 400 ticks and never came. Explained since, below: the player's own longer roof.

**The bars, written before the count and before main has played any of these with the fair start:**

- **The rule, 40 plays a case:** killed in at least 36, dead in none: passage from 5, 9 and 13, cave room, soul sand, pearl. The nearly dead enderman at the same bar, as a guard.
- **Its guards, 40 of 40:** piglin beside it, skeleton in sight, three blocks, hurt under its roof by something else, a fight it wins.
- **Main, 10 plays a case:** it fails (not killed, or the player dead) in at least 7 in the six cases of the rule. Does it better in one, that case shows nothing for the rule and counts as a guard; it isn't restaged.
- **The scene 606-kindred-176897, a guard:** 40 plays a side against F-25c6i17; stopped if deaths of any kind, or by an enderman, are more at one-sided p of 0.10 or less.
- **Counted beside them:** the ticks spent under roofs, all plays together, and each blow of a cube or slime under one. An enderman that stands off for 400 ticks is read.
- A case joins CI only at 40 of 40.

### The count (2026-12-26, Actions run 51941010093): every bar met

Code 480b8f699, main 624e3df2d, F-25c6i17 at 128d99ffa. After it only comments and docs changed.

| Case, STAGED | The rule, 40 plays: killed, dead | Main, 10 plays: killed, dead, failed |
| --- | --- | --- |
| Passage, 5 health | **40, 0** | 1, 9, 9 |
| Passage, 9 health | **40, 0** | 2, 2, 8 |
| Passage, 13 health | **40, 0** | 0, 3, 10 |
| Cave room, 9 health | **40, 0** | 0, 10, 10 |
| Soul sand, 9 health | **40, 0** | 0, 2, 10 |
| Pearls stage, 13 health, two endermen | **40, 0** | 3, 3, 7 |
| A nearly dead enderman, 9 health (guard) | **40, 0** | 3, 1, 7 |

- **The five other guards: 40 of 40 each** (piglin, skeleton, three blocks, hurt by something else, a fight it wins). All twelve cases are at 40 of 40, so all join CI.
- **The scene 606-kindred-176897, 40 plays a side:** dead of any kind 27 against 31 (more with the rule: p .89); **by an enderman none against 6.** Not stopped. It says nothing for fewer deaths of any kind.
- **Time under roofs:** 28,547 ticks in 278 stands of the staged cases, some 100 a stand; in the scene 2,363 in 29.
- **Cubes under the roof:** four blows of two health in 40 plays; the enderman landed two there.
- **One stand of 400 ticks with no blow,** in the scene: the enderman blinked 34 blocks off, came back to 9 and no nearer, three magma cubes between. The player stood there 510 ticks at 5.3 health, and then went on. In the staged cases none.

**What kills in the scene has shifted, and was read:** nine died on hot magma with the rule, one without; in lava 7 against 9. As many fell into the pit of magma blocks beside the start on either side, 19 and 19, and four of the nine never had a roof. Down there the fight with a cube is given and called off for the hot floor every tick until the player is dead. That is F-25c6n15's (#995). **Five of the nine are probably players that lived longer:** they had just finished their stand (ticks 501 to 576) and fell in on the next step, dead by 611; the six the enderman killed on the other side all stood in the starting cell, one cell from the drop, at ticks 534 to 620. The other four had no roof and mostly fell earlier (381 to 429). Whether the six would have walked it, the logs can't tell; of the 34 others there 19 fell in too.

### Its gate (run 51958910644, 2026-12-26): passed

- **2c625e779 against main 241d95675,** three runs a side, 498 scenes: 126.3 failing a run against 125.7, p 0.472. No kind of death and no scene over its limit.
- **It says little of this rule:** its lines were said for one player in each of two runs, none in the third. And many scenes of a cave have no rock over them (F-27a23), where no block can go overhead.
- **The one death listed to read,** f29e-on-4h-8675309-kindred-20101, run 2, by an enderman: not its doing. At 6.5 health it said "finds no low roof ... nothing to set a block against" and fought in the open as before; no block was placed.
- **Beside it,** 41 classes three times over on the same head: 124 of 124 each time.

### Found after the count (2026-12-26)

- **#1027's first CI run was red by these cases' own doing.** They set the server to easy and didn't put it back; a test after them, `NativeBlastGameTests.aCrystalsBlastInTheOpenIsWhatItReckoned`, reckoned 9.17 and took 5.58, the same blast on easy. Reproduced 2 of 2 beside them, 3 of 3 green with the difficulty put back. The counts ran these classes alone and each case sets easy itself, so they stand; the 41 classes were partly played on easy and are played again.
- **Its own roof can keep the enderman out of reach.** One play from 9 health: knocked two blocks along, the player roofed itself again, and under the longer roof the enderman stood 3.9 blocks off, out of reach both ways, till the 400 ticks were up. The player lived, at 1.4 health; the enderman was not killed, so the case failed. None in the count's 160 plays in the passage and on soul sand, one in some thirty since. Mended by F-25c6i17d, below.

### For the first ten games with it: a count, no mark

Set on 2026-12-26, before any such game. From its lines ("goes under a low roof", "done under its low roof", "finds no low roof"): how often a player losing to an enderman stands under a roof, how those stands end, and how often none was to be had. Next to it the players killed by an enderman:

| Batch | Killed by an enderman | Deaths in all |
| --- | --- | --- |
| main-t72c (run 51928218500), ten games | 3 (404 Echo 129465, 606 Echo 130017, 606 Kindred 224248) | 98 |
| main-t73 (run 51958795321), ten games | 2 (606 Sol 188760, 606 Kindred 220433) | 105 |

## F-25c6i17c

What kills in the scene after the enderman is gone: low in the Nether and unable to heal, the player goes on with its search. Counted, and given a log line of its own; the row and its page are on #993.

## F-25c6i17d: along under its own roof (in work, uncounted)

**A roof longer than the player's arm keeps the enderman out of reach, and neither can strike (one play in some 190, above). Now the player goes along under it to where it reaches.**

- **When:** under a whole roof with an enderman after it, 60 ticks with no blow landed, and no part of the enderman to be struck from where it stands.
- **Where to:** the next cell on the level, nearer to the enderman, whose own roof is as whole: over that cell and over every cell beside it that an enderman fits in. No such cell, and it stays, as before. Never a cell within two blocks of where something else last hurt it (added after the first count, below).
- **It says so:** "F-25c6i17d: ... goes along under its roof".

**The bars, written before the count** (`NativeLowRoofAlongGameTests`, STAGED: the passage shut on one side, the roof up already over the player and three cells toward the enderman):

| Case | With it | Main with #1027 |
| --- | --- | --- |
| **Alonger:** the longer roof whole | the enderman killed, the player alive in 40 of 40 | fails at least 7 of 10 |
| **Holed,** the guard: a hole one cell on, so the next cell is less covered | never goes along, alive, 40 of 40 | - |

On its way along no cell it stands in may be less covered, read from the ground by the test itself: 40 of 40 as well. No gate of its own if six runs of the corpus show the step isn't reached.

**Beside them, 40 plays each: the twelve cases of F-25c6i17a,** as the mend runs in them too, at the bars they were counted by.

**Known, and left (the lead's reading):** a walk of one cell that is refused, by fire beside it say, is given again until the 400 ticks are over, the fight stopped for it each time. Nothing is in reach then, so it costs nothing. If a play of the count shows it, that cell is set aside after its first refusal and the count starts again from zero.

**The first count missed one bar, and is void.** Actions run 51977963844, 40 plays with it and 10 of main with #1027:

| Case | With it | Main with #1027 |
| --- | --- | --- |
| Alonger | 40 of 40, less covered in no tick | killed in 0 of 10 |
| Holed | 40 of 40, never moved | 10 of 10 |
| Eleven of the twelve cases of F-25c6i17a | 40 of 40 each | not played here |
| **Harmed:** hurt under its roof by something else, it leaves it there | **5 of 40; the bar is 40** | not played here |

- **Why:** the mend itself. Hurt by something else, the player leaves and roofs itself again three blocks on, and there the place that hurt it was forgotten. Sixty ticks later the new step took it back along to there: 108 to 196 ticks under a roof where it was hurt.
- **Mended:** it remembers the last such place until its death or a new goal, and goes along to no cell within two blocks of it. The case and its bar are as they were.
- **After it, one machine:** the three classes, 14 cases, pass in 5 of 5; Harmed 0 ticks under a roof there each time. It then stays out of reach of that enderman until the 400 ticks are over, as it does without the step.
- **Its second count was stopped unread:** #1027 had a fault of its own (F-25c6i17e, below). Both mends are counted together there.

No walk was refused in the first count.

**Before the first count, one machine:** Alonger killed in 5 of 5 at ticks 172 to 191, no blow taken; without the mend in none of 6, the player alive each time. Holed never moved in 11.

## F-25c6i17e: a block of its roof refused for an enderman in its cell (counted: its own bars met, two of the others missed)

**#1027's CI went red once more, by a fault of F-25c6i17a's own** (run 51976329061, passage from 13 health: both alive at the end). Read by the lead:

1. The first blow took the player to 9.2 and its stand began. The block over its head was refused: an enderman was in the cell.
2. A refused cell is set aside for minutes. So the two side blocks went up, and then the stand was given up: "no block goes over its head".
3. It fought in the open and began a second stand two cells on. What was left of the first roof kept the enderman 3.8 blocks off, and no blow landed for 400 ticks. F-25c6i17d doesn't help there: the next cell was less covered.

**The mend:** a block of its roof refused because an enderman was in the way doesn't set its cell aside. It is tried again at the next decision with nothing standing there; until then the enderman is struck out of it, as before. The stand's own 400 ticks without a blow bound it. Any other refusal sets the cell aside as now. It says so: "F-25c6i17e: ... refused, an enderman in it: tried again, not set aside".

**How often in the first count (480 plays with the rule):**

| Refused for an enderman in it | Plays | How they ended |
| --- | --- | --- |
| The block over its head | 2, both of "a fight it wins", none in the cases of the rule | the enderman killed, the player alive |
| A block beside it | 42 | the enderman killed, the player alive in all |

In the two, the enderman's blow had knocked the player into the next cell at that moment, so its block went over that cell instead. In the red play it stayed where it was. A missing side block doesn't end the stand; the one over its head does.

**A case for it, STAGED** (`withTheEndermanInItsHeadsCellItRoofsThatCellAgain`, "Barged"): the passage from 13 health; as the first block over the player's head is about to go up, the enderman is put in that cell for 8 ticks and then at the passage's end. One machine: with the mend 4 of 4; without it (f0ce516a8) it failed 3 of 4, each time as in the red play: the stand given up, then a second one with no blow for 400 ticks.

**The bars, written before the count,** F-25c6i17a, d and e together, from zero:

- **40 of 40 each, the enderman killed and the player alive:** passage from 5, 9 and 13 health, Barged, Alonger, cave room, soul sand, pearl, nearly dead enderman.
- **40 of 40 each:** Holed never goes along; less covered in no tick; the five guards of F-25c6i17a (piglin, skeleton, three blocks, hurt by something else, a fight it wins).
- **Without the two mends (f0ce516a8), 10 plays:** Barged and Alonger fail in at least 7 each.
- Then one short gate on the final head: the code is no longer what the gate above covered.

### The count of a, d and e together (Actions run 51987288506): two cases missed

Code 978556b4f, 40 plays; without d and e (f0ce516a8) 10.

| Case | With them | Without |
| --- | --- | --- |
| 5, 9 and 13 health, soul sand, nearly dead enderman | 40 of 40 each | 5, 9, 13: 10 of 10 |
| Barged | 40 of 40 | fails 8 of 10 |
| Alonger | 40 of 40 | fails 10 of 10 |
| Holed, and the five guards | 40 of 40 each | Holed 10 of 10 |
| **Cave room** | **39 of 40, one player dead** | not played |
| **Pearl** | **38 of 40, the player alive** | not played |

None of the three has a line of d's or e's in it. Both misses are mended below, and all is counted from zero.

## F-25c6i17f and g: an enderman too near to be looked in the eye; the side it is on first, tried and taken back

**f, the pearl.** What the two plays' logs show: after 100 ticks' look "it doesn't come"; then, in one, ten seconds' wait for an enderman standing in a cell the roof still wanted, ended by "a gap in its low roof" as it stepped out. How far off it stood during the look isn't in them. STAGED with the two endermen two and a half blocks off, the rest shows:

- **From under a whole roof an enderman nearer than some 3.7 blocks has its eyes behind the roof.** No look can draw it. Nor is it "in sight" any more as one whose pearl is wanted, and the player stood and waited with it 0.4 blocks off.
- **The rule now:** in want of a pearl, the block over its head up, no enderman after it yet, and one so near that a part of it can be struck: one blow, which draws it and knocks it out of the roof's cell. Only with more health than two of its blows as the player is armoured; else the wait as before.
- **It says so:** "F-25c6i17f: ... knocks an enderman not after it, ... off, its eyes in sight or hidden". And a look given up says how far off it was, and whether its eyes were in sight.

**g, the order.** The player that died in the cave room was struck three times while it covered nine cells, in a fixed order; the last still open was on the enderman's side. Two blows there came in 31 of the 120 plays of the three counts. Now its head first, then the cells nearest the enderman.

| One machine | Before | With f and g |
| --- | --- | --- |
| Pearl, the two seven blocks off | 38 of 40 | 7 of 7 at ticks 148 to 201 |
| Nearpearl (new): two and a half off | 7 of 8, at ticks 138 to 486 | 7 of 7, 141 to 159 |
| Cave room: a second blow | 3 of 8 | 0 of 7 |

**The bars, from zero,** sixteen cases, 40 plays: those of the section before, and Nearpearl killed and alive in 40 of 40. The blows taken in the pearl cases are given. Without d to g (f0ce516a8), 10 plays: Barged and Alonger fail in at least 7. Then one gate on the final head.

### Their count: two cases missed (Actions run 51998005105, code 394c47a46), and what is made of it

Fourteen of the sixteen cases 40 of 40, Pearl among them; without d to g Barged and Alonger fail in 10 of 10.

- **Cave room: 3 of 40 dead,** worse than with the fixed order, and a second blow in 21 of 40. **The order did it (g).** The cells nearest the enderman are those it is stepping into: 28 blocks refused in the 40 plays, against 8 to 13 with the fixed order. Each costs some six ticks, and meanwhile it comes round by the far side, still open.
- **Nearpearl: 1 of 40 not killed.** With its eyes behind the roof an enderman that is struck doesn't turn on the player. The knock used what was in hand, a cobblestone at about one of its forty health, 50 times over.

**The cave room compared, STAGED, one machine:**

| Order | Plays | Dead | A second blow |
| --- | --- | --- | --- |
| **Fixed, as before** | 180 | 1 | 26 |
| Farthest from the enderman first | 180 | 1 | 27 |
| Nearest first (g) | 40 | 2 | 14 |
| Fixed, and knocked off between blocks | 40 | 10 | 19 |
| The same, only with four cells or more open | 40 | 5 | 5 |

- **g is taken back:** the fixed order again, by the lead's word that of two that come out level the old one stays. The 7 plays it was first judged by were too few.
- **What stays: one in some 180 dies in the cave room.** It was 0, 0 and 1 of 40 in the three counts with the fixed order.
- **f stays, with the sword:** the enderman is struck until it is dead or comes, and those blows count as headway.
- **Eight rounds of all sixteen cases on one machine with this:** 128 of 128. Nearpearl killed at ticks 143 to 157, Pearl at 149 to 155 and once 272; the cave room 8 of 8.

### Read by the lead, one time limit mended, and the bars of the count to come (2026-12-26)

**The limit.** While its eyes are behind the roof the enderman is neither after the player nor in sight as one whose pearl is wanted, and a stand nobody calls for ends after 100 ticks. Eight blows with a stone sword take about 90. **Now a blow landed on it counts as its being there still;** the 400 ticks without a blow bound the stand as before.

**A figure for it, STAGED, one machine: no difference seen.** Nearpearl with a stone sword that strikes for a wooden one's damage, ten blows:

| | Killed and alive | At ticks |
| --- | --- | --- |
| Without the mend | 5 of 5 | 169 to 187 |
| With it | 5 of 5 | 176 to 225 |

So the fault is read from the code, not seen in play. With a real wooden sword there is nothing to compare: the player makes a stone one before it looks for a pearl (5 of 5 plays, no roof begun). None of these is a case in CI.

**Merged in before the count:** main 4e1099641 (train 76) and F-25c6k35's head df16ad22f, which is to be on main before this. The two meet in the fight itself: one stays under its roof, the other by its dig, and an enderman is never fought from a dig.

**The bars, from zero, written before the count:**

- **Cave room: 80 plays, at most one dead,** changed by the lead before this count, in place of 40 with none. It is no easier: at one dead in 20, forty of forty would pass 13 times in 100, this 9. At the one in 180 seen above it passes 93 times in 100, not 80.
- **The other fifteen cases: 40 of 40 each,** as before: killed and alive in the rule's own (5, 9 and 13 health, Barged, Alonger, soul sand, both pearl cases, nearly dead enderman); Holed never goes along; less covered in no tick; the five guards.
- **Without d to f (f0ce516a8), 10 plays:** Barged and Alonger fail in at least 7 each.
- **The gate after it:** its own, once F-25c6k35 is on main and merged in, so that the two sides differ in this alone.

### The count (Actions run 52017048284, code 0104b6907): fifteen cases met their bar, the cave room missed its

| Case | With it | Without d to f (f0ce516a8) |
| --- | --- | --- |
| 5, 9 and 13 health, soul sand, both pearl cases, nearly dead enderman | 40 of 40 each | 5, 9, 13: 10 of 10 |
| Barged | 40 of 40 | fails 7 of 10 |
| Alonger | 40 of 40 | fails 10 of 10 |
| Holed; less covered in no tick; the five guards | 40 of 40 each | Holed 10 of 10 |
| **Cave room** | **77 of 80: three players dead, the bar was one** | not played; 10 of 10 dead on main in the first count |

- **The three deaths are one course of events.** The first blow at once, the second some 36 ticks in, with three or four blocks up. That one knocks the player into the next cell, and the roof has to go up round that cell: five or six blocks more. The third blow comes 24 ticks later, at tick 60, with the last one or two still open.
- **27 of the 80 players took a second blow;** 24 of them had their roof whole in time.
- **Nothing of d, e or f did it,** and F-25c6k35's step back into its dig came in no play.
- **With the fixed order in all:** 4 of 200 dead in the counts, 1 of 180 on one machine; together 5 of 380, some 13 in 1,000. The one in 180 was the lucky side of that.
- **What would mend it, not tried:** a block goes up every six ticks or so, where the game lets a player place one every four.

**The lead's word on it:** the bar stays at one dead in 80 and is missed; no new bar for the same code. #1027 goes on with that written on it, for on main all ten die there. F-25c6i17a stays open with exactly this criterion unmet, and the cave-room case doesn't join CI; the other fifteen do. It is a class of its own, `NativeLowRoofRoomGameTests`, named with its reason in the list of classes run apart (`tools/support-batch-01/support.py`). The gate still decides.

### Main and F-25c6k35 with F-25c6k40 taken in: the classes, three times (2026-12-27)

On 88b08a6d0, which holds main's train 82 and #1125 (256b89dfc). One clash: two new blocks side by side in `PortalRunCampaign`, both kept. In the fight the order is now: under its roof before an enderman; the shield for a blaze's shots (F-25c6i15); the step back into its dig (F-25c6k35).

**51 classes that fight, hunt pearls or build a roof, 258 tests, three rounds on one machine: 258, 257 and 258.** The one red is main's `NativeFlameBetweenGameTests`, "a flame at its feet is left and the fight goes on": badly hurt by a blaze, the player rested behind cover till its 900 ticks were over. No rule of F-25c6i17's acts without an enderman. Its class alone, 36 plays a side:

| "A flame at its feet" | Failed | Median ticks |
| --- | --- | --- |
| With F-25c6i17 | 0 | 129 |
| 256b89dfc, without it | 1 | 128 |

### The gate: passes, read by hand (2026-12-27, run 52151205820, 36bac7ace against main)

#1125 was on main by then, so main is the other side. Three runs a side, 498 scenes on both: **115.3 failing a run with it, 114.0 on main, p = 0.416;** no death kind near its limit. "Other", where a death by an enderman counts, is 9 against 6.

**It says no broad harm and nothing of the rule itself:** no roof was built in the three runs. Its line came once, "finds no low roof".

**Two of the thirteen scenes run alone stood near the limit, and were read play by play:**

| Scene, ten plays a side | With it | Main | |
| --- | --- | --- | --- |
| 303 Kindred 236,979 (e40c12) | 8 failed | 2 | p 0.0115, the limit 0.01. With it six in lava, one on hot ground, one by a fall; main one in lava, one by a fall |
| 101 Sol 116,233 (e40a23) | 10 | 6 | p 0.043: zombies and a creeper by night, on both sides |

- **No enderman and no pearl is named in any of the 40 plays,** and nothing in this change acts without one: the stand, its fight, the stop for it and the pearl step each ask for an enderman first. None of its lines came in either scene.
- So both sides played the same rules there. Among thirteen scenes, one at 0.0115 or less comes by chance in some 14 gates of 100.

**One death by an enderman 15 ticks after a line** (8675309 Kindred 20,101, run 1), told by the gate and not asked to be read: at 4 health, a skeleton, a zombie and an enderman after it, the rule found nothing to set a block against, said so, and the player backed off as main does. In the first gate the same scene had the same death.

### Main taken in again (2026-12-27, train 85)

Two clashes, both sides kept: the fight under its roof beside the step away from lava (E-07e4), and the stop for the roof beside a jump over a gap. Under its roof the fight takes that branch first, so the step from lava is never asked there. The change's own lines are the same before and after; CI is the check on it.

## F-25c6i17h: a block of its roof every four ticks, not six (filed, no code)

The three who died in the cave room lacked one or two blocks when the third blow came. A block goes up about every six ticks; the game lets a player place one every four. First a look: where the six go (the look at the cell, the placing, the check after it), and what else counts on six and would move with it, F-25c6p9's margin for a seal for one. Then an outline. After F-25c6k40.
