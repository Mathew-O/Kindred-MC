# F-25c4hi: just out of a fight, it looks for animals back toward the mob (a count; no code)

Date: 2026-12-27
Agent / branch: Claude, CI SPEED (claude/f25c6p19-no-drop-hurt-1227), at the lead's word; from [F-25c6p19](F-25c6p19.md)'s staged plays
Build: none; e40c16's arms A and B and e40c17 read, thirty games
Status: resting, by the lead's mark: one death known after such a look, three at the very most

## What was seen

In F-25c6p19's CHASED, on level stone, a player hurt and chased by a zombie looks for animals in one of four directions after its back-off. Toward the zombie it was hit every time, 33 of 33 over the 120 trial and counted plays of both sides; the other ways never, 0 of 87. The look takes no account of the mob.

## In thirty games

Every first look for animals, logs or water by a direction, begun within 200 ticks of a back-off or a fight with the mob still alive: 356. In 74 the fight had ended with the mob beaten or gone; in 63 the mob's place isn't known. **219 are judged.**

| The look's heading | Looks | Hit again within 200 ticks | Dead within 400, lives |
|---|---|---|---|
| Within 45 degrees of the mob | 63 (29%; chance gives 25) | 3 (5%) | **1** (1.6 in a hundred) |
| Any other | 156 | 8 (5%) | 6 (3.8 in a hundred) |

- Under 10 health alone it is the same: 54 looks and 1 death toward, 124 and 6 any other.
- Two more died within 400 ticks of a look with the mob's place not known. Were both toward it, that is 3.
- **The lead's mark, set before the count:** 4 deaths or more after a look toward the mob and at least twice the others' rate, an outline. It isn't met, and can't be by the unknown ones. **The row rests.**

## Why the staged plays look so much worse

There the ground is level and open, the zombie 5 to 18 off and in plain sight. In the games the mob was mostly farther off or behind rock, or a shooter. That is a reading of it, not measured.

## How it was read

- The mob's place is from the fight's recording where one is within 200 ticks (67 looks); else from the way the player backed off, the mob taken to lie the other way (152). By the recordings alone: 18 toward, no death; 49 any other, one.
- "Hit" is a line that tells one, health lower by 1 or more, or a death by a mob. Health is told only now and then, so hits are too few on both sides alike.
- Script: [look.py](eval/looks-back/look.py); it needs COMMS' `tl.py`, `cube.py` of F-25c6p18 and the games' artifacts.
