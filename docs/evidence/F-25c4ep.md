# F-25c4ep — Getting out of the water, a bob is no other step's turn

Date: 2026-12-23
Agent / branch: Claude, STRONGHOLD (claude/f25c4ep-keep-out-1222, on claude/water-three-1222), at the lead's word
Build: on the three water changes (F-25c4eo, F-25c4et, F-25c4eu), themselves on main `262cc554`; it lands after them
Status: open; part 1 built, its criteria below set down before any counted run; no count yet

## What it is

First filed as "out of the water and straight back in". Read again, most of it never was out: afloat, its feet go from the
water's top cell to the air over it and back, and the water step gave up its turn each time they were in the air. On
e40c12r's 31102026 Kindred, 58 minutes in a cove, the water step was taken up 1,249 times; at 892 of them it had bobbed from
Y 63 to 62, and in 1,114 of 1,248 cases one line of another step stood between. 126 walks out did complete, and the step for logs
then led back through the water: that is there too, and is not what part 1 changes.

## How much it is: e40c13's ten seeds, before

Read from the consoles by goal lines. Lost to a bob: the water step, then no more than two lines of another step a block higher
and within 2 aside, then the water step again within 200 ticks. Minutes: runs of 3 or more such, no more than 600 ticks apart.

| | Water step taken up | Lost to a bob | Player-minutes in runs of bobs |
| --- | --- | --- | --- |
| All 30 players | 4,879 | 1,236 | 58.5 |
| The most: 404 Kindred | 485 | 219 | 22.8 |
| 31102026, all three | 867 | 446 | 16.3 |
| 303 Echo | 214 | 125 | 4.2 |
| 8675309 Kindred | 204 | 89 | 3.4 |

By the same count e40c12r's cove, on its seed, is 1,017 bobs and 33.2 minutes for its three players, Kindred's 824 and 25.0: a
stricter rule than the 892 above. The minutes are the time in such runs, not time a fix is shown to save.

Not bobs, and not this row's: 3,092 other quick returns. 606 Kindred's 1,094, 29 minutes about 285, 61, -126, and 20261030 Sol's
664, 12 minutes about -90, 43, -44, are the walk to the portal and the water step by turns in the same cell: F-25c6k4b's,
with F-25c6k21 where the column it floats in is not known as water yet (the lead).

## The deaths by the water in e40c13

| Player | Where it belongs |
| --- | --- |
| 707 Kindred (tick 99212), 707 Echo (155573), 505 Kindred (61207) | F-25c4eo: held at the top of a fall when shot, slain and shot |
| 404 Kindred (tick 141122) | backing off from a skeleton, a zombie and a creeper it went into the water, and the water step and "Back off" took turns until it was shot, eating. Part 1 ends the turns; that it would have lived is not shown |
| 202 Echo (tick 102308) | not read |

## The change (part 1)

1. `LeavingWater`: a way out of the water, once given, is kept to between bobs, until it stands on ground, dies or changes
   dimension, or has got no nearer to a way out for 300 ticks; then it is let go for 300.
2. One check for the walk out and for F-25c4eo's hold: in the water yet, its feet in it or bobbed up straight over it.
3. A mob after it within 8 still has the turn at a bob, its head out and half its breath left: the fight, the back-off or the
   cover. It now keeps it for 200 ticks, no dip handing it back, and then the way out has as long.
   The log says, once a spell each (`F-25c4ep:`): a bob held as no end of getting out, the way out let go, and a mob having
   the turn.
4. As before: short of breath comes first, the runtime eats of itself, and a log cut from the water is asked for whenever
   the water step is.

Parts 2 (no walk straight back in) and 3 (a swim on purpose) are not built: the cove passes without them. The fight before the
dig was dropped, no death being behind it.

## Criteria, set down before any counted run

`NativeCoveGameTests`, STAGED: the cove's own ground by its saved heights, no more than 14 over the water, with a low shore and a
tree put at the river's end, which the saved region does not reach. Main is measured on `claude/f25c4ep-main-1222`.

| Case | Passes when | Main x10 | Branch x20 |
| --- | --- | --- | --- |
| Cove: afloat, sand cliffs round it, a ledge level with the water, no tool | on its feet out of the water in 300 ticks, back in deep water no more than twice, a log in 3,000 | fails at least 7 | at least 19 |

The mob's turn, in the same class, STAGED after 404 Kindred: afloat in a pool, the shore four off, a skeleton on it six off and
after it; a stone sword, a shield, an iron chestplate.

| Case | Passes when | Joint branch without part 1, x20 | Branch x20 |
| --- | --- | --- | --- |
| Skeleton | alive after 1,200 ticks, and out of the water or rid of the skeleton | the measure | not worse at one-sided Fisher p < 0.10 |

If it is worse, the 200 ticks go and the mob has its turn as on main, a bob at a time (the lead). The joint branch is measured on
`claude/f25c4ep-joint-1222`.

Then the water, log and fight classes three times, all passing, and one gate, behind the joint branch's.

Local runs, not counted: branch 10 of 10, a log after 298 to 412 ticks, back in once in nine and twice in one, the water step taken
up 2 or 3 times; main 0 of 2, back in 14 and 16 times, the water step taken up 108 and 107. On the joint
branch without part 1, 0 of 3. Skeleton: 3 of 3 with part 1, 1 of 1 without. Fifteen water classes, one run each, all passed.

## Where the trace is

`claude/corpus-data-e40c12r-consoles-1222` at `0de0e4cb`, in `e40c12r/`: `e40c12r-6927f5d-31102026-console.txt.gz`; the snapshot
`snapshots/31102026-Kindred-58340/`; the ground `water-31102026/r.0.0.mca` (as the run left it: some of the ledge was dug by the player).

## Counted: met

Actions 51218544040, 2026-12-23, branch `74ca81e3`, the joint branch without part 1 `16ca5cb7`, main `f67b0236`. Cove: branch 20 of 20,
without part 1 0 of 20, main 0 of 10. Skeleton: 20 of 20 with part 1 and 20 of 20 without, one-sided p = 1.0: the 200 ticks stay.

## The classes, for the four water changes together: met

Actions 51224168937, 2026-12-23, `57fdfc22` (main 2803b8ce merged in, the Java patch-id 988953861207f84b before it and after): 70 classes,
292 tests, three times each, 876 of 876.

## Counted again with the other water changes: met (2026-12-23)

Actions 51268895898, `8d390e1b`: its cases 20 of 20 each, in 540 of 540 for the four together; the classes x3, 1,011 of 1,011. The table is on [F-25c4eo's page](F-25c4eo.md).

## Remaining

The gate, with the other three. Whether the walks back in still matter: e40c14 or the batch after.
