# Mend: hoglins are there

2027-01-02 · Simulation · part of cause 7 of [wrong-deaths.md](wrong-deaths.md)

**The predictions were committed before the change was written or run.**

## The game's rule

Read from `HoglinEntity`, `Hoglin.tryAttack` and `HoglinBrain`, 1.21.1:

- 40 health. A blow of 3 to 8, before difficulty: on Easy, half and one more, 2.5 to 5. One blow in 40 ticks.
- It goes for a player it sees within 16 blocks, at 0.3 of movement speed: reckoned at 0.198 blocks a tick, where a zombie does 0.117. Reckoned, not measured.
- Daylight doesn't burn it.

The simulator left hoglins out as a scene was loaded.

**Left out still:** that it tosses the player, that it keeps off a portal and warped fungus, and its young (none in the scenes that load). Piglins too: whether one attacks turns on gold worn. The witch and the warden aren't cheap: one throws potions of four kinds, the other has a blast through walls.

## Predictions

Three scored scenes hold one, all in the Nether.

- **Mended, 2:** `e40c12-6927f5d-202-kindred-212013`, `e40c12-6927f5d-202-sol-243424`, native deaths.
- **Lost, 1:** `e40c12-6927f5d-202-kindred-265419`, a native pass: 3.3 health and six hoglins, the nearest three blocks off. The simulated player has no cover to take.
- **No other scored scene moves.**

| Deaths, 28 December labels | Now | Predicted |
| --- | --- | --- |
| Failures caught | 25 of 31 | 27 of 31 |
| Passes called pass | 130 of 174 | 129 of 174 |
| Balanced accuracy | 0.777 | 0.806 |

**Kept if it matches the game, whatever the score does.**
