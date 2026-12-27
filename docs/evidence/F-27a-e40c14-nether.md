# F-27a — ten of e40c14's Nether deaths as corpus scenes

Date: 2026-12-23
Agent / branch: Claude (RUNNER 2), claude/e40c14-nether-scenes-1223, at the lead's word
Build: main `22138cf8` (train 63) with the scene files and no change to play; the counts below are main `4dfc95039`'s (train 70 and F-27a14)

**These are STAGED scenes.** None is earned progress.

## The scenes, and how they play on main

Ten games each, alone, on one machine, 2026-12-23, main `4dfc95039`'s code, with [F-27a14](F-27a14.md): the players keep the lava they knew. **"By" is each replay's own cause, from its log.** The result file's message
gives the replay's own cause and then the one the scene was recorded with.

**60 of 100 die.** Magma blocks have 22 and magma cubes 18; skeletons 8, one of them by fire in the fight; an enderman 6; lava 4; falls 2. **A cube is named in 20:** its 18, a fall in getting away from one, and a walk onto magma because of one.

| Scene (`e40c14-7e487ea-…`) | What it is | Died | By | Can show |
| --- | --- | --- | --- | --- |
| 101-kindred-268172 | falls down the shaft it died in | 10 | magma, at the foot: it lives through the fall and burns there | a fix |
| 101-kindred-218482 | **stands at the edge of a magma block at -173, 70, -104,** about 8 blocks from the shaft it died in, every task stopped for the hazard until it burns (F-25c6n15, NETHER LAVA's reading) | 7 | magma, all 7 | harm and a fix |
| 8675309-kindred-118624 | falls down one of two holes near the one it died in | 2 | lava, both | harm, and little of a fix |
| 606-echo-52626 | **by the shafts, nobody falls on main** | 0 | | harm only |
| 606-sol-154437 | among magma cubes | 8 | magma cube 7, lava 1 | a fix, **half of it in the survival layer only:** in 5 of 10 it never comes to its plan |
| 606-kindred-176897 | among magma cubes; recorded as an enderman's | 10 | **enderman 6,** magma 3 (one because of a cube), magma cube 1 | a fix, for endermen more than for cubes |
| 606-kindred-84922 | among magma cubes | 8 | magma cube 5, magma 2, lava 1 | a fix |
| 606-echo-101032 | among magma cubes, no armour | 6 | magma cube 5, a fall in getting away from one 1 | harm and a fix |
| 707-echo-257523 | a skeleton on the walk home, 1.3 health | 7 | skeleton 6, a fall 1 | harm and a fix |
| 404-echo-133904 | a skeleton, just in from its portal | 2 | skeleton 1, fire in fighting one 1 | harm, and little of a fix |

**The first hundred, without F-27a14, are not to be quoted.** They were played on `22138cf8`, where a replayed player forgot every block it knew on its first tick, and eight of these ten knew lava, 1 to 130 blocks of it
(404-echo-133904 and 707-echo-257523 knew none). They gave 64 deaths, 30 of them naming a cube; this page said 29, one walk onto magma left out. **The two hundreds do not show what the mend does:** six trains of changes to main
lie between them as well. No scene's deaths differ by more than 3 of 10. The largest change in a cause is 176897's enderman, 1 to 6 (p 0.06).

**These are replays that die on main, so the rule that a new CI case passes 40 of 40 (from train 65) is not for them** (the lead): the gate judges them by its comparison, as it does the others.

Ten games is a loose rate: 3 of 10 is anywhere from about 1 to 6 in ten.

**The nine other than 154437 play in "End:"** nearly throughout, but for 5 of their 90 games, in which the player never came to its plan; their portals came with the recording (F-27a13).

### The four by the shafts are cut from the kept worlds, with no mobs

A death's recording starts where the player died, at the foot, already in the lava, and its box reaches 8 blocks up. The falls were 7 to 12 deep, so the recording cannot show one.
For these four the ground is cut from the seed's kept world (as it stood at the end of the run), in a box of the same size with the player's last footing 12 above its floor. The player is
made from the recording: its health, food, bag, portals and the lava it knew, moved with it. What it had found blocked or set aside in the fall was left out.

**Only 268172 repeats its recorded death.** 218482 burns on magma near by, where it was recorded going into lava; 118624 falls into other holes; 52626 walks on.

### Left out

- 404 Kindred 72777: dies 10 of 10, but starts at 2.9 health and is all but dead.
- Falls in a fight (404 Sol, 303 Kindred, 505 Kindred): the kept world has not the mobs. 202 Sol left no recording. 303 Echo bridged into lava, and in the kept world its bridge is there already.

## No older batch changes: waves

`CorpusGameTests` sorted all scenes by weather and time of day, so new ones went in among the old: nine of these would have given **181 of 488 scenes other batch-mates.** A scene may now
say the wave it came in (`corpus.wave`, 0 for none said), and a later wave is numbered after an earlier one, in batches of its own. With the ten in wave 1, by `batches.py`:

- **0 of the 488 change batch,** and three batches are added, 77 for 74. `test_batches.py` holds every later wave to that. With no wave given, the order is what it was.
- **Every later set of scenes names its wave,** one more than the last. e40c12's 16 went in before there were waves, so they did move others.

## A whole run

One run of all 498 on this branch (`22138cf8` with these scenes), beside two runs of the 488 from the gate on `f060c05c` (run 51255227068, its branch side), read from their logs:

| | This run | The gate's two |
| --- | --- | --- |
| Older scenes in another batch | **0 of 485** the logs name | |
| The older batches' order | **the same** | the same |
| Older scenes at another place in their batch's rows | **178 of 485,** in 26 batches | 0 between the two |
| Nearest other scene's box from a start: least, median | 89.6, 116.4 | 89.6, 116.4 |
| Failed of the 488 | 124 | 134, 128 |
| Failed of the ten | 6 | |

- **Time added: 62 seconds** of 33 minutes 15.
- **The new batches are not played last.** The server has an order of its own, and they came 38th, 41st and 44th of 77. One row of places runs on from batch to batch, so the older scenes after
  them stand one or two places further along. That does no harm that can be seen: a run's first place is anywhere in the world, so no scene ever had a fixed one, and no scene comes nearer to
  another. **But a scene's place in its row is not kept by a wave, and `layout.py`, which lays batches in number order, said it was.** LOOPS asked for the look at a real run.

## Their first use, set down before it is played (the lead, 2026-12-23)

**Two sides, played at once, for #812 (F-25c6w1, magma cubes):** the last main without it and the first main with it. The same ten, ten games each, alone, on the same machine, the sides taking
turns to go first. A magma cube is named in 20 of the 60 deaths above, so the pair shows whether #812 does what it was built for. **Both sides with F-27a14's mend** (the lead).

- **The headline:** all ten pooled, deaths of 100 with #812 against deaths of 100 without, with Fisher's exact p, one-sided for fewer.
- **Beside it:** the deaths a cube had a hand in, by the replays' own causes. Each scene's two counts and its own p. **No claim from one scene unless its p is 0.01 or less.**
- **The counts above are not a side of it,** though they have the mend: they were not played in turns with the other side.
- **268172 should stay at 10 on both** unless F-25c6n12, which stops it, or F-25c6n15 is on one of them. If it does not, what moved it is found out.
- It is a first look, on ten places chosen for their deaths. It is not a rate of anything in a whole game.

### The sides changed, 2026-12-26, before the first play (the lead)

**Main `241d95675cef468193b2d6c8c9ee63ec495e20e9` (train 73c) as it is, against the same main with #812's merge alone taken out:** `ce302881852248947ddc25eb17766d5c6cbe90e8` on `claude/f25c6w1-out-pair-1226`, which is never merged. This takes the place of
"the last main without it and the first main with it" above.

- **Why:** those two now differ by all of train 73c, #925 and #997 (F-25c6n12) among them, so a difference between them would not be #812's.
- **The taking out:** the revert of #812's merge, with no conflict. In the player's code it is the 23 lines #812 added to `PortalRunCampaign` (25 with the blank ones) and nothing else; the rest is its test class and pages. It compiles.
- **268172 should come out the same on both sides.** #997, which stops it, is on both, so the line above about ten deaths on both no longer holds.
- **Unchanged:** the same ten scenes, ten games a side, alone, on one machine, the sides in turns; the headline and its p; no claim from one scene unless its p is 0.01 or less.

### Played, 2026-12-26: no difference to be seen

200 plays, a hundred a side, alone, on one machine, the sides in turns, from 16:26 to 18:16 UTC. All were made; none was left out.

**The headline: 32 of 100 die with #812, 33 of 100 without. p 0.50.**

| Scene | With #812 | Without | p, two-sided | Plays in which its rule spoke |
| --- | --- | --- | --- | --- |
| 101-kindred-268172 | 0 | 0 | | 0 |
| 101-kindred-218482 | 0 | 0 | | 0 |
| 8675309-kindred-118624 | 0 | 0 | | 0 |
| 606-echo-52626 | 0 | 0 | | 0 |
| 404-echo-133904 | 4 | 3 | 1.00 | 0 |
| 707-echo-257523 | 8 | 8 | 1.00 | 0 |
| 606-echo-101032 | 4 | 3 | 1.00 | 10 |
| 606-kindred-176897 | 4 | 7 | 0.37 | 8 |
| 606-kindred-84922 | 7 | 5 | 0.65 | 10 |
| 606-sol-154437 | 5 | 7 | 0.65 | 10 |

- **A cube is named in 15 deaths with it and 16 without** (p 0.50). One more with it, 84922's "discovered the floor was lava", came four seconds after a fight with a cube.
- **The rule does act:** in the four scenes among cubes it spoke in 38 of 40 plays, 587 times, and fights begun with a cube fell from 251 to 183. The players there die about as often all the same, 20 of 40 against 22: the cubes come to them.
- **268172 came out the same on both sides,** nobody dead, as was set down.
- **What it cannot say:** that #812 does nothing. A hundred a side would show 33 falling to about 21, not less. And only four of the ten scenes can show this rule at all.
- **Both sides die about half as often as the 60 above.** Those were played on train 70 with F-27a14, so trains 71 to 73c lie between; the pair does not say which of them did it. The three by the shafts that died before (19 of 30) have nobody dead on either side.

**An earlier plan had one side,** the first main with train 65 against the first hundred. Train 65 (#923) was closed before it merged, over #812's own case. 19 of 100 games had been played on its
head, `8ce48308`. **They do not count, and nobody has read them.**
