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

**The stuck counter sees one of the three faults.** Echo's refused pillar was counted, 11 spells. Sol's refused walk was not: no stuck spell in `over, 101`, where it stood on one spot for 65 of 70 minutes. Nor was the walk to fallen food: none for Sol in `off, 20261030`, 61 minutes of it; none for Eli in `over, 101`, one in `off, 101`. So a scoreboard of stuck spells misses most of this. **Every stuck figure from a faction game should say so:** in these four the counter missed 88% of the time lost to repeated steps.

**Inside the stuck windows already counted: 1,794 of the 14,706 seconds (12%), all of them Echo's refused pillar. New: 12,912 (88%).** A stuck window is the 3,600 ticks before a counted spell; console seconds were turned into ticks by the console's own tick lines.

**Share of samples with no step under way**, once a second, for the three the viewer records:

| Game | Kindred | Sol | Echo |
| --- | --- | --- | --- |
| over, 101 | 10% | 94% | 52% |
| off, 101 | 11% | 10% | 12% |
| over, 20261030 | 14% | 11% | 29% |
| off, 20261030 | 11% | 89% | 11% |

About 10% is the ordinary gap between steps, as sampled. It is not all stalling.

## e40c22's ten games: none

Run 52355177573, three players, 288,000 ticks each, goal the dragon. By the same script, **0 player-seconds in all ten**: no step ended 8 or more times a second for 30 seconds in all. Those games ran at 75 to 150 ticks a second, so that script counted seconds of the clock, not of the game. **Counted again in game time, 8 times or more in every 20 ticks: still 0 in all ten.** One step comes near it: [Echo's "step aside" in 202](eval/e40c22-lost-time.md), at about a quarter of the rate.

Loops shorter than that: 221 seconds of console time over the ten games hold some step ended 8 times or more, at most about 0.2% of play, ordinary quick digging and hunting among them. "To where it saw food fall" ended 608 times in the ten, never for more than moments, and was given up as written. The most often refused step was refused 233 times in a game, against 39,031.

## Why the walk to fallen food never ends

**Nothing resets `fallingSince`. The clock it is read against stops.** From the source, `PortalRunCampaign` at `7bb93b7e`; the same on main today:

- `fallenFood` gives up when `lastTick - fallingSince > 100`. `lastTick` is the campaign's own clock. `plan()` moves it, each time a goal plans.
- **No goal is planning while this goes on.** A faction world gives its players a standing goal, but life first runs ahead of it, and for that time the goal never plans; the same holds for a player with no goal at all. The hunt is asked for by the life-first path, `PlayerRuntime.lifeCandidates`, through `huntFood`, and **`huntFood` doesn't move `lastTick`**. Its neighbour `lookFor` does, by `standing(body)`, but it is asked only when the hunt finds nothing.
- So the walk is offered, ends where the player already stands, and is offered again, with the clock standing still. In e40c22 a goal plans all the time, the clock runs, and the 100 ticks pass.

The consoles agree. In all six rows the food was refused as it fell, "goes after food it saw fall" is said once, and **the player picks food up within a second of that**: one or two porkchops or muttons. "Sets aside the food that fell" is never said for it after. It was most likely the same food, already in the pack. Only one of the six loops ended before the game did, when a mob attacked (Echo).

**The drop's own state: the record doesn't hold it.** No kept moment falls in one of these six loops. The nearest, `Echo-28801`, is Echo's death by a skeleton about 25 seconds after its loop was broken off, and it holds neither the clock nor the drop. No console line gives the drop's id or whether it was at rest. It isn't needed for the fault: with the drop gone, or hanging in the air, the same stopped clock holds the walk. What would prove it is a staged case while no goal is planning: food picked up as its walk is refused, and the walk given up within 100 ticks or not.

Why Sol's and Echo's two other steps are chosen again, and why the stuck counter stays still through most of this, wasn't traced.

The repair is F-25c4il. The fault isn't general: `standing(body)` (F-22c115) was written to keep this clock right when other parts of the runtime ask for the goal's steps, and most such steps call it. `huntFood` doesn't.

## Limits

Two worlds, two games each. The profiler setting isn't shown to matter: the same fault is on both sides.

Scripts: [instant_repeats.py](../../tools/eval/README.md), which took the place of the first script and gives the same figures, and is now in every batch's report; and `E-74-scripts/stuck_overlap.py`, given the folders that hold `latest.log` and `eval-result.json`. e40c22's consoles are on `claude/corpus-data-e40c22-0102`.
