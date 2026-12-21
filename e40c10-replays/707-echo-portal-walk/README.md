# e40c10 707, Echo's 28 walk-to-portal spells: the console lines before each (for CI SPEED, F-25c6q1)

**Source:** seed 707, build 5de0ed6 (main 5de0ed68), EARNED, goal=dragon. Read offline from the run's console
(`latest.log`); nothing was loaded or changed. The portal is axis x, interior 172..173, 65..67, z 46. The walk's
target is 173, 65, 46.

## Files
- `707-echo-spell-windows.txt`: raw console lines for each of the 28 spells ("Echo leg made no headway: the walk to the
  portal, 173, 65, 46, …"). The window runs from 10 s of console time before Echo's last `native_goto` before the
  spell, through the spell line.
  - It keeps every Echo line, every "No route from" line, and any set-aside, unreachable or KeptOut line naming a
    cell in x 169..176, z 43..49.
  - The window is anchored on the last attempt, not on the spell line, because Echo waits 10 to 16 s of console time
    ("waiting for a feasible step") between its last attempt and the spell. A plain 10 s window before the spell line
    missed the attempt on 20 of the 28.
  - Console times are wall clock; the server ran about 3.6 times faster than real time (288,000 ticks in 4,006 s for pair 5).
- `707-echo-spell-summary.txt`: one row per spell, with
  - Echo's cells;
  - the `native_goto` outcomes;
  - the "No route" pairs (from → toward, nodes expanded);
  - the count of near-portal set-aside, unreachable or KeptOut lines.

## What the lines say
- **Every one of the 28 spells ends the same way.** Its last attempt is three "Echo native_goto BLOCKED: No walkable
  route toward 173, 65, 46 [Walk into the portal]", each after a "No route from <cell> … toward 173, 65, 46
  (expanded 6000, …)" line.
  - Each search spent its whole 6,000-node budget from a cell 1 to 2 blocks from the portal.
  - The exception is spell 1's first tries, from 173, 60, 42 in the dug-out pit north of the portal: those expanded
    2. Echo then pillared up to 61, and those searches expanded 6,000.
- **Where it stood:** mostly the north stand at y 64 (172, 64, 45; 173, 64, 45; 174, 64, 45; 171, 64, 45; 175, 64, 46),
  sometimes south at 173, 64, 48, 174, 64, 48 or 174, 64, 47.
- **The goal as the search saw it:** every "No route" line reads "the goal standable true, on
  Block{minecraft:obsidian}, at Block{minecraft:nether_portal}[axis=x]". The start's middle was snow[layers=1] (213),
  short_grass (63) or air (67).
- **Over the whole run:**
  - 343 "No route from … toward 173, 65, 46" lines: 303 expanded 6,000, 8 expanded 2, 32 expanded 1.
  - The commonest start cells: 172, 64, 45 (63); 174, 64, 45 (36); 173, 64, 48 (30); 171, 64, 45 (30).
- **Set-aside, unreachable and KeptOut lines:** none naming a cell in x 169..176, z 43..49 falls in any spell's
  window.
  - The only near-portal mentions anywhere are WAITING lines carrying "site 174, 64, 46", the cast site.
  - Echo's WAITING line straight after each spell reads "cells blocked 1, unreachable 117".
- **Admission:** 58 "Echo has started nothing for 1201 ticks … decision=WAIT Autonomous progression awaits qualified
  body, skills and activity admission" lines fall in the same stretch.
- **The reading, for CI SPEED to confirm:** the search is cut off one step from a goal it calls standable, the
  portal cell on obsidian. That is consistent with the portal cell's cost, F-25c6q1's change, and not with the
  blocks.
