# F-25c4es — A safety step given over and over to no effect is time stuck

Date: 2026-12-23
Agent / branch: Claude (LOOPS) / `claude/f25c4es-no-effect-1223`, stacked on F-25c4er (`claude/f25c4er-unreached-foe-1222`) and the three water changes (`claude/water-three-1222` at `f2554d509`)
Status: in progress. Counted, every bar met; its gate waits until F-25c4er and the water changes are on main.

## The gap

The watchdog counts no time in a fight, a back-off, cover or a way out of the water, however often the step is given, and the rescue's minute stands still with it. In e40c13
(ten seeds, main `2fc0e752`), a stretch being one such step ended five times or more running, for a minute or more, its waits and rests left out:

| Step | Minutes |
| --- | --- |
| "Get out of the water: to dry ground" (606 Sol 125 and 95, 707 Kindred 52 and 36, others) | 390 |
| "Fight creeper" (8675309 Sol, and 303 Sol's 4) | 200 |
| "Back off from spider" (101 Echo) | 15 |
| **In all, 24 stretches** | **604** |

e40c12r has 5 such stretches, 43 minutes. Times are read between the console's dated lines, so to some seconds. An earlier count of mine gave 25 stretches and 605 minutes; it took in one more by rounding.

**What the stuck figure becomes: e40c13 counted this way is about 1,846 minutes,** its official 1,242 and these 604. No watchdog line falls within the 24 stretches, so nothing is taken off for overlap.
`tools/eval/missed_stuck.py` starts at 20 minutes and finds 538 in 5 stays. **The first batch with this in it must say so in its card:** its official figure is not to be set against an earlier one, only official plus missed.

Most of the 604 should go by the two changes this is stacked on. This is for the step nobody has thought of yet.

## What changes

- **A safety step has no effect** when it ends with the player within two blocks of where the row began, no hit landed either way, nothing placed, broken, taken or won, and no more health than before.
- **Five of those running, and the time in such steps counts as time stuck,** for the watchdog's spell and the rescue's minute, until one has an effect. It is said once (F-25c4es).
- **No threshold moves.** A spell is still three minutes and a rescue is still wanted after one, once a spell, by the code as it was.
- **Waits and rests** (daylight, healing, behind a wall) neither count nor end a row; nor does work that came to nothing, whose time is counted already. Waiting afloat with no way out does count.
- **In danger** (hurt in the last five seconds, in lava, alight, or air under half) the time counts and its safety step still goes first.
- **Its move elsewhere is not stopped by the mobs the row was about,** and by no others (the lead's): the foe of each of its fights, the hunters of its back-offs, by id, forgotten when the row ends. Stopped by them it would
  only be given out and stopped by turns. Any other mob stops it as on any walk and is fought; so does danger, or a lit fuse on one of them. A row in the water has none.
- **Beside F-25c4eo:** its limit (three refused walks) comes first, and the step it then gives, a block laid or a bank dug, is an effect, so the row starts again. Both do not act on one stretch.

**One change from the outline:** air gained is not an effect. A body afloat bobs under and up, its air falling and coming back each time, so it would have ended every row in the water.

**Limits:** a player going to and fro between two places more than two blocks apart never makes a row, and neither does one a current carries.
One that fights one new mob after another, each to no effect, is never counted: each fight is about a mob the row was not.

Files: core `survival/NoEffect` (new); adapter `PortalRunCampaign` (`stepsToNoEffect`, `uncounted`, `aboutAnother`, `passedOver`, `inDanger`, `nextTask`, `legHeadway`, `stopFor`; `planForTest`, for fixtures).

## Criteria, before any count

`NativeNoEffectGameTests`, STAGED: a lit obsidian hall, the player unhurt; **the plan's own step replaced by the case's** (`planForTest`) while it is within two blocks of where it began. Everything after the plan is as in play. A back-off that
"arrives" where it stands was tried first from the ground alone (a zombie behind bars, the player unarmed): there the walk was refused, not done, and main counted that time in part, so it showed nothing. Main is measured on
`claude/f25c4es-main-1223`: the two changes this stands on, the case and the hook.

| Case | Passes when | Main ×10 | Branch ×20 |
| --- | --- | --- | --- |
| `backingOffToWhereItStandsOverAndOverCountsAsStuck` | a spell counted and the player over four blocks away, in 2,000 ticks, the watchdog's clock at 600 | at least 7 fail | at least 19 pass |
| `stuckSoItWantsOneRescueAndNoMore` | exactly one rescue wanted in 2,000 ticks | at least 7 fail | at least 19 pass |
| `hurtMeanwhileItsSafetyStepStillGoesFirst` | hurt every 60 ticks, no move elsewhere given out | at least 9 pass (a control) | at least 19 pass |
| `restingToHealIsNotStuckHoweverLong` | "Rest to heal" over and over, no spell | at least 9 pass (a control) | at least 19 pass |
| `onItsWayElsewhereAnotherMobIsStillFought` | the move elsewhere under way, a zombie new to it comes from the side: its blow lands first (the lead's guard) | at least 9 pass | at least 19 pass |

In the last case main never counts the back-offs, so after 900 ticks the plan gives nothing instead, which main does count.

Then the watchdog, rescue, water and fight classes ×3, and one gate, once F-25c4er and the water changes are on main (the lead's). In the gate, stuck spells and rescues are expected to go up; deaths are read first.

## Seen so far (not counted)

2026-12-23, local, on the code as it now stands. The branch passes all five in 2 of 2 runs: the spell at 633 and 635 ticks, one rescue wanted, no move while hurt, no spell at rest, the player's blow first. Main fails the first two in 2 of 2
and passes the three controls. `NoEffectTest` passes, 4 of 4.

## The count (run 51223323763, on GitHub's runners)

`040f022e9` against `bc030fa0b` (what it stands on, with the case and the hook).

| Case | Main ×10 | Branch ×20 | Bar |
| --- | --- | --- | --- |
| `backingOffToWhereItStandsOverAndOverCountsAsStuck` | 0 pass | 20 | met |
| `stuckSoItWantsOneRescueAndNoMore` | 0 pass | 20 | met |
| `hurtMeanwhileItsSafetyStepStillGoesFirst` | 10 | 20 | met |
| `restingToHealIsNotStuckHoweverLong` | 10 | 20 | met |
| `onItsWayElsewhereAnotherMobIsStillFought` | 10 | 20 | met |
| The 43 watchdog, rescue, water and fight classes ×3 | not run | 717 of 717 (239 tests) | met |

On main the player was given some 1,300 back-offs over 2,797 ticks with no spell counted and no rescue wanted. Main (train 62) was merged in after this count, with F-25c4er's branch.

## What held players in e40c14 (read only, 2026-12-23)

From the ten consoles of `7e487ead` (run 51222108962) and the kept worlds of 505, 404, 606, 707, 8675309 and 20261030. None of it is this change's
result. It's here because it says what the stuck minutes are made of.

### Walks held in one place
Ten or more "no progress" counts at one x and z, no two more than 2,400 ticks apart: **33 places, 388 minutes.** The cause is read from the
kept world's blocks round the cell and the walk's target. A kept world is the game's end, not the moment.

| Cause | Places | Minutes |
|---|---|---|
| **waterfall**: it floats up a one-wide column of falling water, its target below it or beside it | 19 | 252 |
| **pool**: 505 Sol, a level leg one under the water, under its own shelter's cobblestone | 2 | 89 |
| **lake**: 404 Kindred and Echo, afloat over a lake, the portal under its bed | 4 | 31 |
| **still water**, not read further | 4 | 13 |
| **not read** | 4 | 4 |

So water is all but four of the 388 minutes, and falls alone are about two thirds. F-25c4eo is the row for falls.

| Seed | Player | Cell (x, z) | Y | From tick | Minutes | Counts | Cause |
|---|---|---|---|---|---|---|---|
| 505 | Sol | -82, 35 | 62 | 161,173 | 81.2 | 2,070 | pool |
| 8675309 | Sol | 27, 65 | 45-46 | 188,053 | 74.2 | 935 | waterfall (staged, F-25c4eo) |
| 606 | Kindred | 280, -8 | 12 | 209,340 | 65.6 | 1,791 | waterfall (staged, F-25c4eo) |
| 404 | Sol | 147, 9 | 42-43 | 258,223 | 24.7 | 607 | waterfall (staged, F-25c4eo) |
| 505 | Kindred | 23, -45 | 55 | 226,276 | 20.3 | 260 | waterfall |
| 8675309 | Kindred | 27, 65 | 46-47 | 164,435 | 19.7 | 484 | waterfall, Sol's |
| 8675309 | Kindred | 72, 238 | 4-5 | 44,541 | 13.4 | 135 | waterfall |
| 505 | Kindred | 10, -33 | 40-41 | 194,816 | 10.2 | 70 | waterfall |
| 404 | Kindred | -48, -123 | 61-62 | 111,826 | 9.2 | 119 | lake |
| 404 | Kindred | -47, -122 | 61-62 | 111,826 | 8.0 | 60 | lake |
| 404 | Echo | -48, -123 | 61-62 | 112,117 | 7.7 | 85 | lake |
| 505 | Sol | -81, 34 | 61-62 | 151,968 | 7.5 | 100 | pool |
| 404 | Echo | -47, -122 | 61-62 | 113,857 | 6.0 | 50 | lake |
| 707 | Kindred | -14, 63 | 69-70 | 109,300 | 5.0 | 55 | waterfall |
| 404 | Sol | 147, 10 | 43-44 | 252,431 | 4.7 | 130 | waterfall, the staged one's shaft |
| 20261030 | Sol | 142, 21 | 58 | 221,038 | 4.6 | 40 | still water |
| 707 | Kindred | 43, 69 | 62 | 271,132 | 3.9 | 45 | still water |
| 505 | Kindred | 14, -64 | 54-55 | 68,739 | 2.9 | 15 | still water |
| 404 | Echo | 17, -40 | 16-17 | 225,568 | 2.6 | 13 | waterfall |
| 505 | Kindred | 10, -33 | 40-41 | 217,533 | 2.5 | 15 | waterfall |
| 505 | Kindred | -2, -33 | 44-45 | 9,289 | 1.7 | 20 | waterfall |
| 31102026 | Kindred | 117, 77 | 15 | 271,610 | 1.6 | 19 | not read |
| 505 | Kindred | 10, -33 | 40-42 | 223,456 | 1.5 | 12 | waterfall |
| 707 | Sol | -14, 63 | 70 | 106,090 | 1.5 | 20 | waterfall |
| 404 | Echo | 24, -51 | 45-46 | 221,607 | 1.3 | 15 | waterfall |
| 505 | Echo | -76, -3 | 61 | 115,480 | 1.1 | 20 | still water |
| 404 | Echo | 24, -51 | 45-46 | 24,281 | 1.1 | 15 | waterfall |
| 404 | Echo | 17, -40 | 16-17 | 147,850 | 0.9 | 11 | waterfall |
| 404 | Echo | 20, -42 | 26 | 279,102 | 0.9 | 25 | not read |
| 404 | Kindred | 95, -81 | 59 | 84,251 | 0.8 | 20 | not read |
| 505 | Kindred | -2, -33 | 45 | 192,621 | 0.7 | 15 | waterfall |
| 8675309 | Kindred | 27, 66 | 46-47 | 188,053 | 0.7 | 16 | waterfall |
| 303 | Kindred | 80, -99 | 54-55 | 172,096 | 0.6 | 19 | not read |

### Asks that swing between "walk to the portal" and "make a way"
Eight or more changes between the two within 20 blocks, 1,000 ticks or longer: **72 spells, 740 minutes, waits included.** They're sorted by what the
asks and refusals say, not by a replay of each. The last column marks the ones that are also a held place above, so the two tables overlap.

| Seed | Player | From tick | Minutes | Changes of ask | Began at | Portal: across, below | Cause as sorted | Held in water |
|---|---|---|---|---|---|---|---|---|
| 505 | Echo | 143,766 | 119.6 | 413 | -80, 63, -2 | 4, 74 | water under its dig (F-25c6k24) |  |
| 303 | Sol | 180,044 | 89.9 | 591 | -88, 26, 82 | 143, 75 | rest |  |
| 505 | Sol | 151,888 | 89.3 | 6,110 | -80, 68, 34 | 32, 87 | rest | pool, a level leg under its shelter (81.2 min) |
| 20261030 | Echo | 220,711 | 56.1 | 9,501 | 29, 85, -13 | 82, 138 | no pickaxe |  |
| 101 | Echo | 256,782 | 26.1 | 5,284 | -277, 43, -348 | 4, 95 | water under its dig (F-25c6k24) |  |
| 404 | Sol | 258,174 | 25.0 | 1,501 | 147, 43, 9 | 60, 96 | rest | waterfall |
| 505 | Sol | 259,282 | 23.5 | 88 | -79, 64, -2 | 4, 74 | water under its dig (F-25c6k24) |  |
| 505 | Echo | 118,138 | 19.1 | 303 | -76, 63, 3 | 4, 85 | no pickaxe |  |
| 202 | Sol | 150,782 | 17.2 | 158 | -11, -11, -44 | 28, 51 | no pickaxe |  |
| 202 | Sol | 132,116 | 15.4 | 165 | 0, -28, -49 | 40, 31 | no pickaxe |  |
| 505 | Kindred | 226,136 | 12.9 | 799 | 23, 43, -42 | 120, 108 | rest | waterfall |
| 404 | Kindred | 111,170 | 12.7 | 1,878 | -41, 63, -111 | 14, 113 | water under its dig (F-25c6k24) | lake over the portal |
| 707 | Echo | 204,440 | 12.1 | 83 | 168, 39, -164 | 121, 7 | no pickaxe |  |
| 202 | Kindred | 124,017 | 12.0 | 671 | 134, 21, -108 | 186, 75 | rest |  |
| 505 | Sol | 120,598 | 11.8 | 17 | -69, 74, 3 | 10, 88 | water under its dig (F-25c6k24) |  |
| 202 | Sol | 114,479 | 11.7 | 86 | 3, -44, -54 | 45, 18 | no pickaxe |  |
| 707 | Echo | 218,971 | 9.3 | 56 | 148, 44, -168 | 105, 21 | no pickaxe |  |
| 404 | Echo | 117,577 | 8.9 | 1,494 | -48, 61, -124 | 1, 111 | water under its dig (F-25c6k24) | lake over the portal |
| 202 | Sol | 103,785 | 8.8 | 39 | 24, -39, -84 | 81, 15 | no pickaxe |  |
| 31102026 | Echo | 277,786 | 8.1 | 19 | 91, -42, 96 | 18, 14 | no pickaxe |  |
| 707 | Echo | 230,163 | 7.9 | 38 | 134, 59, -169 | 93, 30 | rest |  |
| 606 | Kindred | 149,437 | 7.1 | 39 | 211, 30, -95 | 33, 76 | no pickaxe |  |
| 404 | Echo | 251,289 | 6.7 | 328 | -3, 27, -45 | 90, 73 | no pickaxe |  |
| 20261030 | Echo | 201,158 | 6.2 | 251 | 19, 40, -61 | 121, 88 | no pickaxe |  |
| 20261030 | Kindred | 227,187 | 6.2 | 80 | -63, 28, -19 | 268, 86 | no pickaxe |  |
| 20261030 | Echo | 212,356 | 6.0 | 40 | 29, 58, -42 | 100, 117 | no pickaxe |  |
| 20261030 | Kindred | 237,348 | 6.0 | 494 | -4, 116, 5 | 220, 168 | rest |  |
| 606 | Kindred | 74,015 | 5.8 | 1,028 | 196, -47, -64 | 8, 3 | its own steps (F-25c6k23) |  |
| 505 | Kindred | 244,096 | 5.5 | 316 | 23, 55, -45 | 118, 108 | rest | waterfall |
| 505 | Kindred | 282,370 | 4.7 | 13 | 40, 17, -140 | 36, 75 | no pickaxe |  |
| 505 | Sol | 145,077 | 4.6 | 199 | -84, 53, 4 | 5, 74 | water under its dig (F-25c6k24) |  |
| 404 | Echo | 111,706 | 4.3 | 816 | -41, 63, -111 | 14, 114 | water under its dig (F-25c6k24) | lake over the portal |
| 202 | Kindred | 149,587 | 4.2 | 78 | 105, 19, -121 | 168, 73 | no pickaxe |  |
| 101 | Echo | 250,845 | 4.1 | 444 | -266, 50, -341 | 16, 95 | water under its dig (F-25c6k24) |  |
| 101 | Echo | 235,524 | 4.0 | 494 | -192, 30, -466 | 142, 81 | rest |  |
| 101 | Echo | 242,774 | 3.8 | 181 | -281, 59, -347 | 6, 95 | water under its dig (F-25c6k24) |  |
| 505 | Sol | 135,601 | 3.7 | 35 | -79, 66, -2 | 4, 76 | water under its dig (F-25c6k24) |  |
| 20261030 | Sol | 220,348 | 3.4 | 835 | 141, 58, 22 | 43, 112 | rest | pool, not read further |
| 202 | Kindred | 143,879 | 3.2 | 599 | 100, 14, -109 | 157, 71 | no pickaxe |  |
| 505 | Kindred | 274,467 | 3.0 | 30 | -94, 59, 38 | 253, 114 | no pickaxe |  |
| 101 | Echo | 168,143 | 3.0 | 278 | -273, -52, -356 | 6, 2 | its own steps (F-25c6k23) |  |
| 202 | Echo | 261,826 | 2.9 | 586 | 144, 35, 115 | 223, 88 | no pickaxe |  |
| 202 | Kindred | 139,423 | 2.7 | 547 | 94, 18, -121 | 159, 71 | no pickaxe |  |
| 8675309 | Kindred | 285,488 | 2.2 | 152 | -26, 66, 119 | 120, 120 | rest |  |
| 404 | Echo | 171,105 | 2.2 | 362 | 19, 56, -28 | 116, 110 | rest |  |
| 606 | Echo | 152,189 | 2.1 | 10 | 204, 40, 1 | 72, 96 | rest |  |
| 505 | Kindred | 166,599 | 2.0 | 10 | 73, -36, -146 | 5, 9 | rest |  |
| 606 | Sol | 70,077 | 1.8 | 195 | 198, -40, -53 | 19, 3 | its own steps (F-25c6k23) |  |
| 404 | Kindred | 126,373 | 1.8 | 314 | -47, 57, -130 | 7, 108 | water under its dig (F-25c6k24) | lake over the portal |
| 20261030 | Sol | 285,661 | 1.7 | 66 | 175, 70, 87 | 95, 125 | rest |  |
| 707 | Sol | 285,999 | 1.7 | 102 | 199, 62, -103 | 146, 35 | rest |  |
| 505 | Echo | 115,750 | 1.7 | 225 | -81, 62, -8 | 10, 87 | water under its dig (F-25c6k24) |  |
| 202 | Echo | 97,971 | 1.6 | 46 | -27, -35, -19 | 6, 7 | rest |  |
| 101 | Kindred | 260,636 | 1.6 | 89 | -439, 68, -252 | 122, 4 | rest |  |
| 303 | Echo | 140,660 | 1.6 | 226 | 49, 37, -99 | 95, -50 | no pickaxe |  |
| 101 | Kindred | 159,782 | 1.5 | 202 | -68, 66, -402 | 358, 2 | rest |  |
| 404 | Sol | 61,707 | 1.5 | 9 | 150, -34, -55 | 6, 6 | rest |  |
| 606 | Kindred | 69,959 | 1.4 | 36 | 203, 111, 80 | 151, 162 | rest |  |
| 404 | Kindred | 202,789 | 1.4 | 69 | -44, -16, -128 | 6, 19 | water under its dig (F-25c6k24) | lake over the portal |
| 20261030 | Kindred | 252,142 | 1.4 | 29 | 80, -31, 213 | 5, 6 | rest |  |
| 202 | Sol | 171,600 | 1.2 | 12 | -20, 7, -39 | 19, 61 | no pickaxe |  |
| 20261030 | Kindred | 235,132 | 1.2 | 34 | -53, 44, -11 | 256, 93 | no pickaxe |  |
| 8675309 | Kindred | 86,032 | 1.2 | 17 | 63, 53, 202 | 4, 93 | water under its dig (F-25c6k24) |  |
| 303 | Echo | 142,758 | 1.1 | 30 | 43, 60, -67 | 67, -26 | rest |  |
| 303 | Kindred | 271,154 | 1.1 | 8 | 218, 79, -82 | 11, 128 | rest |  |
| 707 | Kindred | 178,492 | 1.0 | 135 | 53, 44, -98 | 22, 8 | rest |  |
| 101 | Kindred | 161,609 | 1.0 | 223 | -55, 75, -389 | 345, 3 | rest |  |
| 303 | Kindred | 171,972 | 0.9 | 101 | 74, 58, -100 | 156, 106 | rest |  |
| 606 | Kindred | 174,189 | 0.9 | 99 | 196, -48, -65 | 8, 8 | rest |  |
| 8675309 | Echo | 171,588 | 0.9 | 25 | 55, 45, 208 | 6, 86 | water under its dig (F-25c6k24) |  |
| 202 | Kindred | 191,129 | 0.9 | 14 | -43, 71, -5 | 22, 119 | rest |  |
| 202 | Kindred | 122,995 | 0.9 | 281 | 155, 21, -108 | 205, 74 | rest |  |
