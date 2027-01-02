# Mend: on Easy, hunger doesn't kill

2027-01-02 · Simulation · cause 9 of [wrong-deaths.md](wrong-deaths.md)

**The predictions were committed before the change was written or run.**

## The game's rule

Read from `HungerManager.update`, 1.21.1: with no food, every 80 ticks it takes one health if health is over ten, or the difficulty is Hard, or health is over one and it is Normal. So Easy stops at ten, Normal at one, and only Hard kills. The simulator took one health each time, down to none, on any difficulty. Every scene of the corpus is on Easy.

## Predictions

- **Mended, 2:** `e40c1-eed2dc5-20261030-kindred-247093`, `factions-110-d5057a4-110-sol-185342`.
- **At risk, 1:** `factions-e40a16seeds-b7b4bec-8675309-echo-106722`, a native death the simulator now calls right by starving. Three skeletons stand near, and I expect one of them to kill it instead: it stays right.
- **No other scored scene moves.**

| Deaths, 28 December labels | Now | Predicted |
| --- | --- | --- |
| Failures caught | 24 of 31 | 24 of 31 |
| Passes called pass | 126 of 174 | 128 of 174 |
| Balanced accuracy | 0.749 | 0.755 |

**Kept if it matches the game, whatever the score does.**
