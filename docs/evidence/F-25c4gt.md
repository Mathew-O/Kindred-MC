# F-25c4gt — After a death, no crossing without a shield and an iron chestplate

Date: 2026-12-27
Agent / branch: Claude, FACTIONS A (claude/f25c4gt-kit-held-1227), at the lead's word; from the trial on
claude/f25c4gt-hold-kit-1227 (never merged)
Build: main `2f2330404` and this change
Status: in progress (counted; its pull request to come)

## Why: the trial

After a death, players crossing without a chestplate died 5.0 times an hour, against 0.87 with one. `KitHold`'s 36,000
ticks ran out 37 times in main-t76's ten games and 41 times in e40c15's; 25 of those 161 deaths were later lives without
a chestplate in the Nether.

The trial (`holdkit=on`, sha `a5357e58d`, on #1058's head `7f304b2f`; RUNNER 2's arm A without it, arm B with it, ten
games each, the same seeds) met all three of the lead's marks:

| Mark | Set | With the hold | Without |
|---|---|---|---|
| Deaths | at most 75% of the other arm's | 64 (74%) | 87 |
| A portal lit | at least 8 of 10 | 10 of 10 | |
| Stuck minutes a game | at most 115% | 71 | 105 |

The lead: it becomes the rule.

RUNNER 2's note for the next ten games: the nine chestplates of arm B came from the hold, and only one of them with
F-25c4gg's line in its night. So F-25c4gg's mark in those games counts only the plates made with that line.

## The change (the lead's)

- `KitHold`: after a death neither the shield nor the iron chestplate is ever given up. The trial's pass becomes the
  pass. Out come the switch and its words in `EvalBootstrap`, the old clocks for the two pieces (the firm deadline's
  waiver of them and the chestplate's soft clock), and F-25c6k7c's own clock with its line.
- As they are: the trip's food deadline (36,000 ticks), the clocks of the blocks, weapon and spare pickaxe, a first
  crossing, and F-25c4gg's night rule (the firm clock stands while the shield is passed over for want of day).
- Its two lines stay, without "TRIAL". "Would have crossed" (once a life, when main's clocks would have let it go) is
  its acting line; "has both" (once a life) says when it has them.

## Criteria, committed before any counted run

`NativeTripKitGameTests`, its respawn scene as F-25c6k7 staged it (e40c12 202 Kindred's respawn: its lit portal, its
own table, two iron ore in sight, a stone sword, two stone pickaxes, 12 cooked beef, 56 cobblestone, four oak logs),
watched to 40,000 ticks after waking:

- **(a) Rearmed, the case as it stands, its bar changed to the new rule (2026-12-27):** two iron ore make a shield
  and no chestplate. Met: it never crosses without an iron chestplate. Its old bar (F-25c6k7): "through to the Nether
  within 40,000 ticks holding a shield, or with a line 'goes on without, for the Nether trip: ... a shield ...
  (F-25c6k7)' before it went through". Main crosses at least 7 of 10; the change never, 40 of 40.
- **(b) Both (new):** as (a), with a shield in hand and an iron chestplate worn after waking (STAGED). Met: through
  within 2,400 ticks, and no "would have crossed" line. Passes on main and on the change. The line can't come in 2,400
  ticks (the shortest of the old clocks is 12,000), so that half proves nothing; it is kept, read as such.
- **(c) First (the case as it stands):** the same scene and kit with no death. Through within 2,400 ticks, and no
  F-25c6k7 line. Passes on main and on the change.
- **(d) No food (new):** as (a), but no food in its kit and none to be had on the flat ground. Met: at 36,000 ticks
  the trip's food is given up ("goes on without, for the Nether trip: ... food ...; its shield and chestplate still
  held"), and it still does not cross without its chestplate. Main crosses at the deadline, the kit given up with the
  food. Main never says "still held", so main's red in (d), as in (a), is counted by its crossing without a chestplate;
  both numbers are given where they differ.
- **(a) and (d) run in one batch** (the lead's, before the count): each holds the hour at 1000 and keeps its own plot.
- **JUnit** for the clocks: `KitHoldTest`, rewritten for the rule (the tests of the waivers that come out go with them;
  those of the death, the crossing, the food's deadline and F-25c4gg's pass-over stay or are ported), and
  `GateClocksTest`.
- **The classes ×3 a side, with their times:** the Prepare and gate classes (named on this page with the count).
- **Bars:** each new or changed case 40 of 40 on Actions on the branch; main at least 7 of 10 failing (a) and (d).

## The gate: not reached, by reading (the lead accepted it)

No corpus scene lasts long enough for the 12,000 and 36,000 ticks after a death. `restoreMemory` does not bring the
hold's clocks back: the campaign's death count is not saved, so a replayed scene starts with no hold. A hold begins only
at a death inside the scene, its clocks from that tick, and before 12,000 ticks main's pass and this one want the same
things. So no gate (the lead's rule for this case).

## Results

- **JUnit:** `KitHoldTest` 11 of 11 (rewritten for the rule: the death, the crossing and a first life kept; F-25c4gg's three
  pass-over tests kept; never given up, the food's deadline with the kit kept, "would have crossed" once at the old
  clocks' moment, "has both" once; the tests of the waivers went with them). `GateClocksTest` 4 of 4, its first test now
  also asserting the shield is still wanted at the food's deadline.
- **Main ×10 on Actions** (run 52087169001, the fixture `4cdececc7` on main `2f2330404`, `ref: 4cdececc7da7...` in
  each), by the lead's measure, a crossing without an iron chestplate:
  - (a) Rearmed: through without a chestplate 10 of 10 (9 with a shield, at ticks 12,547 to 12,608 after waking, when
    the old chestplate clock ran out; 1 at 36,123, its shield given up by the old firm line).
  - (d) No food: through without a chestplate 10 of 10 (9 with a shield, 1 its shield given up), at 37,902 to 37,962.
    Main never says "still held", so by those words too it fails 10 of 10: the two counts are the same.
  - (b) and (c) pass 10 of 10: through at 130 to 139 and 104 to 110 ticks.
- **The branch ×40 on Actions** (run 52088839981 on `4e85cf676`, (a) and (d) in one batch, `ref: 4e85cf676f32...` in
  each): 40 runs of 4 cases, 0 failed.
  - (a): never through. "Would have crossed" at 12,440 to 12,461 ticks in 38 plays, and at 36,002 in two (no shield
    made by then). In one play its food was given up besides.
  - (d): never through. Its food given up with "still held" at the deadline in all 40. "Would have crossed" at 12,466
    to 36,004.
  - (b): through at 127 to 136 ticks. (c): through at 101 to 110 ticks. No line came on either, which in 2,400 ticks
    proves nothing for (b), as written.
- **The Prepare and gate classes ×3 a side, locally:** `NativeTripKitGameTests`, `NativeWeaponGiveUpGameTests`,
  `NativeKitOrderGameTests`, `NativePrepareMakingsGameTests`, `NativePrepareSpareGameTests`,
  `NativeFoodLookEndGameTests`, `NativeFurnaceTakenGameTests`.
  - The branch (`8dc549e8a`): 30 of 30 in each run, 12.53, 12.49 and 12.42 minutes.
  - Main with the fixture (`4cdececc7`): 28 of 30 in each run, 12.41, 12.49 and 12.35 minutes, the two failing being
    (a) and (d), through without a chestplate as on Actions.
  - Main's failures are reported as a `RejectedExecutionException` from the player memory store. The class stops its
    runtime before it checks, and the harness stops it again on the failure. The verdict is read from the case's own
    summary line, as above. That order is the class's as it was, and a pass never reaches it.

## Remaining

- The pull request and its CI (train 82).
