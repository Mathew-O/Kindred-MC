# The 27 runs that began no climb onto the fortress

Read 2026-12-23 by Claude (RUNNER 2) from [s1-fortress-3](read.md)'s consoles, at the lead's word. No play. **Diagnosis:** nine kept worlds, so a cause that comes from one world's start comes back in each of its
four runs.

**Ten of the 27 did reach the fortress, without needing a climb:** they came within 8 blocks of a brick they had named. The other 17 never got that near.

## By cause, largest first

| What ended or held it | Runs | With | Without | At the fortress |
| --- | --- | --- | --- | --- |
| **Blazes** | **8** | 5 | 3 | 5 |
| Piglins 3 and skeletons 2, already on it at the start | 5 | 4 | 1 | 0 |
| Alive at the end, held | 3 | 1 | 2 | 1 |
| A fall into lava, no blaze by | 3 | 0 | 3 | 2 |
| Wither skeletons | 2 | 1 | 1 | 2 |
| Magma cube | 2 | 1 | 1 | 0 |
| Turned home for food, hurt | 2 | 1 | 1 | 0 |
| Ghast | 1 | 0 | 1 | 0 |
| Fire, on the way | 1 | 1 | 0 | 0 |

## Each run

"Nearest" is to a brick it named, or, where it named none, to the one it saw first. Ticks are the death line's; how long a goal held it is by the console's clock, and rough.

| Side | Run | Tick | Nearest | What ended or held it |
| --- | --- | --- | --- | --- |
| with | 121616477 r1 | 1,903 | 1 | blazes, three at once, at 10.5 health, food 7 and no armour |
| with | 1530142077 r1 | 8,105 | 64 | a blaze: about 6,000 ticks "Keep behind cover from blaze"; then no cover found and no route, 210 refusals in the last 8 seconds. No armour |
| with | 1530142077 r2 | 1,102 | 66 | a blaze: alight, then a fall of 36 into lava. No armour |
| with | 848677377 r1 | 4,540 | 0 | blazes, three within 8, held to the fight at 5.6 health |
| with | 848677377 r2 | 3,129 | 0 | a blaze: burned behind its cover, the rest cancelled 54 times |
| with | 202 r1 | 2,189 | 101 | a piglin; a hoglin was after it as it began |
| with | 202 r2 | 420 | 102 | a piglin, the same start |
| with | 891567637 r1 | 295 | 67 | a piglin it was hiding from as it began |
| with | 891567637 r2 | 1,207 | 67 | a skeleton, after that piglin |
| with | 303 r1 | 9,600 | 102 | alive: dug and walked west, east and south for a fortress, and came no nearer |
| with | 606 r1 | 4,509 | 1 | a wither skeleton, at food 4 |
| with | 606 r2 | 2,907 | 24 | a magma cube, at food 5 |
| with | 121616477 r2 | 6,026 | 29 | home for food at half health; a zombie killed it in the Overworld |
| with | 101 r1 | 4,327 | 48 | "went up in flames", on its way |
| without | 101 r2 | 8,347 | 0 | a blaze: burned behind its cover, the rest cancelled 22 times |
| without | 1530142077 r2 | 2,832 | 16 | a blaze: withdrawing, no route. No armour |
| without | 606 r1 | 3,916 | 1 | a blaze: withdrawing, cancelled 32 times and refused a route 19 |
| without | 891567637 r1 | 1,461 | 65 | a skeleton, at 5 health since the start |
| without | 101 r1 | 9,600 | 1 | alive at the fortress: found blazes and lost sight of them seven times; no rod |
| without | 202 r2 | 9,600 | 96 | alive at 2 to 7 health: waited out hoglins, then a way home it could not finish |
| without | 303 r2 | 6,825 | 14 | fell off its own stair into lava (F-25c6n17) |
| without | 121616477 r1 | 1,580 | 1 | driven off the edge by a wither skeleton, on its way home for food: lava |
| without | 121616477 r2 | 1,481 | 7 | lava, on its way home for food |
| without | 202 r1 | 8,193 | 1 | withered away |
| without | 606 r2 | 2,875 | 11 | a magma cube, at food 5 |
| without | 891567637 r2 | 9,600 | 55 | home, hurt and out of food, by about tick 1,500; the rest of its time in a cave there |
| without | 1530142077 r1 | 2,593 | 23 | a ghast |

## Burning after the fight is broken off (F-25c6i3e): the first pick, since corrected

**Read to the end: the correction is below.**

All 36 runs hold 13 deaths by a blaze. **In 7 of the 13 the player had already broken off, and its step to safety was cancelled for the hazard 3 to 54 times in its last 8 seconds:** it was alight, so the hazard
interrupt stopped the very step that would take it out of the blaze's sight.

| | Runs |
| --- | --- |
| **The step cancelled while it burned** | 31102026 r1 (23) and r2 (7), 848677377 r2 (54), with; 101 r2 (22), 31102026 r1 (8), 606 r1 (32), 848677377 r1 (3), without |
| No route to safety, and little or nothing cancelled | 1530142077 r1, with; 1530142077 r2, without |
| Fell into lava, alight | 1530142077 r2, with; 31102026 r2, without |
| Killed in the fight | 121616477 r1, 848677377 r1, with |

F-25c6i3e is that fault, open, with NETHER LAVA. Its fix (`36f119bb`) took the cancels to 0 in 10 staged runs; its case failed for three other faults, all three mended on main since. **Its row names the cover going down
and the hold behind it. Here "Withdraw out of the blaze's sight" was cancelled as well,** on 31102026 and 606: the case should have that walk in it.

### Read again the same day: the cancelled step is not shown to be what killed them

NETHER LAVA read the seven line by line ([F-25c6i3e's page](https://github.com/Mathew-O/Kindred-MC/blob/claude/f25c6i3e-alight-steps-1223/docs/evidence/F-25c6i3e.md), `fb1b605c`). Fire takes 1 health for every 20 ticks left of it. Its reading is that
six of the seven already carried more fire than health. Checked here against the same consoles, by the **first** step called off after the fight was broken off:

| Run | Then | |
| --- | --- | --- |
| Without 31102026 r1; with 31102026 r1 and r2; without 848677377 r1 | 3.96 health (0.4 for the last), fire for 3 to 4 | **four were dead of that fire already,** whatever step they were given |
| With 848677377 r2 | 3.0 health, fire for 4 | **it outlived that fire, healing,** was at 4.5 with a fresh one two seconds later, and died of that |
| Without 101 r2 | under 5.6 health, fire for 2 | **it could outlive that fire and did;** a later one, at 1.8 health with fire for 4, killed it. NETHER LAVA's figure is for this last one |
| Without 606 r1 | 4.3 health, fire for 4 | lived through it on 0.3 and was fireballed later |

- **So the pick above is not the first cause.** Letting the steps go on would have saved four of the seven in no case. For the other three it is not known: the two that burned twice were resting in place, and a rest
  that is called off stands still all the same.
- **What comes first is that the fight is broken off too late:** by the health the player has now, with the burning still to come not counted. That is F-25c4fh, NETHER LAVA's, which reads all 13 deaths for it.
