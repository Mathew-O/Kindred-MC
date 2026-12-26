# The Overworld deaths nobody had an answer to: the decision, not the killer

Claude (COMMS), 2026-12-26, at the lead's word. Read from the consoles of main-t72c (run 51928218500, ten games) and e40c14 (ten games), beside STRONGHOLD's `deaths-by-change` (branch `claude/deaths-by-change-1226`), whose lists it starts from. Every death with its facts and one line: [deaths.csv](deaths.csv). No code was changed and no row filed.

## In short

- **The largest group is the fight against several at once: 17 of 53.** All 17 were below ground and began at 15 health or more. In 12 of them the player began another fight at 11 health or less.
- **Next, 13 were badly hurt with nothing to eat, and were out all the same,** ten of them for more than 1,500 ticks, on work of their own for much of it.
- **Then 12 were out at night. Here main has a rule that should have acted and didn't:** a tree counts as cover, and a treetop is no ground to dig in.

## Which deaths

Overworld deaths that met none of the conditions in STRONGHOLD's lists: 26 in main-t72c, 22 in e40c14. Added are kills by a mob where only `plan` or `water` was met, as those name a kind of death: 5 and 10. That makes 31 and 32. **The lead's count for main-t72c was 29; I could not rebuild it from the list.**

Ten of the 63 have an owner already and are not read further: nine where one step was stopped for a mob again and again and never answered (F-25c6k30), and one drowned (#929). **53 remain, both batches together:** 41 with no armour, 27 killed by zombies.

## The groups, by the last moment a careful player would have done something else

| Group | main-t72c | e40c14 | Both |
| --- | --- | --- | --- |
| Several at once: another fight begun, or stayed in the open cave | 7 | 10 | **17** |
| Badly hurt, nothing to eat, out all the same | 8 | 5 | **13** |
| Out at night, or in a shelter not shut | 8 | 4 | **12** |
| Fell, in a fight or just before one | 0 | 4 | 4 |
| Back to work with the mob still there | 3 | 0 | 3 |
| Other, one each | 2 | 2 | 4 |

The groups are my judgement, one a death. Several fit two: three of the night's twelve were also badly hurt for long.

### 1. Several at once (17)

- **Before:** below ground, at its mining or on its way, 15 to 20 health, a sword in hand, 12 of 17 with no armour. It dug or walked out into an open cave.
- **Then:** it wins the first fight and stays where it is. The next mob is on it before it has healed.
- **The careful player** goes back into its own one-wide dig after the first fight and shuts it, or fights from there.
- **What should have caught it:**
  - F-25c4dh7 breaks a fight off when badly hurt, unless the mob is so close that turning would cost more. Its line "held to fight" is in 8 of the 17. It acted as written, at 5.5 health or less in all eight, by when it was too late.
  - F-22c104a (open) starts at five health with two on it: too late for the same reason.
  - "Hold the passage" is on main, and is the careful answer. The lead found why it is seldom chosen: it acts only while the player stands on the very cell it last found snug (`player.getBlockPos().equals(snug)`), and nothing walks it back there before a fight. That cell is also set only while it holes up, so an ordinary dig is none. LOOPS has this group.
- **So nothing in hand asks "another one, at this health, with this many about?" before a fight begins.**

### 2. Badly hurt, nothing to eat (13)

- **Before:** at 11 health or less for 588 to 23,777 ticks in eleven of the thirteen, no food in the bag, food too low to heal. The time is reckoned from the health its lines give, so a short recovery between two lines would be missed.
- **Then:** the food errand has part of the time only. 303 Echo went from Y 69 down to Y 24 for iron with half a health point. 8675309 Kindred spent about a third of its last 12,000 ticks on its way to the portal, at 8.5 health.
- **The careful player** does nothing but food, and is behind a wall before dark or when a mob is near.
- **What should have caught it:** #914 takes it back to where it saw animals, but here none was seen within 256 blocks. "Hurt and out of food" is on main and was given in most of these, but other work took turns with it. 404 Kindred 157045 did look for food all along, for 13,581 ticks, and died of being out at nightfall.

### 3. Out at night (12): should have acted, and didn't

Seven of the twelve had no sword in hand at the end.

**Corrected 2026-12-26.** This page first said that one or two steps down counts as sheltered. That was read from the goals alone, and it was wrong: the code asks for a roof and about three blocks of depth. The ground kept with the replays shows what happened instead.

1. **A tree counts as cover.** The plan digs in only while the player is not "underground", and that test leaves out leaves over its head but not logs. Under a trunk or a branch, in the open, it is below ground: no dig, and nothing shut.
   - **On today's main this one is mostly mended.** F-25c6k13 (22 December) digs in a player that waits below ground with ways open, and so also under a tree: shut in by about tick 310 in one look. e40c14's build is older than that. What main still does is take turns between dig and errand when the next step is not logs: 91 turns in one night in the same look (F-25c6k36).
   - 707 Kindred 21627 waited about 7,200 ticks beside the tree it had been cutting. Its own line there says "a log over its head ... under a trunk".
   - 404 Echo 283485 was seven blocks up in a jungle tree. In the ground kept earlier in that life, one of its stands has a log far overhead and the next has none. It swapped the dig for its errand 108 times.
   - `underTrunk` (F-22c135d) knows the first case, but only the climb asks it. It looks eight blocks up, so it would miss the second.
2. **A treetop is no ground.** 24 of the 97 Overworld wakes in main-t72c's kept replays were on leaves or a log, 7 of the 28 at night. A dig there runs out of blocks. 8675309 Echo 20149 stood on birch leaves six up for 6,700 ticks; 404 Kindred 157911 woke on oak leaves.
3. **The walk under way is not stopped for the dig.** The plan says "Dig in for the night" and the body goes on to where it was going: 20261030 Echo 113664 walked about 100 blocks so, in three goes, at 8 to 11 health.
4. **Not explained:** 505 Sol 14577 woke on plain grass over dirt and got no dig either. The log does not say why.

**How common, over all 60 player games:** of 258 nights with a dig-in begun, 66 had six or more swaps between the dig and another errand, and 51 had a walk of over 8 blocks under the dig's plan; 104 had one or the other.

At least 21 of the 66 swapping nights had the player under a trunk. That is a floor, as the line is printed only when the climb asks. The rest are not explained here.

**It is not shown to kill:** 14 of those 104 nights ended in a death, against 15 of the other 154. Of 63 wakes at night, none of the 31 first said to be three or more down died that night, against 4 of the other 32. Either could be chance.

F-25c6k13 and F-22c197 work on the player once it is in its shelter. None of these faults is theirs, nor F-25c6k26's (snow over the ground).

### 4. The small ones

- **Back to work (3):** 202 Kindred 171783 went back to the same opened wall after each zombie, four times, until there were five. 303 Sol 136346 was hit through the rock by a warden and dug on.
- **Fell (4):** in two the fight had just ended as "the way to the target is unsafe", and the player went on at that same edge.

## Was the mob seen in time?

Mostly yes. In 23 of the 37 whose log gives a first fight, no mob was within eight blocks when that fight began.

## What this can't tell

- Ticks between two known ones are reckoned by lines, so short times are rough.
- e40c14 does not log what a player sees, so "how many about" there is only those within eight.
- A careful player's choice is not shown to have saved anyone. Nothing was replayed.

The scripts are in [scripts](scripts/), as they were used. They want a folder with STRONGHOLD's two lists and the consoles as `t/SEED.txt` and `e/SEED.txt`.
