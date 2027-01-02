# E-74: reaction time and stalled time, from the recordings that exist

2027-01-02 · Simulation · read only, nothing run or changed
Games: runs 53258313310 and 53258319742 (build `7bb93b7e`), worlds 101 and 20261030, eight players, 84,000 ticks each. `over` and `off` are the two runs' own names for their profiler setting.

## Reaction to a threat: the record can't give it

- **The fight files** (`encounters.tar.gz`) begin when a fight has already been chosen. Their first line holds the decision. When the threat came into range or sight isn't in them.
- **The viewer's files** were recorded in the `events` profile: one sample every 20 ticks, no mobs, and only Kindred, Sol and Echo of the eight.
- **The console** has times to the second and no ticks on its step lines.

**Missing: one event, "a hostile first perceived or first within range", with its tick, the player, the mob and its distance,** and the tick of the first step chosen after it. The experience recorder (F-26e) writes the second with its tick for fights and recoveries. It merged after this build, is off by default, and doesn't write the first. No figure is estimated here.

## Stalled ticks: in part

No record says "this player did nothing on this tick". Two things can be read straight off:

**Seconds lost to a step that ends the moment it begins and is chosen again**, for all eight, from the console: the same step, same words and same place, ended 8 times or more in one second. Server speed was about 20 ticks a second.

| Game | Player | Seconds of 4,200 | Times | The step |
| --- | --- | --- | --- | --- |
| over, 101 | Sol | **3,918** | 39,031 | Refused: "Off its site to dig for stone", no walkable route |
| over, 101 | Echo | 1,951 | 19,879 | Refused: "pillar up into the hole over it", another faction's land |
| over, 101 | Eli | 1,687 | 16,749 | Done at once: "To where it saw food fall" |
| off, 101 | Eli | 1,947 | 19,290 | The same |
| off, 101 | Kindred | 116 | 1,165 | The same |
| over, 20261030 | Echo | 876 | 8,685 | The same |
| off, 20261030 | Sol | **3,662** | 36,442 | The same |
| off, 20261030 | Cleo | 549 | 5,464 | The same |

**14,706 of 134,400 player-seconds, 10.9%, in all four games, by three faults.** Six of the eight rows, and 8,837 of the seconds, are one step: "To where it saw food fall".

**The stuck counter sees one of the three faults.** Echo's refused pillar was counted, 11 spells. Sol's refused walk was not: no stuck spell in `over, 101`, where it stood on one spot for 65 of 70 minutes. Nor was the walk to fallen food: none for Sol in `off, 20261030`, 61 minutes of it; none for Eli in `over, 101`, one in `off, 101`. So a scoreboard of stuck spells misses most of this.

**Share of samples with no step under way**, once a second, for the three the viewer records:

| Game | Kindred | Sol | Echo |
| --- | --- | --- | --- |
| over, 101 | 10% | 94% | 52% |
| off, 101 | 11% | 10% | 12% |
| over, 20261030 | 14% | 11% | 29% |
| off, 20261030 | 11% | 89% | 11% |

About 10% is the ordinary gap between steps, as sampled. It is not all stalling.

## Limits

Two worlds, two games each. The profiler setting isn't shown to matter: the same fault is on both sides. Why each step is chosen again wasn't traced in the code; that is for the owner of each behavior.

Script: `E-74-scripts/instant_loops.py`, given the folders that hold `latest.log`.
