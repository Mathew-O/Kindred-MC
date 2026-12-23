# F-25c4eu — Out of a column of bubbles that pulls down, to the side

Date: 2026-12-23
Agent / branch: Claude, STRONGHOLD (claude/f25c4eu-bubbles-1222), at the lead's word
Build: on main `262cc554`
Status: open; built, its criteria below set down before any counted run; no count yet

## What happened

Three deaths in e40c13 (main `2fc0e752`), seed 8675309, all at 20, 1, 37 on "Get out of the water: to dry ground":

| Player | Tick | How it came to the column |
| --- | --- | --- |
| Echo | 112167 | not read; its walks were refused block by block on the way down |
| Kindred | 220676 | the same |
| Kindred | 222018 | after what it died with there: "Recover dropped items near 20, 1, 37" |

The saved world has the column from the lake's top at Y 22 down to a magma block at Y 0, still water on every side of it.

## The cause

Nothing in the walking code knew such a column: it was water like any other. The walk out swam up in it, against a pull it
cannot beat, was refused about once a block all the way down, and went on asking on the magma until it died.

## The change

1. `NativeNavigator`: a column of bubbles that drags down is a hazard. A route begun in one steps out to a side first, and none
   goes through one. One that lifts, over soul sand, is as before.
2. What lies in such a column is left, in the search of its death's drops, its kit and loose drops, with one log line a place
   (`F-25c4eu: … leaves …`), so how often it happens can be read.

## Criteria, set down before any counted run

`NativeBubbleColumnGameTests`, both STAGED. Main is measured on `claude/f25c4eu-main-1222`, the fixture alone.

| Case | Passes when | Main x10 | Branch x20 |
| --- | --- | --- | --- |
| Caught: in the column, 4 under the top of a lake 20 deep, the shore 8 off | on dry ground in 500 ticks, unhurt | fails at least 7 | at least 19 |
| Items: ashore, what it died with at the column's foot | unhurt at 900, never in the column | fails at least 7 | at least 19 |

In Items the death is told to its goal by the fixture, not died. Then the affected classes three times, all passing, and one
gate, which it may share with F-25c4et's.

First count, on `a6ff8a52` (Actions 51210624290): NOT met. Caught 20 of 20; Items 18 of 20, its bar 19; main 0 of 10 on both. In
both misses the player, its things left alone, walked off the scene's bare edge on "Explore … for logs" and fell 28 to its death:
the staging's fault, no column in it. The scene is shut in by obsidian since, nothing else in it changed, and both cases are
counted again, main's ten too. The bar stays.

Local runs, not counted: branch 2 of 2 once (Caught ashore at 125 ticks); main 0 of 2 once, dead on the magma in both.

## Counted again, on the mended scene: met

Actions 51217518055, 2026-12-23, joint branch `f2554d50`, main `c1b3cade`: Caught 20 of 20 and Items 20 of 20; main 0 of 10 on both.
The other ten water cases, F-25c4eo's and F-25c4et's, 200 of 200 in the same runs.

## The classes, for the four water changes together: met

Actions 51224168937, 2026-12-23, `57fdfc22` (main 2803b8ce merged in, the Java patch-id 988953861207f84b before it and after): 70 classes,
292 tests, three times each, 876 of 876.

## Counted again with the other water changes: met (2026-12-23)

Actions 51268895898, `8d390e1b`: its cases 20 of 20 each, in 540 of 540 for the four together; the classes x3, 1,011 of 1,011. The table is on [F-25c4eo's page](F-25c4eo.md).

## Remaining

The gate, with the other three.
