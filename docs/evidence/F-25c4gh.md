# F-25c4gh — Badly hurt with nothing to eat by day, it may shut itself in from a mob

Date: 2026-12-26
Agent / branch: Claude, CI SPEED (claude/deaths-left-t74-1226), at the lead's word; from [the read of main-t74's 98 deaths](eval/deaths-left/README.md)
Build: read on main `567aef3e` and F-25c6k35's branch `c3636014`; the change is on the latter
Status: open (built on F-25c6k35's branch, claude/f25c4gh-shut-in-hungry-1226, not counted; the first plays show no gain in the recorded deaths; **rests** at the lead's word till F-25c4gc has its ten full games, WALKER its one case)

## The cause

**Its shelter is switched off for exactly these players.** `PortalRunCampaign.holeUp` returns at once for one under 10 health with nothing to eat and food under 18, by day: waiting behind a wall heals nothing, so it is to climb out for food (live run 70 waited sixteen minutes at four health). It does not ask whether a mob is after it.

What follows:
1. No wall, however many blocks it carries.
2. `defend` under 6 health backs off first, walking, and takes cover only when there is no way to back off. Then it fights.
3. **Its narrow place is never noted either.** `snug` is written further down in the same method. F-25c6k35 goes by `snug`, so it does not act for such a player, with one mob or with five. Of the 20 deaths counted for F-25c6k35 up to six are such players, each once it was under 10 health. A place noted earlier, while still well, would count if it lay within five steps; that was not looked for.

By night the return does not apply. All nine were by day.

## The nine, one by one

Ways open are counted by the plan's own measure (`openings`; it can shut four or fewer) on the ground kept at the death, where the last trouble began and in the ten seconds before.

| Death, main-t74 | Health | Where | Ways open: before, then | The mob when first told |
|---|---|---|---|---|
| 707 Sol 29323 | 7.4 | **in its own stair** | 4, 4 | 1.5 off |
| 8675309 Sol 196182 | 5.5 | **at the top of its own stair** | 5, 6; 3 on its way back down | not told |
| 606 Kindred 215385 | 3.7 | **just out of its own stair, in a cave** | 4, 9 | 14.3 off, after it |
| 20261030 Echo 266679 | 2.0 | **beside its own cut, by hand** | 4, 7 | not told |
| 31102026 Sol 174882 | 1.4 | a narrow way it walked | 9, 4 | 5.3 off, after it |
| 606 Echo 176656 | 2.8 | a narrow way it walked | 4, 4 | 3.9 off, then on it |
| 303 Echo 162759 | 6.4 | an open cave | 6, 8 | 23.1 off, after it |
| 606 Kindred 80033 | 0.3 | an open cave | 9, 9 | 13.8 off |
| 707 Kindred 274944 | 0.4 | on top, looking for animals | not known, 7 to 9 after | 2.5 off |

- **In or beside its own cut: 4 of 9.** Two more in a narrow way. So six stood where it could be shut, or a few steps from there.
- **F-25c6k35 would not have acted in them as it stands,** as the code reads, for want of `snug`; not played. It needs no second mob for that: by its code one on foot is enough to go back into the dig.
- In two of the six the mob was within four blocks when first told. Past 2.5 blocks the wall is still tried; nearer, or just hit, main fights, and that stays.

**So it is not one condition more on F-25c6k35 but one condition less in `holeUp`,** and F-25c6k35 then works for these players too.

## Outline

1. **In `holeUp`, the return for the hurt and hungry by day holds only while no mob on foot is after it.** With one after it, it does what any outmatched player does below ground: back into its dig, seal, by F-25c6k35's steps.
2. **Its narrow place is noted before that return,** as for anyone.
3. **The end: it goes on up from behind its wall.** A zombie that cannot see it lets it go after some three seconds by the game's own rule, and with none after it the return holds again: the errand has its turn, and does not wait. Only the wall must not be opened toward the mob: for 600 ticks no walk through its own seal, its stair instead, by pickaxe or by hand.
   - *Not struck through a gap:* one cell of wall leaves the player in the zombie's reach too, and a deeper dig takes the time it hasn't got.
   - *Not dug away on the level:* that is what main does after a minute walled in. The stair goes where it wants to be.
4. **One line once a spell.**

**Left as they are:** a mob in reach (fought), creepers and shooters, five ways open or more, on top, the night.

**It rests on two others.** F-25c6k35 for the dig, not on main yet. F-25c4gc's rule a for the way on: by hand a block takes some 440 ticks, with a pickaxe 50.

## What becomes of it afterwards

Thirty games (main-t72c, t73, t74): on this errand at 8 health or less, a mob met with at most one within eight, 123 times.

| | |
|---|---|
| Dead within 600 ticks | 27 |
| Got away | 96 |
| ... and ate later in that life | **36**, half of them within 1.4 minutes |
| ... and never ate again: died | 56, half of them within 6.2 minutes |
| ... the game ended first | 4 |

By lives, 27 of 55 that got away at least once ate again. After that meal half died within 11.5 minutes, 8 of the 36 meals led to the end of the game alive.

**So of the nine perhaps three or four would have eaten.** The rest would mostly have died some minutes later of the same thing. It is worth doing for its size, one condition, and it is no answer to the group.

## Cases, STAGED, with bars to be agreed

| Case | Ground | Bar |
|---|---|---|
| CLIMBER | its own stair in rock, 10 under the sky; 4 health, food 14, nothing to eat, a stone pickaxe, 64 cobblestone; a zombie after it from 8 below | main dead within 1,200 ticks in at least 7 of 10; with it alive and 3 blocks higher at 1,200, 40 of 40 |
| WALKER | a way one wide, no pickaxe, the same zombie | main dead in at least 7 of 10; with it alive at 1,200, 40 of 40 |
| NOBODY (guard) | CLIMBER with no zombie | never shuts itself in, climbs as on main, 40 of 40: live run 70 |
| ON IT (guard) | the zombie in reach as it begins | no more deaths than main at one-sided p of 0.05, 40 a side |
| FOOD ABOVE | CLIMBER with a cow by the top | told: how many eat within 3,600 ticks, both sides |

Then the classes three times and one gate. On the ladder: the nine's kind in ten games, and how many ate.

## Built, and the first plays (not counted)

As outlined, in `holeUp`, and one thing more: **its own way back does not lead through the wall for 600 ticks.** `wayBack` opened it again by hand at once, and let the zombie in (WALKER, first play). `retrace` and the stair already leave such a wall standing.

**Staged, `NativeShutInHungryGameTests`.** "Main" is F-25c6k35's branch without the change.

| Case | Main | With it |
|---|---|---|
| WALKER | dead in 3 of 4 | alive in 4 of 4, one of them before the mend above |
| CLIMBER, the zombie from below, then restaged with it in a cave before it | **alive in 4 of 4**, 11 blocks up | alive in 4 of 4, 8 to 11 up |
| NOBODY | climbs out, no hole-up step, 4 of 4 | the same, 4 of 4 |
| ON IT, restaged with CLIMBER | alive in 3 of 3; dead in 1 of 1 before | alive in 3 of 3; dead in 1 of 1 before |

**CLIMBER's bar, main dead in 7 of 10, can't be met on either ground.** With a pickaxe main backs off down its stair or takes cover, loses the zombie and climbs. The change costs it up to three blocks of height in the minute.

**The nine recorded deaths, ten plays a side in turns:** dead 12 of 90 with it, 15 of 90 without. One-sided p for fewer is 0.30.

| Death | With | Without |
|---|---|---|
| 20261030 Echo 266679 | 0 | 2 |
| 303 Echo 162759 | 4 | 3 |
| 31102026 Sol 174882 | 7 | 7 |
| 606 Kindred 80033 | 0 | 2 |
| 606 Kindred 215385 | 1 | 0 |
| 8675309 Sol 196182 | 0 | 1 |
| 606 Echo 176656, 707 Kindred 274944, 707 Sol 29323 | 0 | 0 |

- **Main lives through most of them,** so there is little to gain there: 75 of 90. Three of the nine nobody ever died in.
- The rule was reached: its line came in 80 of the 90 plays, in 606 Kindred 215385 only once.
- It often seals one block and backs off, and seals the next, down its own stair (606 Echo).
- These replays have no way in, no narrow place noted before, and some no rock over them (F-27a23). Some light analysis ran beside the first rounds.

**So far the change is shown to do what it says, and to help only a player with no pickaxe in a narrow way.**

## e40c17's ten games (27 December): no more than before

Of 70 deaths 14 were by day, under cover, unfed, under 10 health at some time, and by a mob on foot. Read one by one:

- **It would reach 4:** 101 Kindred 199181, 20261030 Sol 249024, 505 Kindred 260526, 606 Echo 145892. The first two had no pickaxe.
- **Perhaps 3 more:** 202 Sol 140615 (no replay, its pack not known), 404 Sol 168875 (beside water), 505 Kindred 227163 (three zombies).
- **Not the other 7:** too well till the last seconds, too few blocks, a creeper with it, or the mob on it at once.

4 to 7 of 70, against 9 of 98 in main-t74. **It rests, at the lead's word, till F-25c4gc has its ten full games.** It also stands on F-25c6k35.

## What this can't tell

- The ground is as it was at the death. What was dug or placed in the last seconds counts.
- "Got away" is alive 600 ticks later; a second meeting after that is counted again.
- That a wall would have been finished in time was not played.
