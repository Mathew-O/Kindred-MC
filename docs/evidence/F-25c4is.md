# F-25c4is: a pour refused for where the player stands

Date: 2027-01-02
Agent / branch: Claude (Simulation), `claude/f25c4is-cast-stands-0102`, at the Engineering lead's word; from the suite's now-and-then red of `NativeFramePlaceTaken`, 3 of 132 ([the list](https://github.com/Mathew-O/Kindred-MC/blob/claude/scoreboard-2-0102/docs/evidence/ci-intermittents-0102.md))
Status: **built and looked at; not counted**

## What was wrong

BAT went red though what it guards worked: the bat went and the corner was set. Then the tenth pour was refused three times and the player stood before its frame, lava and water in hand, "waiting for a feasible step".

Read from the one red whose log is kept whole ([FramePlaceTaken 2, run 8](https://github.com/Mathew-O/Kindred-MC/actions/runs/53258274777/job/164931125148)):

1. "The water could not be taken back from here once the obsidian hardens." It stood close against the frame, and from there the water over the top cell is hidden by the block to be cast.
2. It stepped to another stand, and was asked to pour while still coming down: "The cast site changed before casting".
3. Refused for the first reason again, from a third place.

**Any task refused three times is set aside for 1,200 ticks,** and the case gives it 600. The stands themselves were remembered one by one and others were left, but the pour was no longer offered from any.

## The change

Those two refusals speak of the place it stood in, not of the pour. So each counts against that place alone, once; the next step takes it to another stand. Refused from the same place again, which means no stand is left, it counts as any other step that fails. F-25c4gb already has this rule for a pour with its mould wanting.

`NativeCastAction` (the two refusals named), `PortalRunCampaign` (six lines where a failed task is taken in).

## The case: REFUSED, in `NativeFramePlaceTakenGameTests`

STAGED: nine of ten cast, the corner set, the player held against the frame, in the row in front of it, until three pours have been refused. Passes as the tenth stands within 600 ticks. Poured after fewer than three, it is red as STAGING.

| Three plays each | The tenth cast |
| --- | --- |
| With it | 3 of 3, at 207 to 209 |
| The change out | 0 of 3 |

The refusals it meets are the kept red's own, in the same words.

With it in, the twenty-odd casting and frame classes (`NativeCast*`, `NativeFrame*`, `NativeHalfCastFrame`, `NativeOreOverFrame`), once: **61 of 61.**

## What it is worth in play

**Little, as far as seen.** In the ten earned games of e40c22 a pour was refused 30 times, 9 of them for the water, and never was one set aside for it. It is a repair for the suite, and for a wait that could come up in play.

## Bars, before the first counted play

By rounds, the whole class on a server of its own.

| Case | With it, 40 | The change out, 20 |
| --- | --- | --- |
| REFUSED | 40 | fails 14 or more |
| BAT, STANDING, FOR GOOD | 40 each | told |

BAT's own red came about once in fifty plays, so its 40 alone would not show it mended; REFUSED does.
