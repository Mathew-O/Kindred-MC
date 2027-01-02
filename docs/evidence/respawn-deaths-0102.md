# F-25c4ik — Why a player with no goal dies again soon after a death

Date: 2027-01-02
Agent / branch: temporary worker for the Engineering lead, `claude/respawn-deaths-0102` (diagnosis), then `claude/respawn-repair-0102`; both from main `f5673670`, and the counts of both rounds on that base. Main `c8967efe` was merged in after them
Status: in progress. A diagnosis, a STAGED case that fails on main, a repair counted in STAGED scenes, and the five E-73 baseline worlds run once with it ([result](#the-five-worlds-with-the-repair)) and once on main without it ([control](#the-control-main-without-the-repair)).

**First: this is the fault of a player with no goal and nothing to fight with.** 0 of e40c22's 41 later lives ended within 600 ticks of the last death, against 374 of 460 in E-73. A player with a goal is not helped by any of this.

**The repair.** With no goal and nothing to fight with, a player walks off from a mob that can get at it, as one with a goal does; and its one-block step back is away from the mob, never into a doorway. **On the final code all 520 plays met their bars** ([the sixth round](#the-final-code-the-sixth-round)): one husk killed main 20 of 20 and the change 0 of 40. **It lives by leaving; nothing here shows that it then gets anything done.**

**The first form of it was unsafe and its own first guards didn't show it:** it opened its door and walked out to a zombie it could see, 20 of 20, where main stayed in. The lead's review found the gap. Five rounds were counted before the last; every red is below with its cause.

## Question

Why does a player die again within 600 ticks of a death? Research dependency: survival, under every pillar. A player that can't outlive its respawn can't form goals, learn or cooperate.
Written before reading: the same pattern missing from the E-40 consoles, or a staged case that passes on main, would count against the finding.

**Answer.** In E-73 a player with nothing in its hands has no blow to choose, and its only answer is a step of one block that doesn't ask where the mob is. Otherwise it waits two seconds at a time or stands. One husk is enough.
**The first of those two tests went against a shared cause,** as said above: a player with a goal is steered by other code.

## Material

- E-73: run 53249737292, build `110e5c7b`, seeds 454770730, 1499433365, 191539772, 1227042752, 1276493056 (`e40-seed-*`, `e40-view-*`). Worlds not opened, held-out seeds not touched, nothing dispatched.
- E-40: the ten consoles of e40c22, build `4f8f7c9a`, on `claude/corpus-data-e40c22-0102`.
- [relives.py](respawn-deaths-scripts/relives.py) (one console, with the view and the replays) and [laterlives.py](respawn-deaths-scripts/laterlives.py) (the same fields for runs with a goal). Read-only, standard library.
- Main's `companion-server-adapter/src/main` differs from `110e5c7b` by one log line, so what follows holds for both.

## E-73: the 374 short lives of 460 later ones

374 agrees with the [E-73 page](E-73.md). A "short life" ends within 600 ticks of the same player's last death. Each is in one class, by its killer.

| Mechanism | Short lives | What the records show |
| --- | --- | --- |
| **1. A mob on foot, never struck** | **365 of 374** (husk 219, zombie 121, drowned 15, spider 10) | |
| 1a. its step back stopped by something in the way ("no headway") | 289 | then no step back for 100 ticks |
| 1b. stepped back, none of them stopped so | 69 | |
| 1c. no step back | 7 | |
| 2. A skeleton's arrows | 5 | nothing held, no shield |
| 3. A creeper | 3 | |
| 4. Suffocated in a wall | 1 | |

Over all 374:

| | |
| --- | --- |
| Lives with an attack or a fight | **0** |
| Health and food in the first sample after waking | 20 and 20 in all 374 |
| Held at death | nothing 367, sand 4, dirt 2, rotten flesh 1; armour 0 in all |
| Woke within 32 blocks of its last death | 366 (medians 13 to 17 by seed) |
| A mob of the killer's kind in the kept box as it woke | 109 of 111 wakings with a replay |
| Moved under 1.5 blocks before the first hurt | 284; first hurt 131 to 167 ticks after waking (medians; 230 in 1227042752, two lives) |
| First hurt to death | 173 to 210 ticks (medians; 473 in 1227042752) |
| Samples from the first hurt on (3,694) | `native_wait` 2,175 (59%), no step 934 (25%), `native_retreat` 450 (12%), `native_goto` 135 (4%) |
| Steps back with no headway, by side (365) | **north 298**, south 57, east 9, west 1 |
| Only one mob within 8 in every "hurt fast" line | 137 of the 365 in class 1 |
| Night; under the sky | 235; 366 |

Food isn't the cause: it was never under 17 at a short life's death. Night isn't either: 139 were by day, and husks don't burn.

**Unknown.** Whether the killer is the same mob as last time: the records give kinds, not one identity from death to death. What else the player weighed: options are not recorded. Whether one step back went toward or away from the mob: the mob's place is not in the samples.

## e40c22: the pattern is not there

| | e40c22 | E-73 |
| --- | --- | --- |
| Deaths; later lives | 68; 41 | 465; 460 |
| Within 600 ticks of the last | **0 of 41** | 374 of 460 |
| Within 1,200; 2,400; 6,000 | 1; 4; 6 | not counted |
| Later lives with a fight | 41 of 41 | 0 of the 374 |
| Nothing in hand; no armour at death | 6; 24 of 41 | 367; 374 of 374 |
| Killed by a mob on foot (same kinds) | 17 of 41 | 365 of 374 |
| This code's step back from a mob | 0 (the 28 `native_retreat`s with a source are all the hazard's) | its main answer |

Respawned players there are as bare at first. They live on, a median of 47,809 ticks from death to death, and each of those lives has a fight in it. Later deaths there are other faults: skeletons, lava, blazes, and two runs of deaths without armour (505 Sol, 8675309 Echo), each with fights. That "107 of 161" deaths are later lives says only that they were not the first.

## The cause in the code

Paths are `companion-server-adapter/src/main/java/dev/kindred/fabric/`, lines on `f5673670`.

1. **No blow is on offer with empty hands. A fault.** `NativeTacticalObserver.scanWeaponProfiles` lists what hits, and passes over empty slots (`:224`); the hand itself is never added. `TacticalPriorityPolicy.generateCandidateOptions` (companion-core) makes strikes only for listed weapons, so what is left is "stay" and "retreat". `PlayerRuntime:5348` (the strike) is never reached. "Stay" does nothing without a shield.
2. **The step back doesn't ask where the mob is. A fault.** `PlayerRuntime:5375` calls `findBestEscapeDirection(player, null, 0, …)`. With no threat given, every free side scores 1.0 (`:4079`), so the first in the order north, south, east, west wins (`:4058`). That is the 298 of 365. The creeper's retreat beside it gives the mob's place (`:5136`, `:5138`).
3. **The step is one block, then a rest of 100 ticks unless it has just been hurt** (`:5378`), and 100 ticks with none after one that got nowhere (`:4037`, `:10702`). An authored rule doing what it says: it was written so that a player isn't walked away for ever, and F-25c4dh9 so that it doesn't push against a mob. A mob that walks at it gains it back at once.
4. **Between them it waits.** Hurt and too full to eat, the two-second wait is offered whatever is after it (`:6534`). While it runs the player is busy, so `mayDecide` is false (`:9807`) and the reflexes are not asked (`:9824`). Authored, but it takes no account of a mob in reach.

With a goal all of this is skipped: `goalOwnsCombat` (`:5322`, `:5346`) leaves the fight to `PortalRunCampaign`, which walks an unarmed player some ten blocks off from every hunter, and strikes what has closed in ("No weapon in hand", its `defend`; `backOff`).

## The staged case

`NativeRespawnUnderAttackGameTests.withNothingInHandAndNoGoalItOutlivesOneHusk`. STAGED: full health and food, no items, no goal, resumed as the evaluation resumes it, on open stone by day on Easy; one husk 8 blocks north, its own AI. Passes if the player is alive 900 ticks on, however it does it.

Run here on Java 21 with `./gradlew --offline :companion-server-adapter:runGametest`, the `fabric-gametest` list narrowed to the class, as CI's shards narrow it. Once as committed: **red**, "Killed by one husk: dead 268 ticks after the husk was set down, struck 9 times; the husk at 20.0 of 20.0 health, never more than 8.0 blocks off; steps begun {native_retreat=4, native_wait=4, no step=8}". Then the same body repeated by a throwaway class, not committed:

| Scene | Killed | Husk's health at the end |
| --- | --- | --- |
| **As committed** | **20 of 20**, at 237 to 276 ticks | 20.0 in all |
| The husk to the south, so the step north is away from it | 10 of 10 | 20.0 in all |
| The same player given the portal goal | 0 of 10, never hit | 20.0 in all: it walked off, 41 to 43 walks |
| No goal, a wooden sword in its hotbar | 0 of 10, never hit | 0 in all |

So the scene can be lived through by code already there, and the two things that differ are the ones named above. The southern case shows that aiming the step is not enough by itself.

## Proposed repair, in words (as written before the arms)

**An unarmed player with no goal answers a mob on foot as one with a goal does:** it walks off from everything after it, by where they are and some ten blocks at a time, and strikes with its hand what has closed in. The hand counts as a weapon where weapons are listed. The injured wait is not offered, and gives way, while a mob on foot that can reach it is after it. Reuse the goal's way off; no second controller.

It should also help a player whose only tools broke, one with a goal stopped or finished, and the players of modes without a survival goal.

**Bar, before any count:** the case red on main at least 18 of 20 (20 of 20 here), the change alive at least 38 of 40, the southern scene the same. Guards, each at least 19 of 20 and as on main: a wooden sword, the portal goal, a creeper hissing beside it, lava or a drop on the far side (no walk into it), an enderman or zombified piglin not after it (not struck), a cow (not struck), hurt with no mob about (it waits as before), walled in with a zombie outside (it stays).

**What would count against it:** later deaths within 600 ticks not down by half on fresh E-73 worlds (not the held-out ones); deaths moved to falls, water or lava by the walk; or a player that only walks away for days. The goal's control did that for its 900 ticks, and the husk lived. Living on is needed for a first log, and isn't one.

## The repair, in four arms

Written before any play of a count, 2027-01-02. One commit, a switch (`kindred.unarmedArm`) for the arm, each with all before it. All need no goal.

| Arm | What it adds |
| --- | --- |
| A | The step back is from the nearest mob it sees |
| B | Nothing carried to fight with and a mob it sees after it: the goal's own walk off (`backOff`), first. After one is refused, none for 100 ticks |
| C | The hand counts as a weapon: struck with only where no walk off is on offer, at a mob after it and in reach, never a creeper, not under 6 health |
| D | No injured wait while a mob it sees is after it, and one under way is cut |

**Scenes** ([the case's class](../../companion-server-adapter/src/gametest/java/dev/kindred/fabric/NativeRespawnUnderAttackGameTests.java), frozen here; starts, distances and moments shifted by play, the same for every arm). NORTH as committed, SOUTH, and BOTH (a husk from each). Alive at 900 ticks passes.
**Bar.** Main dead in at least 18 of 20 in NORTH. Each arm: NORTH 40, SOUTH 20, BOTH 20, given with 95% Wilson intervals. Recommended: the smallest arm with at least 38 of 40 in NORTH; SOUTH and BOTH are told beside it.
**Guards**, each 20 of 20 on the recommended arm, main beside it: SWORD and GOAL (alive); CREEPER (alive, no blow, steps off); SKELETON (no blow, no step of its own nearer it); HURT (five health: alive, no blow, steps off); QUIET (no step at all); LEDGE (never off a shelf, into water or into lava but by a hit).
**Against it:** a red guard; or plays of C and D that end with more harm taken than the same play of B.
No play is left out or repeated. Plays are local.

**Second round, written after the first was read and before any of its plays.** In the first, A alone kept nobody alive and B met the bar, which leaves open whether B needs A. So one more arm, **B without A** (the walk off; the one-block step as on main), plays every scene and guard under the same bar: NORTH 40, each other 20. If it meets the bar with every guard 20 of 20, and isn't hurt in more LEDGE or SKELETON plays than B, A is left out. Read beside it, with no bar: what each hit was, how far it walked, and how much of the time.

**Third round, written after the lead's review of the change and before any of its plays.** Two things the frozen list had left out.

- **HOUSE**: in a closed room with a shut door and glass windows, a zombie outside after it. **HIDEOUT**: shut in one cell, a gap at eye height. By the code, glass stops its sight (`canSee`), so HOUSE may pass for want of a mob seen; so also **HOUSE_OPEN**, the same room with no glass, where it can see out and the door opens to it. 20 plays each on main and on the change. Guard: alive and never out of its shelter, 20 of 20, or no worse than main if main goes out.
- **AFTER**: 20 plays; once the mob is gone it does what main's player does with none about (UNTOUCHED, 20 on main): nothing, or, hungry with raw beef, a furnace and coal, it eats.
- If a shelter guard fails, the walk off is taken only from a mob with a way to the player, and every scene and guard is counted again on the final code, with the bars as they stand: NORTH 40, each other 20.

**What the third round showed, and the recount, written before its plays.** On `77e5be9d` HOUSE, HIDEOUT and AFTER each passed 20 of 20, as on main. **HOUSE_OPEN failed 20 of 20: it opened its door and walked out to the zombie's side of it, 12 to 374 ticks on. Main stayed in 20 of 20.** So the walk off is now taken only from a mob that shoots or whose own path ends at the player, and it is given by a run of its own, not by `entry.campaign`. Everything is counted again on that code: NORTH 40; SOUTH, BOTH, each earlier guard and AFTER 20; HOUSE, HOUSE_OPEN and HIDEOUT 40, the second 20 from other starts (the lead's word: 20 clean plays leave room for a fault in one of seven). Same bars; a shelter guard is 40 of 40. Every failure is read.

**That recount, on `a237deb80`: stopped by two red guards, not added to any other.** 357 of 360 passed.

| Fault, read from its plays | Mended by |
| --- | --- |
| SKELETON 18 of 20: twice its one-block step, always tried north first, took it nearer the skeleton | **A, back in.** The second round's rule left A out only while every guard held without it |
| HOUSE_OPEN 39 of 40: one walked out at 757 ticks. A zombie of the kind that can break doors has a path through a shut one, though it may not break it on Easy. Staged as HOUSE_BREAKER, 8 of 10 went out | A way through a shut door is no way |
| No red, but LEDGE hurt in 20 of 20 (9.5) and CREEPER in 10 of 20: each play began with a step back before the walk. A mob in the air, as one just set down, has no path, so it was held harmless for 10 ticks. Read from the code and the steps, not staged alone | One in the air is asked about again at once |

**Fourth round, written before its plays.** On the code so mended with main `e198b0a7f` or later merged in, all from zero and from starts no mend was made from (plays numbered from 40): NORTH 40, SOUTH 20, BOTH 20; the guards against death or being drawn out 40 each (HOUSE, HOUSE_OPEN, HOUSE_BREAKER, HIDEOUT, HURT, LEDGE, CREEPER); SKELETON, SWORD, GOAL, QUIET, AFTER 20 each, and **RETURN** 20.
RETURN: does it go back to what it was doing? Hungry with food in hand, its hunter taken away in half the plays and put out of range for good in the others, it must begin to eat within **60 ticks**. Main with no hunter at all began 3 ticks on in 20 of 20; the rest is for the walk under way to end.
Bars as they stood: NORTH at least 38 of 40; every guard all of its plays. Starts come round after 80 plays. Those of the first two rounds came round after 20, so NORTH's 40 there were 20 starts twice.
The two cases that join the suite, `withNothingInHandAndNoGoalItOutlivesOneHusk` (NORTH) and `shutInItsHouseItStaysInFromAZombieOutside` (HOUSE_BREAKER), need 40 of 40 each on Actions.

**The fourth round, on `1b13ebd0d`: stopped by one red guard, not added to any other.** 479 of 480 passed: every guard at its bar but HOUSE_OPEN, 39 of 40, out at 650 ticks. `EntityNavigation.findPathTo` gives back the path a mob is already on if the place last asked about is the one asked about now. So from its second asking on, a zombie's stroll past the window was read as a way in. Staged as HOUSE_STROLL, the player went out **10 of 10**. Mended: a search of its own, by the mob's rules of walking, that leaves the mob's navigation alone. It also works for a mob in the air. The same trap stands in `mobReachingToEat`, on main, which this doesn't touch.

**Fifth round, written before its plays.** As the fourth, all from zero on the code so mended, with HOUSE_STROLL 40 added, and from starts no mend was made from: plays numbered from 80, which no round has played. Starts now come round after 240 plays. LEDGE differs only in the husk's distance and the moment, as it has from the first. A third case joins the suite, `shutInItsHouseItStaysInFromAZombieStrollingBy` (HOUSE_STROLL), 40 of 40 on Actions as the others.

**The fifth round, on `21334b6ae`: stopped by a red guard part way, not added to any other.** HOUSE_STROLL failed 4 of its first 20, each with the zombie to the north; 295 of the 299 plays done passed. The step back, aimed now, took it south into its own shut doorway. There the zombie's way ended a block off, with the shut door between, and counted as a way in, so it asked for a walk off and stood at the door for up to 555 of 900 ticks. Mended: no step back into a doorway, and a way that ends a block off needs nothing standing between. The scene's line, the middle of the wall, is as it was.

The four starts, played again on the mended code as a check, held, with thirteen more.

**Sixth round, written before its plays.** As the fifth, all from zero on the code so mended, plays numbered from 120.

## The final code: the sixth round

On `f47744346`, main `5d47c98a7` in it. Plays started and judged: 520 and 520. Each is watched for all 900 ticks. Main was played on the same starts, its `PlayerRuntime` put in place of this one's.

| Scene | Main | The change |
| --- | --- | --- |
| NORTH, dead | 20 of 20 | **0 of 40** (0 to 9%), none hurt |
| SOUTH, dead | not played again (20 of 20 before) | 0 of 20 (0 to 16%), none hurt |
| BOTH, dead | 20 of 20 | 0 of 20 (0 to 16%), 2 hurt, 2.5 at most |
| HURT, five health, dead | 40 of 40 | **0 of 40**, none hurt |
| LEDGE: dead; hurt; middle, most; off the shelf | 0; 40 of 40; 17.0, 17.0; 40 | 0; **11 of 40**; 0, 14.5; 7, each just after a hit |
| SKELETON: passed; dead; hurt; middle, most | 10 of 20; 6; 20; 19.5, 25.3 | 20 of 20; 0; 13; 3.0, 8.5. Read as no worse |
| CREEPER | not played again | 40 of 40, none hurt |
| HOUSE; HIDEOUT; HOUSE_OPEN | 20 of 20 each (third round) | 40 of 40 each, none out |
| HOUSE_BREAKER; HOUSE_STROLL | 20 of 20 each | 40 of 40 each, none out |
| SWORD; GOAL; QUIET | not played again | 20 of 20 each, none hurt |
| AFTER | UNTOUCHED 20 of 20 | 20 of 20: nothing, or it eats |
| RETURN, within 60 ticks | 3 ticks with no hunter | 20 of 20, 3 to 25 ticks |

**On Actions, each case that joins the suite, 40 of 40** ([run 53303952833](https://github.com/Mathew-O/Kindred-MC/actions/runs/53303952833), the same code, a fresh server for each of 40 runs, 120 lines for 120 plays):

| Case | Bar | On Actions |
| --- | --- | --- |
| `withNothingInHandAndNoGoalItOutlivesOneHusk` | 40 of 40 | 40 of 40 |
| `shutInItsHouseItStaysInFromAZombieOutside` | 40 of 40 | 40 of 40 |
| `shutInItsHouseItStaysInFromAZombieStrollingBy` | 40 of 40 | 40 of 40 |

Rule 5: each verdict is taken once, at the end, from what was noted as it happened (the first time out is kept), and fails the case outright.

**AFTER, read as well as played.** The first form began `entry.campaign` for a player that never had a goal. Places that ask only whether there is one would then have acted for it: its meal kept for the crossing or cooked first, the dry ground a faction walk swims back to, what it wants from a chest, its night's settings, and the stage told in death records and results. No play showed a difference. It now has a run of its own that nothing else reads.

**Walking.** NORTH: 117 blocks in the middle, 47% of its ticks, and still walking in the last 300 in 40 of 40. HURT 46%, SKELETON 39%, BOTH 39%, SOUTH 32%, LEDGE 23%, CREEPER 10%. The mob was never hurt without a sword.

**How it grew.** Four mends came after the first form. Three are one rule, the mob must have a way to the player, got wrong three times: no such rule, then asked of the mob's own navigation (a shut door counted, a stroll counted), then ended a block off through a door. The fourth is the step back: aimed, and not into a doorway. In all it is two rules.

**SKELETON in the earlier rounds,** the number the second round's rule for leaving A out needed: hurt in 20 of 20 on main, 17 of 20 on B and 14 of 20 on B without A.

Lines: [round6](respawn-deaths-scripts/round6.txt.gz), [main on its starts](respawn-deaths-scripts/round6-main.txt.gz), [rounds 3 to 5](respawn-deaths-scripts/rounds3to5.txt.gz).

**Counted again on the merged code** (`ad8e1a03`, main `62726c76` in it, which brings E-75a's sight and E-75b's swing): 40 of 40 for each of the three, 120 plays started, 120 judged, 120 closing lines ([run 53309253104](https://github.com/Mathew-O/Kindred-MC/actions/runs/53309253104), `respawn-deaths-scripts/actions-merged.txt.gz`). The other scenes were not played again on it. The full suite on the same commit passed in all six shards at the first try ([run 53309255366](https://github.com/Mathew-O/Kindred-MC/actions/runs/53309255366)).

## What the first two rounds showed

Superseded: these are of earlier forms of the change. "The change" here is B without A, without the later rules.

Alive at 900 ticks, of all plays. A, C and D are not in the change; they stand at `e42676a2d`.

| Arm | NORTH | SOUTH | BOTH |
| --- | --- | --- | --- |
| Main | 0 of 20 (0 to 16%) | 0 of 20 (0 to 16%) | 0 of 20 (0 to 16%) |
| A | **0 of 40** (0 to 9%) | 0 of 20 (0 to 16%) | 0 of 20 (0 to 16%) |
| B | 40 of 40 (91 to 100%), none hurt | 20 of 20 (84 to 100%), none hurt | 20 of 20 (84 to 100%), none hurt |
| C; D | each as B, none hurt | each as B | each as B |
| **B without A, the change as it then was** | **40 of 40** (91 to 100%), none hurt | 20 of 20 (84 to 100%), none hurt | 20 of 20 (84 to 100%), **hurt in 3, 12.5 at most** |

- **A did nothing for anyone.** A step of one block away is gained back at once. B doesn't need it: without it every bar and guard is met, so by the rule written before the second round it is left out. The step back stays as on main, still to the first free side from the north. Against that: with two husks the change was hurt in 3 of 20 and B in 0 of 20, and again in 3 of 20 in the check below. That may be A's doing or chance.
- **No blow was struck in these three scenes by C or D, so nothing is shown about the bare hand there.** On the shelf C struck in 14 of 20 plays and D in 17, unhurt. That was no scene for judging it.

Guards, main against the change, 20 plays each:

| Guard | Main | The change |
| --- | --- | --- |
| SWORD; GOAL; QUIET | 20; 20; 20, none hurt | 20; 20; 20, none hurt |
| CREEPER | 20, all hurt (9.9 in the middle, 10.8 most) | 20, none hurt |
| HURT (five health) | **0, all 20 dead** | **20, none hurt** |
| SKELETON | 13; 5 dead, all hurt (20.5 in the middle, 25.3 most) | 20; none dead, 14 hurt (3.5 in the middle, 11.5 most) |
| LEDGE | 20 by the criterion | 20 by the criterion |

SKELETON was a guard, so it is read as no worse, not as a gain that was set out to be shown.

**LEDGE, the harm itself.** The criterion asks only whether it left the shelf by its own step, so it hides this:

| 20 plays each, the same starts | Dead | Hurt | Middle | Most | Off the shelf |
| --- | --- | --- | --- | --- | --- |
| Main | 0 | 20 | 16.8 | 17.0 | 20, each just after a hit |
| B | 0 | 6 | 0 | 22.0 | 4, each just after a hit |
| **The change** | 0 | **0** | 0 | **0** | 0 |

B's sources were not recorded. By their sizes, its four that left the shelf took one to five blows of 2.5 and then a fall of 7, and the other two took blows only, nine in the worst (22.0, over a full bar, with healing between). B and the change differ there by less than 20 plays settle: the change was 0 of 40 with the check below.

**How much of its life is walking.** The change, 20 plays a scene (NORTH 40):

| | Walked, middle | Ended from where it stood, middle | Share of ticks walking | Of the last 300 |
| --- | --- | --- | --- | --- |
| NORTH; SOUTH; BOTH | 117; 112; 115 blocks | 80; 75; 72 | 40%; 32%; 37% | 30%; 19%; 25% |
| HURT | 118 | 81 | 42% | 32% |
| SKELETON | 147 | 63 | 52% | 46% |
| LEDGE; CREEPER | 49; 29 | 21; 27 | 19%; 11% | 9%; 2% |
| GOAL, for comparison | 195 | 81 | 86% | 82% |

It was still walking in the last 300 ticks in 30 of 40 NORTH plays. The mob was never hurt in any scene without a sword, so it may be met again.

**The code as it then stood** (the switch and A, C and D taken out, main `c8967efe` merged in), a check and not a count: NORTH 20, SOUTH 10, BOTH 20, HURT 10, LEDGE 20, CREEPER 10, SKELETON 10, SWORD 5, GOAL 5, QUIET 5, all 115 passed by the same criteria. In the same run the committed case and the existing classes for the step back, survival, rescue, defence, attention and combat passed: 156 of 156 required. Every play's line is in [counts.txt.gz](respawn-deaths-scripts/counts.txt.gz), read by [arms.py](respawn-deaths-scripts/arms.py).

## The prediction for E-73's worlds

Written 2027-01-02, before anyone ran it. The five baseline worlds (454770730, 1499433365, 191539772, 1227042752, 1276493056), Easy, 288,000 ticks, settings as in the [baseline](E-73.md), which had 374 of 460 later deaths within 600 ticks of the last.

- **Expected: about 90 later deaths within 600 ticks, and no more than 120.** Left over: crowds, arrows, walks with nowhere to go, respawning among the mobs. This is a judgement, not worked out from a model.
- **Against the repair: 188 or more** (not down by half), or half or more of later deaths still within 600 ticks. Between 121 and 187 it helps less than I think.
- **Also against it:** more deaths by fall, lava or drowning than the baseline's 2 falls and no lava or drowning; or `native_goto` from `wayOffCandidate` filling over half of a world's ticks.
- **Walking off, its share of the ticks** (added 2027-01-02 after main `62726c76` was merged in, before any of these games was started). Expected: about 15% over the five worlds, 25% at most. It walked 32 to 47% of the ticks in the scenes with a husk after it throughout, and in a world there is often none. **Above 35% over the five, or above half in any one, is a loss:** it lives, and spends its life leaving. Counted from the starts and ends of `native_goto` steps proposed by `wayOffCandidate`, over all the ticks watched. This is a judgement too.
- **Settings:** as the baseline's line, one player, no goal, Easy, `view=events`, the experience recorder off. Only the build differs, and it holds all of main since `110e5c7b`, not this repair alone. So a fall in deaths is the build's, and the steps proposed by `wayOffCandidate` are what ties it to this.
- **Not expected:** a first log, a tool or a project. If deaths fall and nothing else changes, this bought time, and the missing goal is the next fault.

These worlds have been looked at, so this tests the repair and not general play. The held-out worlds stay unopened.

## The five worlds with the repair

[Run 53310361309](https://github.com/Mathew-O/Kindred-MC/actions/runs/53310361309), batch `e73-respawn-ad8e1a0`, build `ad8e1a03`, dispatched after the prediction was pushed. All five ran their 288,000 ticks; none was left out or run again. Read with `respawn-deaths-scripts/worlds.py`, which gives the baseline its own 374 of 460.

| World | Deaths, baseline | Deaths, now | Later ones within 600 ticks, baseline | Now | Samples in any `native_goto` |
| --- | --- | --- | --- | --- | --- |
| 454770730 | 266 | 7 | 244 of 265 | 0 of 6 | 4.1% |
| 1499433365 | 21 | 2 | 8 of 20 | 0 of 1 | 1.3% |
| 191539772 | 46 | 5 | 17 of 45 | 0 of 4 | 4.4% |
| 1227042752 | 4 | 2 | 2 of 3 | 0 of 1 | 1.3% |
| 1276493056 | 128 | 8 | 103 of 127 | 1 of 7 | 5.1% |
| All | 465 | 24 | 374 of 460 | **1 of 19** | 3.2% |

- **No bar against it was met.** But both my figures were far off: 1 short life where I expected about 90, and 3% walking where I expected 15%.
- **It lives, and does nothing with it.** It was idle in 96.6% of samples (94.4% in the baseline). No first log, tool or project, as expected. This is an E-73 result in its own right. The answer being built is slice 2, wants held at once, not this repair.
- **Falls did not go down with the rest:** 2, as in the baseline (one "hit the ground too hard" on a walk off by day, one "doomed to fall by Phantom"). The bar was more than 2. Two in 24 deaths is a larger share than two in 465, and one came on this repair's own walk. None by lava or drowning.
- **What is left to kill it:** zombie 6, skeleton 6, spider 3, phantom, drowned and husk 2 each, creeper, pillager and fall 1 each.
- **Measured otherwise than written:** the share is from the view's sample each 20 ticks, not from step starts, which the console doesn't print. The samples don't say who proposed a step, so it is every `native_goto`, and the walk off is at most that. 1,112 of the 1,180 `native_goto` steps that ended were the walk off's.
- **What this can't say:** how much is this repair's. The build holds everything merged since `110e5c7b`, and main without the repair had not been run on these worlds when this was written; [the control](#the-control-main-without-the-repair) now has. One run a world, on worlds already looked at.

## The control: main without the repair

**Written 2027-01-02, before the games were started.** The same five worlds and settings on main `62726c76`, the other parent of the merge: everything but the repair. One run a world.

- **Expected: about 370 later deaths within 600 ticks, between 200 and 550, and about eight in ten of all later deaths.** Of what main gained since the baseline, I found nothing that changes how a player with no goal answers a mob. The range is wide because one world's run of deaths at one respawn (244 of the 374) can go either way. A judgement.
- **The drop is not the repair's** if main shows fewer than 20 such deaths, or if under a quarter of its later deaths are such. At a quarter, 1 or fewer of 19 would come by chance about 3 times in 100, if the deaths were independent, which they are not quite.
- **Mostly the repair's:** 188 or more, half the baseline's. **Between 20 and 187:** part came with main, and the page says how much.
- Falls are compared as well: the repair's 2 against main's.

**Result.** [Run 53314607727](https://github.com/Mathew-O/Kindred-MC/actions/runs/53314607727), batch `e73-control-62726c7`, all five worlds to tick 288,000, none left out or run again. Same reader (`respawn-deaths-scripts/control.txt.gz`). One run a world in every column.

Later deaths within 600 ticks, of all later deaths:

| World | Baseline `110e5c7b` | Main `62726c76` | Main and the repair `ad8e1a03` |
| --- | --- | --- | --- |
| 454770730 | 244 of 265 | 289 of 304 | 0 of 6 |
| 1499433365 | 8 of 20 | 0 of 4 | 0 of 1 |
| 191539772 | 17 of 45 | 8 of 24 | 0 of 4 |
| 1227042752 | 2 of 3 | 2 of 9 | 0 of 1 |
| 1276493056 | 103 of 127 | 58 of 81 | 1 of 7 |
| **All** | **374 of 460** | **357 of 422** | **1 of 19** |

| All five worlds | Baseline `110e5c7b` | Main `62726c76` | Main and the repair `ad8e1a03` |
| --- | --- | --- | --- |
| Deaths | 465 | 427 | 24 |
| Falls | 2 | 1 | 2 |
| Samples in any `native_goto` | 0.4% | 0.3% | 3.2% |
| Idle samples | 94.4% | 94.6% | 96.6% |

- **Of the 373 quick later deaths gone since the baseline, 356 went with the repair and 17 with everything merged since,** and 17 is well inside what one run a world can vary by. By the rule above the drop is mostly the repair's.
- **Most of the count is one world:** 289 of main's 357 are in 454770730. In the other four it is 68 of 118 on main against 1 of 13 with the repair. In 1499433365 main had none either, so that world shows nothing of the repair.
- **Against it:** one more fall than main, 2 against 1. Too few to call a rise, and the walk off near a drop is still not shown to be safe.

## Limits

- **It uses two things no client is told** ([E-75](E-75-server-only.md)): that the mob's target is this player, `mob.getTarget() == player` (R1), and a path search by the mob's own rules from where it stands (R2). A person judges both from how the mob moves and from the ground seen.
- `mobReachingToEat` on main asks the mob's navigation in the way that read a stroll as a way in (the fourth round). It is left alone here.
- **What the scenes can't show.** Level open ground, one shelf or a shut room, one or two mobs, 900 ticks (45 seconds). No night, trees, water to cross, crowd or cave. The prediction below is the test of those.
- E-73 and e40c22 differ in more than the goal (worlds, teammates, gear, where deaths happen). The staged case is what sets the goal apart.
- One mob in the case; 228 of the 365 had more, or another kind, near in some line.
- The case doesn't kill and respawn its player. Respawning among the mobs that killed it is real (109 of 111) and is vanilla's, not the player's choice: the baseline has no bed.
- Five worlds of one build. Samples are 20 ticks apart.
- **Against the [E-73 page](E-73.md):** its "every death record has task `nothing`" is true of `eval-result.json`, whose field names a goal's task. The consoles say what ran: `native_wait` 210, `native_retreat` 136, `native_goto` 28 of the 374. Its counts otherwise agree.

Next: main `a495cdc0` (#1331) is merged in; on that head the full suite, and the landing count of the one new gametest class, its bar written before any play: forty servers, each of the three cases 40 of 40, plays judged equal to plays started, one build. A miss is not mended here. The results go in the pull request (#1319), so that the head counted is the head merged. Then the lead's review. Manifest changes: none.
