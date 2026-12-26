# F-25c4ej, slice E: each life looks for food while it still can

Date: 2026-12-23
Agent / branch: Claude (MODES on MOVEMENT), `claude/movement-1223-food-look`, at the lead's word
Read: e40c14 (`7e487ead`, run 51222108962), ten games. **Built and counted; its gate passes.**

## Why the bags were still empty

F-25c4ej's slices A to C were in e40c14 and missed both marks: 21 of 40 visits to the Nether began with no food held (52.5%, the mark 29%), and play with no food in the bag was 54.6% (the mark 26.0%; 65.0% with the new "food in the bag" line counted too).

**The question comes when the player can no longer act on it.** By `tools/corpus/food_looks.py`:

| The 21 empty visits | |
|---|---|
| Never asked: the first dig, for a stone pickaxe, came before the floor's first question, and below ground it gives nothing | 6 |
| Asked, and a look of that life had no time left | 7 |
| Asked, looked, found none (2 of them past the ring, below) | 7 |
| The look broken off by a fight | 1 |

- **Not deaths.** 13 of the 21 came after a death (62%), and 11 of the 19 fed visits (58%). What tells them apart is food gathered in that life: 12 points or more in 18 of 19 fed visits, in 9 of 21 empty ones.
- **Asked before the first dig: 0 of 29 first lives.**
- **The look's time was the whole game's,** two minutes without an iron pickaxe, shared with the stops at herds. 43 of 97 looks ended "its time up" with no step taken, 39 of them after a death.
- **Past 192 blocks from home every way was refused, the way home too:** 52 of the 69 headings that ended 0 blocks out. 36 of the 52 are on seed 101, which had no empty visit, so this weighs less than its number.
- **Stops at herds are no fault:** taken together when within ten seconds, 67 of 91 meetings ended with meat. The line "no game in sight" is an animal out of sight for a moment.
- **Waiting in Prepare with no food step giving a task:** 99 minutes by the WAITING lines. Below ground or in a pit by day 51, night 21, the look spent 15, hurt 9, other 3.

The consoles cannot say whether game stood nearer than a look went.

## The change

1. **Its time is the life's:** three minutes for looks and three for herds, each its own, without an iron pickaxe; both afresh at a death. With 12 points in the bag a herd spends none of it.
2. **The floor is asked before the first dig too,** by day, on the ground, not hurt. Not in a speedrun or a manhunt: there the first dig is as on main. A manhunt's players keep the normal pace, so the runtime tells the plan of the match itself (`PlanPreferences.timed`; checked in `NativeManhuntGameTests` for a hunter, a runner and after the hunt, and failing without the runtime's lines).
3. **A look keeps within 160 blocks of where the looks began,** not 192 of home. The centre stays for 12,000 ticks unless the player works more than 96 off or dies, so that look after look does not carry it away.
4. **The way back toward the centre is always open, in every `explore`,** however far out.
5. **Before going through its portal, below ground by day with a look still to take, it climbs out for it:** once a look, five minutes at most. Not at the work below, whose look came before it dug. Not begun with too little day left: the look's 3,600 ticks and 40 a block of depth, 6,000 at most, before nightfall at 12,500. The depth is the one it has seen (`depthSeen`, F-22c135), never the ground over its head; not known, all 6,000.

Under 12 health is F-25c4ey's (CENSUS 2). Looks while held at the portal are wired by F-25c4ea1 (NETHER LAVA), whose hold has the food steps there.

**When F-25c4ea1 lands,** "nothing to eat and hungry" in `climbForLook` must follow its hold's new sign, or the climb and the hold take turns again: nothing to eat, at any food bar, once the trip is at its crossing, by `StrongholdLeg.holdsCrossing`. F-25c4ea1 is to land second, and changes it.

**Lines a gate reads it by:** `too little day left to climb out for its look`; `its looks keep within 160 of`; `climbs out for its look from`; `up at … for its look`; `its climb for a look given up`; `F-25c4ej: <name> at … explores … back toward`. **Silent:** a longer clock, or the floor asked before the first dig, shows only as `food floor: … before going below` lines with `Explore for animals` where main has none.

## Criteria (the lead's, 2026-12-23), before any counted run

`NativeLifeLookGameTests`; the staging is in its class comment.

| Case | Main ×10 | Branch ×20 |
|---|---|---|
| FIRST DIG: 12 points or more in the bag before its first dig | fails at least 7 | at least 19 |
| SECOND LIFE: its look 28 blocks out | fails at least 7 | at least 19 |
| PAST THE RING: its look 28 blocks out | fails at least 7 | at least 19 |
| BELOW GROUND: up, its look 28 out, no second climb for it | fails at least 7 | at least 19 |
| Guard, NO GAME: a stone pickaxe at most 3.5 minutes after main's median | reported | at least 19 |
| Guard, NIGHT: no look given | at least 9 | at least 19 |

Core tests: three looks in a row never more than 160 from the first one's start; the way back open past the ring; one climb a look; a new life's time.
Related classes ×3, all to pass; then the paired gate.

**Changed from the criteria as sent:** FIRST DIG has four cows, not two, as two can drop less than 12 points.
**Two older limits follow the lead's three minutes,** and nothing else in them moved: `NativeFoodStockGameTests` NONE_CAP 2,640 to 3,960, `NativeFoodLookEndGameTests` CAP 2,400 to 3,600. Neither sits at its limit: over three local runs NONE's work began at 471 to 472 ticks, and the undisturbed look ended at 217. In `FoodStockTest`, two tests of the shared two-minute clock now test the two clocks.

**Local runs, not counted:** the branch 6 of 6 cases; main fails FIRST DIG, SECOND LIFE, PAST THE RING and BELOW GROUND, and passes both guards. NO GAME: a stone pickaxe at 180 to 208 ticks on main, 489 to 589 on the branch.

## The count (run 51254877482, 2026-12-23): every bar met

Main `22138cf8` with the fixture ×10, the branch `fb02e705` ×20.

| Case | Main | Branch |
|---|---|---|
| FIRST DIG | 0 of 10 (down for stone with nothing) | 20 of 20 |
| SECOND LIFE | 0 of 10 (no look) | 20 of 20 |
| PAST THE RING | 0 of 10 (no look) | 20 of 20 |
| BELOW GROUND | 0 of 10 (through its portal) | 20 of 20, one climb in each |
| NO GAME | 10 of 10, a stone pickaxe at 179 to 208 ticks | 20 of 20, at 488 to 694 |
| NIGHT | 10 of 10 | 20 of 20 |

Nine related classes ×3, all passed: food stock, look end, food floor, hungry crossing, herd pair, outing, tools first, stranded return, manhunt.

## A standing test this change turned round, and made stricter

`NativeFactionHubWalkOutGameTests.outOfTheHub…` failed in #918's CI, and 4 of 4 locally: this change's doing. Its control, a home 250 blocks north on wild land, asserted no heading at all. Past the radius there is now the way back toward home, in every `explore`, as part 4 says.

Two assertions, both asked from all four headings a player may start at (the lead's ruling, 2026-12-23):

- **The control:** north, toward home, and no other; reckoned from that home.
- **The case before it, a home 250 blocks west in the safe zone,** had gone quiet without failing: it asked only for some heading, which a far home now gives too. It now asserts that exploring is reckoned from where the player stands, and that a way away from home, east, is given.

**It can fail:** with the hub's own fix (M-06i1) taken out, both of the class's cases go red (local, not counted). With it, both pass.

**Others that might have gone quiet:** the change prints a line whenever it acts, and over the five shards of #918's first CI run it did so in two scenes only: this one, and `NativeToldTreesGameTests` with sand over its notch, which asserts nothing about headings and still reached the notch and refused it. The classes that name an explore step, each run once on this head, all 142 cases passed: ArmFirst, Atlas, CaveLedge, CoveredWalk, Expedition, FactionHubWalkOut, Lessons, LifeLook, ObsidianPickup, PortalCampaign, RespawnCave, StrandedReturn, StrongholdRoomSeen.

## The paired gate (51262816399, `3fa311798` against main `8fbcdc303`): passes

129.0 failing scenes a run on the branch, 126.0 on main, p 0.286; twelve scenes played alone, none over. The nearest was e40c4's 303 Kindred at 218103, 10 failing against 7, p 0.105. The change's own lines were said in 30, 33 and 30 scenes of the branch's three runs, with no death within 200 ticks of one.

## What is expected of it live

**Slice E alone is not expected to meet the old mark of 29%.** If all 15 visits it reaches came good, 6 of 40 would be empty. A look that sets out found game about 1 time in 3, so nearer 16 of 40. In the next ten games:

- the team's first iron pickaxe under 30 minutes at the median (24.0 in e40c14);
- asked before the first dig in at least 25 of 30 first lives;
- looks ended "its time up" with no step taken: at most 5;
- empty visits and the 99 minutes: reported.

## The climb out for a look goes to and fro (26 December, with train 71 in)

`NativeHungryCrossingGameTests`' well fed case and `NativeRodsHomeGameTests`' EATS went red on #918 with main's train 71 in (run 51908903391). Neither main nor this slice alone fails them. The well fed player read its floor as a pit, began its climb for a look, and walked between "to the wall" and "back the way it came" for the rest of the watch, 158 steps in all.

**Why.** Both walks are on one level. At the wall the walk back is asked first, so the climb is never asked for a step there, and never finds that wall to be no way up. Before train 71 the first wall was toward the portal, where it did find that out within five steps.

**What changed it,** by going through train 71 merge by merge, and then by taking out the one line: F-25c6k22, in with #908, no longer counts a portal's own cell as a climb's wall. That is right in itself.

**The mend is this slice's own:** its climb had no end but five minutes. It is now given up once it has gone neither higher nor to any cell it had not been in for 300 ticks of its own turns (`FoodStock.climbStalls`), and says so. A fight, a meal, a rest or a night between two of its steps does not count: asked again later than its longest step, the 300 begin afresh (the lead). A stair's step in deepslate with a stone pickaxe takes about 140.

| The well fed case | |
|---|---|
| Train 71 in, no mend | fails 3 of 3 here, and on CI |
| With it | through after 465 to 467 ticks of its 600, 3 of 3 |

**The bar, before any count:** both classes 40 of 40, and `NativeLifeLookGameTests` 20 of 20, since its climb is the one this must not end early. One gate beside it.

**The count: met, the second time for one case** (`cc06fdb2d`).

| | Plays | Passed |
|---|---|---|
| The well fed case; EATS | 40 each | 40 each |
| The other cases of both classes but Forager | 40 each | 40 each |
| `NativeLifeLookGameTests`, six cases | 20 each | 20 each |
| Forager, first (run 51918450830) | 40 | **39** |
| Forager on main, `69a580f09` (run 51923564491) | 100 | 99 |
| Forager, from zero (run 51927079682) | 40 | 40 |

In its one failure here Forager killed its cow, picked up only the leather, left the beef and crossed hungry; no line of this mend came. Main's one failure is of another kind: it ate the beef, dug about for more animals and never crossed. So main cleared nothing, and the case was counted again from zero (the lead's rule, set before main was played). Both are under one in 50, so neither has a row.

**Its paired gate passes** (run 51918443837, `cc06fdb2d` against main `69a580f09`): 121.0 failing scenes a run against 129.0, p 0.962; no kind of death over its threshold; thirteen scenes played alone, none over; no death within 200 ticks after a line of this change. The climb's own lines came in none of its scenes, so the gate says only that there is no broad harm.

**Not mended:** the same to and fro is open to main's other climbs, which end by their own clocks or the stuck watchdog. Nothing here says how often it comes in a real game.
