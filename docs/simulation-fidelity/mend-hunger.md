# Mend: on Easy, hunger doesn't kill

2027-01-02 · Simulation · cause 9 of [wrong-deaths.md](wrong-deaths.md)

**Kept, because it matches the game; the score moved as well.** Deaths, 28 December labels: 0.749 to **0.758**. Both scenes named were mended, and one more; no right call was lost. The predictions were committed before the change was written or run, and stand as written.

## Result

| | Before | After |
| --- | --- | --- |
| Deaths, 28 December: failures caught | 24 of 31 | 24 of 31 |
| Passes called pass | 126 of 174 | **129 of 174** |
| Balanced accuracy | 0.749 | **0.758** |
| One native run in its place | 0.921 to 0.975 | the same |
| Deaths, 22 December: failures, passes, balanced | 29 of 35, 110 of 161, 0.756 | 29 of 35, 114 of 161, 0.768 |
| Stuck spells, 28 December | 0.546 | no change |
| Rust and Java | 417 of 417 | 417 of 417 |

- **Not named, mended:** `e40c1-eed2dc5-20261030-kindred-102990`, one of the five "not found". Hunger had taken three of its five health before a spider came.
- **At risk, and it stayed right:** `factions-e40a16seeds-b7b4bec-8675309-echo-106722`.

**Development scenes, not fresh ones.** The day began at 0.675; the four mends since were all chosen from the same 53 wrong calls. Rust works hunger out for itself, so the rule is in both. Seen beside it and not built: with a full stomach and saturation the game heals once every 10 ticks, the simulator once every 80.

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
