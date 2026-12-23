# F-27a — ten of e40c14's Nether deaths as corpus scenes

Date: 2026-12-23
Agent / branch: Claude (RUNNER 2), claude/e40c14-nether-scenes-1223, at the lead's word
Build: main `22138cf8` (train 63) with the scene files and no change to play

**These are STAGED scenes.** None is earned progress.

## The scenes, and how they play on main

Ten games each, alone, on one machine (110 games, with the one left out below). **"By" is each replay's own cause, from its log.** The result file
printed only the cause the scene was recorded with ("died again, as it did (…)"); from this change on it gives the replay's own before it. The gate was never wrong by this:
`death_count.py` reads the log.

**Of the 64 deaths, magma blocks have 19 and magma cubes 22,** with 6 falls and 1 lava death more in getting away from a cube. Skeletons have 9.

**These counts are of players that had forgotten the lava they knew** ([F-27a14](F-27a14.md)): until that mend a replayed player lost every block it knew on its first tick. Eight of the ten scenes have known blocks, and all
eight have known lava, 1 to 130 blocks of it; 404-echo-133904 and 707-echo-257523 have none. **So the 64 of 100 and the causes are not to be quoted** as what a player does there. The hundred games are to be played again with the mend.

| Scene (`e40c14-7e487ea-…`) | What it is | Died | By | Can show |
| --- | --- | --- | --- | --- |
| 101-kindred-268172 | falls down the shaft it died in | 10 | magma, at the recorded cells: it lives through the fall and burns on the magma at the foot | a fix |
| 101-kindred-218482 | **stands at the edge of a magma block at -173, 70, -104,** about 8 blocks from the shaft it died in, every task stopped for the hazard until it burns (F-25c6n15, NETHER LAVA's reading) | 7 | magma, all 7 | harm and a fix |
| 8675309-kindred-118624 | falls down one of two holes near the one it died in | 3 | lava, all 3 | harm and a fix |
| 606-echo-52626 | **by the shafts, nobody falls on main** | 0 | | harm only |
| 606-sol-154437 | among magma cubes | 9 | magma cube 8, a fall by one 1 | a fix, **in the survival layer only:** in 8 of 10 it is killed before its plan is asked for |
| 606-kindred-176897 | among magma cubes; recorded as an enderman's | 9 | magma cube 4, a fall by one 2, magma 2, **enderman 1** | a fix, for cubes and not for endermen |
| 606-kindred-84922 | among magma cubes | 8 | magma cube 7, a fall 1 | a fix |
| 606-echo-101032 | among magma cubes, no armour | 7 | magma cube 3, a fall by one 3, lava getting away from one 1 | harm and a fix |
| 707-echo-257523 | a skeleton on the walk home, 1.3 health | 6 | skeleton | harm and a fix |
| 404-echo-133904 | a skeleton, just in from its portal | 5 | skeleton 3, burned 2 | harm and a fix |

**These are replays that die on main, so the rule that a new CI case passes 40 of 40 (from train 65) is not for them** (the lead): the gate judges them by its comparison, as it does the others.

Ten games is a loose rate: 3 of 10 is anywhere from about 1 to 6 in ten.

**The nine other than 154437 play in "End:"** nearly throughout; their portals came with the recording (F-27a13).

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
turns to go first. Magma cubes had a hand in 29 of the 64 deaths above, played without that mend, so the pair shows whether #812 does what it was built for. **Both sides with F-27a14's mend** (the lead).

- **The headline:** all ten pooled, deaths of 100 with #812 against deaths of 100 without, with Fisher's exact p, one-sided for fewer.
- **Beside it:** the deaths a cube had a hand in, by the replays' own causes. Each scene's two counts and its own p. **No claim from one scene unless its p is 0.01 or less.**
- **The counts above (64 of 100 on `22138cf8`) are not a side of it.** They show what the scenes do on an older main.
- **268172 should stay at 10 on both** unless F-25c6n12, which stops it, or F-25c6n15 is on one of them. If it does not, what moved it is found out.
- It is a first look, on ten places chosen for their deaths. It is not a rate of anything in a whole game.

**An earlier plan had one side,** the first main with train 65 against the 64 above. Train 65 (#923) was closed before it merged, over #812's own case. 19 of 100 games had been played on its
head, `8ce48308`. **They do not count, and nobody has read them.**
