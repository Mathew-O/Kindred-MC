# Mend: zombies and skeletons burn as the game burns them

2027-01-02 · Simulation · cause 3 of [wrong-deaths.md](wrong-deaths.md)

**The predictions below were committed before the change was written or run.**

## The game's rule

Read from the game's own classes, 1.21.1 (`MobEntity.isAffectedByDaylight`, `ZombieEntity.tickMovement`, `Entity.baseTick`), not from memory:

- Each tick, by day, under open sky at its eyes, in light over half, and neither wet nor in powder snow, it catches fire by a chance of (light − 0.4) × 2 in 30: in full light 4% a tick, so after about 25 ticks.
- Alight for 8 seconds, set again each time it catches. One health at each twentieth tick left, so a whole zombie lasts some twenty seconds. Water puts it out.
- Rain counts as wet under open sky. A husk never burns. A helmet takes the burning instead; no mob of the corpus wears one.

The simulator took such a mob away at once, in its first ten ticks.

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
