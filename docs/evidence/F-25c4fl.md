# F-25c4fl — Echo's pocket: shut in a small air pocket under water with the makings of a pickaxe

Open 2026-12-23. Filed by Claude (STRONGHOLD), at the lead's word. Part 2 built and counted, its gate to come; parts 1 and 3 no code.

## What was seen

Three corpus scenes, one place: world 202's Echo (`e40a20-79a9aad-202-echo-134060`, `-138700`, `-143360`). It stands in an air pocket; the next air is some 11 blocks along a flooded way and
6 to 8 up, round a bend it has not seen past. Each scene alone, ten a side, out of its 8 blocks at all, late counted:

| main `8fbcdc30` | `7cf60103` | `bf278b49` (it turns back, [F-25c4eo](F-25c4eo.md)) |
| --- | --- | --- |
| 0 of 30 | 6 of 30 | 0 of 30 |

- **On `7cf60103` and `bf278b49` alike** the start check refuses the swim at the mouth, 12 to 22 times a run, and it waits: "no way out yet, head out and looking".
- **Now and then** the dry ground it picks is near enough to pass that check. `7cf60103` then swims through blind and is out in about two seconds of the console's time. `bf278b49` turns back at 12 to 13 counted
  blocks with 210 to 218 of its 300 ticks left, one-sided p 0.012 for the difference.

## Part 1: how the way back is measured

`AirMemory.blocks` adds the steps along each axis, so a diagonal step counts 2 where it is about 1.4. Echo was charged 12 to 13 blocks for a way of some 9. By true length it swam at 9.3 to 9.7 ticks a block.

| Swim | Ticks a block | From |
| --- | --- | --- |
| Level, going out | 10.0 (slowest 11.4) | 30 runs of TOO LONG, read every 10 ticks |
| Level, going back | 11.4 | the same 30 |
| Down | 5.0 (slowest 6.7) | 40 runs of ROUND THE CORNER |
| Up | not measured apart | |

So the 12 ticks a block is about right for a level swim, and the measuring is what to mend. The 60 kept stay. A change here means the diving counts again from zero.

## Part 2: the pocket itself

Its bag (`-138700`): a crafting table, **7 oak logs**, a shield.

**Read 2026-12-23, from the scene's recorded ground: it is not walled in.** Heights are the scene's own, its feet at y 8. The water's top cell is y 9, open air over it at y 10 and 11 (x 15 and 16, z 15 and 16).
Beside that, at z 16, a tunnel two high runs off east from x 17 at y 11 and 12, then up a stair, x 17, y 13 to 16, north. By its shape it was dug. Its floor is the top of the block at y 10: **two blocks over the
water's top cell, one more than a swimmer gets up.** One block to stand on at y 9 is all it lacks.

Why it waits:
- **The block to stand on** (`outWithoutAWalk`, `placeBlock`) may be stone, dirt, sand or gravel. Logs are not among them, and it has nothing else.
- **Nor could it be put down as asked:** the one cell asked about is straight under its feet, with water on every side and nothing solid to place against. Against the under side of the block at x 17, y 10 one goes in at
  y 9, and the next beside that one: two logs.
- **The dig** (`Digger.climb`) refuses every block with a liquid beside it, and here all in its reach have. That rule is right, and stays.

So the first gain is not the pickaxe but the logs themselves: two of the seven, and it walks out by the tunnel. No swim, nothing unseen.

## Part 3: under water already, the start check refuses it (now its own row, F-25c4fw)

505's Sol (`f29e-on-4h-505-sol-40984`) begins the scene under water. In the one drowning read on `bf278b49`, the check refused two swims to dry ground for breath, a third way made no headway for some three
seconds, and it drowned where it was. Staying is no safer there. Drowned, ten a side: main 10, `7cf60103` 5, `bf278b49` 3.

## Order of work (the lead's)

1. **Part 2, the pocket:** a pickaxe's worth of logs in the bag of a player that waits to the end. Read why it waits.
2. **Part 1, the measuring:** a diagonal as 1.4; ten ticks a block out and eleven and a half back in place of twelve; the 60 kept as they are. Shown on the 202 scenes against 6 of 30.
3. **Part 3, the start check:** its eyes in water and no air where it is, the best way there is gets taken, long or not. Only a player that can breathe where it stands may refuse a swim.

## Criteria for part 2, for the lead to read before anything is built

**The rule** (accepted by the lead, 2026-12-23): afloat with no walk out, a ledge it has seen that stands one block too high over the water: a block of its own goes into the water's top cell beside it, or two where the
first needs one to go against, and it goes up from there. It puts down stone, dirt and the like first, then planks, then logs; never its table, and its last log only with its health or its air going. Only what it has
seen or touches this time in the water counts: the ledge, the cells over it, the face a block goes against. With nothing to put down it says once what it lacks ("nothing to stand on") and waits as before.

**Its end:** in one time in the water at most three blocks put down, six moves aside, six refusals; past any of them it is out until it has stood dry, and says so once.
Up the step its last block made it still goes; only refusals end that too (the lead's find, mended after the count was sent on `0fac52ef`; that count stands if "no further up to the ledge" is said in none of its plays).

Built in the core's `LedgeStep` (the geometry and the end, six unit tests) and `PortalRunCampaign.upToTheLedge`. It is asked both where walks out were refused, as Echo's were, and where there was never one to ask for.

1. **POCKET** (STAGED: a flooded room, a pocket of air, the ledge two over the water's top cell, 7 logs and a table): `e5cb76f1` 0 of 10 out in 1,200 ticks; the new Java 20 of 20, on the ledge, unhurt, at most 3 logs used. To join CI the four cases want 40 of 40, played at once.
2. **STONE** (the same with 7 cobblestone): the new Java 20 of 20.
3. **BARE** (the same with nothing to put down): it waits as now, 20 of 20 alive, its table kept, and says once what it lacks.
4. **LOW LEDGE** (the ledge at the water's edge): 20 of 20 out by a walk, no block used.
5. The three 202 scenes alone x10: Echo out in at least 24 of 30 (`7cf60103` 6 of 30, main and `bf278b49` 0 of 30).
6. The water cases of F-25c4eo x3 and the classes x3, all pass; one gate. The air-first class (F-25c4et) x20, as the rule acts in one of its cases: at least 19 each, and its ticks and least air beside those of `8d390e1b`
   x20. In first runs its Overhang came to 227 air in two of three, where it had been 273 or 274 in all twenty.
   Read before the count: not of this rule. It says no ledge line there, and `e5cb76f1` without the rule came to 227 in one of four, the class alone; the new Java 273 in four of four. The player goes back under the overhang
   as it explores south for logs. The case's own bar is 100.

### Part 2 counted (2026-12-23, Actions 51340030209, `0fac52ef`): met

| Set | Result |
| --- | --- |
| POCKET and STONE, before x10 (`e5cb76f1`) | 0 of 10 each |
| POCKET x40 | **40 of 40**, up after 47 ticks (45 to 167), 2 logs each time |
| STONE x40 | **40 of 40**, up after 45 ticks (42 to 46), 2 blocks |
| BARE x40 | **40 of 40**, waits its 1,200 ticks alive, its table kept |
| LOW LEDGE x40 | **40 of 40**, out by a walk in 39 ticks, no block |
| 202 Echo, the three scenes x10 | **out in 30 of 30**, its goal going on after 98 to 713 ticks. `7cf60103` 6 of 30, main and `bf278b49` 0 of 30 |
| The air-first class (F-25c4et) x20 | 120 of 120; ticks and least air as on `8d390e1b`, the Overhang at 227 once in twenty |
| The classes x3, F-25c4eo's water cases among them | **1,053 of 1,053** |

"No further up to the ledge" was said in none of the 103 logs, so the mend made after the count was sent (`5dd3bce4`) cannot have acted in it, and the count stands for it.

## The gate: passed (2026-12-23)

Run 51354706277, `f6628403` against #929's head `e5cb76f1`: all scenes p 0.95 (118 failing a run against 126), no kind of death over its line, eighteen scenes alone and none at 0.01. No death within 200 ticks after one of this change's lines.

One scene was marked to be read: `e40a15-dbf4e5c-8675309-kindred-69308`, 7 of 10 failed alone against 3, each slain by a zombie. The change did not act there: none of its lines in any of the ten plays.

**#929 changed after this gate began:** a player held to a low way swims up to breathe, and on a level way under water it sinks to it. That is on neither side here. **The gate stands** (the lead): this change is in `LedgeStep` and `PortalRunCampaign`, #929's two mends in `NativeGoToSkill` alone, and neither reads what the other changed. On
the head with both, and main `69a580f0`: the four cases here and the whole pool class, HELD DOWN, STILL ROOF and LEVEL LEG among them, 12 of 12, ten times.

## Criteria for part 1, the measuring: written, not started (the lead: it waits until something shows it is needed)

**What it would still buy is less than when it was ordered.** Echo gets out by the ledge now, 30 of 30, with no swim. The turn-back line was said in 4 of 488 corpus scenes, three of them that pocket, and in none of eleven long runs of 707's
shaft on `e5cb76f1`. So the first step is a measurement, and building waits on it.

0. **MEASURE** (STAGED, no rule changed): a swim with its head under, level straight, level aslant, up, down, and up aslant, twenty of each, read every tick. The figures are the slowest tenth of each, rounded up. Up has never been measured apart.
1. A way's length: a step aslant 1.41, one up or down 1. The way back and the way out each at its own figure from step 0. The 60 kept stay. Unit tests on both, the way out's nodes too: it counts a step aslant as one block, too few.
2. **BEND** (STAGED: a flooded way that runs aslant, its air in sight only past where it turns back now): the ledge step's head turns back in at least 7 of 10; the new Java 20 of 20 out, its air seen before its true point of return.
3. TOO LONG 40 of 40 and never under 40 air on its way home; ROUND THE CORNER 40 of 40.
4. 202's three scenes x10 with the ledge rule left out (a throwaway branch): for the page beside 6 of 30, no bar, as their air may be out of sight even from the new turning point. With the ledge rule in, 30 of 30 stays.
5. The 27 water cases x20, the flooded cave x10 with no spot over its bar, 505's Sol x10 drowned no more often than now (3 of 10), the classes x3, one gate.

Each part has its own case, its criteria before any run. **No number may let it swim blind again:** a way out has to be seen, as now.
