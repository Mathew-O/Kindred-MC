# Mend: zombies and skeletons burn as the game burns them

2027-01-02 · Simulation · cause 3 of [wrong-deaths.md](wrong-deaths.md)

**Kept, because it matches the game; the score moved as well.** Deaths, 28 December labels: balanced accuracy 0.675 to **0.749**, 24 of 31 failures caught where it was 18, 126 of 174 passes called pass where it was 134. All five named scenes turned. The predictions below were committed (`2810a3b0e`) before the change was written or run, and stand as written.

## Result

| | Before | After |
| --- | --- | --- |
| Deaths, 28 December: failures caught | 18 of 31 | **24 of 31** |
| Passes called pass | 134 of 174 | 126 of 174 |
| Balanced accuracy, 95% | 0.675 (0.603 to 0.777) | **0.749** (0.660 to 0.831) |
| One native run in its place | 0.921 to 0.975 | the same |
| Deaths, 22 December: failures, passes, balanced | 23 of 35, 119 of 161, 0.698 | 29 of 35, 110 of 161, 0.756 |
| Stuck spells, 28 December | 2 of 10, 66 of 74, 0.546 | no change |
| Rust and Java | 417 of 417 | 417 of 417 |

Catching fire is by chance. With four other rolls: 24 of 31 each time, 124 to 126 of 174, 0.743 to 0.749.

**Against the predictions, 28 December:**
- **Mended, 6.** All 5 named. Also `e40a20-79a9aad-8675309-kindred-34442`, which I had placed under cause 1: a skeleton stood a block off it by day.
- **Right calls lost, 8.** Five of the 13 named: `e40a14-80b7150-707-echo-51759`, `e40a14-80b7150-8675309-kindred-120887`, `e40a16-922f4fd-505-kindred-76363`, `e40a17-7bc5b42-707-sol-48263`, `factions-e40a16seeds-b7b4bec-707-sol-72346`. Three not named: `e40a15-dbf4e5c-505-kindred-5689`, `e40a16-922f4fd-505-kindred-77615`, `e40c4-b23acc0-303-kindred-207782`. The other eight named lived on.
- So the table read the failures rightly. I overrated how many players the spared fights were keeping alive, and little health was a poor guide to which.

**The 8 lost calls were right by accident:** the mob beside the player vanished. They are now wrong by causes 1 and 4, where a fight or cover should have saved them.

These are the scenes the simulator is developed on. This isn't a result on fresh ones, and the interval still reaches below 0.70.

## The game's rule

Read from the game's own classes, 1.21.1 (`MobEntity.isAffectedByDaylight`, `ZombieEntity.tickMovement`, `Entity.baseTick`), not from memory:

- Each tick, by day, under open sky at its eyes, in light over half, and neither wet nor in powder snow, it catches fire by a chance of (light − 0.4) × 2 in 30: in full light 4% a tick, so after about 25 ticks.
- Alight for 8 seconds, set again each time it catches. One health at each twentieth tick left, so a whole zombie lasts some twenty seconds. Water puts it out.
- Rain counts as wet under open sky. A husk never burns. A helmet takes the burning instead; no mob of the corpus wears one.

The simulator took such a mob away at once, in its first ten ticks. Left out still: that a skeleton looks for shade, and that a burning zombie's blow can set the player alight.

## Predictions

**Mended: all 5 of cause 3.** `e40a14-80b7150-101-sol-84338`, `e40a23-3115b1c-101-sol-113884`, `e40a23-3115b1c-101-sol-135766`, `e40c4-b23acc0-303-kindred-210785`, `e40c4-b23acc0-303-kindred-216560`.

**Lost, and the table didn't show it:** in 44 native passes the simulator calls right, a mob within 24 blocks is burned away in the first 200 ticks. There the player was spared a fight the native one had. The simulated one fights worse and takes no cover (causes 1 and 4), so I expect these 13 to turn wrong, the ones with a mob within 8 blocks and little health:

`diag-factions303-079bdc2-303-echo-75760`, `e40a14-80b7150-606-echo-71006`, `e40a14-80b7150-606-sol-52459`, `e40a14-80b7150-707-echo-51759`, `e40a14-80b7150-8675309-kindred-120887`, `e40a16-922f4fd-101-echo-106388`, `e40a16-922f4fd-101-echo-48178`, `e40a16-922f4fd-505-kindred-76363`, `e40a16-922f4fd-707-echo-31126`, `e40a17-7bc5b42-707-sol-48263`, `e40a22-d2389c9-505-kindred-33951`, `factions-110-d5057a4-110-kindred-167954`, `factions-e40a16seeds-b7b4bec-707-sol-72346`.

| Deaths, 28 December labels | Now | Predicted |
| --- | --- | --- |
| Failures caught | 18 of 31 | 23 of 31 |
| Passes called pass | 134 of 174 | 121 of 174 |
| Balanced accuracy | 0.675 | about 0.72 |

Stuck spells: no change expected.

**Kept if it matches native, whatever the score does.**
