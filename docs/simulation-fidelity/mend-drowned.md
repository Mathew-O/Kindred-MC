# Mend: a drowned swims, and by day leaves a dry player be

2027-01-02 · Simulation · cause 8 of [wrong-deaths.md](wrong-deaths.md)

**The predictions were committed before the change was written or run.**

## The game's rule

Read from `DrownedEntity`, 1.21.1, and then measured natively with a throwaway test: a drowned on the floor of a tank ten deep, its target at the surface or on a block over it, six runs of each.

- **Whom it attacks** (`canDrownedAttackTarget`): by night anyone; by day only one who is touching water.
- **It swims at a target in water,** through the water, up or down.

| | Came at its target | |
| --- | --- | --- |
| Day, target in water | 4 of 6 | the other two never moved at all from the first tick, 14 blocks off: by the look of it their chunk wasn't ticking |
| Day, target dry | **0 of 6** | |
| Night, target in water | 4 of 6 | the other two as above |
| Night, target dry | 6 of 6, to under its feet | |

- **How fast:** 0.047 blocks a tick along. Upward the same while it is further off than it is deep, and about 0.135 when it is nearly below.

The simulator's drowned walked as a zombie does, sank to the bottom, stayed there, and attacked anyone at any hour.

## Predictions

- **Mended, 3:** `e40a15-dbf4e5c-303-sol-72940` and `factions-110-d5057a4-110-kindred-254029` (the two of cause 8, native deaths), and `factions-110-d5057a4-110-echo-227579` (one of the "not found": by day, on dry land, where a drowned wouldn't touch it).
- **Lost, 1:** `e40a13-fe2ba3b-505-sol-18180`, a native pass. By night, in the water, with two drowned a block or two under it. They sink away from it now. They'll come, and the simulated player fights badly.
- **No other scored scene moves.** Eight of the 205 hold a drowned.

| Deaths, 28 December labels | Now | Predicted |
| --- | --- | --- |
| Failures caught | 24 of 31 | 26 of 31 |
| Passes called pass | 129 of 174 | 129 of 174 |
| Balanced accuracy | 0.758 | 0.790 |

**Kept if it matches the game, whatever the score does.**
