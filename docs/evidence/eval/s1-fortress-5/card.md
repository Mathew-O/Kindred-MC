# Stage batch card: s1-fortress-5 (F-25c6n19, then F-25c6i18 on top of it)

**Played and judged, 2026-12-27: neither step passed.** Step 1, F-25c6n19: 44 killed by a blaze against 49. Step 2, with F-25c6i18: 40 against 43. Both at the end of this page.

Written 2026-12-26, before any run, by Claude (RUNNER 2) at the lead's word; what was set later says when. **STAGED: a read, not the ladder.**

**The question, in three steps, each on the one before** (the lead, 2026-12-26): do fewer players die to blazes with F-25c6n19 (braced against a blaze's shot) than on main; and fewer again with F-25c6i18 (a fight across an edge is ended and the
blaze left alone) on top of it? **Step 1 is judged against main, step 2 against step 1** (changed for step 2 on 2026-12-26, before it played: against main, see the end).

| | |
| --- | --- |
| Worlds | 848677377, 101, 1530142077, 31102026, as in [s1-fortress-4](../s1-fortress-4/card.md): kept by run 51194412216, on the runners until 2027-01-22. Picked because a blaze was met there, so nothing here is a rate for whole crossings |
| Runs | **72 a side, 18 a world** (the lead, 2026-12-26). 9,600 ticks; `goal=dragon; cap=24`, no key; `--other-build` |
| **Main, played first** | `241d95675cef468193b2d6c8c9ee63ec495e20e9` (train 73c, #1017: #925's stair in it) |
| **Step 1: F-25c6n19** | `28c16fa8f0e64a4969e77859db82d41541b34f64`: that main and its own lines, nothing else, checked by diff (10 files, its tests and pages with them). Its gate, run 51964152164, passed (the lead) |
| **Step 2: F-25c6i18, both its parts (A and B)** | step 1 and its own lines, nothing else: ? (MODES builds it on `28c16fa8f`) |
| **All three stand on main `241d95675`** | main; main with F-25c6n19; that with F-25c6i18 A and B. What lands on main later, F-25c6l2a's fix among it, is in none of them (the lead, 2026-12-26) |
| Checked first | by diff, that each step is the one before and its own row's lines. **And the replays of 31102026 and 848677377 on the new main:** if players still fall off the stair there, this batch waits |
| Played on | GitHub's runners. Main first; its blaze deaths are written down before step 1 plays, and step 1's before step 2 |
| Stop rule | none on results. A run cut by its runner is run again whole |

## Who counts as killed by a blaze: the rule

`blazes.py` here, alike for all three steps, written before any run (the lead's rule). A player's first death in the run counts if one of these holds:

- **Named:** the death line names a blaze.
- **Fire:** fire with no foe named, and the last "hurt fast" line names a small fireball.
- **Thrown:** lava, whatever the death line says, **within 100 ticks of the last sign of a small fireball's hit, and no task of its own done in between.** The sign is a "hurt fast" line that names it, or a hazard line with 80 to 100 fire ticks. Or one
  "hurt fast" line names both the fireball and the lava.

**Tried on s1-fortress-4's 72 consoles:** it finds 13 throws, 6 without F-25c4fh and 7 with it, the numbers NETHER LAVA read by hand, and names none of the other 28 lava deaths. All 13 have a blaze in their death line anyway, so the thrown rule adds none to the 72 runs' counts.
The last sentence of the rule was added after the first try, which missed one (1530142077-r3, base).

**What it can miss:** a shot stopped by a shield does no harm and is not said in the console. A player thrown so, with no other wound, is not found.

## What it can show, worked out beforehand

`power.py` draws runs from the 72 of s1-fortress-4 with their worlds, lays the change on them, and asks how often the first mark is reached:

| If the change... | Side | The player who saw the fortress | Every player's first life |
| --- | --- | --- | --- |
| Blaze deaths in the 72 runs (of them thrown) | | 28 (5) | 41 (13) |
| stops every throw into lava, and nothing else | 36 | 11% | 35% |
| | **72** | **20%** | **63%** |
| | 108 | 27% | 80% |
| takes a third of blaze deaths away | **72** | **50%** | **68%** |
| takes half away | **72** | **86%** | **95%** |
| does nothing | 72 | 4% | 4% |

- **With the mark on the player who saw the fortress, F-25c6n19 would most likely miss it even if it worked perfectly.** Eight of the 13 throws were Kindred's in 1530142077, where Sol saw the fortress.
- **So marks 1 and 2 count every player's first life,** 0 to 3 a run, on all three steps (the lead, 2026-12-26, before any run).
- **The run is the unit, not the player:** deaths are summed by run and whole runs are shuffled within a world, exact. The figures above were worked out so. Three players in one run meet the same blaze, and theirs are not three separate draws.
- The rates come from runs in which 31102026 was lost to the stair. If its players meet blazes again, all of these are somewhat higher.

## Judged, for each step against the one before

**All three must hold,** as in s1-fortress-4, whose `read.py` reads the guard:

1. **Players killed by a blaze in their first life,** by the rule above, summed by run: fewer than the step before, **p of 0.05 or less,** exact, one-sided, whole runs shuffled within worlds (`judge.py`).
2. **No more of these deaths than the step before in at least three of the four worlds.**
3. **The guard:** runs with at least one blaze killed by a blow of the player who saw the fortress, **not worse than the step before at p < 0.10.** For step 2 this is the mark to watch: leaving a blaze alone must not end in fewer killed.

**If a step misses the first mark but holds the others,** the page says what fall the count would have shown and what it cannot rule out. It is not played again on the same terms.

## Beside it, deciding nothing

- **For step 1, what it is for:** players thrown into lava by a shot, by the same script, on all three steps.
- **For step 2, what it is for:** health lost in blaze fights at an edge, from the records; and fights begun again on the spot.
- Rods; blazes killed; what killed the rest; ticks to the death.
- **Lava deaths before any blaze is met,** by world: should be near none now.
- How long the crossing takes at each step: step 1 stops to brace and step 2 walks round.

## Its limits

- **The worlds and both changes come from the same 72 runs.** New runs of them are fresh fights and not fresh ground: a pass here still wants whole games.
- Step 2 is played only on top of step 1, so what F-25c6i18 does by itself is not shown. Neither is played with F-25c6i3k (the shield).
- **If step 1 misses, the lead says what step 2 stands on.**
- 1530142077 is one perch with no way off, and gave 14 of the last 28 blaze deaths.

# Main's reading, 2026-12-26, written before step 1 plays

Run 51965376966, main `241d95675`: 72 runs, all whole. By `blazes.py` and s1-fortress-4's `read.py`.

| | 848677377 | 101 | 1530142077 | 31102026 | All |
| --- | --- | --- | --- | --- | --- |
| **Players killed by a blaze, first life (marks 1 and 2)** | 9 | 7 | 24 | 9 | **49** |
| of them the player who saw the fortress | 9 | 7 | 10 | 9 | 35 |
| thrown into lava by a shot, named or not | 0 | 0 | 8 | 2 | 10 |
| **Runs with a blaze killed (the guard)** | 14 | 11 | 2 | 3 | **30 of 72** |

- **No death by the old stair fault** (F-25c6l2, a jump stopped at 0.20), as in the 18 replays.
- **31102026 meets its blaze now:** 9 of 18 are killed by one, against 1 of 18 before #925.
- 49 in 72 runs is 0.68 a run, against 0.57 in the runs the power table was drawn from, so the table is a little low.
- **One rule's edge, told and not changed:** 1530142077-r3's Kindred died "in lava to escape Ghast", 122 ticks after a sign of fire. Past 100 ticks, so not counted.
- Rods 14, blazes killed 67. Of the players who saw the fortress 20 of 72 lived.

**A new way into the lava, in 3 of 31102026's 18 runs** (r8, r9 and r17, ticks 1474, 2069 and 2069): climbing onto the fortress by its own stair, the player is in the middle of a jump when a blaze comes into sight. The stair is cancelled in the air for the fight, the block it was
to land on is never set, and it falls into the lava, unhurt until then. That is **F-25c6l2a**, which rests as "not reproduced"; these are not blaze deaths by the rule and count for no mark. They will take some of this world's runs on every step.

# Step 1, F-25c6n19, judged 2026-12-26

Run 51975127362, `28c16fa8f`: 72 runs, all whole. By the same scripts, unchanged since main's reading.

**Not passed: the first mark is missed. 44 players killed by a blaze against 49, p 0.27.**

| | 848677377 | 101 | 1530142077 | 31102026 | All | Mark |
| --- | --- | --- | --- | --- | --- | --- |
| 1. Players killed by a blaze, main | 9 | 7 | 24 | 9 | 49 | |
| with F-25c6n19 | 10 | 3 | 23 | 8 | **44** | p 0.05 or less: **p 0.27, missed** |
| 2. No more than main | no | yes | yes | yes | 3 of 4 | held |
| 3. Runs with a blaze killed, main | 14 | 11 | 2 | 3 | 30 | |
| with F-25c6n19 | 16 | 12 | 0 | 8 | **36** | not worse: p 0.93, held |

The first mark with one world left out: 0.19 without 848677377, 0.50 without 101, 0.28 without 1530142077, 0.30 without 31102026.

## What it did

- **It does what it was built for: 2 players thrown into lava by a shot, against 10** (p 0.026, not a mark; it was named beforehand as what step 1 is for). In 1530142077 2 against 8, in 31102026 0 against 2.
- **But the blaze kills them all the same.** Blaze deaths other than throws: 42 against 39. In 1530142077 "burned to a crisp while fighting Blaze" went from 4 to 11 while "in lava to escape Blaze" went from 9 to 2.
- **45 of the 55 deaths of players that had braced came within a minute of the last time they did,** 26 of them by a blaze's fire or blow. It holds its place, and is then shot or fought where it stands. That is an order in time and not a cause shown.
- Rods 23 against 14, blazes killed 98 against 67: more, and not judged.
- First deaths of any kind: 74 against 73.

## What this can and cannot say

- **A change that only stopped every throw would have reached this mark 63 times in 100,** by the table above. That took it that a player not thrown lives. Here most of those saved were killed by the blaze another way, so the gain in blaze deaths is 5 and not 8.
- **A small gain is not ruled out,** nor is none.
- **Not from the change:** three of 31102026's players fell as their own bridge was stopped (F-25c6n23; dead at ticks 394, 456 and 679); nobody died so in main's 72. No brace was near any of the three. The way up is given up by its own clock (F-25c6n8) in the same moment, each time.

# Step 2, set 2026-12-26: after step 1's result, before any run of step 2 (the lead)

- **F-25c6n19 does not go in by itself.** It missed the mark set beforehand.
- **Step 2 is F-25c6n19 with F-25c6i18, both its parts (A and B), judged against main,** and not against step 1 as the top of this card says. The same three marks, 72 runs, on `241d95675` like the rest; main's 72 are the ones above.
- **Why:** leaving a blaze alone may be just what a player that stays on its feet lacks, and then the two are one change. By itself step 1 kept players out of the lava and the blaze killed them where they stood.
- **If it holds, both land together. If it misses, neither does.**
- Step 2 beside step 1 is printed and not judged.
- **It is the last step on these worlds:** 144 runs of main and F-25c6n19 have been read there. Whatever comes after gets fresh ones.

# Step 2's base changed, 2026-12-27, before either side plays (the lead)

**Both sides are played new: 72 runs on main `24691c45c72eab6717e1bea69f1ec063740d5590` (train 79), then 72 on `744b48e31f38fbeab8188c3f482838ee128ac03f`.** Main's 72 on `241d95675` are no side of this any more.

- **Why:** MODES' head stands on train 79, not on train 73. Six trains lie between, and some act in just these worlds: F-25c6i20 (a flame between player and blaze), F-25c6l2a (the stair in 31102026), F-25c6n23 (the bridge). Against the old 72 a fall would be theirs as much as F-25c6i18's.
- **Checked by diff:** over that main the head has F-25c6n19 and F-25c6i18 A and B, and no other change of play. Its gate, run 52044168542, passed (MODES).
- **Unchanged:** the three marks, the four worlds, 18 runs a world, 9,600 ticks, the scenario and the scripts. Main plays first, and its count is written here before the step's runs begin.
- **Told beside the marks, both sides, not judged** (MODES; defined before either side was read, [away.py](away.py)): each player's first life, ticks from the first blaze seen until it is 16 or more blocks, level, from that spot, and until its first blaze rod. The first says that it got away, not which way: no line that both sides print says that an edge was crossed.
- **It stays the last step on these worlds.**

# Main's second reading, 2026-12-27, written before step 2 plays

Run 52067828780, main `24691c45c`: 72 runs, all whole. By the same scripts, unchanged. **This is the base step 2 is judged against.**

| | 848677377 | 101 | 1530142077 | 31102026 | All |
| --- | --- | --- | --- | --- | --- |
| **Players killed by a blaze, first life (marks 1 and 2)** | 7 | 2 | 26 | 8 | **43** |
| of them the player who saw the fortress | 7 | 2 | 11 | 8 | 28 |
| thrown into lava by a shot, named or not | 0 | 0 | 14 | 6 | 20 |
| **Runs with a blaze killed (the guard)** | 17 | 7 | 1 | 3 | **28 of 72** |

- Beside the first reading, on `241d95675`: 49 killed and 30 of 72 with a blaze killed. The two are not judged against each other.
- Rods 27, blazes killed 110. Of the players who saw the fortress 21 of 72 lived.
- **101 has 2 deaths left to save.** Mark 2 wants no more than the base in three of the four worlds, so there it leaves little room.
- Told (`away.py`), 81 players that saw a blaze: 55 got 16 blocks away from the spot, at a middle of 353 ticks (half between 138 and 956), and 26 died first. First rod: 18 players, at a middle of 1,702; 55 died first and 8 had none at the end.

# Step 2, F-25c6n19 with F-25c6i18 A and B, judged 2026-12-27

Run 52078313309, `744b48e31`: 72 runs, all whole, against main's 72 on `24691c45c`. By the same scripts.

**Not passed: the first two marks are missed. 40 players killed by a blaze against 43, p 0.38.** By the rule set beforehand neither change lands.

| | 848677377 | 101 | 1530142077 | 31102026 | All | Mark |
| --- | --- | --- | --- | --- | --- | --- |
| 1. Players killed by a blaze, main | 7 | 2 | 26 | 8 | 43 | |
| with both | 8 | 3 | 23 | 6 | **40** | p 0.05 or less: **p 0.38, missed** |
| 2. No more than main | no | no | yes | yes | 2 of 4 | at least 3: **missed** |
| 3. Runs with a blaze killed, main | 17 | 7 | 1 | 3 | 28 | |
| with both | 16 | 9 | 1 | 2 | **28** | not worse at 0.10: p 0.59, held |

The first mark with one world left out: 0.30 without 848677377, 0.32 without 101, 0.58 without 1530142077, 0.50 without 31102026.

**The guard was counted a second way.** In 28 of this side's runs the fight records and the console's start lines differ in number, by up to 16; on main in 4, by one. The guard pairs the two. From the console alone, a fight with a blaze that ended "COMPLETED": 29 runs against 28, p 0.68. It holds either way.

## What it did

- **Again it keeps players out of the lava, and the blaze kills them where they stand.** Thrown by a shot: 3 against 20. Killed by a blaze and not thrown: 37 against 23. Step 1 had 2 against 10, and 42 against 39.
- **Leaving a blaze alone was no end of it: 20 of the 40 died to a blaze within 1,200 ticks of the last time they had left one alone** or given up a fight with one. That is an order in time and not a cause shown.
- First deaths of any kind: 72 against 73. Rods 29 against 27, blazes killed 95 against 110.
- Of the players who saw the fortress 23 lived, against 21.

**Told, not judged** (`away.py`, first lives; middle ticks from the first blaze seen):

| | Main | With both |
| --- | --- | --- |
| Players that saw a blaze | 81 | 86 |
| 16 blocks away from the spot | 55, at 353 | 64, at 476 |
| died before that | 26 | 20 |
| First rod | 18, at 1,702 | 17, at 1,214 |

## What this can and cannot say

- **A small gain is not ruled out,** nor is none. By the table at the top a change that took a third of the blaze deaths away would have reached the first mark 68 times in 100, one that took half away 95.
- **It was the last step on these worlds.** Whatever comes after gets fresh ones.
