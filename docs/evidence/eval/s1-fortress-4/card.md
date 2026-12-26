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
