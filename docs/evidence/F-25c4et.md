# F-25c4et — Its head under and rock over it, to air it knows before it digs

Date: 2026-12-23
Agent / branch: Claude, STRONGHOLD (claude/f25c4et-air-first-1222), at the lead's word
Build: on main `262cc554`
Status: open; built, its criteria below set down before any counted run; no count yet

## What happened

Three drownings in e40c13 (main `2fc0e752`), each on "Get out of the water: open the way up at … by hand", no pickaxe:

| Player | Where | Tick | Air, by the saved world |
| --- | --- | --- | --- |
| 31102026 Kindred | 12, 61, 150 | 221185 | open air 3 blocks back, where it had just dropped in |
| 31102026 Kindred | 12, 61, 150 | 226240 | the same |
| 8675309 Echo | 46, 46, 31 | 253996 | about 20 blocks' swim; it had floated up 17 from the cave it was in (F-25c4eo's fault) |

## The cause

- "Open the way up" came before the swim to air, whatever the breath, and never reckoned the dig: by vanilla's rates a hand
  afloat with the head under takes about 375 ticks for dirt and 3,750 for stone, and a breath is 300.
- It took the first way to air its search found, and dug if any cell of that had rock over it, with a way that fits beside it.
- Under water a dig trod water even on the bottom, so was always at the afloat rate.
- Both searches read water up to 24 blocks aside and 48 up, seen or not.

## The change

1. `AirMemory`: the cell its head was last out of the water in, and the cells its own feet swam through since. Moved otherwise
   than by swimming, in another dimension, or dead, it knows no way back.
2. The searches for air read only water it touches, has swum through since that air, or sees along a sight line. The rest is rock.
3. Head under with rock over it, in this order: the nearer of the air it sees by a way that fits its body and the air it had,
   if its breath reaches; a low place dug open, if the dig and the swim fit in its breath; the roof over its head, if that
   fits; and only then the nearest air it knows though it is too far, or what it can dig, as before. (The lead's review of
   `49a1a12f`: known air too far was taken before a roof it had the breath for.)
4. Its head under a roof and the bottom at its feet, a dig stands on the bottom and does not tread water.
5. The log says which, once a place (`F-25c4et:`).

No air hole is made with a block: the water beside it fills it again.

## Criteria, set down before any counted run

`NativeAirFirstGameTests`, every scene STAGED, no pickaxe. Main is measured on `claude/f25c4et-main-1222`, the fixture alone.

| Case | Passes when | Main x10 | Branch x20 |
| --- | --- | --- | --- |
| Overhang: 12, 61, 150's, open water 3 back in sight | head out in 200 ticks, alive at 900, breath never under 100 | fails at least 7 | at least 19 |
| Remembered: carried 9 blocks round a corner of a flooded tunnel, no air in sight | head out in 260, breath never under 100 | fails at least 7 | at least 19 |
| TooFar: 140 ticks of breath, its air 21 back, dirt over the tunnel's last four, its feet on the bottom | head out in 135, alive at 300 | for the page only | at least 19 |
| Unseen: set down in that tunnel with no memory, a dirt roof over it | head out in 260 by the roof, not round the corner it has not seen | fails at least 7 | at least 19 |

Then the affected classes three times, all passing, and one gate, which it may share with the bubble column's (F-25c4eu).

In TooFar the swim it began as it was carried, with the breath for it then, is let end before its breath is set to 140: a step
that is running is not replaced.

Local runs, not counted: branch 4 of 4 twice (Overhang 30 ticks, Remembered 86, TooFar 90, Unseen 88); main 0 of 4 once, drowned
in each. On `49a1a12f`, before the review's change, 17 older classes passed, 135 of 135 once: none had passed only for reading
unseen water.

## What the look for air costs

The longest one plan took in each case, two local runs: Overhang 0.4 and 0.6 ms, Remembered 0.5 and 0.8, TooFar 0.9 and 1.4,
Unseen 1.4 and 1.6. In a throwaway hall of water 17 by 17 and 11 deep under rock, with no air at all, one plan took 18 ms at
first and about 1 ms once warm; now 3.6 at most, the search cut from 800 cells to 400 and one that found no way not taken again
from the same cell for 20 ticks, unless the low place it found has been opened since.

## Not read

Four of e40c13's five players killed by mobs in or by the water (505 Kindred, 707 Echo, 404 Kindred, 202 Echo).

## Counted: met

Actions 51212499044, 2026-12-23, branch `507c8bc2`, main `72cf89c6`: branch 80 of 80, 20 of 20 in each of the four cases; main 0 of 40.

## The classes, for the four water changes together: met

Actions 51224168937, 2026-12-23, `57fdfc22` (main 2803b8ce merged in, the Java patch-id 988953861207f84b before it and after): 70 classes,
292 tests, three times each, 876 of 876.

## Remaining

The counts, the classes and the gate above.
