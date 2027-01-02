# A replayed player can't be hurt for its first three seconds

2027-01-02 · Simulation · branch `claude/sim-join-shield-0102`, on top of #1311's
Status: found and modelled in the simulator; not proposed for merging till the Engineering lead has read it. **Old scenes, not held out.** Nothing native was changed.

## Found

The game lets nothing hurt a player for 60 ticks after it joins. The native replay (`ReplayGameTests`) makes its player, sets it in the scene and begins, so that shield is still up. Measured with a throwaway log line in the corpus run, four scenes: **58, 59, 59 and 59 ticks left as the scene began.** The harness knows of it: a fixture can ask for `dryTicks` to wait it out, "none for a replay as kept".

So for its first 59 ticks a replayed player takes no blow, no arrow, no fall, no lava and no drowning. The player as it was recorded, often a second or two from its death, had no such shield.

**What that means for the native labels:** a death scene passes natively if the player lives on from a start three seconds kinder than its own. The gates compare two sides with the same shield, so they stay fair. But "passes" is not "would have lived". How many labels would change without it is not known: it takes native runs.

## In the simulator

The same 59 ticks, for kept scenes only, in Java and in Rust: **417 of 417 strict matches.** Of the 294 death scenes it can load its player lives through 180, where it was 167; none that lived dies now.

| Death scenes | Failures caught | Passes called pass | Balanced accuracy |
| --- | --- | --- | --- |
| 22 December labels, without | 25 of 35 | 108 of 161 | 0.693 |
| 22 December labels, with | 22 of 35 | 112 of 161 | 0.662 |
| 28 December labels, without | 20 of 31 | 121 of 174 | 0.670 |
| 28 December labels, with | 19 of 31 | 128 of 174 | 0.674 |

Stuck spells: by the 22 December labels 8 of 19 failures caught, where it was 9; by those of 28 December no change.

**It is true to the replay and buys nothing.** More players live, and nearly as many that should die do too. It takes away a wrong reason for deaths and leaves the larger one: how the simulated fight goes.

## What is left of the deaths

With the shield, by the 28 December labels, 46 native passes die in the simulator: to zombies 13, drowning 10, skeletons 8, lava 4, creepers 3, hunger 3, and 5 others.

One thing seen and not built: **the simulator's player never strikes a critical hit.** In the six native runs, from the fights' own lines, 32% of the player's hits on zombies with a stone sword were critical, and 81% with an empty hand. A critical is half as much again. How often the native player is hit in a fight, and how far its blows drive a mob off, isn't in those logs; it takes telemetry.
