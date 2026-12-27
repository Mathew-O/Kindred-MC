# F-25c4gz — Its table taken along when it goes off for the kit's iron

Date: 2026-12-27
Agent / branch: Claude, FACTIONS A, at the lead's word; read on claude/f25c4gt-kit-held-1227 (it rode with F-25c4gt's
pull request); built on claude/f25c4gz-wood-errand-1227, on F-25c4he
Build: #1117's head `589c3182b` (F-25c4gy), main after train 82 merged in, F-25c4he (`c8266fe20`), and this change
Status: in progress (criteria and fixture; the code with the lead; nothing counted)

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

**Arm B's own figure for the mark, over all later lives** (`climb_minutes.py`, game minutes): 64 later lives, 54 of
them with a step toward iron. The time on "Climb toward the surface for logs" after a life's first step toward iron was
741 minutes in all, 11.6 a later life (median 1.9). The most was 8675309 Sol, 128 of its life's 205.

**Corrected 2026-12-27.** This page first said 906 minutes, 14.2 a later life. The script took its clock from every
"tick N" in the console, and some of those lines name a tick to come (a deadline, "until tick N"); the clock went back
11 times in seed 31102026 alone, and the minutes, summed line by line, counted the jumps as time. The scripts now read
the clock only from "asked again at tick N" and "thinking at tick N", which always move on. The lead's own clock gives
739.

## The split of the 741 minutes (`split.py`)

What the logs were for (the goal line and its F-25c6k3j makings line), in game minutes:

| What for | Minutes |
| --- | --- |
| The chestplate's crafting table | 394 |
| The shield's crafting table | 162 |
| Sticks ("Wood: Gather logs for sticks") | 37 |
| A pickaxe, no makings line | 33 |
| The shield's planks | 32 |
| At the portal ("Through the portal to the Nether") | 30 |
| The sticks of the chestplate's pickaxe | 26 |
| The pickaxe for the shield's iron | 14 |
| The rest | 13 |

Against F-25c4gy's cover: 7 minutes it would have fetched; 187 its purpose, but the tree known was farther than 24; 547
not its wood. How each climb ended: logs in hand 26, a death 1, another step or the game's end 714.

**The two tables' 556 minutes, by the step that came next** (the lead's question: did the climb end because it came to a
table, or because it was called off?):

| Next | The chestplate's table | The shield's table |
| --- | --- | --- |
| Out and on to the logs it climbed for | 117 | 52 |
| Called off: flint | 18 | 52 |
| Called off: night | 43 | 5 |
| Called off: food | 28 | 0 |
| Called off: no progress, tried elsewhere | 19 | 1 |
| Called off: a fight | 11 | 10 |
| Called off: water or lava | 3 | 11 |
| Called off: inventory full | 10 | 0 |
| Walked to a table, or home | 41 | 27 |
| The game's end | 75 | 0 |
| Other steps (walks, torches, a wall) | 30 | 4 |

Called off: 243 minutes of the 556; at a table: 68. Most of the time a table climb ends, it ends for something else, and
the table is still wanted after it; so the table taken along stands all the more (the lead).

**The night's own pocket** (F-25c4hf, `night_pocket.py`): climbs whose step before was a night one, in later lives, any
time: 128 climbs, 19 minutes, the longest 1.1. First filed as 120 minutes by the same wrong clock; F-25c4hf rests.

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
step toward iron, counted with `climb_minutes.py` on the old games and the new. 5.8 or fewer = done; 9.3 or more = comes
back. It moved with its baseline, by the same rule as before (half = done, four fifths = back): first written from 14.2,
the wrong clock's figure, now from 11.6. Set before anything is counted (the lead, 2026-12-27).

## The build (the lead's ruling, 2026-12-27), in place of the outline

The split showed the tables, not the weapon's or the shield's wood, are the climbs: 394 + 162 of 741 minutes. So, no errand,
no climb and no tree search:
- **(a) Its table taken along** every time it goes off for the kit's iron (or the coal that smelts it) with the shield or
  chestplate still wanted, whatever the table was set down for: its own, known, within 16, picked up in reach or walked
  back to (600 ticks at most, then left as before). Prepare never reaches `pickUpWorkstation` there (its take-along fires
  only when the plan's last step is a TRAVEL, and with the portal lit it is DONE), so it is `StrongholdLeg`'s kit path, where
  F-25c4gy hooks, through `PortalRunCampaign.tableAlong`. One line a life: `F-25c4gz: <name> at <pos> takes its table
  along: off for the <shield|chestplate>'s <iron|coal>`.
- **(b) F-25c4gy's keep-rule widened to the chestplate:** no table set down for a chestplate it has not the makings of.
- **`NativeTripKitGameTests`** checks before its runtime stops (the lead): a failure there read as a
  RejectedExecutionException.

## Criteria, committed before any counted run

- **Fixture `NativeTableAlongGameTests` (new, STAGED from 303 Kindred's later life in arm B):** F-25c4gy's field, its lit
  portal, the iron (nine ore) in the end wall of a known cave 27 or more from its table. Its pack kept through the death (the
  game rule set for the death alone, so that its first decision on waking sees it): an iron sword, two stone pickaxes, a
  shield, a furnace, coal, food and blocks, no wood; the kit wants its chestplate only. Its own table set down where it
  wakes, known. Met when its first step toward iron is taken with its table carried and no step for logs ("Climb toward the
  surface for logs", "Gather logs", "Walk to logs") follows within the watch.
  - **TABLE:** trees only beyond 24 (three, 31 off), by day; watch 12,000 ticks.
  - **NONE:** no tree anywhere; the same.
  - **NIGHT:** as TABLE, woken at night; watched through the night and 12,000 ticks of the day after. **Open, to the lead:**
    see below.
- **Bars:** the base (F-25c4he's head, `c8266fe20`, with the fixture) to step for logs at least 7 of 10 in each scene; the
  change 19 of 20, then 40 of 40.
- **Probes before any count** (one play each, not counted): the base stepped for logs in all three (TABLE at 2,087 ticks,
  NONE 2,080, NIGHT 2,342). The change: TABLE and NONE met (its table carried from tick 96, the chestplate made at 2,198 and
  2,186, no step for logs); NIGHT not.
- **NIGHT, as found:** woken at night it digs in beside its table and seals, then goes for its iron by branch mining out of
  the shelter (F-25c4gg's night iron), and with the iron climbs for logs by night. Its table, four blocks off beyond the
  seal, is not reached: walked back to by night, the shelter's own steps came first and the walk never went. The change as
  it stands takes nothing along by night (tried again by day), and NIGHT is as the base. Two ways, for the lead: take the
  table up before it seals itself in, while the kit's iron is its next step; or let NIGHT's bar be the logs alone over a
  longer watch, without the table.
- **The classes:** one class round for F-25c4he and this row together (the Prepare, kit and armour classes, with
  `NativeTripKitGameTests` and `NativeShieldWoodGameTests`); one short gate for the branch.
- **The mark** (e40c18): as above, 5.8 or fewer minutes a later life = done, 9.3 or more = back.

## Remaining

- The lead's read of the code and of NIGHT; the counts; the class round; the gate.
