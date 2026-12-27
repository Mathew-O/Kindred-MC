# F-25c4gu — Hurt, with nothing to eat, it meets what kills it in caves it walks

Date: 2026-12-27
Agent / branch: Claude (REFACTOR), at the lead's word; the largest group in [the read of 161 deaths](https://github.com/Mathew-O/Kindred-MC/pull/1078) that nothing reaches
Status: read, the mark met (17 of 29 for 15); outline with the lead, no code

## The question

29 deaths in the Overworld in main-t76 (17) and e40c15 (12): already under 10 health, nothing to eat, too hungry to heal. Where did each meet what killed it? Mark, set before the read: 15 of 29 in a or b.

| | Where | Deaths |
|---|---|---|
| **a** | below ground, in a cave or passage it walked | **16** |
| **b** | on the surface by night | **1** |
| c | on the surface by day | 4 |
| d | in its own dig, or shut in | 2 |
| e | by its own fall (5), or in a wall (1) | 6 |

**17 of 29: met, but not by much.** Four of the 16 (\*) can be read otherwise; without them it is 13.

- main-t76 606 Kindred: first met a zombie in its own way back, and was shot in a cave 2,300 ticks later.
- e40c15 31102026 Kindred: ran from a creeper on the surface into the cave where a skeleton shot it.
- e40c15 505 Sol: jumped out of its own dig, fell into a cave with a spider, a zombie and a skeleton.
- e40c15 707 Kindred: in passages near the top, by day.

## How read

From the consoles, each death by hand: the goals and lines of its last trouble (`ticks_of_trouble` in #1078's table), whether the player had dug the cell it met the mob in, and the cell it stood in then. [The 29](f25c4gu/gu29.py), [their last minute](f25c4gu/traces.py).
"Under 10 for": from the first line that tells a health under 10, with none of 10 or more after it, to the start of the last trouble. Where no line tells it, from the start of its search for food. Health is told only in fights and when hurt, so 0.0 means it was not told sooner.

| Run, player, tick | Killed by | Where | Under 10 for, min | Mostly doing meanwhile | Doing as it met it | Pickaxe |
|---|---|---|---|---|---|---|
| main-t76 101 Echo 13168 | Skeleton | a | 1.6 | climb for food 0.8; Walk to iron ore 0.2 | to iron ore, down a passage | yes |
| main-t76 20261030 Kindred 181588 | Creeper | a | 2.9 | climb for food, back 0.7; climb for food, step up 0.6 | climbing for food, its dig out into a cave | yes |
| main-t76 20261030 Sol 131252 | Creeper | a | 54.6 | climb for food 18.8; Wait for daylight 18.0 | cutting through for animals, down into a cave | no |
| main-t76 20261030 Echo 251044 | Skeleton | a | 0.0 | Fight creeper 0.0 | climbing for food, its dig out into a cave | yes |
| main-t76 31102026 Kindred 68321 | Zombie | a | not told | – | mining iron, then its shelter left | yes |
| main-t76 404 Sol 237169 | Skeleton | a | 3.5 | Walk to the portal 1.4; Climb to find another way 1.3 | going elsewhere, down to Y -5 | no |
| main-t76 505 Sol 165969 | Zombie | a | 17.5 | climb for food 3.5; Get out of the water: to dry ground 3.5 | sinking in water to a flooded cave | no |
| main-t76 606 Kindred 283819 | Skeleton | a* | 0.4 | climb for food, own way back 0.3; climb for food 0.1 | walking its own way back up | yes |
| main-t76 707 Kindred 94778 | Skeleton | a | 8.8 | waiting for a feasible step 8.4; try elsewhere 0.1 | standing with no step to take | yes |
| main-t76 8675309 Kindred 169042 | Skeleton | a | 9.9 | Branch mine for lava 6.4; Dig down toward lava 1.2 | climbing for food by hand | yes |
| e40c15 202 Echo 148737 | Zombie | a | 0.8 | climb for food, own way back 0.5; heal before going on 0.1 | going elsewhere | yes |
| e40c15 20261030 Echo 96344 | Zombie | a | 12.6 | Branch mine for iron 3.4; Back to where it saw iron ore 1.8 | smelting, in a cave | no |
| e40c15 31102026 Kindred 179227 | Skeleton | a* | 6.0 | Explore west for animals 1.3; Explore east for animals 1.2 | exploring for animals, then into a cave from a creeper | no |
| e40c15 505 Sol 41312 | Skeleton | a* | 9.4 | Get out of the water: to dry ground 4.4; Tunnel past liquid toward lava 0.8 | jumped from its dig into a cave | no |
| e40c15 707 Kindred 288108 | Skeleton | a* | 33.1 | Gather logs for sticks 18.3; climb for food 6.6 | walking its own way back | no |
| e40c15 8675309 Sol 110588 | Zombie | a | 0.6 | heal before going on 0.2; Back off from creeper 0.1 | climbing for food | yes |
| main-t76 707 Echo 140604 | Phantom | b | not told | – | digging in, in the water | yes |
| main-t76 20261030 Kindred 167437 | Zombie | c | 56.8 | climb for food 11.1; Wait for daylight 8.6 | exploring for animals | no |
| main-t76 707 Sol 215979 | Zombie | c | 36.2 | Wait for daylight 16.9; Explore east for animals 3.1 | cutting through for animals | no |
| e40c15 20261030 Kindred 257772 | Zombie | c | 0.4 | climb for food 0.2; Cut through north for animals 0.2 | exploring for animals | yes |
| e40c15 303 Sol 203369 | Iron Golem | c | 25.8 | climb for food 22.1; Room for its bed 0.9 | hunting a pig | no |
| main-t76 404 Sol 186568 | Skeleton | d | 2.6 | Hole up: recover behind the wall 1.8; Climb to find another way 0.3 | climbing out by its own dig, into a cave | yes |
| main-t76 505 Sol 16637 | Zombie | d | 2.8 | Hole up: recover behind the wall 1.4; Tunnel past liquid toward iron 0.7 | its own tunnel for iron, open behind | yes |
| main-t76 707 Echo 196421 | hit the ground too hard | e | 20.4 | Wait for daylight 6.6; Back to where it saw animals 3.8 | exploring | yes |
| main-t76 8675309 Sol 75503 | fell from a high place | e | 0.9 | Explore the cave toward lava 0.2; Dig down toward lava: step down 0.1 | exploring a cave toward lava | no |
| e40c15 20261030 Echo 55283 | hit the ground too hard | e | 4.5 | climb for food 3.6; climb for food, step up 0.7 | exploring | no |
| e40c15 20261030 Echo 197059 | hit the ground too hard | e | 16.5 | Gather logs for sticks 11.9; Hole up: recover behind the wall 1.8 | exploring | no |
| e40c15 404 Echo 89569 | suffocated in a wall | e | 3.3 | Hole up: recover behind the wall 1.9; Tunnel past liquid toward iron 0.5 | its own tunnel, sand came down | yes |
| e40c15 505 Sol 76089 | hit the ground too hard | e | 0.0 | Fight zombie 0.0 | running from a creeper | yes |

## What it shows

- **Most were not climbing by a dig of their own.** Of the 17, three broke out of their own staircase into a cave (two in main-t76, one in e40c15). Ten were walking, mining, smelting, climbing by hand or looking for animals in one; one stood, one sank, one fell, and one was digging in for the night at the water's edge (b).
- **It works on while badly hurt:** main-t76 101 Echo went back down for iron at 3 health; e40c15 20261030 Echo mined, walked to ore and smelted through most of 12 minutes.
- **Seven of the 16 below ground had no pickaxe.** By hand a block of stone takes some 440 ticks (F-25c4gh's page).
- By day on top it is 4, and 3 of the 5 falls were up there too: that is 7 lost up where the food is.

## Outline

1. **Whom:** in the Overworld, under 10 health, nothing to eat, food under 18, below ground, no mob in reach.
2. **No work below:** no mining, smelting, walk to ore or "try elsewhere" along a cave. Its one errand is up, for food.
3. **Up by its own dig,** the cell behind it shut with a block it carries. Where the dig opens into a cave, that cell is shut again and the dig goes on beside it. The way it came is walked only where it is its own dig, still shut.
4. **At night it waits shut in below the top,** as it does now by night.
5. **Not for:** a player in water, or one with no pickaxe and more than some ten blocks to go; that one walks, as now.

**What it could reach:** of the 17 perhaps five: with a pickaxe, dry, and walking or working in a cave (main-t76 101 Echo, 31102026 Kindred, 606 Kindred, 8675309 Kindred; e40c15 202 Echo). With rule 3's shut cell perhaps three more (main-t76 20261030 Kindred and Echo; e40c15 8675309 Sol).
**What it can't promise:** they come up as hurt and as hungry. In F-25c4gh's count of thirty games 27 of 55 such lives ate again after getting away.

**It touches** F-25c4gh (rests), F-25c6k35 (back into the dig) and F-25c4gc's rule a (the way on from behind a wall). It should come after the last.
