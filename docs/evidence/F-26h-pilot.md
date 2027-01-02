# F-26h pilot: does remembering where ore was help a player get it?

2027-01-02 · Research Data · **A plan; nothing here has been played.** Engineering agreed to it on 2027-01-02 with four conditions, all written in below. It runs after the 120 reference games have been read.

Code lines are of `a6f234fbe`, in `PortalRunCampaign.java` unless said otherwise.

**What later decision would retained information change?** The turn back for remembered ore: whether the player goes to ore it saw before, or has to find some again.

## What reads the atlas

The atlas is a player's map of what it saw. It is read in two ways: directly, and through the plan's own knowledge, which is filled from the atlas once after a start (line 817: ores, lava, water, trees).

| Decision | Where | Can it come up in 12,000 ticks of a dragon goal? |
| --- | --- | --- |
| Back to ore it saw, now out of reach | `lead`, 7940; asked at 7788 and 7793, for iron and diamond | Yes, if it needs ore. Its line names the ore's place |
| Back to animals it saw | `toHerd`, 21636; asked at 4801 | Rarely: only with no food and none in sight |
| To water it saw, to fish | `toSeenWater`, 21729 | Only with no food and a rod or its makings |
| Gather a log, ore, water or lava it knows within reach | `gather`, 8999, and others through `knowledge.nearest` | Yes, but its line doesn't say whether the place was remembered from before |
| A way round places it was hurt at, by night | `nightShun`, `PlayerRuntime` 3191 | Only after harm there. It has no line |
| Where to go on an outing | `PlayerRuntime` 18947 | No: only with no goal |
| A safe shelter nearby | `safeShelterNear`, `Atlas` 279 | No: nothing in play asks it |
| What the strategist is told | 715 | No: the strategist is off |

**From an ordinary kept world, 12,000 ticks are too few.** I read e40c22's ten games from each player's first "End: Prepare", where the tool's own test world was kept. Within 12,000 ticks 3 of 28 players went back to ore and none to animals. A pilot from there would mostly compare two plays in which memory was never asked. (Those games never restarted, so this counts any place remembered, from any time.)

## The situation instead

**Keep each world at the moment the player turns back for ore it remembers.** The probe already can: `stop_on` with `goal at .*Back to where it saw (iron|diamond) ore`. The game up to there is earned and nothing is placed. In e40c22 29 of 30 players came to that line, half of them by tick 28,800.

This asks a narrow question: *when memory is called on, does it help?* It doesn't say how often that is, nor whether a whole game goes better. World & Social's [test 1](../proposals/choosing-without-a-goal.md) asks something else, whether an intention survives the night, and needs a build that isn't there yet.

## The 24 plays

- **12 worlds, each played twice:** memories kept (`own:atlas`) and emptied (`empty:atlas`). One player in each, no others: Kindred, Sol, Echo, in turn. 12,000 ticks from the kept moment. The world is the unit, so there are 12 pairs, not 24 results.
- **Besides these, at least 12 short games to make the worlds.** They are not among the 24.
- **Worlds, in this order:** 1559583850, 847653011, 12548507, 165412225, 670473125, 156974840, 1492309313, 491914646, 426205595, 1433523390, 2104454256, 1320346546, 111109320, 1000024551, 1707518795, 2037914112, 209169935, 1872549650, 2142828345, 482342915. None is reserved, held out or used before in this repository.
- **A world is taken only if** it reached the line within 72,000 ticks and the ore is 24 blocks or more from the saved body. That is looked at before either arm is played. One passed over is named with its reason, and the next in the list takes its place and its player. If the list runs out, the plan stops and says so.
- **The reference build's jar for all,** the worlds and the plays, its hash recorded. Not on a build with F-32b2, until the record is emptied too (see the last section). `strategist=off; voice=off; lessons=on; atlas=on; cap=24`.
- **No half is read before all 24 are done.**

## The measure

**Game ticks from the start to the first ore mined of the kind it had turned back for:** its `native_break COMPLETED [Mine iron ore …]` or the same for diamond. Not within 12,000 counts as 12,000. In e40c22 the median was about 2,000 ticks from the first turning back, and 27 of 29 had it within 12,000.

**A play with no closing line is a failure,** and its pair counts as one where memory was not quicker. Plays judged must equal plays started. A tie counts the same.

**Prediction:** the kept copy is quicker in 10 or more of 12.

| Kept copy quicker in | What it says |
| --- | --- |
| 10 to 12 of 12 | Memory helps here. By chance alone: 2% |
| 7 to 9 | Not settled |
| 3 to 6 | Against: no help seen where it should be easiest to see |
| 0 to 2 | Against: memory does harm here |

**It can miss a real help.** If the kept copy were truly quicker in 9 of 10 worlds, this would say so 89% of the time; in 8 of 10, 56%; in 7 of 10, 25%.

**First, was memory used at all?** The kept copy should say "Back to where it saw" within 1,200 ticks and the emptied one should not name that place before it has seen it again. If fewer than 10 of the 12 kept copies do, the pilot has tested nothing and says that, whatever the table gives.

## Harms, beside the measure

Given for both arms, world by world, whatever the measure says:

- **Deaths.**
- **Stuck ticks,** as the scoreboard counts them.
- **A walk for nothing:** the kept copy came within 6 blocks of the place it remembered and mined no such ore within 8 blocks of it. The game has no line for "it was gone", so this is read from where it stood and what it mined, and an ore hidden from view counts too.

How far off the ore was is written down as well, without a claim.

## To be said with the result

- **This is memory's best case, not its average.** Every world is kept at a moment when a memory is being called on, and the memory was right when it was formed.
- **Nothing about learning.** It tests whether a memory, kept, is used to effect.
- Games started against games read, for the worlds and for the plays.

## What stays in both arms

- **Where it stands.** The kept moment has it in or near the cave it saw the ore from. The emptied copy can find the ore again by looking about. This works against the prediction, and is why ore nearer than 24 blocks isn't taken.
- **Its pack, health and hunger,** and the world with every tunnel it dug, which can lead it back.
- **Its other small files:** its portals, beds and the like (`*.json`), its peers and how it gets on with them. And what it learned from its mishaps (`model-context`). In the one kept world I opened, none held an ore's place.
- **`companions.sqlite`.** The atlas is also written there, place by place (F-32b1). **That is the same knowledge, but there is no road back from it today:** the start reads the file, and the record is read only for what a player says aloud, with voice off here. **F-32b2 would open that road.** If it is in the build, this tool no longer empties a memory, and the pilot must not run until the record is emptied too.

**Lost in both:** the goal (given again), the plan's timers, and the tables, furnaces and chests it knew, which the atlas doesn't keep. So neither arm is a player that never restarted.
