# F-25c4gz — Its table taken along when it goes off for the kit's iron

Date: 2026-12-27
Agent / branch: Claude, FACTIONS A, at the lead's word; read on claude/f25c4gt-kit-held-1227 (it rode with F-25c4gt's
pull request); built on claude/f25c4gz-wood-errand-1227, on F-25c4he
Build: #1117's head `589c3182b` (F-25c4gy), main after train 82 merged in, F-25c4he (`c8266fe20`), and this change
Status: in review (every bar met; the gate passed)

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
  portal, the iron (nine ore) in the end wall of a known cave 27 or more from its table. Its own table set down where it
  wakes, known. Killed with nothing; on waking given its pack (an iron sword, two stone pickaxes, a shield, a furnace,
  coal, food and blocks, no wood; the kit wants its chestplate only), and what it began before that cut short
  (`interruptForFixtures`), so that its next decision is made with the pack beside its table. Met when its first step
  toward iron is taken with its table carried and no step for logs ("Climb toward the surface for logs", "Gather logs",
  "Walk to logs") follows within 12,000 ticks.
  - **TABLE:** trees only beyond 24 (three, 31 off), by day.
  - **NONE:** no tree anywhere.
- **Bars:** the base (F-25c4he's head, `c8266fe20`, with this fixture) to step for logs at least 7 of 10 in each; the change
  40 of 40 in each.
- **Not covered: woken at night, its table stays outside the seal** (the lead, 2026-12-27). It digs in beside its table,
  seals, mines its iron out of the shelter, and with the iron climbs for logs by night: on the base, on the change, and with
  F-25c4gg taken out (`c71248a7a`) the same. Not in the class, so it cannot stand red. Its size, read in arm B and e40c17
  (`night_table.py`): of the climbs for a table's logs after a later life's first step toward iron, those that follow a
  night dug in within 8 of its own table, set down that life and not taken up since: **arm B 47.6 minutes** (of 556: the
  chestplate's 36.3, the shield's 11.3), **e40c17 17.1** (of 372: 11.8 and 5.3); **64.7 in all, under the lead's 100: it
  rests**, no row of its own.
- **Take-ups:** the same table spot taken up twice within 1,200 ticks is left down that long, with one line
  (`F-25c4gz: <name> leaves its table at <pos> down for 1200 ticks ...`): against F-25c7a's rounds of set down and taken up.
  Each take-up is said with its count in the life (`... has its table from <pos> in hand (<n> this life)`); the count
  tells how often a life takes it up. The walk back is given 600 of the ticks in which it is asked for, then that table is
  left.
- **Probes before any count** (one play each, not counted): the base stepped for logs in both (TABLE at 2,087 ticks, NONE
  2,080, on the first staging); the change met both on the final code (its table carried from tick 98, the chestplate at
  2,185 and 2,192, one take-up a life).
- **The classes:** three rounds for F-25c4he and this row together (the Prepare, kit and armour classes, with
  `NativeTripKitGameTests` and `NativeShieldWoodGameTests`), with their times; one short gate for F-25c4he, this row and
  F-25c4gg's removal.
- **The mark** (e40c18): as above, 5.8 or fewer minutes a later life = done, 9.3 or more = back.

## Results

- **The count** (Actions run 52129871551; job logs read):
  - The base (F-25c4he's head with the fixture, `ad660e84b`), ×10: TABLE and NONE each failed 10 of 10, its table not
    carried, a step for logs after its first step toward iron (TABLE at 458 to 2,263 ticks, NONE at 455 to 2,105).
  - The change (`9ea151c7b`), ×40: TABLE and NONE each 40 of 40, its table carried at its first step toward iron, no step
    for logs in the 12,000 ticks, the chestplate made at 2,183 to 2,190 ticks.
  - **Take-ups:** one a life in all 80 plays ("has its table ... in hand (1 this life)"); the stop on a spot taken up twice
    never came.
- **The classes three times** (Actions run 52130031264, at `9ea151c7b`, with F-25c4he's): `NativeTripKitGameTests`,
  `NativeWeaponGiveUpGameTests`, `NativePrepareMakingsGameTests`, `NativePrepareSpareGameTests`,
  `NativeFoodLookEndGameTests`, `NativeFurnaceTakenGameTests`, `NativeShieldWoodGameTests`, `NativePlateFirstGameTests` and
  `NativeTableAlongGameTests`: 34 of 34 cases in each round, 615, 617 and 609 s.
- **The gate** (F-25c4he, F-25c4gz and F-25c4gg's removal, run 52130077432 at `9ea151c7b`): **passes**, 3 runs a side,
  498 scenes on both; nothing over a threshold; 116.0 failing a run on the branch against 124.3 on main (p 0.965). To read:
  e40a20-79a9aad-31102026-echo-82240, 9 against 5 of 10 alone (p 0.070). None of these rows' own lines printed in its
  scenes, so it was not seen to act there; sent for a read.

## Remaining

- Review and merge; the mark, in e40c18.
