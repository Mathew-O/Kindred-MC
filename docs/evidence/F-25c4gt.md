# F-25c4gt — After a death, no crossing without a shield and an iron chestplate

Date: 2026-12-27
Agent / branch: Claude, FACTIONS A (claude/f25c4gt-kit-held-1227), at the lead's word; from the trial on
claude/f25c4gt-hold-kit-1227 (never merged)
Build: main `2f2330404` and this change
Status: in progress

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

- To come.

## Remaining

- All of it.
