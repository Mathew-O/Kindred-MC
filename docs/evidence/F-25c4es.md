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
