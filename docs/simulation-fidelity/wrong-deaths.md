# Why 53 death scenes are called wrong

2027-01-02 · Simulation · the simulator at `c0a84fcf`'s rules, the 28 December labels, nothing new run natively

**Since then:** cause 3 is mended ([mend-burning.md](mend-burning.md)). All five of its scenes turned, and one of cause 1's. Cause 9 is mended ([mend-hunger.md](mend-hunger.md)): both of its scenes, and one that wasn't found. Cause 8 is mended ([mend-drowned.md](mend-drowned.md)): one of its two scenes, and another that wasn't found; the second of its own wants a thrown trident. Of cause 7 the hoglins are in ([mend-hoglin.md](mend-hoglin.md)): one of their two scenes. The table below is as it was read before.

**One cause leads: the simulator's player has no answer to a mob but to fight or to back away. 14 of the 53. Nine named causes cover 48; 5 aren't found.**

These are the scenes the simulator is developed on. A gain here is a reason to capture fresh ones, not a result.

## The table

| First place the two plays part | All 53 | Native deaths missed, 13 | Native passes that die, 40 | How sure |
| --- | --- | --- | --- | --- |
| **1. No answer but to back away.** Hurt, with a mob close, the native player takes cover, holes up, or fights when it can't back off. The simulated one backs off in a straight line, and when that is refused goes back to its work with the mob at it | **14** | 2 | 12 | The rule is absent in the code; cover exists for creepers only |
| **2. Out of water only straight up.** The native player swims to air, then to the shore. The simulated one rises only through an open column of six blocks at most; else it works on under water and drowns | **7** | 0 | 7 | Seen in the code and in each scene |
| **3. Burns up at once by day.** A zombie or skeleton under open sky is gone in the simulator's first ten ticks. In the game it burns for many seconds and goes on hitting | **5** | 5 | 0 | Seen in the code and in each scene |
| **4. The same fight, lost.** Both fight; the native player wins, the simulated one dies. Two are bare-handed | **5** | 0 | 5 | The fight is where they part; why it is lost isn't settled |
| **5. The night shelter comes second.** The native player digs in for the night and lets a mob be, or digs in right after its fight. The simulated one fights, runs or mines on | **5** | 0 | 5 | Seen in each scene; why the native one lets that mob be wasn't traced |
| **6. No way out of lava.** It has no step for leaving lava. The native player is out within three seconds | **4** | 0 | 4 | Seen in the code and in each scene |
| **7. A mob it doesn't know.** Warden, witch, two hoglins: left out as the scene is loaded | **4** | 4 | 0 | Seen in each scene |
| **8. Drowned can't swim up.** They sink to the bottom and stay | **2** | 2 | 0 | Seen in the code and in both |
| **9. Starves on Easy.** At no food it loses health down to none. The game's Easy stops at ten | **2** | 0 | 2 | Seen in the code; the game's rule is from knowledge of it, not read here |
| **Not found** | **5** | 0 | 5 | |

**Not found:** `e40a14-80b7150-505-echo-8422`, `e40a23-3115b1c-101-sol-132003`, `e40c1-eed2dc5-20261030-kindred-102990` and `e40c1-eed2dc5-505-echo-42820`: the native player works on and no mob troubles it, in any of three runs, where the simulated one is struck. What keeps the mob off natively isn't in the logs. `factions-110-d5057a4-110-echo-227579`: the simulated player hunts where the native one looks for logs, and a drowned kills it. In the first of these the simulator also fights a spider that is already dead: a mob kept at no health is loaded as alive (two of the 53 scenes hold one).

## How it was done

For each scene, the simulator's own log and health, and its mobs' distance and sight every five ticks by a throwaway print, against the steps of three native runs of the same commit (two for the first gate, one for the second). Each scene is given one cause, the first place the two part. Later faults in the same scene aren't counted. I placed them by reading; nobody has placed them a second time. The list by scene is in `wrong-deaths.json`.

## What it says for the order of work

1. **Cause 1 first,** as the largest: cover, hole up, and fight when backing off is refused, as the campaign does. Most of the 14 begin at 6 health or less, so not all will live.
2. Then 2 and 6, the ways out of water and lava: 11 scenes, and each is a plain missing step.
3. Causes 3, 7 and 8 are 11 of the 13 missed deaths. **Mending only 1, 2 and 6 would make the player stronger and leave the mobs weak,** so the missed deaths need their share, or passes will be bought with failures.
4. **Criticals don't rank.** They could touch the five fights of cause 4, and there only in part.

Also seen: a fight that ends in the player's own death is logged as "the fight went on too long".

**Scenes called right weren't read.** Some are surely right by one of these same faults, as the stuck spells were ([play.md](play.md)), so mending them can cost as well as gain.
