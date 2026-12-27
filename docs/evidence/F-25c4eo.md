# F-25c4eo — Held at the top of a waterfall

Date: 2026-12-22
Agent / branch: Claude, RUNNER 2 (claude/no-pickaxe-figure-1222), at the lead's word
Build: the traces are from main `6927f5d8`
Status: open; the change built, its criteria below set down before any counted run; no count yet

**What the four changes do, in one figure:** 505's Sol, under water when its scene begins (`f29e-on-4h-505-sol-40984`), drowns 10 of 10 on main `8fbcdc30` and 3 of 10 with them (`bf278b49`; one-sided p 0.0015).
**And their price:** 202's Echo, shut in an air pocket, got out late in 6 of 30 before the turn-back rule and in 0 of 30 with it, as on main ([F-25c4fl](F-25c4fl.md)).

## What happens

Seed 202, two separate runs of the same build, the same cell both times: **-94, 36, 46**.

| Run | Player | Ticks | How it ended |
| --- | --- | --- | --- |
| e40c12, container | Kindred | 36520 to 94623 (48 game minutes) | shot by a skeleton there |
| e40c12r, runner | Echo | about 243000 to 273716 (26 game minutes) | killed by a spider there |

Echo's whole stay round that shaft was 51 game minutes (ticks 212286 to 273716), half of it on this step.

- The step is "Get out of the water: to dry ground" throughout. Its targets are dry cells 13 to 15 below, at Y 21 to 23
  (-87, 21, 44; -92, 23, 45; -91, 23, 45; -90, 22, 45 and others, in turn).
- Each walk logs "stuck count 1 at -94, 36, 46 (no progress) (F-22c131)" and on, about every 80 ticks, then ends "Route to … is
  blocked" or "no progress after 0 local recoveries". The next is given at once.
- Kindred came to it on a walk "Back to where it saw iron ore at -100, 47, 40", which ended "In deep water; up for air first".
- Digging and walking there are not otherwise refused; no other step is offered while the water step holds.

## The ground

Both kept worlds agree. The slice at z = 46, x from -99 to -87; W is a source, w a flowing or falling cell, # rock:

```text
        -99 -98 -97 -96 -95 -94 -93
  Y 38   .   .   .   .   .   .   #
  Y 37   .   .   .   .   .   w   #     the spring is at -94, 37, 47 (z = 47)
  Y 36   .   .   .   .   .   w   #     <- the player
   ...   .   .   .   .   .   w   #     13 more cells of falling water
  Y 23   .   #   #   .   .   w   #
  Y 22   #   #   #   w   w   w   #
  Y 21   #   #   #   #   #   #   #
```

At z = 45, beside the fall, every cell from Y 23 up to at least Y 40 is air.

## The banks, and what each player had to place

| Case | The bank | To place | Tool |
| --- | --- | --- | --- |
| 202 Kindred, container | none at its height: rock to the east and south, open air to the west and north; the floor 13 to 15 below | cobblestone 100, gravel 23 (in its hands at its death there) | two stone pickaxes, a wooden one |
| 202 Echo, runner | the same cell | cobbled deepslate 57, dirt 27, gravel 7 (at its death there) | none seen |

A third stay was first filed here and is now its own row, [F-25c4ep](F-25c4ep.md): out of the water and straight back in.

## What is not known

Whether the body keeps itself afloat (a swimmer at the top of a fall rises), or the route down is one it cannot follow. The
fixture should show which.

## Where the traces are

- Container: `claude/corpus-data-e40c12-consoles-1222`, `e40c12/e40c12-6927f5d-202-console.txt.gz`.
- Runner: `claude/corpus-data-e40c12r-consoles-1222` at `fdda545e`, `e40c12r/e40c12r-6927f5d-202-console.txt.gz`; the ground
  `e40c12r/portal-doorstep/202/r.-1.0.mca` (the same region holds both places).

- Snapshots: `e40c12r/snapshots/202-Echo-273878/` (its death there).

## The cause (2026-12-22, STRONGHOLD)

Read from the code, four stays of e40c13 and their saved worlds, and one throwaway probe on main `262cc554`.

- The route search offers a move straight down through water (`Navigator`), and the walk could not make it: `NativeGoToSkill`
  pressed jump whenever the head was under, whatever the way did next. A body that began to sink was swum back up.
- The water step then picked the next dry cell, and the next. Its other ways out come after that walk, so were not reached.
- The body never had a player's swim down either: vanilla gives a sneaking player's push down in water on the client only.

| e40c13 stay | Held at | Minutes | How it ended |
| --- | --- | --- | --- |
| 606 Sol | 280, 12, -8, a fall of over 20 | 228 | the game's end; 1,173 walks refused |
| 707 Kindred | -7, 61, 34, a fall of 3 | 53 and 38 | shot there; then another step walked it a block aside |
| 8675309 Kindred | 27, 46, 65, a fall of 14 | 22 | a zombie came, it left the column and came down |

The ground is as each game ended. 707's water there sits a little differently from what its stuck cell suggests.

Seen live again on train 62's main (2803b8ce), in CI SPEED's kept world 707, as the lead passed it on, not read here: Sol at the top
of a one-wide shaft with water falling down it, -14, 69 to 70, 63, for about 24,000 ticks, 20 of the run's 30 minutes. Each refused
walk was searched afresh up to five times: 9.6 of the 13.3 seconds of walk search in its late ticks. CI SPEED is asked to play that
world on this branch at `57fdfc22`; what comes of it goes here before the gate.

## The change

1. **Swimming down.** `NativePlayerBody.dive` holds sneak and gives vanilla's own push (0.04 a tick) in water. The walk uses it
   where its way goes down and there is water under it, never in a column of bubbles, and only when `DiveBreath` says the breath
   it has covers the way to where its head is next out, with 60 ticks kept. It stays in the water all the way; no edge is used.
2. **No walk asked for over and over.** `WalksOut`: after 3 refused from about one place, or 1 with no other left to ask for,
   none is asked for from there for a while (1,200 ticks; 200 with none left). It then puts a block of its own under it to stand
   on, digs a step out of the bank by hand and climbs onto it, keeping to one block until it is through.
   Only the search for dry ground is left out while it holds: the swims back to where it last stood dry (M-06m3) and to a shore
   it sees (F-25c4ec) come first, as on main, and a block or a step once begun before those.
3. **With neither to be done** it waits a second at a time, its head out, says so in the log once a place, and looks again when
   the hold is over. With a mob after it within 8 it does not wait: the rest of its plan has its turn, a fight. (The lead's
   review of `1d2818f4`: waiting through it, it would tread water while it was hit.) A meal needs no such turn: in the
   obsidian well at food 10 with bread, it ate 55 ticks on with that condition and 55 without, two local runs each, so it
   was taken out.

Speeds, one local run each: 0.09 blocks a tick sinking with no input, up to 0.24 with the push, 15 blocks in about 66 ticks.

Also held by this step in e40c13, from another session's reading of the consoles: 505 Sol at -43, 56, 9 and -46, 56, 12, about
18,000 ticks. By the saved world that is no fall but a cave lake 9 deep under rock, a shelf a block over it: part 1 does
nothing there, part 2 may. Why its walks were refused is not read. 8675309 Echo at 27, 33, 65 was at the foot of the same fall
as Kindred's stay.

## The three water changes as one

F-25c4eo, F-25c4et and F-25c4eu land as one pull request, from `claude/water-three-1222`, where their classes and gate run. The
merge first had a line of its own that sent a player under rock to air before the hold here. No case failed without it: with it
the head came out 73 and 77 ticks on, without it 183 and 187, with 115 and 119 ticks of breath left, since walks are held only
where it had air close by and it goes to that at half its breath already. It was taken out; the case, Sunk, is kept as a guard.

## Criteria, set down before any counted run

`NativeFallTopGameTests`, every scene STAGED. Main is measured on `claude/f25c4eo-main-1222`, main and two label names.

| Case | Passes when | Main x10 | Branch x20 |
| --- | --- | --- | --- |
| Deep: 606's shaft, dry ground 15 below | on dry ground, unhurt, in 600 ticks | fails at least 7 | at least 19 |
| Low: 707's, dry ground 2 below | the same in 400 | fails at least 7 | at least 19 |
| Well: walled round, the only way under too long for a breath; 8 cobblestone, no pickaxe | the same in 1,800 | fails at least 7 | at least 19 |
| Shut: the well in obsidian, nothing to put down | waits 600 ticks, head out, unhurt, at most 12 steps before; asks for a walk again in 3,200 | not judged: main has no such step | at least 19 |
| Drowned: Shut's well, a stone sword, a drowned let in at its foot once it waits | the drowned hit within 100 ticks, the player alive at 600 | for the page only | at least 19 |
| Sunk (joint branch only): held in the Well with nothing to put down, digging by hand, put under rock beside it | head out in 260 ticks, breath never under 60, alive at 600 | not judged | at least 19 |

Any damage fails the first three. Then the affected classes three times, all passing, and one corpus gate.

Set after seeing local runs: Sunk's 260 ticks and 60 breath (200 and 100 at first, which it met by 13 ticks); Shut's 3,200 (2,600 at first; it looked again at about 2,670, when the dry cells' own set-aside ran
out). The Well was first a column of bubbles over soul sand, which threw the player about at the surface; it is a flooded bend now.

Local runs, not counted: branch 5 of 5 twice (Deep 87 ticks, Low 38, Well 806 and 807, Shut looked again at 2,650 and 2,667, the
drowned hit after 23); main 0 of 4 once, before the drowned's case; eight water classes on the branch, 18 of 18 once.

## Counted: met

Actions 51212505042, 2026-12-23, branch `6f0afbc6`, main `39346b3b`: branch 100 of 100, 20 of 20 in each of the five cases; main 0 of
10 on Deep, Low and Well, and for the page 10 of 10 on Drowned and 0 of 10 on Shut.

## The classes, for the four water changes together: met

Actions 51224168937, 2026-12-23, `57fdfc22` (main 2803b8ce merged in, the Java patch-id 988953861207f84b before it and after): 70 classes,
292 tests, three times each, 876 of 876.

## The foot of the fall: found by CI SPEED's replay, and mended (2026-12-23)

CI SPEED staged Sol on world 707 at `57fdfc22`, twice, uncounted. It went down the shaft within about a second, and at the foot, -14, 62,
62, two steps undid each other for about 700 ticks, one block from dry floor: "to dry ground", refused, and "up for air". It got
out in the end. No case here had such a foot.

**The cause:** the way out there is two high, its lintel level with the water over the player's head. The walk swam up whenever its
waypoint was level with it or its head was under, so it floated against the lintel and could not go in. Staged by CI SPEED's
table (Foot), the player **drowned** there on `57fdfc22`, in the one local run, a block from dry ground. Main fails the same scene;
it seldom comes to such a place, as it cannot swim down to one.

**The change:** out of the water by a dry way two high, at its own level or lower and a step off, the walk keeps to that level: it
does not swim up, and swims down to it if it is over it. Its breath is not asked: the air is in that cell.

**Criteria, set down before any counted run.** The Java has changed, so nothing counted above for the four carries over: all
sixteen water cases are counted again x20, each at least 19, and the 70 classes three times, all passing. Main x10 for the two new
cases, STAGED:

| Case | Passes when | Main x10 | Branch x20 |
| --- | --- | --- | --- |
| Foot: at the foot of a fall eight high, a dry way two high beside it | on dry ground, unhurt, in 120 ticks | fails at least 7 | at least 19 |
| FootShort: the same with 60 ticks of breath | the same | a guard: passes at least 9 | at least 19 |

Local runs, not counted: branch 2 of 2 on both (Foot 19 and 20 ticks, FootShort 15 and 16); main 0 of 1 and 1 of 1. Then CI SPEED's
stage again on the new head, before the gate.

**Counted against this branch as it was, not main (the lead):** main never swims down to such a foot, so the fault is this branch's own.
Foot is judged on `ff6058ed`, x10, and must fail at least 7; the count begun against main (51237097654) was stopped, unread.

## Held where its way goes on under water, and three falls of e40c14: mended (2026-12-23)

None is counted yet. The first two were found on `57fdfc22` and `6be5926b` by CI SPEED's and REFACTOR's stages, before the gate.

**1. On a ledge in the water (REFACTOR's flooded cave, `NativeDeepWalkGameTests`).** At Y 31 the walk made no progress a block from the
next cell of its way, one down. The body stood on the edge of the block it had come over, sneaking: to swim down it holds the sneak,
and the sneak is what keeps a player from walking off an edge. This branch's own fault. Standing on ground, it now walks off first and
swims down after.

**2. A way further under water than its breath (world 707, the pool at 22, 61, 73).** Sol was about it for 2,900 ticks. Its way to the
portal went some 40 cells under water; the dive was refused for breath, rightly, and the walk then hung at the surface until it was
counted stuck five times, and was asked for again. Now a walk whose dive is refused looks once for a way with its head out all along,
and with none it ends there ("Route to ... is under water, further than its breath"), so that the plan goes on to its next way. And a
dive made a leg at a time counts the way back from where it already is: each leg was within its breath, and the swim up from the foot
was not (seen in this scene before it was walled: 23 down a fall off the recorded ground's edge, health 20 to 14 on the way up).

**STAGED:** `NativePoolGameTests` on the run's own ground (e40c11r's world 707, x -16 to 40, y -58 to 84, z 48 to 96, its outermost
cells bedrock), its own lit portal in it.

**3. The falls players were held at in e40c14** (main `2803b8ce` and #882; 115 stuck minutes "in deep water, no way to dry ground"): 606
Kindred at 280, 12, -8, 67 minutes and to the end of its game; 8675309 Sol at 27, 46, 65, 29; 404 Sol at 147, 43, 9, 20 and to the end. All
three are this row's own fault, the walk down from the top of falling water. Each is staged on that game's own ground, 49 across, as
it was left, with a pickaxe, 64 cobblestone and bread, its home set elsewhere (set down in the water, a scene's first cell was its home, and
it swam back up the fall to it in 3 runs before that was seen; and with wood in its bag: with none, its next errand is a climb for logs, and in 2 runs of 19
it climbed back up 404's wet shaft for them after it was out).

**The low way is wider:** a way two high and no more under a solid block is gone through at its own level, flooded or not. Under a sill with its air
beyond, it swam up against the block (F-25c4et's page). The walk says so once: "keeps to the low way".

**A flooded tunnel is asked about at its mouth** (the lead's reading of `f498a786`). The low way made wider let a walk into a flooded tunnel at its own level with
its breath never asked: the check was only on the way down. **STAGED** (`NativeLowTunnelGameTests`): solid stone, a pool, a tunnel two high of thirty blocks out of it, and a
dry way round so long that the route takes the tunnel first; the walk alone, no goal to stop it. Begun at the tunnel's level on `f498a786` it swam 15 in and
drowned; begun on the bank it was asked, and went round. Now it is asked wherever the next cell is a flooded low way and there is air straight over the player, and
never under a roof, where a stop would be worst. Its breath too short, it looks for a way with its head out, straight up from where it is allowed, or the walk ends.

**A level step that cuts a corner under a block** (found, staged and first mended by LOOPS: e40c14's 505 Sol, 81 minutes in a pool at -82, 62, 35, its own shelter's
cobblestone on the edge). The way out goes one down, then level and slantwise under that block, over neither cell of the step but over a corner of it; the low way looked only
straight over the next cell, so the player floated up and bobbed there. It now looks over the corners of a level slantwise step too, and asks for breath at the mouth as for the rest.
**STAGED** (`NativeShelterPoolGameTests`, LOOPS's, on that game's own ground). The one walk is counted and is the only case taken in here; the whole player's stays with LOOPS for F-35c2, as it fails about half the time for that row's reason: once out it goes back in, "Walk to
the portal" and "Make a way" by turns across the pool, which is F-35c2 (LOOPS). Local: the walk out after 39 ticks in every run; the whole player at most 1,500 of 3,000 ticks in the pool in 6 of 11 runs
with this mend, 4 of 4 by LOOPS's runs of `f498a786` without it, none of 4 on main.

**Criteria, set down before any counted run.** Everything is counted once, on one head. The counts begun on `f498a786` (51253414019), `89e976c4` (51255592458) and `86ca86c5` (51264406411) were stopped: the code under them has changed. Main 8fbcdc30 is merged in before it.

| Case | Passes when | Before, x10 | Branch x20 |
| --- | --- | --- | --- |
| Foot | as above | `ff6058ed` fails at least 7 | at least 19 |
| 707's portal pool | at most 1,500 of 3,000 ticks about the pool, alive | main fails at least 7 | at least 19 |
| 606's, 8675309's and 404's falls | out of the water 100 ticks running inside 1,200, unhurt till then; in it at most 1,200 of 2,400 | main fails at least 7, each | at least 19, each |
| A tunnel of 30, from the bank and from its own level | never in it, there by the dry way, unhurt | `f498a786` x10, from its level: fails at least 7 | at least 19, each |
| 505's pool, the walk up onto the bank | out of the pool inside 600 ticks | main fails at least 7 | at least 19 |
| A tunnel of 8 | swum through, unhurt | a guard | at least 19 |
| The other 17 water cases | as on their pages | counted before | at least 19, each |
| REFACTOR's flooded cave, x10 | "No spot, in any of the ten, with more than 40 goal lines and 5 or more 'no progress' lines" (the lead's words); its time beside it | `ff6058ed`: held in ten of ten | ten of ten |
| CI SPEED's staged shaft, twice | in the water no longer than main | `6be5926b`'s two runs | both |

The portal pool's "before" was first written as `ff6058ed`. With the scene walled round, that head passes it narrowly (1,359 ticks about the pool, one
run; 2,141 unwalled), so it is judged on main, before any count.

**The flooded cave in its whole shard** (REFACTOR's find: on #906's old head `bbdcff0e` it was red 2 of 2 on Actions, about 1 in 37 elsewhere; the ten above play its class alone). The
shard's 74 classes together, Actions 51270823162: `bbdcff0e` x6, main 8fbcdc30 x4 for the page, `8d390e1b` x6. **Criterion, set down before it ran:** `bbdcff0e` fails the case at least 3 of 6, or
it proves nothing; `8d390e1b` passes 6 of 6 with no spot over the bar.

Local, not counted. Main fails all five of the live places (1 run); `ff6058ed` fails the Foot, the sill, 404's fall and 707's drowning (1 run). The
branch passed all 24 cases in its last 2 runs: 606's fall out after 163 ticks, 8675309's 78, 404's 742 (98, 83 and 651 with wood); 749 ticks about 707's pool, at a full breath.

On `84c59443`, a step before this head: REFACTOR's cave x10, no spot over the bar and no "no progress" line in any run, there in 1,901 to 2,298 ticks (`ff6058ed`:
2,277 to 3,553; main's ten 2,826 to 4,312). CI SPEED's shaft twice: the foot left within some 60 ticks, no water step longer than about a second. Sol started in the pool it
drowned in was dry by tick 246; main, started there, drowned at tick 601 (one run each).

**404's 742 ticks:** no one step holds it. Its shaft is a stair of single steps with a stream down it: at most of them the walk out makes no progress for 40 ticks, and the climb
for logs takes a turn between. It goes down all the while.

**Left, and not this row's:** just past the shaft's foot Sol paces a wet corridor (-12, 56, 58 to 62), "Walk to the portal", "Make a way" and "Climb" by turns: some
3,500 and 600 ticks in those two runs, some 260 on main, which seldom gets down there. It moves all the while; no walk is without progress.
Started dry beside it (CI SPEED, 6,000 ticks, twice a side), main is about it for longer: 5,434 and 5,097 ticks, `84c59443` 4,223 and 3,712. It is F-35c2 (LOOPS). On `f498a786`, the shaft twice
more: no water step of 3 seconds, no death in water, dry about a second after going in; the corridor some 5,700 and 400 ticks.

## Counted once, on one head: met (2026-12-23)

Actions 51268895898, `8d390e1b` with main 8fbcdc30 in it. For all four water changes together.

| Set | Result |
| --- | --- |
| Branch x20, the 27 water cases | **540 of 540**, 20 of 20 each, the skeleton guard with them |
| Main x10, the six live places | 0 of 60: 707's two pools, 606's, 8675309's and 404's falls, 505's walk; the three tunnel cases, for the page, 0 of 30 |
| `ff6058ed` x10 | the Foot 0 of 10, the sill 0 of 10; for the page, 404's fall and 707's drowning 0 of 10 each, 707's portal pool 4 of 10 |
| `f498a786` x10, the tunnel from its own level | 0 of 10 |
| The branch without the last mend of F-25c4et x10 | that case 0 of 10 |
| REFACTOR's flooded cave x10 | 10 of 10, no spot over the bar; at most 2 "no progress" lines at any; there in 1,787 to 2,396 ticks |
| The classes x3, 78 and the two new | **1,011 of 1,011** |

Counted on the scenes with wood in the bag for the three falls, as written above. CI SPEED's shaft was last run on `f498a786`; it is asked for twice more on this head.

## Air it has not seen is none: found by CI, criteria set down before any counted run (2026-12-23)

`gametests (4)` went red on `7cf60103`: `NativeAtlasGameTests.ironItSawAcrossDeepWaterItCannotClimbOutOfIsLetGoAfterAWalkOrTwo`. The class
alone, run here: `7cf60103` fails 7 of 12, main `8fbcdc30` 0 of 11.

- **The scene:** its channel is twelve deep, the stone at its two ends three deep, so its water ran out under them.
- **The player:** both builds plan a way down the channel, out under the near wall and on along the floor of the test world, which does not
  reach the iron. Main bobs over it. `7cf60103` dived. Four more failing runs, traced: head under 117 to 118 ticks, least air 179 to 180 of
  300, health 20; the first air past the water came in sight only at Y -49, eleven blocks down.
- **The fault:** `breathFor` counted that air before the player had seen it. With it, 210 of 300 ticks; with the way back in its place, 486.

**The rule (the lead's):** the start of a dive is as it was. Under water, the next air on its way counts once it has had it in sight; until then
its breath must cover the way back to its last air, with the 60 ticks kept as before. When it is about to no longer, it turns round, swims back to
that air before any other way out of the water, and that way is too long for it until it has stood on dry ground 16 blocks from where it turned, or has
that air in sight.
It says when it dives (two blocks down or more, once a walk; how far, its breath, whether its way gets there) and when it turns back.

**Two limits.** It turns back only while something keeps its way back and swims it there: a goal, a build or an iron errand; a walk alone goes on as
before. The line for a dive is for a way down; a level swim into a tunnel says none.

**Criteria.** Both cases are STAGED (`NativeSeenAirGameTests`).

1. TOO LONG (a flooded tunnel, its air round a corner and up a shaft): `7cf60103` fails at least 7 of 10, past the point where its breath covers the
   way back with no air seen. The new Java 40 of 40: back at its own air, alive and unhurt, not in the tunnel again within 1,200 ticks.
2. ROUND THE CORNER (the channel with the gap left open): the new Java 40 of 40 down, out and alive, never past that point with no air seen. A guard.
3. The 27 water cases x3 on the new Java, all pass. Where the turn-back line is said in none of a case's runs its count of 20 stands; where it is
   said, the case is played to 20 again and passes at least 19. Known already from the first runs: a Faller's and a Pooler's case.
4. The iron test with its channel closed at its ends: 40 of 40 on this branch, the first 20 on `7cf60103`; 20 of 20 on main, the first 8 done.
5. The classes x3, all pass.

6. The flooded cave x10 on the new Java: all pass, no spot over the bar.
7. The corpus on the new head alone, all scenes, three rounds: where the turn-back line is said. In none, gate 51281569594 (`7cf60103`) stands for
   the new Java; in 1 to 15, those scenes x10 a side, `7cf60103` against the new head, by the gate's rule for one scene; in more, a new gate.

The flooded cave in its whole shard (51270823162): **criterion not met**. The old build's test failed 0 of 6, so the run says nothing of that red.
Beside it: held at a spot over the bar, old build 6 of 6, main `8fbcdc30` 4 of 4, `8d390e1b` 0 of 6; there in 3,764 to 4,354, 3,770 to 4,330 and
1,829 to 2,469 ticks.

### Counted (2026-12-23, Actions 51306718985, `bf278b49`): met but for one test of the classes

| Set | Result |
| --- | --- |
| TOO LONG, before x10 (`7cf60103`) | 0 of 10 |
| TOO LONG, new x40 | **40 of 40** |
| ROUND THE CORNER, new x40 | **40 of 40** (before, for the page, 10 of 10) |
| The iron test, ends closed | 40 of 40 on this branch, 20 of 20 on main ([F-25c4az](F-25c4az.md)) |
| The pool and fall cases x20 | 260 of 260, the class of the Pooler and the Faller among them |
| The other water cases x3, in the classes | all pass; the turn-back line in none, so their count of 20 stands |
| The flooded cave x10 | 10 of 10, no spot over the bar |
| The classes x3 | **1,040 of 1,041: not met as written.** `goalWalksBackUpTheWayItCameWhenItsPickaxeBreaksBelow` failed once: a dry stair, no line of the water rules in its log; it looked round first, then wore its last pickaxe out climbing for logs at the stair's top |

**What the rule is for.** In TOO LONG the old Java came out alive at the far end. This rule does not save a life there: a player must not act on air it has never seen.
So what it costs is the question.

| Where | `7cf60103` | `bf278b49` |
| --- | --- | --- |
| Pooler, 707's pool: ticks till its head is out | 77 (76 to 77) | 77 (76 to 77); turned back in 20 of 20 |
| Faller, 606's fall: ticks till out | 98 (95 to 98) | 98 (95 to 98); turned back in 1 of 20 |
| Flooded cave: there in | 2,033 (1,787 to 2,396), 10 of 10 | 2,164 (1,822 to 2,940), 10 of 10; turned back in one run, the 2,940 |
| Corpus, three rounds of the new head | | said in 4 scenes, 6 times |

Those four scenes alone, ten a side:

| | main `8fbcdc30` | `7cf60103` | `bf278b49` |
| --- | --- | --- | --- |
| 202 Echo out of its pocket, late counted (`e40a20-79a9aad-202-echo-134060`, `-138700`, `-143360`) | 0 of 30 | 6 of 30 | **0 of 30** |
| 505 Sol drowned (`f29e-on-4h-505-sol-40984`) | 10 of 10 | 5 of 10 | 3 of 10 |

**It costs Echo the late ways out it had on `7cf60103`** (one-sided p 0.012); main has none. That is [F-25c4fl](F-25c4fl.md).

## The flooded cave: the long climb gone, the circle not

Read from the logs, his goal lines counted (one each time the step changes, not separate climbs). The first row's runs are on `8d390e1b`, the same Java as `7cf60103`.

| Build | Runs | "Climb to find another way" | "Make a way to the portal" | Highest Y | There in |
| --- | --- | --- | --- | --- | --- |
| `7cf60103`'s Java | 16 | 63 to 221 | 159 to 254 | 32 to 39 | 1,787 to 2,469 |
| `bf278b49` | 10 | 64 to 214 | 170 to 242 | 32 to 39 | 1,822 to 2,940 |
| main `8fbcdc30` | 4 | 112 to 117 | 267 to 318 | 103 | 3,770 to 4,330 |
| `bbdcff0e` | 6 | 110 to 127 | 261 to 324 | 103 | 3,764 to 4,354 |
| Three red runs of CI, none with these changes | 3 | 109 to 124 | 365 to 402 | 95 to 103 | not in 5,000 |

**It no longer makes the long climb, 26 of 26, and still circles.** Not "mended": at about one red in sixteen, 26 clean runs come by chance one time in five. The circle is
[F-25c4fm](F-25c4fm.md).

**The mark for a red here is the highest Y.** With these changes in, a red of `outOfAFloodedCaveItComesOverToThePortalFarBelow` where the Caver never went above Y 39 is a new
fault and is read, not run again as a known one.

## The other reds and replays on this branch's heads

- `gametests (1)` on `7cf60103`, `NativeToolsFirstGameTests.withOneLogItMakesItsPickaxeBeforeGoingForGravel`: not of these changes. It is F-25c6k16d, mended in #922.
- CI SPEED's shaft on `7cf60103`: clean twice, dry in about 2 seconds, no deaths.
- The corridor past the shaft's foot, on `7cf60103`: three of its first runs looped at 5,000 ticks or more, two of six on `f498a786`; three more looped at 4,384 to 5,136. With F-35c2 on top none
  of six looped (479 to 749 ticks). It is F-35c2's.
- 707's shaft at 24,000 ticks on `375d9a5f`, these changes as on `7cf60103` in it: 6 of 6 through the portal. No set without them, so it does not show their share.

## The gate's five deaths near a line of these changes, read (2026-12-23)

From gate 51281569594's six whole runs. The lead read them by hand with `paired.py` before its last stage: 392 failures against main's 384, p 0.31, no kind of death over a threshold.

- `31102026-kindred-22521` dies 3 of 3 on both sides, `707-sol-10569` 1 of 3 on both. Not of these changes.
- **`31102026-kindred-17463`:** slain by a spider 3 of 3 with the changes, 1 of 3 on main, with 2 health, no weapon, in the water as it begins. **Two of its three deaths came within 200 ticks of an F-25c4ep line** (127 and 4), and
  main has no such line, so by the ten-second rule it had to be read. In all three it was ashore 3 to 6 seconds in, about as on main. One death was in its half-dug shelter; two came some 700 and 900 ticks in, on a second trip into
  the water, driven back in by a husk and the spider.

That scene alone, ten a side, on one machine (a look, not the gate's verdict):

| Build | Slain | in its first 200 ticks | within 200 ticks of an F-25c4ep line |
| --- | --- | --- | --- |
| main `8fbcdc30` | 6 of 10 | 4 | none in main |
| `7cf60103` | 3 of 10 | 1 | 1 |
| `e5cb76f1` | 4 of 10 | 1 | 2 |

**The lead's ruling: no fault of #929's, and it does not hold the gate;** the gate's own ten a side still have their say. The mob's turn stays as it is.

## The gate failed: held down in a pocket until it drowned (2026-12-23)

Gate 51281569594 on `7cf60103` against main `8fbcdc30`: **stopped by one scene,** `e40a20-79a9aad-404-kindred-99080`, 10 of 10 failed alone against main's 0 of 10, and 3 of 3 against 0 of 3 in the whole runs. All else level: all scenes p 0.31, drowned 11 against
15. `e5cb76f1` fails it too: 5 of 5 played alone here, and 6 of 6 whole runs of LOOPS's gate 51359312506, which also hold #936.

**What happens,** each step logged with its place, its speed and what it touched. The player clears its portal frame's place in rock; water comes in; it steps into the pocket it has cleared, on by a way two high and no more.

1. The current presses it north, its walk goes west: it is pinned on the corner of a block between. The same on main, in the same place, as long.
2. **On main it swims up as it pushes:** 0.2 of a block higher, its head is out, its breath stays at 300. **With these changes it keeps to the low way,** on the floor, its head under. The walk gives up after some 200 ticks, with 84 ticks of breath left.
3. Under water with its breath under half counts as a danger, so main's own hazard retreat takes the body from its goal: a step west, onto the same corner. It has no end of its own. "Up for air" is planned, and never gets the body. It drowns with air one block north.
   On main its head is out, so no retreat begins, and it steps aside.

So "up for air" was not too weak, nor the air out of reach: another task held the body. That its air is said to be "out of reach" one block off comes of the time a swim for air is given, which runs from when it is planned, though the walk still had the body.
Main's retreat without an end under water is noted for a row of its own; nothing here needs it once the head is out.

**The mend** (`NativeGoToSkill.upForBreath`). A walk held to a low way, that has got nowhere there once (a stuck count), its head under and its breath down to 200 ticks, with air over it in that very place, swims up for that air until its breath is at 280 or it is a waypoint on.
A swim for air keeps to the low way. It logs a line each time: "gets nowhere on the low way, its breath N: up for the air over it".

- **Air over it** means its eyes come out of the water, straight up: the game's own test for a head under water is the eyes' height against the water's, nothing taken off (`Entity.isSubmergedIn`, 1.21.1). Under a block a body 1.8 tall has its eyes at 0.82 of the cell:
  flowing water of level 7 stands at 0.78 and leaves room, still water at 0.89 leaves none.
- **It has an end.** Its head not out in 40 ticks, it takes the low way again and does not let go a second time at that waypoint. No case stages this: with the test above right, none was found where it is needed.

The first form (`19794bec`) took any water under 0.95 of its cell for room, still water under rock too, and held to it without an end: found by the lead reading it, its count 51398075583 stopped before it was read.

**"Waits with its head out"** was said from the air cell beside the pocket, not in it, in the plays read; whether its head was out was not logged for that moment.

Two blunter forms were tried and dropped: letting go at every other stuck count failed the 404 shaft case (it gets through there with its head out), and letting go on a swim for air failed the one under a sill.

### Criteria, written before any counted play

1. **HELD DOWN** (STAGED: the pocket's ground as it was when it stepped in, water and all; its breath never gone and alive 1,000 ticks on): `e5cb76f1` fails 10 of 10, the mend 40 of 40, the line said in each.
   **STILL ROOF** (STAGED: a flooded passage two high with one place in it three high, rock over all of it, the water still; held there for a stuck count and let go with 200 ticks of breath): `19794bec` fails 10 of 10, up against the roof over 60 ticks; the mend 40 of 40,
   under it 60 ticks at most and its head out within 250.
2. **The gate's scene alone:** `e5cb76f1` x10; the mend x20, drowned in none, and failed in no more than 3. Main failed 0 of 10 in the gate and 1 of 12 in two other gates' whole runs. Each failure is read.
3. TOO LONG and ROUND THE CORNER 40 of 40. The pool class and air first x20, at least 19. The flooded cave x20, at least 19, no spot over its bar.
4. The classes x3. The new line is reported for every class it is said in.
5. Then one new gate, on the new head.

### Counted on `ddd7a8ea` (51400758048): met but for one case's staging

| Criterion | Result |
| --- | --- |
| HELD DOWN | before 0 of 10, the mend **40 of 40**, the line said in each: met |
| STILL ROOF | the first form 0 of 10, the mend **39 of 40: not met** |
| The gate's scene alone | `e5cb76f1` drowned 10 of 10; the mend **20 of 20 passed**: met |
| TOO LONG, ROUND THE CORNER x40; air first and the flooded cave x20 | 80 of 80; 160 of 160, no spot over its bar: met |
| The classes x3 | 1,045 of 1,047: not met. Both the staircase test, which went for another class's logs (F-22c188) |
| "Its head not out in 40 ticks" | never said |

**The one play of STILL ROOF never came to the staged place.** Floating in its pocket of air, it got nowhere on three walks, 600 ticks, before it had dipped into the passage; the case ran out of time. The same once in ten on F-25c4fl's merged head, where it set out late. No line of the mend is in either: it had
not begun to be asked. So the staging is mended: the player is put down from its pocket and two blocks in, as in the other cases, and swims on by itself. **The case is counted again from zero, first form x10 and the mend x40; the rest stands** (the lead). Its limits, 60 ticks under the roof and 250 for the head, were
set before any counted play, in place of 150 for the head alone: the player goes on, turns back by its rule and swims home, which takes some 130.

Not mended here: that a player floating over a way a block lower can bob there for hundreds of ticks. Seen twice, its head out both times.

## It hung a block over a level way: mended, and all counted again from zero (2026-12-26)

Found in F-25c4fw's second count, which stands on these changes: three of forty plays of a case on 505 Sol's ground drowned, each some 300 ticks in one cell with the way going on beside it. The body logged every five ticks: on a level leg deep under water it hangs 0.97 to 1.03 blocks over its way.
At a whole block over, the dive of this page takes it down; a hair less, its head is under, so it swims up. It hovers on that edge, and a waypoint a block down never counts as reached. **The dive is this change's; main has none.** By the look of it that is also the bob behind three earlier drownings of 505 Sol in
F-25c4fw's plays; only this case was logged.

**The mend** (`NativeGoToSkill.steer`, `sinksTo`): its head under, the way ahead under too, more than 0.3 of a block over it, and its breath for it: it sinks to the way, and does not swim up. It is in this change and not in F-25c4fw, so that main never has the dive without it (the lead).

### Criteria, written before any counted play

All of the count above from zero, on a head with main `69a580f0` in it. So nothing is played again after the merge.

1. **LEVEL LEG** (STAGED on 505 Sol's own ground, from a pocket of air down a shaft, along a level leg deep under and round a bend): out beyond the bend within 250 ticks. `d642bf7f` fails at least 7 of 10, the mend 40 of 40.
2. HELD DOWN: `e5cb76f1` fails 10 of 10, the mend 40 of 40, its line said in each. STILL ROOF in its new staging: the first form fails at least 7 of 10, the mend 40 of 40. The rest of the pool class 40 of 40 beside them.
3. The gate's scene alone: `e5cb76f1` x10; the mend x20, none drowned and at most 3 failed.
4. TOO LONG and ROUND THE CORNER 40 of 40; air first x20, at least 19; the flooded cave x20, at least 19, no spot over its bar.
5. The classes x3.
6. Then one new gate against main.

### Counted from zero on `6f3b24b9`: every bar met (51887393812)

| Criterion | Result |
| --- | --- |
| LEVEL LEG | `d642bf7f` 0 of 10, the mend **40 of 40** |
| HELD DOWN | `e5cb76f1` 0 of 10, the mend **40 of 40**, its line said in each |
| STILL ROOF, new staging | the first form 0 of 10, the mend **40 of 40** |
| The rest of the pool class x40 | 200 of 200 |
| The gate's scene alone | `e5cb76f1` drowned 10 of 10; the mend **20 of 20 passed** |
| TOO LONG, ROUND THE CORNER x40; air first x20 | 80 of 80; 120 of 120 |
| The flooded cave's class x20 | 39 of 40, no spot over its bar; the bar was at least 19 of 20 for each case |
| The classes x3 | **1,053 of 1,053** |

**The one red of the flooded cave is the circle** ([F-25c4fm](F-25c4fm.md)): by turns up for another way and on with making one, some 1,300 changes of step in 5,000 ticks, out of the water but for two of them, never above Y 40. This page set such a red down as a new fault, to be read: it is not the long climb, and no water rule is in it.
The twenty took 2,542 ticks in the middle, against 2,234 on `ddd7a8ea` without main `69a580f0`: slower, but not past chance (one-sided p 0.13).

### CI's red on `6f3b24b9`: the closed shelter, a dozen a side

`gametests (1)` failed there on `NativeClosedShelterGameTests.withBlocksOnAnOpenLedgeItShutsItselfIn` (run 51886403789): the player shot by a skeleton before its first step in was dug. The class was then played twelve times on this branch and twelve on main `69a580f0`, by turns.

| | Rounds clean | Health left in the stone ledge case |
| --- | --- | --- |
| This branch | **11 of 12** | 13 16 9 5 11 13 2 19 11 7 dead 9 |
| Main | 12 of 12 | 13 19 12 3 10 0 9 19 15 10 5 9 |

The red is another of the class's cases, `withNothingOnAStoneLedgeItDigsInUntilOneSideIsOpen`: shot by a skeleton two steps in. No water, and none of these changes' lines in any of the 24 logs.
**The bar as written, "the branch no worse", is not met by 11 against 12.** The lead cleared it on the known rate: that case fell 4 times in 113 of CI's plays before this (F-22c186 and F-22c193, COMMS'), and on 2026-12-26 on #984 as well, which changes a test only.

## Its gate: passed (51901488561, 2026-12-26)

On `6f3b24b9` against main `69a580f0`, three runs a side: 127.7 failing scenes a run against 130.7 (p 0.753), no kind of death over its line, water 11 against 19, eleven scenes alone with none near 0.01.

**Five deaths came within 200 ticks of one of this change's lines and were sent to be read.** In each of the five scenes the player dies on main too, in at least one run of three by the same kind of mob.

| Scene | Here, by run | Main, by run |
| --- | --- | --- |
| `factions-e40a16seeds-b7b4bec-31102026-kindred-22521` | spider (8 ticks after a line), lived, lived | spider, spider, lived |
| `factions-110-d5057a4-110-echo-154325` | creeper (54), lived, creeper (264) | zombie, creeper, lived |
| `factions-110-d5057a4-110-sol-187246` | skeleton (40), skeleton (40), skeleton (no line) | skeleton, skeleton, zombie |
| `e40c1-eed2dc5-505-sol-16709` | lived, skeleton (49), lived | lived, skeleton, lived |
| `e40a22-d2389c9-202-kindred-48843` | skeleton (297), skeleton (178), zombie (15) | lived, zombie, skeleton |

Only `sol-187246` died so twice, and main's player is shot there as often.

## Over the edge of an open fall: found by playing main-t72c's longest stay, and mended (2026-12-26)

**What was found.** 8675309 Echo floated for 186 minutes at 26, 47, -6 in main-t72c, at the top of a fall one block wide and 47 high in an open cave. Played on that ground (STAGED), five a side: on main `624e3df2d` it was stuck 5 of 5; on train 73's head `d3a0f4baf`, with this change, it **fell to its death 5 of 5**.
It was given "a block to stand on: head up first", a tread with no way to steer, and the channel at the fall's head took it over the side. Train 73 was cut again without this change.

**What changed**
- A tread holds the middle of its own water, and ends as blocked if it is carried off. Begun with its middle already past the side, it takes the water its body still touches (the lead's catch).
- Afloat beside a drop of more than three with no water under it, no step with its hands: no digging, no block put down, no ledge. It holds its place, or fights a mob after it.
- Falling water is reckoned at 4.5 ticks a block down; measured, 4.4. So it swims down such a fall on one breath, some 47 blocks at the most. **Above a taller one it floats on, alive, for the rest of the game.** That still counts as stuck. It has not been seen in a game, so it has no row.

**Criteria** committed before the mend (`9c54703f7`; Aside's before its own fix). **Counted on `2653b4907`, the three water changes joined (Actions 51947875487): met.**

| `NativeOpenFallGameTests`, STAGED | Main `624e3df2d` | The change |
| --- | --- | --- |
| Echo: the fall 47 high | 0 of 10, stuck | **40 of 40**, out in 298 to 309 ticks, 73 of 300 breath left at the least |
| Tall: the same, 80 high | 10 of 10: main only floats there | **40 of 40**, held for 3,000 ticks |
| Lake: 8675309 Sol's 40 minutes | 0 of 10, stuck | **40 of 40**, out in 173 to 179 |
| Aside: begun past the side | 0 of 10 | **40 of 40** |

`NativeFallTopGameTests` 40 of 40 on each of its eight cases, and 8675309 Sol's death by the drowned (tick 238,506), the kept moment, 40 of 40.

**The gate, 51947874367, on the same head: passes,** nothing over a threshold. 116.3 failing scenes a run against main's 135.0; deaths by water 4 against 21. "Holds its place" is never said in it, so the gate does not test that rule. The one scene it asks to be read, `e40a14-80b7150-101-echo-75842`, fails 9 against 5 of 10 alone (p 0.07): a skeleton's, with no line of these changes.
