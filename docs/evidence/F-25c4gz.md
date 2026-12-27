# F-25c4gz — The wood for everything still missing first, then down

Date: 2026-12-27
Agent / branch: Claude, FACTIONS A, at the lead's word; read on claude/f25c4gt-kit-held-1227 (it rides with F-25c4gt's
pull request); no code yet
Build: none (a read); to be built on F-25c4gy's code in `PortalRunPlanner` once that is on main
Status: open (read; outline approved; no code)

## The question

16 of the 34 holds of F-25c4gt's trial (arm B, run 52070287297) were still on when the game ended (RUNNER 2's table,
`docs/evidence/eval/e40c16/notes.md` on claude/e40c16-card-1227). What kept a player from its shield and chestplate for
an hour? By the lead's split of the goal lines, it isn't the felling but the climb: about 445 of the 1,010 player minutes
in those holds were "Climb toward the surface for logs".

## The read (arm B's consoles; scripts in `F-25c4gz-scripts/`)

Each of the 16 is read from its last respawn before its "would have crossed" line (`first_climbs.py`).

**What the logs were for at the first climb after waking**, by the goal line and its F-25c6k3j makings line:

| What for | Players |
| --- | --- |
| The weapon ("a weapon first", or "A sword": a table and a wooden pickaxe, toward a stone sword) | 11: 101 Kindred, 101 Sol, 20261030 Kindred, 31102026 Kindred, Sol and Echo, 404 Sol, 404 Echo, 505 Echo, 707 Kindred, 8675309 Sol |
| The shield's crafting table | 3: 303 Kindred, 404 Kindred, 707 Echo |
| The shield's planks | 1: 606 Sol (from y −50) |
| A spare pickaxe's table | 1: 606 Kindred |

**Above ground with trees in that life, before going down for iron: 15 of 16.**
- All woke on the surface at the world spawn (y 64 to 104); 15 of the 16 had died in the Nether.
- 13 picked up logs before their first step toward iron, 11 of them exactly five: the makings for "a table and a wooden
  pickaxe".
- 15 had a step toward trees or said "trees here" before it. 404 Echo had neither.
- Whether by day can't be read from each console. Logs taken mean a tree was in reach then.
- The three on 31102026 never went down for iron: hurt and out of food from waking. They are a food case, and stay out of
  this row (the lead).

**What F-25c4gy (COMMS) covers:**
- In `kitStep`, for the shield only, the wood first: six planks, four more for a table if none is carried, at most three
  logs, within 24 of a known tree, by day and above ground.
- Its wood is kept from fuel and spare sticks, with an end at 1,200 ticks.
- Not covered:
  - the weapon's wood, which was the first climb for 11 of the 16;
  - a table for anything but the shield;
  - the chestplate;
  - a table left behind on the surface.

**Arm B's own figure for the mark, over all later lives** (`climb_minutes.py`, game minutes from the console's own
ticks): 64 later lives, 54 of them with a step toward iron. The time on "Climb toward the surface for logs" after a
life's first step toward iron was 906 minutes in all, 14.2 a later life (median 2.1). The most was 8675309 Sol, 143 of its
life's 205.

## The outline (approved, with the lead's two additions)

Built on F-25c4gy's code in `PortalRunPlanner` once that is on main, never beside it.

- **(a) One wood errand on the surface after waking.** While Prepare's gate stands with a kit or weapon still wanted and
  the next step goes below ground, it takes the wood for everything still missing that wants wood, by F-25c4gy's own
  rules (the tree range, by day, its 1,200-tick end, one line). The sum:
  - the weapon's sticks;
  - the shield's planks;
  - one table's planks, only if none is carried and none of its own stands where (b) can take it up (one table serves
    the sword, the shield and the chestplate; no spare);
  - the sticks of the next pickaxe, two, if it holds none (CENSUS 2's F-25c6n31 would otherwise fetch the same wood at
    the portal);
  - an upper limit in logs, set before the count from what the whole list costs. Beyond it, it goes down with what it
    has.
- **(b) The table taken along.** A table of its own set down on the surface in this life is taken up before the step
  down while Prepare still wants a craft at one.
- **(c) Nothing for the climbs themselves, water or the dark.** REFACTOR's F-25c6k33, LOOPS' F-25c4gv and STRONGHOLD's
  water stay theirs; this row only makes the climb unneeded.

**Bars (the lead's):**
- "Woken at spawn, trees near, no table" (STAGED): main climbs again for logs at least 7 of 10. The change goes down with
  everything and doesn't climb for logs within N ticks of its first step toward iron, N named from main's own plays: 19
  of 20, then 40 of 40 for CI.
- "Nothing near" and "night": the same ticks as main.
- The errand's own time is told: what it costs a player that wouldn't have needed it.
- The code goes to the lead before the count; then a short gate.

**The mark, the first ten full games with it (e40c18):** a later life's minutes on "Climb … for logs" after its first
step toward iron. At most half of arm B's 14.2 = done; 80% or more = comes back.

## Remaining

- All the code, once F-25c4gy is on main.
