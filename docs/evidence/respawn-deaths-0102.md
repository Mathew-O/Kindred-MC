# F-25c4ik — Why a player with no goal dies again soon after a death

Date: 2027-01-02
Agent / branch: temporary worker for the Engineering lead, `claude/respawn-deaths-0102`, from main `f5673670`
Status: in progress. A diagnosis, a STAGED case that fails on main, and a repair counted in four arms ([below](#the-repair-in-four-arms)).

**First: this is the fault of a player with no goal and nothing to fight with.** 0 of e40c22's 41 later lives ended within 600 ticks of the last death, against 374 of 460 in E-73. A player with a goal is not helped by any of this.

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

## Limits

- The repair is a guess until built. A bare-handed fight was not tried. The goal's own comment calls one with a zombie lost.
- E-73 and e40c22 differ in more than the goal (worlds, teammates, gear, where deaths happen). The staged case is what sets the goal apart.
- One mob in the case; 228 of the 365 had more, or another kind, near in some line.
- The case doesn't kill and respawn its player. Respawning among the mobs that killed it is real (109 of 111) and is vanilla's, not the player's choice: the baseline has no bed.
- Five worlds of one build. Samples are 20 ticks apart.
- **Against the [E-73 page](E-73.md):** its "every death record has task `nothing`" is true of `eval-result.json`, whose field names a goal's task. The consoles say what ran: `native_wait` 210, `native_retreat` 136, `native_goto` 28 of the 374. Its counts otherwise agree.

Next: the lead's word on the repair and its bar. Manifest changes: none.
