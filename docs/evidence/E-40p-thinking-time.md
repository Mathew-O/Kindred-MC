# E-40p: does the newer build think slower? One kept world, both builds in turn

Date: 2026-12-22
Agent / branch: Claude (CI SPEED), `claude/ci-speed-1222-e40-probe`, at the lead's word
Status: slower on one kept world, by the criterion; the cause found (one long route planned over and over, on both builds); two pairs and a proposal to come

## Why
- Ten seeds on GitHub's runners, both builds (e40c11r `97a9e8f`, run 51127114118; e40c12r `6927f5d`, run 51097414666). **The only two seeds that ran on the same CPU for both builds point opposite ways:** 707, 1,112 µs a thinking slice on the older and 309 on the newer; 8675309, 335 and 1,834. So what happens in a run moves this number more than the builds do.
- Over all ten, the newer build's median is 492 µs against 289, 1.7 times, and it is the slower in 8 of 10 seeds. That does not settle it.
- It matters to one decision: the owner's month-long server, where many players share the same thinking time.

## What is run
- **The world:** e40c11r's seed 8675309 as its run left it at tick 288,000 (artifact `e40-world-8675309-1`): Echo in the Nether looking for a fortress, Kindred and Sol preparing for the End. It has the widest gap of the same-CPU pairs with the newer build the slower. A copy of it, checked by its digest, starts every run.
- **The builds:** each batch's own jar (sha256 `7310450637dc…` old, `4932ff0874b2…` new).
- **Six runs, old, new, old, new, old, new,** one server at a time in a session's container with nothing else running, 72,000 ticks each, sprinting, no model, the same scenario line for both.
- **Measured:** thinking time over slices, from the "thinking at tick" lines of the whole run: mean µs a slice, and the share of slices refused for time beside it.
- `run.py` refuses a kept world on another build than its own, since a stage world's progress must be earned by one build. That guard is set aside here in a script outside the tree: this measures time, and nothing the players reach in it counts as progress.

## Criterion (the lead's, before any run)
**The newer build counts as slower only if both hold:** its median over its three runs is at least 1.3 times the older one's, **and** in all three pairs, taken in order, it is the slower.
- **If it is:** where the time goes (which search, on which kind of ask) is brought to the lead before anything is changed.
- **If it is not:** closed, and not asked again.
- A run cut short is reported and that run made again whole. A short trial before the first run checks only that both builds start the world and go on; it is not counted.

## Result (2026-12-22): slower
| Pair | Older, µs a slice (refused for time) | Newer | Times as long |
|---|---|---|---|
| 1 | 297 (0.5%) | 1,078 (4.7%) | 3.6 |
| 2 | 314 (0.9%) | 1,556 (6.2%) | 5.0 |
| 3 | 355 (1.3%) | 1,206 (7.2%) | 3.4 |
| Median | 314 | 1,206 | 3.8 |

**Both parts of the criterion hold.** Every run went its whole 72,000 ticks, about 100,000 slices each.

**Against a 50 ms tick,** three players together, over each ten game minutes (12,000 ticks) the console reports:
- **Older:** 0.4 to 0.7 ms a tick. **Newer:** 0.6 to 4.2 ms, 8% of a tick at its worst.
- **Ticks over 50 ms, all the server's work:** 42, 32 and 50 of some 72,000 a run on the older; 900, 1,970 and 1,011 on the newer.

**Whether it grows:** not shown either way. Over the hour the newer build's cost fell in run 1 (1,171 to 382 µs), went up and down in run 2, and rose in run 3 (833 to 1,600).

**Limits:** one world, one kind of start, a container of 4 cores, sprinting. Light work (git, small unit tests, reading GitHub) went on beside some of the runs, on both builds; the gap is far larger than what that moved.

## Which train: how it is searched (written before its first run)
- Seven trains lie between the two builds: 47, 48b, 49, 50, 51b, 52 and 53b (the newer build itself). The range is halved, train 50 first.
- **Each step is one pair:** the older build and the train's build from the same kept world, 36,000 ticks each. In that stretch the older build stood at 406 µs or less in every window, and the newer at 833 or more.
- **Read as:** slow at twice its pair's older build or more, not slow under 1.3 times, and anything between is run again as a new pair.

## The search's steps (2026-12-22 and 23)
| Train | µs a slice | Its pair's older build | Times as long | Read |
|---|---|---|---|---|
| 50 (`a0b247e4`) | 1,090 | 326 | 3.3 | slow (builds and tests ran beside this pair) |
| 48b (`0f397476`) | 327 | 263 | 1.24 | not slow |
| 49 (`65b6c7e8`) | 329 | 300 | 1.10 | not slow |
| 50 again, on its own | 1,575 | | | |

**So train 50.** Its changes to the mod are #747 (F-25c6k3j, Prepare's makings), #762 (a faction base's first stage) and #757 (cover tried again). **#747 is the likely trigger and was not tested apart from the other two:** its "Prepare makings" lines are in every slow run (93 to 988) and in none before. With them a player that had stood at Prepare for want of a tool gathers for it, and goes on to the portal and the fortress.

## What the time goes to
**One long route, planned over and over on the server's thread:** `PortalRunCampaign.buildRoute`, `RoutePlanner.find`. The builds log every plan of 20 ms or more.

| Runs of 72,000 ticks | Long plans | Seconds in them |
|---|---|---|
| Older build, 3 | 41 to 59 | 1.1 to 1.7 |
| Newer build, 3 | 1,818 to 3,630 | 53 to 112 |

- **Late ticks** (a test-only mod beside both builds noted each tick over 50 ms): in train 50's run, 1,131 of 36,162. In 792 of them the tick without its thinking slices was under 50 ms, and in 788 the plan for a way to the fortress was running. Beside the older build the mod left 263 and 300 µs a slice, against 297 to 355 without it.
- **Not the newer build alone.** In the thirty whole games on runners the older build made 18,100 long plans, e40c12's 33,795 and e40c13's 19,008; the older one's seed 707 alone 16,825, 350 s of them. RUNNER 2 counted late ticks over the same games: 6,895, 8,216 and 6,812. So the fault was always there, on every build: in whole games the older build made as many long plans as e40c13's. Train 50 changed only when this one kept world met it.

**Why F-25c6k1's wait lets them through,** from 10,000 long plans in five slow runs (a start is the player's cell at its last goal line):

| Start and goal, against its last 40 plans | Share |
|---|---|
| The same start and the same goal | 74% |
| The same goal, a start 1 or 2 off | 12% |
| A goal moved up to 6, a start within 2 | 8% |
| New, or further off | 6% |

| How each was judged | Share | Seconds |
|---|---|---|
| Some gain, same start and goal, its last step not ended yet | 42% | 134 |
| Some gain, start or goal changed | 24% | 74 |
| Some gain, same start and goal, a step ended since | 15% | 45 |
| Hopeless: its wait begins | 11% | 33 |
| A full way | 8% | 20 |

The wait is for plans that end no nearer than the player has stood. Four in five end nearer, so none begins, and the same plan is made again at each decision, most often while the step it gave is still under way.

## The second kept world (written before its run)
**e40c11r's seed 707 as its run left it** (artifact `e40-world-707-1`): Sol at 10, 62, 80 making a way to the portal. The older build made 3,987 long plans there in its last 36,000 ticks. Both builds again, 36,000 ticks each, older first.
- **What would prove the reading wrong:** the older build making fewer than 150 long plans. 500 or more supports it. Between them is unclear, and said so.

**Today's main** (`23cf683f`, train 61) is run on the first world, 36,000 ticks, with the older build beside it, and read as the trains were.

### Result (2026-12-23): the reading holds
36,000 ticks each on the second world, with nothing else running on the machine:

| Build | Long plans | Seconds in them | µs a slice | Slices refused | Wall seconds |
|---|---|---|---|---|---|
| Older (`97a9e8f7`) | **3,820** | 81 | 2,016 | 7.7% | 545 |
| Newer (`2fc0e752`) | 1,089 | 30 | 826 | 2.0% | 1,047, its stop hung |

- **500 or more was to support it; the older build made 3,820.** Here it is the slower of the two. So the slow thinking follows the world and where a player stands in it, not the train. One run each; which build is worse on this world is not shown.
- **Nearly all are one player's:** Sol, planning toward a portal cell again and again (in the older run 1,894 toward -2, -33, 65 and 1,075 toward -3, -34, 65).
- **The newer run's stop hung at "Saving worlds"** past its game's end; that build lacks #859. Its wall seconds include the wait and are not read.
- **A first try is not used:** 546 on the older build and 1,423 on the newer, with builds and tests running beside both.

**The first world again:** the older build made 135 long plans in 36,000 ticks (tests ran beside it for part), and train 61's main 292, 9.1 s of them, 529 µs a slice, 3.9% refused. In main's run 42% of the samples in late ticks were in the walk skill's own search (`NativeGoToSkill.plan`), which F-25c6k1b does not touch.
