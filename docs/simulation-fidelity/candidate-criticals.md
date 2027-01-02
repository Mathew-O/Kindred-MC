# Next candidate: the simulated player strikes criticals

2027-01-02 · Simulation · **written before it is built. Not built; it waits for the Engineering lead's word.**

## The gap

Natively 53% of 1,226 blows given were critical ([native-fights.md](native-fights.md)). The simulator strikes none. A critical does half as much damage again.

| At a zombie | Critical, natively | Mean damage a blow against none | Blows to kill, none to native share |
| --- | --- | --- | --- |
| Stone sword | 42% | 1.21 times | 4.1 to 3.4 |
| Empty hand | 87% | 1.45 times | 21 to 15 |
| Iron sword | 2% | 1.01 times | 3.4 to 3.4 |

The last two columns are reckoned from the game's damage and a zombie's armour, not measured.

## What it would be

The campaign's own rule, as `NativeFightAction` has it: a jump timed to the swing's recovery where there is head room and footing, the blow on the way down. Not a share rolled by chance: that would fit the average and get the scene wrong. In Java and Rust alike, parity at 417 of 417.

## What to expect, said beforehand

By the 28 December labels 40 native passes die in the simulator. 27 die to a mob it could strike: zombies 13, skeletons 7, spiders 3, creepers 3, a drowned 1. The other 13 drown, burn or starve, and no blow helps them. Many of the 27 begin under 6 health and die within five seconds, where one blow fewer, 13 ticks, comes late.

| | Now | Expected |
| --- | --- | --- |
| Passes called pass, deaths | 134 of 174 | 137 to 142 |
| Failures caught, deaths | 18 of 31 | 15 to 18: a stronger player also lives where it should die |
| Balanced accuracy, deaths | 0.675 | **0.64 to 0.70: most likely no movement that can be told from chance** |
| Stuck spells | 0.546 | no change |

These ranges are my judgment from the counts above, not a calculation.

**What would count against it:** fewer than 3 of the 27 mended. Then blows given aren't what loses these fights, and the next place to look is blows taken: how often a mob lands one, how far a blow drives it off, and the shield. Natively that is measured (575 taken); the simulator doesn't count its own yet.

**So it is worth building for fidelity, and isn't likely to move the score alone.** Counting the simulator's blows taken first costs little and would say which of the two is the larger gap.
