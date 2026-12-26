# F-25c4gc — Badly hurt with nothing to eat, it goes up by its own stair and shuts it behind

Date: 2026-12-26
Agent / branch: Claude, CI SPEED (claude/ci-speed-1226-hungry-climb), at the lead's word; found by COMMS (`zombies-t74.md`, claude/zombies-t74-1226)
Build: none; a read of thirty games, no code
Status: open (the read is done and speaks against the rule as asked; the lead decides what comes of it)

## The rule asked about

On the errand "hurt and out of food", below ground, with a pickaxe that lasts the height and blocks to spare: its own stair first, begun where it stands and shut behind it, and the walk back only if no stair can be begun. If fewer than half of the errand's deaths were on the walk back, the rule is a different one.

## What was read

Main-t72c (51928218500), main-t73 (51958795321) and main-t74 (51981105459), ten games each: every death by any killer whose errand was "hurt and out of food", before its last threat began or at its end. 79 of 301 deaths. Each with its replay, for what it carried: [deaths.csv](eval/hungry-climb/deaths.csv), by the [scripts](eval/hungry-climb/scripts), which need COMMS' `tl.py` and `sel.py`.

## 1. Where they were when the last threat began

| | main-t72c | main-t73 | main-t74 | All |
|---|---|---|---|---|
| **Walking back** | 3 | 8 | 13 | **24** |
| In its own cut | 2 | 2 | 7 | 11 |
| On top, looking for animals | 17 | 11 | 8 | 36 |
| At other work, the errand begun later | 3 | 2 | 3 | 8 |
| All | 25 | 23 | 31 | 79 |

- **Fewer than half were on the walk:** 24 of 79, and 13 of 31 in main-t74. Counted at any moment from the threat's start to the last errand step, 31 of 79.
- **On the climb alone, the walk is the larger part:** 24 of 35.
- **By killer, all 79:** skeletons 30, zombies 28 and a zombie villager, creepers 7, falls 8, spiders 3, a witch 1, a wall 1.

**The rule would have reached 2 of the 24 walkers.** 18 had no pickaxe at all, and 4 had one too worn for the height (three uses a block). Of the 2:

- **202 Kindred 196009 (main-t74)** was on its own stair already and dug from Y 18 to 28. The stair opened into a cave. There the errand and a walk to gravel, "on the way, for what comes later", took turns for some 150 ticks at 3 health. It turned to the walk back 9 ticks before the skeleton.
- **404 Kindred 287916 (main-t72c)** had 3 blocks to shut anything with.

That is how main is built: "its own way back" (F-25c6k16) is given only to a player without a pickaxe that lasts. With one, the stair already comes first unless the walk is at most three steps for each block of height.

## 2. Stair against walk

Measured over all climbs for food in the thirty games:

| | Hours | Ticks for each block of height, all | Median of the stretches that rose 4 or more |
|---|---|---|---|
| Stair with a pickaxe | 4.7 | 50 | 63 |
| Stair by hand | 8.6 | 436 | 351 |
| Walk back | 1.9 | 96 | 13 |

The all-in figure holds every stop and turn; the median only what went well. Ticks between two known ones are reckoned by lines. A walk's stretch is often short, so its median is rough.

- **For their median height, 27 blocks where it is known, a pickaxe's stair is about 1,350 to 1,700 ticks,** a walk that goes well about 350. Its wear is about 80 uses; a new stone pickaxe has 131.
- **By hand it is about 9,500 to 11,800 ticks.** For the 18 without a pickaxe the stair is no answer.
- The walkers had walked 0 to 3,854 ticks on the errand before the threat, the median 333.

## 3. What open rules hold

- **F-25c6k35** (two or more at once, by its dig): 3 of the 24 walkers and 2 of the 11 in their cut had two or more within 8.
- **F-25c6k30** (stopped to fight and given no fight): none of the 35 on the climb had five or more such stops in its last threat.
- **F-25c6k36** (the night's dig): 2 of the 79 died by night. The errand is not given at night.
- **F-25c4fz** (makes a pickaxe from its pack first) holds only on the way to the portal, not on this errand.

**[F-22c207](F-22c207.md)** (the stair and the walk back take turns) is another fault: 8 of the 79 had such a climb in their last 1,200 ticks, and the 5 walkers among them had no pickaxe.

## What might be a rule instead

None is built, staged or shown to save anyone.

| | Reaches, of 79 | What is not known |
|---|---|---|
| **a. No pickaxe held, a stone one's makings in the pack: make it before the climb** (F-25c4fz's own steps, asked on this errand too) | 10, of 41 without a pickaxe; 6 of them walkers | Whether the makings were there for long, and a table's room |
| **b. Its cut shut behind it,** dug by pickaxe or by hand | at most 9: of the 11 in their cut, those with 16 blocks or more. 8 of the 11 died to zombies | From which side the mob came |
| **c. The search on top** | 36, the largest group. 20 are seed 404 and 10 seed 707 | What a careful player would do there |

The turns taken by the gravel in 202 Kindred's climb are a fault of their own: other work takes the turn between two steps of the errand 1,801 times in the thirty games, 706 of them "inventory full" or going for something needed later. Whether that costs lives is not shown: only this one death was read so.

## What this can't tell

- The step is the last one that was not a fight's, before a threat with no gap over 300 ticks. A script sorted them; two were read line by line.
- What a player carried is from its death's replay. A pickaxe that broke earlier on the same errand does not show.
- Hours on the errand with and without a pickaxe are not in the log, so the 41 of 79 has nothing to be set against.
