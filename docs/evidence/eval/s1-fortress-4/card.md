# Stage batch card: s1-fortress-4 (F-25c4fh, with F-25c4fi's read)

**Both commits filled in on 2026-12-26, before any run.** Written 2026-12-23 by Claude (RUNNER 2) with Claude (NETHER LAVA), who has read it, at the lead's word. **STAGED: a read, not the ladder.**

**The questions**
1. **F-25c4fh, judged:** a player breaks off a blaze fight by the health it has now, with the burning still to come not counted. With that mended, do fewer die to blazes?
2. **F-25c4fi, read from the base alone:** of 23 blaze fights begun healthy that brought none down, the player landed no blow in 19. Where was the blaze?

| | |
| --- | --- |
| Worlds | 848677377, 101, 1530142077, 31102026. **Picked from [the last batch](../s1-fortress-3/card.md) because a blaze was met there** in 3 of 4 runs each; in the other five worlds in 1 of 4 or none. So nothing here is a rate for whole crossings |
| Runs | nine a world a side, 36 a side; 9,600 ticks; `goal=dragon; cap=24`, no key; `--other-build` |
| **Without (the base), played first** | main `69a580f09599d4ec504ffec2e2f7c918e8344740` (train 71): F-27a16's harness (#941), **F-25c4fj** (#943, NETHER LAVA, log only: where the blaze is, the player's fire, and a `killed` event), F-25c6i3f4, and F-25c6n11a |
| **With** | `ebacd5b3d72cc8c4861056c4a322817c421fe0d7`, #996's head: that main and F-25c4fh's own lines, nothing else (checked by diff by NETHER LAVA, and again here). Its paired gate, run 51882539464, passed, but **none of its plays came to the blaze rule, so this batch is the only judge of it** |
| Played on | GitHub's runners, both sides, after trains and gates; in halves if it would hold them up. Not compared with s1-fortress-3, which ran in a session's container |
| Kept | `encounters.tar.gz` of every run |
| Stop rule | none on results. A run cut by its runner is run again whole. The base is read for F-25c4fi as soon as it is in; **its blaze deaths are written down then, before the other side plays** |

## Judged

**All three must hold.** The two tests compare within each world: the sides are shuffled inside a world, never across all 36 (`strat.py` here, exact, one-sided).

1. **Runs in which the player who saw the fortress is killed by a blaze** (its fire, and lava "to escape Blaze", with it): fewer with the change, **p of 0.05 or less.** At the last batch's rate main has about 25, and
   the change then needs about 17 or 18, by how they fall among the worlds.
2. **Not from one world alone: no more blaze deaths than main in at least three of the four worlds.**
3. **The guard, so that running away cannot win it:** runs with at least one blaze killed by that player, **not worse than main at p < 0.10.** **"Killed" means the record shows this player's blow took the blaze's last
   health,** by F-25c4fj's `killed` event: a run counts if any fight against a blaze has one. A blaze killed by a blow outside a fight is missed. Without it the records cannot say so: a fight that is won ends "The target was defeated or is gone", which holds as well for a blaze that despawned or burned out of sight, and its health there is the player's
   belief. The console's "fight ends COMPLETED" is that same line. So the fights counted as won in
   the last batch are at most that many.

**Told to the lead whatever these say:** no rod at all with the change, and three or more without.

**Reported with them:** the counts by world, and the first test once more with each world left out. Nine runs of one world hang together, and 1530142077 is one perch with no way off.

## Beside it, deciding nothing

- **Rods:** reported. Two or so are expected a side, and a killed blaze drops one only some of the time.
- **"fight ends COMPLETED" beside "killed",** fight by fight, to learn how far the console can be trusted.
- **Blazes killed,** in all and a fight. NETHER LAVA expects the change to cost a rod or two: one of the last four came from a fight begun at 6.2 health. More rods is not its claim.
- **A fight, from its record:** health and fire in the first frame, and in the last before it broke off; each blow taken, with the health before and after; blows landed, and the tick of the first; how it ended.
- **Where a record has them** (NETHER LAVA, from a trial record): `killed target=<id>` in the fight's last frame, beside its `hit-landed`; `dx`, `dy`, `dz` in the foe's entry in `seen`, null while it is not
  visible; `fireTicks` last in `self`.
- **For F-25c4fi, over the frames in which the blaze is seen:** its height over the player and its distance across; the share of frames with it more than 4 up, and of the rest more than 3 across; which decision filled the
  time ("close in", "back from the edge", "close in out of sight").
- Fights with no blow landed, counted apart. Ticks alive, by the death line's own tick. What killed the rest.
- **A record holds a fight's last 1,200 ticks:** a longer one has lost its first frames (its header counts them), and its health at the start is then taken from the console.
- **The records are the newest 50 fights a player,** which is all the game keeps; a run of 9,600 ticks should stay under it, and the page says if one did not.

## Its limits

- **The four worlds were chosen for what happened in them,** and the rate the marks rest on comes from those same runs. New runs of them are fresh fights and not fresh ground.
- Two worlds nobody has read would be better evidence. None is kept: it would take a new first stage, runs that stop as a fortress is seen.

# The base's reading, 2026-12-26, written before the other side plays

Run 51914201795: 36 runs, all whole, none at the cap of 50 records. Read by `read.py` here, on the first life of the player who saw the fortress.

| | 848677377 | 101 | 1530142077 | 31102026 | All |
| --- | --- | --- | --- | --- | --- |
| Killed by a blaze | 4 | 2 | 8 | 1 | **15 of 36** |
| Runs with a blaze killed (the guard) | 6 | 5 | 0 | 0 | **11 of 36** |

- **One of the 15 has no blaze in its death line.** 1530142077-r1 "went up in flames"; its last wound was a small fireball, 5.0, and only a blaze throws those. `read.py` counts such a death as a blaze's on both sides, and this was
  settled before the other side played.
- **Fewer than the 25 expected.** So the first mark now takes about 8 or 9 with the change, by how they fall (4, 1, 2, 0: p 0.025; 2, 1, 5, 0: p 0.038). The guard fails at about 6 runs or fewer (3, 3, 0, 0: p 0.094).
- 26 blazes killed and 5 rods, against 71 fights the console calls COMPLETED: the console's word is not a kill.
- The other deaths: lava with no foe named 11, wither skeletons 3 (one in lava), a fall 1. Six lived.

## Ten runs fell off a stair on their way up to the fortress

**31102026 in 8 of 9 runs and 848677377 in 2 of 9: the player falls into the lava sea before it has met a blaze,** at ticks 604 to 662 and 822 to 832. Each time a staircase jump went wrong, at the same step in each world:
31102026 at 68, 62, -135 going north, 848677377 at 120, 65, -93 going south.

- **The jump rose 0.20 and no more.** The trace has the feet at -1.00 against the step at the jump, -0.80 the tick after, then falling, and the player walks on over the edge. A player is 1.8 tall, so 0.20 is what is left under
  a block two above its feet: **it jumped with something right over its head.** That is worked out from the numbers; which block it was has not been looked up.
- Of the 28 unlanded steps in the 36 runs, 20 have this same 0.20.
- **This is F-25c6l2, which was open as not reproduced.** It now comes back 8 times in 9 from one kept world.
- It takes most of 31102026 out of this batch, and will on the other side too, whose build has the same stairs.

## F-25c4fi: where was the blaze?

**Across from it, not over it.** 91 fights had a blaze in sight. 38 were begun at 16 health or more and killed none, and in 27 of those the player landed no blow.

| Frames in which the blaze is seen | More than 4 up | Of the rest, more than 3 across | Median height | Median distance across |
| --- | --- | --- | --- | --- |
| All 91 fights | 11% | 81% | 1.5 | 4.6 |
| The 48 with no blow landed | 16% | **98%** | 2.0 | **12.0** |
| The 38 begun healthy with none killed | 12% | 87% | 2.3 | 8.7 |

- **The player hardly ever got within reach.** In the fights with no blow it was closing in for 50% of the time, backing from the edge for 28%, and closing in on a blaze out of its sight for 22%.
- The 38 ended "Lost sight of the target" 24 times, "The fight broke off" 12, "interrupted" 2.
- So height is not the main trouble. The ground between is: edges it will not cross, and a blaze that goes out of sight.

# The other side, and the judgement, 2026-12-26

Run 51920886669, #996's head: 36 runs, all whole. Read by the same `read.py`, unchanged since the base.

**Not passed. The first mark is missed: 13 of 36 killed by a blaze against 15, p 0.39.**

| | 848677377 | 101 | 1530142077 | 31102026 | All | Mark |
| --- | --- | --- | --- | --- | --- | --- |
| 1. Killed by a blaze, base | 4 | 2 | 8 | 1 | 15 | |
| Killed by a blaze, with | 4 | 3 | 6 | 0 | **13** | p 0.05 or less: **p 0.39, missed** |
| 2. No more than the base | yes | no | yes | yes | 3 of 4 | held |
| 3. A blaze killed, base | 6 | 5 | 0 | 0 | 11 | |
| A blaze killed, with | 8 | 2 | 0 | 0 | **10** | not worse at p below 0.10: p 0.50, held |

The first test with one world left out: without 848677377 p 0.36, without 101 0.25, without 1530142077 0.63, without 31102026 0.50. No one world decides it.

Rods 2 against 5; blazes killed 32 against 26. The rods are few enough for chance, and "no rod at all" did not happen.

## What the change did

- **It acted in 8 of the 36 runs, and in 6 of those the player was still killed by a blaze.** One was shot by a skeleton later and one lived.
- **It does break off earlier:** at 8.9 health at the median, against 5.2 for the base's "Badly hurt" break-offs. Most of those 33 come from one run, below.
- **Breaking off did not get the player away.** In five of the six the death came 2 to 11 seconds of the server's clock after the last break-off (101-r3 2, 848677377-r7 2, 848677377-r2 5, 101-r5 6, 848677377-r9 11), and in 101-r6 24.
- **It never acted in 1530142077,** so 6 there against 8 is chance and says nothing for the change.
- **101-r5 began and broke off a blaze fight 18 times over in about a second,** from 12.2 health down to 6.2, and was dead six seconds later. The start of a fight does not ask what the break-off asks. The base did this
  three times in two runs, never more than twice in one. **If the change is kept, this wants mending with it.**

## What this batch cannot say

- **It does not show the change does nothing.** With 13 to 15 deaths a side only a fall of about 40% would have shown.
- **31102026 fell off the same stair in all 9 runs,** at ticks 602 to 616, and in 8 of 9 on the base: that world measured F-25c6l2 and not blazes. Seventeen of 18 runs of it are lost to both sides.
- F-25c4fi's figures on this side are much as the base's: with no blow landed, 97% of the lower frames are more than 3 across, 9.5 away at the median.
