# AI-player development validation

**A corpus gate that passes says "no broad harm", and nothing more. Small faults stay the business of fixtures, of reading the change, and of play.** Its rules are under [Conventions](#conventions-for-evaluation-runs-and-death-replays).

New entries (from 2026-11-10) are one line per feature in [Entries by ID](#entries-by-id), in ID order; the entries below it are kept as written.

## Conventions for evaluation runs and death replays

- **Validation entries (from 2026-11-10).** A feature's validation is one line in [Entries by ID](#entries-by-id), at its ID's place: the ID, the
  date, its evidence file, which holds the detail, and the outcome in a few words. Entries before that date are not rewritten.
- **Evaluation summaries (F-26).** A build is scored with `tools/eval/` on at least ten seeds
  (`tools/eval/seeds-10.txt`); a summary prints medians and ranges, never one number, and says whether the runs were
  earned or staged. Two builds are compared on the seeds both ran, and a difference is worth noting only when the two
  ranges do not overlap. Summaries go under `docs/evidence/eval/<name>/summary.md`; logs and worlds are never
  committed.
- **The failure corpus (F-27a).** Every kept death and stuck spell is a scene under
  `companion-server-adapter/src/corpus/resources/data/kindred_corpus/gametest/corpus/`, imported with
  `tools/corpus/import.py` and run with `./gradlew :companion-server-adapter:runCorpus` (about 40 minutes on a 4-core container), each run from an empty corpus world
  (`build/corpus/world` and `build/corpus/kindred` are deleted first; the gate reports what each held). Scenes run up to ten
  to a batch, sharing difficulty and weather, and only with scenes whose nights fall on the same ticks of their runs
  under any batch-mate's time, by vanilla's `isNight` (`CorpusGameTests.clockFits`; `tools/corpus/batches.py` lists them). Staged
  scenes and each game mode are listed apart, and a scene is never removed or loosened to pass the gate.
- **The corpus gate (F-27a12; the rule from the merge that puts this line on main).** **A gate that passes says "no broad harm", and nothing more. Small faults stay the
  business of fixtures, of reading the change, and of play.** It finds about 10 more failing scenes a run 9 times in 10, 4 more about 1 time in 4, and stops about 5% of harmless
  branches ([evidence](evidence/F-27a12.md)).
  - **What it does.** A change that touches what a player decides is sent to `corpus-gate.yml` on GitHub, one gate a branch, by its full commit: the branch and its merge-base with main are run in the same gate, three whole
    runs a side, three more when those are unclear, and any scene that failed enough more on the branch alone, ten times a side. It is stopped by all scenes together (p at most 0.03), by a
    death kind (corrected p at most 0.02) or by one scene alone (p at most 0.01). No stored baseline or cap is read for that.
  - **A stopped branch is not sent again without a change to its code.** To clear an alarm, show that the scenes where the change acted cannot account for the excess; that it looks like
    noise is not enough.
  - **"To read" beside a pass goes to the branch's own session first,** then to the lead with its reading. It is a death kind, a scene, or a death soon after one of the change's own log lines, and it
    clears when none of the change's own lines fired near those deaths. **"Not checked"** for those lines counts as sent for a read, never as clear. About every other harmless gate is
    sent for some read.
  - **A scene only one side has** is named on the page and not judged. New scenes are judged once both sides have them.
  - **Sunday 04:17 UTC, this week's main against last week's,** 20 runs a side (`corpus-weekly.yml`). If it is stopped, it goes to the lead and the gates pause. When last week's main does not build
    with this week's replay code it says "Not judged this week", makes no run, and the gates go on.
  - **Worlds** are kept a week for the first three runs of each side, as `corpus-world-<side>-<run>`.
  - **Gates sent before the switch,** queued ones too, stay under the rule and caps they were sent under. Nobody runs a branch under both.
- **The gate before it (F-27a), at the lead's word only:** `old_rule` in `corpus-gate.yml`, or `tools/corpus/gate.sh` in a container. Three runs of the branch flag a scene that passed every run in
  `tools/corpus/baseline.json` and now fails 2 of 3; each is run alone ×3 on the branch and on its merge-base with main (`KINDRED_CORPUS_ONLY`; `--main-ref REF` picks another), and blocks only if the branch fails 2 of 3 or
  more and main passes 2 of 3 or more. The baseline is main's own whole runs, with their sha and number: pass is every run, fail is none, anything else intermittent. Nothing in today's gate reads
  it; the simulator's `tools/sim/corpus_scenes.py` does.
- **Replay ground (F-27a10; it lands 2026-12-22, and this line's date moves if its train merges later).** An Overworld
  scene is replayed with stone under its lowest captured layer: `ReplayGameTests.groundUnder` fills the layer that
  vanilla's `clearArea` leaves as air under the footprint, and logs "Replay ground (F-27a10)" once per scene. A gate
  runs its branch and main on the same replay, so a branch that predates F-27a10 merges main before its gate. Gates already cleared on the old replay stand, and merging
  main does not need a new one if the branch's `-U0` Java patch-id is unchanged.
  **Under the old rule, a death kind over its stored cap is not a finding on its own.** With nothing wrong, some kind goes over one in 93%
  of gates (F-27a12, by resampling). It only starts a check of the markers.
- **A fixture's ground (F-27a10, the lead's rule, 2026-12-22).** Vanilla leaves the layer one below a test's structure (Y
  −60) as air. A new fixture where a player digs, mines the floor or falls fills that layer with stone, by one call at its
  start: `ReplayGameTests.groundUnder(world, corner, w, d, name)`. An existing fixture does so only when somebody changes
  it, with its counts taken again on both sides. The old ones are not swept, and there is no blanket fill: some may use
  that layer on purpose.
- **Death replays (F-27).** A death captured in a run (`replay.snbt` and `replay.json` under
  `kindred/replays/<world>/<player>-<tick>/`, or a seed's `replays/` folder from `run.py`) becomes a test under the
  gametest resources: the structure as `data/kindred_gametest/gametest/structure/replays/<id>.snbt` and the state as
  `data/kindred_gametest/gametest/replays/<id>.json`, the same `<id>` for both, in lower case (a structure's name
  allows no capitals). `ReplayGameTests` finds every one on its own and runs each three times in a batch of its own.
  A replay is committed only if it played its death again in at least two of three runs before its fix, and only
  with the fix that makes it pass three of three; one over a megabyte is not committed. A replay is staged by
  definition: the ground, the mobs and the player's state are copied, and its personality is the fixtures' own.
- **Fixture ground past a test's plot (F-22c151).** A GameTest that keeps ground outside its own plot (`FixtureGround.keep`
  past the plot's edge) needs an entry in `companion-server-adapter/src/gametest/resources/kindred_gametest/fixture-reach.json`,
  west, east, north and south, added in the same PR with its reason. Measure it from that PR's own CI log with
  `python3 tools/support-batch-01/support.py reach <log> --reason TEST:WHY`; `--raise TEST:WHY` widens an entry. Once F-22c151
  is on main, the placement reserves that much room round the plot, and ground kept more than 2 blocks past the entry fails
  the test at once ("Ground kept beyond its recorded reach (F-22c151)"), whatever ran beside it. `support.py reach-check` (CI's
  support job) refuses entries naming no test. **Nether and End ground
  (F-22c151a)** needs an entry too, in the same PR. A Nether hall near its plot's image (plot ÷ 8, floored; build it round
  `Math.floorDiv(plot, 8)`) gets a span, x and z, under `nether`, by the same command. A test that keeps End ground, or
  Nether ground 1,250 blocks or more from its image, goes under `detached` and must be the only test in its batch. Without
  the entry the test fails the first time it keeps that ground.
  A test that stages its crossing with `NativeFortressWalkGameTests.portal` also keeps any other portal that takes away, so its
  span is at least 32 each way, whatever its log shows; reach-check refuses less (F-22c151c).

- F-35f, the simulator sees, digs toward lava and finds ore as the game does: [evidence](evidence/F-35f.md).
- F-35e, the campaign's climb, dig down, tunnel and giving up, in core: [evidence](evidence/F-35e.md).
- F-35d, the route planners in core behind a terrain of per-cell facts: [evidence](evidence/F-35d.md).
- F-35c, a lit portal far off or deep walked to a leg at a time: [evidence](evidence/F-35c.md).
- F-35c1, no walk to the portal out of a night shelter: [evidence](evidence/F-35c1.md).
- F-35b, a cave pocket up a wall climbed to once: [evidence](evidence/F-35b.md).
- F-35g, the water over its head under the sea, filled from and resealed; no to and fro beneath it (606, `e40a18`): [evidence](evidence/F-35g.md)
- F-35h, a faction walk out of a basin, a way made where the walk finds none (Factions 109): [evidence](evidence/F-35h.md).
- F-35h2, no faction walk out through its own night shelter's seal (Factions 110): [evidence](evidence/F-35h2.md).
- F-35i, faction walks back off as a whole after a run of refusals (Factions 109): [evidence](evidence/F-35i.md).
- F-35i1, the back-off fixture counts apart a walk whose move was settled as it ran: [evidence](evidence/F-35i1.md).
- F-35j, a faction walk into open sea it saw set aside unasked (Factions 303): [evidence](evidence/F-35j.md).
- F-35j1, a refused faction walk's wait served and open water set aside counted toward the pause (Factions 110): [evidence](evidence/F-35j1.md).
- F-35k, off a ledge over a cavern, a way made elsewhere and soon (e40a20's 8675309): [evidence](evidence/F-35k.md).
- F-35l, stone not mined from a thin floor over a drop round its feet: [evidence](evidence/F-35l.md).
- F-35l2, a cave-explore walk to a cliff's edge, then the fall: not reproduced on main, open: [evidence](evidence/F-35l2.md).
- F-35m, no far column's height that the player cannot see: [evidence](evidence/F-35m.md).
- F-35m1, a base, hall, pen or plot sited only on ground the player has seen: [evidence](evidence/F-35m1.md).
- F-35n, a climb boxed in under water hands back: [evidence](evidence/F-35n.md).
- F-35o, the water fetch's search and climb no longer undo each other: [evidence](evidence/F-35o.md).
- M-01a1, a wheat plot's soil cleared of a plant, and the hoe's table kept off the plot: [evidence](evidence/M-01a1.md).
- E-45e1, a boat held behind the villager's lectern rowed aside round it to the water: [evidence](evidence/E-45e1.md)
- E-70a, nights in bed: in by dusk, the bed it carries, a person's night never held: [evidence](evidence/E-70a.md)
- E-70a1, a bed never propped in a floor cell the build set aside, the cabin finished: [evidence](evidence/E-70a1.md)
- E-07e1, a table in the goal's reach is in the dispatch's, the golden helmet made: [evidence](evidence/E-07e1.md)
- E-71a, timed-crouch bridging: upright to the edge, crouched for the click, held where a fall could kill: [evidence](evidence/E-71a.md)
- F-34 with M-06e, the Factions notices on the Wire, written once and each citing its events: [evidence](evidence/F-34.md)
- F-34c's second keyed runs (2026-11-15, main 37adcdc): both join lines once with no DUPLICATE, the refusal tally in the cost line, and a person's own death told to the faction as "A member died"; the voice's 3 claim lines all refused by its check and said plain; Echo's death news not heard by a dead, unrespawned person; the voice's cache not measurable (no per-call token counts): [evidence](evidence/F-34.md#the-second-keyed-runs-on-main-37adcdc-f-34c-2026-11-15)
- M-06d1, mobs' own griefing refused on claimed land and, by M-06d1a's fixtures, in safe zones: [evidence](evidence/M-06d1.md)
- M-06d1a, mobs' own griefing refused in safe zones (test-only): [evidence](evidence/M-06d1a.md)
- M-06j1, the Factions pack's admin checklist walked on a fresh server from the console: [evidence](evidence/M-06j1.md)
- M-06g1, the market's chest screen: [evidence](evidence/M-06g1.md)

## Out of the lava and still burning (F-25c6b) — 14 November 2026 (`claude/afterburn-1114`)

- [F-25c6b: the two staged afterburn fixtures (3 of 3 failing before, 3 of 3 passing after), the 35 related fixture classes and the corpus gate (0 confirmed)](evidence/F-25c6b.md).

## Out of the lava with no cell beside it out of the lava (F-25c6a) — 14 November 2026 (`claude/lava-escape-1112`)

- [F-25c6a: the probe, the two staged escape fixtures (3 of 3 failing before, 3 of 3 passing after) and the corpus gate (0 confirmed)](evidence/F-25c6a.md).

## A crafting table set down only for a craft it can make there, and kept down for it (F-25c7a, F-25c7b) — 12 November 2026 (`claude/table-loop-1112`)

- **[F-25c7a and F-25c7b](evidence/F-25c7a.md):** the take-and-place table loop of 18 of e40a21's 76 stuck spells.
  - `craftAtTable` sets a table down only for what the player's holdings make there (core `Makings`), its logs made planks first. The guide's recipes name their planks and iron (`Recipe.others`).
  - A table set down for a craft is kept down for it while the craft can be made there, at most 400 ticks.
  - **`NativeTableLoopGameTests`** (staged, as it says): the table loop on main 32b304a, 3 of 3 failing (the table set down 14, 9 and 7 times, no bed); 3 of 3 passing after.
    - The craft comes before the pickup, the table is conserved, and a staged expiry: 3 of 3.
    - With `NativeRecipeGuardGameTests` and `NativeFollowUpGameTests`: 8 of 8, 3 runs; and once more after main 3196401 was merged in.
  - **Core:** `MakingsTest` 7 of 7, `GuideRecipesTest` 4 of 4, `NeedsAssessmentTest` 5 of 5, `NeedRecordTest` 3 of 3.
  - **Replays:** the 18 table-loop spells, 9 runs a side against main. Tables placed a run went from a mean of 78.6 to 3.6, and failed scene-runs from 36 to 23 of 162 (one-sided Fisher p = 0.042).
  - **Corpus gate** on 70b8c31 (main 2281379): 3 runs, 4 flagged, 0 confirmed. It does not cover #263, merged since.

## A pillar step cut short once its block is down is recorded for what it did (F-25c6c) — 14 November 2026 (`claude/pillar-reconcile-1114`)

- [F-25c6c: the staged fixture (3 of 3 failing before, 3 of 3 passing after), the 14 pillar fixture classes and the corpus gate (0 confirmed)](evidence/F-25c6c.md).
- [F-25c6i](evidence/F-25c6i.md) (2026-12-16): one threat list for the survival rules (hoglin, slime, magma cube, ghast, shulker and phantom seen) and one health rule for the hoglin fight; `NativeHoglinFlipGameTests` fails on main (4 to 24 break-offs a staging), 24 of 24 here; 15 classes ×3 148 of 148; corpus 309 of 472, 2 confirmed, both cleared; deaths by death_count.py within main's bar but creeper, drowned and witch 0.33 over, in scenes it never touched; slime deaths 6 to 0.
- [F-25c6i3](evidence/F-25c6i3.md) (2026-12-21): badly hurt, no blaze fight until sixteen health, and out of its fire behind a block before healing; `NativeBlazeHurtGameTests` (STAGED): main NO FOOD 10 of 10, HURT 6 of 10; branch NO FOOD and HURT 0 of 10 on main and on main with n5a, CONTROL fights 10 of 10, 0 deaths (main 16 and 18 of 30); classes together and the gate to come.
- [F-25c6i3a](evidence/F-25c6i3a.md) (2026-12-21): hurt with nothing to eat, out of the blaze's sight and home through its portal for food; `NativeBlazeWithdrawGameTests` (STAGED): WITHDRAW main 10 of 10 fail, branch 0 of 10, by the way home; the withdraw never acted and is out (F-25c6i3c); F-25c6i3's cases 0 of 10; Nether classes ×3 one NO FOOD death, F-25c6i3's own hold (not settled); ROUND parked (main 4 of 10); gate 50767850798 red, accepted on equivalence and reach.
- [F-25c6i3c](evidence/F-25c6i3c.md) (2026-12-21): hurt with nothing to eat and its way home in the blaze's sight, it withdraws behind a wall of the fortress, not its own block; `NativeBlazeWorldCoverGameTests` (STAGED): main 9 of 10 fail, branch 20 of 20 with F-25c6i3a's and F-25c6i3's cases, 0 deaths; 40 classes ×3 clean on the branch; the gate to come.
- [F-25c6i3f](evidence/F-25c6i3f.md) (2026-12-22): hurt, a blaze in reach no longer stops its withdraw from the blaze, its hold behind cover or its moment out of sight; any other mob still does; `NativeBlazePointBlankGameTests` (STAGED, timed by a test-only start hook): main BLAZE 30 of 30 failed on the criterion, ZOMBIE control 30 of 30; branch ×20 both 20 of 20; 21 related classes ×3 clean; gate 50945106728's one confirm cleared (0 F-25c6i3f lines).
- [F-25c6i3f1](evidence/F-25c6i3f1.md) (2026-12-22): parked. Cover hidden past both ends of its wall cut runs exposed after a re-view 26 to 7 of 40 (p = 1.5×10⁻⁵) but drew deaths at melee range 0 to 3; vanilla `ShootFireballGoal` sends a blaze that loses sight to its target. Full concealment from a blaze draws it in; shallow cover keeps it shooting. Nothing merged
- [F-25c6i3g](evidence/F-25c6i3g.md) (2026-12-22): cover refused because the inventory changed meanwhile is tried again, not set aside; `NativeCoverStaleGameTests` (STAGED, a test-only snapshot hook): main 10 of 10 fail, branch 20 of 20; `NativeBlazeHurtGameTests` ×20 20 of 20 each case with its hall staged bare; 22 related classes ×3 clean; the gate to come.
- [F-25c4eg](evidence/F-25c4eg.md) (2026-12-22): a placement or bed refused with nothing placed because the inventory changed meanwhile is retried at most 2 times per cell within 200 ticks, then set aside; `NativeStaleRetryGameTests` (STAGED, SEAL, BED, BUILD, ENDLESS): main 10 of 10 fail each, branch 20 of 20 each; guards ×20 20 of 20; `StaleRetryTest`, `StaleRefusalTextTest`; gate 51033148764 passes, 0 confirmed
- [F-25c4ee](evidence/F-25c4ee.md) (2026-12-22): part (a), criteria first: unarmed and held to fight by A1's gainless hold with no mob in reach, it keeps away before it fights; `NativeUnarmedHeldGameTests` (STAGED from e40c12 #8): main fails 10 of 10, the branch passes 20 of 20; guard `NativeBackOffFlipGameTests` main 10 of 10, branch 20 of 20; gate pending.
- [F-25c6i3f3](evidence/F-25c6i3f3.md) (2026-12-22): hurt with a blaze in sight, other work under way stops for the step away from it, a way home through the portal counted as one and never cut; `NativeBlazeWalkStopGameTests` (STAGED): main fails 20 of 20, the branch passes 20 of 20; the withdraw and point-blank fixtures 20 of 20.
- [F-25c6i3f4](evidence/F-25c6i3f4.md) (2026-12-23): hidden from a blaze that comes round its wall, a hurt, unfed player hides again by a way clear of it, at once; `NativeBlazeInReachGameTests` (STAGED): seen again it acts at once, main 0 of 10, branch 40 of 40, its guard 40 of 40; `NativeBlazeRoundWallGameTests` (STAGED, run apart): main 0 of 10, branch 17 of 20, the other 3 a blaze come unseen (F-25c6i3f2); the wall fixture ×100, no death.
- [F-25c6i3f2](evidence/F-25c6i3f2.md) (2026-12-23): hidden from a blaze, a hurt, unfed player goes on in the shadow to where the blaze has a long way round; `NativeBlazeShadowGameTests` (STAGED): without it 0 of 10, with it 40 of 40, its guard 40 of 40; `NativeBlazeRoundWallGameTests`: 35 of 40 without it (4 deaths), 40 of 40 with it, and now in the suite; the search at most 23.9 ms on any tick.
- [F-25c6i7](evidence/F-25c6i7.md) (2026-12-23): hurt and unfed more than 96 blocks from its portal, a player walks home leg by leg; `NativeHomeFarGameTests` (STAGED, from 174 and 331 off): F-25c6i3f3 without it passes 0 of 10 at each, with it 20 of 20; main passes 9 of 10 by a walk that happened to be under way, which F-25c6i3f3 stops, so the two land together; the gate, no line of it logged.
- [F-25c6i8](evidence/F-25c6i8.md) (2026-12-23): part A, with a blaze rod in its bag a player goes home once badly hurt, or low with nothing to eat, and not back through until healed or fed; `NativeRodsHomeGameTests` (STAGED): without it 0 of 10 in the three cases that should change, with it 20 of 20 in all five; the gate passes, acting in one scene with no death.
- [F-25c6i10](evidence/F-25c6i10.md) (2026-12-28): a player home with a blaze rod puts it in its own chest by its portal before it goes back in, and takes all out once it makes six eyes; ten cases in `NativeRodsKeptGameTests` (STAGED): 40 of 40 each, half on a server older than 12,000 ticks, main 0 of 10 on KEPT and TOGETHER; the 79 classes whose players prepare for the trip, 354 of 354.
- [F-25c6i11](evidence/F-25c6i11.md) (2026-12-23): after pearls, a player walks up to an enderman too far off to fight, and keeps its look below its eyes so that it does not blink away; in defence it looks as before; `NativeEndermanFightGameTests` (STAGED): main 0 of 10 in both pearl cases, the branch 20 of 20 in all three.
- [F-25c6i13](evidence/F-25c6i13.md) (2026-12-23): hurt with a ghast that sees it, a player gets out of its sight, in a box of its own blocks or round a corner, before it rests; `NativeGhastRestGameTests` (STAGED): the branch passes all nine cases 20 of 20, main fails the three it is for 10, 7 and 10 of 10.
- [F-25c6i20](evidence/F-25c6i20.md) (2026-12-26): a player walks round a flame between it and its foe instead of stepping up to it and back; `NativeFlameBetweenGameTests` (STAGED): 40 of 40 in each of four cases; main 0 of 20 against a blaze, 1 of 20 against a zombie, 3 of 20 with the flame at its feet.
- [F-22c265](evidence/F-22c265.md) (2026-12-28): a player that broke its fall with water over grass is no longer out of the game for good; four new cases in `NativeClutchPoolGameTests` (STAGED): 40 of 40 each, main 0 of 10 on short grass, tall grass and a sponge; the class's nine others 40 of 40, `NativeFallGameTests` 6 of 6.
- [F-22c235](evidence/F-22c235.md) (2026-12-27): a player stopped between the water and the lava of an obsidian block, or with something picked up as nothing was cast, is no longer out of the game for good, and takes its own water back; `NativeCastKnownGameTests` (STAGED): 40 of 40 in each of five cases, main 0 of 40; what is really gone still holds it, 40 of 40; 36 more classes three times, 603 of 603.
- [F-22c228](evidence/F-22c228.md) (2026-12-27): a clutch whose scoop took lava, or whose water went into leaves or a slab, and a pillar step whose cell gravel filled first, no longer take a player out of the game; `NativeClutchPoolGameTests`, `NativePillarInterruptGameTests` (STAGED): 40 of 40 in each of five cases, main 0 of 10; anything really gone still holds it.
- [F-22c229](evidence/F-22c229.md) (2026-12-27): a player whose block another takes, as it picks something up, is no longer out of the game for good; `NativeBreakOutcomeGameTests` (STAGED): held in 0 of 40, without it 40 of 40; with a bread gone or its pickaxe more worn it is still held, 40 of 40 each; 31 classes that break blocks three times, 423 of 423.
- [F-25c6i15](evidence/F-25c6i15.md) (2026-12-26): a healthy player has its shield up for a blaze's shots and swings while it is dark; `NativeBlazeRhythmGameTests` (STAGED): 0.3 health lost a kill near by against 5.9 without it, twenty plays a side.
- [F-25c6i22](evidence/F-25c6i22.md) (2026-12-27): hurt, a player shuts its box in from a ghast with a roof too, and no cover is tried in its own head's cell; `NativeGhastRestGameTests` (STAGED): 40 of 40, never in the ghast's sight in its box; main 19 of 20, seen in 16.
- [F-25c6i23](evidence/F-25c6i23.md) (2026-12-27): with two or three blazes in sight a healthy player has its shield up for each one's shots, turned to the one that shoots next; `NativeBlazeRhythmGameTests` (STAGED), two blazes: 40 of 40 alive and 0.8 health lost a play, without it 39 of 40 and 12.5; `NativeThreeBlazesGameTests` (STAGED, run apart): 20 of 20 alive, without it 18. The corpus gate stopped it (all scenes, p 0.023); cleared by the lead as not reached.
- [F-25c6i27](evidence/F-25c6i27.md) (2026-12-27): hurt, and healed to six since, a player walks on out of a blaze's sight or home, no longer stopped each tick to fight it back; `NativeBlazeGoesOnGameTests` (STAGED): 40 of 40 out of its sight, without it 0 of 10; with another mob after it too it still stops, 40 of 40; 38 blaze, fight and cover classes three times, 363 of 363. The corpus gate passes, the change not seen to act in it.
- [F-25c6i28](evidence/F-25c6i28.md) (2026-12-27): burning, with no water and no meal due, a player's step goes on where each was called off; `NativeAlightGoesOnGameTests` (STAGED): 40 of 40 out of the blaze's sight alive, without it 0 of 20; with its own water it still puts itself out, and it keeps out of lava beside its way, 40 of 40 each; 49 fire, lava and blaze classes three times, 474 of 474.
- [F-25c6i33](evidence/F-25c6i33.md) (2026-12-27): a player strikes a foe its blow reaches from where it stands when it can get no nearer, one overhead or past a ledge; `NativeArmsReachGameTests` (STAGED): the three cases 40 of 40 each, main 0 of 20 each, the guards 40 of 40.
- [F-25c6i34](evidence/F-25c6i34.md) (2026-12-28): a fight set aside after three failures is passed over and the End trip's next step given; `NativeFightPassedOverGameTests` (STAGED): away from a blaze and from an enderman it cannot get at 40 of 40 each, main 0 of 20 each; the End trip's 27 classes twice, 442 of 442.
- [F-25c6i35a](evidence/F-25c6i35a.md) (2026-12-28): a drop a player needs and has no slot for gets a whole stack thrown for it first, with no mob about; netherrack over 64 goes once no slot is free: nine cases of `NativeRoomForDropGameTests`, all STAGED, 40 of 40 each, main red 10 of 10 in eight and green in the guard; a dig of 14 blocks 1.04 times as long; 192 classes, 1005 of 1005; the gate passed (52291377289). Open: ten full games.
- [F-25c6n34](evidence/F-25c6n34.md) (2026-12-27): in lava with a mob at it, a player gets out before it fights or steps back; `NativeLavaFirstGameTests` (a kept moment of a real death, and two STAGED guards): 40 of 40 out alive, main 0 of 20; both guards as on main.
- [F-25c6n36](evidence/F-25c6n36.md) (2026-12-28): in lava one deep under a bank too high to climb, a player sets a block of its own into the lava and climbs out on it; `NativeLavaBlockGameTests` (three kept moments of real deaths, three STAGED cases): 40 of 40 each, without it 0 of 20 in the three moments; with a creeper hissing by it 40 of 40, 0 of 20 before its mend.
- [F-25c6n40](evidence/F-25c6n40.md) (2026-12-28): in a fight, a player stepping back that touches a wall doesn't hop into lava or over a drop; `NativeFightHopGameTests` (STAGED): in a portal between lava 40 of 40 stay out, main 0 of 20; on a pillar, up a step from a creeper, and at a dry wall, guards, 40 of 40 each.
- [F-25c6n42](evidence/F-25c6n42.md) (2026-12-28): a mob's blow in a jump is read to its whole 3.3 blocks before a player jumps by lava; `KnockbackGuardTest` red without it, and F-25c6n32's Ledge (STAGED) 40 of 40.
- [F-25c6n45 and F-25c6n44](evidence/F-25c6n45.md) (2026-12-28): a walk in the Nether keeps off an open drop, along a fortress it goes to a brick off the side, and closing in it hops only where that lands safe; `NativeOffTheDropGameTests` (STAGED), four cases 40 of 40 each, main 0 of 20 in the two that show the faults; gate 52266871392 passed.
- [F-25c6n46](evidence/F-25c6n46.md) (2026-12-28): a player that stands with its middle over a deep drop or lava steps only onto ground; `NativeByItsToesGameTests` (STAGED), five cases 40 of 40 each, main 0 of 20 in the three that show the fault; gate 52303854295 passed, shared with F-25c6i17i.
- [F-25c4en](evidence/F-25c4en.md) (2026-12-22): holding 12 food points or more, a player leaves the last two of a kind in its sight in every hunt; `NativeHerdPairGameTests` (STAGED): main fails Pair 10 of 10, the branch passes every case 20 of 20; two older tests restaged with three cows, their checks unchanged, and shown to keep their teeth; the gate passes, though the corpus barely tests it.
- [F-22c198](evidence/F-22c198.md) (2026-12-26), tests only: STEP BACK in `NativeBlazeInReachGameTests` runs at a live server's pace, the store's answers handed over between ticks; with 20 ms before each answer it failed 4 of 4 and now passes 4 of 4, its bound unchanged.
- [F-22c233](evidence/F-22c233.md) (2026-12-27): a player that opened its ceiling for the water over it and can't close it at once is no longer out of the game for good; `NativeOverheadKnownGameTests` (STAGED): 40 of 40 in each of five cases, main 0 of 10; 31 water, climb and relocation classes three times, 255 of 255; no paired gate.
- [F-22c259](evidence/F-22c259.md) (2026-12-28, tests only): the guard that a player seals itself off again counts a second seal anywhere in its tunnel; `NativeSealsOnceGameTests`' four cases (STAGED) 40 of 40 each; with the fault the guard is there for, red 10 of 10. A fifth case, staged for this, missed its bar by one play (39 of 40) and is out; the mend doesn't rest on it. No gate, by the lead's word.
- [F-22c267](evidence/F-22c267.md) (2026-12-28, tests only): the seal test's stage always stands at one place in its chunk, so that the player sees the hall at its first look; `NativeSealsOnceGameTests`' four cases (STAGED) 40 of 40 each; with F-25c6k40's rule undone red 10 of 10. Before, 3 of 40 red where CI's stage stood. No gate, by the lead's word.
- [F-25c4ej](evidence/F-25c4ej.md) (2026-12-22), slice A: beside a herd by day a player hunts on to 24 food points, 12 with a teammate short, before it walks off; `NativeFoodStockGameTests` (STAGED): main fails 10 and 9 of 10, slice A passes 20 of 20; not tested by the corpus (it hunted in none of 472 scenes), so e40c14 is its first real test.
- [F-25c4ej](evidence/F-25c4ej.md) (2026-12-22), slice B with C: with under 12 food points and no game in sight, a player looks up to 160 blocks out on up to two headings before its work below, and keeps up to 4 rotten flesh while short; `NativeFoodStockGameTests` (STAGED): main fails Far and Flesh 10 of 10 each, slice B passes both 20 of 20; F-25c6k10's undisturbed-look guard changed to one whole look, at the lead's ruling.
- [F-25c4ej](evidence/F-25c4ej-e.md) (2026-12-23), slice E: each life has its own look for food, asked before its first dig and kept near where it began, with one climb out for it before the portal; `NativeLifeLookGameTests` (STAGED): main fails four cases 10 of 10, slice E passes all six 20 of 20; no live world yet.
- [F-35i3](evidence/F-35i3.md) (2026-12-26): a claim or capture is asked only on the land it was chosen for; `NativeFactionBackOffGameTests` (STAGED): WALKED OFF fails 10 of 10 without it, all four cases pass 40 of 40 with it; no live game read for it.
- [F-25c4dh6](evidence/F-25c4dh6.md) (2026-12-19): with no walkable way off, fight for a hazard straight away (a) or one melee mob alone (b′); Wallend and the tunnel pass, the gate 0 confirmed, the death bar failed (zombie 41.33 against 41, creeper 4.33 against 4, through (b′)); unshipped, open.
- [F-25c6l3](evidence/F-25c6l3.md) (2026-12-19): knocked off an edge in a fight; the measured carries (2.42 in the air, 1.75 on the ground, within 30 degrees of the push line) and two forms that did not pass (Sidefall not down, fights 45 to 66 per cent longer); parked, open; F-25c6l1's 0 back-off falls in 30 runs on main.
- [F-25c6l3b](evidence/F-25c6l3.md) (2026-12-19): to clear ground before a fight on a narrow stand; no clear ground in the failing fixtures, and on Fortbridge (main 6 of 10) the walk was struck off the side 8 of 10; parked, open.
- [F-25c6l3d](evidence/F-25c6l3.md) (2026-12-20): explore headings refused where the walk would stop at an edge over lava; unconditional, under threat, and with back-off ends, none passed (Fortbridge 14 to 20 of 20 with both); parked, open, with the traced mechanisms for rung c.
- [F-25c4db2](evidence/F-25c4db2.md) (2026-12-20, parked): the shield raised toward an archer it sees; a skeleton alone did not kill on main (0, 0, 0 and 1 of 5), and the staged scene (a skeleton with a zombie at its side, health 8, night) fails 3 of 10 on main, below the 7 of 10 bar; fixture `86958e2d` on `claude/movement-1220-archer-shield`, unmerged; no product code.

## Replay players acting after their own batch: not reproduced, closed (F-27a1) — 14 November 2026 (`claude/harness-bleed-1114`)

- [F-27a1: 13 full corpus runs since #258 on five trees, all 0; the one sighting predates #258](evidence/F-27a1.md).

## The pack's admin checklist closed (M-06j1) — 12 November 2026 (`claude/m06j1-close-1112`)

- [M-06j1: the remaining items walked or scoped out](evidence/M-06j1.md#the-remaining-items-2026-11-12-session-a-claudem06j1-close-1112).

## The create command finds dry ground (M-06i4a) — 23 November 2026 (`claude/create-dry-ground-1122`)

- [M-06i4a: CI and merge](evidence/M-06i4a.md#ci-and-merge-recorded-2026-12-20): merged as #482 on 2026-11-23 (head `a436f117`), CI green; `SpawnColumnsTest` 4 of 4, `NativeDrySpawnGameTests` 4 of 4 ×3 on the branch, and the latter in main's CI since. Recorded Done 2026-12-20, docs only.

## The load with the factions layer, paired by seed (M-06i) — 23 November 2026 (`claude/m06i-load-paired-1123`)

- [M-06i: the load with the factions layer, paired by seed](evidence/M-06i.md#the-load-with-the-factions-layer-paired-by-seed-2026-11-23-claudem06i-load-paired-1123): main `97f7f1bc`, ten seeds, factions off against on as shipped, each arm alone; mean +1.26 ms paired median (6 up, 4 down, p = 0.75), p99 +3.5 ms; one run a side, no noise figure; every audit clean; the row's load item stays open.

## A founder claims the ground its first base will stand on (M-06i) — 12 November 2026 (`claude/m06i-base-site-1111`)

- [M-06i: a founder claims the ground its first base will stand on](evidence/M-06i.md#a-founder-claims-the-ground-its-first-base-will-stand-on-2026-11-12-claudem06i-base-site-1111).

## An evaluation run's preset traits saved as one change (M-06i) — 12 November 2026 (`claude/m06i-eval-presets-1111`)

- [M-06i: an evaluation run's preset traits saved as one change](evidence/M-06i.md#an-evaluation-runs-preset-traits-saved-as-one-change-2026-11-12-claudem06i-eval-presets-1111).

## An AI player buys and bids for what its run lacks (M-06i) — 12 November 2026 (`claude/m06i-wants-1111`)

- [M-06i: an AI player buys and bids for what its run lacks](evidence/M-06i.md#an-ai-player-buys-and-bids-for-what-its-run-lacks-2026-11-12-claudem06i-wants-1111).

## The M-06c to M-06h acceptance mapped to the tests — 12 November 2026 (`claude/m06-acceptance-map-1112`)

- [M-06c to M-06h: the acceptance mapped to the tests](evidence/M-06-acceptance.md).

## A tree on land it may not work set aside in its plan (M-06i) — 11 November 2026 (`claude/m06i-refused-logs-1111`)

- [M-06i: a tree on land it may not work set aside in its plan](evidence/M-06i.md#a-tree-on-land-it-may-not-work-set-aside-in-its-plan-2026-11-11-claudem06i-refused-logs-1111).

## The sight sweep reads each side of a candidate once (M-06k10) — 19 December 2026 (`claude/m06k10-sight-fluid-1219`)

- [M-06k10](evidence/M-06k10.md): what a player sees shown unchanged. `SightExposedEquivalenceTest` (1,271,808 comparisons against the rule as it was) 2 of 2. `NativeSightFaceGameTests` (real blocks, 4,968 cell-kinds) 3 of 3. `SightTest` and `DiggerTest` pass. The related water and faction classes 18 of 18 ×3. No corpus gate, by the lead's ruling, exposure being unchanged. Spark re-read, seed 101, 8 players, bases off: mean tick 38.0 → 29.4 ms against main `af18c3c6`, one run a side.

## A blaze over open lava is not closed on to the rim nor fought from it (F-25c6m2) — 20 December 2026 (`claude/f25c6m2-blaze-lava-rim-1220`)

- [F-25c6m2](evidence/F-25c6m2.md): `NativeBlazeLavaRimGameTests` (STAGED) ×10: LAVA 0 of 10 on #567's code, 10 of 10 after; GROUND 10 of 10 both. The 16 Stronghold, Nether, Blaze, Fight and Portal classes 129/128/129 (the miss intermittent). The corpus gate's one confirmed scene cleared by the lead (main fails it alike; no changed line acting); the death bar met by the by-step table. After main `d1978ea9` (F-25c6m5's `NetherHall`): the fixture builds with `NetherHall.build` at the arrival height; LavaRim ×10 is 10 of 10 for each case; the 22 Nether-side classes 146, 146 and 145 of 146. The miss is `NativeFortressWalkGameTests`, which went 8 of 10 alone on the branch and 10 of 10 on main; it saw no blaze in any run, so the change never ran there.

## A Nether fixture's hall is built where its player came out and put back (F-25c6m5) — 20 December 2026 (`claude/movement-1220-blazereach-isolation`)

- [F-25c6m5](evidence/F-25c6m5.md): gametest only; `NetherHall` builds at the arrival height, clears the arrival portal, puts everything back; main's leftover hall reproduced by staging (2 of 2); BlazeReach and Stronghold ×5, 35 of 35.

## A blaze beyond the fight's reach is closed on first, then fought (F-25c6m) — 20 December 2026 (`claude/f25c6m-blaze-reach-1219`)

- [F-25c6m](evidence/F-25c6m.md): `NativeBlazeReachGameTests` (STAGED, a closed brick hall at Y 80) ×10: main far 0 of 10, near 10 of 10; after 10 of 10 both. The 15 Stronghold, Nether, Blaze, Fight and Portal classes 127 of 127 ×3. The corpus gate passes (11 cleared). The death bar is over on lava, fall and other by one each, in scenes where the changed lines never acted (no blaze fight asked in the gate): the bar met by the by-step table (the lead, 2026-12-20). The gate shows only that nothing else changed; the change's evidence is the fixture.

## The stronghold's walk to a brick takes room over it only as seen open (F-25c6n3) — 20 December 2026 (`claude/movement-1220-findroom-seen`)

- [F-25c6n3](evidence/F-25c6n3.md): `NativeStrongholdRoomSeenGameTests` (STAGED, a stone-brick room whose roof has unseen room over it): main's code fails 10 of 10, the change 0 of 10; 20 classes 147 of 147 ×3; no gate, the corpus playing no portal-room stage.

## The blaze and enderman searches take room over a block only as seen open (F-25c6n2) — 20 December 2026 (`claude/movement-1220-seekblaze-seen`)

- [F-25c6n2](evidence/F-25c6n2.md): `NativeBlazeSeekSeenGameTests` (STAGED, a brick room whose roof has unseen room over it): main's code fails 9 of 10, the change 0 of 10; 17 classes 129 of 129 ×3; no gate, the corpus playing none of the End goal's Nether stages.

## The fortress-walk stand is built where it comes out, in sight's sections (F-25c6n4a) — 20 December 2026 (`claude/movement-1220-fortwalk-placement`)

- [F-25c6n4a](evidence/F-25c6n4a.md): gametest only; the stand built before it sets out, with a portal in it, at x a multiple of 16, z 8 in, y 84; branch 0 of 20 fail (0 not tested); before F-25c6n 10 of 10 fail on turns; main with #597's fixture 1 of 6 not tested, as on CI.

## The fortress-walk fixture sees its wall and is sealed (F-25c6n4) — 20 December 2026 (`claude/movement-1220-fortwalk-sealed`)

- [F-25c6n4](evidence/F-25c6n4.md): gametest only; the wall at x 30, a bedrock shell kept and put back, a not-tested assertion; before F-25c6n 8 of 10 fail (4 turns, 4 not tested), main with it 0 of 10.

## The gate death counter counts what died in the run (F-27a8) — 20 December 2026 (`claude/movement-1220-death-count`)

- [F-27a8](evidence/F-27a8.md): tooling only; `tools/corpus/death_count.py` prints recorded and actual kinds; `test_death_count.py` 6 of 6; main `8d5faef8` re-counted (59 scenes differ), caps from its actual counts proposed.
- [F-27a9](evidence/F-27a9.md) (2026-12-21, Actions run 50719677767): `NativeLogsKeptOutGameTests` alone, main `94f945d9` 0 of 20 failing (3 lines at exactly 8 blocks), the fix `8b60ba32` 20 of 20 with one run on main's failing path rescued; log-only, no corpus gate.
- [F-27a10](evidence/F-27a10.md) (2026-12-22, the replay's ground; test infrastructure only): `NativeReplayGroundGameTests` (STAGED, a scene of its own) on main `db0152fc` with the hook only (a `groundUnder` that touches no block, called by the fixture alone) fails 10 of 10 on each of the dig-down and the water; the branch `a70bf774` passes 20 of 20 on each; the replay classes 18 of 18. Re-base on one main (`5395c9f0`), six runs a side (old 51047599640 and 51066892053, new 51054637434 and 51079454790): deaths a run 77/82/77/81/84/79 → 92/88/90/95/80/90. Scenes with a fully solid floor are flat (−10 deaths over six runs, p 0.96; the settle before the body equal in 75 of 77); the rise is where the floor is open (10% to 30% p 0.017, 30% or more p 0.007). Caps re-derived by the counter's own rule and the baseline from the six new runs: 277 pass, 129 intermittent, 66 fail.
- [e40c12's Nether scenes](evidence/F-27a-nether-scenes.md) (2026-12-23, test infrastructure only): 16 STAGED corpus scenes from Nether deaths, 14 with their portals and fortress put back from the consoles. Three runs on main `262cc554`: seven die every time, four never. `tools/corpus/death_count.py` names piglins, hoglins, blazes, magma cubes and burning apart from "other"; over nine runs every older kind counts as before.

## The walk to a fortress it saw aims at a cell it saw open (F-25c6n) — 20 December 2026 (`claude/movement-1220-fortress-walk-fix`)

- [F-25c6n](evidence/F-25c6n.md): `NativeFortressWalkGameTests` (STAGED, a wall seen across a lava trench six wide): main fails 8 of 9, the change 0 of 10; 16 classes 128 of 128 ×3 with #567 in; the gate passes, the death bar over on fall only (1, 1, 0) with no changed line acting, met by the by-step table.

## A swim back counts once it sets out, not when offered (M-06m3a) — 19 December 2026 (`claude/m06m3a-water-yield-1219`)

- [M-06m3a](evidence/M-06m3a.md), (A) only: `DryMemoryTest` 6 of 6, its new case failing on main. `NativeFactionWalkFromWaterGameTests` (STAGED), a guard: 3 of 3 on main and after. The faction and water classes on (A) alone 66 of 66 and 20 of 20, each ×3. The corpus gate passes, and the death bar is cleared by the lead (one extra drowned-mob death and one extra fall, in scenes no changed line acted in); (B) dropped without a re-gate, its line having fired 0 times there. The shipped pair (with an early (B)): 3 swim backs dispatched and completed, each ending its spell; longest spell 98 s against main's 838 s; 0 drownings.

## A player far out in water swims back to the dry ground it last stood on (M-06m3) — 28 November 2026 (`claude/m06m3-swim-back-to-dry-1123`)

- [M-06m3](evidence/M-06m3.md): the fixture (STAGED, asserting the mechanism) stood dry and carried 0 of 3 before, 3 of 3 after, never stood dry unchanged; `DryMemoryTest` 5 of 5; the 12 water classes 20 of 20 ×3; the corpus gate passes (two confirmed scenes cleared), drownings and water loops as the baseline. The shipped pair, one run a side, had no long water spell: no outcome claimed. In progress: a live read of a long spell resolved by a swim back.

## A faction walk's end on ground it sees along the target chunk's near edge (M-06m2) — 23 November 2026 (`claude/m06m2-walk-end-seen-ground-1123`)

- [M-06m2](evidence/M-06m2.md): the causeway fixture (STAGED, three south of its line) 0 of 3 before, 3 of 3 after, its controls unchanged; 17 faction-walk classes 41 of 41 ×3; the corpus gate passes (one confirmed scene cleared; no faction walk blocked anywhere in the corpus). The shipped configuration, one run a side: 16 walk ends moved to seen ground on the branch, none refused; blocked walks 13 against main's 30, the runs diverged, no effect claimed. In review.

## A swimmer's dry-ground search not asked again from the same cell for 20 ticks (M-06k9) — 23 November 2026 (`claude/m06k9-dry-miss-cache-1123`)

- [M-06k9](evidence/M-06k9.md): the fixture 0 of 3 before (2.00 searches a plan), 3 of 3 after (0.38–0.42), dry ground still found at once on moving and within 20 ticks in place; water and swim classes 17 of 17 ×3; the corpus gate passes. In the shipped configuration the work counted from two commits (`05416e24`, `31fc6a46` the cache off): in the one long water spell 0.110 searches and 419 positions a plan against 1.997 and 7,979; no change elsewhere. Timed, not shown as worse (19.75 against 19.67 ticks a second, a 14% same-jar spread). Done (#506, merged as `853b686c`).

## The hitches in the shipped configuration, and code against container (M-06k) — 22 November 2026 (`claude/m06k-shipped-read-1122`)

- [M-06k: the hitches in the shipped configuration](evidence/M-06k.md#the-hitches-in-the-shipped-configuration-and-code-against-container-2026-11-22-claudem06k-shipped-read-1122): main `8d4d30c2`, 8 players, bases off, sprint off, seed 101. Over 200 ms the swimmer's dry-ground search is 67.7% of the band; over 50 ms the navigator is 25.7% and the sight sweep 14.9%. Two controls with no sampler: main beats `783c9159` (18.9 against 17.7 ticks a second), so this container is the cause, not code since 2026-11-12. This container holds 20 ticks a second on neither commit; the owner's host soak (M-06k7) is the measure. Two fixes proposed for the owner, no code.

## The rules on the eval engine (M-06k) — 12 November 2026 (`claude/m06k-rules-1112`)

- [M-06k: the rules on the eval engine](evidence/M-06k.md#the-rules-on-the-eval-engine-2026-11-12-claudem06k-rules-1112).

## The 36-game-day soak, with the month run's go/no-go column (M-06k7, M-06k8) — 15 November 2026 (`claude/soak-554b0a6-1115`)

- [The soak on main 554b0a6](evidence/eval/soak-554b0a6.md): seed 101, 8 players, the factions defaults, sprint off; 864,001 ticks of 864,000 in 43,602 s, 19.83 ticks a second (20.17 real minutes a game day); no STOP (integrity ok, 36 ledger checks agree, heap high water 1,791 MB), 0 ERROR lines; p99 over 50 ms on 26 of 37 day lines and over 5% of ticks over 50 ms on 7 days, so no-go as the table is written; six rows open. Addendum, a partial restart on 4e5b77d (no `level.dat` kept, so world time, gamerules and spawn start fresh): the knowledge web rebuilt 40 events (10 claims, 30 messages, of 139,373) in 18 ms read and 5 ms replay; days 1 and 2 a mean of 18.4 and 18.7 ms, a p99 of 29 and 27 ms, 8 and 4 ticks over 50 ms; no STOP, WATCH or ERROR. A soak report, no code change.

## The slow ticks of the 8-player faction world recorded with JFR (M-06k6) — 14 November 2026 (`claude/factions8b-jfr-1114`)

- [factions8b on main 24c1aab with Java Flight Recorder](evidence/eval/factions8b-jfr-24c1aab.md): seeds 102 and 101, sprint off; the ticks over 50 ms by family (Kindred's routes 32.5% on 101, its sight scan 26.0% on 102, GC under 1%, the construction planner and SQLite none on the server thread); the worst tick (2.8 s) vanilla's portal-exit chunk generation on an AI player's Nether entry; the rise against 4ba244e mostly the recorder's own (the control on 2026-11-15, seed 102 without it: mean 30.63 ms against 41.32, 2,330 ticks over 50 ms against 9,484); the rest, build or sprint off, not separated. Diagnostic, no code change.

## The hitches attributed by cause (M-06k) — 12 November 2026 (`claude/m06k-hitches-1112`)

- [M-06k: the hitches attributed by cause](evidence/M-06k.md#the-hitches-attributed-by-cause-2026-11-12-claudem06k-hitches-1112).

## The gather's best-tool question asked once per kind of block (M-06k) — 11 November 2026 (`claude/m06k-gather-tool-cache-1111`)

- [M-06k: the gather's best-tool question asked once per kind of block](evidence/M-06k.md#the-gathers-best-tool-question-asked-once-per-kind-of-block-2026-11-11-claudem06k-gather-tool-cache-1111).

## An AI player's own trade and defence, native (M-06i) — 11 November 2026 (`claude/m06i-trade-fixtures-1111`)

- [M-06i: an AI player's own trade and defence, native](evidence/M-06i.md#an-ai-players-own-trade-and-defence-native-2026-11-11-claudem06i-trade-fixtures-1111).

## Faction acts told resting on the Record (M-06i) — 11 November 2026 (`claude/m06i-faction-tell-1111`)

- [M-06i: faction acts told resting on the Record](evidence/M-06i.md#faction-acts-told-resting-on-the-record-2026-11-11-claudem06i-faction-tell-1111).

## The safe zones' chunks gathered once (M-06f) — 11 November 2026 (`claude/m06i-safe-chunks-1111`)

- [M-06f: the safe zones' chunks gathered once](evidence/M-06f.md#the-safe-zones-chunks-gathered-once-2026-11-11-claudem06i-safe-chunks-1111).

## Factions an operator's choice (M-06i) — 11 November 2026 (`claude/m06i-playable-1111`)

- [M-06i: Factions an operator's choice](evidence/M-06i.md#factions-an-operators-choice-2026-11-11-claudem06i-playable-1111).

## F-35a: a walk jumps a one- or two-block gap, 2026-11-09

- Build: `./gradlew build`.
- Native: `NativeNavigationGameTests` (the gap fixture: 0 of 3 before, passing after) with `NativeRanchGameTests`, `NativeHouseGameTests`, `NativeBuildGameTests` and `NativeLakeBedClimbGameTests` alone, 3 runs, 20 of 20 each.

## A dark passage sealed from two or more mobs (F-25c4dc) — 10 November 2026 (`claude/survival-1110-seal`)

- **[F-25c4dc](evidence/F-25c4dc.md):** underground in the dark, with two or more mobs after it along a passage one wide and none
  in reach, it seals the passage on their side, feet then head, and waits behind it; the seal is held as F-25c4cy's cover
  while a hostile is within six and 200 ticks after (product; the kept replay `kindred-43985-707`).
  - `NativePassageSealGameTests` (staged, as it says): two zombies, with a shield, 0 of 3 without the change and 3 of 3 with it;
    one zombie, fought and not sealed out, 3 of 3 both.
  - Eleven classes that fight, take cover and climb (with `ReplayGameTests`), 3 runs: 129 of 129 each; the seal fired only in
    its own fixture.
  - The ten-seed measure against e40a17 is to come (RUNNER 2's survival-1).

## Entries by ID
- [F-38f](evidence/F-38f.md) (2026-12-20, food and fuel facts from the server): each food's nutrition and saturation and each fuel's burn time read from the server's snapshot, vanilla 1.21.1's written as the stand-in; the vanilla check 0 differences (41 foods, 248 fuels) and 0 against the game, ×3; Worth prices a mod's food by its nutrition; core 1,116; the Capabilities, Worth, smelting and food classes 67 of 67 ×3.
- [F-38g](evidence/F-38g.md) (2026-12-21, bosses and exploders from the server's tags): `SurvivalPolicy`'s boss check and `MobThreatObservation.isCreeper` read the installed snapshot (vanilla's four bosses with #c:bosses added; #kindred:explodes, shipped with the creeper); the vanilla check over 130 entity types 0 differences and 0 against the tags ×3; the 21 classes reading bosses, creepers or the snapshot 175 of 175 ×3; core tests pass. Pure and native-fixture results; no corpus gate at 0 differences; no live playthrough.
- [F-38h](evidence/F-38h.md) (2026-12-21, the last literals outside open claims): five `minecraft:` literals in `Territory`, `SafeZones` and `MarketTable` use the names `VanillaIds` already held, same strings; the lowered ratchet fails on main's sources and passes here; `VanillaIdsMovedValuesTest` pins each value; `:companion-core:test` 1132 of 1132. Pure results; the native check is the PR's CI; no corpus gate (equivalence); no live playthrough.
- [E-70a3](evidence/E-70a3.md) (2026-12-21, diagnostic only): a native body's own leaving of the player list logs why and its callers; NativeNightsGameTests and NativePlayerBodyGameTests ×3 24 of 24, one line per body at its stop. The train 19 flake is not yet named: 0 of 20 alone on main, 1 of 48 CI runs. Log only; no corpus gate; no live playthrough.
- [F-25c6j2](evidence/F-25c6j2.md) (2026-12-21, the climb's to-the-wall shuttle): `Digger.climb` refuses a walk to the wall straight back, or to a wall it found no step up at; the sealed-chamber fixture fails on main 20 of 20 and passes on the branch 13 of 13; DiggerTest's case fails on main and passes here; 24 climb and relocate classes ×10 a side; the corpus gate on Actions (run 50725999295, cf12660d) passes, deaths over the bar clearing by step. Pure, native-fixture and corpus results; no live playthrough.
- [F-25c6p](evidence/F-25c6p.md) (2026-12-21, piglins seen and no gold worn): `StrongholdLeg` holds its fortress and blaze steps while it sees an adult piglin and wears no gold, and `FollowUps` takes the gold step then (seen ore clear of piglins only); the STAGED Nether fixture fails on main 10 of 10 (no gold) and passes on the branch 10 of 10 in each of three cases; 11 Nether classes ×3 a side; the corpus gate on Actions (run 50781933601, 3b6aa23c) clears, its one confirmed scene failing alone on main and no marker in the corpus. Pure, native-fixture and corpus results; no live playthrough.
- [F-22c135j2](evidence/F-22c135j2.md) (2026-12-22, the callers' far re-reads): a log-only census (gates 50877686831, 50918364547) found only the flint check's gravel reading a cell changed out of sight (5 in 6 runs), eight sites never run; out of sight the flint check now takes the remembered gravel; `RememberedOrSeenTest`; corpus gate 50927306382 clears (two confirmed failing alone on main with 0 of the marker; over-cap kinds clear by step); walks to gravel unchanged (corrected 2026-12-22: the arrival-scan count is not a walk measure). Pure and corpus results; no live playthrough.
- [F-25c6l5](evidence/F-25c6l5.md) (2026-12-22, the floor a hazard is read from): on the ground, vanilla's supporting block under its box (soul sand, a slab, a block's edge over lava stood on), in the air as before; `SupportLevelTest`; the soul-sand and slab fixture fails main 10 of 10 and passes the branch 20 of 20; the 12 hazard and lava classes ×3; the edge-fight test 0 of 20 on the branch; corpus gate 50982084858 passes. Pure, native-fixture and corpus results; no live playthrough.
- [F-25c6y](evidence/F-25c6y.md) (2026-12-22, no pickup or surplus drop beside a hostile; the weapon held again): surplus drops and walks to drops held while a hostile it sees is within 6, a walk begun meanwhile ended once the held drop is clear; a task ending with no weapon in hand and a hostile within 4.5 has its best true weapon held under its own lease; `WeaponSlotTest`; the STAGED fixture fails on main 10 of 10 for each held case and passes the branch 20 of 20 (7 cases); 23 combat, lava and pickup classes ×3 a side 76 of 76; two corpus gates red (51011788606, 51020552671), the cooldown mechanism measured and not holding, and the lead's committed scene measurement (run 51031834044) met, no set worse. Pure, native-fixture, corpus and scene-measurement results; no live playthrough.

- [E-71e1](evidence/E-71e.md) (2026-11-12, mobs): a block asked for as cover is readied under its step's name, so a mob on it does not stop the swap; the staged fixture 0 of 3 before, 3 of 3 after, and the corpus's kindred-21883 alone 2 of 3 failing on main, 3 of 3 passing with it.
- [F-22c31](evidence/F-22c31.md) (2026-11-09, diagnostics): the voice fixture's "same gather" failure names the action that ran instead, the work line and what was said.
- [F-22c50](evidence/F-22c50.md) (2026-11-11, CI): main's runs are no longer cancelled by the next push; pull requests' still are.
- [F-22c57](evidence/F-22c57.md) (2026-11-11): down its own scaffold over the column's middle, its drop not chased onto a slab beside; staged slab fixture slid 3 of 3 before, 6 of 6 on its column after; build and dig-down classes 3 runs; corpus gate passed (#165).
- [F-22c58](evidence/F-22c58.md) (2026-11-11): a block in the way is not planned to be broken through a torch, sign or flower in the eyes' line (break lines only); planner tests before and after; build classes 3 runs; corpus gate passed.
- [F-22c59](evidence/F-22c59.md) (2026-11-11, diagnostics): a build walk the plan counted on and the navigator found no way for logs the plan's way and the first step the navigator will not take.
- [F-22c60](evidence/F-22c60.md) (2026-11-11, diagnostics): a drop worth walking back for, left lying, says which check left it; portal and obsidian-pickup classes 98 of 98, 3 runs.
- [F-22c61](evidence/F-22c61.md) (2026-11-11, CI): every GameTest class is registered for the suite, checked in the support job; NativeAttentionGameTests registered, 4 of 4 on 3 runs; tools/run-apart.sh for the E-41b benchmarks.
- [F-22c62](evidence/F-22c62.md) (2026-11-11, bring): a hall's door in reach but behind its wall is taken off from its front; the staged fixture 0 of 3 before, 3 of 3 after; NativeBringGameTests 12 of 12, 3 runs.
- [F-22c63](evidence/F-22c63.md) (2026-11-11, tree farm): a patch's mine refused before it broke anything is tried again, the trunk cut down and replanted; the staged fixture 0 of 3 before, 3 of 3 after; eight patch-mining classes 31 of 31, 3 runs.
- [F-22c64](evidence/F-22c64.md) (2026-11-11, diagnostics): a bring's rails by the cell, and any it ends without, say where they lie; NativeBringGameTests 11 of 11, 3 runs; 2026-11-12, a break's collection that ends with its own drop uncollected says why (pure line test 2 of 2). 2026-11-14, the arm named by a probe (one failure in 35 runs): the drop born inside the boat's box over the front, pushed out onto the cell's bed; two fixes taken back; open.; 2026-11-14, the fix: on the boat path a trapdoor over the front while the boat, then the cart, go and the front rail comes up, its drop picked up from inside; the contract fixture 0 of 3 before, 3 of 3 after; the six boat brings 18 of 18; NativeBringGameTests 14 of 14, 3 runs; the corpus gate passes (1 flagged, passing alone on both sides; cleared on the rule's second and third parts); CI pending.
- [F-22c64](evidence/F-22c64.md#fifth-step-2026-11-15-up-on-the-bed-in-its-cell-down-and-out-before-it-is-shut) (2026-11-15, bring): up on the bed in its cell, down and out before the job block goes in; the two staged fixtures 0 of 3 each before, 3 of 3 after; the bring classes 59 of 60 over three runs (the one main's lost cart, F-22c75b); fixture A 33 of 40 then 60 of 60 on main `7d28647` merged in; the corpus gate 290 of 444, both flags cleared
- [F-22c65](evidence/F-22c65.md) (2026-11-11, cover climb): up its own stair out of a cut for food, a look for animals whose walk ends lower than where it last had the sky climbs on instead; the staged fixture 0 of 9 before, 9 of 9 after; F-25c4ag 9 of 9; the cover class 2 of 2, 3 runs; the build green on the merged tree; the corpus gate passes, its three flagged scenes cleared by the lead (reasons in the evidence).
- [F-22c66](evidence/F-22c66.md) (2026-11-12, barriers): a barrier is neither ground to walk on nor a height to aim a look at; the staged fixture 0 of 3 before, 3 of 3 after.
- [F-22c68](evidence/F-22c68.md) (2026-11-12, test only): the late toss-cap staging moves the server's tick only forward; from a start in a day's last 30 ticks the old line stops the server ("Backward tick"), the new one passes 3 of 3; NativeTrustGameTests 9 of 9, 3 runs.
- [F-22c69](evidence/F-22c69.md) (2026-11-12, CI): the build job's limit from 90 to 120 minutes, the suite having outgrown 90. From 2026-12-20 the GameTests run in five parallel shards by class beside the JUnit job, and the `build` check checks every class ran in exactly one shard (step 2; its PR run pending).
- [F-22c69b](evidence/F-22c69b.md) (2026-12-28, CI): six GameTest groups instead of five, split by times from three green runs of the day before; 234 of 533 classes had none. The longest group by reckoning 35 minutes instead of 50; its own CI run pending.
- [E-08a1](evidence/E-08a1.md) (2026-11-14, construction): no way out of a build up over its wall; the ring's last gap with no spot outside, placed from inside before and refused after; the construction package 104 of 104; `next` per call cheaper than main's with a cache within one plan.
- [F-22c93](evidence/F-22c93.md) (2026-11-16, construction): a build waits up to 5 rounds for an animal in a cell it gave up on; the gate's pen whole 3 of 3 after, given up 3 of 3 before.
- [F-25c4dh](evidence/F-25c4dh.md) (2026-11-15, combat): a back-off a mob on foot catches up with is followed by a sword fight, no rest in the open with one after it, no meal while one can get at it; the staged second zombie killed its player 3 of 3 on main, 0 of 3 here.
- [F-22c70](evidence/F-22c70.md) (2026-11-12, night shelter): no torch in a cell of the way it is making; the staged fixture 0 of 3 before, 9 of 9 after.
- [F-22c72](evidence/F-22c72.md) (2026-11-14, night shelter): dug in for the night, no mining step meanwhile from the shelter it dug; the staged fixture 0 of 3 before, 3 of 3 after; 15 night and campaign classes 151 of 151, 3 runs.
- [F-22c73](evidence/F-22c73.md) (2026-11-14, stranding): refused walks to pick up a drop do not strand it; the staged fixture 0 of 3 before, 18 of 18 with its control after.
- [F-22c74](evidence/F-22c74.md) (2026-11-14, pit pocket): a drop under a pocket one high has its head room opened or is set aside, and the search for a goal no move ends in stops at 512 positions; the staged fixtures 0 of 3 before, 3 of 3 after.
- [F-22c75a](evidence/F-22c75a.md) (2026-11-14, test-only): the kiosk fixture's ground put back as its test ends, passed or failed; the pit test in CI's 13-class layout 0 of 3 before, 3 of 3 after.
- [F-25c4de](evidence/F-25c4de.md) (2026-11-11, up for air): a walk up to the water's surface short of breath ends only once its air is full; the staged fixtures pass; the corpus gate passed, the 22 drowning scenes 13 passing against 0 on the baseline.
- [F-25c4df](evidence/F-25c4df.md) (2026-11-15, the attack's check): a weapon broken on a single attack's blow is wear when the game counts exactly one broken; the staged fixture 3 of 3 failing before, 3 of 3 passing after, the rule's own test still refusing a weapon gone uncounted; the corpus gate 0 confirmed, kindred-36022 cleared under the three-part rule.
- [F-25c4di](evidence/F-25c4di.md) (2026-11-15, flint on the way): a follow-up not due no longer searches for gravel; the staged fixture 3 of 3 failing before, 3 of 3 passing after; the corpus gate 0 confirmed; the respawn loop's deaths left open as F-25c4di1.
- [F-25c4di1a](evidence/F-25c4di1a.md) (2026-11-15, the bed it carries): set down only in a pocket with no way in left; the two staged fixtures 3 of 3 failing before, 3 of 3 passing after; the corpus gate 0 confirmed; the respawn loop's deaths left open as F-25c4di1.
- [F-25c4di1b](evidence/F-25c4di1b.md) (2026-11-15, waking at its bed): woken with nothing at its own bed just after a death there, it takes the bed up with one break by hand; the staged fixture 3 of 3 failing before, 3 of 3 passing after; the corpus gate 0 confirmed; the respawn loop's deaths left open as F-25c4di1.
- [F-25c4di1c](evidence/F-25c4di1c.md) (2026-11-15, its bed refused): a refused set-down of its bed offered again only after 200 ticks, and given up for the night after three; the staged fixture 3 of 3 failing before, 3 of 3 passing after; the corpus gate's one confirmed scene cleared by the three-part rule.
- [F-25c4di1d](evidence/F-25c4di1d.md) (2026-11-15, its bed's room): its own body over the bed's cells, it steps clear first; a refused set-down names what stood in them; the staged fixtures 3 of 3 failing before, 3 of 3 passing after; the corpus gate's one confirmed scene cleared by the three-part rule.
- [F-25c4bp1](evidence/F-25c4bp1.md) (2026-11-21, a block fallen from its cell): gravel or sand gone from its cell before its break, with no break of the player's received there and only gains in hand, settles as no effect instead of blocking for reconciliation. Staged fixture 3 of 3 failing before, 3 of 3 passing after; staged corpus scene 3 of 3; corpus gate 0 confirmed of 3 flagged; the change acts only in the staged scene.
- [F-25c4di1f2](evidence/F-25c4di1f2.md) (2026-11-21, its kit within 40 blocks): woken at night, its kit within 40 blocks with the vertical counted is gone back for before the night, if the walks fit. The staged 34-block fixture 3 of 3 failing at bound 24, 3 of 3 passing at 40; 24 related classes pass; the e40a24 waking scenes' deaths level at 1 of 12 a side; the corpus gate passes, 0 confirmed of 10 flagged.
- [F-25c4di1f1](evidence/F-25c4di1f1.md) (2026-11-16, its kit before the night): woken at night near its own kit with nothing hostile in sight, it goes back for the kit before it holes up. Staged fixture 3 of 3 fail before, 3 of 3 pass after; corpus gate 0 confirmed of 7 flagged; the change does not act in the corpus or the e40a24 waking scenes (their kits beyond its bound).
- [F-25c4dj](evidence/F-25c4dj.md) (2026-11-16, the cast's lava): a pool no walk reaches is dug toward from ground it can stair down from, or set aside for the cast's own search. Staged fixture 3 of 3 fail before, 3 of 3 pass after; corpus gate 0 confirmed of 3 flagged.
- [F-25c4dj1](evidence/F-25c4dj1.md) (2026-11-16, the cast's dig along its level): the way along its level kept from call to call, so it does not tunnel to and fro past the lava's line. Staged fixture 3 of 3 fail before, 3 of 3 pass after; pure test fails before, passes after; corpus gate 0 confirmed of 3 flagged; target scene 606 held for the owner (8 of 21 against 2 of 18, no changed line acting).
- [F-25c4dj1](evidence/F-25c4dj1.md) and [F-25c4dj](evidence/F-25c4dj.md) (2026-11-23, the 606 watch): E-40 iteration 30 (`63b97ac9`, #411 in) against 29, seed 606, both batches: portal lit 5 of 6 bodies against 4 of 6, 3 stuck spells against 11, its cast's dig stairs down. Not worse; both rows Done.
- [F-25c4dk](evidence/F-25c4dk.md) (2026-11-22, the hotbar's readied slot): with a full hotbar, a block readied to seal its night shelter and a torch readied to light the way no longer swap each other out of slot 8; the seal is placed. Its fixture `NativeHotbarSwapGameTests` 3 of 3 fail before, 3 of 3 pass after; 29 related classes 215 of 215; on main 2c51fcb1 merged in, the fixture and 4 close classes 3 of 3. Corpus gate: 3 flagged, 0 confirmed; deaths over the baseline's 422 scenes 74, 77, 71 against its 81 to 90.
- [F-25c4di1g](evidence/F-25c4di1g.md) (2026-11-22, its bed's morning take-up): the bed it carries is taken back up without a refusal repeated every tick, from the half it does not stand on, from a stand in sight of it, its pocket's doorway opened by day, a refused take-up set aside. Its fixture `NativeBedTakeUpGameTests` 3 of 3 fail before, 3 of 3 pass after; 250 related tests; on main 8d4d30c2 merged in, a doorway race found and fixed, then 3 of 3 and 6 of 6. Corpus gate: markers 0, 0, 0, 2 flagged, 0 confirmed; beds lost 0; deaths over the baseline's 422 scenes 74, 67, 75 against its 81 to 90.
- [F-25c4at1](evidence/F-25c4at1.md) (2026-11-22, the climb's walk back): a walk back that ended lower than it began is not taken again at once from beside where it began. Its fixture `NativeRetraceLowerGameTests` 3 of 3 fail before, 3 of 3 pass after; 220 of 221 related tests (the known CastPool intermittent); on main 97f7f1bc merged in, 3 of 3. Corpus gate: markers 2, 5, 1, 2 flagged, 0 confirmed; deaths over the baseline's 422 scenes 68, 64, 70 against its 81 to 90 (a corpus observation).
- [F-25c4at2](evidence/F-25c4at2.md) (2026-11-23, the climb's walk back): a walk back that ends lower than where its run of offers began, refused or done, is not taken again at once from beside where the run began. Its fixture's two new cases in `NativeRetraceLowerGameTests` 3 of 3 fail before, 3 of 3 pass after; 181 of 181 related tests; on main `f0aaa389` merged in, 8 of 8. Corpus gate on `b3da0956` against baseline `3354cb33`: markers 4, 7, 10; 7 flagged, 0 confirmed, the lead's clearing by the marker rule.
- [F-25c4dp](evidence/F-25c4dp.md) (2026-11-23, the climb by hand): with no pickaxe, under a block it may not clear by hand, its climb steps aside round it. Its fixture `NativeHandPillarAsideGameTests` fails 3 of 3 before and passes 3 of 3 after, its boxed-in control unchanged; core 1,084 of 1,084; 171 of 171 related tests; on main merged in, 8 of 8. Corpus gate on `1f308ae5` against baseline `3354cb33`: markers 1, 1, 2; 6 flagged, 0 confirmed, the lead's clearing by the marker rule.
- [F-25c4bx1](evidence/F-25c4bx1.md) (2026-11-22, the hemmed-in climb's bound; reverted 2026-11-23, its ceilings held climbs the base continued in iteration 29): with every step refused, the climb to find another way goes no higher than a refused walk's target and two, or eight above where it was hemmed in. Its fixture `NativeHemmedClimbGameTests` 3 of 3 fail before, 3 of 3 pass after; 229 of 230 related tests (the known CastPool intermittent); on main af51e801 merged in, 3 of 3. Corpus gate: markers 14, 12, 14, 6 flagged, 0 confirmed; two intermittent scenes the bound acted in read as stuck regardless; deaths over the baseline's 422 scenes 70, 70, 74 against its 81 to 90 (a corpus observation).
- [F-25c4bx2](evidence/F-25c4bx2.md) (2026-11-28, the cast at its frame's floor): with no walk to a stand it digs along to its stand rather than climbing away. Its fixture `NativeCastFloorAlongGameTests` (staged, two cases) fails 3 of 3 before and passes 3 of 3 after; the gate on `3967f205` is 0 confirmed.
- [F-25c4bx3](evidence/F-25c4bx3.md) (2026-11-28, the cast a few above its frame's floor): near its stands with no walk to one it digs down to its stand rather than climbing away. Its fixture case in `NativeCastFloorAlongGameTests` (staged) fails 3 of 3 before and passes 3 of 3 after; the gate on `7f8ce083` is 0 confirmed. Open until a live read with its marker and a cast from there.
- [F-25c4bx4](evidence/F-25c4bx4.md) (2026-12-21, the cast far from its frame site): with every stand refused it goes back to the site's stand by legs, digging down to it, or gives the site up and casts anew. Its fixture `NativeCastWalkBackGameTests` (staged) fails 3 of 3 before in three cases and passes 3 of 3 after in all four; the Actions gate on `401650b0` (run 50699785557) clears under the provably-unreachable clause. Open until a live read with its marker.
- [F-25c4du1](evidence/F-25c4du1.md) (2026-12-21, the cast's frame sites): a refused walk to the stand keeps a frame with obsidian in it, and no site is chosen over its own obsidian or obsidian it cannot harvest; the give-up names its refusal. Its fixture `NativeCastOwnSiteGameTests` (staged, three cases) fails 10 of 10 on main and passes 3 of 3 ×3 after; the Actions gate on `cfeed889` (run 50719814955) clears. Open until a live read with its marker.
- [F-25c4dy](evidence/F-25c4dy.md) (2026-12-21): a portal a teammate lit, told as a heading and taken up only on sight; `NativeToldPortalGameTests` (4 cases) from committed heads: main TOLD fails 10/10, guards 10/10, branch 20/20; related classes ×3; `TeamNotesTest` 4/4; build; corpus gate passed (run 50829275566).
- [F-25c4dz](evidence/F-25c4dz.md) (2026-12-21, the climb for water under water): it does not turn away from the water over its own ceiling; it opens that block, fills from the source behind it, reseals with a block of its own and lets its tunnel drain (F-35g's steps), only with an empty bucket, a block to put back, full air and half its health; `NativeWaterOverGameTests` (STAGED, one stone under a 49-wide pool 25 deep; the fetch and two controls) main 10 of 10 failing (a), the branch 20 of 20; `DiggerTest` 20 of 20, `WaterOverGuardsTest` 2 of 2; F-35n's box corrected (blackstone, STAGED) and a dz case, main 10 of 10 / branch 20 of 20; corpus gate run 50860226211 passes, 0 confirmed. Gated; the live read remains.
- [F-25c4ed](evidence/F-25c4ed.md) (2026-12-22, inside a wall in deep water): the dig-out is not stopped for air, and it steps to the middle of its own cell out of the wall beside it; `NativeWallInWaterGameTests` (STAGED, CONTROL): main STAGED 10 of 10 fail, branch 20 of 20; CONTROL 10 of 10 main, 20 of 20 branch; `WallEscapeTest`; classes ×3 a side 0 red; gate 50932386444 cleared by the lead, the death check passes. Merged as #735 (train 46).
- [F-25c4ec](evidence/F-25c4ec.md) (2026-12-22, afloat beyond its dry search): with nothing dry within 16 and no swim back, it swims for the nearest shore it sees that it can climb onto, giving a shore up after a swim no nearer; `NativeSeaShoreGameTests` (STAGED re-staged once from dzA1's lines, CONTROL, CLIFF): main STAGED 10 of 10 fail, branch 20 of 20 each case; `SeenShoreTest`; water and swim classes ×3 a side 0 red; gate 50949923850: two confirmed scenes cleared by the lead by equivalence (the change chose nothing in either), the death check passes.
- [The second stuck figure](evidence/eval/no-pickaxe.md) (2026-12-22, eval-only): `nopick.py`, the share of player time below ground with no pickaxe, beside the official stuck figure, which is unchanged; right about the pickaxe in 304 of 315 saved inventories, its 11 misses all low; `test_nopick` 5 of 5. No runtime tests.
- [e40c12r](evidence/eval/e40c12r-6927f5d/notes.md) (2026-12-22, E-40 rung c, ten seeds on GitHub's runners, main `6927f5d8`): iron (median 24.6 min) and portals (9 of 10) meet the exit bars; stuck (1 of 10 under 10%) and deaths (median 2.375 a game hour) do not; no blaze rods. [F-25c6k](evidence/F-25c6k.md) read live: three teammates dug down to a teammate's portal and crossed. [F-25c4ea1](evidence/F-25c4ea1.md) reopened on four hungry crossings.
- [e40c11r](evidence/eval/e40c11r-97a9e8f/notes.md) (2026-12-22, E-40, ten seeds on GitHub's runners, main `97a9e8f7`): the rise in Overworld deaths against e40c12r, 34 to 65, is **not confirmed** by the rule its card set (p 0.132 where 0.05 was needed; five seeds rose, five fell; first deaths 13 and 13).
- [e40c14](evidence/eval/e40c14-7e487ea/notes.md) (2026-12-23, E-40 rung c, ten seeds on GitHub's runners, build `7e487ead`: main `2803b8ce` and #882): deaths against e40c13, 77 to 86, are **neither a fall nor a rise** by the rule its card set (p 0.60 and 0.41 where 0.05 was needed). Iron (median 23.9 min) and portals (10 of 10) meet the exit bars; stuck (0 of 10 under 10%, official plus missed) and deaths (median 1.875 a game hour) do not. No blaze rods. Of its nine marks two are met (#830, #855). [All 86 deaths](evidence/eval/e40c14-7e487ea/deaths.md) read one by one.
- [e40c13](evidence/eval/e40c13-2fc0e75/notes.md) (2026-12-22, E-40 rung c, ten seeds on GitHub's runners, main `2fc0e752`): deaths against e40c12r, 98 to 77, are **not shown** to have fallen by the rule its card set (p 0.145 where 0.05 was needed). Iron (median 21.9 min) and portals (10 of 10) meet the exit bars; stuck (0 of 10 under 10%) and deaths (median 1.5 a game hour) do not. Four blaze rods on one seed, none brought home. [All 77 deaths](evidence/eval/e40c13-2fc0e75/deaths.md) read one by one. `tools/eval/missed_stuck.py` (new, eval-only, 6 tests) counts the stuck time the official figure misses.
- [F-25c4di1h](evidence/F-25c4di1h.md) (2026-12-22, woken with nothing at night in the open): with a mob coming, none in reach and none seen within its own R (from that mob's speed and width; a zombie 12.6, a spider 20.9; `PitClearTest`), it digs three down by hand in its own column and caps it with its own dug block, given up at once when it cannot; `NativeWakeInTheOpenGameTests` (STAGED, a grass field at night, two zombies and a skeleton 14 off) main 10 of 10 failing, the branch at `56d6f017` 19 of 20; 12 co-measure classes pass; corpus gate run 50949479417 passes the death bar, 1 confirmed cleared on the rule. Live, 8 of 8 pits given up: safe, the gain not shown (F-25c4di1i). Reopened after the targeted spider run (branch 7, main 3). The per-mob R fix at `ed60b896`: ×40 40 of 40, co-measures 29 of 29, and the 22521 re-run branch 4 against main 6 (p 0.91). Gate run 51005438609: one over-cap creeper death came 98 ticks after a marker. The scene alone ×10 a side gives creeper deaths branch 1, main 0 (p 0.50), and failures 7 against 10. Closed 2026-12-22 at the lead's word.
- [F-25c4di1k](evidence/F-25c4di1k.md) (2026-12-22, its bed's room behind a cover): a cover a bare hand clears at once on the line to a cell of its bed's room (a sculk vein, glow lichen) is cleared first, keeping nothing, then the cell dug; `NativeBedRoomCoverGameTests` (STAGED, two cases) main 10 of 10 failing each, the branch 20 of 20 each; 8 co-measure classes pass; corpus gate run 50976000222 passes, 0 confirmed. Gated; the live read remains.
- [F-25c4cr2](evidence/F-25c4cr2.md) (2026-12-21, the reserve's search bound): a player up for wood with its last pickaxe has its search counted only under the open sky or on a climb that has stopped gaining height, not on the climb up; `NativeReserveClimbGameTests` (STAGED, 40 below with deepslate, trees on top) fails on main 10 of 10 and passes 20 of 20; `ReserveSearchClockTest` 7 of 7; 32 classes 62 of 62 ×3 each side; corpus gate run 50809628062 passes, 0 confirmed. Gated; the live read remains.
- [F-25c4cr3](evidence/F-25c4cr3.md) (2026-12-21, a walk to a known tree refused from under its own roof): held until it is up (below ground, or in a pit or shaft of its own), not set aside, the climb next; `NativeCoveredWalkGameTests` (STAGED, a covered pocket three below, three known trees on top) fails on the base 10 of 10 and passes 20 of 20; `CoveredWalkHoldTest` 5 of 5; 26 classes 57 of 57 ×3 each side; corpus gate run 50829686828 passes, 0 confirmed. Gated; the live read remains.
- [F-25c4gs1](evidence/F-25c4gs.md) (2026-12-27, log only: up and after logs, which rule keeps out the trees it knows): no decision reads it, so no gate; `NativeCoveredWalkGameTests` (STAGED, a second case with planks against its trees' trunks) says the line once with the rule for each of three trees, and never in F-25c4cr3's own case; with the two logs-kept-out classes 4 of 4 in five plays. Read in twenty whole games: four lines after 139 climbs, no one rule; closed.
- [F-25c4bi2](evidence/F-25c4bi2.md) (2026-12-27: with every slot taken it throws one whole stack it has plenty of for the food at its feet): `NativeFullPackFoodGameTests` (STAGED from a kept moment) 40 of 40 in all four cases, main's campaign 0 of 10 in three of them; 18 classes three times, 192 of 192; the paired gate 52136428031 passes, the rule used there once. The live read remains.
- [F-25c4ea2](evidence/F-25c4ea2.md), with [F-25c4ho](evidence/F-25c4ho.md) (2026-12-27: raw meat is cooked before it is eaten and before a crossing to the Nether, and a player walled in and only waiting eats): counted on run 52174940007: thirteen cases of the one and two of the other, all STAGED, 40 of 40 each; switched off, 0 of 20 in nine of them, 4 of 20 in OPEN_SIDE, the five guards as with it. **One bar missed:** the crossing class's `afterAWholeDayHeldItIsLetThroughAndStays` 38 of 40, two deaths in lava with an empty bag; 150 plays a side after it none, 40 a side on the two grounds themselves none; it goes on by the lead's word, watched in ten full games. 62 classes twice a side, one red each round with it and one on main, neither its fault; 0.8% more game ticks. The short paired gate passes (run 52184180365): 113.3 failing scenes a run, main 115.7; 22 meals eaten in a wait and 7 cooked there.
- [F-25c4hm1](evidence/F-25c4hm.md) (2026-12-27, log only: why it leaves a tree uncut): no decision reads it, so no count and no gate; `TreeLeftTest`; `NativeTreeLeftGameTests` (STAGED), with three neighbour classes 6 of 6 three times. The live read, e40c18, remains.
- [F-25c4gv](evidence/F-25c4gv.md) (2026-12-27: the step down it digs under a lake is taken, not filled and dug again): `NativeLowerStepGameTests` (STAGED from a kept moment) 40 of 40, main's `Digger` 0 of 10; `DiggerTest`; 31 classes three times, red only in the two sea tests that are red without it (F-22c226); the paired gate 52100073300 passes with its line never reached. It doesn't free a player from under the lake. The live read remains.
- [F-25c4dv](evidence/F-25c4dv.md) (2026-12-21, the cast's mould): the mould judged by the pour's own face rule, and leaves behind the next water cell cleared while they can be seen. Its fixture `NativeCastMouldFaceGameTests` (staged, the leaves case) fails 10 of 10 on main and passes 3 of 3 after; the cast classes 122 of 122 ×3 a side; the Actions gate (run 50765579189) accepted. Open until a live read with its marker.
- [F-25c4dn](evidence/F-25c4dn.md) (2026-11-23, a craft's room): a craft is offered only when its result has room in the pack, otherwise room is made first, and a refused craft says why. Its fixture `NativeCraftRoomGameTests` 3 of 3 fail before, 3 of 3 pass after (a second change found by it, 1 of 3 before that); 213 related tests; on main 285de9df merged in, 3 of 3. Corpus gate: markers 0, 0, 0 (the corpus has no scene that reaches the rule), 6 flagged, 0 confirmed; deaths over the baseline's 422 scenes 72, 65, 70 against its 81 to 90 (a corpus observation).
- [F-25c4dn](evidence/F-25c4dn.md) (2026-11-23, the live read): E-40 iteration 30's 404 against 29's, both batches: 2 stuck spells against 15, no crafting-table spells, no craft refused for room.
- [F-25c4dq](evidence/F-25c4dq.md) (2026-11-28, the branch mine's legs): a branch mine begun beside ground it has stood in lays its legs where it has stood least. Its fixture `NativeBranchAwayGameTests` (staged) fails 3 of 3 before and passes 3 of 3 after; the gate on `bf6c3f88` is 0 confirmed; against main ×3 no worse, no corpus gain. In progress until iteration 32's live read.
- [F-25c4dr](evidence/F-25c4dr.md) (2026-11-23, the cast's walk up to its lava): after a fill refused from where it stands, the walk up is offered only where it moves the feet, once a cell; otherwise the rock over the source is opened, or a dig toward it, or the fill once more. Its fixture `NativeCastWalkUpGameTests` (staged) fails 3 of 3 before (800-odd walks up in place) and passes 3 of 3 after; the gate on `fefd33ad` is 0 confirmed. Core on the merge not completed (main's `GeneratorsTest`, see the evidence).
- [F-25c4dl](evidence/F-25c4dl.md) (2026-11-22, its sealed shelter): at night its own seal from tonight is not broken by its branch mine before daylight; the staged fixture 3 of 3 failing before, 3 of 3 passing after; the corpus gate passed, 3 flagged and all cleared; the hold scenes alone, raw iron 0 on main and 1 on the branch.
- [E-40a1a](evidence/E-40a1a.md) (2026-11-22, a hand-over let go): a hand-over it gave up on is not promised again to the same teammate until the teammate comes nearer, its kit changes, or, the piece not yet made, it holds more of the material. Its fixture `NativeTeamShareGameTests` (a new case) 3 of 3 fail before, 3 of 3 pass after; 30 related classes 220 of 220; on main ce74e567 merged in, the fixture and 3 close classes 3 of 3. Corpus gate: marker 0 in each run (no scene has a teammate), 6 flagged, 0 confirmed; deaths over the baseline's 422 scenes 71, 69, 74 against its 81 to 90. Live counts follow from E-40 iteration 27.
- [F-25c4dm](evidence/F-25c4dm.md) (2026-11-22, a teammate's lava): short of lava with none seen and no cave, a player walks to where a teammate told it the teammate filled its cast's bucket, before mining blind; a refused or fruitless walk is set aside with its reason; no player in a match is told. The staged fixture failing before in both cases, 3 of 3 passing after; the corpus gate passed as a no-harm gate (the corpus has one player to a runtime, so its markers are 0 by construction), 7 flagged and all cleared, portal lit and deaths not worse.
- [F-25c4dm1](evidence/F-25c4dm1.md) (2026-11-23, the cast's floor): a frame's block is poured from the frame's floor, and from under it with no walk back up it digs its own way back to the stand before anything climbs away. The staged fixture 3 of 3 failing before ("climbed away from its frame, 8 over the floor"), passing after; with its neighbours 105 of 105 in each of 3 runs. The corpus gate: 7 flagged, 6 cleared, the confirmed zombie scene cleared by the lead under the three-part rule; portal lit, deaths and the first pour to lit not worse, against older gates' runs (67ef4422, afa9b77c).
- [F-25c4dm2](evidence/F-25c4dm2.md) (2026-11-23, near the told lava): within six of the told place and before the pool is in sight, it walks onto the told cell and looks rather than handing on to the blind dig; a told walk cut short for its safety twice sets the place aside. The corner case 3 of 3 failing on main with #457's CI message, passing after; the bound's case passing; the corpus gate passed, 3 flagged and all cleared, markers 0 by construction, deaths not worse, portal lit 2 of 6 against 4 of 6 ruled not worse at the gate's bar (p = 0.28).
- [F-27a2](evidence/F-27a2.md) (2026-11-14, corpus harness): a scene recorded in the Nether or the End is staged there; the Nether fixture 3 of 3 failing before (made in the Overworld), 3 of 3 passing after; the corpus gate 0 confirmed, sol-10569 cleared under the three-part rule (main 2 of 9 alone, the branch 2 of 9).
- [F-27a3](evidence/F-27a3.md) (2026-11-15, corpus harness): the leftover count skips a stop's "its collection ended (authority ended)" and "The fight was interrupted" lines; each test failing before, passing after; over 288 kept corpus logs 10 counted before, 7 after, all 7 the pre-#258 name collision.
- [F-27a3a](evidence/F-27a3a.md) (2026-11-22, corpus harness): the leftover count skips the periodic "Kindred cost: day N" line, whose webs by player name every player; its test failing before, all 31 `tools/corpus` tests passing after; on E-40a1a's gate logs 35, 34, 36 before, 0, 0, 0 after.
- [F-27a4](evidence/F-27a4.md) (2026-11-15, corpus harness): a scene kept at each respawn, round its waking and, within reach, its death and drops; the box rule on Sol's own pairs and a staged capture through the runtime's respawn pass; the captured waking played alone through the corpus passed and reported its armour.
- [F-27a5](evidence/F-27a5.md) (2026-11-16, corpus harness): a waking scene's campaign is told of the death it records, as its own died() learned it; the staged test passes; 14 replay tests pass.

- [F-22c75b](evidence/F-22c75b.md) (2026-11-14, test-only): an audit of the blocks each fixture sets outside its plot (345 of 818 tests in 102 classes); a restore never writes into another test's plot; a second kept box put back; the atlas fixtures keep their raised ground, whose night floor failed two bring tests placed after it 2 of 2 on main's code, 31 of 31 in 5 runs after; #294 merged; batch 2, the players' own blocks counted and the house and build fields kept, merged (#303). Batch 3: 11 portal-campaign fixtures keep their ground, 16,697 blocks left outside their plots before, none after in 6 runs. Batch 4: the rescue-rounds, boat and hearing fixtures keep their ground, 106,652 blocks left before, none after in 6 runs; both merged (#315, #316). Batch 5: 23 arena, ring, yard, scene and hallway tests keep their ground, 426,664 blocks left before, none after in 3 runs; kept chunks held loaded until put back, which fixes a crash-arena test failing "Nothing dropped" (2 of 3 on main, 30 of 30 in 3 runs after); merged (#324). A restore spares ground another live test keeps, as it spares its plot. Batch 6: the rescue pits, bridge courses and grief floors (21 tests) keep their ground, about 4,215 not air above the floor left a run before, none after in 3 runs. Batch 7: 13 portal-campaign fixtures keep their ground, 1,205 not air above the floor left a run before, none after in 3 runs. Batch 8: 16 fixtures in six classes (cave ledge, trip-down, trust, rescue recipes, End, navigation) keep their ground, 3,454 not air above the floor left a run before, none after in 3 runs. Batch 9: 13 fixtures in six classes (stranded return, team share, stair, manhunt, loot, shelter seal) keep their ground, 1,478 not air above the floor left a run before, none after in 3 runs. Batch 10: 11 fixtures in eight classes (build needs, trading hall, match, world record, faction power, passage seal, cart, reroll) keep their ground, about 865 not air above the floor left a run before, none after in 3 runs. Batch 11: 13 fixtures in six classes (fall, territory, blast, bucket, lessons, work restart) keep their ground, 310 to 324 not air above the floor left a run before, none after in 3 runs. Batch 12: 9 fixtures in five classes (raid, storage, territory refused, autonomy, team portal) keep their ground, 9 not air above the floor left a run before, none after in 3 runs. Batch 13: the audit names the dimension a block is set in, and a kept box may be in another world; gold's and nether's nether rooms and the portal test's lifted ground keep theirs, 12,559 not air left in the nether a run before, at most 15 of natural growth after in 3 runs. Batch 14: the build battle's water, its writer named by the diagnostic (the arena's snapshot restore at the stop), kept by raising four fixtures' boxes to the arena box's top; 10 of 10 in 3 runs.
- [F-25c4dg](evidence/F-25c4dg.md) (2026-11-14, out from under the sea): with no pickaxe, sealed in a shaft under the sea, it opens the roof by hand and swims up; the staged fixture 3 of 3 failing before, 3 of 3 passing after; the run's two scenes 3 of 3 each alone on the fix; the corpus gate 0 confirmed, sol-10569 cleared under the three-part rule.
- [F-25c6k1](evidence/F-25c6k1.md) (2026-12-20, a hopeless way not planned again and again): a made way whose partial plan gains nothing cools down, 1 s doubling to 60 s, serving the same walk or empty from the same cell and planning edits afresh; the moat fixture planned 225 of 225 asks on main c9559a07 (10 of 10 failing) and 7 to 9 on the branch; route classes 46 of 46 ×2 on aba5b6ec; corpus gate 3 on 656d2e2a: 1 confirmed, cleared with no marker; death bar met with by-step rows; the final review's fixes (the cells set aside keyed, more forgetting only): a cell set aside mid-cooldown replanned at once (failing 2 of 2 on f424f6a3), route classes 47 of 47 ×3, scenes 134460 and 42702 alone ×10 no worse than main.
- [F-25c6l](evidence/F-25c6l.md) (2026-12-19, Nether falls; a STAGED fixture and a log line, no fix): stairs from a tunnel mouth over lava 0 of 120 falls on main ae37a679 in six variants (F-25c6l2 not reproduced); a step ended in the air now logged once with its jump, peak, any other touch of the hand and its flight, its case failing on main and passing on the branch.
- [F-25c6l4a](evidence/F-25c6l4.md) (2026-12-20, a lava escape not through lava): a bank whose straight way crosses lava is passed over, and with dry feet beside lava it steps to its own cell's middle; 707 Sol's staged step beside a lavafall failed 10 of 10 on main 8d5faef8 and passed 10 of 10 on 930023ce; the escape classes 62 of 62 ×3; corpus gate 0 confirmed; death bar met with by-step rows.
- [F-25c6l4b](evidence/F-25c6l4b.md) (2026-12-20, a stair step not beside lava): a stair landing with lava beside it at the feet or the head, or over its head, is refused by the core planner; 707 Sol's staged climb planned that stair on main 05bb4038 10 of 10 and a pillar on b742b415; stair and route classes 85 of 85 ×3; corpus gate 2 confirmed, cleared by the rule; death bar met with by-step rows.
- [F-25c6k3k](evidence/F-25c6k3k.md) (2026-12-22, the blaze-spawner case's rescue counted by the spawner): the 48-hour census's 6 failures in three shapes, (A) the test's bound anchored at the scene's start (fixed here, test-only: within the leg's 7-block wait of the spawner), (B) closed by F-25c6t1's f6017e23, (C) for #787 / F-22c151b; the three recorded points checked against the new bound; the class ×40 on Actions 40 of 40 with 0 failures. Native-fixture results only; no live playthrough.
- [F-25c6k42](evidence/F-25c6k42.md) (2026-12-27, called away from a block it could mine, it walks back to it): a walk that ended where the block could be mined is no try, three times at most; `NativeWalksBackGameTests` (STAGED) Backer 40 of 40, main 0 of 10, the guard Viewless 40 of 40; 60 classes three times, 402, 403 and 403 of 403, the one red in the bring's own code; corpus gate 52036232012 passes. The live read remains.
- [F-25c6i17a, b, d, e, f](evidence/F-25c6i17-healed-hunt.md) (2026-12-27: losing to an enderman, or hurt and after its pearl, it fights from under a low roof): `NativeLowRoofGameTests`, `NativeLowRoofElseGameTests`, `NativeLowRoofAlongGameTests` (STAGED), fifteen of sixteen cases 40 of 40; the cave room 77 of 80 where its bar allows one dead, run apart till F-25c6i17h; `LowRoofTest`; 51 classes three times, one red that main has too; the paired gate 52151205820 passes, no roof built in it. The live read remains.
- [F-25c6i17i](evidence/F-25c6i17i.md) (2026-12-28: a look at an enderman gives way to the blow once it stands near enough): `NativeLowRoofElseGameTests` (STAGED) Steppearl, Offpearl, Pearler and Nearpearl 40 of 40 each, half on an old server; main red 10 of 10 in Steppearl; the paired gate 52303854295 passes, its line in none of its runs.
- [F-25c6k35](evidence/F-25c6k35.md) (2026-12-27: by its own dig below ground a player lets a mob on foot come to it): `NativeFightsFromDigGameTests` (STAGED): four more round the corners, 0 of 40 dead where main has 36 of 40; two faults of its own mended and every case counted again from zero; `FightsFromDigTest`; 65 classes three times, 350 of 350; one paired gate with F-25c6k40, 52101438119, passes. The live read remains.
- [F-25c6k40](evidence/F-25c6k40.md) (2026-12-27: at 14 health or more, armed and with a shield, it seals itself off from the same zombies once): `NativeSealsOnceGameTests` (STAGED) 40 of 40 in all four cases, without it Resealer 0 of 10; `SealsOnceTest`; 65 classes three times, 350 of 350, and the paired gate 52101438119, both with F-25c6k35; its line never reached there. The live read remains.
- [F-25c6n4](evidence/F-25c6n4.md), [F-25c6n4a](evidence/F-25c6n4a.md), [F-25c6n4a1](evidence/F-25c6n4a1.md) (2026-12-22, the fortress-walk fixture's rows closed): each merged (trains 7, 12 and 20, each 8 of 8 green); in CI SPEED's 48-hour census, on heads carrying n4a1 the test passed 247 of 247 with 0 failures, and its 5 failures, all on heads lacking n4a and n4a1, are each one of the rows' own findings. Gametest only; no live playthrough.
- [F-25c6n32](evidence/F-25c6n32.md) (2026-12-27), with [E-07e4](evidence/E-07e4.md): fighting beside lava a player takes no jump or step that a blow or its own slide would end in it; `NativeLavaFootingGameTests`, `NativeTossLengthGameTests` (STAGED): on a ledge and in a portal between lava 40 of 40 dry, main 2 and 0 of 20; a hoglin's forty blows 20 of 20, main 11; the corpus gate passes.
- [F-25c6n35](evidence/F-25c6n35.md) (2026-12-27): a walk that brushes a wall doesn't hop with lava two blocks past its next step; a kept moment of a real walk, played again: in the lava there in 0 of 40, main 12 of 20; with no lava it hops as before, `NativeLavaSideWalkGameTests` (STAGED) 40 of 40.
- [F-25c6n39](evidence/E-07e4.md) (2026-12-27, test-only): `Hogtoss` in `NativeTossLengthGameTests` lets no single blow of the player's run between two fights; 40 of 40, and with E-07e4's step out 7 of 7 in the lava.
- [F-25c4dh9](evidence/F-25c4dh9.md) (2026-12-21, a step back that gets nowhere ends): a retreat ends BLOCKED off its level (its feet block outside its start's and goal's band) or after 10 ticks no nearer, neither judged in a fluid, and the tactical step back is held 100 ticks after, its side and the opposite set aside from there; the Knocked fixture fails on main 373784d8 5 of 5 and passes on the branch 10 of 10, the Pinned, Chased and Jumped cases on both; the 20 retreat-related classes ×3 183 of 183; the corpus gate on Actions (run 50695819544, 715af2e9) passes with deaths within the caps but fall in one run, whose rows clear by step. Pure, native-fixture and corpus results; no live playthrough.
- [F-25c4dh7](evidence/F-25c4dh7.md) (2026-12-21, the live read on e40c10): the held-to-fight marker before 4 of 20 deaths, deciding none (each at 4.4 health or less with no way off or a shot coming, each hold a second or less, none looping); console read only, no run of ours.
- [F-22c75c](evidence/F-22c75c.md) (2026-11-14, test-only): the seen-columns yard inside its own wide structure; BranchMine + SeenColumns 1 of 3 failed on main with CI's message, 5 of 5 each of 3 runs after; CI on the PR remaining.
- [F-22c80](evidence/F-22c80.md) (2026-11-15, test-only): hostile mobs that come at the player in GameTests; `TestContext.spawnMob` clears every goal, `FixtureGround.hostile` keeps them; batch 1, MobRhythm, switched.
- [F-22c84](evidence/F-22c84.md) (2026-11-15, test-only, diagnostic): every item leaving a live bring test's ground logged with how it left; cause #1 (take-up drops left unreached, then despawned) named and routed to CI GREEN, F-22c85 (in #318); lectern and chunk lines added; cause #2 (the held-behind test's cart and boat left in the cell while a walk to the stand repeated, run 43719957093) caught and routed to CI GREEN; cause #3 (the dirt: the hall door's climb-out step left standing) named, a staged fixture failing on main 3 of 3, routed to CI GREEN and fixed there (the door's climb never spends what the bring takes home; the fixture 3 of 3 after); the lectern loss still open.
- [F-22c87](evidence/F-22c87.md) (2026-11-15, test-only): the build battle's sandstone counted once as the round ends, so a later failing check is named, not hidden behind "0, 0" once the arena is cleared.
- [F-22c77](evidence/F-22c77.md) (2026-11-14, workstations): a workstation goes down where it fits whichever way it is turned, and a cell refused three times is let be; the staged fixture 0 of 3 before, 3 of 3 after.
- [F-22c79](evidence/F-22c79.md) (2026-11-15, digging out): its eyes in a falling column beside it, a player steps to its own cell's middle and out of the wall; the staged fixture 0 of 3 before, 3 of 3 after; the three e40a22 suffocation scenes alone 0 of 9 on main, 9 of 9 after
- [F-22c83](evidence/F-22c83.md) (2026-11-15, test-only): the paced open-water test lets an interval be only for a faction walk that completed in it with no water set-aside, every other held to the decision interval; the failure not reproduced locally (main 10 of 10), #330's CI log the failing case; after 10 of 10, a no-regression check
- [F-22c86](evidence/F-22c86.md) (2026-11-15, ranch): the herd inside a pen as a run begins is counted penned, so one that slips out as the player goes in is fetched back; the staged fixture 0 of 3 before, 3 of 3 after; the corpus gate 287 of 458, 4 flagged, all cleared.
- [F-22c91](evidence/F-22c91.md) (2026-11-21, ranch): its crafting table kept clear of its own pen, a block round it and the gate's approach; the staged table in the pen 0 of 3 before, 3 of 3 after; `NativeOwnRanchGameTests` ×5 9 of 9 each.
- [F-22c92](evidence/F-22c92.md) (2026-11-15, test-only): a ranch test's retried check with its player's body gone fails as an assertion, not by crashing the game-test server; the staged null player 0 of 3 before, 3 of 3 after.
- [F-22c84a](evidence/F-22c84a.md) (2026-11-15, bring): under the shut trapdoor the stand is reached and the hold ends, the boat's item fetched; with CI's signature 7 of 20 on main, 0 of 20 with the fix (p = 0.004); the corpus gate 291 of 458, 7 flagged, all cleared.
- [F-22c84b](evidence/F-22c84b.md) (2026-11-21, test-only, diagnostic): short of dirt, the bring's last check names the dirt standing in its ground and what Hal holds; its own test passes, the check unchanged.
- [F-22c89](evidence/F-22c89.md) (2026-11-16, test-only): the told-trees strip laid flush with the floor beside it; Dune set down 31 off its edge, ticks to wood at or above 3000 in 5 of 10 on the old strip, 0 of 10 flush (p = 0.016); the behaviour filed as F-22c90.
- [F-22c90](evidence/F-22c90.md) (2026-12-19, a notch at a soft bank): with no pickaxe, under open sky, beside a two-high bank whose top block is soft and has no sand or gravel on it, it cuts that block by hand and steps up before walking back, and once up the rise it is stranded no longer; read from the cells beside it, no heightmap. The staged raised-strip case 0 of 10 at or above 3000 ticks against main's 6 of 10 (p = 0.0054, criterion stated before the runs); the sand-rim control never in a block in 22 copies; 11 related classes 120 of 120 ×3; build green; corpus gate 22 flagged, none with a notch line, the zombie and fall excess ruled not caused (no notch line within 64 blocks of any of those deaths). Its heightmap depth read in the pickaxe branch filed as F-22c135.
- [F-34h](evidence/F-34h.md) (2026-12-21, tools only): an evaluation run sets the Factions mode's settings as its operator does, `run.py --factions KEY=VALUE` writing `config/kindred/factions.properties` (the border, `spawnExclusion`, ...), a staged condition kept in `run.json` with whether the server read it; unknown keys and bad values refused before the server starts. `FactionsSettingsTest` 4 of 4; the eval tests 50 of 50; the border from the settings already `NativeSafeZoneGameTests`'.
- [F-34h1](evidence/F-34h1.md) (2026-12-21, tools only): `run.py` passes the voice's and the Chronicle's four daily token caps by exact name, only where the scenario says `strategist=on` or `voice=on`; every other `KINDRED_` variable still stripped, so a run keeps the pages plain with `KINDRED_CHRONICLE_DAILY_TOKENS=0`. `ModelCapsTest` 4 of 4 (on main 1 failure, 1 error); the eval tests 54 of 54.
- [F-34i](evidence/F-34i.md) (2026-12-21): a person's accepted `/faction join` is told to its faction as `faction.joined`, citing the Record's join, the person its sender and not told; a refused join tells nothing; an AI player's join told once. `NativeFactionTellGameTests` (2 new cases) fail on main and pass ×20 on the branch; no gate (reached only from the command; no person players in the corpus).
- [F-32b1](evidence/F-32b1.md) (2026-12-20, the ledger and atlas written through): each AI player's peer ledger and atlas kept as one relation per thing they hold in its own record at each save; a repeat changes nothing; read by nothing in play until F-32b2, so nothing said changes. `WebAtlasTest` 4 and `WebLedgerTest` 3 (an atlas and ledger rebuilt from the web answer every reader as the live ones); `NativeWireGameTests` with the hunter's ledger written through 3 of 3; narrowed set 49 of 49 ×3; build green; 11 game days of a seeded Factions run: 2,230 facts, about 868 kB for three players, 4.2 markers a game hour.
- [E-71f1a](evidence/E-71f1a.md) (2026-12-21, the unseen hiss): a creeper's fuse heard near with none in sight is run from, away from the heard bearing, by the existing run and its safe heading; not a hiss heard with its creeper in sight. `NativeUnseenHissGameTests` ×10: the two staged cases 0 of 10 on main, 10 of 10 on the branch; the lava and gone-creeper guards 10 of 10 on both. Narrowed 124 of 124 ×3; build green. Corpus gate (Actions 50719163122) cleared by the lead: the corpus never exercised the reaction (0 markers, 0 interrupts), its value the fixture's. E-71f1a1 filed: a creeper's blast that did the native body no damage in that fixture.
- [F-22c94](evidence/F-22c94.md) (2026-11-16, obsidian): the obsidian in its lava's hole is not set aside while its site is in use or its cell wet, and a drop of the player's own break is known out of sight (F-22c94a); the staged fixture 1 of 6 on main, 3 of 3 with both; the corpus gate 291 of 458, 5 flagged, all cleared.
- [F-22c99](evidence/F-22c99.md) (2026-11-16, test-only): a bring check out of play as its test ends names what it last found not yet so, not only "Hal still in play"; the staged check 0 of 3 before, 3 of 3 after.
- [F-22c98b](evidence/F-22c98b.md) (2026-11-16, bring): a given-up bring puts its hall's door back, the walks to its cart's item counted on their own; the staged give-up 0 of 3 before, 3 of 3 after; the corpus gate 292 of 459, 3 flagged, all cleared.
- [F-22c98c](evidence/F-22c98c.md) (2026-11-22, bring): after a push stops short against the boat a villager is held in, the pushes after walk into the cart until it moves, step back and let it roll no faster than a fifth a tick, so it takes the boat up; its staged fixture failing 3 of 3 on main, passing 3 of 3 with the fix
- [F-22c100](evidence/F-22c100.md) (2026-11-16, test-only): the stranded staircase in a batch of its own, out of sight of neighbours' logs that drew its goal off the ore on #385's CI; the class ×3 alone 3 of 3; one local full run, the batch alone and passed, about a second added.
- [F-22c101](evidence/F-22c101.md) (2026-11-16, diagnostic, log only): a server stall of 4 s or more logs its length, garbage collections, chunks loaded and generated and world saves; a request dropped on an expired reservation logs its acknowledgement time and then whether it is offered again or lost. No runtime claim. 2026-11-21: the social lane reads a fixture-movable clock and `Talk.waitFor` no longer parks the server thread; the nine social classes ×3 54 of 54 with 0 pause lines; a full native run 919 of 919 with one 4010 ms pause at a Nether crossing.
- [F-22c102](evidence/F-22c102.md) (2026-11-21, ranch): a young one born and out at the gate before the run counts it is counted bred and brought in; its core test failing before, passing after; the core survival tests 147 of 147; `NativeOwnRanchGameTests` ×3 8 of 8 each.
- [F-22c107](evidence/F-22c107.md) (2026-11-21, diagnostic, log only): when a build is given up on as "blocks it cannot place yet", each block left is logged with its cell, the world's block, its rule and its marks; the bunker class passing with it
- [F-22c107](evidence/F-22c107.md) (2026-11-22, a break's look through a cell edge): a line from the eyes through a cell edge takes both cells beside it, so the planner never plans a break the server refuses as out of sight; read from #457's CI line (a hideout's dirt walled in, one block short); its pure tests failing on main, all construction tests passing after; the nine build classes ×3 on each side level, no cost seen.
- [F-22c96a](evidence/F-22c96a.md) (2026-11-21, bring): in the front under its own shut trapdoor, Hal walks straight out at CLOSE rather than plan a walk that is refused; the staged fixture 0 of 3 before, 3 of 3 after; the corpus gate cleared by the marker rule, 0 bring lines in six full runs.
- [F-22c103](evidence/F-22c103.md) (2026-11-21, bring): a given-up bring lets be the held boat or cart it cannot walk to (two walks blocked), says so, and still takes back its rails and puts its hall's door back; the pit fixture 0 of 3 before, 3 of 3 after; the bring class ×3 21 of 21; the corpus gate 295 of 472 over 3 runs, its 7 flags cleared with 0 bring lines in every run.
- [F-22c103a](evidence/F-22c103a.md) (2026-11-21, test-only): the pit fixture's boat set down on the pit's floor rather than dropped, where on #427's CI it broke in the fall; fails first in CI's log only (6 of 6 and 3 of 3 pass locally before), 3 of 3 after.
- [F-22c104](evidence/F-22c104.md) (2026-11-21, combat): caught as it backs off again after a back-off that gained nothing, the player fights rather than back off once more; the staged fixture 0 of 3 before, 3 of 3 after; the second-zombie test 1 of 8 failing before, 8 of 8 after; the corpus gate 305 of 472 over 3 runs against 295, zombie deaths while backing off 33 against 52, its 2 flags cleared.
- [F-22c106](evidence/F-22c106.md) (2026-11-21, paid activity): a walk or wait is not begun on the last 250 ms of a slice booked to its period's end, and is held over instead of refused mid-tick; its fixture failing 3 of 3 before the fix, the class 24 of 24 after, the corpus gate passing
- [F-22c105](evidence/F-22c105.md) (2026-11-21, ranch): leaving, in the gateway with the gate open, the ranch walks on out rather than shut the gate on itself; the pure test fails before, passes after; core survival 148 of 148; the ranch classes ×3 12 of 12; the corpus gate cleared by the marker rule, 0 ranch lines in six full runs.
- [F-22c109](evidence/F-22c109.md) (2026-11-21, test-only diagnostic): the cow ranch's pen check, while short of the pair, a calf and six wheat, logs each new count and every cow's place from the pen's post; the test passing with it
- [F-22c110](evidence/F-22c110.md) (2026-11-22, test-only): the open-water fixture's sea has a rim inside its kept box, so its water no longer falls below the box onto a later test's field (BuildBattle's "Nobody voted"); the staged fixture 0 of 3 before, 3 of 3 after; the open-water class ×3 5 of 5 each.
- [F-22c142](evidence/F-22c142.md) (2026-12-21, ranch): in BREED a birth is a young one inside that was not about as breeding began, so a calf already there stepping in mid-breed is not taken for one born. `RanchTest` (one STAGED pure case: fails main, passes here) 25/25; `NativeOwnRanchGameTests` ×3 14/14. Corpus gate to run.
- [F-22c134a1](evidence/F-22c134a1.md) (2026-12-21, combat): with the bar under 18, no rest "behind the wall" in the open while a mob on foot is still after it within its follow range (not sixteen), so the meal comes first; a full bar's rest as before. `NativeBackOffFlipGameTests.brokenOffAtTwoHealthWithAZombieStillAfterItItHoldsOneChoice` (STAGED): main fails 10 of 10 with 4 switches; the fix passes 30 of 30 at 2 switches, the class's other ten in all; close classes ×3 103 of 103. Corpus gate 50760666787 accepted on equivalence (one blocker, 0 markers).
- [F-22c140](evidence/F-22c140.md) (2026-12-21, CI workflow): the build aggregate reads each job's latest attempt, so a re-run of failed jobs can go green, and a still-failing or missing shard still fails it. `test_support.py` 52 of 52; proof on a throwaway workflow: runs 50769974372 (green after the re-run) and 50769980568 (red, still failing). No gate: no game code.
- [F-22c135](evidence/F-22c135.md) (2026-12-20, perception): wayUp's depth from what it has seen (its own sky, its column's top if seen, its way in, else unknown), never the heightmap over its head; `NativeWayUpDepthGameTests` (STAGED) DEEP and NONE 0 of 5 on main's choice, 5 of 5 after, SHORT 5 of 5 both; the 17 wayUp classes 137 of 137 ×3; the gate passes, its death-bar excess met by the by-step table; the census's other leaks filed as F-22c135a to j.
- [F-22c135a](evidence/F-22c135a.md) (2026-12-20, perception): a night's shelter by its depth as it has seen it (F-22c135's ladder, shared as `depthSeen`), never its column's heightmap top. `NativeNightShelterDepthGameTests` (new, STAGED) HILL 0 of 5 on main `d1978ea9`, 5 of 5 after; DEEP 5 of 5 both; the 17 night, shelter and way-up classes 143 of 143 ×3; the corpus gate on `cbb035cf` passes (9 flagged, 0 confirmed); skeleton, fall and slime over the bar, all 27 excess deaths with 0 of its lines within 10 s or before in their scenes.
- [F-22c135a1](evidence/F-22c135a1.md) (2026-12-20, logging only): the night-shelter line keyed by its depth's source and its answer only (`NightShelterLine.key`), not the place or depth, so it is said once per change of either. `NightShelterLineTest` (new, pure) 3 of 3; no decision changes, no gate.
- [F-22c135b](evidence/F-22c135b.md) (2026-12-20, perception; filed in error, not a leak): `underground`'s heightmap top is one over the highest block, so the rule is the first roof over its head, which it sees. `NativeUndergroundGameTests` (new, STAGED, a guard) THIN, THICK, HIGH and LEAVES 4 of 4 ×5 on main `d1978ea9`; no main code; the change written for it reverted. Known and accepted: a solid head cell (a crawl) gets the heightmap's answer.
- [F-22c135i](evidence/F-22c135i.md) (2026-12-21, perception): an obsidian site only from cells seen now; the lava's support no longer read (it guarded only the drop, `6be176ac`); a pool whose obsidian it saw mined with none gained set aside. `NativeObsidianSiteSeenGameTests` (new, STAGED) FAR and LOST 0 of 3 on main with the hook only, the branch 4 of 4 ×5; the 17 obsidian and cast classes 142 of 142 ×3; the corpus gate on `43c1170c` passes (7 flagged, 0 confirmed); drowned, witch and fall over the actual caps, every death of those kinds with 0 of its lines. After #646's CI (a cancelled mine of hardened obsidian, its site dropped): the site kept while its cell is obsidian in reach or sight (at most 3 keeps); CANCEL (STAGED, `revokeBreakLeaseForTest`, test only) 0 of 10 on main `5de0ed68`, the branch 20 of 20, every case 20 of 20 there; the 18 classes 147 of 147 ×3; the Actions gate on `6195cb5a` (run 50760870755) accepted: its one confirm cleared on the three-part rule, the over-cap deaths with 0 of its lines.
- [F-22c135j1](evidence/F-22c135j1.md) (2026-12-21, perception): a remembered block answered from memory; forgotten only by its own break or place, a sight line to the chosen answer finding it changed, or arrival within 2 of its feet; each said. `NativeMemoryGhostGameTests` (new, STAGED) GHOSTS 0 of 10 on main `33e90117` (both felled logs pruned unseen, no walk to either), the branch 10 of 10; IN SIGHT 10 of 10 both; `SightTest` +4; the core suite 1,131 of 1,131. j0 (measurement only, not merged): 4,649 to 4,796 prunes from afar a run, 68% of run 1's its own breaks.
- [F-22c137](evidence/F-22c137.md) (2026-12-21, movement): a walk from a bed begins across it to the nearest stand (a bed is a low stand, as a slab is). `NativeLowTopWalkGameTests` (STAGED): the bed case main 0 of 3, the branch 10 of 10; the slab guard passes on both; the Bring class main 9 of 10, the branch 10 of 10; corpus gate run 50702476258 passes, the F-22c137 marker 0 times in all 39 logs.
- [F-22c152](evidence/F-22c152.md) (2026-12-22, factions and water): no faction walk but DEFEND from the water while the player remembers dry ground it stood on, by its own state; the rim fixture 0 of 10 on main, 20 of 20 with the fix; STOOD, NEVER and LAND unchanged, 20 of 20; a walk across a channel still gets there; in review.
- (2026-11-14, test-only) `AttentionWorkSchedulerTest.expiredAndStaleGenerationTokenRejected` failed on #309's build (`91a4a09`): `selectNext()` empty at line 132. It read the wall clock against the default two-millisecond soft budget, which a busy runner spent before the first selection, as three of its neighbours once did (recorded further down). Both its schedulers now take the default caps with a 60 ms soft limit, as `deterministicSliceAndDetailedScanBudgetCaps` does; its two refusals can now come only from the tick moving on and the body being replaced. The scheduler is unchanged.
- (2026-11-14, test-only) `NativeStairGameTests.inTheOpenEachStepIsSetOnAFillerBlock` failed on #310's CI (run 43628641803): "No stop between steps: stood still 6 ticks", a climb of 52 ticks with every block spent and verified (10 copies here: 43 ticks, 0 still). The staircase stands on a step until that step's record is ready, and on a loaded runner a record's acknowledgement outlasted a jump. The fixture now counts as standing still only the ticks with no record of the staircase's out (counted back in on the server thread, as the staircase has it), and its step-a-second bound only its own time; both bounds are as they were. A staged twin, `inTheOpenItStandsOnAStepOnlyWhileItsRecordIsReadied` (each record acknowledged 50 ms late), fails 0 of 3 with the old count (stood still 10 ticks; 121 and 123 ticks) and passes 8 of 8 with the new (0 still, 47 to 65 ticks held for its records). The staircase is unchanged. Observation for the month run, alongside M-06k6, not fixed here: the twin's 47 to 65 ticks held for records are a real cost to a stair builder when the writer is slow (about half the climb's 104 to 123 ticks); if the eight-player server's writer latency looks like the twin's, the owner should see it.
- [F-35h2b](evidence/F-35h2b.md) (2026-11-12, factions at night): at nightfall, not dug in, a faction walk other than DEFEND yields to the goal's dig-in, never for nothing; the staged fixture 0 of 3 before, 3 of 3 after, on its own land; the corpus gate passes; done (#275).
- [F-35i2](evidence/F-35i2.md) (2026-11-22, factions): at the surface is the sky's light at its feet; the native fixture 0 of 3 before in its two cases, 3 of 3 after, the control 3 of 3; `openWater` by a unit test of its record (under a roof, in water), failing on the height map's reading, no native fixture; the gate passes, no-regression only; against main on seeds 20261030 and 109, bases off not worse, bases on claims 24 → 10, passed under clause (c), the cost named; done (#443).
- [F-35i2a](evidence/F-35i2a.md) (2026-11-22, factions, not merged): two releases of the wait by its own walk, each fixture-first (the overhang case 0 of 3 on F-35i2, 3 of 3; the dark-tunnel case 0 of 3 on variant 1, 3 of 3); variant 1's gate passed; bases off, both variants worse than F-35i2 on both seeds by the read stated before their runs; bases on, variant 1 23 claims against 24; open.
- [F-31j](evidence/F-31j.md) (2026-11-16, diagnostic): the body's position-keyed maps read and sized; each player's sizes on the daily cost line; at 30 days and 8 players none a memory risk, three keep what is stale; four bounds proposed, not made; the cost class 4 of 4 three runs.
- [M-06g2](evidence/M-06g2.md) (2026-11-16, factions market): `/market history` reads every trade a page at a time, not the first 10,000, and shows the item's last 10; the staged fixture (10,021 sales) 0 of 3 before, 3 of 3 after; with the market screen and trade classes 9 of 9 ×3; done (#402).
- [M-06g3](evidence/M-06g3.md) (2026-12-20, test only): the disconnect-mid-sale test decides the sale settled from the seller's stacks right after `sell` (the ingots taken), not from whether "Sold" had come; `MarketDesk` cannot report a cancel with the items taken (the snapshot is in the same server-thread call as the removal). `NativeMarketGameTests` ×10, 4 of 4 each.
- [M-06g4](evidence/M-06g4.md) (2026-12-20, conservation): a sale whose coins cannot be written after its seller left writes `market.uncertain` (no cancel, nothing returned or made again), replies that it is held for reconciliation, and tells the seller once on its return. `NativeMarketGameTests`' new STAGED case fails 3 of 3 on main `5af36707` with the seam only and passes 5 of 5 ×5 on the branch; the corpus logs hold 0 market lines (no gate).
- [M-06g4a](evidence/M-06g4a.md) (2026-12-22, market): a sale held for reconciliation is told to its seller after a restart, and once; a `market.told` through the ordered writer, the marked records read back at start; never settled or replayed. `NativeMarketGameTests` restart case (STAGED) 0 of 3 on main `f40904fc`, the class ×10 7 of 7 each; an older world's unmarked held sale starts and is told nothing; Market, Auction and Accounting ×3 20 of 20; the corpus gate (run 50953319461) cleared by the lead: its one confirmed scene by the rule (p 0.12, no market line in any branch log), lava's mean 8.0 under the marker rule; done (#745 in train 47, #751, `f2d3b442`).
- [M-06i1](evidence/M-06i.md#the-standing-goal-on-ten-seeds-and-out-of-the-hub-to-wood-2026-11-12-claudem06i1-hub-walk-out-1112) (2026-11-12, factions): out of the hub to wood, a tree it may not cut not walked toward and a home it may not work no explore anchor; the planning fixture 0 of 3 before, 3 of 3 after; the gate passed; the M-06i standing-goal run on ten seeds with it; its seeds-10 re-run mixed (4 → 2 without a wooden tool, 8 → 6 slow, four seeds worse from faction walks before the tool), M-06i1a next.
- [M-06i1a](evidence/M-06i.md#faction-walks-wait-for-the-first-wooden-tool-m-06i1a-2026-11-14-claudem06i1-hub-walk-out-1112) (2026-11-14, factions): faction walks other than DEFEND wait while the goal is at its Wood stage, the walk kept; held only while the goal has a step it can take; the staged fixture 0 of 3 before, 3 of 3 after; Factions 38 of 38 ×3; the gate passed; seeds-10 on `61469ca1`: no wooden tool 4 → 1, slow 8 → 4, faction walks before the tool 652 → 44; CI green on #268, done.
- [M-06i1b](evidence/M-06i1b.md) (2026-11-14, factions): no scout of the chunk it stands in, so no per-tick re-decide; the unit test 12 of 13 before, 13 of 13 after; the staged fixture 0 of 3 before (64 decisions in 300 ticks), 3 of 3 after; Factions 39 of 39 ×3; the gate passed; CI green on #307, done.
- [M-06i2](evidence/M-06i2.md) (2026-11-14, factions): in a faction world, its base's due stage begun on its own claims with its goal running, ahead of faction walks other than DEFEND; the staged fixture 0 of 3 before, 3 of 3 after, its two controls 3 of 3 both sides; Factions 42 of 42 ×3, co-op base and campaign 115 of 115 ×3; the gate passed with no scene flagged; the seed comparison built no cabin (founders without land, no seen site), so a live cabin remains.
- [M-06i2a](evidence/M-06i2a.md) (2026-11-15, factions): a prospective base site inside the spawn exclusion is no first claim and no anchor; the staged fixture 0 of 3 before, 3 of 3 after; the gate passed; on seed 20261030 bases on is no slower than off, but two founders still hold no land either way (the walk out of the spawn exclusion, M-06i2c).
- [M-06i2b1](evidence/M-06i2b1.md) (2026-12-22, factions): a faction base's first stage reckoned from its own land when no footprint of it is in reach of its anchor; the staged fixture 0 of 10 before, 10 of 10 after; its land out of reach and another faction's round it, 0 of 3 before (its anchor kept), 3 of 3 after with no base sited off its own land; the related classes 75 of 75 ×3; the corpus gate cleared by the lead; done (#762 at `d17fef2d`, green on all 8, merged in train 50 (#765, main `a0b247e4`)).
- [M-06i2c1](evidence/M-06i2c1.md) (2026-11-15, factions): no faction walk but DEFEND from deep below, by what it perceived (sky light, the height it last saw the sky from), its faction play going on there; the staged fixture 0 of 3 before, 3 of 3 after; Factions 49 of 49 ×3; the gate passed; against main on seeds 20261030 and 109, refused faction walks 1,521 → 333, claims 12 → 17, sales 56 → 187, one regression (20261030 bases on, claims 4 → 1, the goal's trajectory); CI green on #377, done.
- [M-06i2c2](evidence/M-06i2c2.md) (2026-11-16, factions): a surface leg whose end it sees no ground at ends on the farthest ground it sees along the way; the staged fixture 0 of 3 before, 3 of 3 after; Factions 50 of 50 ×3; the gate passed; against main on seeds 20261030 and 109, refused share 81% → 71%, claims 21 → 26, land held 7 → 8 of 12; 20261030 no better and sales 175 → 148, named; the sales drop within the spread between runs (M-06i2c3); CI green on #400, done.
- [M-06i2c3](evidence/M-06i2c3.md) (2026-11-16, factions diagnostic): the legs M-06i2c2 leaves as they were on 20261030, per distinct leg: leaves 885 / 337, the brink 443 / 321, terrain 428 / 192 (bases on / off); far looks keep counting leaves as blocking; done.
- [M-06i2c4](evidence/M-06i2c4.md) (2026-11-21, factions): a leg whose back search finds nothing looks again from the brink; the staged fixture 0 of 3 before, 3 of 3 after; the gate's one confirmed scene cleared by the rule; against main on seeds 20261030 and 109, mid-air refusals 148 → 89, claims 18 → 20; 20261030's land 2 → 0, sales 127 → 105, deaths 17 → 23 named; one run per arm; done (#412).
- [M-06i2c5](evidence/M-06i2c5.md) (2026-11-21, factions): a leg it sees no ground along breaks the leaves its sight lines met, within reach, by the ordinary break; the staged fixture 0 of 3 before, 3 of 3 after; the gate's two confirmed scenes cleared by the rule; against M-06i2c4 on seeds 20261030 and 109, 20261030's claims 1 → 2 and 0 → 2, 66 leaves broken, none refused; 109's claims 14 → 6, sales 165 → 145 named; one run per arm; done (#422, `2b5fcc2`).
- [M-06i2d](evidence/M-06i2d.md) (2026-11-21, test-only): the cabin test's check reads its land from its faction's recorded claims, not the nine staged chunks; CI's two failures its own tenth chunk east; the twin 0 of 3 on the old check, the class 4 of 4 ×3 on the new, a stray east still caught 3 of 3; no behaviour changed; in review.
- [M-06i2d1](evidence/M-06i2d1.md) (2026-11-21, test-only): the cabin test's "gone east" is east of all the land its faction holds; CI's three twin failures and one on main each one block into the row beside its land's east chunk; the twin set down there 0 of 3 on the old check, 3 of 3 on the new; the negative still caught 3 of 3; the class 20 of 20; done (#424, `77cba86`).
- [M-06i3](evidence/M-06i3.md) (2026-11-16, test-only): the bedrock-box no-way fixture stages the daytime it assumes; night staged 0 of 3; the narrowed six-class order 16 of 16 ×3 with it; Factions 49 of 49 ×3; done (#403).
- [M-06k4a](evidence/M-06k4a.md) (2026-11-21, harness and docs): a stop that stands at "Saving worlds" 120 s is dumped (threads, the world's file times) and at 600 s killed by `run.py`; `StallTest` 4 of 4 with a stub server, the eval tests 45 of 45; a hung stop counted in `run.json` and the summary; the runbook saves before `stop`; no native or runtime test rerun; done (#423, `355bd50`).
- [M-06m](evidence/M-06m.md) (2026-11-22, test hook and message only): the paced open-water test names the moves settled by arrival in its failure, its assertion unchanged; the cause of #427's early choice not reproduced (two diagnostics, 3 runs each); the class 4 of 4 ×3. 2026-11-23 (test-only): #501's CI failure named an arrival 4 ticks before a 279-tick choice, no water set aside in that interval; an interval with an arrival is now let be like one with a completed walk, never with water set aside in it; the class ×3 on main, and on #501's head with and without it (6 of 6 each run); in review.
- [M-06m1](evidence/M-06m1.md) (2026-11-22, factions): a place once set aside as water, refused again from out of sight of it, is followed by its next choice at the decision interval; the fixture 0 of 3 before, 3 of 3 after, its dry control 3 of 3 both; with six related classes 23 of 23 ×3; the corpus gate passed (one confirmed scene cleared by the lead); done (#488, merged as `1e7559b8`).

## The last scaffold down a hollow (F-22c45) — 10 November 2026 (`claude/ci-green-1110-hollow`)

- **[F-22c45](evidence/F-22c45.md):** taking its scaffold down, the last block down a hollow is taken down from the hollow's floor when a
  scaffold of its own blocks takes it back out (product; #121's run 42750254641: "out of reach to take down" until the build stopped).
  - `ConstructionPlannerTest`'s new case, CI's end state staged: fails without the change with CI's message, passes with it; none to
    spare and water in the way stay refused. `neverABreakFromWhereItCouldNotWalkBackToTheBuild` unchanged. 21 of 21.
  - Build, house, life-first, seed-build and base classes, 3 runs: 21, 22 and 22 of 22, the new path firing in none (the one failure
    the life-first cabin's door, another intermittent).
  - `./gradlew build`: green, JUnit 1,113 tests, 0 failures, 7 skipped.

## The autonomous log mine read as it happens (F-22c52) — 10 November 2026 (`claude/ci-green-1110-minelatch`)

- **[F-22c52](evidence/F-22c52.md):** the fixture takes the mine's completion, charged, and its one verified record on the tick
  each shows (fixture only; #139's run 42793316263 and #137's run 42793187025: a routine's craft followed within the second,
  and the latest work and record were the craft's for good).
  - The copy that reads after the next task: 0 of 3 with the old read (throwaway edit, reverted), 9 of 9 in each of 6 runs latched.
  - No product code changed. `./gradlew build`: green, JUnit 1,121 tests, 0 failures, 7 skipped.

## A mob in reach stops the badly hurt goal's work (F-25c4dd) — 10 November 2026 (`claude/survival-1110-cornered`)

- **[F-25c4dd](evidence/F-25c4dd.md):** a mob on foot in reach stops the goal's running work whatever the player's health (product;
  `ReplayGameTests`' `echo-73670` on main `335da88`: the hungry climb dug on by hand with a zombie on the player).
  - The new fixture in `NativePortalCampaignGameTests` (staged, as it says): 0 of 3 without the fix, 3 of 3 with it.
  - Thirteen classes that fight, take cover, shelter and climb, with `ReplayGameTests`, 3 runs: 131 of 131 each.
  - `ReplayGameTests`, 6 runs alone and in the 3 class runs: `echo-73670` lived 27 of 27 with the fix; on main, 11 of 12 in 4 runs (the
    replay's figure), 100 of 102 over every run here. Too few deaths to tell the two apart.
  - `./gradlew build`: green, JUnit 1,109 tests, 0 failures, 7 skipped.

## Cover kept from a mob (F-25c4cy) — 9 November 2026 (`claude/cover-climb-1109`)

- **[F-25c4cy](evidence/F-25c4cy.md):** its own cover from a mob, standing with a living hostile mob within six blocks, is
  held from every dig for up to two minutes (product; `ReplayGameTests`' `echo-73670` on #83's run 42583923691: the
  hungry climb dug the cover out three times in a second, and the zombie killed it).
  - `NativeCoverClimbGameTests` (staged, as it says): on `4361a52` without the fix, 0 of 3; with it, 3 of 3; on main
    with it, 3 of 3.
  - `ReplayGameTests` with the fix, 4 runs alone plus the 3 class runs: `echo-73670` lived 20 of 21, and
    `kindred-43985-707` 18 of 21. Without the fix on `4361a52`, 3 runs: 8 of 9 and 9 of 9. Every death left with the fix
    was a back-off "the way it came" while badly hurt, with no cover taken. That cause is open.
  - Nineteen classes that fight, take cover and climb, 3 runs: 138, 139 and 138 of 139. Both failures were
    `kindred-43985-707`, as above.
## A pocket of lava followed (F-25c4cz) — 9 November 2026 (`claude/lava-pocket-1109`)

- **[F-25c4cz](evidence/F-25c4cz.md):** looking for its cast's lava, the pocket under the rock its bucket was filled from
  is followed a source at a time (product; E-40's iteration 17, `e40a17-7bc5b42`, 707: 2 of a pocket of 208 taken, then
  branch mining on for half an hour; the kept world read offline for diagnosis only).
  - `NativePortalCampaignGameTests.aPocketOfLavaUnderTheRockIsFollowedOnceTheLavaItSawIsTaken` (staged, as it says): on main
    without the fix, 0 of 3 (1, 1 and 3 of 9 sources taken); with it, 3 of 3.
  - The classes that cast and make obsidian (`NativePortalCampaignGameTests`, `NativeCastRefusalGameTests`,
    `NativeObsidianPickupGameTests`, `NativeFrameReturnGameTests`, `NativeHalfCastFrameGameTests`,
    `NativeObstructedPortalGameTests`, `NativeTeamPortalGameTests`, `NativeBucketGameTests`, `NativeRescueRecipesGameTests`):
    107 of 107 in each of three runs.
  - **Build:** `./gradlew build` successful; JUnit 1,081 tests, 0 failures, 7 skipped.

## E-40, rung c's second probe (`e40c2-d640518`) — 10 November 2026 (`claude/e40c2-1110`)

- **The evaluation:** all ten seeds, 288,000 ticks each, earned, on `d640518` (main with #83, #91, #96 and #98),
  `goal=dragon`, the strategist off, worlds kept; run by RUNNER 2 (`claude/e40-evals-runner2-1110`). The container
  restarted twice; five seeds were re-run from the start, and each counted seed is one uninterrupted run.
  - Iron pickaxe 10 of 10 (median 26.7 min); obsidian 10 of 10; a portal lit on 7 of 10 (median 81.0 min); the
    Nether 3 of 10; a fortress seen on 1; blaze rods 0 of 10.
  - Deaths 0.62 a game hour [0.25 to 1.75], 34, none in the Nether. Stuck spells 15.5 [3 to 35].
  - The causes, by seed, are in [E-40](evidence/E-40.md#rung-cs-second-probe-e40c2-d640518-the-dragon-goal-ten-seeds):
    the walk to a deep or far lit portal fails on four seeds; the trip's food holds the teammates; in the Nether one
    player alone finds no fortress, or one it cannot reach.
  - [Summary](evidence/eval/e40c2-d640518/summary.md), [notes](evidence/eval/e40c2-d640518/notes.md).

## E-40, iteration 17 (`e40a17-7bc5b42`, batch 25) — 9 November 2026 (`claude/e40-iter17-1109`)

- **The evaluation:** all ten seeds, 144,000 ticks each, earned, on `7bc5b42`. `python3 tools/eval/run.py --ref
  7bc5b42 --name e40a17-7bc5b42 --seed-file tools/eval/seeds-10.txt --scenario "goal=nether; ticks=144000" --parallel 3
  --keep-world`; 707, stopped short by the launcher's time limit, again alone with `--seeds 707 --parallel 1`;
  `score.py`; `compare.py` against `e40a16-922f4fd` and `f25c4ax-84b331c`.
  - Iron pickaxe 10 of 10 within the first hour; obsidian 8 of 10 (8); a portal lit on 7 of 10 (6), median 60.05
    minutes (95.15); stuck time under a tenth on 3 of 10 (3).
  - Deaths 1.0 a game hour [0 to 3.0] (22, against 23); 4 while backing off from a zombie (10). Stuck spells 4 [3 to
    21] (64, against 65); stuck minutes 12 [9 to 63] (21 [3 to 42]).
  - Every range overlaps both: no difference worth noting.
  - No player stopped for reconciliation (2 in iteration 16).
  - [Summary](evidence/eval/e40a17-7bc5b42/summary.md), [deaths](evidence/eval/e40a17-7bc5b42/deaths.md),
    [against iteration 16](evidence/eval/compare-e40a17.md), [against the start](evidence/eval/compare-e40a17-base.md),
    [E-40](evidence/E-40.md).

## The lake-bed fixture's intermittent (F-25c4cu) — 9 November 2026 (`claude/lakebed-memory-1109`)

- **[F-25c4cu](evidence/F-25c4cu.md):** `NativeLakeBedClimbGameTests`' fixture in copies of eight (a scratch class, not
  committed).
  - On `feb4f82`, without the fix: 14 of 16 out from under the lake (median 6,674 ticks, at most 7,628), and 2 still under it
    at the end.
  - With the fix: 24 of 24 out (median 6,861 ticks, at most 6,875).
  - Scratch logging, never committed, counted "back the way it came" chosen with the under-water order run out: 544 times in
    eight copies without the fix, none in 24 with it.
- **The climb's classes**, batch 23's 26 (`NativeLakeBedClimbGameTests`, `NativePortalCampaignGameTests`,
  `NativeUnderLakeKeptGameTests`, `NativeFloodedShaftGameTests`, `NativeWaterExitGameTests` and the rest): 156 of 156 in each of
  three runs.
- **The benches** ran beside E-40's iteration 16, at the lowest priority.
- **Build:** `./gradlew build` passed: JUnit 1,074 tests, 0 failures, 7 skipped.

## Two cast-route intermittents (F-25c4cs, F-25c4ct) — 9 November 2026 (`claude/cast-refusal-1109`)

- **[F-25c4ct](evidence/F-25c4ct.md), a frame's mould refused with nothing placed:** `NativeCastRefusalGameTests`, the thick-rock
  cast scene, the inventory changed while the first mould's placement was being recorded (staged, as it says).
  - On `feb4f82`, without the fix: fails 3 of 3, the refused mould passed over for some 2,400 ticks while the cast stepped
    closer 244 to 246 times.
  - With the fix: passes 3 of 3, the mould placed 4 to 5 ticks after its refusal, with no step closer.
- **[F-25c4cs](evidence/F-25c4cs.md), the obsidian site kept until its water is taken back:** `NativeObsidianPickupGameTests`,
  the poured-water obsidian scene, the step to take the water back asked for once and not run (staged, as it says).
  - On `feb4f82`, without the fix: fails 3 of 3, the site given up with its water still standing.
  - With the fix: passes 3 of 3.
  - Two forms of the fixture not kept are in the evidence: one cancelled the mining, the other told the two apart 1 of 3.
- **The classes that cast and make obsidian**, with both fixes (`NativePortalCampaignGameTests`, `NativeCastRefusalGameTests`,
  `NativeObsidianPickupGameTests`, `NativeFrameReturnGameTests`, `NativeHalfCastFrameGameTests`,
  `NativeObstructedPortalGameTests`, `NativeTeamPortalGameTests`, `NativeBucketGameTests`, `NativeRescueRecipesGameTests`):
  106 of 106 in each of three runs.
- **The benches** ran beside E-40's iteration 16, at the lowest priority.
- **Build:** `bash ./gradlew build` successful; JUnit 1,067 tests, 0 failures, 6 skipped.
## E-40, iteration 16 (`e40a16-922f4fd`, batches 22 to 24) — 9 November 2026 (`claude/e40-iter16-1109`)

- **The evaluation:** all ten seeds, 144,000 ticks each, earned, on `922f4fd`. `python3 tools/eval/run.py --ref 922f4fd
  --name e40a16-922f4fd --seed-file tools/eval/seeds-10.txt --scenario "goal=nether; ticks=144000" --parallel 3
  --keep-world`; `score.py`; `compare.py` against `e40a15-dbf4e5c` and `f25c4ax-84b331c`.
  - Iron pickaxe 10 of 10 within the first hour; obsidian 8 of 10 (iteration 15: 10); a portal lit on 6 of 10 (7);
    stuck time under a tenth on 3 of 10 (2).
  - Deaths 0.0 a game hour [0 to 3.5] (23, against 21). Stuck spells 7 [1 to 14] (65, against 114); stuck minutes 21
    [3 to 42] (25.5 [6 to 111]).
  - Every range overlaps both: no difference worth noting.
  - Two players stopped for reconciliation by a cast's outcome (31102026, 404); no pillar held for it.
  - The lead's GameTest benches ran beside it at the lowest priority.
  - [Summary](evidence/eval/e40a16-922f4fd/summary.md), [deaths](evidence/eval/e40a16-922f4fd/deaths.md),
    [against iteration 15](evidence/eval/compare-e40a16.md), [against the start](evidence/eval/compare-e40a16-base.md),
    [E-40](evidence/E-40.md).

## E-40, iteration 15 (`e40a15-dbf4e5c`, batches 17 to 20) — 8 November 2026 (`claude/e40-iter15-1108`)

- **The evaluation:** all ten seeds, 144,000 ticks each, earned, on `dbf4e5c`. `python3 tools/eval/run.py --ref dbf4e5c
  --name e40a15-dbf4e5c --seed-file tools/eval/seeds-10.txt --scenario "goal=nether; ticks=144000" --parallel 2
  --keep-world`; `score.py`; `compare.py` against `e40a14-80b7150` and `f25c4ax-84b331c`.
  - Iron pickaxe 10 of 10 within the first hour; obsidian 10 of 10 (iteration 14: 8); a portal lit on 7 of 10 (7);
    stuck time under a tenth on 2 of 10 (3).
  - Deaths 1.0 a game hour [0 to 3] (21, against 28). Stuck spells 8.5 [2 to 37] (114, against 55); stuck minutes 25.5
    [6 to 111] (13.5 [0 to 57]).
  - Every range overlaps both: no difference worth noting.
  - [Summary](evidence/eval/e40a15-dbf4e5c/summary.md), [deaths](evidence/eval/e40a15-dbf4e5c/deaths.md),
    [against iteration 14](evidence/eval/compare-e40a15.md), [against the start](evidence/eval/compare-e40a15-base.md),
    [E-40](evidence/E-40.md).

## F-29b, F-29c and F-29d (`cd56501`) — 8 November 2026 (`claude/improvising-1108`)

- **Built:**
  - F-29b: a rescue asked after a minute with no progress, from a report of what the player sees.
  - F-29c: up to three rounds, the `look` probe, and the local executors.
  - F-29d: recipes.
- **JUnit:** `./gradlew build`, 982 tests, 0 failed, 6 skipped.
- **Each rescue class alone, three runs:**
  - `NativeRescueGameTests` 9 of 9 each time;
  - `NativeRescueRoundsGameTests` 9 of 9 each time (new);
  - `NativeRescueRecipesGameTests` 2 of 2 each time (new);
  - `ReplayGameTests` 7 of 7 (one run).
- **The full native suite on `cd56501`, nothing else on the cores:** 601 of 602 in 49.1 minutes.
  - The one failure: `NativeRanchGameTests.anAiPlayerPensAPairOfCowsWithItsOwnWoodAndBreedsThem`, the ranch's pen. It is
    on the open list: the suite before F-25c4y, further down this page, failed it too, with the ranch's pen and the
    pasture's doorway pair called "both known". Run alone right after, the class passed 2 of 2.
- **Evaluations:** none yet. The rescue-off arms (20 seeds at two hours, 10 at four) run in this container. The rescue-on
  arms run in the lead's, which has the model key ([F-29e](evidence/F-29e.md)).

## E-40, iteration 14 (`e40a14-80b7150`, batch 16) — 8 November 2026 (`claude/e40-ladder-18-1108`)

- **The evaluation:** all ten seeds, 144,000 ticks each, earned, on `80b7150` (batch 16 with F-25c4ch and F-25c4ci, before
  batches 17 and 18). Restarts of the machine stopped it twice; the seeds not finished were run again from their start
  into the same folder.
  - The iron pickaxe on 10 of 10, all within the first hour (median 18.95 min, the last at 47.3).
  - A portal lit on 7 of 10 (iteration 13: 4); obsidian on 8 of 10; stuck time under a tenth on 3 of 10 (iteration 13: 2).
  - Deaths 1.25 a game hour [0 to 3.5] (28, against 26). Stuck spells 4.5 [0 to 19] (55, against 111).
  - Against iteration 13 and the starting build every range overlaps: no difference worth noting.
  - [Summary](evidence/eval/e40a14-80b7150/summary.md), [deaths](evidence/eval/e40a14-80b7150/deaths.md),
    [against iteration 13](evidence/eval/compare-e40a14.md), [against the start](evidence/eval/compare-e40a14-base.md),
    [E-40](evidence/E-40.md).

## PR #37's builds (batch 17, `b43b7de`) — 8 November 2026

Each pull-request build failed native fixtures, a different set in each run; main's build on `15e3ee9` was green. Both
jobs were re-run once.
- Run 42455286799, twice: `NativePortalCampaignGameTests.withNoPickaxeUnderSandstoneAndSandItDigsTheSandDownAheadOfEachStepAndClimbsOut`,
  "Not out". Its climb waited "let what falls settle" at 1, 4, -3 from its start to the test's end, 133 waits on the
  re-run. Root cause: the fixture never marked its ground as simulated. The test server sets no simulation distance,
  so entities move only in the player's own chunk and the test structure's (see `FixtureGround.simulated`). In CI the
  pocket was three blocks south of a chunk's edge. Climbing out, the landing crossed into the chunk north, and the sand
  dug down there never fell. Alone it passed 3 of 3, wherever the test stood. Placed three blocks south of a chunk's
  edge as CI placed it, it failed 2 of 3, "Not out: at 1, 4, -3 ... let what falls settle". With its ground simulated,
  as most fixtures do, it passed 3 of 3. The fixture now does so; the climb's code is unchanged.
- Run 42455310230: first `NativeBunkerGameTests.itDigsOutlinesAndFurnishesItsHideoutUnderTheGround` ("0/345 placed -
  In the way of the build"), then on the re-run `NativeLifeFirstGameTests.hungryWithTooLittleToLastItHuntsFirstThenBuildsItsBase`
  and `itsFirstNightFallingAsItsCabinGoesUpItSleepsThereThenGoesBackTheNextNight` ("Its body": the fixture's time ran
  out). In the first of those, the cabin was built, 222 of 222 at 08:19:39. Its exact check did not pass, and the
  player went on to a keep until the fixture's end. These are construction fixtures this batch's change does not touch.
  Their cause is not yet found; they are run on the next head.
- On `e411089` (the fixture fixed): both jobs failed again, on fixtures this batch's change does not run.
  - The push run: `NativeLifeFirstGameTests.hungryWithTooLittleToLastItHuntsFirstThenBuildsItsBase`. The cabin was
    built, 222 of 222, and one block of its scaffold, four over the player, was left "out of reach to take down" when
    night took it to its bed.
  - The pull-request run: `NativeBringGameTests.aLibrarianThatStrollsIsHeldInABoatWhileTheLineIsLaid` ("The
    librarian kept wandering off the line") and `NativePortalCampaignGameTests.goalClimbsOutOfAPitBelowItsWayBackWithNoPickaxe`
    ("Out of the pit ... Explore west for logs").
  - The pushes of branches carrying the same batch 17 code (`claude/e40-ladder-19-1108`, `claude/e40-ladder-20-1108`)
    passed all 587 native fixtures. The bunker and life-first classes passed 8 of 8 alone on `e411089`.
  - Each failed job was re-run once, and both passed; PR #37 was merged as `f3b717a`. The scaffolding left out of reach
    is not yet reproduced alone.

## E-40, batch 25: a cast whose water is not taken back (F-25c4cx) — 9 November 2026 (`claude/cast-outcome-1109`)

- **The fixture** (F-25c4cx, [evidence](evidence/F-25c4cx.md)): `NativeCastWaterLostGameTests.aCastWhoseWaterIsLostUnderGravelCountsAndTheFrameGoesOn`,
  staged as it says (the thick-rock cast scene with a water source in the floor of its open end; the first cast's poured
  water set to gravel the tick its obsidian forms).
  - On `e7e0b57`, without the fix: fails 3 of 3, the player blocked with "Cast outcome requires reconciliation: Obsidian
    cast", as on 31102026.
  - With the fix: passes 3 of 3, the cast completed, a bucket filled at the room's water and the next frame cell cast.
- **The cast route's classes** (`NativeCastWaterLostGameTests`, `NativePortalCampaignGameTests`, `NativeBucketGameTests`,
  `NativeFrameReturnGameTests`, `NativeHalfCastFrameGameTests`, `NativeObstructedPortalGameTests`,
  `NativeRescueRecipesGameTests`, `NativeTeamPortalGameTests`): 105 of 105 in each of three runs.
## E-40, batch 25: a sword in the backpack taken to hand (F-25c4cv) — 9 November 2026 (`claude/backoff-1109`)

- **The fixture** (F-25c4cv, [evidence](evidence/F-25c4cv.md)): `NativeWeaponToHandGameTests.aSwordInItsBackpackIsTakenToHandAndFoughtWith`,
  staged as it says (a walled and roofed room, 707 Kindred's hotbar as its death's replay held it, the stone sword in
  slot 15, and a zombie set on the player).
  - On `e7e0b57`, without the fix: fails 3 of 3, "The sword never reached its hotbar", the zombie struck five times with
    the stone pickaxe each time.
  - With the fix: passes 3 of 3, the sword taken to hand ("Take its weapon to hand") before "Fight zombie".
- **The death it came from**: `ReplayGameTests` with 707 Kindred's replay (`kindred-43985-707`). On `e7e0b57` it died
  again 2 of 3, fighting with the stone pickaxe; with the fix it lived 3 of 3 here, the sword taken to hand first. Not kept:
  on #96's CI (run 42583930289, attempt 2) it died again 2 of 3 with the sword in hand, and locally 3 of 21, badly hurt
  among several zombies and backing off "the way it came". F-27 keeps a replay only with the fix that makes it pass 3 of 3,
  so it waits for the back-off fix.
- **The classes that fight, swap and cast** (`NativeWeaponToHandGameTests`, `ReplayGameTests`, `NativePortalCampaignGameTests`,
  `NativeCombatGameTests`, `NativeTacticalGameTests`, `NativeEncounterGameTests`, `NativeFallGameTests`,
  `NativeInitiativeGameTests`, `NativeSpireGameTests`): 126 of 126 in each of three runs.
- **The kept replay `echo-73670`** died again once in the first replay run with the fix (1 of 3), knocked off a ledge by a
  zombie villager. The new step never ran there: its sword was on its hotbar from the start. In the three class runs it
  lived 9 of 9, so 11 of 12 with the fix; on `e7e0b57` it lived 3 of 3. Its course varies; the fix does not reach it.
## E-40, batch 25: the cast route takes its table along (F-25c4cw) — 9 November 2026 (`claude/cast-table-1109`)

- **The fixture** (F-25c4cw, [evidence](evidence/F-25c4cw.md)): `NativeCastTableGameTests.onTheCastRouteItsTableIsTakenAlongWhenItGoesOnForLava`,
  staged as it says (a chamber deep in stone with no lava, the cast route's kit with its pickaxe gone and a table, cobblestone
  and sticks to make another).
  - On `e7e0b57`, without the fix: fails 3 of 3, "Gone on for lava with its table left behind", branch-mining for lava.
  - With the fix: passes 3 of 3.
- **The cast route's classes and the trip's wood** (`NativeCastTableGameTests`, `NativeTripWoodGameTests`,
  `NativePortalCampaignGameTests`, `NativeBucketGameTests`, `NativeFrameReturnGameTests`, `NativeHalfCastFrameGameTests`,
  `NativeObstructedPortalGameTests`, `NativeRescueRecipesGameTests`, `NativeTeamPortalGameTests`): 106 of 106 in each of three runs.
- **The benches** ran with the batch's other benches on the cores, at most three at a time.
- **Build:** `./gradlew build` passed: JUnit 1,074 tests, 0 failures, 7 skipped.

## E-40, batch 24: the trip's wood from the next trees (F-25c4cr) — 8 November 2026 (`claude/e40-ladder-24-1108`)

- **The planner test** (F-25c4cr, [evidence](evidence/F-25c4cr.md)): `PortalRunPlannerTest.theTripsWoodIsTakenAmongTheTreesBeforeTheFirstStone`
  now asks for the trip's wood from a tree forty blocks off and none from beyond 64. On `c1c401e`, without the fix, it
  fails; with it, the class's 44 tests pass.
- **The fixture**: `NativeTripWoodGameTests.itsOwnTreeCutTheNextFortyBlocksOffItTakesTheTripsWoodBeforeItsFirstStone`, staged
  as it says (a flat stone plot, four trunks forty blocks off told to the campaign as seen, a wooden pickaxe and three
  planks).
  - On `ec0695f`, without the fix: fails 3 of 3, its first cobblestone mined where it stood with 3 planks.
  - With it (`3f80bac`): passes 3 of 3, with 55 planks' worth in hand at its first cobblestone after 1,314 to 1,474 ticks.
  - The fixture's first form, with the trees not told, is in the evidence.
- **The benches** ran beside the Factions evaluation (`factions2-495b879`), at the lowest priority.
- **The classes that pack, climb, tunnel, dig out and jump down** (`NativeTripWoodGameTests`, `NativePortalCampaignGameTests` with
  its sibling trip-wood fixture, and the rest of batch 22's 25 classes): with the fix, 156 of 156.
- **Build:** `bash ./gradlew build` successful; JUnit 1,033 tests, 0 failures, 6 skipped.

## E-40, batch 23: out from under a lake's bed (F-25c4cq) — 8 November 2026 (`claude/e40-ladder-23-1108`)

- **The fixture** (F-25c4cq, [evidence](evidence/F-25c4cq.md)): `NativeLakeBedClimbGameTests.underALakesBedWithNoPickaxeItGetsOutFromUnderTheLake`,
  on ground cut from 707's kept world in iteration 15 (under a frozen lake's bed, no pickaxe), staged as it says.
  - On `84fde42`, without the fix: fails 3 of 3. Each run steps aside and back some 400 times, then loses its body
    digging toward elsewhere by hand.
  - With it (`305c9fd`): passes 3 of 3, out under the sky after 6,653 to 7,326 ticks.
  - The fixture's limit and criterion were settled over three forms, as its evidence says. Over all of them the fix
    passed 11 of 13 runs.
- **The classes that climb, tunnel, dig out and jump down** (`NativeLakeBedClimbGameTests` and batch 22's 25 classes): with
  the fix, 154 of 156. The two failures were in `NativePortalCampaignGameTests`, in fixtures whose players never came
  to the changed code: in one, the obsidian's drop was not picked up before the player moved on; in the other, the player
  never climbed. Both fixtures have failed before on other branches. That class alone, with the fix: 95 of 95.
- **Build:** `bash ./gradlew build` successful; JUnit 999 tests, 0 failures, 6 skipped (no JUnit in this batch).

## E-40, batch 22: off a ledge in a cavern's wall (F-25c4cp) — 8 November 2026 (`claude/e40-ladder-22-1108`)

- **The fixture** (F-25c4cp, [evidence](evidence/F-25c4cp.md)): `NativeCavernLedgeGameTests.onACavernsLedgeWithAnAquiferBehindItItGetsOffTheLedge`,
  on ground cut from 505's kept world in iteration 15 (a ledge high in a cavern's wall, an aquifer behind it), staged as
  it says. On `6edf706`, without the fix: fails 3 of 3, "Still on the ledge after 3,000 ticks", waiting at Echo's spot
  "for a feasible step" as in the run. With it: passes 3 of 3, jumping down from the ledge after three spells and landing 16 below, off it after 1,450 to 1,468 ticks. Two forms of a way back along its trail were
  tried first and are not kept: from the ledge no route goes anywhere.
- **The classes that climb, tunnel, dig out and jump down** (`NativeCavernLedgeGameTests`, `NativeCobwebHeadRoomGameTests`,
  `NativePortalCampaignGameTests`, `NativeTripDownGameTests`, `NativeBranchMineGameTests`, `NativeStairGameTests`,
  `NativeStrandedReturnGameTests`, `NativeUnderLakeKeptGameTests`, `NativeFloodedShaftGameTests`, `NativeWaterExitGameTests`,
  `NativeNightShelterGameTests`, `NativeFrameReturnGameTests`, `NativePortalLightGameTests`, `NativeBucketGameTests`,
  `NativeFallingColumnGameTests`, `NativeGravelTunnelGameTests`, `ReplayGameTests`, `NativeAtlasGameTests`,
  `NativeSurvivalGameTests`, `NativeMovementGameTests`, `NativeWaterEdgeGameTests`, `NativeSpireGameTests`,
  `NativeObstructedPortalGameTests`, `NativeHalfCastFrameGameTests`, `NativeFallGameTests`): with the fix, 155 of 155.
- **Build:** `bash ./gradlew build` successful; JUnit 999 tests, 0 failures, 6 skipped (no JUnit in this batch).

## E-40, batch 21: a finished frame's opening cleared before it is lit (F-25c4co) — 8 November 2026 (`claude/e40-ladder-21-1108`)

- **The fixture** (F-25c4co, [evidence](evidence/F-25c4co.md)): `NativeObstructedPortalGameTests.gravelInAFinishedFramesOpeningIsClearedAndThePortalLit`,
  staged as it says (the frame finished, two gravel in the opening's bottom row). Run alone, 3 times on each commit, in
  the CI-green session's container (this one's cores held the F-29e comparison); entrypoints narrowed and restored.
  - `40d9e55` (fixture, no fix): fails 3 of 3, "No portal lit after 1,200 ticks", as Kindred on 31102026 in iteration 15.
  - `7e9e03c` (the fix): passes 3 of 3, lit after 26 ticks each.
- **Build and the rest of the native suite:** not run locally (the cores held the F-29e comparison); the pull request's
  CI build and full native suite are the record.

## E-40, batch 20: a frame half cast is kept (F-25c4cn) — 8 November 2026 (`claude/e40-ladder-20-1108`)

- **The fixture** (F-25c4cn, [evidence](evidence/F-25c4cn.md)): `NativeHalfCastFrameGameTests.aFrameHalfCastIsNotGivenUpForACornerOutOfSightFromItsStand`,
  staged as it says (six of the frame's ten cast, stone in a top corner, the stand under rock at a tunnel's end). On
  `06e32e6`, without the fix: fails 3 of 3, each giving the frame up ("cannot open" the corner's stone), as Echo did on
  31102026 in iteration 14. With it: passes 3 of 3, "Cast: over to" the corner, cleared, the side cell cast after 40 to
  41 ticks. A first staging without the iron and flint for its flint and steel did not reproduce (the goal mined an iron
  first) and is not kept.
- **The classes that cast, light and build frames** (`NativeHalfCastFrameGameTests`, `NativePortalCampaignGameTests`,
  `NativeFrameReturnGameTests`, `NativePortalLightGameTests`, `NativeBucketGameTests`, `NativeCornersInHandGameTests`,
  `NativeTeamPortalGameTests`, `NativeCobwebHeadRoomGameTests`, `NativeTripDownGameTests`, `ReplayGameTests`): with the
  fix, 119 of 119.
- **Build:** `bash ./gradlew build` successful; JUnit 960 tests, 0 failures, 6 skipped (unchanged: no JUnit in this batch).

## E-40, batch 19: a cobweb in the climb's way (F-25c4cm) — 8 November 2026 (`claude/e40-ladder-19-1108`)

- **The fixtures** (F-25c4cm, [evidence](evidence/F-25c4cm.md)): `NativeCobwebHeadRoomGameTests.aCobwebOverItsHeadIsClearedAndItClimbs`
  and `withNoSwordItClearsTheCobwebByHandAndClimbs`, on ground cut from 8675309's kept world in iteration 14 (a
  mineshaft's corridor, a cobweb over the player's head), staged as they say. On `433589d`, without the fix: each fails 3
  of 3, "Not up out of the corridor after 1,200 ticks", with 530 to 532 walks "to the wall" refused a run, as Sol's 1,141
  in the run. With the fix: each passes 3 of 3, two up after 123 to 125 ticks with the sword and 517 by hand, no walk
  refused. A first staging with three raw iron did not reproduce (3 of 3 passed without the fix: it mined the iron in
  sight and climbed from another cell) and is not kept.
- **The classes that climb, tunnel and dig out** (`NativeCobwebHeadRoomGameTests`, `NativePortalCampaignGameTests`,
  `NativeTripDownGameTests`, `NativeBranchMineGameTests`, `NativeStairGameTests`, `NativeStrandedReturnGameTests`,
  `NativeUnderLakeKeptGameTests`, `NativeFloodedShaftGameTests`, `NativeWaterExitGameTests`, `NativeNightShelterGameTests`,
  `NativeFrameReturnGameTests`, `NativePortalLightGameTests`, `NativeBucketGameTests`, `NativeFallingColumnGameTests`,
  `NativeGravelTunnelGameTests`, `ReplayGameTests`, `NativeAtlasGameTests`, `NativeSurvivalGameTests`,
  `NativeMovementGameTests`, `NativeWaterEdgeGameTests`): with the fix, 147 of 147.
- **Build:** `bash ./gradlew build` successful; JUnit 960 tests, 0 failures, 6 skipped (unchanged: no JUnit in this batch).

## E-40, batch 18: out from under a falling column, and the walk to a drop under one (F-25c4ck, F-25c4cl) — 8 November 2026 (`claude/e40-ladder-18-1108`)

- **The fixture** (F-25c4ck, [evidence](evidence/F-25c4ck.md)): `NativeFallingColumnGameTests.buriedUnderAColumnOfGravelItStepsOutFromUnderIt`,
  staged as it says (a hurt player in a tunnel, gravel in its cells and seven blocks over its head). On `14cdf8a`,
  without the fix: fails 3 of 3, "It died under the column". With it: passes 3 of 3, out from under it to the cell
  beside, its health untouched. The fixture's first form looked at whichever body the player had, and passed on the
  body it respawned in; it now holds the body it buried.
- **The walk to a drop** (F-25c4cl, [evidence](evidence/F-25c4cl.md)): with F-25c4ck, the same classes passed 117 of 118;
  `NativeGravelTunnelGameTests.tunnellingUnderGravelItWaitsForWhatFallsBeforeItStepsIn` failed, "Buried in its tunnel",
  as in batch 16's classes: the gravel it broke dropped flint, and the walk to it went into the cell it had just cleared
  while the gravel over it came down. `NativeGravelTunnelGameTests.tunnellingUnderGravelThatDropsFlintItWaitsForWhatFallsOnTheWayToTheDrop`
  stages the drops (a stone shovel of Fortune III among its tools): without the fix it fails 3 of 3, "Buried in its
  tunnel"; with it, passes 3 of 3. Three scenes staged first, a flint and gravel let fall over or beside it, did not
  reproduce it (9 of 9 passed without the fix) and are not kept.
- **The classes that dig out of walls, tunnel and climb** (`NativeFallingColumnGameTests`, `NativeGravelTunnelGameTests`,
  `NativePortalCampaignGameTests`, `NativeTripDownGameTests`, `NativeBranchMineGameTests`, `NativeBucketGameTests`,
  `NativeFrameReturnGameTests`, `NativePortalLightGameTests`, `ReplayGameTests`): with F-25c4ck alone, 117 of 118 (above);
  with both, 119 of 119. With the walk's own column then left out of the way it checks (what comes down there is the
  wall it digs out of): the flint variant 3 of 3 again, with `NativeGravelTunnelGameTests`, `NativeFallingColumnGameTests`
  and `NativePortalCampaignGameTests`, 101 of 101.
- **Build:** `bash ./gradlew build` successful; JUnit 960 tests, 0 failures, 6 skipped (unchanged: no JUnit in this batch).
## E-40, batch 17: the trip's sticks sized to its digging (F-25c4cj) — 8 November 2026 (`claude/e40-ladder-17-1108`)

- **The planner** (F-25c4cj, [evidence](evidence/F-25c4cj.md)): `PortalRunPlannerTest.theTripsSticksCoverTheStonePickaxesItsDiggingWearsOut`
  fails before the change (18 sticks for 18 stone pickaxes' 36) and passes after; with the torches' share and threshold
  it also states the stick for torches each 310 blocks and that torches are made from sticks over the pickaxes' and four
  spare pairs. Five planner tests whose scenarios were stocked to the old reserve now stock to the reserve as the plan
  works it out. `PortalRunPlannerTest` 44 of 44; `companion-core` 787 of 787.
- **Torches** (F-25c4cj): with the larger reserve as the torches' threshold, the native classes below passed 121 of 122:
  `NativePortalCampaignGameTests.goalExploresACaveAndMinesIronItCouldNotSeeAtFirst` failed, "It lit the dark passage
  with its own torch", its player staged with the old reserve's sticks and one for a torch. Torches are now made from
  sticks over the pickaxes still to make and four spare pairs (`sticksKeptFromTorches`), and the reserve packs a stick for
  them each 310 blocks of digging.
- **The native classes that pack for the trip** (`NativePortalCampaignGameTests`, `NativeTripDownGameTests`,
  `NativeBranchMineGameTests`, `NativeTeamPortalGameTests`, `NativeToldTreesGameTests`, `NativeTreeSightGameTests`,
  `NativeCraftGameTests`, `NativeCornersInHandGameTests`): 122 of 122 with the torches' threshold and share (121 of 122 before them, above).
- **Build:** `bash ./gradlew build` successful; JUnit 960 tests, 0 failures, 6 skipped (companion-core 787, companion-model 49 with
  the 6 skipped, companion-persistence 50, companion-scheduler 62, companion-sim 3, companion-testkit 9).

## PR #36's pull-request build: the loaded cart met where it rolled back (F-22c25) — 8 November 2026 (`claude/e40-ladder-16-1107`)

PR #36's pull-request build on `abc4fbf` (run 42444424547) failed one native fixture, 585 of 586:
`NativeBringGameTests.aLibrarianOffTheLineIsBroughtHomeFromWhereItStands`, "[ROLL]". Its push build passed, and so did
main's on the same bring code. Alone, five runs passed.
- **From the job's log:** the loaded cart lost its way short of the climb into the hall and rolled back past the line's
  start, where the player waited for it. The player's push on it was refused, and it ran off the line's open end.
- **The slowed cart fixture** (F-22c25, [evidence](evidence/F-22c25.md)), staged: that scene with the loaded cart
  slowed once on its way north, as it ran out of way in CI.
  - On `abc4fbf`: fails 3 of 3, pushed eight times from the line's start, rolling back each time.
  - With the fix: passes 3 of 3, brought home. A first form, following up the climb too, passed 2 of 3.
  - With it, `NativeBringGameTests`, `NativeTradingHallGameTests`, `NativeCartGameTests` and `NativeRerollGameTests`:
    16 of 16.
  - **Build:** `bash ./gradlew build` successful; JUnit 959 tests, 0 failures, 6 skipped (unchanged).

## E-40, iteration 13 (`e40a13-fe2ba3b`, batch 16 up to F-25c4cg) — 8 November 2026 (`claude/e40-ladder-16-1107`)

- **The evaluation:** all ten seeds, 144,000 ticks each, earned, on `fe2ba3b` (batch 16 with iteration 12 filed, before
  F-25c4ch and F-25c4ci). A restart of the machine stopped it after six seeds; the other four were run again from their
  start into the same folder.
  - The iron pickaxe on 10 of 10, all within the first hour (median 21.3 min, the last at 35.7).
  - A portal lit on 4 of 10 (iteration 12: 6); obsidian on 7 of 10; stuck time under a tenth on 2 of 10 (iteration 12:
    4).
  - Deaths 1.0 a game hour [0 to 3.5] (26, against 29). Stuck spells 10.5 [2 to 27] (111, against 92).
  - Against iteration 12 and the starting build every range overlaps: no difference worth noting.
  - [Summary](evidence/eval/e40a13-fe2ba3b/summary.md), [deaths](evidence/eval/e40a13-fe2ba3b/deaths.md),
    [against iteration 12](evidence/eval/compare-e40a13.md), [against the start](evidence/eval/compare-e40a13-base.md),
    [E-40](evidence/E-40.md).

## E-40, iteration 11 (`e40a11-744c636`, batch 14) — 7 November 2026 (`claude/e40-ladder-13-1106`)

- **The evaluation:** all ten seeds, 144,000 ticks each, earned, on batch 14's head before the CI fixes (`744c636`).
  A portal lit on 7 of 10 (iteration 10: 5); obsidian on 8 of 10; the iron pickaxe on 10 of 10, all within the first
  hour; stuck time under a tenth on 2 of 10; deaths 0.5 a game hour [0 to 2]; stuck spells 10.5 [2 to 31]. Against
  iteration 10 and the starting build every range overlaps: no difference worth noting.
  [Summary](evidence/eval/e40a11-744c636/summary.md), [deaths](evidence/eval/e40a11-744c636/deaths.md),
  [against iteration 10](evidence/eval/compare-e40a11.md), [against the start](evidence/eval/compare-e40a11-base.md),
  [E-40](evidence/E-40.md).
- **PR #34's CI on `26d1cb2`** (batches 12 to 14 with the bring's three CI fixes): the pull request's build passed in
  full (run 42397273193); the push build (run 42397269342) failed the strolling bring, 574 of 575 (F-22c24, below).

## CI green block 2, part 1: the bring's cart and boats (F-22c21, F-22c22, F-22c23) — 7 November 2026 (`claude/e40-ladder-13-1106`)

The bring fixtures failed in 3 of the last 6 failing CI runs and in the local full suite on batch 14. Three causes, each
from a log:

- **F-22c21** ([evidence](evidence/F-22c21.md)): a push ended as soon as the cart moved, whichever way. The wandered
  bring's loaded cart rolled back from the climb into its cell, and each later push "ended" at the speed it rolled back
  at (CI on `5b130a6`). `NativeCartGameTests.aCartRollingBackTowardThePlayerIsPushedOnNotTakenForOneRollingAway`,
  staged: on `744c636` fails 3 of 3; with the fix passes 3 of 3.
- **F-22c22** ([evidence](evidence/F-22c22.md)): after its sixth try to hold the strolling librarian in a boat, the bring
  left that boat lying; the librarian climbed in later and rode home high under the hall's doorway and lintel, hurt (the
  local full suite). Not reproduced on demand.
- **F-22c23** ([evidence](evidence/F-22c23.md)): a boat broken by the lake's edge was walked to on its own block, on the
  water, with no route three times over, and the bring gave up (alone, 1 of 3 runs; PR #32's CI the same). Not
  reproduced on demand.
- **With all three:** `NativeBringGameTests`, `NativeTradingHallGameTests` and `NativeCartGameTests` alone, four runs:
  52 of 52. With the first two (F-22c21, F-22c22): 32 of 33 in three runs, the one failure F-22c23's.
- **F-22c24** ([evidence](evidence/F-22c24.md)): PR #34's push build on `26d1cb2` failed the strolling bring ("The
  librarian kept wandering off the line") while its pull request build passed. Its six tries at holding the librarian
  had counted boats never put down (four of six in the local suite's failure); those are counted apart now. With it, the
  bring, trading hall and cart fixtures alone, four runs: 52 of 52, each strolling librarian held at the first boat.

## E-40, batch 16: a fight from the water, trees a teammate found, the night's walks (F-25c4cb to F-25c4ci) — 7 and 8 November 2026 (`claude/e40-ladder-16-1107`)

- **The water fight fixture** (F-25c4cb, [evidence](evidence/F-25c4cb.md)), `NativeWaterFightGameTests`, staged: a pool
  walled in obsidian, a drowned after the player.
  - On `f2d93b7`: fails 3 of 3, its strikes stopped "up for air first" 20 or 21 times while the drowned killed it.
  - With the fix: passes 3 of 3, the drowned killed after 181 to 194 ticks, no strike stopped.
- **The told trees fixture** (F-25c4cc, [evidence](evidence/F-25c4cc.md)), `NativeToldTreesGameTests`, staged: two
  players 300 blocks apart along a desert strip, oaks by one.
  - On `31f53c5`: fails 3 of 3, the player with no wood exploring out to about 176 blocks and back.
  - With the fix: passes 3 of 3, told of the trees and holding logs it cut there after 1,184 to 1,722 ticks.
- **The night walk fixture** (F-25c4cd, [evidence](evidence/F-25c4cd.md)), `NativeNightWalkGameTests`, staged: night on
  open stone, iron ore seen on the surface ten blocks off.
  - On `a86796a`: fails 3 of 3, out from its shelter under the sky and dug in again 14 to 17 times.
  - With the fix: passes 3 of 3, its sticks made in the shelter, daylight waited for, then on to the iron.
  - With it, `NativePortalCampaignGameTests`, `NativeNightShelterGameTests`, `NativeShelterSealGameTests`,
    `NativeTripDownGameTests`, `NativeFloodedShaftGameTests`, `NativeUnderLakeKeptGameTests`, `NativeTeamPortalGameTests`
    and the new class: 108 of 108.
- **The water edge fixture** (F-25c4cf, [evidence](evidence/F-25c4cf.md)), `NativeWaterEdgeGameTests`, staged from
  606's kept world (iteration 11, read offline, diagnosis only): a flowing channel two deep at a cave's edge, the cast
  route's kit, wanting lava.
  - On `8c2814a`: fails 3 of 3, sent out of the water a seventh time after 235 to 286 ticks (39 to 192 times by the
    time limit), its dig stopped "In deep water" 18 to 172 times.
  - With the fix: passes 3 of 3, sent out 3 times, no dig stopped, then digging and branch mining for lava.
  - Parts of the fix alone: dry ground clear of the water only, one run, fails (23 times); without the caves left
    alone, 3 of 3 pass at the limit (6 times each).
  - With it, the goal's fixtures with water and the night's, alone and while the evaluation ran:
    `NativePortalCampaignGameTests`, `NativeTripDownGameTests`, `NativeUnderLakeKeptGameTests`,
    `NativeFloodedShaftGameTests`, `NativeWaterFightGameTests`, `NativeBranchMineGameTests`, `NativeFallGameTests`,
    `NativeTeamPortalGameTests`, `NativePortalLightGameTests`, `NativeAtlasGameTests`, `NativeLessonsGameTests`,
    `NativeFollowUpGameTests`, `NativeBoatGameTests`, `NativeBucketGameTests`, batch 15's four classes, batch 16's three
    and the new one: 139 of 139.
- **The water exit fixture** (F-25c4cg, [evidence](evidence/F-25c4cg.md)), `NativeWaterExitGameTests`, staged: a
  pool two deep, a drowned after the player swimming in it, the shore two or three blocks off.
  - On `ef60cf6`: fails 2 of 3, still in the water after 200 ticks; the third out after 198 ticks with 5 health. Its
    walk out stopped for the drowned 55 to 61 times in each run.
  - With the fix: passes 3 of 3, out after 115 to 124 ticks with 19 or more health, its walk out stopped once.
  - With it, alone and while the evaluation ran: `NativePortalCampaignGameTests`, `NativeTripDownGameTests`,
    `NativeUnderLakeKeptGameTests`, `NativeFloodedShaftGameTests`, `NativeWaterFightGameTests`, `NativeEdgeFightGameTests`,
    `NativeFallGameTests`, `NativeBoatGameTests`, `NativeBucketGameTests`, `NativeFollowUpGameTests`,
    `NativeNightShelterGameTests`, `NativeSpireGameTests`, `NativeWaterEdgeGameTests` and the new class: 126 of 126.
- **The dig fill fixture** (F-25c4ch, [evidence](evidence/F-25c4ch.md)), `NativeDigFillGameTests`, staged: the one
  way down for the cast's lava onto ground set aside, as a step down there that did not go sets it aside.
  - On `fe2ba3b`: fails 3 of 3, the step dug out 110 or 111 times in about 150 ticks, filled again each time.
  - With the fix: passes 3 of 3, the step not dug, no fill; it tunnels on and digs down another way.
  - With it, the classes that dig down (`NativePortalCampaignGameTests`, `NativeTripDownGameTests`,
    `NativeBranchMineGameTests`, `NativeNightShelterGameTests`, `NativeShelterSealGameTests`, `NativeStrongholdGameTests`,
    `NativeGravelTunnelGameTests`, `NativeEndGameTests`, `NativeBuildNeedsGameTests`, `NativeFloodedShaftGameTests`,
    `NativeUnderLakeKeptGameTests`, `NativeTeamPortalGameTests`, `NativePortalLightGameTests` and batch 15's and 16's
    classes), alone and while the evaluation ran: 130 of 131.
  - The one failure, `NativeGravelTunnelGameTests.tunnellingUnderGravelItWaitsForWhatFallsBeforeItStepsIn`, was "Buried
    in its tunnel": a walk to pick up flint from the gravel it broke went into a cell gravel was still falling into. The
    staircase is not on that path. Alone on the same build it passed 3 of 3, and no flint dropped in those runs; gravel
    drops flint one time in ten. Open: the walk to a drop does not wait for what is falling, as the tunnel does since
    F-25c4bv.
- **The corners in hand fixture** (F-25c4ci, [evidence](evidence/F-25c4ci.md)), `NativeCornersInHandGameTests`,
  staged: the frame's four corners set and its site taken as the player's own; four logs and food, no pickaxe, table or
  cobblestone. From iteration 13 (Kindred on 8675309).
  - On `0a62732`: fails 3 of 3, "cannot make stone_pickaxe at the table in reach: not the makings", then waiting.
  - With the fix: passes 3 of 3, a wooden pickaxe after 39 to 42 ticks.
  - `PortalRunPlannerTest` (one new case): 43 of 43.
  - With it, the classes that build, cast and light frames (`NativePortalCampaignGameTests`, `NativeFrameReturnGameTests`,
    `NativePortalLightGameTests`, `NativeTeamPortalGameTests`, `NativeSnowSiteGameTests`, `NativeCraftGameTests`,
    `NativeTeamShareGameTests` and the new class), while the evaluation ran: 116 of 117.
  - The one failure, `goalMakesObsidianFromLavaWithPouredWaterAndRecoversTheWater`, "The water was taken back into the
    bucket": that fixture sets no frame site, so nothing the fix counts changes there. Alone on the same build it passed 5
    of 5. It is an intermittent open before this batch: it failed PR #35's pull-request build on `1ab35bd` too, and an
    earlier entry below has it diagnosed, not fixed.
  - **Build:** `bash ./gradlew build` successful with it; JUnit 959 tests, 0 failures, 6 skipped (companion-core 786).
- **The affected native fixtures** on `9811c15`: `NativePortalCampaignGameTests`, `NativeTeamPortalGameTests`,
  `NativeTreeSightGameTests`, `NativeEdgeFightGameTests`, `NativeFallGameTests` and the two new classes, 106 of 106.
- **Full native suite** on `fe2bbe3` (the batch's head, F-25c4ch included), while iteration 13 ran beside it: 585 of
  585 in 51 minutes.
- **Build:** `bash ./gradlew build` successful on the batch's head; JUnit 958 tests, 0 failures, 6 skipped (unchanged modules).
## E-40, iteration 12 (`e40a12-66a7c0a`, batch 15) — 8 November 2026 (`claude/e40-ladder-16-1107`)

- **The evaluation:** all ten seeds, 144,000 ticks each, earned, on batch 15's head before its CI fix (`66a7c0a`). A
  restart of the machine stopped the first run after four seeds; the other six were run again from their start into the
  same folder.
  - A portal lit on 6 of 10 (iteration 11: 7), now on 404 and 707, the seeds the batch was made for; obsidian on 7 of 10.
  - The iron pickaxe on 9 of 10, all within the first hour (not on the desert seed). Stuck time under a tenth on 4 of
    10 (iteration 11: 2).
  - Deaths 0.75 a game hour [0 to 5.5] (29, against 15). Stuck spells 4.5 [0 to 32] (92, against 137).
  - Against iteration 11 every range overlaps: no difference worth noting. Against the starting build, the first stone
    tools are worth noting.
  - [Summary](evidence/eval/e40a12-66a7c0a/summary.md), [deaths](evidence/eval/e40a12-66a7c0a/deaths.md),
    [against iteration 11](evidence/eval/compare-e40a12.md), [against the start](evidence/eval/compare-e40a12-base.md),
    [E-40](evidence/E-40.md).

## E-40, batch 15's pull-request build: stranded by walks elsewhere, the way back first (F-25c4ce); the axe fixture's staging (E-41a) — 7 and 8 November 2026 (`claude/e40-ladder-15-1107`)

PR #35's builds on `f2d93b7`: the push build passed the full suite. The pull-request build failed one native fixture in
each of its two attempts, a different one each time:
- Attempt 1: `NativeRulesetGameTests.anAxeOnARaisedShieldPutsItOutOfUseForAHundredTicks`, the zombie's axe never disabling
  the raised shield in 600 ticks. Alone on `f2d93b7` it passed 5 of 5; it passed in attempt 2. Not reproduced then; its
  cause was found when it failed again (below).
- Attempt 2: `NativePortalCampaignGameTests.goalWalksBackUpTheWayItCameWhenItsPickaxeBreaksBelow`, "Nothing dug on the way
  back up: 440 of 448 stone left". From the job's log: three walks toward the fixture's wall top, which deep below sea level
  reads as a cave floor, were refused. Stranded by them and with no pickaxe, it dug a stair by hand rather than walk back.

- **The stranded return fixture** (F-25c4ce, [evidence](evidence/F-25c4ce.md)), `NativeStrandedReturnGameTests`, staged:
  that fixture's staircase, with three refused walks given to the goal as it starts on the ore at the foot.
  - On `f2d93b7`: fails 3 of 3, eight blocks cleared by hand beside the staircase ("489 of 497 stone left").
  - With the fix: passes 3 of 3, back the way it came at once, no block cleared by hand.
- **The affected native fixtures** with the fix, alone and while the evaluation ran: `NativePortalCampaignGameTests` (both
  walk-back fixtures among them), `NativeTripDownGameTests`, `NativeUnderLakeKeptGameTests`, `NativeBranchMineGameTests`,
  `NativeNightShelterGameTests`, batch 15's three classes and the new one, 110 of 110.
- **Build:** `bash ./gradlew build` successful; JUnit 958 tests, 0 failures, 6 skipped (companion-core 785, companion-model 49 with the 6 skipped, companion-persistence 50, companion-scheduler 62, companion-sim 3, companion-testkit 9).

The pull-request build on `1ab35bd` passed; its re-run failed the axe fixture again, 578 of 579. A second failure, so its
cause was looked for:
- **The axe fixture's staging** (E-41a, [evidence](evidence/E-41a.md)). A shield blocks only a hit from in front of where
  its holder looks, and only a blocked axe hit puts it out of use. The fixture held the player's facing fixed and set the
  zombie down at a fixed cell of the test, but the player's spawn cell varies. Where the zombie came to stand against the
  player was left to its path.
  - In both failing CI runs the shield was raised 14 times and never struck.
  - 20 repeats on the old staging, with each swing logged: 19 zombies came in from the front. One came round to the
    player's side, its hits 84 degrees off the way the player faced; a shield covers 90.
  - The old staging with the zombie set down just behind the player's side: fails 3 of 3 with CI's message. The shield was
    raised 14 times, and every hit landed on it from behind its edge.
  - With the fix, the assertions unchanged: the zombie is set down two blocks straight ahead of where the body stands, and
    the body keeps its eyes on it as it blocks. The side-on staging passes 3 of 3, the fixture 20 of 20 repeats, the class 6
    of 6. Every disabling hit landed square in front, and the shield was out of use 100 ticks each time.
  - **Build:** `bash ./gradlew build` successful; JUnit 958 tests, 0 failures, 6 skipped, as before.

## E-40, batch 15: back to its frame, snow in the frame's cells, off a spire (F-25c4by, F-25c4bz, F-25c4ca) — 7 November 2026 (`claude/e40-ladder-15-1107`)

From iteration 11 (`e40a11-744c636`): two of the three seeds without a lit portal, and the largest stuck block.

- **The frame return fixture** (F-25c4by, [evidence](evidence/F-25c4by.md)), `NativeFrameReturnGameTests`, staged: its
  frame deep in stone taken as its own, the player in a pocket three blocks over the tunnel it came along.
  - On `42d682c` with the fixture's hook only: fails 3 of 3, the walk back refused, then climbing and waiting.
  - With the fix: passes 3 of 3, the portal lit after 138 to 140 ticks.
- **The snow site fixture** (F-25c4bz, [evidence](evidence/F-25c4bz.md)), `NativeSnowSiteGameTests`, staged: a cast on a
  field under a layer of snow, no shovel.
  - Without the fix: fails 3 of 3, the frame site given up 8,839 to 10,282 times until the time ran out (3 more runs
    before the fixture's time-out message was reworded, the same: given up thousands of times, no frame).
  - With the fix: passes 3 of 3, the portal lit after 775 to 777 ticks, no site given up.
- **The spire fixture** (F-25c4ca, [evidence](evidence/F-25c4ca.md)), `NativeSpireGameTests`, staged: a spire in a lit
  cave 27 high, a zombie (its AI off) on the floor below, the water bucket at hand.
  - Without the fix: fails 3 of 3, "waiting for a feasible step" through nine spells.
  - With the fix: passes 3 of 3, off the spire after 840 to 843 ticks, its fall broken with water.
  - With no mob below it did not reproduce (off at once, 3 of 3, before the fix too); that form is not kept.
- **The affected native fixtures** on `66a7c0a`, alone and while the evaluation ran: `NativePortalCampaignGameTests`,
  `NativePortalLightGameTests`, `NativeTeamPortalGameTests`, `NativeFallGameTests`, `NativeEdgeFightGameTests`,
  `NativeBranchMineGameTests` and the three new classes, 109 of 109.
- **Build:** `bash ./gradlew build` successful; JUnit 958 tests, 0 failures, 6 skipped (companion-core 785, companion-model 49 with the 6 skipped, companion-persistence 50, companion-scheduler 62, companion-sim 3, companion-testkit 9).

## E-40, batch 14: dug in for the night, it stays in (F-25c4bx); rung c's first probe — 7 November 2026 (`claude/e40-ladder-13-1106`)

- **The night shelter fixture** (F-25c4bx, [evidence](evidence/F-25c4bx.md)), `NativeNightShelterGameTests`, staged:
  night on open ground by its lit portal, the End goal's next step food for the Nether trip and none carried.
  - On `eae8161`: fails 3 of 3, out of its shelter and dug in again 41 or 42 times in the night.
  - With the fix: passes 3 of 3, sealed in until morning, then out toward its portal.
  - First run without sky access, under the test server's barriers, where the ground's top was the barriers'; the one
    run of a first form of the fix (depth alone) fell back to the climb once. The runs above are on the fixture as
    committed, open to the sky.
- **Rung c's first probe, `e40c1-eed2dc5`** (batches 12 and 13): four seeds on the dragon goal, 288,000 ticks each,
  earned. The Nether on 1 of 4, a portal lit on 3 of 4, obsidian on 4 of 4; deaths 1.62 a game hour [1.25 to 2.0].
  Too few seeds to compare. [Summary](evidence/eval/e40c1-eed2dc5/summary.md),
  [deaths](evidence/eval/e40c1-eed2dc5/deaths.md), [E-40](evidence/E-40.md).
- **Full native suite** with F-25c4bx (on `eae8161` with the fix): 573 of 574 in 47.7 minutes. The one failure,
  `NativeBringGameTests.aLibrarianThatStrollsIsHeldInABoatWhileTheLineIsLaid` ("Hal still in play"), is in the bring
  fixtures that also failed in 3 of the last 6 failing CI runs (the librarian off the line twice, across a lake once);
  F-25c4bx does not reach the bring's code. Open under the CI work.
- **Build:** `bash ./gradlew build` successful; JUnit 958 tests, 0 failures, 6 skipped (companion-core 785, companion-model 49 with the 6 skipped, companion-persistence 50, companion-scheduler 62, companion-sim 3, companion-testkit 9).

## E-40, batch 13: a tunnel under gravel still coming down, the dragon goal evaluated (F-25c4bv, F-26b) — 6 and 7 November 2026 (`claude/e40-ladder-13-1106`)

- **The evaluation, `e40a10-eed2dc5` (batches 12 and 13):** all ten seeds, 144,000 ticks each, earned. Stuck spells 7.5
  [3 to 19]; deaths 1.0 a game hour [0 to 4]; the iron pickaxe on 10 of 10, all within the first hour; obsidian on 8 of
  10; a portal lit on 5 of 10; stuck time under a tenth on 1 of 10. Against iteration 9 every range overlaps; against the
  starting build the first stone tools come sooner, the ranges apart; the rest overlap.
  [Summary](evidence/eval/e40a10-eed2dc5/summary.md), [deaths](evidence/eval/e40a10-eed2dc5/deaths.md),
  [against iteration 9](evidence/eval/compare-e40a10.md), [against the start](evidence/eval/compare-e40a10-base.md).

- **The gravel fixture** (F-25c4bv, [evidence](evidence/F-25c4bv.md)), `NativeGravelTunnelGameTests`, staged: a branch
  mine for iron through stone with gravel over the head-level cells two to four blocks out, all round.
  - On `d585600`: fails 3 of 3, buried two blocks in at full health.
  - With the fix: passes 3 of 3, never in a wall.
  - Run alone with the fix, the tunnel's other fixtures pass: both of `NativeBranchMineGameTests`, all seven of
    `NativeTripDownGameTests`, `NativeUnderLakeKeptGameTests` (11 of 11 with the gravel fixture).
- **The suffocations' own replays** (four from `e40a9-dd9b037`, one from `e40a8-aed3e82`), staged in turn, three runs
  each: the same before and after. Three die again in 3 of 3, buried before the replay begins at 1.0 to 3.0 health; two
  live in 3 of 3. None is kept.
- **Iteration 9's death replays on batch 12 with F-25c4bv** (44 of its 48; one over 1 MB, three not captured): 23 die
  again in 2 or 3 of 3: to zombies 10 (one a zombie villager), skeletons 8, the two buried suffocations, a witch, a cave
  spider and a polar bear. Not kept; the start of the deaths' work.
- **F-26b** ([evidence](evidence/F-26b.md)): a `goal=dragon` run on seed 303, 6,000 ticks, on `eed2dc5`: the dragon
  fight turned on, the goal set for all three players. Not kept.
- **Tried and not kept:** a hurt player fighting one foe behind its shield. Eight death replays with a shield, three
  runs each: 15 of 24 died again on the old code, 12 and 14 of 24 with it; the combat fixtures (`NativeCombatGameTests`,
  `NativeDefensivePrerequisitesGameTests`, `NativeEdgeFightGameTests`, `NativeMeleeMechanicsGameTests`, `DuelGameTests`)
  passed 19 of 19 with it. Reverted.
- **Build:** `bash ./gradlew build` successful; JUnit 958 tests, 0 failures, 6 skipped (companion-core 785, companion-model 49 with the 6 skipped, companion-persistence 50, companion-scheduler 62, companion-sim 3, companion-testkit 9).

## E-40, iteration 9 and batch 12: food of last resort, the shelter astride two cells, out from under a lake by hand (F-25c4bs, F-25c4bt, F-25c4bu) — 6 November 2026 (`claude/e40-ladder-12-1105`)

- **The evaluation, `e40a9-dd9b037` (batch 11):** all ten seeds, 144,000 ticks each, earned. The container restarted
  with 606 and 707 under way; those two were run again from the start on the same build.
  - Stuck spells 10.0 [3 to 26]; deaths 2.5 a game hour [0 to 7.5]; a portal lit on 6 of 10, obsidian on 7 of 10, the
    iron pickaxe on 10 of 10; stuck time under a tenth on 2 of 10; no player stopped for reconciliation.
  - Against iteration 8 and the starting build `f25c4ax-84b331c`: every range overlaps. The starting build's column is
    taken from iteration 8's comparison, its run folder not kept.
  - [Summary](evidence/eval/e40a9-dd9b037/summary.md), [deaths](evidence/eval/e40a9-dd9b037/deaths.md),
    [against iteration 8](evidence/eval/compare-e40a9.md), [against the start](evidence/eval/compare-e40a9-base.md),
    [E-40](evidence/E-40.md).
- **The food fixtures** (F-25c4bs, [evidence](evidence/F-25c4bs.md)), `NativeLastResortFoodGameTests`, staged: hurt
  (8 of 20), hunger 14.
  - Nothing but rotten flesh: on `ec27caa` fails 3 of 3, none eaten; with the fix passes 3 of 3.
  - Bread beside the flesh: the bread eaten, the flesh kept, in all six runs.
- **The shelter fixture** (F-25c4bt, [evidence](evidence/F-25c4bt.md)), `NativeShelterSealGameTests`, staged: night,
  below ground, astride the two cells of a pocket whose first opens into a corridor.
  - On `ec27caa`: fails 3 of 3, waiting for daylight with the corridor's mouth open.
  - With the fix: passes 3 of 3.
- **The under-the-lake fixture** (F-25c4bu, [evidence](evidence/F-25c4bu.md)), `NativeUnderLakeKeptGameTests`, staged
  from 8675309's kept ground: no pickaxe, where Kindred stood under the lake.
  - On `ec27caa`: fails 3 of 3, stepping up and back down (up to 396 steps up), never out.
  - With the fix: passes 3 of 3, out about 7,040 ticks on with 3 steps up.
  - A corridor staged by hand for the same place got out on `ec27caa` in all three runs and is not kept.
  - The other climbs under water with the fix, run alone once: F-25c4ah's corridor under a lake and all seven of
    `NativeTripDownGameTests` (101's lake bed, 303's aquifer ledge, the sand and seal climbs, the lava island) pass.
  - Corrected 2026-11-07 after PR #32's CI: F-25c4at's fixture (sealed in for the night under a pool, no pickaxe)
    failed 3 of 3 alone on `d585600`, the climb by hand taken before its own seal. With its own seal first: passes 3 of
    3, the under-lake fixture 3 of 3 beside it. PR #32's other CI failures (the first night's cabin, the hoglin at the
    lava's edge, the compound's farm ward) passed 3 of 3 alone on `d585600`.
- **Build:** `bash ./gradlew build` successful; JUnit 958 tests, 0 failures, 6 skipped (companion-core 785, companion-model 49 with the 6 skipped, companion-persistence 50, companion-scheduler 62, companion-sim 3, companion-testkit 9).

## E-40, iteration 8 and batch 11: a break the world changed, a bucket filled afloat, a tree not walked back to (F-25c4bp, F-25c4bq, F-25c4br) — 5 November 2026 (`claude/e40-ladder-11-1105`)

- **The evaluation, `e40a8-aed3e82` (batches 9 and 10):** all ten seeds, 144,000 ticks each, earned.
  - Stuck spells 10.0 [5 to 22]; deaths 1.0 a game hour [0 to 3]; a portal lit on 6 of 10, obsidian on 8 of 10, the
    iron pickaxe on 9 of 10; stuck time under a tenth on 0 of 10.
  - Against iteration 6 and the starting build `f25c4ax-84b331c`: every range overlaps.
  - [Summary](evidence/eval/e40a8-aed3e82/summary.md), [deaths](evidence/eval/e40a8-aed3e82/deaths.md),
    [against iteration 6](evidence/eval/compare-e40a8.md), [against the start](evidence/eval/compare-e40a8-base.md),
    [E-40](evidence/E-40.md).
- **The break fixture** (F-25c4bp, [evidence](evidence/F-25c4bp.md)), `NativeBreakOutcomeGameTests`, staged: redstone
  ore that lights as mining begins, a cobblestone put into the inventory as it lights.
  - On `c9de40f`: fails 3 of 3, the player stopped for reconciliation and its body taken out of the world.
  - With the fix: passes 3 of 3.
- **The bucket fixture** (F-25c4bq, [evidence](evidence/F-25c4bq.md)), `NativeBucketGameTests`, staged: afloat in a
  well of obsidian it cannot climb out of, an empty bucket, full breath.
  - On `c9de40f`: fails 3 of 3, the bucket still empty at 30 seconds.
  - With the fix: passes 3 of 3. The class's other two fixtures pass in all six runs.
- **The trees fixture** (F-25c4br, [evidence](evidence/F-25c4br.md)), `NativeTreeSightGameTests`, staged: two crowns
  54 blocks apart whose logs are six and seven blocks up.
  - On `c9de40f`: fails 3 of 3, walking back toward the far crown after coming to it.
  - With the fix: passes 3 of 3. F-25c4ap's two skyline fixtures, run alone in a class of their own, pass with it.
- **Diagnostics:** a break's or a placement's unverifiable outcome now gives what was seen in its reason, which the
  console prints when the player is stopped. No behaviour changed.
- **Build:** `bash ./gradlew build` successful; JUnit 955 tests, 0 failures, 6 skipped (companion-core 783, companion-model 49 with the 6 skipped, companion-persistence 50, companion-scheduler 61, companion-sim 3, companion-testkit 9).

## E-40, iteration 7 (cut short) and batch 10: the first bucket on the cast route (F-25c4bm) — 5 November 2026 (`claude/e40-ladder-10-1105`)

- **The evaluation, `e40a7-88ccf2d` (batch 9):** cut short when its container restarted, after 2 of its 10 seeds.
  - 8675309: team furthest diamond, 7 stuck spells, 19 deaths. 20261030: iron pickaxe, 5 stuck spells, 6 deaths.
  - Too few seeds to compare; not run again. The next evaluation measures batches 9 and 10 together.
  - [Summary](evidence/eval/e40a7-88ccf2d/summary.md), [deaths](evidence/eval/e40a7-88ccf2d/deaths.md),
    [E-40](evidence/E-40.md).
- **The planner test** (F-25c4bm, [evidence](evidence/F-25c4bm.md)), `PortalRunPlannerTest`:
  - On `88ccf2d`: the new test fails (the first bucket made only once all the route's iron was in); the class's other
    41 pass.
  - With the fix: 42 of 42.
- **The bucket fixture** (F-25c4bm), staged: a pool three blocks off, three iron ingots, the chestplate worn, no bucket.
  - On `88ccf2d`: fails 3 of 3, branch mining for the rest of its iron with no bucket made.
  - With the fix: passes 3 of 3, a bucket of water in hand. The class's other fixture (F-25c4bl) passes in all six runs.
- **Eating with a mob on it, not kept.**
  - Echo's death on 8675309 in iteration 7: its fight broken off badly hurt, it began to eat with the zombie a step away.
  - Its replay (`echo-4428`) lived 3 of 3 on `88ccf2d`, the eating unchanged. With a check that held eating back while a
    mob that was after it was within five blocks and in sight, it died in 2 of 3.
  - Neither the check nor the replay is kept. The suite's replays, `echo-50149` and `echo-73670`, passed in both runs.
- **Iteration 7's deaths played again:** 22 replays, three runs each, on batch 10's code. 10 died again in 2 or 3 of
  3: six backing off or taking cover, two in lava or on magma, two in the water. Two fixes tried, neither kept yet
  ([E-40](evidence/E-40.md)):
  - Swimming out of lava or off magma to a place a few blocks off: Kindred's replay starts it in the middle of a lava
    pool, which no player outlives; Sol's, on magma in a flooded tunnel one block high, died 3 of 3 before and after.
  - The way out of the water not stopped to fight while in it: Sol's replay with a drowned died 3 of 3 before and 1 of 3
    after, that one walking back into the water for food.

## M-01f: every ended task traced to its routine, 2026-11-09

- Build: `./gradlew build`.
- Native: `NativeOwnRanchGameTests` alone, 3 runs before the change (0 of 3: 4 tasks unlabelled each), 3 after (6 of 6 each).

## M-01a: the pigs' carrots or potatoes grown, 2026-11-09

- Build: `./gradlew build`.
- JUnit: `WheatPlotTest`, `RanchChoiceTest` (one new case each).
- Native: `NativeOwnRanchGameTests` alone, 3 runs, 6 of 6 each. Control (the pigs' choice off): 0 of 1.

## M-01a: its horse ridden on its travels, 2026-11-09

- Build: `./gradlew build`.
- Native: `NativeHorseGameTests` with `NativeBoatGameTests` and `NativeOwnRanchGameTests` alone, 3 runs, 10 of 10 each. Control (`onItsHorse` off): 0 of 1.

## M-01a: a horse of its own, 2026-11-08

Branch `claude/modes-1108-12`. M-01a stays open. See [M-01a](evidence/M-01a.md).
- JUnit: `HorseChoiceTest` (new).
- Native: `NativeHorseGameTests` with `NativeOwnRanchGameTests` alone, 3 runs on `165066c`, 7 of 7 each. Control (`horseDecision` off): 0 of 3.

## M-01a: horses tamed, saddled and ridden (the mechanics), 2026-11-08

Branch `claude/modes-1108-11`. M-01a stays open. See [M-01a](evidence/M-01a.md).
- Native: `NativeHorseGameTests` with `NativeBoatGameTests` alone, 3 runs on `ddc70cd`, 3 of 3 each. Control (the horse's server-side movement off): 0 of 3.
## M-01a: the ranch fixtures' intermittent failures root-caused, 2026-11-08

Branch `claude/modes-1108-13`. See [M-01a](evidence/M-01a.md).
- JUnit: `RanchTest` (the behind-the-pen test new, failing before).
- Native: `NativeRanchGameTests` with `NativeOwnRanchGameTests` alone. Before, on `165066c`: 4 of 8 runs failed. After, on `5c4acc7`: 3 runs, 8 of 8 each.

## M-01a: more than a pair per pen; no drop it cannot climb back, 2026-11-08

Branch `claude/modes-1108-10`. M-01a stays open. See [M-01a](evidence/M-01a.md).
- JUnit: `RanchChoiceTest` 6 of 6, `RanchTest` (the refused-walk test new).
- Native: `NativeRanchGameTests`, `NativeOwnRanchGameTests` and `NativeCompoundGameTests` alone, 3 runs on `faec0c5`, 14 of 14 each. Controls: breed-again off, 0 of 3; cap and refusal off, 0 of 3.

## M-01a: a pen per kind, 2026-11-08

Branch `claude/modes-1108-9`, from M-01a's wheat branch. M-01a stays open. See [M-01a](evidence/M-01a.md).
- JUnit: `RanchChoiceTest` 5 of 5, the kept-kinds test not compiling before.
- Native: `NativeOwnRanchGameTests` alone, three runs on `a60daed`, 4 of 4 each.
  - Control (the kinds it keeps not passed to the choice): fails 3 of 3, a second cow pen begun.
  - On the way: the first fixture's cow pen was out of sight and its control passed; moved into sight. In one control run the wheat fixture timed out with its cows being led in (not touched by the control; root-caused in the next slice: a cow past the field's edge, the player down after it).

## M-01a: wheat grown for cows and sheep, 2026-11-08

Branch `claude/modes-1106-8`, from M-01a's seeds branch, main merged in. M-01a stays open. See [M-01a](evidence/M-01a.md).
- JUnit: `WheatPlotTest` 2 of 2 (new); `RanchChoiceTest` 4 of 4, the wheat test failing before.
- Native: `NativeOwnRanchGameTests` with `NativeRanchGameTests` and `NativeCompoundGameTests` alone, three runs on `26301ef`, 11 of 11 each.
  - Control (the wheat not grown): fails, no plot.
  - On the way: the hoe never made (the shared-budget scan, now nearest first), tills refused out of reach (now walked to), and on `1efb6ff` one run in three with a refused table spot and the cows out of sight at the harvest (both fixed).

## M-01a: the chickens' seeds earned from grass, 2026-11-06

Branch `claude/modes-1106-7`, from main. M-01a stays open. See [M-01a](evidence/M-01a.md).
- JUnit: `RanchChoiceTest` 3 of 3; the new test would not compile before.
- Native: `NativeOwnRanchGameTests` with `NativeRanchGameTests` alone. Three runs on `7f0dccd`, then five on `4093138`, 4 of 4 each but one.
  - The one failure: the operator-started cow ranch, once in eight, "Only one cow in the pen; no other in sight". Not reproduced in the next five; its message now reports where the cows were.
  - Control (the seeds not earned): fails, no ranch begun. Its first run crashed the test server on the fixture's own failure message, now guarded.

## M-01a: a ranch of its own, 2026-11-05

Branch `claude/modes-1105-6`, from M-01e's. M-01a stays open. See [M-01a](evidence/M-01a.md#a-ranch-of-its-own-2026-11-05-claudemodes-1105-6).
- JUnit: `RanchChoiceTest` 2 of 2; `RanchTest` 16 of 16. The stray test fails before each of the three changes it covers.
- Native: `NativeOwnRanchGameTests` with `NativeRanchGameTests` and `NativeCompoundGameTests` alone, three runs on `ea62d08`, 9 of 9 each.
  - Before the stray fixes: the own-ranch fixture passed 1 of 3, then 2 of 3. A cow wandered out of the ranch's reach while the pen went up.
  - On `02c8b64`, 3 of 3 runs crashed the server: the base decision's caller asked the build runner for a ranch's step. Fixed on `26c2f62`.
  - Control (the decision off): fails.

## M-01e: Co-op Survival at the group's pace, 2026-11-05

Branch `claude/modes-1105-5`, on M-05's branch. M-01e closed. See [M-01e](evidence/M-01e.md).
- JUnit: `GroupPaceTest` 4 of 4 (the trip rule added on `044eeab`).
- Native, trips: `NativeCoopPaceGameTests` alone, three runs, 2 of 2 each. Control (the trip hold off): fails, through to the Nether before the human.
- Native: `NativeCoopPaceGameTests` alone. Before the fix (`50d8dea`) it failed 3 of 3: the house was begun before the poll had seen the human's step. After it (`92a36fe`) it passed 3 of 3. Control (the hold off): fails.
- Staged in the fixture: the cabin set and recorded as the player's own, iron tools, the clock, the human's advancements granted as though earned.

## E-40, rung a, iteration 6 and batch 9: surplus thrown back (F-25c4bi), a drop asked for under attack (F-25c4bk), a bucket with no slot free (F-25c4bl) — 5 November 2026 (`claude/e40-ladder-9-1105`)

- **The evaluation, `e40a6-cb4a545` (batch 8 with F-25c4bh), worlds kept:** ten seeds, earned, nothing else on
  the cores.
  - The iron pickaxe within the first game hour on 10 of 10 (the slowest at 50.7 minutes).
  - Stuck time under a tenth of the run on 1 of 10 (707), against 3 of 10 in iteration 5.
  - Stuck spells 9.5 [0 to 21], against 10.0 [3 to 43]. Every range overlaps, against iteration 5 and the starting
    build, so no clear difference by the convention.
  - Obsidian on 4 of 10, a portal lit on 3 of 10, 29 deaths: 4 suffocated, 3 while a drop of surplus was asked for under
    attack.
  - [Summary](evidence/eval/e40a6-cb4a545/summary.md), [against iteration 5](evidence/eval/compare-e40a6.md),
    [against the starting build](evidence/eval/compare-e40a6-base.md), [deaths](evidence/eval/e40a6-cb4a545/deaths.md),
    [E-40](evidence/E-40.md).
- **The night-shelter fixture** (F-25c4bi, [evidence](evidence/F-25c4bi.md)), staged:
  - On `f4bce7a`: fails 3 of 3, its surplus thrown out 90 times in 3,000 ticks.
  - A first form of the fix still threw three times. While the first stack lay at its feet, a second was thrown.
  - With the fix: 3 of 3, its surplus thrown out once in 2,000 ticks each time.
- **Echo's death replay** (F-25c4bk, [evidence](evidence/F-25c4bk.md)), `echo-73670`, from 404:
  - On `f4bce7a`: dies again in 6 of 6 replays, two runs of three. A third run did not compile: a build of mine ran beside
    it.
  - With F-25c4bk alone: one replay of three was stopped for reconciliation, filling a bucket with its inventory full.
  - With F-25c4bk and F-25c4bl: survives in 9 of 9, three runs of three; `echo-50149` passes throughout.
- **The bucket fixture** (F-25c4bl, [evidence](evidence/F-25c4bl.md)), staged: on `f4bce7a` fails 3 of 3, its body
  stopped for reconciliation; with the fix passes 3 of 3.
- **Gravel in the cell a player stands in, not kept.**
  - In iteration 6, 19 spells ended a climb's walk refused from a cell beside the player's own, the navigator searching
    from where the player rested. In 15 of them the player's own cell held gravel or sand at the run's end.
  - A fixture from 8675309's kept world, the gravel where the run left it, got out on `f4bce7a` in 122 to 136 ticks
    (3 of 3), and again hurt and out of food (127 ticks).
  - Neither it nor its fix (dig out gravel or sand in the cell the feet are in) is kept.
- **The trip-down class with both fixes:** 7 of 7 in each of three runs.

## E-40, rung a, batch 8: the portal lit from out of reach (F-25c4bh), 505's stone search — 5 November 2026 (`claude/e40-ladder-8-1105`)

- **The lighting fixture** (F-25c4bh, [evidence](evidence/F-25c4bh.md)), staged, on the cast route:
  - With `ignite` as on `5a48c43`: fails 3 of 3. Refused as out of reach 19, 21 and 19 times, then the watchdog took
    it off its field ("dig toward elsewhere", "climb away", "jump down from the ledge"), and it died below it.
  - With the fix: passes 3 of 3, never refused, the portal lit from the frame's stand.
  - Its first form, with the mined route's kit (obsidian and a diamond pickaxe), passed on `5a48c43`: that route makes
    its flint and steel before it builds the frame.
- **505's stone search, not reproduced.** Sol in iteration 5, 29 spells on the side of a cavern in an aquifer's thin
  wall: "Explore north for stone", "Tunnel for stone: advance" and "Dig for stone: step down", a block each way, over
  11,000 times.
  - A fixture from the seed's fresh terrain (x 4 to 30, y 26 to 58, z -58 to -34, read offline), Sol's 17 dug cells
    opened and the player where it went to and fro: it had its 18 cobblestone in under 1,000 ticks on the current code.
  - Again with the aquifer's water let in through the dug cells first: the same, 977 ticks.
  - The run's own ground had changed in ways its console does not record. Neither the fixture nor a fix is kept.
  - `tools/eval/run.py --keep-world` now keeps each run's region files (`world-kept/`, diagnosis only), so the next such
    place can be staged from its own ground.
- **The trip-down class** (`NativeTripDownGameTests`): 6 of 6 in each of two runs on this branch.
- **Build:** see the PR's CI; the local `bash ./gradlew build` count goes in this batch's handoff.

## E-40, rung a, batch 7: 303's aquifer ledge (F-25c4bf), the sea bed (F-25c4bg), the flooded stair (F-25c4ay) — 5 November 2026 (`claude/e40-ladder-7-1105`)

- **The evaluation, `e40a5-5a48c43` (both fixes, on `6effd66`):** ten seeds, earned, nothing else on the cores.
  - The iron pickaxe within the first game hour on 9 of 10: not on 31102026, the desert, where two players never
    found a tree.
  - Stuck time under a tenth of the run on 3 of 10 (20261030, 606, 8675309), against 1 of 10 before.
  - Stuck spells 10.0 [3 to 43], against 18.0 [3 to 39] in iteration 4. Every range overlaps, so no clear difference
    by the convention.
  - Obsidian on 5 of 10, a portal lit on 3 of 10, 19 deaths.
  - The water loop ("Climb out of the water: to the wall"), 70 of iteration 4's spells, is gone. The worst place now is
    505's stone search in a cave beside water (29 spells).
  - [Summary](evidence/eval/e40a5-5a48c43/summary.md), [against iteration 4](evidence/eval/compare-e40a5.md),
    [against the starting build](evidence/eval/compare-e40a5-base.md), [deaths](evidence/eval/e40a5-5a48c43/deaths.md),
    [E-40](evidence/E-40.md).
- **The aquifer-ledge fixture** (F-25c4bf, [evidence](evidence/F-25c4bf.md)), from 303's own terrain, staged:
  - On `6effd66`: fails 3 of 3, still where it stood 5,991 to 5,994 ticks on, "waiting for a feasible step", one or two
    walks "to the wall".
  - With the fix: passes 3 of 3, up on the wall after 194, 187 and 236 ticks, no pillar refused.
  - On the way, a slow pass: before the pillar skill stepped to the middle of its cell, two of six runs took 3,801 and
    3,811 ticks, one cell by the wall refusing 151 jumps in a row ("The jump did not rise a block").
- **The sea-bed fixture** (F-25c4bg, [evidence](evidence/F-25c4bg.md)), from 101's own terrain, staged:
  - On `213f33e`: fails 3 of 3. It dug out the block under the gravel, the sea came down, and it trod water at the top
    until it drowned.
  - With the fix: passes 3 of 3, up after 1,241, 1,242 and 1,225 ticks, never in the water.
  - Its first form had the sea's sides sealed with stone only below its top. It passed 2 of 2 on `213f33e`: the seal's
    top was dry ground within reach of its search, which the sea never gave Sol. The kept form walls the sides all the
    way up.
- **The flooded stair (F-25c4ay), not kept.** A fixture from 202's own terrain round Echo's stair (its 46 dug cells
  opened) seemed to reproduce the water loop. It failed 3 of 3 on `6effd66`, and a stop for the water's inflow made it
  pass. Its player had been set one block low, inside the stair's floor. A GameTest structure is placed one above the
  test's origin, so the file's y is the test's y + 1. Set where it was meant to be, the player was out of the water in
  83 to 89 ticks on `6effd66`, 3 of 3. Neither the fixture nor the stop is kept; F-25c4ay stays open.
- **The trip-down class** (`NativeTripDownGameTests`) with F-25c4bf: 5 of 5 in each of three runs, the lava island up
  its hole after 80 to 88 ticks. With F-25c4bg too: 6 of 6 in each of three runs.
- **Build:** `bash ./gradlew build` green, 929 JUnit tests, none failing, 6 skipped (with F-25c4bf, and again with F-25c4bg).
- **The full native suite on `213f33e` (F-25c4bf), nothing else on the cores:** 537 of 538 in 55 minutes.
  - The one failure: hurt and out of food, the hunt for a cow, 207 strikes and no beef (the open hunt intermittent).
    It failed in 3 of 23 saved full runs before this change.
  - The aquifer-ledge fixture passed.
- **CI on #21 (`213f33e`):** the branch build went 537 of 538, failing only the bunker fixture ("digs out, lines and
  furnishes its hideout"). That fixture failed in 2 of 24 saved full runs before, uses no pillar, and passed alone 3 of 3
  with both fixes.
- **The bunker class alone** (`NativeBunkerGameTests`), with both fixes: 1 of 1 in each of three runs.
- **CI on #21 after main (M-00) was merged in (`2b194e3`):**
  - The branch build went 544 of 545, failing only the tree chopped from the water (F-25c4as).
  - The merge ref went 541 of 545:
    - two of the three runs of the replay `echo-50149`, at their setup step;
    - the Nether portal restart;
    - the hoglin with lava at the player's back.
  - Each failed on earlier builds without these changes; see the PR's comments.

## M-05: Litematica schematics, 2026-11-05

Branch `claude/modes-1105-4`, on M-04's branch. M-05 closed. See [M-05](evidence/M-05.md).
- JUnit: `SchematicsTest` 7 of 7, three new for Litematica. Control: a decoder that ignores an index's second long fails the spanning test.
- Native: `NativeBuildGameTests` alone, three runs, 5 of 5 each, with the new `aLitematicaSchematicIsReadAndBuiltTurnedAQuarter`.
- Nothing staged beyond the kiosk fixture's own setup (its blocks given, the player placed, a flat floor laid), as before.

## M-02 and M-04: manhunts and build battles, 2026-11-05

Branches `claude/modes-1105-2` (M-02) and `claude/modes-1105-3` (M-04, on top of it), from M-00's merge `cdec035`. M-04 and M-04a closed; M-02a, M-02b and M-02c stay open. See [M-04](evidence/M-04.md), [M-02a](evidence/M-02a.md) and [M-02b](evidence/M-02b.md).

CI's full native suite on `f2791ea` (PR #22): 546 of 550.
- **`aHumanJoinsADuelOnlyForItselfAndIsStruckOnlyOnceItRuns` (M-00's), a fixture fault, now fixed.** Another test's AI player (Echo) stood about 30 blocks off, in no match, so it was an onlooker, as it should be. The fixture required Owen to be the only onlooker. That check retried while the duel went on, Ada killed Mira, and the forfeit it waited for never came.
  - Reproduced by staging a bystander (Pip) in range: the old check failed exactly as in CI (Ada's four hits, Mira slain).
  - The check now requires Owen and Pip among the onlookers, and neither duellist.
- **Found while checking it: the world mode's save could keep an older mode.** `theWorldsModeSetsThePaceAndWhichMatchesMayBePlayed` failed 1 of 3 runs alone, reading `mode=manhunt` after Builder was chosen. Each choice was saved on its own background task, so two quick choices could finish out of order. The saves now run in order.
  - `NativeMatchFrameworkGameTests` alone after both fixes: five runs, 7 of 7 each.
- **The other three failures** are in code this PR does not change: the portal campaign's tree in water, the Nether portal restart, and the voice model's line in time.

- **Build:** `bash ./gradlew build` green, 944 JUnit tests, none failing, 6 skipped. New: `PursuitBlockTest` (4), `BuildArenaTest` (1), and cases in `MatchRegistryTest` and `MatchPresentationTest`.
- **Native, each new or changed fixture alone 3 of 3:**
  - In `NativeManhuntGameTests` (8 cases):
    - blocking pursuit;
    - the head start (with its runner beside the hunter);
    - diamond gear;
    - a way up to a runner on a tower.
  - In `NativeBuildBattleGameTests` (3 cases):
    - the arena, the tour and the podium;
    - library designs;
    - a human builder's own floor.
  - In `NativeMatchFrameworkGameTests` (7 cases): a player in its own match is no onlooker of another.
- **The affected classes together:** 54 of 54 in one run: `NativeManhuntGameTests`, `NativeMatchGameTests`, `NativeMatchFrameworkGameTests`, `NativeBuildBattleGameTests`, `NativeAggressionGameTests`, `NativeRaidGameTests`, `NativeStorageGameTests`, `NativeVoiceGameTests`, `NativeChatAskGameTests` and `NativeBuildGameTests`.
- **Controls**, each failing as expected:
  - blocking pursuit taken out;
  - the head start taken out;
  - both of the hunter's fallbacks taken out;
  - voting from anywhere;
  - the library ignored;
  - the old use rule;
  - the onlookers' rule (in M-00b's fixture).
- **Found by fixtures before their fixes:**
  - The share-out promised a hunter's diamonds to the runner it was about to hunt, during the countdown.
  - A diamond chestplate was made but never worn over iron.
  - The pursuit block stopped at the lower half of the gap.
  - A runner walked back toward its hunter after counting itself clear at 20 blocks (seen as a flaky head-start fixture).
- **Found live, on ordinary clients and dev servers** (tooling in `tools/ordinary-client/`), each fixed and checked again in play:
  - a runner fighting the held hunter through the whole head start;
  - a hunter's stalled fight restarted every 15 seconds (50 times);
  - a hunter walking at rock along the needle 9,435 times;
  - a runner's sidebar showing another hunt;
  - a human's every block on its own plot refused;
  - an AI voter blocked for reconciliation as its game mode changed, three different ways;
  - **a server crash** on a tied round's result for an onlooker.
- **Live hunts** (random seeds), each in [M-02a](evidence/M-02a.md):
  - With a human, to a result: hunt 4 (the runner fell to a zombie) and hunt 6 (felled by the AI hunter, on the fixes).
  - AI against AI, from a fresh start:
    - hunt 1 invalid (classes recompiled under the server);
    - hunt 2 a result decided by the head-start bug;
    - hunts 3 and 5 stopped: the needle loop, since fixed, then E-40's open water loop F-25c4ay.
- **Live build battles** (flat world, monsters off), in [M-04](evidence/M-04.md):
  - Mira (human) against Cass (AI), to the podium, on `9f2185a`.
  - Cass against Hal (AI) with Mira looking on, a tie, the podium, on `2c67362`.
- **Not run:** the full native suite. This task's protocol runs it before its last block.

## M-00: the game-mode and match framework, 2026-11-05

Branch `claude/modes-1105`, on top of `6effd66`. It closes M-00, M-00a and M-00b; see [M-00](evidence/M-00.md).

- **Build:** `bash ./gradlew build` green, 937 JUnit tests, none failing, 6 skipped. The new tests: `GameModesTest` (4), three in `MatchPresentationTest` and one in `MatchRegistryTest`.
  - One offline build stopped before `companion-model`'s tests: a dependency had not been cached. The online build ran them.
- **Native, the match classes alone** (`NativeMatchGameTests`, `NativeMatchFrameworkGameTests`): 9 of 9 in each of three runs.
  - The six fixtures new in `NativeMatchFrameworkGameTests`: a human's duel, a stopped duel, a stopped build battle, a stopped manhunt, a draw and a call-off, the world's mode.
  - The held-title check new in the duel fixture.
- **Native, the other classes that use matches, once:** 34 of 34. They are `NativeAggressionGameTests`, `NativeBuildBattleGameTests`, `NativeManhuntGameTests`, `NativeRaidGameTests`, `NativeStorageGameTests`, `NativeVoiceGameTests` and `NativeChatAskGameTests`. The duel benchmark classes are outside the suite and were not run.
- **Controls:** five, each failing as expected ([M-00](evidence/M-00.md)). The world-mode fixture's first version passed its control and was rewritten.
- **Two found on the way:**
  - The build-battle stop fixture's first version expected a stopped battle's plot to stay closed. Once a battle ends its plots are ordinary ground, by design. It now checks the creative mode, the inventory and the build.
  - A fixture step that asserted after a stop was tried again from its start and saw the match ended. Such steps now record what they see and check it in the next step.
- **Live, on ordinary clients** (tooling in `tools/ordinary-client/`):
  - **The setup.** A dev server with `online-mode=false` and `pvp=true`; unmodified vanilla 1.21.1 clients on Xvfb with Mesa; the operator over RCON. Players were placed with `/tp` for the camera.
  - **On `6effd66`, before the changes.** Mira (human) joined a duel against Bram (AI) by command, started it and fell. The death screen covered her result, so she never saw it. This was fixed fixture first (M-00b).
  - **On this build.** Duel 1: Mira clicked [Join] herself; the bar, sidebar, action bar, titles and particles showed; she fell, and on respawning saw "Defeat". Owen looked on.
  - Duel 2: Bram against Cass (AI), 60 seconds, a draw; the onlooker Owen saw "Draw".
  - In the Co-op Survival world a speedrun and a manhunt were refused.
  - [Screenshots and log](evidence/artifacts/M-00-2026-11-05/).
- **Sounds, on a vanilla client.** The client's OpenAL wrote its output to a file (the "Wave File Writer" device, set by `ALSOFT_CONF`). Only the four match sounds' files were fetched.
  - Duel 3, Bram against Mira, 60 seconds. Pings at the countdown's three seconds (about 400 Hz), one about 720 Hz at the start, and the draw's bass (about 90 Hz), each within half a second of the server's log line.
  - The subtitle "Note Block plays" showed with each count ([cues](evidence/artifacts/M-00-2026-11-05/audio-cues.txt), [subtitle](evidence/artifacts/M-00-2026-11-05/09-countdown-subtitle-note-block.png)).
  - Duel 3 ended in a draw: Bram, hungry and hurt, kept off. After the end a scripted click meant for a respawn button landed on Bram as a punch and felled him. A human's strike outside a match is the server's vanilla PvP. D7 restricts AI players' strikes only.
- **The K panel, on a dev client with the mod** (`runClient`, an operator). It showed the match line and the world's mode, and one click changed the mode. The first look found the new button and the edits button too narrow, and the match line clipped. Both were moved before the screenshots; the change is client-side only and was compiled by that run.
- **Not run:** the full native suite. This task's protocol runs it once, before its last block.

## E-40, rung a, iteration 4, and the closing checks — 4 November 2026 (`claude/e40-ladder-6-1104`)

- **The evaluation, `e40a4-c237a6e` (F-25c4be on main):** ten seeds, earned, nothing else on the cores.
  - The iron pickaxe within the first game hour on 10 of 10 (median 17.35 minutes [9.8 to 31.7]).
  - Stuck time under a tenth of the run on 1 of 10 (707).
  - Stuck spells 18.0 [3 to 39], against 22.5 [2 to 48] on iteration 3 and 15.5 [4 to 22] on the starting build.
    Every range overlaps, so no clear difference by the convention.
  - Obsidian on 6 of 10, a portal lit on 5 of 10, 26 deaths.
  - The water loop ("Climb out of the water: to the wall", F-25c4ay, open) is 70 of its 194 spells.
  - [Summary](evidence/eval/e40a4-c237a6e/summary.md), [against iteration 3](evidence/eval/compare-e40a4.md),
    [against the starting build](evidence/eval/compare-e40a4-base.md), [deaths](evidence/eval/e40a4-c237a6e/deaths.md),
    [E-40](evidence/E-40.md).
- **The full native suite on `c237a6e`, nothing else on the cores:** 535 of 537 in 52.6 minutes.
  - The two failures: the wolf tamed and named (`NativePetGameTests`, "One wolf tamed and named: 0 / 0") and the
    librarian brought home (`NativeBringGameTests`, "Brought home").
  - Neither was on the open list. Alone, the two classes then passed 8 of 8 in each of three runs.
  - Every fixture new in this session passed: the four trip-down fixtures.
- **Build on `c237a6e`:** `bash ./gradlew build` green, 929 JUnit tests, none failing, 6 skipped.
- **Every new fixture alone, 3 of 3:**
  - the stair foot, the sand shaft and the wet shaft, on `05b58fd` and again on `c237a6e`;
  - the lava island, on `c237a6e`.
- **CI on #18 (head `c237a6e`):**
  - The merge ref went 536 of 537, failing only the Nether portal restart (open).
  - The branch build, 14 minutes slower, went 528 of 537. Each of its nine failures passed in the merge-ref build.
  - Merged as `04f302d`.

## E-40, rung a, iteration 3, and the lava-lake island (F-25c4be) — 4 November 2026 (`claude/e40-ladder-5-1104`)

- **The evaluation, `e40a3-05b58fd` (F-25c4bc and F-25c4bd on main):** ten seeds, earned, nothing else on the cores.
  - The iron pickaxe within the first game hour on 10 of 10 (median 20.15 minutes [13.5 to 46.5]).
  - Stuck time under a tenth of the run on 1 of 10 (606).
  - Stuck spells 22.5 [2 to 48], against 8.0 [1 to 20] on iteration 2 and 15.5 [4 to 22] on the starting build. Every
    range overlaps, so no clear difference by the convention.
  - Obsidian on 5 of 10, a portal lit on 2 of 10, 28 deaths.
  - Its worst places:
    - stairs flooded from above, "Climb out of the water: to the wall" (65 spells, F-25c4ay, open);
    - an island in a lava lake (38, F-25c4be).
  - On 31102026, where Sol had stood 6 spells under sand, the team had 8 in all.
  - [Summary](evidence/eval/e40a3-05b58fd/summary.md), [against iteration 2](evidence/eval/compare-e40a3.md),
    [against the starting build](evidence/eval/compare-e40a3-base.md), [deaths](evidence/eval/e40a3-05b58fd/deaths.md),
    [E-40](evidence/E-40.md).
- **The lava-island fixture** (F-25c4be, [evidence](evidence/F-25c4be.md)):
  - On `9df95ac` it fails 3 of 3, still on the island 3,993 to 3,994 ticks on, 1,183 refused walks to the wall in the
    first run.
  - With the fix it passes 3 of 3, up into its hole after 77 to 82 ticks.
- **The goal's climbing and tunnelling classes with the fix**, alone (`NativePortalCampaignGameTests`,
  `NativeAtlasGameTests`, `NativeFloodedShaftGameTests`, `NativeLessonsGameTests`, `ReplayGameTests`,
  `NativeMiningGameTests`, `NativeBranchMineGameTests`, `NativeTripDownGameTests`): 120 of 120.
- **Build:** `bash ./gradlew build` green, 929 JUnit tests, none failing, 6 skipped.
- **A flooded-stair fixture, not kept:** on `9df95ac` it passed 3 of 3, out over the lake in 192 to 199 ticks.
- **Two changes tried with the island's and taken out again, for want of a fixture that fails without them:**
  - a refused wall target passed over for a minute (F-25c4ay);
  - F-25c4bd's step aside kept out of water (404).
- **CI on #17 (head `05b58fd`):** 535 and 533 of 536. The four failures each passed in the other build: the tree
  standing in water, the Nether portal restart, the ranch's cow pen and the seed-build cabin. Merged as `9df95ac`.
- **CI on #16 (docs only, head `7b2766e`):** 532 and 529 of 533. Again no fixture failed in both: the villager
  reroll, the fall broken with water, the stair's pace, the voice's gather and the frame cast under a roof. Merged as
  `914dd97`.

## The block over its head not to be dug: out from beside it (F-25c4bd) — 4 November 2026 (`claude/e40-ladder-4-1104`)

Two players out of sticks with no pickaxe in `e40a2-143806e`, each in a shaft of its own one wide, both stuck to the end
of the run: 22 spells. [Evidence](evidence/F-25c4bd.md).

- **The places,** read offline from fresh worlds made from the seeds, as diagnosis only:
  - Sol on 31102026 at Y=64: sandstone to 66 with sand from 67 to 70 over it.
  - Kindred on 101 at Y=53: stone over its head with three water sources beside the block at 55.
- **The sand fixture:** on `0467a5f` fails 3 of 3, where it stood 5,991 to 5,994 ticks on. With the fix it passes 3 of
  3, out on the sand after 1,371 to 1,399 ticks.
- **The water fixture:** with the sand half of the fix only, it fails 3 of 3, where it stood 5,988 to 5,994 ticks on.
  With the fix it passes 3 of 3, out after 2,892 to 2,900 ticks, no water let out.
- **The goal's climbing and tunnelling classes with both fixes**, alone (`NativePortalCampaignGameTests`,
  `NativeAtlasGameTests`, `NativeFloodedShaftGameTests`, `NativeLessonsGameTests`, `ReplayGameTests`,
  `NativeMiningGameTests`, `NativeBranchMineGameTests`, `NativeTripDownGameTests`): 119 of 119. The walk back up when
  its pickaxe breaks, open since CI 298, passed in this run.
- **Build:** `bash ./gradlew build` green, 929 JUnit tests, none failing, 6 skipped.

## Sealed in with cobbled deepslate and no pickaxe (F-25c4bc) — 4 November 2026 (`claude/e40-ladder-4-1104`)

The most common stuck cause in `e40a2-143806e`: 14 of 94 spells "Head back up toward home", every way up refused.
[Evidence](evidence/F-25c4bc.md).

- **Sol on 20261030, at 101, 35, 92 (7 spells, the last 41 game minutes):** its last pickaxe wore out on its stair down
  for lava. It sealed itself in for the night and never got out. The terrain round it, read offline from a fresh world
  on the seed (diagnosis only), is stone, granite, dirt and coal ore, with no liquid near. The console does not name
  the seal's block. It carried cobbled deepslate from Y=-54, and of the blocks it seals with, only that one (3.5) was
  past the by-hand limit of 3.0.
- **A first fixture, not kept:** the same stair with a cobblestone seal. On `7b2766e` it punched the seal and climbed
  at once, so it reproduced nothing of Sol's. Near the top its walk out for logs took it back down to the foot, a
  separate fault, not looked at yet.
- **The stair-foot fixture:** a cobbled deepslate seal. On `7b2766e` it fails 3 of 3, at the foot 5,959 to 5,966 ticks
  after daylight. With the fix it passes 3 of 3, 6 up after 2,758 to 2,763 ticks.
- **The goal's own fixtures with the fix**, alone (`NativePortalCampaignGameTests` and `NativeTripDownGameTests`):
  96 of 96, the night-seal fixture under a pool (F-25c4at) among them.
- **Build:** `bash ./gradlew build` green, 929 JUnit tests, none failing, 6 skipped.

## E-40, rung a, iteration 2: the ten seeds of `143806e`, and the closing checks — 4 November 2026 (`claude/e40-ladder-3-1104`)

- **The evaluation, `e40a2-143806e`:** ten seeds, earned, nothing else on the cores.
  - Iron pickaxe within the first game hour on 10 of 10 (median 16.35 minutes [12.3 to 23.3]).
  - Stuck time under a tenth of the run on 1 of 10.
  - Stuck spells 8.0 [1 to 20], against 9.5 [1 to 61] on iteration 1 and 15.5 [4 to 22] on the starting build.
  - Obsidian on 8 of 10, a portal lit on 5 of 10, 19 deaths.
  - Every range overlaps both, so no clear difference by the convention.
  - [Summary](evidence/eval/e40a2-143806e/summary.md), [against iteration 1](evidence/eval/compare-e40a2.md),
    [against the starting build](evidence/eval/compare-e40a2-base.md), [deaths](evidence/eval/e40a2-143806e/deaths.md),
    [E-40](evidence/E-40.md) for the spells by place and cause.
- **Build on `143806e`:** `bash ./gradlew build` green, 929 JUnit tests, none failing, 6 skipped. The JUnit tasks were
  up to date: this tree changes no module that has JUnit tests since F-26a's build.
- **The full native suite on `143806e`, nothing else on the cores:** 532 of 533 in 48 minutes. The one failure is the
  Nether portal restart (`NativeNetherGameTests`, "No observed-Blaze attack candidate after Nether portal arrival"),
  open before. Every fixture new in E-40 passed: the sprinting branch mine, the cavern's rim, and the lead over water.
- **CI on #15, head `143806e`:** its two builds went 530 and 526 of 533, failing on different fixtures, some open
  before. New in them: the stair's pace check and two trust walks refused while an activity slice settled. Alone on this
  head, `NativeStairGameTests` and `NativeTrustGameTests` pass 9 of 9 twice; neither path calls `tunnel`. Their
  re-runs: 531 and 530 of 533, every failure on the open list (the Nether portal restart in both, the seed-build
  cabin, the tree standing in water, the hungry climb's hunt), the stair and trust fixtures passing. Merged as
  `f82b8a9`.

## On a cavern's rim (F-25c4bb) — 4 November 2026 (`claude/e40-ladder-2-1104`)

Kindred's 32 stuck spells on 505 in `e40a1-e9d33c0`. [Evidence](evidence/F-25c4bb.md).

- **The place:** read offline from a fresh world made from seed 505, as diagnosis only. -42, 4, -3 is the crust over a
  cavern from Y=3 down to an aquifer at Y=-30.
- **What it did there:** its tunnel cleared the cells on three sides before finding a drop under each. The climb back
  then had no step left.
- **A first fixture, not kept:** cave floors seen in a sealed room 22 above, the player then moved to a pocket below.
  On the code before the fix it passed 3 of 3: one refused walk left it stranded there, and it branch mined.
- **The rim fixture:** on `79f2a3e` fails 3 of 3, waiting 3,818 to 3,823 ticks. With the fix passes 3 of 3, away and
  digging after 260 to 292 ticks.
- **The goal's tunnelling classes with the fix**, alone (`NativePortalCampaignGameTests`, `NativeAtlasGameTests`,
  `NativeFloodedShaftGameTests`, `NativeLessonsGameTests`, `ReplayGameTests`, `NativeMiningGameTests`,
  `NativeBranchMineGameTests`): 115 of 116. The one failure was the walk back up when its pickaxe breaks ("Well down
  the staircase when it broke"), open since CI 298 and suite runs 36 and 37. Its staircase is dug by `digDown`, which
  this change leaves alone.

## E-40, rung a, iteration 1: the ten seeds of `e9d33c0`, and CI on #14 — 4 November 2026 (`claude/e40-ladder-2-1104`)

- **The evaluation, `e40a1-e9d33c0`:** ten seeds, earned, nothing else on the cores. Iron pickaxe within the first game
  hour on 10 of 10 (median 16.75 minutes [11.9 to 36.7]), against 9 of 10 on `f25c4ax-84b331c`. Stuck time under a tenth
  of the run on 1 of 10, as before. Stuck spells 9.5 [1 to 61], against 15.5 [4 to 22]. Every range overlaps, so no
  clear difference by the convention; the earlier build was measured at the slower pace F-26a removed.
  [Summary](evidence/eval/e40a1-e9d33c0/summary.md), [comparison](evidence/eval/compare-e40a1.md), [deaths](evidence/eval/e40a1-e9d33c0/deaths.md),
  [E-40](evidence/E-40.md) for the spells by place and cause.
- **Its first try was lost:** the container was reclaimed while the session was idle, five minutes after it started,
  and both servers died at 24,000 ticks. Run again from the start; the two seeds of the lost try are not counted.
- **CI on #14, head `e9d33c0`:**
  - the pull-request run's build passed, 532 of 532;
  - the push run's build: 528 of 532. Open before: the hungry climb's hunt, the pasture's doorway pair, and a
    librarian bring from the family that fails in the mix. New: the wait carried over its period's end
    (`NativeAccountingGameTests`), cancelled at 05:26:50.03 against the period's end at 05:26:50. A permit is sized in
    whole milliseconds of wall time and timed with `nanoTime`, so it can lapse up to a millisecond before the wall-clock
    end; on a tick in that gap `holdOverPeriodEnd` declines to hold. A race in F-11g's hold, not in F-26a's hand-backs,
    which move neither clock. A patch is proposed on #14; it is not made here;
  - that build's one re-run: 531 of 532, the accounting fixture passing. The one failure was the cabin built on its
    second go (`NativeBaseGameTests`), open since full run 22.
  - Merged as `79f2a3e`.

## E-40, rung a: the first three fixes (F-25c4az, F-25c4ba, F-26a) — 4 November 2026 (`claude/e40-ladder-1104`)

From the stuck spells recorded on the ten seeds of main (`f25c4ax-84b331c`, E-40's starting build): 144 spells. 45
were branch mines for iron, 21 swims to dry ground, and 11 desert walks home for sticks. [E-40](evidence/E-40.md).

- **F-25c4az, walks that kept ending in deep water** (505). On main's code the atlas fixture fails 3 of 3, back toward
  the ore 120 to 122 times. With the fix it passes 3 of 3 after 3 walks back. The water fixtures pass 110 of 110, the
  atlas fixtures 4 of 4 three times. [Evidence](evidence/F-25c4az.md).
- **F-25c4ba, the iron pickaxe's sticks made into a spare** (31102026). The planner case fails on main's code and
  passes with the fix. `dev.kindred.core.survival.*` 116 of 116; `NativePortalCampaignGameTests` with
  `NativeAtlasGameTests` 99 of 99. [Evidence](evidence/F-25c4ba.md).
- **F-26a, work handed back to the server thread waited on vanilla's queue.** The branch mines were not
  where the spells came from. A step took about 100 ticks in the evaluation against 42 off a sprint. On a sprinting
  server, vanilla runs a task queued from another thread only once it is more than three ticks old, and every task
  waited on two to four such hand-backs. The new fixture mines fresh stone on a sprinting server. On `f0258b6` it
  fails 3 of 3, a stuck spell after 55, 72 and 73 blocks, about 104 ticks a block. With the fix it passes 3 of 3, 160
  blocks in 6,772 to 6,802 ticks. Every evaluation before this fix measured the players at the slower pace, so
  comparisons across it compare the pace as well as the play. [Evidence](evidence/F-26a.md).
- **The full native suite with F-26a, nothing else on the cores:** 529 of 532 in 50 minutes. Compared with the open
  list:
  - failed, open before: the Nether portal restart (`NativeNetherGameTests`, "Return portal preserves expected 8:1
    linked region"), and the hungry climb's hunt (`NativePortalCampaignGameTests`, "It found a cow and has its beef"):
    its strikes land on the cow with no effect, as on #11's CI;
  - failed, new: F-25c4az's own fixture, its field laid 76 blocks past an empty structure over the tests beside it; it
    went for another test's log. Moved into a wide structure of its own (and given the habit of leaving caves alone, as
    its causeway is a cave floor there): without the fix 2 of 3 fail, with it 3 of 3 pass. Alone before the move, on
    the suite's code, 4 of 4 three times.
- **The thinking budget, ruled out:** a 40-game-minute run on 8675309 with the evaluation's new report gave each
  player's goal its slice every 5 ticks, 170 µs a slice, about 20 refused for time in each ten minutes.
- **Build:** `bash ./gradlew build` with F-26a: 929 JUnit tests, none failing, 6 skipped.
- Environment: Linux x64 cloud container (4 cores), OpenJDK 21. Classes run alone with the gametest entrypoints narrowed
  (not committed).

## Out of its own flooded shaft (F-25c4ax) — 3 November 2026 (`claude/flooded-shaft-1103`)

The water livelock of the last two evaluations (8675309 on `e25a-7c8febf`, 830 walks "to the wall" in 19 minutes; 404
and 505 on `social-8537a03`). [Evidence](evidence/F-25c4ax.md).

- **The cause, from the 8675309 log:** climbing for food, its stair dug up into a lake's floor. The sand came down the
  shaft and the lake after it. In its flooded pocket the one way up through the water was a block high: rock over the
  pocket's top cell, the sand in the shaft's bottom cell. No route found any way out.
- **The fix:** head under, rock above, it breaks the first solid block over the way through the water to air, then
  swims up as before.
- **Native:** the new fixture stages that pocket, shaft, sand and lake. On main's code it fails 3 of 3: it drowns in the
  pocket. With the fix it passes 5 of 5, ashore within 2 seconds of the block breaking. Three earlier stagings (the
  pocket open to the lake, the lake's sides sheer, the lake left to pour into a dry pocket) did not reproduce it on
  main's code and were not kept.
- **The water fixtures** (the goal's class, the replays, survival, boats): 110 of 110 on main's code with the fix. On
  top of `36b4b49`, 109 of 110: the hungry-up fixture's hunt, where the rule never fired; the class alone then passed
  95 of 95 twice.
- Environment: Linux x64 cloud container, OpenJDK 21. Classes run alone with the gametest entrypoints narrowed (not
  committed).

## CI on #12: a trading hall short of its beds' wool, and two fixtures that stopped the server (E-45d, E-08g) — 3 November 2026 (`claude/hollow-1103`)

Both builds of #12 failed, each on something the change did not cause. [E-45d](evidence/E-45d.md), [E-08g](evidence/E-08g.md).

- **The push build** (528 game tests, 1 failed): the trading hall's beds. All nine sheep were shorn and the hall still
  ended "built but for 3 white bed". The fixture had passed in the 15 saved CI logs before it, and locally the build
  took 4 to 7 of the 9 sheep, where 3 to 5 should do.
  - The cause: each drop of wool is let go after six tries, and the tries were counted each time the plan was asked
    for its next step. The routine goals ask every 5 ticks while a step runs, so one second's wait for a drop to land
    counted six, and a drop that came down out of reach was let lie for good. A try is now counted when its wait or
    walk ends.
  - **Native:** a new fixture, a bed to build with its third wool beside the player and not to be picked up for four
    seconds (staged), fails 3 of 3 before the fix: it goes looking for sheep with the wool beside it. The beds
    fixture now also counts the drops from an earlier sheep still lying when the beds are made. Before the fix it
    fails 2 of 3 (4 drops and 1 drop left lying; the third run none). With the fix: both pass 3 of 3, and the build and trading-hall classes together 8 of 8 in each of three runs.
- **The PR build** stopped the whole game test server: the bunker fixture's progress line read the player after the
  fixture's own stop had taken its body away, its dig having run out of time on CI. The line is now safe, and so is
  the beds fixture's last step, which crashed the same way in the runs before the fix. Locally the bunker passes as
  before, 2 of 2 on main and 2 of 2 on #12 earlier.
- **E-08g:** its climb out of a hollow is now never from within the build's own box: a hideout's room dug below its
  floor is the build, not a hollow beside it. The bunker, build and trading-hall classes: 8 of 8.
- **CI on `25dde40`:** the PR build 528 of 529, its one failure the Nether portal restart (open, as before). The push
  build 526 of 529:
  - Two copies of the drowning replay `echo-50149` were never made ("Creation area is no longer available"), as in
    CI 305 before.
  - The new drop fixture failed on its own staging ("The wool lying"): the wool lay over the edge of the player's
    chunk, in one that did not tick. The player and the wool now stand mid-chunk; 3 of 3 with the fix, and it still
    fails on main's code.
- Environment: Linux x64 cloud container, OpenJDK 21. Classes run alone with the gametest entrypoints narrowed (not
  committed).

## Up out of a hollow beside the build (E-08g) — 3 November 2026 (`claude/hollow-1103`)

The last 3 of the 17 roof-reach stops in the saved CI logs (E-08f): a player below the build's floor in a hollow beside
it ("expanded 6000, standing true"). Code on `abe0c20`. [Evidence](evidence/E-08g.md).

- **The fix:** blocked below the floor, a walk round failed, it climbs out first (a route up, or the campaign's climb
  out), on blocks the build does not take before those it does.
- **Native:** the new fixture, a wall's last top block twelve blocks off a closed pit three deep beside its near end:
  on main's code fails 3 of 3 ("stopped, 8 steps failed one after another"); with the fix passes 3 of 3, up dirt stairs
  and a scaffold, 54 of 54. A first version of the fix climbed out on the wall's last cobblestone and went off for more;
  the climb now spends what the build does not take first. A first version of the fixture (a single column four
  blocks off the pit) passed on main's code too, a scaffold from the pit reaching it, and was not kept.
- **Build classes with the fix** (seed builds, compounds, houses, base, life first, build needs): 22 of 22, no build
  stopped.
- Environment: Linux x64 cloud container, OpenJDK 21. Single classes run with the gametest entrypoints narrowed (not
  committed).

## Ten seeds of main with E-08f and E-25a (`e25a-7c8febf`) — 3 November 2026

The jar `run.py` built from `7c8febf` (main after #11 is the same tree with a merge commit): three starters, the nether
goal, 144,000 ticks, strategist and voice off, two servers at a time, 14:17 to about 18:12, nothing else on the cores
but reading finished seeds' logs (CI ran remotely). All ten complete and earned.
[Summary](evidence/eval/e25a-7c8febf/summary.md); [against `social-8537a03`](evidence/eval/compare-e25a.md).

- **Against the last build's ten seeds, no measure differs clearly** (every range overlaps):
  - the team's furthest stage 4.0 [3 to 6] against 5.5 [2 to 6];
  - deaths a game hour 1.5 [0.0 to 4.0] against 1.25 [0.0 to 3.0];
  - stuck game minutes 36.0 [24 to 147] against 42.0 [12 to 84];
  - the iron pickaxe on 10 of 10 seeds against 9;
  - obsidian on 5 against 7, and a portal lit on 1 against 5. The comparison before this one went 1 to 5 the other way;
    a lit portal swings this much from build to build on these seeds.
- **F-25c4av in the open:** on 20261030, where the last build walked to its crafting table 928 times, 2 walks. Nobody
  died there this time, so the case behind it (back at spawn with nothing, a stone pickaxe planned with no stone) did not
  come up; why the plan asked for one then is still open.
- **F-25c4aw in the open:** a walk out to look for logs ended once a log was in view 17 times, on 7 of the 10 seeds.
  Of four looked at, two walked to the log and chopped it, one found no route to its trunk's foot and explored on, and
  one went after rabbits instead.
- **E-08f:** no build in this scenario (the nether goal builds none), so nothing of it to see here; CI's three suites
  on the two merges had no build stopped.
- **E-25a:** no lines between AI players on any seed, as in the last build; a meeting noted with nobody to hear on 0
  to 2 per seed.
- **Found, open (as before):** a player under water whose walks out found no route, again and again:
  - Kindred on 8675309, "Climb out of the water: to the wall", 830 walks in 19 minutes (the run's worst repeat, 829);
  - Kindred on 505, "Get out of the water: to dry ground", tried elsewhere 35 times, at stone tools all run.
  - The last build had the same on 505 (891 walks).
- **Found, open:** the desert seed 31102026 again left one player with nothing (Kindred, two deaths); the last build left
  Echo so there.

## Friendship shapes tone and the player's own choices (E-25a) — 3 November 2026 (`claude/friendship-tone-1103`)

Code on `8184b1b`. [Evidence](evidence/E-25a.md).

- **Pure:** `WarmthTest`, 5 cases (the bands; a friend's hello; cool, no talk started and a word for an answer; spare
  shared but with a wary one; outings); the social and outing packages 51 of 51.
- **Native:** the new fixture, two players cool with each other meeting after ten minutes apart (staged: a blow each way
  in the friendship records, nobody struck; the ten minutes): on main's code fails 3 of 3, the two talking ("Nothing
  said: [Sol: How's it going, Echo?, Echo: I'm idle.]"); with E-25a, `NativeConversationGameTests` 5 of 5 in each of
  three runs. The other social classes together (outings, initiative, gifts, chat asks, expression, trust, voice, peer
  ledger, attention, `SocialGameTests`): 50 of 50.
- Environment: Linux x64 cloud container, OpenJDK 21. Single classes run with the gametest entrypoints narrowed (not
  committed).

## The roof-reach stops: hemmed in by its own scaffolding (E-08f) — 3 November 2026 (`claude/roof-reach-1103`)

The most common red in CI, a build stopped "8 steps failed one after another", each a walk with "no walkable route" (#82's
family). Code on `9627fa8`. [Evidence](evidence/E-08f.md).

- **The stops, from the navigator's own notes** over the 17 in the saved CI logs (runs 223, 298, 305, 309, 313 and 9):
  - 8 hemmed in, the navigator able to reach only the cell it stood in (a seed cabin's last slab, a spruce cabin's
    stairs) or 27 to 36 cells (the keep). Coming down a column, a walk planned while it was still dropping onto the next
    block set off from that block's top and left the rest standing: 169 of 726 walks to a column's foot in run 9 set off
    from above the floor. Such stubs round a cell beside a wall shut it in.
  - 4 started from the wrong cell: at a column's edge with its middle over the open side, the search began from what
    stood beside it there ("standing false").
  - 3 below the floor in a hollow beside the build: not covered, open.
- **The fix:** landed on its scaffold before it plans on down it; its own scaffolding in reach taken down before a block
  is called out of reach; a walk from a block's edge started on the block it rests on, or where its middle is when that
  is already the goal.
- **Pure:** the new planner case fails before ("No way to reach minecraft:cobblestone at Pos[x=8, y=7, z=0]") and passes
  after; `./gradlew :companion-core:test` 751 of 751.
- **Native:**
  - The new edge fixture, `aWalkFromTheEdgeOfABlockStartsOnTheBlockItRestsOn`: on main's code fails 3 of 3 ("No route
    from … (expanded 6000, standing false)"); with the fix passes 3 of 3.
  - The build classes (seed builds, compounds, houses, base, build), on main's code and with the fix: 18 of 18 both
    times. Walks to a column's foot from above the floor, 84 of 365 and 33 of 419; walks hemmed in or from the wrong
    cell, 11 and 0; builds stopped, 1 and 0.
  - Eight walking classes together (movement, paths, falls, gathering, deliveries, team share, bringing, life first): 33
    of 36 with the fix and on main's code alike; the same three librarian fixtures fail in that mix both times ("No rail
    line from the librarian to its cell"), and pass 7 of 7 alone with the fix.
- Environment: Linux x64 cloud container, OpenJDK 21. Single classes run with the gametest entrypoints narrowed (not
  committed).

## The three open failures: the tree in water (F-25c4aw), deliveries' tosses (E-22b), the lava cast (diagnosed, open) — 3 November 2026 (`claude/fixtures-1103`)

The owner's ask: take care of the three failures the last CI runs left, the tree standing in water, the portal cast from
lava, and a delivery whose AI receiver did not pick up what was tossed. Single fixtures were run from a scratch class that
calls them (not committed) or with their class alone.

- **The tree standing in water (F-25c4aw).**
  - The full suite's trace on `e732618`:
    1. The player's first step was "Explore west for logs", before its look about had reached the stump.
    2. The next plan named the stump, but the walk already under way ran its 28 blocks, off the fixture's ground and two
       blocks down.
    3. From there the stump had "No walkable route".
  - The look about reads a few chunk sections a tick, and a test world full of other fixtures' logs and ore is slower to
    sweep. That is why the fixture passed alone.
  - The fix ends a walk out to look for logs once a log the goal would gather is known.
  - New fixture, `aTreeThatComesIntoViewOnItsWayOutToLookEndsTheWalk`:
    - on main's code: fails 3 of 3, 25 blocks out against 0, 0 and 21 when the tree was first known;
    - with the fix: passes 5 of 5, known at 0 or 19 to 20 blocks out, at most 1 further.
  - The tree-in-water fixture alone with the fix: 5 of 5.
  - `NativePortalCampaignGameTests` alone with the fix: 95 of 97.
    - One failure was the new fixture's first measure (distance in any direction, so going back for the tree counted as
      going out); it now measures along the heading.
    - The other, `badlyHurtAndCorneredByAZombieItFightsItRatherThanBreakEachFightOff` ("The zombie still stands"), passed
      3 of 3 alone on main's code and 5 of 5 with the fix.
- **Deliveries' tosses (E-22b).**
  - The toss looked its stack up by a thrower a plain drop never has, so the aim was never applied. Every toss flew where
    the thrower faced.
  - New fixture, `aTossLandsAtTheFeetOfWhoeverItIsForWhicheverWayTheThrowerFaces`:
    - on main's code: fails 3 of 3, 6.2 blocks from its owner;
    - aimed at the feet: 0.8 short (5 of 5 passing), then 0.1 once the carry was measured.
  - Aimed exactly at the feet, `NativeTeamShareGameTests`' hand-over failed 3 of 3, where it had passed 3 of 3 without the
    change. Mason, walked up close, picked its pieces straight back up.
  - The toss now lands 0.6 past the receiver and at least 1.6 from the thrower:
    - team share: 3 of 3 in each of three runs;
    - the fixture: 0.7 from its owner;
    - `NativeDeliveryGameTests`: 3 of 3 in each of five runs (on main's code: 3, 3, 1 of 3);
    - every class that tosses together (asks, initiative, trust, team share, chat asks, deliveries, gifts): 36 of 36 in
      each of two runs.
- **The portal cast from lava (`goalMakesObsidianFromLavaWithPouredWaterAndRecoversTheWater`), diagnosed, not fixed.**
  - CI's log for run 41499300275 shows:
    - the obsidian mined from the shore, its drop fallen into the hole a block below under the poured water;
    - "Wait for the drop to settle", the water taken back, and then "Make and mine obsidian (0/10)";
    - branch mining for lava, never back for the drop.
  - The same sequence happened alone once, in a scratch run without the candidate fix below.
  - Ten copies side by side, three runs each way:
    - without a candidate fix: 30 of 30;
    - with it (the wait for a drop restarted when the player takes its water back): 29 of 30.
  - In that one failure the drop was waited for and planned for ("Pick up obsidian"), and still not picked up. Copies side
    by side also saw each other's obsidian.
  - The candidate fix showed no difference and was not kept. Two other staged fixtures did not reproduce the failure: in
    one the running water pushed the player into the hole, where it took the drop; in the other the walk into the water was
    refused. Open, about one run in thirty to forty.
- Build and full native suite on `373bb90`: on `373bb90`, `./gradlew build` green: 922 JUnit tests, 916 passed, 6 skipped. The full native suite: 522 of 525 in 57 minutes. The tree standing in water and the lava cast both passed. The three failures:
  - **`NativeDeliveryGameTests.stoppedPartWayAndResumedItHandsOverNoMoreThanAskedFor`, Wren left holding nothing again.**
    - Its coordinates show why: Wren stood on its chunk's last column, and the stack, now aimed, came to rest 0.6 past it, over the line.
    - The test server ticks only the chunks its players and the test's structure stand in, so there the stack's pickup delay never ran out.
    - A server with a simulation distance ticks the chunks round its players. The fixture now keeps its field's chunks simulated (`FixtureGround.simulated`) and says so (`40b4412`).
    - Landing short of the receiver instead was tried: the team hand-over failed 2 of 2, the stack in Mason's reach as it stepped on. So the toss still lands just past the receiver.
    - After: every class that tosses, 36 of 36 in each of two runs; the deliveries alone, 3 of 3 in each of three runs.
  - **`NativeLifeFirstGameTests.atNightItLeavesItsBuildForItsOwnBedThenBuildsOnInTheMorning`** ("The hut under way: 0"): it failed before in a full suite ("Its body"); open.
  - **The pasture's cattle (`NativeCompoundGameTests`, a cow brought back into the pen):** open before.

## Gifts, friendship and outings (E-21a, E-22a, E-24a, E-27a); nothing to do at a table without the makings (F-25c4av) — 2 November 2026 (`claude/next-deps-1102`)

- Build: `./gradlew build` green on `e732618`: 922 JUnit tests, 916 passed, 6 skipped, 0 failures. Six are new:
  `RapportAndGiftsTest` 3 and `outing.OutingTest` 3, all passing at first. The commit after it changes a comment in
  `GiftPolicy` and the docs only.
- E-18b and E-50a's own commit, `a875512`, alone: `./gradlew build` green, 916 JUnit tests, 910 passed, 6 skipped. Its
  full native suite, chained after that build, was stopped before it started: one suite runs on this branch instead,
  which holds that commit.
- CI for that commit:
  - The run for `a875512` was cut off at the build job's 60-minute limit, with the native suite about 93% through.
  - With the limit raised to 90 (`6a31725`), the run on the pull request
    ([Mathew-O/Kindred-MC#7](https://github.com/Mathew-O/Kindred-MC/pull/7), merged) passed every JUnit suite and 517 of
    518 native tests in 43.5 minutes. The one failure was the tree standing in water.
- `NativeCraftHelperGameTests` (F-25c4av), with `PortalRunCampaign` as at `a875512`: fails, "No planks: nothing to do for
  sticks, not Optional[Walk to the crafting table]". With the fix: 1 of 1 in each of three runs alone.
- `NativeGiftGameTests` (E-21a, E-22a, E-24a), alone, while it was being finished:
  - First run: the left toss's fixture hung. It slept six seconds of real time in a step retried each tick while waiting
    for a deadline counted in ticks, so the deadline came after about ten minutes. Fixed in the fixture: it retries
    without sleeping.
  - Next run: 2 of 3. The iron offer was never made: the fixture said "I need iron" before Echo's ledger was read at
    start, so the claim was not noted. The fixture now waits for the read, as the ledger's own fixtures do.
  - Then 3 of 3.
- `NativeOutingGameTests` (E-27a), alone, while it was being finished:
  - First run: the outing was dropped after six seconds, its invitation never heard. `Outings` dated its lines with the wall clock, but the
    social lane runs on the runtime's monotonic clock, so the line was due years ahead. Fixed in `Outings`.
  - Second run: invited, "I'm in" heard, set off, but no walk. The walk was dispatched directly and waited for an idle
    runner, which Echo's own decision loop kept busy with two-second waits. The run also showed the GameTest server
    running about 170 ticks a second: its 3,000-tick limit was 18 seconds. When the test timed out the fixture read a
    null player and crashed the server; the fixture now guards that.
  - Fixed in the runtime: each leg is a candidate in the player's decision loop, beside the attention pause.
  - Third run: there and back, friendship +5, but "Here we are" unheard. The line was still being typed when Echo, after
    a 60-tick stay, walked out of earshot, and lines are checked for earshot as they are delivered. The fixture now holds
    the stay until the arrival is heard, then ends it, and says so.
  - Then 1 of 1.
- The three new classes together on the final code: 5 of 5 in each of three runs. With the eleven social classes: 60 of
  60.
- The full native suite on `e732618`: 519 of 523 in 55 minutes, nothing else on the cores. Each of the four failures was seen before, and none touches the new code: no outing, offer, gift or "cannot make" line appears in the suite outside the new fixtures.
  - The tree standing in water: F-25c4as's fixture, failing in full suites since #6 and passing alone; open.
  - The Nether portal-restart fixture: "No walk back into the portal admitted", as in CI 338.
  - Two builds left with roof stairs unplaced, #82's kind (suite runs 41 and 44): the walled keep (27 blocks) and the base cabin (4 blocks).
  Rechecked alone:
  - `NativeCompoundGameTests` and `NativeBaseGameTests` together with the Nether class: the keep and the base cabin both passed.
  - The Nether portal-restart fixture fails alone too, on this branch (2 of 4 runs) and on main's code without it (`6a31725`, 1 of 3).
    - Its messages: "No walk back into the portal admitted", or "Return portal preserves expected 8:1 linked region".
    - No outing, offer or gift line in any of those runs.
    - It is intermittent on main, as in CI 338, and open.
- CI on [Mathew-O/Kindred-MC#8](https://github.com/Mathew-O/Kindred-MC/pull/8) at `4e74b3d` (run 41499300275): every
  JUnit suite passed. Native: 520 of 523 in 48 minutes. None of the three failures is this branch's:
  - the tree standing in water, open;
  - the portal cast from a lava pool with its water taken back (`goalMakesObsidianFromLavaWithPouredWaterAndRecoversTheWater`),
    intermittent since suite run 17;
  - `NativeDeliveryGameTests.stoppedPartWayAndResumedItHandsOverNoMoreThanAskedFor`.
- The delivery class alone, three runs on each side:
  - On main's code (`6a31725`): 3, 3, then 1 of 3. In the third run, that fixture and the iron one failed with Wren, the AI
    receiver, holding nothing.
  - On this branch: 2, 3 and 3 of 3. The one failure was the named sword, handed over and never picked up by Wren.
  - The toss in all of them is the same recorded toss. This branch only watches a toss afterwards, reading the receiver's
    `picked_up` count, and changes nothing about the throw or the pickup.
  - Open: an AI receiver sometimes does not pick up what is tossed to it.
- Not run: a live session with people, and an evaluation of this build on the ten seeds (F-25c4av stays open for it).

## The rough stuff and how each player types (E-18b); the voice phrases what it knows of others (E-50a) — 2 November 2026 (`claude/expression-1102`)

- Merged first (the owner's "make sure everything is merged"): `claude/living-together-1101` as
  [Mathew-O/Kindred-MC#5](https://github.com/Mathew-O/Kindred-MC/pull/5); then `claude/modest-faraday-r3spro`,
  `codex/ci-validation-evidence` and both world-design branches (their persistence integration held back at `98ce3b8`)
  as [Mathew-O/Kindred-MC#6](https://github.com/Mathew-O/Kindred-MC/pull/6). On that merge (`6b58ffc`): `./gradlew build`
  908 JUnit tests, 902 passed, 6 skipped; `:kindred-world-design:check` 29 pure scenarios; the full native suite 511 of
  514 locally (the tree standing in water, the lake librarian, the hungry search for animals) and 512 of 514 in CI 338
  (the tree standing in water, the Nether portal-restart fixture). The tree standing in water is new with the merge:
  it passed in both full suites before it and passes 3 of 3 alone on it; cause not found (open). The rest were open
  before.
- `:companion-core:test` and `:companion-model:test`: 793 tests, 6 skipped, 0 failures (`RoughTalkTest` 6, the model's
  line +1). `:companion-persistence:test`: 50 of 50 (+1), after two faults of this change found by it: a semicolon in
  the V11 migration's comment split it at its statement boundary (49 of 50 failed), and the new test changed a profile
  twice before one save.
- `NativeRoughTalkGameTests` alone, three runs: 4 of 4 each. `NativePeerLedgerGameTests` alone, three runs, its teammate
  fixture changed to the owner's decision (the voice phrases a question about someone; the ledger's words when it does
  not): 3 of 3 each. The ten social classes and the new one together: 55 of 55.

## Final validation of living together — 2 November 2026 (`claude/living-together-1101`)

- Build: `bash ./gradlew build` green on `8537a03`, the final code: 882 JUnit tests, 876 passed, 6 skipped, 0 failures
  (36 more than the 846 of `main`).
- Each new GameTest class alone, three runs or more on its final code, every run passing (in each feature's section
  below): `NativeExpressionGameTests` 3 of 3, `NativePeerLedgerGameTests` 3 of 3, `NativeChatAskGameTests` 8 of 8,
  `NativeInitiativeGameTests` 5 of 5, `NativeConversationGameTests` 4 of 4. The ten social classes together, 51 of 51.
- The full native suite on `8537a03`, nothing else on the cores: 503 of 504 in 50 minutes. Compared with the open list:
  - failed, open before: the base repair (`NativeBaseRepairGameTests`), "stopped, 8 steps failed one after another (last:
    No way to reach minecraft:oak_stairs ...: No walkable route ...)", its roof stairs out of reach: #82's family, as in
    full run 41 and the second-night fixture on `77ddbb4`. This track changed no building, route or campaign code;
  - passed this time, each open before: the keep's roof stairs (`NativeCompoundGameTests`), the lake librarian
    (`NativeBringGameTests`), the ruined portal's chest (`NativeLootGameTests`), the trip's wood (F-25c4i), the hungry
    search for animals (F-25c4ab), the cabin with its furniture, the night and its own bed, and the walk back up when
    its pickaxe breaks;
  - every social class passed in it (`SocialGameTests`, `NativeVoiceGameTests`, `NativeAskGameTests`,
    `NativeMatchGameTests`, `MannerismGameTests` and the five new).
- Ten seeds of the final build (`social-8537a03`: the jar `./gradlew build` made from `8537a03`), three starters, the
  nether goal, 144,000 ticks, strategist and voice off, `KINDRED_CHATTER` unset (four lines a minute), two servers at a
  time, 04:40 to 07:32, nothing else on the cores but a copy of the players' ledgers once a minute and a few searches of
  finished seeds' logs. All ten complete and earned. [Summary](evidence/eval/social-8537a03/summary.md).
  - The social lanes: 0 lines a game minute on every seed; 0 lines between AI players, 0 said first to people (an
    evaluation run has none), 1 meeting noted with nobody to hear (seed 606, Kindred and Echo, "what you were doing");
    model tokens 0 on every seed. The players were in sight of each other (eight blocks, a clear line) in their first
    3,800 ticks (about three game minutes) and then, by the ledgers kept, once more on three of the nine seeds copied
    (20261030, 606 and 707; 8675309 had ended before the copying began). Only 606's became a meeting; the other two were
    not looked into.
  - Against the next levers' final build on the same seeds ([comparison](evidence/eval/compare-social.md)), no measure
    differs clearly: the team's furthest stage 5.5 [2 to 6] against 4.0 [2 to 6], deaths a game hour 1.25 [0.0 to 3.0]
    against 1.75 [0.0 to 4.5], stuck game minutes 42.0 [12 to 84] against 42.0 [12 to 99]; a portal lit on 5 seeds
    against 1. This track changed no goal, route or campaign code.
  - Found, open: on 20261030 Kindred, killed by a warden at Y −49 and back at the world's spawn on a mountain with
    nothing, cut logs, made sticks and a crafting table, placed it, and then walked to it 927 times in the run's last 19
    game minutes: the goal's own step "Craft stone pickaxe" without the stone it needs, given out by the craft helper as
    "Walk to the crafting table", which ends at once (`PortalRunCampaign.craft`, the hand-over loop's cause). So the
    goal does ask the helper for a recipe it has not the makings of, and the two-line fix proposed for the hand-over
    would leave this step with nothing to do: the step wants its stone first, or to be passed over, not a walk.

## Conversations between AI players (E-51) — 2 November 2026 (`claude/living-together-1101`)

- Build: `./gradlew build` green on the commit that adds this section: 882 JUnit tests, 6 skipped, 0 failures (876
  passed; 4 new: `ConversationTest`, 3 of 4 at first, a tie putting a playful callback after the news).
- `NativeConversationGameTests` alone (the gametest entrypoints narrowed for each run and restored after): 4 of 4 at first,
  but three players said only 3 lines in five minutes: a meeting the chatter budget refused still marked its topic
  spoken. Fixed; then 16 lines (at most 20), and 4 of 4 in each of three runs on the final code.
- The ten social classes together on the final code: 51 of 51.
- `tools/eval/score.py` now counts, per seed, the lines between AI players said, the lines said first to people and the
  meetings noted with nobody to hear, and the lines a game minute.

## Speaking first, within an attention budget (E-53) — 2 November 2026 (`claude/living-together-1101`)

- Build: `./gradlew build` green on the commit that adds this section: 878 JUnit tests, 6 skipped, 0 failures (872
  passed; 4 new: `InitiativeTest`).
- `NativeInitiativeGameTests` alone (the gametest entrypoints narrowed for each run and restored after): 3 of 5 at first,
  its two counting fixtures counting lines by name when every mock player has the same one (now by id); then 5 of 5 in
  each of three runs on the final code. Ten minutes idle together, counted: 5 lines to the one who answers, 3 to the one
  who never does.
- The nine social classes together on the final code: 47 of 47. `NativePeerLedgerGameTests`' teammate fixture now turns
  Sol's remarks off, since a player may now ask people for what it needs; its check that nothing is said of Sol's needs
  is unchanged.
- Not run for this change: the full native suite and the ten seeds, which come at the end of the social track.

## Play by asking (E-52) — 2 November 2026 (`claude/living-together-1101`)

- Build: `./gradlew build` green on the commit that adds this section: 874 JUnit tests, 6 skipped, 0 failures (868
  passed; 7 new: `IntentGrammarTest`).
- `NativeChatAskGameTests` alone (the gametest entrypoints narrowed for each run and restored after): 8 of 8 in each of
  three runs; after the changes below, 8 of 8 in each of three more on the final code.
- The eight social classes together: 41 of 42 at first, `NativeAskGameTests.aBystandersAskIsRefusedAndNothingIsDone`
  failing because the new local fallback read "come here" after the stub voice had declined a bystander's ask, saying
  "Coming." before the refusal; the fallback now reads E-20b's four only with no model at all and never answers "Coming."
  to someone who may not command the player. Then 41 of 42 with `NativeChatAskGameTests` taking an ambient greeting for
  a reply (the fixtures now turn ambient remarks off, as the voice fixtures do). Then 42 of 42 on the final code
  (`NativeChatAskGameTests` 8, `NativePeerLedgerGameTests` 3, `NativeExpressionGameTests` 3, `SocialGameTests` 6,
  `NativeVoiceGameTests` 9, `NativeAskGameTests` 6, `NativeMatchGameTests` 3, `MannerismGameTests` 4).
- Not run for this change: the full native suite and the ten seeds, which come at the end of the social track.

## What each player knows of the others (E-50) — 2 November 2026 (`claude/living-together-1101`)

- Build: `./gradlew build` green on the commit that adds this section: 867 JUnit tests, 6 skipped, 0 failures (861
  passed; 13 new: `PeerLedgerTest` 9, `ClaimsTest` 4).
- `NativePeerLedgerGameTests` alone (the gametest entrypoints narrowed for each run and restored after): 1 of 3 at first,
  the two fixtures needing a teammate's update failing (`PeerRadio`'s interval began at `Long.MIN_VALUE`, and `now` minus
  that overflows, so no update was ever sent); then 2 of 3 in five runs, the restart fixture failing twice on its own faults
  (it spoke before Echo's ledger was read; it compared a note made in the stop's own tick with `<`) and three times on
  `memory forget`, which refused every native player. With those fixed, three runs at 3 of 3; after the restart fixture's
  failure message alone was shortened, three more on the final code, 3 of 3 each.
- The seven social classes together, on the final code: 34 of 34 (`NativePeerLedgerGameTests` 3,
  `NativeExpressionGameTests` 3, `SocialGameTests` 6, `NativeVoiceGameTests` 9, `NativeAskGameTests` 6,
  `NativeMatchGameTests` 3, `MannerismGameTests` 4).
- Not run for this change: the full native suite and the ten seeds, which come at the end of the social track.

## Expression presets and a person's own preferences (E-18a, E-19a) — 2 November 2026 (`claude/living-together-1101`)

- Build: `./gradlew build` green on the commit that adds this section: 854 JUnit tests, 6 skipped, 0 failures (848
  passed; 8 new: `ExpressionTest` 6, the store's preset and preferences round trip, the prompt's manner line). The
  older-schema emulations in `SqliteCompanionStoreTest` and `NativePlayerStoreTest` now go back past V10 too; before that
  change five of them failed on V10's re-added column and table, as an emulation that leaves a later schema's parts in
  place must.
- `NativeExpressionGameTests` alone, three runs (the gametest entrypoints narrowed for each and restored after): 3 of 3,
  3 of 3, 3 of 3 (28 and 27 seconds for the last two).
- `SocialGameTests`, `NativeVoiceGameTests`, `NativeAskGameTests` and `NativeMatchGameTests` together: 24 of 24 (6, 9, 6
  and 3). `MannerismGameTests`, which also builds the social lane: 4 of 4.
- Not run for this change: the full native suite and the ten seeds, which come at the end of the social track.

## Final validation of the next levers — 1 November 2026 (`claude/loose-ends-1029`)

- Build: `./gradlew build` green on `f1a15b6`, the final code: 846 JUnit tests, 6 skipped, 0 failures.
- Each new GameTest class alone, three runs each on `2e93546`, every run passing: `NativeEvalGameTests` 2 of 2,
  `ReplayGameTests` 4 of 4, `NativeLessonsGameTests` 4 of 4, `NativeAtlasGameTests` 3 of 3, `NativeRescueGameTests` 7 of
  7, `NativeWatchGameTests` 3 of 3, `NativeTrustGameTests` 7 of 7, `NativeFurnaceWaitGameTests` 1 of 1,
  `NativeCustomsGameTests` 1 of 1. `f1a15b6` changed only the rescue's fence and instructions after that, and
  `NativeRescueGameTests` ran three times again on it, 8 of 8 each. The gametest entrypoints were narrowed for each run
  and restored after.
- The testkit demos on `4d67c9c`: `:companion-testkit:run` and `:companion-testkit:runPersonalityDemo` passed. Their
  modules (core, scheduler, persistence) have not changed since.
- The full native suite on `9e5400d` (the code of `f1a15b6`, with only an evaluation summary after it), nothing else on
  the cores: 476 of 481 in 56.2 minutes. Compared with the open list:
  - still failing, open before: the keep's roof stairs (`NativeCompoundGameTests`, #82's family, five stairs not
    placed); the lake librarian (`NativeBringGameTests`, "I ran out of blocks to bridge the water for the librarian");
    the ruined portal's chest (`NativeLootGameTests`, its first step to a "cave" before its first full look, as in CI
    316 and at `77ddbb4`);
  - this branch's own fixtures, each seen failing before (CI 292; a class run on `bb620ba` and on 31 October):
    - the trip's wood (F-25c4i), "in planks: 3". Its goal's first look, before its first full sweep had seen the
      trees, chose the first cobblestone, since the planner packs the trip's wood only once a tree is known; the next
      look chose the trip's wood with the stone already in hand. The stone stage has no look round before its first
      dig, as the ore stages have. In play the trees are known by then, from the wood it has just cut, unless the goal
      starts afresh;
    - the hungry search for animals (F-25c4ab). Beside the cow its strikes came several a second and the cow did not
      die. It passes alone; the cause was not found. In the twenty evaluation runs of the E-49 build no hunt took more
      than five strikes in a row;
  - the trip's wood fixture's player went on branch-mining to the end of the suite, as a failed fixture's player does.
- CI on the branch: run 318 on `2e93546`, 479 of 480 (the cabin with its furniture, #82's family); run 319 on `f1a15b6`,
  480 of 481 (the walk back up when its pickaxe breaks, which passed in the local suite and failed in CI 298 too); run
  320 on `e049b0b`, the same code, 480 of 481 (the night and its own bed, open).
- The container restarted at 16:51, while no turn of the session was running, and took the final build's ten seeds
  with it, a few minutes into their first round; they were run again from the start, beside the rescue arm.
- Found by the evaluation runs, open: the hand-over's make step loops on a walk to a table the player stands beside
  (E-40a). In one seed of most arms (`e49-base` 404, 603 walks; `e49-nolessons` 707, 1,092; `e49-noatlas` 404, 554;
  `before-nightfix` 20261030, 916; on the final build, 202 with rescue off 7,325, Sol for the last three quarters of the
  run, and with rescue on 202 1,100 and 20261030 1,524) a task outside the goal's walked to a table and ended at once,
  again and again, the goal starved meanwhile and counted stuck by its watchdog. On 20261030, with rescue on, the walks
  then gave way to the sword's craft chosen and dropped before it ran, 79 times, to the run's end.
  - All seven followed a share-out's promised iron sword: Sol's at once ("I've got 4 iron ingots: an iron sword for me
    and an iron sword for Kindred"), the others after the make step had waited its minute ("cannot go on with an iron
    sword for Kindred for now, no table by it to make iron_sword").
  - The cause is in the goal's craft helper (`PortalRunCampaign.craft`): with a table in reach but a recipe it cannot
    plan, it gives out "Walk to the crafting table", which ends at once. The goal never asks it for a recipe it has not
    the makings of; the hand-over does: it makes the sticks first when it holds fewer than two, and with no planks the
    stick cannot be planned (in the final arm's case Kindred had just put spruce planks in its furnace as fuel; what it
    held then is not logged).
  - Proposed, two lines: in reach and no plan, nothing to give out, so the hand-over waits its minute and lets go after
    six, as it already does.
- The final build's ten seeds and its rescue arm: the two side by side, one server each, 16:53 to 22:19, all twenty
  results complete and earned. Rescue off ([summary](evidence/eval/final-f1a15b6/summary.md)): the team's furthest stage
  4.0 [2 to 6], deaths a game hour 1.75 [0.0 to 4.5], stuck game minutes 42.0 [12 to 99]. Rescue on
  ([summary](evidence/eval/final-f1a15b6-rescue/summary.md)): stuck game minutes 39.0 [3 to 63]; 34 ways out asked for,
  none refused as stale, 31 plans carried out, 4 getting the player out; 68,009 tokens. No measure differs clearly
  ([comparison](evidence/eval/compare-rescue-final.md)).

## Rescue plans still refused as stale; the steps described as carried out (F-29) — 1 November 2026 (`claude/loose-ends-1029`)

- The rescue arm run again with the hold (`e49-rescue`), first six seeds: 29 ways out asked for, 14 refused before
  anything moved (12 as stale), 15 plans carried out, 4 of them getting the player out. Each stale reply had found the
  player starting something of its own meanwhile (an eat, a discard, a task chosen before the ask, its digging when not
  calm), and every task it starts begins on a direct lease, moving the intent revision the fence compared. Details in
  [the evidence](evidence/F-29.md).
- Now the fence compares the intent revision less the tasks the player started of its own choosing; a stop, a resume
  or a command still refuses a plan. `aWayOutAskedForWhileItEatsIsCarriedOutNotRefusedAsStale` (new): on the code
  before the change 0 of 1 ("refused: the proposal's revisions are stale", its eat begun while the reply was held);
  after, `NativeRescueGameTests` alone 8 of 8 in each of three runs ("-> unstuck"; the fixture stopped and set going
  again still refused as stale).
- The rescue's instructions now say what each step does as it is carried out (7 of the 11 plans that stopped did so at
  a walk with no route, 4 of them just after a `dig up`; 3 at a dig with no pickaxe). No test reads the words; the
  final build's rescue arm measures it.
- The scratch class that ran the new fixture alone on the old code was not committed; the gametest entrypoints were
  restored after each run.
- Build: `./gradlew build` green, 846 JUnit tests, 6 skipped, 0 failures.
- CI run 318 on `2e93546`: 479 of 480; the one failure the cabin with its furniture (`NativeHouseGameTests`, the #82
  family on the open list). The walled-in cell, the lake librarian and the ruined portal's chest passed.

## The walled-in cell's site given up on asks never walked (F-25c4aj), found by CI — 1 November 2026 (`claude/loose-ends-1029`)

- CI's full runs 301, 313 and 316 failed `onItsStandItDigsTheCellBesideAWalledInOneFirstAndCastsInThatSite`, and alone
  it passed 5 of 8. Two things, both in [the evidence](evidence/F-25c4aj.md):
  - since F-25c4z (`55e3227`) the site the fixture named is refused for the save's lava three blocks below it. The first
    site chosen is a block up and one north; alone, the runs that kept it failed the check, and those that gave it up
    passed, their next site's frame reaching into the one named;
  - the give-up, in every one seen: asked for its next step while its last break was still finishing, it was sent to
    the stand, then over to the row in front, then gave the site up, in the same second and with no walk sent.
- Now a place counts as tried once stood in or walked to, and the fixture checks the first site the player chose, read
  from its campaign. Alone, with that check: on the code before the fix 0 of 4, each giving the site up; after it 5 of
  5, nothing given up, the first block cast in the first site each time.
- `NativePortalCampaignGameTests` alone with the fix: 94 of 94 (92 of 94 on `bb620ba`, the walled-in cell and the
  hungry search for animals failing).
- The scratch class that ran the fixture alone was not committed; the gametest entrypoints were restored after each
  run.
- Build: `./gradlew build` green, 846 JUnit tests, 6 skipped, 0 failures.

## Ten seeds: lessons and the atlas against without, the night fix again (E-46, F-30, F-26) — 1 November 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores, 15 GB), OpenJDK 21, Python 3.13; `tools/eval/run.py` with the server launcher for
Minecraft 1.21.1 and Fabric Loader 0.19.5; `goal=nether; ticks=144000`, three starters, the strategist off, two
evaluation servers at a time.

- Seed 404 run again with F-26's spawn fix for each of the five builds that had run it (the night fix, the build
  before it, the E-49 build and its two arms), 07:29 to 09:05, each on its own commit with that fix alone added: all
  three starters came into the world in all five, complete and earned. Every summary and comparison scored again with
  it. All 50 results of the five builds: complete, earned, three starters.
- The night fix against the build before it, on the ten seeds: no clear difference on any measure, as first filed;
  [comparison](evidence/eval/compare-nightfix.md), [F-26](evidence/F-26.md).
- Lessons on against off (E-46), both on the E-49 build (`39af678`): no clear difference on any measure. The team's
  deaths a game hour 1.5 [0.0 to 4.0] on, 0.75 [0.0 to 3.0] off; stuck game minutes 28.5 [9 to 54] and 48.0 [15 to
  108]. 25 lessons learned with them on. [Comparison](evidence/eval/compare-lessons.md), [E-46](evidence/E-46.md).
- The atlas on against off (F-30), both on the E-49 build: no clear difference. The first iron ingot at 10.75 [4.7 to
  31.2] game minutes with it and 11.75 [5.8 to 27.3] without; diamonds on 3 and on 2 of the ten seeds. 112 leads back
  to iron it had seen with it on, none off. [Comparison](evidence/eval/compare-atlas.md), [F-30](evidence/F-30.md).
- F-28's server figure on the ten seeds: 0.60 deaths a player-hour in the first game hour (0.59 over nine), against
  the simulator's 0.18; [F-28](evidence/F-28.md).
- CI run 316 on `2449b28` (480 GameTests, 43.8 minutes): 477 passed. The three failures, none in this day's code (the
  hold while a way out is asked for does nothing with the strategist off):
  - the walled-in cell (F-25c4aj), open;
  - `NativeBringGameTests.aLibrarianAcrossALakeIsRowedOverAndBroughtHome`: two of the boats were not put down ("the
    look met … up"), the librarian, its AI on, was not held, walked off the line laid to it, and the bring gave up out
    of blocks to bridge the water. The lake fixture first passed in a full run in run 49 (28 October), after failing in
    earlier ones; the bring code is not changed on this branch since;
  - `NativeLootGameTests.aRuinedPortalsChestIsLootedOfWhatIsWorthTakingItsGoldMinedAndAnOpenedChestLeftAlone`: its
    goal's first step, before it had seen the chest, was "Explore the cave toward iron", to a stone floor two blocks
    below the fixture's own and eleven blocks off; from there the chest was "No walkable route" (a two-block step up is
    not walked), and the player wandered until the suite's end. In the GameTest world every air-over-stone cell below
    sea level minus ten counts as a cave floor (`WorldKnowledge.caveFloor`), so a lower floor left by the world round
    the fixture draws that first step off it. The local full suite at `77ddbb4` failed it the same way (its 5 of 5 alone
    above). Open.

## Rescue plans refused as stale (F-29) — 1 November 2026 (`claude/loose-ends-1029`)

- With the compatible route fixed, the rescue arm's first two seeds asked for 4 ways out: 3 came back refused, "the
  proposal's revisions are stale; it is no longer where it asked from". The goal's tasks are the console's commands to
  the arbiter, each moving on the intent revision a plan's fence compares, and the goal worked on while the plan was
  asked for. Now, while a way out is asked for, the goal gives out nothing unless the player is in danger, and a walk
  under way stops where it is ([F-29](evidence/F-29.md)). The arm's seeds before the change are not filed.
- `aWayOutAskedForWhileItsGoalCouldStillWalkAboutIsCarriedOutNotRefusedAsStale` (new; a pit five wide, the reply held
  200 ticks): before the change 0 of 1, "refused: the proposal's revisions are stale". With the goal held from the ask
  but the walk under way not stopped, 2 of 2 runs of the class failed it, "refused: it is no longer where it asked
  from". With the whole change, `NativeRescueGameTests` alone 7 of 7 in each of three runs.
- Build: `./gradlew build` green, 846 JUnit tests, 6 skipped, 0 failures.

## The compatible route's thinking (F-29) — 1 November 2026 (`claude/loose-ends-1029`)

- The rescue arm asked Anthropic's server through the compatible route, the release jar having no Anthropic SDK. All 9
  rescues of its first two seeds came back "no plan (stopped: length)": the model thinks unless told not to, and the
  thinking used the reply's 300 tokens. The same request by hand: "length" after 300 tokens and an empty reply; with
  thinking off, "stop" after 117 tokens, with a plan. Every request the compatible route sends to Anthropic's server
  now asks for no thinking, as the SDK route does ([F-29](evidence/F-29.md)). The arm was stopped and run again.
- `OpenAiCompatibleStrategistTest.onAnthropicsServerEveryRequestAsksForNoThinkingAndNoOtherServerIsSentTheField` (new):
  fails without the change (16 of 17 for the class), passes with it (17 of 17).
- Build: `./gradlew build` green, 846 JUnit tests, 6 skipped, 0 failures.

## A tree known by its top log (F-25c4ap), found by CI — 1 November 2026 (`claude/loose-ends-1029`)

- CI's full suite failed `withNoWoodItWalksToATreeItSeesFarOffOverOpenGround` in runs 298, 299 and 313; in each the
  walk to the log the sighting remembers, the oak's top one four blocks up, found no way (6,000 positions searched) and
  the player went to explore elsewhere. A log so high over a trunk still standing is now walked to at the trunk's foot
  ([F-25c4ap](evidence/F-25c4ap.md)).
- `withNoWoodItWalksRoundABankToTheFootOfATreeWhoseTopItSawFarOff` (new): before the change 0 of 1, after it
  1 of 1, then 3 of 3, each alone in its batch; `withNoWoodItWalksToATreeItSeesFarOffOverOpenGround` 3 of 3 beside it.
- `NativePortalCampaignGameTests` alone with the change: 92 of 94, two evaluation servers on the same cores. It failed
  the walled-in cell (below) and `hurtAndOutOfFoodOnceUpItLooksForAnimalsRatherThanGoBackDown`: 220 strikes in a row
  at its cow with no kill, then night. That fixture failed once in a class run on 31 October too, before the change;
  alone after it, 3 of 3. Open.
- Build: `./gradlew build` green, 845 JUnit tests, 6 skipped, 0 failures.
- CI run 313's other failures: the keep's roof stairs (#82, open); the nine-by-seven cabin, its walk to a roof block
  finding no route again and again (#82's kind, as in run 305); and the walled-in cell (F-25c4aj, 5 of 8 alone, open).
  In run 313 that fixture's player gave its first frame site up in the same second it decided to go and look at the
  cell: the goal was asked for its next step while a dig was still running, and each ask counted one more place to
  look from as tried, with no walk sent; at the third the site was given up. The failing runs alone gave nothing up and
  cast their frame blocks elsewhere ("0 there, 3 elsewhere"). The asks are a fault to fix with its own fixture; not
  done here.
- A fixture that fails leaves its player running to the suite's end: in run 313 the walled-in cell's player dug on
  for 31 minutes after its fixture failed, through the 158 batches after it, the far-off tree's among them. The
  fixtures stop their runtimes only when they pass.

## A frame site three over lava (F-25c4z), found by CI — 1 November 2026 (`claude/loose-ends-1029`)

- `withItsLavaInHandBetweenLavaLakesItClimbsAboveThemForAFrameSite` alone: 0 of 3 on `124c501` (before the next
  levers), 2 of 3 on `60cb3a7`, 1 of 3 on `1f16f1e`; each failure worked a site two up, three over the lava, then went
  to branch mine for lava. A frame site's lava check looked two below, the climb's three. With the check at three
  below as well: 3 of 3 alone ([F-25c4z](evidence/F-25c4z.md)).
- `NativePortalCampaignGameTests` alone with the change: 92 of 93. The one failure,
  `onItsStandItDigsTheCellBesideAWalledInOneFirstAndCastsInThatSite` (F-25c4aj), passed 5 of 8 alone with the change
  and 5 of 8 without, failing the same way each time: an intermittent of its own, open.
- Build: `./gradlew build` green, 845 JUnit tests, 6 skipped, 0 failures.

## The log afloat (F-25c4as), found by CI — 1 November 2026 (`claude/loose-ends-1029`)

- CI's full suite failed `withNoWoodItChopsATreeStandingInWaterFromTheWater` in runs 292, 299 and 309; in each it cut
  the log and never held it, the log afloat in the pool. Logs are now fetched at the wood stage, ashore or from the
  water ([F-25c4as](evidence/F-25c4as.md)).
- `withNoWoodItSwimsOutForALogAfloatInThePool` (new): before the change 0 of 1, after it 3 of 3, each alone in its batch.
- `NativePortalCampaignGameTests` alone with the change: 92 of 93. The one failure is
  `withItsLavaInHandBetweenLavaLakesItClimbsAboveThemForAFrameSite` (F-25c4z), at the obsidian stage, where neither
  part of the change applies. Alone it then failed 2 of 3 on this code: it worked a frame site two blocks up, where the
  fixture wants three, and then went to branch mine for lava. It failed once in CI too (run 309). Its cause and fix are
  in the section above.

## A follow-up lost to the memory (E-46), found by CI — 1 November 2026 (`claude/loose-ends-1029`)

- CI's full suite failed `NativeFollowUpGameTests.whatTheEndFightStillLacksIsGatheredBeforeGoingDownToTheStronghold`
  in runs 301, 305 and 309 (`034e967`, `60cb3a7`, `1987f45`), and passed it in run 299 (`6af8fe6`). The cause was
  E-46's: the memory, which now looks at every player, replaced a goal's follow-up queue at its first look instead of
  merging it, as it merges the habits. Details in [E-46](evidence/E-46.md).
- The class alone: before the fix 4 of 5, that fixture failing ("The queued shield made from its own iron and
  planks"); after it 5 of 5 in each of three runs. `NativeLessonsGameTests` 4 of 4 beside it.
- Build: `./gradlew build` green on the fix, 845 JUnit tests, 6 skipped, 0 failures (the fix is in the adapter).

## The evaluation runs (F-26) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores, 15 GB), OpenJDK 21, Python 3.13; `tools/eval/run.py` with the server launcher for
Minecraft 1.21.1 and Fabric Loader 0.19.5.

- One seed (8675309), `goal=nether; ticks=144000`, unattended: complete, earned, in about 30 minutes;
  [summary](evidence/eval/f26-2h/summary.md).
- Ten seeds of each of two builds: 093d188's jar, and the same with F-25c4aq and F-25c4at taken out. Each build's seeds
  ran one after another (`--parallel 1`), the two builds side by side, from 15:10 to 21:21. All 20 results were complete
  and earned, but on seed 404 two of the three starters never came into the world, in both builds (below); [the night fix](evidence/eval/nightfix-093d188/summary.md), [before it](evidence/eval/before-nightfix/summary.md).
- The comparison on those ten seeds: no clear difference on any measure; [comparison](evidence/eval/compare-nightfix.md).
- Ten seeds of the E-49 build (39af678) with `--parallel 2`, 21:27 to 00:20, all complete and earned, seed 404 again
  with Echo alone. Then the arms of E-46, F-30 and F-29 on the same build.
- Three faults of the engine's own, found scoring them (1 November); [the evidence](evidence/F-26.md):
  - seed 404 ran with Echo alone in every ten-seed run: Kindred's and Sol's spots, a jungle trunk's top in its leaves,
    were refused by the roster spawn, and `score.py` did not read the result's note of it. The bootstrap now makes a
    starter on the nearest ground round its spot that the spawn takes, its own spot first. `score.py` names such a
    run and leaves it out;
  - a run across midnight kept only the end of its log, so `RunMetrics` read only that: it now reads `console.txt`;
  - `NativeEvalGameTests` had failed since E-46 added `lessons` to the canonical scenario: 0 of 1 at f6e30f2.
  - `NativeEvalGameTests` alone: before the spawn fix 1 of 2 (the new tree's-crown fixture failing, "not every starter
    came into the world: []"); after it 2 of 2 in each of three runs, and 2 of 2 in each of three more once the fixture
    found its starter by its own runtime's record rather than by name, which another fixture's player may share.
  - Build: `./gradlew build` green on the commit with these fixes, 845 JUnit tests, 6 skipped, 0 failures (as before:
    the fixes are in the adapter, the GameTests and the tools).

## Learning from the server's people (E-47) — 1 November 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21, Minecraft 1.21.1, Fabric Loader 0.19.5; two evaluation servers on
the same cores throughout. The GameTest class ran alone, the gametest entrypoints narrowed to it and restored after.

- Build: `./gradlew build` green on the commit that adds this section, 845 JUnit tests, 6 skipped, 0 failures (the 5
  more than F-28's are `ServerCustomsTest`).
- `ServerCustomsTest`: 5 of 5 (the aggregation, the bounds, the deletion, the file's snapshot).
- `NativeCustomsGameTests`: 3 of 3 alone, in three runs on the final code. With the campaign not handed the customs,
  0 of 1: "Its depth for iron within the blend, three tenths of the way from 16 to 14: 16".
- What the GameTest showed:
  - a person's own `/aiplayer watch on` counts, and the same command run as another person by the server is refused;
  - her twenty iron ore at y 12 make the custom 14, and the AI player's iron depth 15 (its own 16);
  - his twenty at y −40, never opted in, change nothing;
  - her diamonds and her chat change nothing;
  - the file read back gives the same customs;
  - `/aiplayer watch off` deletes her counts, the depth goes back to 16, and the file then holds neither of them.

## The headless simulator (F-28) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21; two evaluation servers on the same cores throughout. Focused runs
narrow the gametest entrypoints to the class, or to the neighbours, and restore them after each run. The simulator
tests decisions and plans, not execution.

- Build: `./gradlew build` green on the commit that adds this section, 840 JUnit tests, 6 skipped, 0 failures (the 4 more
  than E-49's: `SimRunTest` (3) and one in `PortalRunPlannerTest`).
- The three packs of 100 seeds on the final build: 35.1 s in all (night 8.1 s, caving 8.5 s, portal 18.4 s); 10, 6 and
  18 deaths; no anomalies. `tools/eval/score.py` scored each pack unchanged, `RunMetrics` included;
  [the portal pack's summary](evidence/eval/sim-portal/summary.md).
- The decision bug the caving pack found: iron left smelting in a furnace the player walked away from. On the final
  simulator, before the fix 14, 55 and 6 runs left 33, 214 and 21 iron so (night, caving, portal); after it, none.
- `NativeFurnaceWaitGameTests`:
  - before the fix, 0 of 1: the furnace still held 2 raw iron when the player went past sixteen blocks;
  - after the iron stage's fix, 3 of 3 alone;
  - on the final planner (the night's work below ground waits for the furnace too), 3 of 3 alone.
- `PortalRunPlannerTest.theIronSmeltingInItsFurnaceIsWaitedForNotWalkedAwayFrom` fails before the fix and passes after;
  the class is 40 of 40.
- The neighbours on the final planner: `NativePortalCampaignGameTests` and `NativeSmeltGameTests` together 94 of 97,
  and the goal's class alone 88 of 92; without the fix, the goal's class alone 91 of 92. Every fixture with a furnace
  passed in every run. Five failed in one run or another, none of them holding raw iron or a furnace, so the changed
  rule never applies in them; the lava lakes' failed without the fix too. None is among the failures of the full suite
  runs recorded below; the final suite on this branch is compared against them as well.
- Deaths an hour against the server's first game hour on the same core (e49-base, its ten seeds, 404 run again with
  F-26's spawn fix on 1 November): 0.18 against 0.60 a player-hour, a factor of 3.3 (2.5 for the four mobs it has;
  0.59 and 2.6 over the nine other seeds before that), the gap recorded with its causes in
  [the evidence](evidence/F-28.md). First filed as 0.48 and 2.7, from seven seeds with seed 404 among them, where two
  starters never came into the world (F-26's fault, above).

## Trust and griefing (E-49) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21; two evaluation servers on the same cores throughout. Focused runs
narrow the gametest entrypoints to the class, or to the neighbours, and restore them after each run.

- Build: `./gradlew build` green on the commit that adds this section, 836 JUnit tests, 6 skipped, 0 failures (the 6 more
  are `TrustTest`).
- `NativeTrustGameTests` 7 of 7 in each of three runs alone, and 7 of 7 in a fourth on the final code (only a log
  line's wording changed after the three). In the first two runs, 2 and 6 of 7:
  - the owner stood beyond the eight blocks a reply carries, so no ask came;
  - goto walks are not entries in the action ledger, so the fixture watches the player's activity instead;
  - the stranger's fixed reply depends on what was said, so the fixture asks only that it is not the stub's line;
  - the owner who had struck it was rightly walked away from, so the refused ask is checked as "no nearer to them".
- Before, with E-49's effects switched off in a scratch copy (not committed): 1 of 7. The stranger's claim passed, as
  E-20b's fence is unchanged.
- The neighbours, together in one run before that wording change: 23 of 23 for `NativeAskGameTests`,
  `NativeVoiceGameTests`, `NativeAggressionGameTests` and `NativeStorageGameTests`.

## The watch page (E-48) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21; two evaluation servers on the same cores throughout. Focused runs
narrow the gametest entrypoints to the class and restore them after each run.

- Build: `./gradlew build` green on the commit that adds this section, 830 JUnit tests, 6 skipped, 0 failures (the 5 more
  are `WatchSnapshotTest`).
- `NativeWatchGameTests` 3 of 3 in each of three runs alone on the final code, the requests made with the JDK's HTTP
  client from a thread of the fixture's own on an ephemeral port. Before the third fixture was added, its first two were
  2 of 2 in each of three runs alone.

## Rescue plans (F-29) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21; two evaluation servers on the same cores throughout. Focused runs
narrow the gametest entrypoints to the class, or to a scratch class (not committed), and restore them after each run.

- Build: `./gradlew build` green on the commit that adds this section, 825 JUnit tests, 6 skipped, 0 failures: 832 less the
  16 that tested `ModelGateway`'s retired accounting, with 8 for `RescuePlanTest` and 1 for the OpenAI-compatible rescue
  reply.
- `NativeRescueGameTests` 6 of 6 in each of three runs alone, the last on the final code. In the first two runs, 4 and
  5 of 6. In the pit, each new look gave the pillar out afresh from the feet it had mid-jump, so the pillar that ended matched none and
  it pillared on until its glass ran out: a step now stands until it ends. The edits fixture switched the server's edits
  off, which pauses the whole goal, so no step was given out to be refused: it now gives the player a work area beside
  the pit, and the pillar is refused for being outside it. With rescues off: 0 of 6.
- The neighbours, together in one run: 12 of 12 for the watchdog's moves elsewhere, the pocket, the far move, the
  walled-in dig, the pit, the flooded pit, the strategist's habits and advice, the memory across a save and two lessons
  fixtures; and 16 of 16 for `NativeVoiceGameTests`, `NativeKitNameGameTests` and `ReplayGameTests`.

## The atlas (F-30) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21; two evaluation servers on the same cores throughout. Focused runs
narrow the gametest entrypoints to the class, or to a scratch class (not committed), and restore them after each run.

- Build: `./gradlew build` green on the commit that adds this section, 832 JUnit tests, 6 skipped, 0 failures (the 8 more
  are `AtlasTest`).
- `NativeAtlasGameTests` 3 of 3 in each of three runs alone on the final code (a comment changed after). Its night
  walk went one block into the marked cell at the deepest in each run (the body's line cuts a corner of the way round),
  and the day control eight, through the middle. A first form of the night fixture counted any block in the cell, so a
  cut corner failed it (2 of 3). In another, the fixture staged its death twice, because its night check retried after
  the harm was put in. Before, with the atlas off: 1 of 3 (the day control). The diamonds were searched for ("Explore the
  cave toward diamonds"), and the night walk went eight blocks into the cell.
- The neighbours, each alone in its batch: 12 of 12. They were the iron and cave fixtures, the pit, the island's outcrop,
  two lessons fixtures, the walks round a wither skeleton and a wall, and the End fixture that reads a memory file.

## The drowning replay (F-27) and lessons from its own play (E-46) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21; two or three evaluation servers on the same cores throughout. Focused
runs narrow the gametest entrypoints to the class, or to a scratch class (not committed), and restore them after each run.

- Build: `./gradlew build` green on the commit that adds this section, 824 JUnit tests, 6 skipped, 0 failures (811
  on `6af8fe6`; the 13 more are `LessonsTest`).
- F-27, the drowning `echo-50149` (seed 101 of a capture run on `6af8fe6`): before its fix 3 of 3 died, as in the run;
  after it 3 of 3 lived in each of seven runs of `ReplayGameTests` alone, three on the final code. The capture's fixture
  passed in every run: 25 measured runs in all, 3.4 to 6.3 ms of the server thread's time.
- E-46: `NativeLessonsGameTests` 4 of 4 in each of seven runs alone, the last on the final code. Before: 0 of 4 in one
  run, with lessons off and the two habits not given.
- The neighbours of both (the water fixtures, the strategist's habits, the memory across a save, the cornered fight):
  11 of 12 before the memory merged its habits with a goal's (the strategist's cave habit failed), 12 of 12 after, and
  12 of 12 on the final code. The flooded pit failed once with a first form of the drowning fix that also swam for air
  with breath to spare; with that part taken out, 3 of 3.

## Death replays (F-27): the capture, the first replay and its fix — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Two evaluation servers (F-26's comparison) ran on the same cores
throughout, so times by the clock include their turns. Focused runs narrow the gametest entrypoints to `ReplayGameTests`
or a scratch class (not committed), and restore them after each run.

- The capture's fixture (`ReplayGameTests.aDeathIsCapturedWithinOneTickAndReadsBackAsAReplay`): passed 12 of 12, 3.4 to
  6.1 ms of the server thread's own time against a 50 ms tick, 5.1 to 26.5 ms by the clock; 274 to 338 KB written.
- In play, a jar of `597f0c6` on seeds 8675309 and 20261030 (`goal=nether; ticks=144000`): seven deaths on the first,
  each captured in 4.5 to 12.9 ms by the clock and written in 575 to 853 KB; none on the second.
- Replays: `sol-60203` (a cave, three zombies and a skeleton, Sol at 7 health) died in 2 and 1 of 3 before the fix and
  in 1, 2 and 1 of 3 after it, so it is not committed. `sol-21811` (one heart, night, no weapon) died 3 of 3, but
  nothing at its start can save it. `sol-12229` died 5 of 12. `sol-9373` and `echo-36596` died 0 of 3 in two sets
  each, `sol-94364` 0 of 3 in one.
  `sol-101977` could not be made where it died.
- The fix `sol-60203`'s log showed (`PortalRunCampaign.stopFor`): fixture
  `badlyHurtAndCorneredByAZombieItFightsItRatherThanBreakEachFightOff` 0 of 3 before, 3 of 3 after, each alone in its
  batch; the walled-in fixture beside it 2 of 2.
- Not met: a replay that dies two of three times before its fix and none after. F-27 stays open.

## The live pair on 00e98f5; the cattle (M-06a1); the sand seal, the far move, the tree in water, the own seal and the dig away (F-25c4aq to F-25c4au) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run. The live pair ran alone; the focused runs after it, one set at a time, with nothing else on the cores.

- Live, on `00e98f5`: seeds 31102026 and 8675309 in turn, 400,000 ticks each, sprinted, the three starters on the End goal, strategist off. Not met on either seed: no portal was lit.
  - 31102026, a desert. All three had wood in the first minute, walking to trees seen far off (F-25c4ap; on `91c1290` no player got past wood in 175,000 ticks). Kindred had stone tools and its first iron about four minutes into the sprinted run, Sol its first iron in eight.
  - 5 deaths, Sol's four of them (three to skeletons, one to a creeper). Waiting below ground for daylight took 25 to 42% of each player's time (34 to 39% on `91c1290`).
  - Echo never got past wood. Its only tree, an azalea, stood in a lake: its break was cut short in the water 11 times (F-25c4as), and its watchdog's moves toward home, 200 blocks off, were refused 8 times as too far for one route (F-25c4ar).
  - Kindred, its pickaxe worn out, went back for wood for sticks. It sealed itself into its night shelter at the bottom of a lake's basin and stayed there for the last fifty minutes: 65 stall lines, every walk out refused by its own seal (F-25c4at).
  - 8675309: 11 deaths, all in caves, Sol's six and Echo's five; Kindred none. Kindred reached the portal stage: casting took 38% of its time and the lava for it 26%, one block was cast, two buckets filled, and nine frame sites in deepslate were given up. It then walled itself in beside a mineshaft's cave-spider spawner, about twenty spiders and a zombie three blocks off, and stayed there for the last twenty-two minutes (F-25c4au).
  - Sol spent 39% of its time on 8675309 getting out of water, and drowned at the end with its hunger at 1. Echo's stuck-spell lines there numbered 953.
  - On both seeds: no reconciliation stop.
  - Not taken further: a climb that went step up, back the way it came, to the wall and up again (Kindred, three minutes on the desert seed, in sand, climbing for water).
- F-25c4aq, on `2bceb1f`: its fixture fails before, 3 of 3, "Not sealed: Block{minecraft:air} and Block{minecraft:air}", and passes 3 of 3 alone after. The shelters, cover, walls against caves and casts beside it alone, 10 of 10.
- F-25c4ar, on `2bceb1f`: its fixture fails before, 3 of 3, "Not on its way ... (tried elsewhere 1 time)". With the leg alone it failed 3 of 3 after too: the move's first walk came while a climb was running, and the next look judged it before it had run. With each walk judged once it has ended, 3 of 3 alone. The watchdog's, the water's and the casts' fixtures beside it and the tree in water, alone on the final code, 11 of 11.
- F-25c4as, on `2bceb1f`: its fixture fails before, 3 of 3, "Not chopped: the log stands". In the first form, the break let go on in the water and treading, it failed after too, 0 of 3: the plan sent it ashore before the log. With the log in reach from the water before the way ashore, 1 of 3. The fixture had asked for the stump's lower log too, every face of it under water or against the log above, which the player cannot know of (`WorldKnowledge`'s exposure rule), and the run that passed had caught the cell over it empty. The criterion is now the log it can see, as Echo's was. On it, 0 of 3 before and 3 of 3 alone after.
- F-25c4at, on `2bceb1f`: its fixture fails before, 3 of 3, "Still sealed in: Wood: waiting for a feasible step", and passes 3 of 3 alone after. The climbs and the night shelter beside it alone, 8 of 8.
- F-25c4au, on `2bceb1f`: its fixture, walled in beside a zombie it is no match for that keeps it as its target, fails before, 3 of 3, "Still walled in: at 0, 0, 0, Iron: outmatched - Hole up: wait behind the wall", and passes 3 of 3 alone after. The wall against a cave and the fight in the tunnel beside it alone, 2 of 2.
- M-06a1: the cattle's last failure on `2bceb1f`, 9 of 10 with the gateway and the fence fixed, was a third cause: one cow pushed up onto the shut gate as the other was fed, the pair then "not ready to breed again yet". `RanchTest`'s case for it fails with the change set aside ("Open the gate to leave") and passes after; `RanchTest` 15 of 15. The cattle with all three, 10 of 10 alone; the ranch's pen in the open beside them, 3 of 3.
- `build` successful: 801 JUnit results, none failed, six skipped (the opt-in live model tests).
- Evidence: [F-25c4](evidence/F-25c4.md), [F-25c4aq](evidence/F-25c4aq.md), [F-25c4ar](evidence/F-25c4ar.md), [F-25c4as](evidence/F-25c4as.md), [F-25c4at](evidence/F-25c4at.md), [F-25c4au](evidence/F-25c4au.md), [M-06a](evidence/M-06a.md).

## The pasture's cattle: a pair jammed at a way in one wide (M-06a1) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- The cattle fixture logged once a second (a scratch copy, not committed), ten runs alone: every failure was the pair side by side at the doorway's mouth, outside against the wall, the player going in and out between them.
- On the committed code: 4 of 10. After: 9 of 10, then 8 of 10. The first set's failure was the pair either side of the pen's gate, before the gate was covered. The second set's two were other causes, open: the doorway's shut walk refused once, and a pair not ready to breed once.
- The ranch's pen in the open: 3 of 3 before and after.
- `RanchTest`: 13 of 13. `build` successful.
- Evidence: [M-06a](evidence/M-06a.md).

## Trees on the skyline (F-25c4ap), and the climbs' holds read "long ago" rightly — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- F-25c4ap, on top of `3c184b6`:
  - Its fixture: no wood, its home where its goal began, then set down 170 blocks east with an oak 60 blocks further east, 230 from home. It fails before, "No wood ... Explore east for logs", 3 of 3. Its walks to look keep within 192 blocks of home.
  - In its first form the fixture moved the player before its first plan, so home was set at the new spot, and the runs before failed only by the luck of their headings. It now waits for the first plan.
  - The first form of the change failed after too. The look was never due, its last-looked tick starting at the least long. And a sight line to the crown's top that met another leaf of the same crown did not count.
  - After: 3 of 3 alone.
- The holds' "long ago", on top of `3c184b6`:
  - The climb for the surface (F-25c4ao) and the water step (F-25c4ah, since `238ff1e`) held for "ten seconds since the last climb" from the least long. A tick less that overflows, so each held before any climb was made, wherever ground beside the player rose two blocks.
  - Its fixture, no wood at the foot of a wall two high on open ground, fails on `3c184b6`, "Its first step a climb on open ground: ... Climb toward the surface for logs", 3 of 3. After, 3 of 3 alone.
- Beside them, alone on the final code, 12 of 12: under a lake, under sand, the pocket's move elsewhere, wood first with no tree in sight, the chamber with no way to its trees, the logs at the top of a cut trunk, the trip's wood among the trees, water at night, the two hungry searches once up, the sapling where trees do not come back, and the night's iron.
- `build` successful.
- Evidence: [F-25c4ap](evidence/F-25c4ap.md), [F-25c4ao](evidence/F-25c4ao.md), [F-25c4ah](evidence/F-25c4ah.md).

## The live run on 91c1290, a third seed; the watchdog's moves elsewhere (F-25c4an) and the climb from under sand (F-25c4ao) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- Live, on `91c1290`: seed 31102026, the starters on the End goal, strategist off, nothing else on the cores. Stopped at about tick 175,000 of 480,000, after 33 minutes, with every player still at the wood stage.
  - A desert spawn. Sol cut the only two trees any player found: an oak 152 blocks south of spawn, which it came on chasing a rabbit, and another at x=99. It got as far as the iron, and each time its next death lost its kit. Kindred and Echo never had wood.
  - 4 deaths: Sol to a skeleton at night and to a zombie by day. Echo drowned and Kindred was killed by a husk, each while waiting below ground for daylight.
  - Time: waiting below ground for daylight took 34 to 39% of each player's time, the watchdog's spells 3 to 13%, hurt and out of food up to 9%, and getting out of water up to 10%. Looking for trees took 2 to 3%.
  - Found: the spells' dig back and forth (F-25c4an); the climb under the desert's sand (F-25c4ao); and that a player sees logs only 32 blocks round, while its walks to look keep within 192 blocks of home (F-25c4ap, next).
- F-25c4an, on top of `91c1290`:
  - Its fixture is a pocket walled in obsidian with a stair's width of stone the only way out, and a move elsewhere begun toward a place 24 blocks east. It fails before, "Still in the pocket ... step down", 3 of 3.
  - In its first form it passed 2 of 3: the plan's climb by hand took turns with the move's, then the plan's cut-through stepped back down. With both of those parts added, it passed 3 of 3 alone, and 3 of 3 again on the final code.
  - The watchdog's own fixture, the chamber, the gravel over its head, the flooded pit, under a lake, lava across a cave, the ledge and the pit with no pickaxe, alone on the final code: 8 of 8.
- F-25c4ao, on top of `91c1290`:
  - Its fixture is a pocket under sandstone with three layers of sand over it, and no pickaxe. It fails before, "Not out ... waiting for a feasible step", 3 of 3.
  - In its first forms it failed after too: it stepped up before the sand had fallen and was buried, then walked from the foot of its shaft into a pocket under the sand. With the wait and the held climb, it passed 3 of 3 alone.
- `build` successful.
- Evidence: [F-25c4](evidence/F-25c4.md), [F-25c4an](evidence/F-25c4an.md), [F-25c4ao](evidence/F-25c4ao.md).

## A step off a hazard to the middle of the cell found safe (F-25c4am) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- Found in the live pair on `c432fba`: Echo started nothing for twenty-seven minutes at a lava pool's edge at Y=-54, its block over the lava. Its step off was proposed every tick and refused every tick, "Retreat needs a clear, supported, loaded non-hazardous goal", its goal's work stopped as a hazard meanwhile.
- Its fixture, the pool, the ledge and a wall a block beyond, fails on `21046b0`, "at 0, 0, 0 over lava, Retreat needs a clear, supported, loaded non-hazardous goal", 3 of 3. After, 3 of 3 alone.
- The magma retreat, with edits off, idle, the operator's retreat, the stop that cancels it, and the creeper retreat: 6 of 6.
- `build` successful.
- The dragon goal is refused on the dev server until an operator turns the dragon fight on (`/aiplayer dragonfight on`), as server policy has it: a live run begun on it ran with no goal: at spawn its players were killed 67 times over the first two nights, 59 of them by husks, and it was stopped. The next pair runs on the End goal.
- Evidence: [F-25c4am](evidence/F-25c4am.md).

## The live pair on c432fba: the first earned lit portals; and two fixes from it and P19 — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- Live, on `c432fba` (F-25c4ah, ai and aj): seeds 8675309 then 20261030, the starters on the Nether goal and spawned three blocks apart, 240,000 ticks each, strategist off, nothing else on the cores.
  - Two portals lit, each earned from an empty inventory: on the first seed Kindred's, at about tick 236,000; on the second Sol's, at about tick 150,000. Each frame was cast from lava at Y=-54 and Y=-53, ten blocks from ten buckets of lava it filled itself, with the water taken back each time and its own flint and steel. None had been lit in the pairs before.
  - F-25c4ai in play: the cell in front of each top block's water was dug before the block was cast, on both frames.
  - F-25c4aj in part: 8 frame sites given up across both seeds, each after the stand and the row in front were tried (49 on `64c298d`); the step to the row in front was taken 7 times.
  - After the light, both goals read done, and the goal's fallbacks and then its watchdog dug each player away from its portal (F-25c4al below).
  - 8 deaths, 5 and 3 (10 on `64c298d`). No reconciliation stop.
  - Still long: Echo spent 59% of the second seed in the watchdog's spells (P19's loop, open); hurt and out of food took Sol 20% of the first seed and Kindred 34% of the second; waiting for daylight below ground took Echo 29% of the first and Kindred 25% of the second.
- F-25c4ak (lava across a cave at its level bridged toward), on top of `c432fba`:
  - its fixture, a cave four deep running sixty blocks west between the tunnel and the pool, fails before, "now -33, 0, 0", tunnelling west along the cave's side, 3 of 3. In its first form, a cave eleven wide, the old tunnel went round its end in time and it passed before. After, 3 of 3 alone;
  - the pit's pool dug toward, the lava under a corridor, the lava legs, the night's lava and the whole cast: 5 of 5.
- F-25c4al (the goal done, nothing more), on top of `c432fba`:
  - its fixture, the owned-block frame lit under a roof, then four minutes watched, fails before, "0, 1, -3 from where it lit it, Done: no progress here for a while - dig toward elsewhere", 3 of 3. In its first form it failed before for another reason, its first look coming before the panel's line read done. After, 3 of 3 alone;
  - the owned-block frame and the walled-in site: 2 of 2.
- `build` successful.
- Evidence: [F-25c4](evidence/F-25c4.md), [F-25c4ai](evidence/F-25c4ai.md), [F-25c4ak](evidence/F-25c4ak.md), [F-25c4al](evidence/F-25c4al.md).

## A frame site dug in the order it can reach it (F-25c4aj) — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- Found in the live pair on `64c298d`: Kindred, its bucket filled at Y=-54, gave up 17 frame sites in two minutes, each for a block beside it it "cannot clear". The spot was rebuilt as it stood then, from the world save with what the log shows it dug and placed afterwards undone. On the stand of the first site it chose, the first cell of the row in front was walled in on all three sides it faced; the cell straight ahead, which would have shown it, came second in the order.
- Its fixture, that spot staged from the save, fails on `238ff1e`, "0 there", 111 sites given up across three runs, 3 of 3:
  - with each pass taking the first cell it can break, it still failed 3 of 3: the row's last column was walled in behind the stand's own staircase;
  - with the walk to the row in front beside such a cell added, 2 of 3: the cast route's walk back to the stand, asked for on each step of that walk, undid it;
  - with that walk back left to the clearing, 3 of 3 alone, no site given up.
- The frame under thick rock, the roofed cast, the whole cast, the climb over the lava lakes, the cast refused for its water, the one-block cast and the owned-block frame, alone on this code: 7 of 7.
- `build` successful.
- Evidence: [F-25c4aj](evidence/F-25c4aj.md).

## The live pair on 64c298d, and two fixes from it and P18 — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- Live, on `64c298d` (F-25c4ac to ag, E-40a1's far teammate): seeds 8675309 then 20261030, the starters on the Nether goal and spawned three blocks apart, 240,000 ticks each, strategist off, nothing else on the cores.
  - No portal lit. Lava buckets were filled again after two pairs with none, all on the second seed. Kindred opened a cell over lava on its branch mine at Y=-54 and filled its bucket. Sol's walk to a pool was refused, so it dug toward the pool, opened eight cells over it and filled sixteen buckets.
  - Sol cast 15 obsidian in two frames at Y=-54. Its first frame was dropped with seven cast, and the next sites chosen overlapped it. In the second it cast eight blocks and both top corners. The top two blocks were then refused from every stand for its last seven minutes: the water over each could not be taken back once it hardened (F-25c4ai below).
  - Kindred, its bucket filled, gave up 17 frame sites in two minutes, each for a block in reach that it could not break from where it stood, and its watchdog moved it away. Sol gave up 32, two of them for its own obsidian.
  - 10 deaths, 10 and 0 (13 on `41f9de9`); none drowned. Kindred died twice in one cave a minute apart, the second time on its way back for the first death's drops, which it then left (F-25c4v).
  - On the first seed Echo spent 29 minutes at Y=47, its watchdog's tunnel and the climb's walk to the wall taking turns several times a second.
  - On the first seed Kindred dug toward lava it saw at 0, -18, 48 and tunnelled 81 blocks west at the lava's level, past it: each step south, the floor beyond was open.
  - E-40a1 in play: on the first seed Sol waited 40 times for Echo, 150 to 185 blocks off, and let the hand-over go 8 times; no walk was refused as it was made (five minutes of them on `41f9de9`). F-25c4ae, af and ag did not come up: no walk home beyond one route, no drowning, no hungry spell that reached the open.
- F-25c4ah (under water, out from under it; the climb for water held to the top), on top of `64c298d`:
  - its fixture fails on `64c298d`, "walks to the wall 2109", 3 of 3;
  - with the tunnel out from under the water alone it failed too. In the one run whose neighbours had left its ground alone, it came out from under the lake, then at the top of its stair the climb and a walk to look about took turns, the walk leading back down. With the climb held to the top, 3 of 3 alone;
  - the flooded pit, the night's water waiting for daylight and the night's lava, alone on this code: 3 of 3; the climb out of a pit with no pickaxe, out of a chamber, never digging out what gravel rests on, and the hungry search under a gap in the rock, on this code less the water step's hold, which they do not reach: 4 of 4.
- F-25c4ai (the cell in front of a top block's water opened first), on top of `f59492d`:
  - its fixture, the roofed cast's room under rock five thick, fails before, "0 portal blocks, 8 obsidian", the top two refused from every stand, 3 of 3. After, 3 of 3 alone;
  - the roofed cast, the whole cast, the cast refused for its water and the one-block cast: 4 of 4.
- One run put both new fixtures and their neighbours side by side. A fixture that fails leaves its ground unrestored, as every fixture does, and two more failed in the plots beside it; those runs are not counted.
- `build` successful.
- Evidence: [F-25c4ah](evidence/F-25c4ah.md), [F-25c4ai](evidence/F-25c4ai.md), [F-25c4ac](evidence/F-25c4ac.md).

## Four more fixes from the live pair on 41f9de9: lava dug toward, home a leg at a time, up for air, the hungry search held — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- On top of `0c48f53`, the changes set aside (`PortalRunCampaign`'s and `PlayerRuntime`'s), their four fixtures kept:
  - F-25c4ad's, a lava pool at the bottom of a pit five deep with no way down it could walk: it fails 3 of 3: "Its bucket filled at the pit's pool: now 13, -2, 41, Obsidian: Cast the portal frame from lava and water - Branch mine for lava: advance", its walks to the pool refused 35 times;
  - F-25c4ae's, home 200 blocks off and the player sealed in a cell its own size: it fails 3 of 3: "Held by a walk home refused as it was made: Goto target is too far for one route";
  - F-25c4af's, at the bottom of a pool ten deep with little air, a little hurt and hungry, a drowned after it: it fails 3 of 3, slain by the drowned while eating, its eating begun and cancelled for the threat 164 times. With only the fight part of the change it fails 3 of 3 the same way (166 cancels); with only the eat guard it drowns 3 of 3, its walk up for air stopped 130 times to fight back first;
  - F-25c4ag's, hurt and out of food in a walled room under a wide roof of rock, the sky showing only through a gap over its head: it fails 3 of 3: "Back to the climb: Iron: hurt and out of food - Climb toward the surface for food: back the way it came".
- With the changes, alone: F-25c4ad 10 of 10, and F-25c4ae, af and ag 3 of 3 each. In F-25c4ad's fixture's first form one run in three never saw the pool, its sweep having passed the pit's section before the pit was laid; the fixture now gives it its look from the rim, and fails as before on the old code. Beside them: the lava under a corridor, the lava legs, the night's lava and the whole cast, 4 of 4; the start with no tree in sight, 1 of 1; the goal's fight with a mob after it, the swim up a flooded shaft, the flooded pit, the shore passed over, the fall broken with water before a fight and the two eating fixtures, 7 of 7; the search once up, the climb with gravel overhead, food first as advised and fishing at a pond, 4 of 4.
- The four short fixtures the suite on `77ddbb4` failed pass alone on this code too, 4 of 4. `build` successful: the adapter compiles and remaps, and `:companion-core:test` stands at 618 of 618, the core unchanged.
- Evidence: [F-25c4ad](evidence/F-25c4ad.md), [F-25c4ae](evidence/F-25c4ae.md), [F-25c4af](evidence/F-25c4af.md), [F-25c4ag](evidence/F-25c4ag.md).

## The live pair on 41f9de9, and two fixes from it and P17 — 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- Live, on `41f9de9` (E-40a1, F-25c4z to ab): seeds 8675309 then 20261030, the starters on the Nether goal and spawned three blocks apart, 240,000 ticks each, strategist off, nothing else on the cores.
  - No portal lit, and no lava bucket filled: the third pair running. On the second seed Echo saw lava for the first time in two pairs, a pool in a pocket inside the mountain at Y=78 some 46 blocks off. No walk led to it, and its sources were set aside one after another, twenty in four seconds.
  - 13 deaths, 5 and 8 (18 on `a4df9b4`, 14 and 4). No reconciliation stop.
  - F-25c4ab in play: 18 of 30 spells hurt and out of food came up to the search for animals, and players hunted and ate from it on both seeds; on `a4df9b4` none did. Still, hurt and out of food took Echo 29% of the first seed. Each of three climbs from Y=19 dug a new staircase, two minutes or more; at the top of one it switched between the search and the climb, and its walk back the way it came took it down to Y=46; and by then the animals near spawn were hunted out. Kindred spent 12% so on the second seed.
  - On the first seed Kindred, wanting water, spent eighteen minutes in a corridor at Y=47 under a lake. Its climb was refused every way by the water over the ceiling, and its watchdog dug it along under the lake; the lake it wanted lay three blocks over its head.
  - On the first seed Kindred's hand-over walk to Echo, too far for one route, was refused as it was made and proposed again and again for five minutes at Y=1 (stall line: "need 78.0", "Goto target is too far for one route"). On the second Echo's walk home, more than 160 blocks off, was refused nine times, with two stall lines.
  - On the first seed Sol, at night in a pocket of flowing water at Y=55, switched several times a second for four minutes between getting out of the water and the night's wait for daylight.
- F-25c4ac (the lava search a block above the deep lava level, a cell over lava opened, long legs), on top of `41f9de9`:
  - in the pair's world saves, ray-cast from every place the players stood every ten seconds, no exposed lava was in sight within 32, 64 or even 96 blocks: sight was not what failed;
  - simulated on the saves from 200 random starts per seed, the search as it was had lava within 800 blocks mined from 12.5% and 9% of starts: most lava its tunnels came on lay beside or under a cell they would dig, and they turned away unseen. A block higher, cells with lava only under them opened, legs 48 long and 16 apart: 64% and 56%;
  - its fixture, a closed obsidian chamber, a stone corridor the only way on and a lava pool sealed under it, fails on the old campaign: "now 3, 0, 0, Obsidian: waiting for a feasible step", 3 of 3. After, 3 of 3 alone.
- E-40a1's teammate gone far off (waited for, a minute at a time, six waits letting the hand-over go), on top of `e3aa373`:
  - its fixture, the share-out's find with Wren then moved 170 blocks off, fails on the old runtime: "Held by a walk refused as it was made: Goto target is too far for one route … need 78.0", 3 of 3. After, 3 of 3 alone.
- Alone with both, on this code: the walled teammate, the share-out, obsidian from poured water, the lava legs, F-25c4n's night lava and F-25c4z's climb over the lava lakes, 6 of 6.
- The full native suite on `77ddbb4`, 419 of 425. The six failures ran while log and world-save analyses ran on the same cores, three back to back as a log report ran; alone on the same code the follow-up without a shield queued, the ruined portal's chest, the long fall broken with water, the route that bridges a gap and digs through a wall, and the librarian off the line pass, 5 of 5. The second-night fixture, 42,000 ticks long, was not run alone: its cabin's repair ended short, its roof stairs out of reach, as the life-first fixture's has before
- Evidence: [F-25c4ac](evidence/F-25c4ac.md), [E-40a1](evidence/E-40a1.md), [F-25c4ab](evidence/F-25c4ab.md).

## The live pair on a4df9b4, and four fixes from it — 30 and 31 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- Live, on `a4df9b4` (F-25c4v to y): seeds 8675309 then 20261030, the starters on the Nether goal and spawned three blocks apart, 240,000 ticks each, strategist off, nothing else on the cores.
  - No portal lit, and no lava bucket filled. On the second seed Kindred dug a staircase from Y=44 to Y=-55 in three and a half minutes and branch-mined there for thirteen without coming on lava, until a skeleton killed it at 23:00. Sol spent 15% of its time on the way toward lava, Echo 9%.
  - 18 deaths, 14 on the first seed (21 on `458d192`) and 4 on the second. Six of the first seed's came in the caves 25 to 35 blocks under the spawn point, around 21 to 32, 32 to 40, 81 to 93: Kindred three times, Sol three.
  - F-25c4v met in play: three times a player died again before it had its things back, and none went back for either lot; no death came on a walk back after another (11 on `458d192`).
  - F-25c4x met in play: every life that held eight iron made its chestplate before it mined on, eight in all. 7 of the 18 deaths came with one on (2 of 24 on `458d192`), and none of the 11 with no armour held the eight iron one takes.
  - F-25c4w and y not met: no player jumped into water from a ledge and swam back, and none stood on a shore level with water with nothing else to do; no frame was cast.
  - No reconciliation stop on either seed.
  - On the first seed Sol, with an iron sword and boots promised to Echo, walked toward Echo 7,389 times, each walk ending at once as done, for about twenty of its forty-four minutes, ahead of its goal; Echo did the same 546 times (E-40a1). Its watchdog gave up the spot again and again: "no progress here", 40% of Sol's time.
  - On the second seed Echo, in a stream running down a hillside, set out for the same spot on its bank 173 times; Kindred did so 57 times on the first (F-25c4aa).
  - On the first seed Echo was hurt and out of food from 22:11 at Y=19 to 47, and never got to the surface. It went back and forth between its climb for food and digging down for iron, and from 22:24 its watchdog took it elsewhere eight times in seven minutes. Three stall lines came in that time, "candidates=0 decision=WAIT" (F-25c4m), and at 22:31 a zombie killed it in water at 90, 40, 60, hunger 2.
- E-40a1 (a hand-over to a teammate it cannot get to let go), on top of `a4df9b4`:
  - its fixture, the share-out's find of diamonds with Wren walled into stone, fails on the old runtime: "[diamond boots for Wren CLAIMED, a diamond helmet for Wren CLAIMED]", 3 of 3;
  - after, three runs alone: 3 of 3, with the share-out's own hand-over fixture.
- F-25c4z (up out of the lava's reach for a frame site), on top of `a4df9b4`:
  - its fixture, a tunnel with lava under the rock a block off on each side, fails on the old campaign: no site three blocks up within two minutes, 3 of 3. It tunnelled along the lava; in one run it found a site level with the lava ten blocks off, in another it went back to looking for lava;
  - after, three runs alone: 3 of 3, with the whole-frame cast and F-25c4y's roofed cast.
- F-25c4aa (dry ground a walk out failed to reach passed over), on top of `a4df9b4`:
  - its fixture, a pool with a notch of shore near it and a ledge along the far wall, one walk to the notch reported failed, fails on the old campaign: "Out on the far ledge, not the notch it failed to reach: 6, 0, 0", 3 of 3. Asserting where it ended up passed on the old code too: from the notch it moved on later, so the fixture judges where it first stands out of the water;
  - after, three runs alone: 3 of 3.
- `build` successful.
- The full native suite on this code: 421 of 422 in 46 minutes. The one failure, `hungryWithTooLittleToLastItHuntsFirstThenBuildsItsBase` ("No way to reach minecraft:oak_stairs" in its cabin), passed 3 of 3 alone after; its cause in the suite is not found. The ranch's pen and the pasture's doorway pair, the cattle, passed.
- F-25c4ab (hurt and out of food, once up out of the ground it looks for animals), on top of `033fd71`:
  - its fixture, open stone by day, health 8, hunger 10, no food and a cow 45 blocks out to each side, fails on the old campaign: no beef in two minutes, the goal branch-mining for iron under the plain, 3 of 3. With the cows 33 blocks out, the old code passed once: its branch mine had carried it under the plain toward a cow, and its climb for food came up in sight of it. At 45 it passed once more, on a cow a failed run before it had left there; the fixture now takes such animals away first;
  - after, three runs alone: 3 of 3, twice, the second with the Overworld guard (in the Nether and the End there is no sky, so no night, and a hurt player there must not wander off looking for animals);
  - alone with it: the climb with gravel overhead, food first as advised, both fishing fixtures, the fight broken off once badly hurt and the creeper faced behind the shield, 6 of 6;
  - `build` successful. The life-first fixture that hunts before building its base failed alone once with it ("No way to reach minecraft:oak_slab" in its cabin), as it had in the suite before it; its builder logs the same in the runs that pass, and the goal's step changed here does not run in it.
- Evidence: [E-40a1](evidence/E-40a1.md), [F-25c4z](evidence/F-25c4z.md), [F-25c4aa](evidence/F-25c4aa.md), [F-25c4ab](evidence/F-25c4ab.md); F-25c4v and F-25c4x complete on this pair.

## The live pair on 458d192, and four fixes from it — 30 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- Live, on `458d192` (F-25c4o to u): seeds 8675309 then 20261030, the starters on the Nether goal, 240,000 ticks each, strategist off, nothing else on the cores. On the second seed Echo's spawn was refused room on the spawn point, beside the other two; it was spawned a few blocks off at tick 57,000.
  - No portal lit. Furthest yet: on the second seed Echo filled its water at Y=16, dug down to lava at Y=-55, and cast ten obsidian there, but in two frames: six in the first, given up when a cell to dig before the next cast was out of reach from the lava (F-25c4y), and four in another beside it. A zombie killed it there, hungry, at 19:57.
  - First seed, 21 deaths against 10 on `03faab9`, all with no armour on. 11 came while a walk back for the last drops was still under way: Kindred died eight times in one cave around 14, 42, 57 in 7,600 ticks, each time on its way back (F-25c4v). Second seed, 3 deaths, two with a chestplate on.
  - Echo, at 12 of its 18 iron in a pocket it had dug beside an underground lake at Y=40, waded into the lake and swam straight back out 107 times in twelve minutes (F-25c4w). It had dug out the floor of its own staircase's lowest step, and its watchdog's moves elsewhere all ended at once.
  - Of 52 deaths in the live runs since `fb02bc3`, 44 came with no armour on (F-25c4x).
  - No reconciliation stop on either seed. No fall was broken with water; F-25c4t's climb out of water was not needed. 40 fights recorded, none fought mostly with an empty hand (F-25c4r). On the second seed each player made its shield from its first iron, then the iron pickaxe, both buckets and the chestplate together from the rest, and no iron pickaxe was made again (F-25c4q).
  - Of the 95 walks elsewhere the watchdog started in the run on `03faab9` and this pair, 2 were completed: each is judged on the next planning pass, before it has gone a block, and the moves went on by digging.
- F-25c4v (dead again before it had its things back, those drops left too), on top of `458d192`:
  - its fixture fails on the old campaign: "Went back for its things again: Wood: pick up what was dropped at death - Recover dropped items near …", 3 of 3;
  - found making it: a player that has just come back is spared other harm for three seconds, so the second death is a kill that is not spared;
  - after, three runs alone: 3 of 3.
- F-25c4w (water level with its floor not jumped into), on top of `458d192`:
  - its fixture fails on the old campaign: "Jumped into the pool: … Iron: no way on from here - Jump down from the ledge", 3 of 3. Staged first with a wider shore and no table, the player paced to its walls for logs and never reached the jump, on the old code too;
  - after, three runs alone: 3 of 3.
- F-25c4x (the chestplate from the first eight iron), on top of `458d192`:
  - its planner case fails on the old planner: the 18 iron mined, then the pickaxe and both buckets, no chestplate before them;
  - found making it: smelted in two lots, the iron wants a plank more than the trip's packed wood held, and the trip-wood case hunted coal. The chestplate's own smelt now counts in the packed fuel;
  - `PortalRunPlannerTest`: 39 of 39; `build` successful, with `:companion-core:test` 618 of 618.
- F-25c4y (a frame being cast not given up for a cell out of reach from the lava), on top of `458d192`:
  - its fixture, the whole-frame cast under a roof at the frame's top row, fails on the old campaign: no portal lit, the frame given up after seven and another begun beside it, 3 of 3;
  - under a roof two blocks thick, the new code kept one frame and cast eight, and could not cast the top row: the water over it is out of reach. The roof was made one block thick;
  - after, three runs alone: 3 of 3; the other cast fixtures (the whole frame, one block, the refused pour, beside leaves, and F-25c4n's night lava) alone: 5 of 5.
- The full native suite on this code, before F-25c4y: 416 of 418 in 44 minutes. The two failures were the cattle: the ranch's pen ("Two wheat fed: 8 left") and the pasture's doorway pair, both known.
- Evidence: [F-25c4v](evidence/F-25c4v.md), [F-25c4w](evidence/F-25c4w.md), [F-25c4x](evidence/F-25c4x.md), [F-25c4y](evidence/F-25c4y.md); F-25c4q and F-25c4r complete on this pair.

## The live run on 03faab9, and three fixes from it — 30 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- Live, on `03faab9` (F-25c4o to r): seed 8675309, the starters on the Nether goal, 240,000 ticks, strategist off, nothing else on the cores. The second seed was not run: what the first showed was fixed first.
  - No portal lit. Furthest: Echo, digging down for the cast's lava, until a skeleton shot it at Y=-14.
  - Ten deaths, eight of them Sol's: to a creeper, suffocation in a wall, two spiders, two skeletons, drowning as it fled a drowned, and a zombie villager. Echo's to a skeleton, Kindred's by drowning.
  - Kindred spent 46 minutes, from 16:33 until it drowned at 17:20, in a flooded pit it had let the water into, its climb out cut short some 250 times a minute (F-25c4t). The run took 56 minutes against the long run's 33 on `a286cc8`.
  - Sol was out of the world from 16:57:32 to the end: a seal of dirt was recorded as an outcome that could not be verified (F-25c4u).
  - Sol's three walks back to its drops, after deaths at Y=36 to 39, each stopped eight to fifteen blocks short of the one drop it went for, and the rest were given up (F-25c4s).
  - No fall was broken with water, and no fight ended in a reconciliation stop. Two of 21 recorded fights were fought mostly with an empty hand.
- F-25c4s (a drop a walk back ended short of passed over), on top of `03faab9`: its fixture fails on the old campaign ("Its pickaxe picked up: Wood: waiting for a feasible step"); after, three runs alone: 3 of 3.
- F-25c4t (out of a flooded pit by a step dug out of its side), on top of `03faab9`:
  - its fixture fails on the old code: the player drowned in the pit;
  - three things were missing, each found making the fixture: the climb out as the swim's own step, the way over to the pit's side across water, and the climb from the water's top cell (with it bobbing, two of three runs, then one of three, climbed out);
  - after, ten runs alone: 10 of 10.
- F-25c4u (a placement whose support is gone refused), on top of `03faab9`:
  - its fixture fails on the old code with the live run's record: "Native placement effect cannot be verified; reconcile", the player blocked;
  - after, three runs alone: 3 of 3;
  - a pickup while a placement waits its turn was tried first and does not stop the player: the placement is refused before it acts.
- The full native suite on this code (F-25c4o to u): 414 of 416 in 44 minutes. The two failures:
  - the pasture's cattle, known (loose-ends page);
  - `goalClimbsOutOfAPitBelowItsWayBackWithNoPickaxe`, which never saw its iron ore from the start ("Explore the cave toward iron"). Alone after, 10 of 10: the course runs into the next plot, as its own doc says.
  - F-25c4u's check on the block clicked against was narrowed after the suite to a replaceable block with nothing to collide with, so that layered snow still takes a block. Its fixture alone on the narrowed check: 3 of 3.
- Evidence: [F-25c4s](evidence/F-25c4s.md), [F-25c4t](evidence/F-25c4t.md), [F-25c4u](evidence/F-25c4u.md).

## The long run on a286cc8, and four fixes from it — 30 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- Live, on `a286cc8` (F-25c4j to n): seed 8675309, the starters on the Nether goal, 240,000 ticks, strategist off, nothing else on the cores.
  - No portal lit. Furthest: Echo, on "Cast the portal frame from lava and water", digging down toward lava it had not found.
  - Four deaths, none gone back for to any end:
    - Sol, to a spider at night, at Y=37;
    - Echo, a fall at night to Y=-18, the water it carried to break it never poured (F-25c4p);
    - Kindred, to a zombie by day, fought with an empty hand (F-25c4r), and to a skeleton at night, both at Y=36 to 37.
    - Echo's and Kindred's walks back were refused ("Route … is blocked"), the deaths being deep below spawn.
  - Sol was out of the world for the run's last seventeen minutes:
    - it had no sword and no way back from a zombie, so it fought it with its stone pickaxe;
    - the pickaxe broke on the blow that killed the zombie;
    - the fight's record took the broken pickaxe for an outcome to reconcile ("Native action outcome requires reconciliation"), and the body was taken out. F-25c4o.
  - Sol's stall line twice (F-25c4m): at Y=47 its tunnel past liquid toward iron had no step left (candidates=0), and the walk elsewhere was refused. It ended forty seconds later in a fight, where it died. No skill was dropped before it ran.
  - Iron mined, of each player's time: Kindred 62%, Sol 51%, Echo 36%; iron pickaxes made: 4, 1 and 3. Kindred never left the iron, and never made a bucket (F-25c4q).
  - Echo waited for daylight below ground at night 34 times for its water (F-25c4k), 17% of its time.
- F-25c4o (a tool worn out in a fight), on top of `a286cc8`:
  - its fixture fails on `a286cc8`'s fight code: "Native action outcome requires reconciliation", the body taken out;
  - after, three runs alone: 3 of 3;
  - `NativePortalCampaignGameTests`, `NativeCombatGameTests` and `NativeEndGameTests` alone on the same code: 77 of 77;
  - `build`: successful, with `:companion-core:test` 616 of 616 (the adapter has no unit tests of its own).
- F-25c4p (a fall broken with water before the goal's own fight), on top of `7a510b2`:
  - found in the same run: Echo, one iron short of its flint and steel and digging down for the cast's lava, jumped twenty-four blocks to break the fall with water. Its goal's fights with a zombie and a creeper outranked the water, each cut short for the fall and chosen again, and the fall killed it;
  - its fixture fails on `7a510b2`: "Unhurt by a twenty-two block fall: 1.0";
  - after, three runs alone: 3 of 3, each landing at 20 of 20;
  - `NativeFallGameTests`, `NativePortalCampaignGameTests`, `NativeCompoundGameTests`, `NativeFollowUpGameTests` and `NativeTeamPortalGameTests` alone on the same code: 79 of 79.
- F-25c4q (the iron pickaxe made with the rest of the iron on the cast route), on top of `011a579`:
  - found in the same run: Kindred made four iron pickaxes and never a bucket. Each wore out before the rest of the route's iron was found, and the next three iron went to another;
  - its planner case fails on the old planner, the same loop: "CRAFT iron_pickaxe, MINE_IRON ×3, SMELT, AWAIT_SMELT, COLLECT_SMELTED, CRAFT iron_pickaxe, …", never a bucket;
  - `:companion-core:test`: 617 of 617;
  - `NativePortalCampaignGameTests` and `NativeTeamPortalGameTests` alone: 64 of 64. Two of them, staged with three raw iron, relied on the pickaxe first to smelt them at once; staged as before, both fail on the new planner ("It placed its own furnace"), and they now have both buckets and a chestplate made.
- F-25c4r (with no sword or axe, a fight strikes with the pickaxe), on top of `011a579`:
  - found in the same run: Kindred fought a zombie with an empty hand, an iron pickaxe in its hotbar. Nine critical punches did not kill it, and the zombie killed Kindred;
  - its fixture fails on the old fight code: "Struck with its iron pickaxe, not the empty hand: minecraft:air";
  - after, three runs alone: 3 of 3;
  - the fixture classes with fights alone on this code (with F-25c4q): 89 of 89.
- Evidence: [F-25c4m](evidence/F-25c4m.md), [F-25c4o](evidence/F-25c4o.md), [F-25c4p](evidence/F-25c4p.md), [F-25c4q](evidence/F-25c4q.md), [F-25c4r](evidence/F-25c4r.md).

## What the live runs on 10a60d5 found, met — 30 October 2026 (`claude/loose-ends-1029`)

Five slices of F-25c4: four from the live runs on `10a60d5`, in `ace1d80` on top of `100bf95`, and one from the runs on `ace1d80`. Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run.

- `:companion-core:test`: 616 of 616. `PortalRunPlannerTest`: 37 of 37; the new case fails on the old planner ("the flint and steel's iron only ==> expected: <1> but was: <4>").
- The three new fixtures, three runs each alone: 9 of 9. On the old campaign and planner, one run each, all three fail, each for what it is about:
  - the far lava: "Explore the cave toward lava", no bucket filled;
  - the night's water: "It stayed below, the water left for the morning";
  - the drops: no recovery, "waiting for a feasible step".
- Found making the fixtures:
  - The test's ground lies at Y=-60 among caves. Two dozen hostile mobs stood within twelve blocks of the drops behind the rock, so a mob counts only if it can see a drop.
  - A first knowledge sweep starts from nothing known, so a sighting staged before it is wiped.
  - A player that has just joined takes no damage for a moment. The fixture's kill is retried on its own, not with the zombie's spawn, which had put 58 zombies by the drops.
- The full native suite, nothing else on the cores: 404 of 409 in 51 minutes. `NativePortalCampaignGameTests` 61 of 61, the three new fixtures among them. The five failures, none in what these slices change (the cast's lava, the night's water, drops after a mob kill, the planner's iron pickaxe; the new lines change nothing in play):
  - the pasture's cattle (loose-ends page);
  - the keep's roof stairs (#82), which had passed in the two suites before on this branch;
  - the ranch's pen ("Two wheat fed: 8 left"): 2 of 3 alone after;
  - the librarian off the line, known;
  - the second-night fixture: "Its body", out of time. Its sleep passes the night only when every player in the world sleeps, and the players of four fixtures that failed before it were still about.
- The pasture's cattle, with the line-up wait begun afresh each time it backs out for a cow, and a pair abreast waited for one behind the other (`Ranch`; two `RanchTest` cases that fail before and pass after): 8 of 10 alone. Neither failure was the pair abreast. One cow stood outside and never came through, the player going out and back for it, as before; once the doorway's blocks were not put back. Not committed; open.
- Live, on `ace1d80` (F-25c4j to m), seeds 8675309 and 20261030, the starters on the Nether goal, 144,000 ticks each, strategist off, nothing else on the cores:

  | | 8675309, `10a60d5` | 8675309, `ace1d80` | 20261030, `10a60d5` | 20261030, `ace1d80` |
  | --- | --- | --- | --- | --- |
  | Deaths | 4 | 2 | 2 | 1 |
  | A player standing still with its goal running | Kindred, 7 minutes | none | none | none |
  | Switches between the climb for water and the night's dig-in, the most of any player | 147 (Kindred; Sol 107) | 4 | 1 | 1 |
  | Mob kills gone back for | 0 of 4 | 1 of 2 | 0 of 1 (and a slime's, which does not count as a mob) | 1 of 1 |
  | Iron mined, the most of any player | 40% | 55% | 49% | 35% |
  | Lava for the cast | none | Echo's bucket filled at Y=-55 | none | none (Kindred 55% of its time at Y=-55) |
  | Furthest | casting the frame | clearing the frame's site, lava in hand | casting the frame | casting the frame |

  - No portal lit. On the first seed the run ended as Echo cleared its frame's site at Y=-55 with its lava.
  - F-25c4k and l met their in-play rows: complete. F-25c4j's far lava was not met, as no player knew of lava beyond one walk. F-25c4m's stall did not recur.
  - Neither kit gone back for came back: one walk back was blocked, and one gave way to the night's dig-in at dusk.
  - What took the time now: waiting out a night with both buckets empty (Sol, 17%), which F-25c4n takes up; and lava looked for at Y=-55, where a tunnel finds it only by breaking into a cave over a lava lake.
- F-25c4n (the cast's lava at night), on top of `ace1d80`:
  - its fixture fails on `ace1d80`'s campaign: "Fill a bucket with water - Wait for daylight", no lava fetched;
  - after, three runs alone: 3 of 3;
  - the F-25c4j, k and l fixtures alone on the same code: 3 of 3.
- Evidence: [F-25c4j](evidence/F-25c4j.md), [F-25c4k](evidence/F-25c4k.md), [F-25c4l](evidence/F-25c4l.md), [F-25c4m](evidence/F-25c4m.md), [F-25c4n](evidence/F-25c4n.md).

## The portal run in play, and the trip's wood — 30 October 2026 (`claude/loose-ends-1029`)

Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed), each fixture in a batch of its own, and restore them after each run. Nothing else ran on the cores during the live runs.

- Live, on `fb02bc3` (F-25c4a to h), against B7's runs with the strategist off on `4d0884a`. Seeds 8675309 and 20261030, the starters on the Nether goal, 144,000 ticks each, every death logged with what it happened in. Echo again found no room at spawn on the second seed.

  | | 8675309, B7 | 8675309, now | 20261030, B7 | 20261030, now |
  | --- | --- | --- | --- | --- |
  | Deaths | 9 | 8 | 2 | 0 |
  | Furthest | iron | casting the frame (Echo) | obsidian | casting the frame (Kindred) |
  | Deaths taking cover with a mob on foot in reach | 5 | 0 | 0 | 0 |
  | Climbing out for food, Kindred | 18% | 0% | 0% | 0% |
  | Coal hunts, Kindred and Echo | 15% and 0% | 18% and 18% | 0% | 0% |
  | Tables put down, per player | 60, 55, 23 | 31, 11, 26 | 12, 137 | 9, 8 |

  - No portal lit in either.
  - F-25c4b, c, e, g and h met their in-play criteria: no death taking cover with a mob on foot in reach; the route's iron mined through the night; meat cooked; no suffocation; the table no longer put down and picked up in a loop (at most five times in a minute, where B7's loop did 26).
  - F-25c4d was not met: the fuel was packed once.
  - Three of the five players were stranded below with no pickaxe and no sticks: Sol on the first seed, Kindred and Sol on the second. They spent 35 to 43% of their time gathering logs for sticks and 24 to 29% waiting for daylight to go up for them. That is F-25c4i.
  - Falls into caves while gathering stone (Echo, here and in B7) were tried in a scratch fixture: a stone floor three thick over a cavern twelve deep, the goal needing cobblestone. It never fell through in three runs, so the fall is not reproduced.
- F-25c4i (the trip's wood):
  - `PortalRunPlannerTest`: 36 of 36. The new case fails with the packing switched off, and with the spare pickaxe's guard switched off.
  - `:companion-core:test`: 615 of 615.
  - The new fixture on the code before: fails, 3 planks' worth at its first stone.
  - After, three runs alone, before `underTrunk`: 1 of 3 (19 and 11). With it: 3 of 3.
  - The full native suite, nothing else on the cores: 401 of 406 in 45 minutes. `NativePortalCampaignGameTests` 57 of 58, the new fixture among those passing; `NativeCraftGameTests` 13 of 13; `NativeSmeltGameTests` 5 of 5; the cattle and the hungry fixture passed. Its five failures, each alone after:
    - the two seed-build cabins: 3 of 3 each. In the suite, each cabin stopped after eight failed steps, the last a scaffold block whose route was blocked;
    - the pit climb: 3 of 3. It is open, and its fix is on `modest-faraday`;
    - the strolling librarian: 6 of 7;
    - the librarian off the line: 1 of 3, and 1 of 3 on the code before as well ("Bringing the librarian home", out of time). Open.
  - Evidence: [F-25c4i](evidence/F-25c4i.md); the in-play rows: [F-25c4b](evidence/F-25c4b.md) to [F-25c4h](evidence/F-25c4h.md).
- Live, on `10a60d5` (F-25c4i), the same two seeds and settings, nothing else on the cores:

  | | 8675309, `fb02bc3` | 8675309, `10a60d5` | 20261030, `fb02bc3` | 20261030, `10a60d5` |
  | --- | --- | --- | --- | --- |
  | Deaths | 8 | 4 | 0 | 2 |
  | Gathering logs for sticks, the worst player | 35% | 0% | 43% | 0% |
  | Waiting for daylight, the worst player | 24% | 5% | 29% | 7% |
  | Coal hunts, the worst player | 18% | 0% | 0% | 11% |
  | Furthest | casting the frame | casting the frame | casting the frame | casting the frame |

  - Every player packed the trip's wood; none was stranded with no pickaxe. Iron loads burnt coal and planks, never sticks.
  - No portal lit. What took the time now:
    - Kindred's furnace output on the first seed, at Y=9: a "Take smelted iron" was asked for and never carried out, with no action and no log line until the watchdog moved it on, and then asked for again; seven times, 28% of its time. Not yet explained;
    - lava for the cast looked for down to Y=−55 on the second seed (25% of Kindred's time);
    - climbs for water (up to 18%), at night undone by the night's dig-in;
    - the one late coal hunt (11%), for iron wanted after the trip's, at Y=−55.
  - F-25c4d, f and i met their in-play rows: all of F-25c4a to i are complete.
- The pasture's cattle (loose-ends page), with each cow's position, path and goals logged every second, five runs alone: 4 of 5. In the failure the pair stood side by side in the doorway's mouth, one block wide, each overhanging the wall beside it, for thousands of ticks. A doorway two wide, eight runs: 6 of 8. The pair came in together and jammed the same way at the pen's gate, one wide (the other failure: no calf). The doorway was put back; still open.

## The earned portal run, cleaned — 30 October 2026 (`claude/loose-ends-1029`)

Eight slices of F-25c4 from what B7's second pairs showed (loose-ends page, item 7), on top of `2ddefc4`. Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints to a scratch class (not committed) that calls only the fixtures named, and restore them after each run. Nothing else ran on the cores.

- `./gradlew build`: 792 JUnit results, none failed, six skipped (the opt-in live model tests).
- `:companion-testkit:run` and `:companion-testkit:runPersonalityDemo`: both pass.
- `:companion-core:test`: 614 of 614.
  - New `PortalRunPlannerTest` cases: wood packed to smelt with, and planks made from logs before a coal-less smelt; the route's iron as the night's work below; raw meat cooked and waited for.
  - The iron stage's shared setup, and three cases that pack a spare pickaxe, a table's wood or a shield's, now carry coal for their iron, so fuel stays out of what they test.
  - The fuel case fails with the packing switched off ("Mine iron ore (0/15)" where logs for fuel are wanted), and with the planks rule switched off (the logs smelted with whole).
- The new fixtures on the code before their fixes (main sources set aside, fixtures kept), one run alone with the fixtures beside them: 5 of 10.
  - Failed:
    - the night's mining: "Mined the iron in the night";
    - the zombie in reach: "No cover taken while the zombie was in reach";
    - planks, not sticks: "No stick went in as fuel";
    - cooking: "cooked 0, raw 6";
    - the gravel overhead: it suffocated after "Climbed a step".
  - Passed: the four beside them (finishing a wounded zombie, breaking off a fight, cover from a skeleton it cannot reach, the cold furnace), and the lava-pool cast as it was staged then.
  - Restaged by the pool's west end, the cast fixture in a run of its own on the code before: fails, "0 portal blocks, 0 obsidian".
- After the fixes, the same scratch class alone three times: 10 of 10 in each.
  - A first version of F-25c4e also counted the iron's smelt, and failed planks and cooking in each of three runs: a counted load took a piece of fuel per item, so three iron burnt three planks and left no coal to cook with. It is fixed in `NativePlayerBody.planSmelt` (a counted load gets the fuel those items burn), and the iron's smelt is uncounted again.
- The full native suite on this code, nothing else on the cores: 402 of 405 in 41 minutes.
  - `NativePortalCampaignGameTests` 57 of 57; `NativeCraftGameTests` 13 of 13; `NativeSmeltGameTests` 5 of 5; `NativeNetheriteGameTests` 1 of 1.
  - The closing run's four failures on `fbdb8ed` all pass: the lava-pool cast (F-25c4a), the keep's roof stairs, the pit climb and F-25c9a's second night.
  - Its three failures are in classes this work does not change, and each failed before it. Each alone three times on this code:
    - the axe on a raised shield: 3 of 3. It also failed once in an earlier suite on older code (`ab-1`);
    - the hungry life-first fixture: 3 of 3. In the suite its ridge slab was out of reach ("No way to reach minecraft:oak_slab"), the cabin stopped after eight failed steps, and the fixture ended with five roof stairs unplaced: the #82 family, open, as in F-25c9b's third run;
    - the pasture's cattle: 2 of 3. The failure reproduced alone for the first time: the player went "To the gate", "Back out through the doorway for the cow" and "Through the doorway, the cow behind" in a loop, about every second, until the fixture ran out. The cause is in the ranch's leading, not in this work; it stays open (loose-ends page).
- Evidence: [F-25c4a](evidence/F-25c4a.md), [F-25c4b](evidence/F-25c4b.md), [F-25c4c](evidence/F-25c4c.md), [F-25c4d](evidence/F-25c4d.md), [F-25c4e](evidence/F-25c4e.md), [F-25c4f](evidence/F-25c4f.md), [F-25c4g](evidence/F-25c4g.md), [F-25c4h](evidence/F-25c4h.md). F-25c4a is complete; the rest wait for their in-play row from the next live runs.

## Loose ends — 29 October 2026 (`claude/loose-ends-1029`)

On `claude/player-voice-e20` with `claude/blissful-fermi-y4tt90`'s handoff merged in (`ebe16aa`). Linux x64 cloud container (4 cores), OpenJDK 21. Focused runs narrow the gametest entrypoints and restore them after each run.

- F-18a (talking to your own player in private), `249f476`. Two new `NativeVoiceGameTests` fixtures:
  - on the code before the change: "Its controller is answered in private: []";
  - the remark fixture with the `canTalk` change alone: "A remark to its controller: []";
  - after the change, with the voice, ask, social, gaze and mannerism classes: 29 of 29 in each of three runs.
  - Evidence: [F-18a](evidence/F-18a.md).
- E-20c (a replaced speaker answered), `6ea5681`. The coalescing fixture with its new check:
  - on the code before: fails, the bystander heard nothing;
  - after, with the voice, ask and social classes: 21 of 21 in each of three runs.
  - Evidence: [E-20c](evidence/E-20c.md).
- E-10d (starters' personalities), `21a8a3d`. `SocialProfileTest` 1 of 1. The new `NativePlayerRuntimeGameTests` fixture:
  - on the code before: fails, Sol at every trait 50;
  - after, with the rest of its class and `NativeSkinGameTests`: 5 of 5 in each of three runs.
  - Evidence: [E-10d](evidence/E-10d.md).
- Fixtures off the deprecated mock player, and `NativePlayerBody`'s unchecked cast removed, `a841f6b`: no deprecation or unchecked warnings with `-Xlint:unchecked`. `NativeCraftGameTests`, `CompanionGameTests`, `NativeCombatGameTests`, `NativeGazeGameTests`, `NativeVoiceGameTests` and `NativeAskGameTests` together: 45 of 45 in each of three runs.
- E-08d (a log built into something is never a tree), `2b1f325`. The new `NativeBuildNeedsGameTests` fixture (a hut standing nearer than the trees):
  - on the code before: fails, all 12 of the standing hut's logs cut and none of the trees';
  - after, with the rest of its class: 2 of 2 in each of three runs.
  - Evidence: [E-08d](evidence/E-08d.md).
- F-25c9a (at night a bed of its own is its way home), `bc1690a`. The new `NativeLifeFirstGameTests` fixture (its first night falling as its cabin goes up):
  - on the code before: fails, "Its body"; a diagnostic copy, not committed, failed the same way 3 of 3 and logged why;
  - after, the class alone ten times on both fixes: the night fixture 10 of 10, the new one 10 of 10, the hungry fixture 9 of 10 (its one failure is E-08e's cause).
  - Evidence: [F-25c9a](evidence/F-25c9a.md).
- Closing validation on `fbdb8ed`, nothing else running:
  - `./gradlew build`: 789 JUnit results, none failed, six skipped (the opt-in live model tests).
  - `:companion-testkit:run` and `:companion-testkit:runPersonalityDemo`: both pass.
  - Full native suite: 396 of 400 in 58 minutes. Compared with the open list (CI run 223's six and E21's five):
    - still failing, all open before this session: the lava-pool portal cast; the keep's roof stairs (#82, 8 stairs short); the pit climb (its fix is on `modest-faraday`, 292852f);
    - now passing: the night-and-bed fixture, the build that fetches its shortfall, the furnished cabin, the off-line librarian, the pasture's cattle, the portal restart;
    - new, and this session's: F-25c9a's second-night fixture, "Its body". It slept in its own bed both nights, but in the suite the second night was not skipped: vanilla skips a night only when every player sleeps, and two other fixtures' players were up (Founder, whose fixture had failed fifty minutes before, and Pitfallen). The fixture ran out before morning. Fixed after the suite by giving both night fixtures time for a whole night (tickLimit 42,000); with `NativePortalCampaignGameTests` beside them, 56 of 56, though the nights there were skipped, so the busy night itself was not reproduced.
  - The keep and E-08e: the keep alone twice on the current planner, 2 of 2; twice with the planner before E-08e, 0 of 2 (34 roof stairs short each). A small sample, but it does not suggest E-08e caused the suite's keep failure.
- Per-death logging, for B7's next pairs: each death's log line now says what it happened in. For example, from `NativeDeathConservationGameTests` in those three runs: `Ashes died at …: Ashes was killed (tick 15928, day, under the sky, hunger 20, armour 0, holding diamond_pickaxe, a shield; doing "nothing"; no goal)`. With a goal it adds the goal's stage and the strategist's stance, focus and habits in force.
- B9, a queued follow-up crafted from the follow-up: `NativeFollowUpGameTests` with a new control, nothing queued, alongside the queued-shield fixture; with the life-first and death-conservation classes, three runs alone (g2after1 to g2after3): queued, a shield made from its iron and planks, 3 of 3; not queued, no shield and its iron kept, 3 of 3.
- F-25c9b (food from its own storage), `5ebb9f7`. The new fixture: on the code before, five cows killed and no bread taken; after, 3 of 3, no cow killed and four loaves taken. The original hungry fixture in the same runs: 2 of 3. In the third, its cabin's ridge slab was out of reach, and the walk round to the ground beside it went to one spot 984 times with the player not moving, until the fixture's end. The walk round is the #82 family. It came up in 5 of the 13 runs before E-08e and always moved on. Why it never moved on here is not established, nor whether E-08e has a part. Evidence: [F-25c9b](evidence/F-25c9b.md).
- B7, one paired live run (strategist off, then on) on `f7f206a`: seed 8675309, the three starters on the Nether goal, 144,000 ticks, fixture runs on the same cores. Off: 2 deaths, three iron pickaxes. On: 10 deaths (8 Echo's), two iron pickaxes; 54 replies, 381,612 tokens in (327,805 from the cache), 8,634 out. No portal lit in either; one pair shows nothing either way (loose-ends page, items 7 and 9).
- B7, two paired live runs on `4d0884a`, nothing else on the cores: seeds 8675309 and 20261030 (Echo found no room at spawn on the second, in both runs), the starters on the Nether goal, 144,000 ticks each, every death logged with what it happened in. Deaths off/on: 9/5 and 2/1. The most iron toward the need, 14 of 15 in all four. No portal lit; the furthest, the second seed's off run, at obsidian. Strategist: 52 replies, 366,807 tokens in (315,435 cached), 8,365 out; and 25 replies, 172,919 in (148,440 cached), 3,523 out. No log has the key (loose-ends page, item 7).
- CI (`.github/workflows/build.yml`) on `main`, run 223 on `91f408a`: build and testkit pass; the native suite 373 of 379 in 41 minutes (six open failures, listed on the loose-ends page). From `fa0466b` a newer push cancels the run it supersedes.

## Asks in chat (E-20b) — 29 October 2026 (`claude/player-voice-e20`)

On E-20a. Code `64f4ac1`. Linux x64 cloud container (4 cores), OpenJDK 21.

- `./gradlew build` on `64f4ac1`: 787 JUnit results, none failed, six skipped (the opt-in live model tests). It ran alongside the full suite below.
  - New: three `StrategistLineTest` cases (9 in all), one `ConversationAudienceTest` case (6), one `ConversationPromptTest` case (6), one `OpenAiCompatibleStrategistTest` case (15).
- `NativeAskGameTests` (6), entrypoints narrowed and restored after each run.
  - The fixtures: COME, WAIT and TOSS from the owner; STOP during a gather; a bystander's ask refused; a refused toss answered in the command's words.
  - `ask1` on the code before the settling wait: 5 of 6. WAIT was refused because the last activity was still settling; fixed.
  - Then `ask2`, `ask3` and `ask4` on `64f4ac1`'s code: 6 of 6 each, the last two with `NativeVoiceGameTests`, 7 of 7 each.
- Negative control: the ask check in `Line.checked` removed. The bystander fixture fails: the model's words, then the command's own "Native player unavailable or administrative access denied.", and nothing done (the command's authority still holds). The other five pass.
- The full native suite on `64f4ac1`: 393 of 393.
- Opt-in live run (`ClaudeStrategistLiveTest.aRealAskFromTheOwnerToComeIsCome`): 1 of 1.
  - "come over here please" came back "Sure thing, Steve, I'm on my way over." with COME (1,403 in / 50 out, 4.4 s).
  - "nice weather today" came back with no ask (1,404 in, 1,134 cached / 56 out, 1.2 s).
- Evidence: [E-20b](evidence/E-20b.md).

## The player's voice (E-20a) — 29 October 2026 (`claude/player-voice-e20`)

On `main` at `91f408a` with `claude/blissful-fermi-y4tt90` merged in (`385a6c2`). Code `3d7c7f4`; `ee93a17` then shortened the reply's `reason` field. Linux x64 cloud container (4 cores), OpenJDK 21.

- `./gradlew build`: 780 JUnit results, none failed, five skipped (the opt-in live model tests).
  - New: `ConversationAudienceTest` (5), `ConversationPromptTest` (5), `StrategistLineTest` (6).
  - Four new cases in `OpenAiCompatibleStrategistTest` (14 in all).
- `NativeVoiceGameTests`, its entrypoints narrowed and restored after each run: all seven fixtures in each of three runs.
  - The fixtures: the owner on a gather; a bystander in private and in public; an opponent's coordinates refused; a failure; coalescing; a stopped player; the voice off.
  - Two of those runs also held `SocialGameTests`, `NativeGazeGameTests` and `MannerismGameTests`: 21 of 21 each.
  - Earlier runs, while the fixtures were being written, failed on three things, each fixed in the fixture:
    - a native player's own record is its identity, so the lane admits its controller only with public chat on;
    - its ambient greeting was heard among the replies;
    - the test server runs up to ten times real time while the lane keeps real time (gaps now waited out by parking).
- Negative control: the tier check removed (every listener a controller). The bystander and opponent fixtures fail on the position in their prompts; the other five pass.
- The full native suite on `3d7c7f4`: 385 of 387, every voice fixture passing.
  - Failed: `NativeLifeFirstGameTests.atNightItLeavesItsBuildForItsOwnBedThenBuildsOnInTheMorning` ("Its body") and `NativePortalCampaignGameTests.goalClimbsOutOfAPitBelowItsWayBackWithNoPickaxe` (still in the pit at the end). Neither was on the open list.
  - Their two classes alone, twice on each build: on the base `385a6c2` 54 of 54, then 53 of 54 (the bed fixture again, "Its body"); on `3d7c7f4` 54 of 54 twice.
  - So both are intermittent, outside the voice lane, and the bed fixture's failure predates it. Open.
- Opt-in live runs with a key from the environment, three of three (`ClaudeStrategistLiveTest.aRealReplyToWhatAreYouDoingNamesTheLogsItIsChopping`):
  - Each reply named the logs it was chopping, its goal and its three logs cut, and gave no place to a listener who may not know it.
  - 1,058 to 1,059 input tokens (833 from the cache once) and 63 to 101 output, in 3.6 to 6.8 s.
- Evidence: [E-20a](evidence/E-20a.md).

## Support reconstruction — 24 October 2026

On base `fa8c3ac` (`claude/modest-faraday-r3spro`), reconstructed the lost support-batch scope on `codex/rebuild-support-integration`. The only production changes fix ModelGateway cleanup after caller cancellation and overflow-safe token accounting. Both dedicated regression tests fail on the unchanged base gateway and pass after the fixes.

Linux x64 / OpenJDK 21.0.2 standalone validation: **64 support tests in 22 classes + 145 selected original Java tests; 34 Python checks; zero skips**. The real SQLite migration resources are included. File and directory symlink rejection is exercised without a permission skip. [Sanitized XML, source hashes, commands and limitations](../tools/support-batch-05/HANDOFF.md) are retained. This is a new bounded run, not reuse of the missing commit's historical totals. Full Gradle/provider SDK/native/client/playthrough qualification was not completed; no release gate or parent checkbox is advanced.

## Current regression — 22 October 2026

Linux x64 cloud container, OpenJDK 21, pinned Minecraft 1.21.1 / Fabric Loader 0.19.5 / Fabric API 0.116.17. Branch `claude/modest-faraday-r3spro`.

- Combat milestones 1, 2, 4 and 5 (E-41b, E-41c, E-41e, E-41f), the bunker's first stage (M-06b), pets (E-36, E-37, E-38), design uniqueness (E-30) and live run 70, on `6db4b3b`, `856cfe8`, `56c022f`, `a1f044f` and the commit after it ("final", 2026-10-28 to 2026-10-29).
  - JUnit (light runner, final):
    - `MeleeTest` 5 of 5, `TendenciesTest` 3 of 3, `FightOddsTest` 5 of 5;
    - `LearnedMeleeTest` 4 of 4, `CombatProposalsTest` 3 of 3;
    - `BunkersTest` 2 of 2 (the planner digs the hideout out in simulation), `DesignFingerprintTest` 3 of 3.
  - The baseline-duel benchmark (`NativeDuelBenchmarkGameTests`, run apart from the suite, each run alone):
    - 0 of 20, then 13 of 20, then 41 of 200, each failure fixed in turn (see [E-41b](evidence/E-41b.md)); then 200 of 200 [0.981, 1.0], twice.
    - After a1f044f: 55 of 100 once the shield was taken at once (the jump's swing never landed), 50 of 50 once a strike under way was finished, 200 of 200 [0.981, 1.0] (r6); final, 200 of 200 [0.981, 1.0] (r8).
    - With no shields: 1 of 200, then 20 of 50 once the critical is wound up; 24 and 25 of 50 with the step back as spacing; final, 28 of 50 [0.423, 0.688] (q7). The control, baseline against baseline: 102 of 200, then 54 of 100; final, 48 of 100 [0.385, 0.577] (c3).
  - The declared opponents, with each part's control off (see [E-41c](evidence/E-41c.md)):
    - the turtle: stalled at first (t1 to t4); 52 of 60 with tendencies against 33 of 60 without (t12, t13); then 60 of 60 either way (t15, t16); final, 60 of 60 either way (t19, t20);
    - the spammer: 100 of 100 with tendencies on and off, then 50 of 50 either way; final, 50 of 50 either way (sp6, sp7);
    - a runner: caught in 189 ticks on average with prediction on and off; then, running along the walls, 33 of 40 in 1207 ticks with prediction against 28 of 40 in 1932 without; final, 31 of 40 in 1500 ticks with prediction against 32 of 40 in 1353 without (ev5, ev6): no gain.
  - The melee mechanics suite (`NativeMeleeMechanicsGameTests`, apart; strike, strafe, shield, step back, get away, eat, of twenty each): m1 17/0/20/0/9/0; m2 17/20/20/0/18/20; m5 20/20/20/0/18/20; m7 20/20/20/20/17/20; m9 the same; m10, the flee keeping its very turn, 16 in the getaway; final, 20/20/20/20/20/20 (m11). Every run stopped clean.
  - Narrow native runs:
    - `NativeBunkerGameTests` b2: 1 of 1, the hideout dug, lined and furnished exact (345 blocks) and walked down to. Run b1 was cut short: the worktree was compiled while its server ran.
    - `NativePetGameTests` p4: 1 of 1. Runs p1 to p3 failed and were fixed in turn:
      - p1: no playstyle, so no routine;
      - p2: the tag's lettering said as kit naming;
      - p3: the fixture killed the wolf the tick it was named, and the naming was blocked for reconciliation; and a pet's death went unheard, as fixtures run their own runtime and the mod's death hook does not reach it.
  - Full suite run 51 on `a1f044f`: `./gradlew build` passed (771 JUnit results, four skipped, none failed); the GameTest run did not finish inside its 70 minutes, sharing four cores with the benchmarks and the live run, so it gives no verdict.
  - [Live run 70](evidence/live-run-70.md): three players from empty inventories reached iron in about seven in-game days. It found players with no goal not progressing, a hole-up that never ended (fixed) and a suffocation digging out of a block that refilled (open).
  - Found along the way:
    - In a duel, a hard hit sent a player out of its own fight; later, the critical it was hit with made it judge itself outclassed, and it ran for a way out past the arena's wall.
    - Players kept beliefs of each other's health from before a death.
    - The runtime's gate refused the bite a fight chose; a bite called away mid-way blocked the player for reconciliation; a shield worn out in a long fight did too.
    - The shield came up up to five ticks late, held back by the move in hand; mid-jump it then took the place of the swing.
    - A getaway ran into the arena's wall, and along it turned back and forth; and its trial started in corners with no room to get away (it now starts with room behind).
- Chores in a work area (E-01, E-02, E-03, E-06), the auto-smelter (M-01d) and the pasture's cattle (M-06a), on `dbea53e` and the working tree committed after it (2026-10-28).
  - JUnit (light runner): `LightingTest` 3 of 3; `MachinesTest` 2 of 2 with `PlacementTest`, `GeneratorsTest`, `BlockSpecTest` and `BuildNeedsTest`, 19 of 19; `CompoundsTest` 11 of 11 (the doorway two wide); `RanchTest` 10 of 10.
  - Narrow run c1 (the cattle four times, the seed-build and base classes): 9 of 11. The seven seed-build fixtures and the base fixture passed, among them the one stuck in run 49 (#82's scaffold fix). The cattle 2 of 4: both cows pressed into the one-wide doorway's mouth and neither got in.
  - Runs e1 to e4 (light, tree farm, patch, delivery, smelter, the cattle four times): failed and fixed in turn. The tree farm planted under logs still standing and its ordered gather blocked; the patch said three mined of six, as a mine was credited only while still the one planned; the delivery fixture crashed the server on an `orElseThrow`; lighting ranked below its own progression, and its first scan never came, the time since `Long.MIN_VALUE` overflowing. Run e3: tree farm, both patch fixtures and the three delivery fixtures pass. Run e4: lighting (five torches, the area lit) and the smelter (built exact, eight raw iron out as eight ingots) pass. The cattle 3 of 4 in e1, e3 and e4, failing on the gate and on a cow out before it shut.
  - Run c2 (the cattle four times and the ranch fixture), with the doorway two wide, given-up animals tried again and a missing one fetched again: 5 of 5.
- E-16a (enchanting), E-16b (brewing), E-16c (netherite), E-39i (blast exposure) and E-05 (fishing), on `39978c4` and the working tree committed after it (2026-10-28).
  - JUnit (light runner): `EnchantingTest` 4 of 4, `BrewingTest` 4 of 4, `NetheriteTest` 4 of 4, `BlastExposureTest` 3 of 3.
  - Narrow native run d1 (the enchant, brew, netherite, kit-name, compound, base and seed classes) did not finish: the main classes were recompiled while it ran, and the server crashed on a class gone from under it (`NoClassDefFoundError: NativeBrewAction$Mode`). Not a fault of the code; no results taken from it.
  - Run d2 (enchant, brew, netherite, blast): 3 of 6. Passed: brewing three potions of fire resistance at a stand it put down, from bottles it filled; debris to a netherite sword with its Sharpness III kept; nothing enchanted short of thirty levels. Failed: the sword enchanted, but the fixture checked what it said a tick before the finish hook said it (fixed in the fixture); both blasts read 0 taken, as the crystal went off within the three seconds a player who has just joined is spared all harm (the fixture now waits four seconds and reads health in the blast's own tick).
  - Run d3 (enchant, blast, fish): 5 of 6. Both enchant fixtures; the blast reckoned and taken alike, 9.17 in the open and 1.0 behind an obsidian wall. The fish fixture failed: with no ranch, field, build or bases its life-first needs never ran.
  - Runs f1 to f3 (fish): failed and fixed in turn: fishing added to the goal's hunt and its look for food; the fish skill let act by the body; the bobber's water read from its block or the one below; the table for a rod left down while it makes one.
  - Run f4 (fish, and the pasture's cattle alone with a debugging log): 3 of 3.
- E-45d (the trading hall), `28d63b8` on top of `bf69257`.
  - New JUnit `TradingHallTest` (2), light runner. New native fixture `NativeTradingHallGameTests` (1): a hall of two cells built exact from the items it takes, then a jobless villager set in a cell takes up the lectern across its front and stays there a librarian for thirty seconds. The first runs stopped short of the middle row of a roof over the corridor (the corridor is now open to the sky), found no way to put a bed down facing across a cell two wide (the bed now lies along a cell one wide), and failed on the fixture's own count of the items (a door's upper half and a bed's head come with their partner's item). Then nine runs in a row passing: alone, with `NativeRerollGameTests` twice, and with it, `NativeTradeGameTests` and `NativeBuildGameTests` six times.
  - Found alongside: with the trade and build classes, `NativeRerollGameTests` failed in four of six runs, then two of six more, in three ways. Picking the broken lectern up left Hal's body over the edge of the lectern's spot, and it "stepped back" to where it already stood until the test ended; and once it stood on the lectern, so that breaking it was refused as the block underfoot six times and the reroll gave up with the lectern in the ground. Both fixed in `b4e6609` (another side of the villager clear of it, or off to the middle of a block beside; off the lectern before breaking it): then six of six with the trade, build and hall classes, the reroll alone once. The third way: twice the villager kept its job a minute after its lectern was broken, the lectern and its point of interest gone but its job site still remembered, once with the villager only 13 ticks old at the end. Found with E-45e: the GameTest server sets no simulation distance, and the villager by its chunk's edge stopped ticking when Hal stepped into the next chunk; the fixture's chunks kept simulated in `337e4c4` (below).
- Full suite run 49 on `b5d56b3` (2026-10-28), Linux x64 OpenJDK 21, in a clean worktree: `./gradlew build` 728 JUnit results, 724 passed, four skipped, none failed; native suite 359 of 362. All seven bring fixtures but one passed, the lake crossing's for the first time in a full run, with the cart, the three trading hall fixtures (the hall's repair among them) and the seed-grown cabin that failed in run 48. Failed: the pasture's cattle (open since run 44); `NativeBaseGameTests.aPlayerWithStoneToolsSitesAndBuildsItsOwnCabinThenWaitsForIron`, the cabin stopped after eight steps found no way to reach a roof stair from where Mason stood, ended short and was built at its second go, so its first-go check failed (#82's kind, as in run 22; not this work); and the strolling bring fixture: held by the hall's west front corner, with something in the way of the line straight south, the cheapest line went north a block and came back south beside its own run-up and through the cart's rail, which, joined to the line's return, curved and turned the cart off east when pushed, away from the boat ("the cart … rolled past the librarian"). Fixed after (below): a line no longer comes back onto or beside its own rails or run-up.
- E-45e, the rail line kept clear of itself, `47fa3f7`; E-45d, a hall's beds through its needs from wool it shears, `65da7bd` (2026-10-28).
  - `RailRouteTest` 10 of 10 and `WaterCrossingTest` 3 of 3 (light runner); the new test, a villager in its boat by the hall's west front corner with the line straight south blocked, fails on the old search (the cart's own rail came twice in the line). `BuildNeedsTest` 6 of 6 (a bed's recipe; wool gathered). New native fixture `NativeTradingHallGameTests.aTradingHallsBedsAreMadeFromWoolItShears`: no beds given, shears and nine white sheep about; five sheep shorn, their wool picked up, three beds made and the hall built exact, no sheep killed. `NativeBringGameTests` and `NativeTradingHallGameTests` together, 11 of 11, the strolling librarian brought home on a line of 39 rails that keeps clear of itself and its last line saying "I've left the cart in there with it."
  - Seen alongside: a walk for a wool drop still falling found no route to its block in the air (it was walked to again once it lay); a drop still falling is now waited for (not yet run natively).
- Full suite run 48 on `c98910b` (2026-10-28), Linux x64 OpenJDK 21, in a clean worktree: `./gradlew build` 725 JUnit results, 721 passed, four skipped; native suite 358 of 361. The hall repair fixture passed in a full run for the first time, and the base repair fixture with its new check. Failed: the pasture's cattle (open since run 44); `NativeSeedBuildGameTests.aSevenByNineCabinIsBuiltWithTwoWindowsAside`, the cabin built and then a repair of it ending short, "No way to" reach a block (a seed-grown variant, #82's kind; not this work); and the strolling bring fixture: the librarian was brought into its cell, but when the player took the shutter out of the cell's front to step in for the cart, the librarian, at work in its working hours and bound for its old lectern, walked out through the front in that moment and off across the field. A fixture whose villager's AI is off never moves then; one whose AI is on can. Fixed after (below).
- E-45e, across a lake by boat, and one that strolls kept behind its cell's front with the cart left it, `948a6de` on top of `c98910b` (2026-10-28).
  - New pure `WaterCrossing`: `WaterCrossingTest` 3 of 3 and `RailRouteTest` 9 of 9 (`./gradlew :companion-core:test`). New native fixture `NativeBringGameTests.aLibrarianAcrossALakeIsRowedOverAndBroughtHome`: a lake eight wide across the field and four dirt, too few for a bridge; the librarian, its AI on, held in its boat, rowed over (13 blocks), left in the boat on the water by the far bank, and taken up from the water by the cart on a line laid along the bank (20 rails); no bridge, the lake as it was. `NativeBringGameTests` alone 7 of 7, then the bring, cart, hall, reroll, trade and boat classes together, 17 of 17.
  - For run 48's escape: a villager that strolls is no longer let loose with its cell's front open. The cart is left in its cell (the front's rail taken up, the job block put in across the front where it misses the boat, else the opening shut a moment, then the boat broken over the cart), the boat's item left lying in the cell and logged. The floor's rail is left to every cell. Found on the way, in four runs of the bring class (3, 1, 3 and 3 of 7 failed): the lake fixture's librarian walked off the field (a fence now rings it); the boat broken over the cart set its rider inside the cart's box, not on its top; a dirt shutter at the front's foot fell into the cell (the job block now goes in first where it fits); the villager shoved the cart left in its cell into the front (now broken there first); the cart's item at the bed out of reach from the front's middle, its waits counted by look rather than by tick (now edged in for by the clock, then left and logged); a cart stopped dead against the villager's boat taken for one that rolled past (now put down again for another push).
- E-45d, a trading hall kept whole as its base is, `00cdc66`; and the base repair fixture's race, `1c76d57` (2026-10-28).
  - New native fixture `aBrokenTradingHallIsRepairedAroundTheVillagerInItsCell`: a hall of three of the player's own, a librarian shut in its first cell behind its lectern, three blocks gone (front wall, a lintel, a roof plank). The three put back from what it holds, the lectern and the librarian left as they were. With the base-repair class, 4 of 4; then with the base, base-repair and bring classes, 11 of 11, the base repair fixture's new check (every block of the cabin in place once its repair has begun) passing in both.
- Full suite run 47 on `4f8c3d4` (2026-10-28), Linux x64 OpenJDK 21, in a clean worktree: `./gradlew build` with 725 JUnit results, 721 passed, four skipped (the opt-in live model tests), none failed; then the native suite, 359 of 360. All six bring fixtures passed, the strolling librarian's among them, with the cart, both trading hall fixtures, the ranch and the pasture's cattle, which failed in runs 44 to 46. The one failure: `NativeBaseRepairGameTests`, whose cabin was repaired ("Repairing its cabin, 29 blocks out of place", then "Its cabin is whole again"), but the fixture waited on that last note, which the player's next look at its base overwrote in the same tick ("Iron tools first"), and timed out. A race in the fixture, not touched by this work; the fixture now checks the cabin itself, every block in place once its repair has begun.
- E-45e, a villager that strolls held in a boat and carried in it by the cart, `4f8c3d4` on top of `f5a39b9` (2026-10-28).
  - `RailRouteTest` 9 of 9 (`./gradlew :companion-core:test`; four new: three open over every rail and a run-up of three for a villager in a boat; a step climbed only where its lower column has room for the rider at the slope's top; the line set out only the way that leaves room behind the villager for its run-up; the hall's only blocks at a boat rider's eyes, the wall over the door and the cell's lintel, for halls of 1, 3 and 4 cells). `NativeBringGameTests` alone 6 of 6, then the bring, cart, hall, reroll, trade and boat classes together, 15 of 15.
  - Found on the way, in nine runs of the bring class before it passed: vanilla's riding cooldown (a mob let out of a vehicle cannot ride another for 60 ticks) makes a villager let out of its boat untakeable by the cart for three seconds, which also explains the eight runs of the boat hold backed out below; a rolling empty cart takes up a boat, villager and all, so the boat is now carried, not broken. The rest were fixed in turn: the cart's run-up (three rails for the boat's wide box), a lectern by the villager ruling out every line (the run-up now chosen with the line), a boat put down overhanging the hall's wall, a villager off its block's middle, a boat step in flight read as "no boat", the shutter refused at the front's foot under the boat's overhang (now across the opening), and a loose boat that worked its way out of the cell before it was broken (now broken while it rides the cart).
  - Once, in one of those runs, the iron fixture's floor rail popped onto the cell's bed out of reach from the front (31 rails of 32); open.
- E-45e, an item it cannot walk to left, `6b9544f` on top of `1d87ee9`.
  - The bring's last sweep for what it took up walked at a rail inside a cell shut since, and three blocked walks gave the whole bring up (the iron fixture, once). An item it cannot get to is now left where it lies, not counted against the bring; its pushes, and a cart that rolls past the villager without it, are logged. Two runs of the bring, cart, hall, reroll and trade classes, 12 of 12 each.
- E-45e, a villager that strolls held in a boat, tried and backed out (not committed), after the hold in the cart below. A boat put down beside it (vanilla puts none down where it would overlap a mob or a player, and a boat takes up a mob within a fifth of a block of it), the line laid from where it sat, and the boat broken from behind the cart just before the push. Eight native runs of the bring class with a strolling librarian, every one failing that fixture: the boat held it, but once let go a villager that stepped toward the oncoming empty cart shoved it back (mobs push the carts they bump) before the cart took it up, and the cart rolled back off its rails; and with a lectern of its own by the line in its working hours it once walked where no line could be laid before it was held. The other five fixtures passed with it. The diff is kept outside the repository.
- Full suite run 46 on `d86cdda`, Linux x64 OpenJDK 21: 354 of 359, the river and mined-iron bring fixtures passing in a full suite for the first time. Failed: the pasture's cattle and the keep's roof stairs (#82), both open, as in runs 44 and 45; the ranch ("Two wheat fed: 8 left") and the portal goal's walk back up its staircase ("Well down the staircase when it broke"), both seen before in earlier runs and not touched by this work; and the off-line bring fixture, its cart stopped on the line laid again (open, as in one mix run before). `./gradlew build` on `d86cdda`: 721 JUnit results, 717 passed and four skipped; JAR SHA-256 `d8fb272e019e09762636de4c3c6c99f8eeb0a11140de8c87f8415fa77f840223`.
- E-45e, a villager held in the cart before the line is laid, tried and backed out (not committed). For a villager whose AI is on, which strolls off a line in the minutes it takes to lay: a short line to it with a block across the line past it, the cart pushed into it and stopped against the block, then the rest laid. Six versions in native runs of the bring class, all six fixtures failing in each: the loaded cart, left waiting while the player worked past it, was nudged back off the end of its rails (a loaded cart rolls a long way on a nudge); with a block behind it too it was nudged against that and rolled off once it was taken up; boxed in with no room it was still found off its rails at the push. A fixture with the librarian's AI on also showed a villager walking up to the hall, where its beds are, too close for a line. The flow stays as committed; the diff is kept outside the repository. A villager in a boat, which the player puts down on it, may hold it better (a boat on land barely moves when bumped); not yet tried.
- E-45e, a villager over a river and the iron for the rails, `d86cdda` on top of `a1c0865`.
  - `RailRouteTest` 5 of 5 (one new: a river bridged level with the ground, in the line's order; no line down to water two below; over a puddle a block dearer rather than round it four rails dearer; never a cart or push over water), `PortalRunPlannerTest` 32 of 32 (one new: seventeen ingots mined, fuelled and smelted after the run has no more use for iron, the furnace waited for rather than emptied an ingot at a time) and `BaseSiteTest`, light runner.
  - Two more `NativeBringGameTests` tests: a librarian across a river three wide brought home over a bridge of dirt put down from its bank and taken back after; and no iron but a stone pickaxe, coal, a furnace and ore in sight, the ore mined and smelted before the rails and cart are made. Both passed in the first run of the class that had them; the iron fixture first set its ore flush with the floor, which the player's sight (a ray to the block's middle) does not see from more than three blocks off past the floor and the ore about it, and it went looking in caves until the test ended; its ore now stands as a face, as a cave's wall shows it. That failed run also failed the off-line fixture beside it: the iron fixture's librarian, left standing when it failed 13 blocks off, was the one Hal looked at and brought (each bring fixture now clears the villagers about its hall first). Then the class 5 of 5, and the bring, cart, hall, reroll and trade classes: five runs, of which the first crashed the test server in the river fixture's own check, which read Hal's inventory after its runtime stopped (a dirt block broken over the water had floated off, by the look of it; it is now walked to and picked up, and the check fails cleanly), and the fourth failed the iron fixture (the furnace it put down was never its own, below); then three more, of which one failed the off-line fixture with one of its 64 rails left lying where it was broken (what it took up is now walked to and picked up where it lies, rails as well as the bridge's blocks; the fixture now logs what it is still waiting on); then three runs of the bring, cart, hall, reroll and trade classes on the code as committed, 12 of 12 twice and 11 of 12 once (the off-line fixture's cart stopped short of its cell after the line was laid again; open).
  - A furnace's iron is taken out once the furnace is done (or holds the number), not an ingot at a time: the first pass made seventeen trips to it.
  - The furnace it put down for the iron was not counted as its own when it planned again while the step was running (the steps it had proposed were forgotten at each plan, and with them the step that put the furnace down), so it set about mining stone for another and then logs for a table; its steps toward the iron are now kept until each ends.
- Full suite run 45 on `a1c0865`, Linux x64 OpenJDK 21: 355 of 357, the three bring fixtures, the cart, both trading-hall fixtures (the hall of its own accord in a full suite for the first time) and the reroll passing. Failed: the pasture's cattle (two cows by the pen's doorway; open) and the keep (`NativeCompoundGameTests`), roof stairs not placed (#82, open), as in run 44. `./gradlew build` on `a1c0865`: 719 JUnit results, 715 passed and four skipped; JAR SHA-256 `242515f6c7286f63a7aa54f3e19715f76bf8354a2748a6ab1e02160b8e5dbe6b`.
- E-45e, a villager off the line, `3d85979` on top of `2259a19`.
  - A third `NativeBringGameTests` test: the librarian moved three blocks aside once the cart is down; the line laid again from where it stands, the cart taken up and put down again behind it, the librarian brought home. The first runs found a cart stopped short just past a turn to be pushed from two rails behind it, which ran through the turn into the corridor's wall (from the rail behind it now), the cart's item walked to within two and a half blocks and never picked up (onto it now), and a column with a rail on it counted as no room for a rail. Then three runs alone and three of the bring, cart, hall, reroll and trade classes, 10 of 10 each.
- E-45e, the rails and cart made from its own iron, `8c13a77` on top of `6660beb`.
  - A second `NativeBringGameTests` test: 24 iron ingots, 2 sticks and a crafting table instead of rails and a cart; Hal makes two stacks of rails and a minecart and brings the librarian home with them, every rail and the cart taken back. The first run found its run's progression making an iron sword between one craft and the next, a stick spent (it now plans again at once while it makes them), and the first test, in the same run, stuck at the cell's front, its body over the front's edge after a walk to the block before it (the front's steps are now taken from two back). Then both alone, and twice 9 of 9 with the cart, hall, reroll and trade classes.
- Full suite run 44 on `77a7a5e`, Linux x64 OpenJDK 21: 353 of 355, the bring, cart and trading-hall fixtures and the reroll passing. Failed: the pasture's cattle (two cows by the pen's doorway; open, as in runs 33 and 38 to 41) and the keep (`NativeCompoundGameTests`), four of its roof stairs not placed (#82, open). `./gradlew build` on `77a7a5e`: 719 JUnit results, 715 passed and four skipped; JAR SHA-256 `393b91226cd44060618605fd2788e29584b217d05a567b762eafc398994e64c4`.
- E-45e (bringing a villager home), `77a7a5e` on top of `337e4c4`; the parts in `337e4c4`.
  - New JUnit `RailRouteTest` (4), light runner. New native fixtures `NativeCartGameTests` (1: a pushed cart takes a villager up and rolls eleven blocks into a cell, which it is set down in when the cart is broken) and `NativeBringGameTests` (1: a kept librarian that has traded brought home by minecart into a cell of Hal's hall, its lectern across the front, the door back, every rail, the cart and the dirt taken back). The first runs found the cart pushed back by a body running through it (a push at a walk now), an empty cart that stopped against the villager without taking it up (a gentle push, from two blocks behind), a cart that froze leaving its player's chunk (below), the push refused by the skill gate, pushes counted where proposed, a rail never seen to be broken (the aim now tries a low block's own shape), cobblestone that drops nothing broken by hand, a walk that never came near enough to a rail, and a cart stopped half in the cell's front after the corridor's turns (a nudge). Then three runs of the bring, cart, hall, reroll and trade classes, 8 of 8 each.
  - Found alongside: the GameTest server sets no simulation distance, so a player keeps entities moving only in the chunk it stands in. That was the reroll fixture's last flake (its villager by a chunk's edge stopped ticking, 13 ticks old after 1,200, when Hal stepped over into the next chunk). Fixtures keep their ground simulated (`FixtureGround.simulated`); with that, the reroll, trade, build, hall and cart classes nine of nine six runs in a row.
- E-45d, a hall of its own accord, `c096701` on top of `1d3cf34`.
  - A second test in `NativeTradingHallGameTests`: Mason's cabin set in place by the fixture and recorded as its base, bases on, and a librarian selling a Mending book three blocks off. Mason looks at it in passing, finds it worth keeping, sites a hall of three twelve blocks north of its cabin on the ground it stands on, clear of it, and builds it from the blocks it holds, 204 of 204 in their state; its cabin still its base. Pass first time alone (both tests), then 8 of 8 with `NativeBaseGameTests`, `NativeBaseRepairGameTests`, `NativeRerollGameTests` and `NativeTradeGameTests`. `TradingHallTest` 2 of 2 (light runner), the hall within the width, depth and height it is sited by.
- Full suite run 43 on `1d3cf34`, Linux x64 OpenJDK 21: 350 of 352, the trading hall's first test and the reroll fixture passing. Failed: the portal cast from a lava pool (`goalCastsAWholePortalFrameFromALavaPoolWithoutDiamonds`, its frame not cast in time, as in runs 17 and others; open), and the build short of blocks (`NativeBuildNeedsGameTests`), which set out on its one trip with 77 of the 79 blocks it could place placed; the fixture beside it, the portal cast, ran at the same time 13 blocks off. Not touched by this work; open. `./gradlew build` on `1d3cf34`: 715 JUnit results, 711 passed and four skipped; JAR SHA-256 `4bfd738d8ef414b3a03fdb950966b2cfc177f3b30d53dc63cd0cc3a0ca41de9f`.
- Full suite run 42 on `bf69257`, Linux x64 OpenJDK 21: 351 of 351, every fixture passing (runs 33 and 35 to 41, above, each had one to four failures), with the reroll, trade and aggression fixtures and the cabins and base repair of #82 passing. One run, not two in a row. `./gradlew build` on `bf69257`: 713 JUnit results, 709 passed and four skipped (the opt-in live model tests); JAR SHA-256 `deea22dab443d9aff717c0a19f6341c326f3c8ec393e932d08d29d0fbd78bba1`.
- E-45c (whom to keep) and #82, `bf69257` on top of `55d9560`.
  - `TradesTest` 5 of 5 with Gradle, one new. New native fixture `NativeRerollGameTests` (1): a jobless villager's lectern rerolled to its own end. The first runs found the break refused by the rule against breaking block entities (an empty lectern is now allowed, as an empty furnace is), the reroll ending before the lectern just broken was picked up, the player itself standing where the lectern goes, refused steps asked for every tick unlogged, and the villager jumping the pen from the top of the lectern (the pen is walled three high). Then it passed, given up by its own rule after 25 looks: under the GameTest server's `trade_rebalance` flag a plains novice librarian draws only Smite, Punch and Bane of Arthropods books, none worth keeping; the keep is pure-tested only. Then 14 of 14 with `NativeTradeGameTests`, `NativeStorageGameTests` and `NativeSeedBuildGameTests`.
  - #82: a walk round to the ground beside a block it cannot reach that finds no way is tried next at the next-nearest side of the build. `NativeSeedBuildGameTests`, `NativeBaseGameTests` and `NativeBaseRepairGameTests` 8 of 8, one walk blocked and the next side reached; then seed-build 6 of 6 again. Not yet a full suite.
- E-45a (what a trade is worth) and E-45b (trading), `93ce043` on top of `d3cb788`.
  - New JUnit `TradesTest` (4), with Gradle; the `guide` package 29 of 29.
  - New native fixtures `NativeTradeGameTests` (3): a look and then a sale and a purchase exactly conserved; a sold-out offer left; an overpriced book never paid for. The first run held the trade for reconciliation (the check of what the trades yielded wanted the emeralds from the sales still held after they bought the book) and then crashed the server's tick in the fixture's own check, reading the body taken out for reconciliation; a later run said the trades out of order. Each fixed; then three runs passing, the last with `NativeStorageGameTests`, `NativeKitNameGameTests`, `NativeRaidGameTests`, `NativeLootGameTests`, `NativeBaseGameTests` and `NativeSeedBuildGameTests`, 21 of 23; the two failures seed-build cabins stopped short of their roof stairs (#82, open).
  - New recorded action `native_trade`. Found alongside (E-43): a blocked walk to look at a store where it saw someone cleared what it saw, and the match fixture's look never came (one run); a look now tries again after ten seconds.
- Full suite run 41 on `d3cb788`, Linux x64 OpenJDK 21: 345 of 347, with the four aggression fixtures passing. Failed the pasture's cattle (two cows by the pen's doorway; open, as in runs 33, 38, 39 and 40) and the base repair (`NativeBaseRepairGameTests`), stopped after eight steps failed in a row with no walkable route to its roof stairs (#82, as in two cabin builds of run 40; open). `./gradlew build` on `d3cb788`: 708 JUnit results, four skipped (the opt-in live model tests); JAR SHA-256 `20a5fd6dc75380af6ee35b800c1263694641bc288a2ed9c41b20d9489bd2c4ca`.
- E-41g (hit hard by a player) in play, `d3cb788` on top of `35cb93a`; E-41h (whether a fight is winnable), its reckoning, in `35cb93a`.
  - New JUnit `FightOddsTest` (4). New native fixtures `NativeAggressionGameTests` (4): the first runs failed all three answers (the hit was read from Fabric's `AFTER_DAMAGE`, which gives it before armour and only to the mod's own runtime; a duel's own fight felled the unarmoured opponent before the fixture's hit), then passed 4 of 4 falsely twice: an outclassed player's fight, chosen just before the hit and still being admitted, started after it and felled the held opponent, who came back far off at its spawn (seen in the log; the interrupt now stays owed until the answer runs, and the fixture checks that the duel runs on). Then 4 of 4, and 32 of 32 with `NativeMatchGameTests`, `NativeManhuntGameTests`, `NativeCombatGameTests`, `NativeEdgeFightGameTests`, `NativeSurvivalGameTests`, `NativePaidSkillsGameTests` and `NativeRaidGameTests`.
  - A hit is measured on the native body as the health and absorption it cost (its damage override); a stopped player only notes it.
  - Found alongside and fixed: a hurt player holding golden apples looped on eating one at full hunger; the eat action uses vanilla's rule for food that can always be eaten.
- E-43 follow-up, `2183b0c` and `d3cb788`.
  - Two native fixtures (`2183b0c`): a teammate's take told and counted by both; in a match, an opponent seen at its chest named to its own side and the rest moved. Three runs with the raid and build-needs classes, 9 of 9 each.
  - Full suite run 40 on `2183b0c`, Linux x64 OpenJDK 21: 340 of 343. Failed the pasture's cattle (two cows by the pen's doorway, open as in runs 33, 38 and 39), and two cabin builds (`NativeSeedBuildGameTests` with no seed, `NativeBaseGameTests` with stone tools) stopped after eight steps failed in a row short of their roof stairs, with no walkable route to the ground beside (#82). In their logs, two loops of this slice's own: a bed stowed and then walked back for, and a walk to a base chest inside the unfinished cabin. Fixed in `d3cb788` (beds kept on; only a complete base's chests count; a blocked store, kit naming or bed walk waits a minute); then 15 of 15 with `NativeBaseGameTests`, `NativeSeedBuildGameTests`, `NativeStorageGameTests` and `NativeRaidGameTests`. `./gradlew build` on `2183b0c`: 704 JUnit results, four skipped (the opt-in live model tests); JAR SHA-256 `0bbcee625816a4dab9a759c83e6bb49b75627ce1d1c4d37557135daaeeb34589`.
- E-43 (extended inventory) in play, `fd789ed` on top of `2cc3040`.
  - New native fixtures `NativeStorageGameTests` (2): three runs alone with `NativeRaidGameTests` (6 of 6 each), then `NativeBuildNeedsGameTests`, `NativeLootGameTests`, `NativeKitNameGameTests` and `NativeTeamShareGameTests` with this work, 7 of 7. `WorthTest` and `StorageTest`, 7 of 7 each, one new in each. Not yet in a full suite.
  - New recorded action `native_store`; a store of its own under the roaming rule (`RoamingEdits.ownStoreDenial`); the strategist's report says what it has stored.
- E-16d (named kit), `2cc3040` on top of `52aab8f`.
  - New JUnit `KitNamesTest` (4); with `NameForgeTest`, 8 of 8. New native fixtures `NativeKitNameGameTests` (3): the first run failed two (a player with no work area found nowhere to put its anvil down; the spot is now judged by the one edit decision), then three runs of three alone, then 8 of 8 with the loot and raid classes, and passed in full suite run 39 on `2cc3040`.
  - New recorded action `native_rename`: only the piece's name changes, and exactly the anvil's cost in levels is spent.
- E-44 (raiding in a match), `52aab8f` on top of `4007eec`.
  - New JUnit `RaidTest` (4); `OpenAiCompatibleStrategistTest` 10 of 10 with two new. New native fixtures `NativeRaidGameTests` (3): three runs of three alone, then 18 of 18 with `NativeManhuntGameTests`, `NativeMatchGameTests`, `NativeCombatGameTests` and `NativeEdgeFightGameTests`, and passed in full suite run 39 on `2cc3040`.
  - A fourth fixture, a fellow hunter's chest it sees used never its to raid, in `fd789ed`: three runs alone, with the storage fixtures, 6 of 6 each.
  - Found by its first fixture and fixed: a hunter whose fight ended the hunt was held for reconciliation, as the match took back its tracking compass mid-fight; a hunt's compass is the match's, not counted by the fight.
- Full suite run 39 on `2cc3040`, Linux x64 OpenJDK 21: 337 of 338. Failed only the pasture's cattle, two cows left outside the pen by its doorway (as in runs 33 and 38; open). The hall's south-east tower, which failed in run 38 (#82), passed. `./gradlew build` on `2cc3040`: 702 JUnit results, four skipped (the opt-in live model tests); JAR SHA-256 `7c23feba6ca37fa603f2fad4edc54e9d42da1e0568990e503dfcbf5e319d151a`.
- E-42 (valuables), its first slice, `baa841b` on top of `7ae84d4`.
  - New JUnit `WorthTest` (6). New native fixtures `NativeLootGameTests` (2): passed alone and in full suite run 38 on `7a2738c`. Found by them and fixed: a loot table spreads items over slots, so a container's contents are judged item by item, all of each there is.
  - New recorded action `native_loot`; the roaming rule for containers takes only a structure's container nobody has opened (`RoamingEdits.lootDenial`).
- E-43 (extended inventory), its core, `7a2738c`: new JUnit `StorageTest` (6). Pure only.
- E-40a: one portal for the team, and three fixes from suite runs, `091f470` and `79bb3e7` on top of `b417072`.
  - `RunDivision` keeps the builder of a begun portal over a better pickaxe; the planner's gatherer, with the portal a teammate's, stocks the run's food and wood and waits for it once its own kit is in, not the portal's flint and steel or buckets (`gearIn`). `PortalRunPlannerTest` and `RunDivisionTest` together: 37 of 37.
  - New native fixture `NativeTeamPortalGameTests.theBestPickaxeBuildsTheTeamsOnePortalWhileTheOtherStocksTheRunAndWaitsForIt`: passed three runs of three alone, then with the goal's classes, and in full suite run 38.
  - Found by suite runs 36 and 37 and fixed: trees on an island are those within twelve blocks (`goalBreaksLeftoverLeavesForSaplings` had seen its neighbours' trees); ground open to the sky is never a cave floor (`goalWalksBackUpTheWayItCameWhenItsPickaxeBreaksBelow`: while sky light lagged behind freshly set stone, a wall's top read as a cave, three walks to it left the player stranded, and stranded it would not walk to the iron it then saw); at a flooded shaft's top, its face at the surface and dry ground a few steps off, it climbs out instead of being sent up for air at each bob under (`goalSwimsUpOutOfAFloodedShaftBeforeAnythingElse` drowned so once in a class run).
  - The goal's classes together (`NativePortalCampaignGameTests`, `NativeTeamPortalGameTests`, `NativeBoatGameTests`, `NativeFollowUpGameTests`, `NativeNetherGameTests`, `NativeStrongholdGameTests`): 69 of 69.
  - Full suite run 38 on `7a2738c` (this work with E-42's first slice and E-43's core): 330 of 332. Failed: the pasture's cattle, both cows left outside the pen (as in run 33; open), and the hall's south-east tower, stopped with no walkable route down to take its scaffold down after the hall was built (#82, open). The three fixtures fixed here passed.
  - The build of a first run 38 on `79bb3e7` failed one JUnit test, `AttentionWorkSchedulerTest.deterministicSliceAndDetailedScanBudgetCaps`: selection reads the real clock, and with another compile beside the build the default two-millisecond soft limit ran out after three slices. It now keeps the default caps with room in its soft limit, as its round-robin neighbour does (`7ae84d4`). `./gradlew build` on `7a2738c`: 692 JUnit results, four skipped (the opt-in live model tests); JAR SHA-256 `d939b82da69954b5912a870474776dcbfdb5c0663acd85bcb42e37ce451fdafb`.
- The support batches merged, `b417072`, from `codex/rebuild-support-integration` (`015f271`): ModelGateway's cleanup after a caller cancels and its overflow-safe token accounting, each with its regression test; 22 support test classes; the support-batch tools. Recorded under [Support reconstruction](#support-reconstruction--24-october-2026). Suite run 37 on it, below.
- E-40a: a find shared out and handed over, `b04114d` and `7e6e700` on top of `fa8c3ac`.
  - New JUnit `HandOversTest` (3). New native fixture `NativeTeamShareGameTests.aFindIsSharedOutByWhatEachLacksSaidAndHandedOver`: passed three runs of three alone, then in suite runs 37 and 38.
- E-33a (where a waiting player looks), `fa8c3ac` on top of `782a25d`.
  - New JUnit `GazeTest` (6). New native fixtures `NativeGazeGameTests` (4, each with its control): passed alone, then in suite runs 36, 37 and 38.
- Full suite runs since the last recorded here, Linux x64 OpenJDK 21: run 35 on `782a25d`, 321 of 324 (failed: the bed fixture's second night, open; a cabin's last six roof blocks, #82, open; the ranch); run 36 on `fa8c3ac`, 326 of 328 (failed: leftover leaves for saplings and the walk back up, both fixed in `79bb3e7`); run 37 on `b417072`, 325 of 329 (the same two, the keep's last roof blocks, #82, and the ranch). A first run 38 on `79bb3e7` stopped part way when the disk filled: the test world, never cleared between runs, had grown to 21 GB, and it is now cleared before each run; its build had failed one JUnit test (below). Run 38 on `7a2738c`, with E-42's first slice and E-43's core: above. JUnit in the builds of runs 35 to 37: 595, 611 and 678 results, four skipped in each.
- The review of 2026-10-24's slice 5 and the start of slice 7 ([review](review-2026-10-24.md)), on top of `150971f`.
  - F-13, E-08b, M-06a: work kept across a restart. New native fixtures in the new class `NativeWorkRestartGameTests`: `aHutInterruptedByARestartIsTakenUpAgainAndFinished` (Pass in full suite runs 35 to 38) and `aFieldInterruptedByARestartIsTakenUpAgainAndFinished` (Pass in full suite runs 35 to 38). The field fixture's body is shared with `NativeCompoundGameTests.withItsWardStandingAPlayerWatersTillsAndSowsItsField`, unchanged.
  - F-25c9: eating as a person does, new JUnit `SurvivalPolicyTest.aHealthyPlayerEatsOnlyWhatFillsWhatIsMissingAHurtOneTopsUp`; the two reflex fixtures that eat now also check no second apple is eaten (Pass in full suite runs 35 to 38). A shore it could not reach passed over, new native fixture `NativeSurvivalGameTests.inDeepWaterItSwimsToAShoreItCanReachNotTheNearestSealedOff` (Pass in full suite runs 35 to 38).
  - F-25c9: stranded, the place and not the targets; new native fixture `NativePortalCampaignGameTests.goalDigsUpOutOfAChamberAfterAFewWalksFindNoWayToItsTrees` (Pass in full suite runs 35 to 38). A route from beside a cell no one stands in (woken on its bed), found by `atNightItLeavesItsBuildForItsOwnBedThenBuildsOnInTheMorning` in suite run 33 (it failed again in run 35, held at its own bed the second night, and passed in runs 36 to 38). `PlayerRuntime.walksFailed` counts a player's walks in vain for fixtures.
  - F-18: `SocialGameTests.aNativePlayerHurtSaysWhatHurtItAndBlamesNobodyForAFall` hurts a native player of the runtime's own once it is past the few seconds' grace a joining player has; a player made in the fixture and never joined keeps that grace, so no fall hurt it (suite run 33). It passed in full suite runs 35 to 38.
  - Fixtures: the two restart fixtures stop the player between its steps, as an administrator would; stopped in the middle of a scaffold step, the player was held for reconciliation as it should be. The cattle fixture says where the player and its cows stand if it runs out; that showed the cow it led left outside the pasture's wall beside the doorway, and `Ranch` now goes back out through the doorway for it (`RanchTest`, one test changed; the fixture Pass in full suite runs 35 to 37; failed in runs 33 and 38 (run 38: both cows left outside the pen, seven blocks from its gate; open)).
  - E-40a: the division of the run (`RunDivision`, core, new), the share-out of a team's finds (`ShareOut`, core, new), and what a player tells its team of them (`TeamTalk`, core, new; `SocialBrain`'s `TEAM` topic); JUnit `RunDivisionTest` (5), `ShareOutTest` (6), `TeamTalkTest` (3), `SocialBrainTest` (1 new). Not yet in play.
  - Run metrics (`companion-testkit` `RunMetrics`, new; `./gradlew :companion-testkit:runMetrics --args=<log>`): the review's section 5 measures that a server log carries, per player. New JUnit `RunMetricsTest` (7). Baseline, live runs 68 and 69 (before these slices): run 68, the most repeats of one failure on one target within ten minutes 23, work resumed after an interruption 1 of 1, changes of work 0.07 a minute, stuck spells recovered 5 of 5, walks that found no way 2.8 a minute and at most 57 in a row; run 69, 19, 46 of 46, 0.12, 31 of 31, 26.0 and 207.
  - Full suite runs 35 to 38, recorded above.
- The review of 2026-10-24's first slices ([review](review-2026-10-24.md)), on top of `0f03c9f`.
  - `main`'s `4cb2b33` brought in: resume connects a saved body first; the roster reconnects saved players rather than skipping them; the one connected player is the default. The resume message no longer says progression is disabled.
  - F-25c9: its reflexes admitted apart from the edit switch and the idle playstyle. `NativeAutonomyGameTests.defaultPolicyKeepsAutonomyDisabled`, which asserted that with edits off a hungry player did not eat, is now `withEditsOffItStillEatsButEquipsAndMinesNothing`; new `NativeSurvivalGameTests.withEditsOffItStillStepsOffMagma` and `anIdlePlayerStillStepsOffMagmaAndEatsWhenHungry`.
  - F-18: native players in the social lane; hurt speech from the damage's record; a player's own news to an audience. New JUnit `SocialBrainTest.hurtSpeechNamesOnlyWhatTheGameSaysHurtItAndDoesNotRepeatWhileTheHurtLasts`; new native fixture `SocialGameTests.aNativePlayerHurtSaysWhatHurtItAndBlamesNobodyForAFall`.
  - E-11 reopened. `TeamCoordinator`: a direct claim checks its project; completion credits only observed output; every change reported. The runtime saves a stored project's changes through the ordered writer and credits what the player made since its claim; startup holds an uncertain action's task and reservation. JUnit in `TeamCoordinatorTest` (3 new; one changed to pass what it observed) and `SharedProjectStoreTest` (1 new); new native fixture `NativeTeamGameTests.aStoredProjectsClaimAndCompletionAreSavedAsTheyHappen`.
  - Found by running the touched classes: with its work not admitted, the reflexes were evaluated and then dropped before the decision (the three reflex fixtures failed); and builds (`BuildRunner`) counted a walk to a spot to place from each time the next step was asked for, which the runtime does more than once, so spots were given up after one or two walks and the farm and pasture wards stalled with every spot round a block given up. Walks are now counted when they end.
  - The touched classes together: Pass in full suite runs 35 to 38 (run 33: see validation)
  - Full suite run 33 on `150971f`: 316 of 320. Failed: the edits-off reflex and a native player's hurt remark (both fixed in `4b13db3`, below), the pasture's cattle and the bed at night (below). Runs 35 to 38 recorded above. The build and JAR beneath are run 38's, on `7a2738c`.
  - `./gradlew build` passed: 692 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `d939b82da69954b5912a870474776dcbfdb5c0663acd85bcb42e37ce451fdafb`.
- M-06a's fourth stage (the hall and its corner towers), on top of `9bf29b6`, validated with the field's work and the third stage below.
  - New JUnit in `CompoundsTest` (2): the hall's own walls whole and lined, the house inside, a tower at each outer corner, nothing of the other wards' in it; reached only by its own way in.
  - New native fixture `withItsWardsStandingAPlayerBuildsItsHallAndTowersAndWalksInByItsOwnWay`. Pass in full suite runs 33 and 35 to 37; failed in run 38: after the hall itself was built, 952 of 952, its south-east tower stopped with no walkable route down to take its scaffold down (#82, open).
  - Builds (`BuildRunner`): a walk over to a block aims at the ground beside the build at its floor, not its lowest block, and at a place it can stand; the hall's south-east tower had stopped with its walk aimed into the ground under it, a course down at its foundation, and in suite run 32 a cabin grown in the woods stopped with its walk aimed at a spot no one could stand on. A spot walked to a dozen times to place from, never there by the plan's reckoning, is left for another (the hut's last stair in suite run 32). Placed from where it stands after three walks running to the same spot that end in its block but off its middle: 7040 walks, in the hall, on a stair it had just placed. The block it stands in reckoned on top of a stair's step or a slab, not in the stair's own block: in another run of the hall, stood on a stair it had just placed, it walked again to the spot above it more than 4700 times.
  - Every class this change touches together: `NativeCompoundGameTests` with the build and ranch classes, in the full suite runs above
  - Full suite runs with this work: run 33 on `150971f`, 316 of 320; runs 35 to 38 recorded above. The build and JAR beneath are run 38's, on `7a2738c`.
  - `./gradlew build` passed: 692 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `d939b82da69954b5912a870474776dcbfdb5c0663acd85bcb42e37ce451fdafb`.
- M-06a's third stage (the pasture ward), on top of `9bf29b6`.
  - New JUnit in `CompoundsTest` (3): the ward's own walls whole and lined, its pen, its doorway built shut; reached only by its own way in, and from the south only by the doorway opened; the whole ward built by the planner onto a standing farm ward.
  - New native fixture `withItsWardsStandingAPlayerBuildsItsPastureWardAndWalksInByItsOwnWay`. Pass in full suite runs 33 and 35 to 38.
  - Its cattle: `RanchRunner` opens a doorway it is given, runs the ranch, and shuts the doorway from the blocks it took; `Ranch` leads an animal up to a doorway in line and through it in one walk. New JUnit `RanchTest.walledInItLeadsTheAnimalUpToTheDoorwayInLineThenThroughItWithoutStopping`; new native fixture `aPlayerBringsAPairInByThePasturesDoorwayBreedsThemAndShutsItBehindThem`. Pass in full suite runs 35 to 37; failed in runs 33 and 38 (run 38: both cows left outside the pen, seven blocks from its gate; open)
  - Validated with M-06a's fourth stage, above: one build, its classes run together, its suite runs and its JAR.
- M-06a's farm ward field watered, tilled and sown, on top of `9bf29b6`.
  - New JUnit `FieldWorkTest` (8): water first, then the whole field from its margins, round the end of the field by a row it can stand on; what stops it; a pour reckoned by the water seen. `CompoundsTest` now checks the field's soil is free of the ward's blocks, which failed on the plan before the ward's own way in moved a row south.
  - New native fixture `withItsWardStandingAPlayerWatersTillsAndSowsItsField`. Pass in full suite runs 33 and 35 to 38.
  - Tilling and planting (`NativeTillAction`, `NativePlantAction`) take `roam`, asked for only by the field's runner: without an assigned area, the server's roaming policy. With an area, and without `roam`, as before.
  - Builds (`BuildRunner`): a placement it sets out for again two walks after it last did, another between, is made where it walks to, as planned when it set out. The farm ward fixture on the moved way in had walked to and fro for four minutes between a plank's spot and a stone's. Committed to every placement walked to, the keep fixture stopped at 682 to 684 of 687 three times in seven runs (its last roof blocks out of every scaffold's reach: #82, open); committed on the ground only, roofs were left in suite runs 29 and 30 (the keep's last three slabs; a cabin's stairs). Committed only to and fro, the farm ward and the pasture ward fixtures walked to and fro again, at 195 of 480 and 185 of 417, whether the block was planned again on arriving or placed as first planned: the runtime asked for the next step again before each walk began, which took the commitment before it set out. It is now kept until the player stands in that spot or the block is placed, and a repeated ask for the same walk changes nothing. A walk round to a block close by after ten waits was tried for the nine by seven cabin and taken out.
  - Validated with M-06a's fourth stage, above: one build, its classes run together, its suite runs and its JAR.
- M-06a's second stage (the farm ward), on top of `b473cd5`.
  - New JUnit in `CompoundsTest` (3): the ward's own walls whole and lined, its channel; the field reached under its own east wall, or through the keep and under the shared wall, and no other way; the whole ward built by the planner onto a standing keep. The keep's way in is now the same passage helper, with the same blocks.
  - New native fixture `withItsKeepStandingAPlayerBuildsItsFarmWardAndWalksInUnderTheSharedWall`. Pass, alone or with its class five times in a row (the first runs, before the ward had its own way in, left the player shut outside its walls at 411 of 437 blocks), every touched class together twice, and full runs 23 and 24
  - Builds (`BuildRunner`): a block it cannot reach says, as it goes over to it, where it stood. (A break's stance walked to the end only where it was not up on the build was tried and taken out: standing on a scaffold column it then planned its next break again, found it out of reach and waited, 94 times in one run against 13 before, and the life-first night fixture's cabin finished after nightfall.)
  - M-01a (`Ranch`): outside the pen to shut it again (one that slipped out no longer out within reach), it goes two in from the gate, not one: within a block of the cell just inside, it stood in the gateway, not in the pen, and walked there again and again until the fixture's time ran out. New JUnit `RanchTest.oneThatWalksBackInOnItsOwnWhileItIsOutsideIsShutInFromInsideThePen`.
  - Every class this change touches together (eleven classes, 31 tests), twice: the first run failed the life-first night fixture (the break-stance change, since taken out) and the ranch fixture (the gateway); the second, after both fixes, passed 31/31.
  - Full `runGametest` runs 23 and 24 passed 312/312 each. A narrow game-test run of the compound class (the next slice's fixtures) ran on the machine alongside part of each.
  - `./gradlew build` passed: 562 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `227d0b3bf3e659841265dec3f20a8337d8c664926c0dc2323cf97bcb7be3f5ee`.
- M-06a (a walled base: the keep) and fixtures that clean up after themselves, on top of `4d7f19a`.
  - New JUnit: `CompoundsTest` (3: the wall whole and lined; the only way in under it; the whole keep built by the planner, three variants turned three ways).
  - New native fixture `anAiPlayerBuildsItsKeepWalledLinedAndEnteredOnlyUnderTheWallThenWalksIn`: the keep built from the blocks it holds, every block exact, then walked into from outside by the passage, three below the yard, the keep still exact. Pass: alone (the fifth run, after four that led to the fixes), in two of three runs of every class this change touches together (the third 30/30), and in both full runs (310/311 twice, their failures elsewhere)
  - Every build (`BuildRunner`), from what the keep and the combined runs showed:
    - A break it sets out for is walked to the end and made there (it had walked to and fro digging the passage, breaking nothing).
    - The build's floor is its origin's height where it goes below that (on a scaffold one up beside the keep's cabin it was reckoned "up on the build" and waited).
    - In the air, just down off its scaffold, it lands before looking for a way round. Eight route searches made from mid-fall, all "no walkable route", had stopped a cabin within a second (the seven by nine seed fixture once, the nine by seven cabin in run 19).
    - After a step fails, it pauses a second before the next, so that eight failures in a row take eight seconds at least: a cherry cabin had still stopped within a second, its route searches failing every tick.
  - The approach to a distant log in a work area stops beside it, never on it. Two blocks off, a walk of two had stepped up onto the log it was to mine, where it could not break what it stood on (the distant-log fixture, in a run of these classes, where its new failure message showed it; it had failed in runs 19 and 20 as well, the cause not shown then). Its failure message now says where the player stood and what lay round it.
  - Fixtures:
    - **Each its own field.** The test server runs several tests at once, spaced by their structures. Fixtures that lay ground far wider than the small empty structure they named laid it over the test beside them: in one run the night fixture and the repair fixture, two players called Mason, built on one field, and the ranch penned a cow not its own. The base, repair, life and seed fixtures now name a structure of empty ground 120 by 120 (`kindred_gametest:wide`), and the ranch, the keep and the two wide manhunt fields one of 80 by 80 (`kindred_gametest:field`), each with its origin put in from the corner. The server clears each structure, keeps it loaded and walls it round with barriers; the fixtures ask for sky access, as without it the server roofs the structure in barriers too.
    - **Put back.** The same fixtures put back what was there when they end, and take away the animals and items left on it (`FixtureGround`).
    - **Morning.** The distant-log fixture and the manhunt's hunt and kit fixtures start in the morning. A hunter waits for daylight before it goes up for logs, and the test server's day runs on from test to test.
    - The ranch logs what it saw when it gives up fetching, as it did only at its end.
  - Full `runGametest` runs: run 21 passed 310/311 and run 22 310/311, nothing else running on the machine. One failure each, both a build that stopped after eight steps in a row found no walkable route to the ground beside what it wanted:
    - run 21: the nine by seven cabin of E-29a, at 267 of 276, a roof stair (as in run 19);
    - run 22: the cabin of M-01c, at its scaffold's taking down. It was built on its second go, so its check that it was built at the first go failed.
    - Where the player stood is not yet known; the next change logs it. One of this change's runner rules, walking a break's stance to the end, may make this likelier if the stance is up on the build.
  - `./gradlew build` passed: 558 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `80c26aaf6a1ac4768f937bd9f4bff2e1743e905d4c55998f0d72241396f430d6`.
- M-02c (staying alive while evading), with the fixes below, on top of `342c1bc`.
  - New JUnit: `EvasionCourseTest` (3).
  - New native fixture `aChasedRunnerNeverRunsTowardItsHomeAndEatsOnlyOnceClear`: a hurt, hungry runner whose home lies straight away from a hunter in sight runs off across, not home, eats nothing while the hunter is within twenty blocks and eats once clear. With each of two controls (no home kept; eating weighed above running) it fails.
  - Full `runGametest` runs with the fixes below: run 19 passed 305/310 and run 20 307/310; this slice's fixtures passed in both, the failures set out below.
  - JAR SHA-256: `e04fe6bf680a4e7555e11af59012c755a5493a734908e0adacdd3222c477048b`.
- Three fixes from the full runs, on top of `342c1bc`.
  - M-01a: a cow hung on the fence beside the pen's gate is brought round in line with it again from outside, twice at most, before it is given up. New JUnit: `RanchTest.oneHungOnTheFenceBesideTheGateIsBroughtRoundInLineWithItAgainFromOutside`.
  - Builds (M-01c's trip, every build): a stone trip with no way on tunnels away from the site, else waits for its set-aside spots, before ending without its stone; and when all else is built, a build goes back once to the cells it gave up on as it went.
  - Full `runGametest` runs, with M-02c's change: run 19 passed 305/310 and run 20 307/310. Nothing else ran on the machine during run 20; the keep's pure test (M-06a, not in this tree) ran beside part of run 19. The failures:
    - **The portal cast** (both runs): `goalCastsAWholePortalFrameFromALavaPoolWithoutDiamonds`, the cast frame not made in time, as in run 17.
    - **The distant log** (both runs): `autonomousApproachAndMineDistantScopedLog`. One more fixture moved where each test stands, and this one now stood 26 blocks east of the seven by nine cabin fixture of E-29a, which had just run, inside the ground that fixture lays (stone and dirt up to six above the test's floor) and leaves behind. In run 18 it stood 78 blocks off and passed. It passed alone, and with the manhunt class (12/12). (Later: that ground was put back once the cabin fixture ended, and the fixture failed again; with a fuller failure message it was seen to have stepped up onto the log it was to mine. See the M-06a entry above.)
    - **The ranch** (both runs): in run 20, the player went after a cow standing on ground another fixture had left five blocks above the pen, and a cow not of its pair ended in the pen ("Both cows penned: 2" failed on which cows). In run 19 the ranch ended at once with "No cows in sight to bring in" as it drew the cows from inside, no cow given up, though the look at its end saw both just outside the gate; why is not yet known. The re-line below came into neither run.
    - **Run 19 only:** the build-needs fixture set out for logs with 77 of the 79 blocks it held placed, the rest not traced; the nine by seven cabin stopped stuck on its roof with no walkable way down at 272 of 276.
    - This change's other fixtures (the cabin of M-01c, the life fixtures, the build classes) and M-02c's passed in both runs.
  - `./gradlew build` passed: 555 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `e04fe6bf680a4e7555e11af59012c755a5493a734908e0adacdd3222c477048b`.
- E-29a (builds grown from a seed block), on top of `85507e4`.
  - New JUnit: `BuildStyleTest` (6).
  - New native fixtures (`NativeSeedBuildGameTests`, six):
    - `givenACherrySeedItGrowsACherryCabinOfItsWorldsOwnPlanAndBuildsItExact`: given a cherry log as its seed and as much of each block as any cherry cabin takes, Mason grows its cabin in cherry on its world's own plan and facing, not the first plan, and builds it exact; its own repair check finds it whole.
    - `withNoSeedItGrowsItsCabinInTheWoodItHasToHand`: with no seed, holding spruce, it grows a spruce cabin.
    - Four fixed shapes, each turned another way: nine by nine under a flat roof, nine by seven, seven by nine with two windows a side, seven by seven laid out the other way about.
  - Found on the way: a nine by nine cabin's gable stopped short of its last ridge slabs, out of reach from the builder's scaffold. No gable now spans more than seven, and a cabin nine by nine is roofed flat.
  - The base, repair and life fixtures build the first plan in oak, as their bills are made for.
  - Full `runGametest` runs: run 18 passed 308/309 and run 17 307/309; the three failures, none in this slice's code, are set out in [E-29a](evidence/E-29a.md). `./gradlew build` passed: 551 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `a797ab283fb69f6c6406cce0a86da4167ce4ec3de18b965249ea62df19167a8b`.
- F-25c9 (one weighted list, life first), on top of `cac6f4c`.
  - New JUnit: `LifeFirstTest` (5).
  - New native fixtures:
    - `atNightItLeavesItsBuildForItsOwnBedThenBuildsOnInTheMorning`: with its cabin built and a hut under way, night falls; Mason walks to its cabin's bed, sleeps, its spawn set there, places nothing asleep, wakes as its sleep passes the night, and finishes the hut exact.
    - `hungryWithTooLittleToLastItHuntsFirstThenBuildsItsBase`: hungry (8) with one loaf among eight cows, it hunts before it begins its base, until a full bar and the reserve are in hand, then builds its cabin exact.
  - Three hand controls, as in [F-25c9](evidence/F-25c9.md): no life list, food only to the next mouthful, sleep only in a work area's bed.
  - Found on the way: the test server keeps loaded and ticking only its tests' own chunks. Cows beyond them froze and shrugged off every blow after the first; a cabin beyond them unloaded and was never judged for repair. The ground the base fixtures share is now kept loaded, and its stone runs on past the field, after a tunnel dug for stone walked off its edge.
  - Suite runs 13 and 14, before those fixes, failed the cabin fixture twice, the repair fixture once and the ranch fixture once; the ranch's failure (cows that would not come through the gate) is the one seen before this slice.
  - The base and repair fixtures now begin by day.
  - Full `runGametest` runs: run 16 passed 303/303; run 15 passed 302/303, its one failure the ranch fixture's known intermittent one (M-01a); runs 13 and 14, before the two fixture fixes above, failed as described. `./gradlew build` passed: 545 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `d49d4ff2a748c16c5c985bfd4f945dc617960321a840744ec9d9fc935e34912d`.
- E-31a (repair of a player's own base), on top of `6f9b4a9`.
  - New native fixture: `aPlayerRepairsItsOwnCabinWhenAChestIsBrokenAndAWallBlownOut`.
    - Mason builds its cabin as its base from the whole bill, as though gathered, with some left over and no spare chest.
    - One of its chests is broken with nothing left of it, and a blast of a creeper's strength goes off outside its north wall.
    - It sees its cabin out of place, says so, and builds back what is missing: the chest crafted from planks at a table, the wall from what it holds and what the blast dropped. The cabin is exact again.
  - Two hand controls, as in [E-31a](evidence/E-31a.md): no check of its bases, and the climb out from anywhere below its floor.
  - Found on the way: in the blast's crater beside the wall, the player climbed out and went back in to place a floor plank, until the fixture ran out of time. It now climbs out only from off its site.
  - The M-01c cabin fixture passed again with that change.
  - Two full `runGametest` runs in a row passed 301/301. `./gradlew build` passed: 540 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `a8a5664fd429245fdcd61f81da3d7d785ced9f38cfd064e6123c873ae760e85c`.
- M-01c (a player's own base), on top of `5b427bb`.
  - New JUnit: `BaseSiteTest` (4), `aTripEndsOnceEverythingIsInHandHoweverTheLastOfItCame`.
  - New native fixture: `aPlayerWithStoneToolsSitesAndBuildsItsOwnCabinThenWaitsForIron`.
    - Mason has the operator's leave for bases, stone tools, and the cabin's wood but half its logs and none of its stone, on grass over dirt over stone.
    - It chooses a cabin, sites it where it stood, and builds what it holds.
    - In one trip it cuts six logs and digs a staircase down off its site for 62 cobblestone, then crafts the furnace and climbs out.
    - It finishes the cabin at the first go, all 222 blocks exact, then waits for iron.
  - Three hand controls, as in [M-01c](evidence/M-01c.md): no leave, stone only from what is in sight, no way back up.
  - Found on the way:
    - surface stone mined round a tree left nowhere to stand;
    - stairs mined away left no way up;
    - a trip that never ended kept the climb-out from running;
    - a table set down went unrecognised, and a second was crafted from the cabin's planks;
    - the walk off the site before digging ended too close to leave it;
    - a climb out that failed one step ended the build;
    - sent "over to" a roof stair, the player walked onto the roof. Every build now walks over on the ground beside the block.
    - in the first suite runs: the staircase for stone dug six deeper each time stone in sight ran out, down to just above bedrock; a pillar from the route back up was taken down as scaffold from far below; mining at the bottom took its own stair steps; a roof block overhead was always "far", so the walk over to it never ended.
  - With the last fix in, the fixture passed six runs in a row alone, and the house and build-needs fixtures again.
  - The runner's limit on one `runGametest` run went from 25 to 45 minutes: the suite with these fixtures outgrew it once.
  - `runGametest` passed 300/300 twice in a row, the third and fourth of four runs on this tree. The second failed once in the ranch fixture (M-01a), whose choice of animals this change does not touch: Wren saw both cows outside its pen and led neither in; the ranch then passed twice alone. `./gradlew build` passed: 540 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `15af1607a4370846e9ed66a03e47131dec07468d472e168a0d0ce3178a335db6`.
- M-01b (bases in three stages): all three built in game, on top of `5ff7e99`.
  - New JUnit: `BaseProgressionTest` (3); `GeneratorsTest` checks the stages by name.
  - New native fixtures:
    - `anAiPlayerBuildsACabinWithItsFurnitureThenWalksInThroughItsDoor`: Mason builds the cabin from its bill, all 222 blocks exact. These include the door, the bed, the table, the furnace, two chests and a torch. Then, from outside, it walks in, opening the door ahead of it and shutting it behind.
    - `anAiPlayerBuildsATwoFloorHouseThenWalksUpItsStairsToTheBedroom`: Mason builds the house, all 553 blocks exact. Then it walks in through the door, which it shuts behind, and up its staircase to the bedroom.
    - `anAiPlayerBuildsAManorWithItsEnchantingRoomThenWalksUpstairs`: Mason builds the manor, all 972 blocks exact, its enchanting table drawing on fifteen bookshelves as vanilla counts them. Then it walks in and up to the floor above.
  - Three hand controls on the cabin and house fixtures, as in [M-01b](evidence/M-01b.md).
  - Found on the way:
    - A chest is saved with `type=single`, which the blueprint did not say, so the planner tried 782 times to break a chest it had placed right; the stages now state the chest's whole state, and a refused break is given up after three tries.
    - A walk that ended just past a door left it open; it is now shut on arrival.
  - `runGametest` passed 299/299 twice. `./gradlew build` passed: 535 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `cc46e4cc74a77ca0f4ca3614b78524c712bc0ec882674a97f005476d96a765ed`.
- E-08c (a build's needs as a queue) and M-01b's groundwork (bases in three stages), on top of `7423174`.
  - New JUnit: `BuildNeedsTest` (4), `eachStageOfABaseIsFunctionalAndBuiltWhole`, `aDoorAndABedArePlacedByTheirFirstHalfTheRestComingWithIt`; `ConstructionPlannerTest` and `PlacementTest` now use a trapdoor and a sign as the blocks with nothing to be set against.
  - New native fixture: `aBuilderShortOfBlocksBuildsWhatItCanThenFetchesTheRestInOneTrip`. Mason holds about two thirds of a 5×5 hut's 112 blocks. Its own storage, twelve blocks off, holds the torch and 20 cobblestone; it takes them before placing anything. It places all 79 blocks it then holds, then sets out once: 17 logs cut from three trees, planks, slabs and stairs crafted at its table. It finishes the hut, every block in its exact state.
  - Hand controls: four fail as expected (no needs at all, storage not taken at once, no building before the trip, a trip for each item: four trips). The fifth, the build's own blocks counted as a source, does not fail this fixture: its walks to its own corner logs found no route.
  - Found on the way:
    - storage could not be assigned to a native player;
    - a roaming player could use no container at all;
    - the first gather went for the hut's own corner logs;
    - no tree was in sight from inside the walls;
    - looks were counted as planned, not walked;
    - a build without a goal had edits disabled for its gathering;
    - back from the trees, the player waited with no target to walk to.
  - Walks are now door-aware (M-01b): a closed wooden door is passable to the navigator and opened ahead, then shut behind. The full suite runs every walk through this.
  - A clock-dependent JUnit test, `AttentionWorkSchedulerTest.dirtyEventStormCoalescesAndRetainsDueAge`, failed once in the first build of this change, which ran beside another build. The scheduler reads the clock itself, and on a busy machine its 2 ms soft budget for the tick ran out before the test's loop reached the work it looks for. The test's tick now starts a minute ahead of the clock, since the budget running out is not what it tests.
  - `runGametest` passed 296/296 twice. `./gradlew build` passed: 532 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `64de215dd9dceb6de6c1b1d1ed5b0d6282e2c5cecdab54242c28c5b704a1bb7b`, from the final build. The two `runGametest` runs were on the same tree before one doc comment in `PlayerRuntime` was moved and the scheduler test changed.
- M-02b (manhunt roles) and the owner's notes of 2026-10-23 recorded, on top of `bcfca5c`.
  - Native fixtures:
    - `aRunnerKeepsItsDistanceFromAHunterInSightAndFightsOnlyWhenCaught` (new): Rue moves off from Hal, held ten blocks away, rather than cut the tree beside it, and is twenty blocks off within eight seconds; with Hal kept at its heels, Rue turns and strikes it.
    - `aHunterMakesItsKitThenArmourFromItsIronBeforeItHunts` (extended from the kit fixture): from sixteen ingots, a sword, a shield, then an iron chestplate and helmet, worn before any strike; then it hunts the runner down.
    - The compass fixture also checks the runner's pace: reliable, not speedrun pace.
  - Four hand controls, each failing as expected: the runner at speedrun pace, no moving off, no fighting back once caught, no armour made.
  - Found on the way: with moving off reverted, an earlier evasion fixture still passed, since Rue's goal took it exploring away from Hal; the fixture now counts Rue's own move-offs.
  - The ranch (M-01a) sharpened after a calf slipped out of the pen in a suite run: animals led round to the front of the gate first, drawn in by turns from across the pen and from inside the gate, and any that get out brought back; six runs in a row alone.
  - `runGametest` passed 295/295 twice in a row, the second and third of three runs. The first failed once in `goalCastsAWholePortalFrameFromALavaPoolWithoutDiamonds`, which this change does not touch: its player did not see the lava pool on its first look and explored off. `./gradlew build` passed: 526 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `3f41fc536c82b6f5539d2faa631c9007c2f5775e0e65379f2c8295ffda5136e6`.
- M-01a (a ranch), on top of `fc2680e`.
  - New JUnit: `RanchTest` (5), `aPenIsARingOfFencesWithItsGateMidSouthAndIsBuiltWhole`.
  - New native fixture: `anAiPlayerPensAPairOfCowsWithItsOwnWoodAndBreedsThem`. From fourteen oak logs and eight wheat, Wren crafts the gate, 24 fences and a table, and builds a seven-by-seven pen. It leads two cows from across a field into the pen with the wheat in hand and shuts them in. It feeds both (two wheat spent); a calf is born; it goes out and shuts the gate. All three are still penned ten seconds later.
  - Three hand controls, each failing as expected: the food never held on the way (the cows never followed), the animals never fed (no calf), the gate not shut behind.
  - Found on the way: opening the gate at once to leave let a cow out in one run of three; the gate now opens only once nothing stands just inside it, and four runs in a row passed alone.
  - `runGametest` passed 294/294 twice. `./gradlew build` passed: 525 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `ce08294898fb8511f8245846cd871dd7f2464b33118028928dda7e41afc17abe`.
- M-04a (build battles), on top of `583b7ad`.
  - New JUnit: `BuildBattleTest` (4), `aBuildBattleBuildsForItsTimeThenWaitsOnTheVote`, `theTowerPyramidAndLighthouseAreBuiltWholeAndTheirScaffoldTakenDown`.
  - New native fixture: `twoAiBuildersBuildTheThemeInCreativeAndVoteOnEachOther`. Two plots marked out where the operator stands; the theme a pyramid; both AI builders in creative and at work, each only on its own plot; both build sandstone pyramids in a minute; each votes on the other; the best mean wins with fireworks; both leave with nothing and in survival.
  - Four hand controls, each failing as expected: creative's blocks not cleared at the vote, the builder's own game mode not given back, the plots not kept, and creative not allowed to the body (as first written: neither builder moved).
  - Found on the way: the body's controls worked in survival only, and a placement in creative (which uses nothing up) failed the conservation check.
  - `runGametest` passed 293/293 twice. `./gradlew build` passed: 519 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `c7e9b5c1ce4d2ef42768fac4770915843155beaa157632b4661c40e0c50f7017`.
- M-02a (manhunts), on top of `52c50cb`.
  - New JUnit: three manhunt tests in `MatchRegistryTest`, `aManhuntShowsItsSidesAndTheWinningSide`.
  - New native fixtures:
    - `aHunterFollowsItsCompassToTheRunnerAndTheHuntersWinAtItsFall`: the tracking compass handed out at the start, cursed to vanish and pointing at the runner. The hunter follows it round a wall to the runner and fights it (three critical hits). The runner's fall wins it for the hunters, the compass is taken back, and the hunter's own pace comes back.
    - `aHunterMakesItsKitFromItsIronBeforeItHunts`: with three iron ingots, sticks and planks, the hunter makes a crafting table, places it and crafts an iron sword and a shield, then hunts the runner down.
  - Four hand controls, each failing as expected: the needle not followed (the hunter went off on its own goal), no compass handed out, no compass taken back, no kit wanted (it went on branch mining for the route's iron).
  - `runGametest` passed 292/292 twice. `./gradlew build` passed: 513 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `87b987e5aee4edcee90fca99abc0d6cbc0fb883a70dbe633bc703697fd9477d9`.
- M-00b (a match shown to ordinary clients) and M-03a (speedrun races), on top of `8c69eba`.
  - New JUnit: `MatchPresentationTest` (4), `SpeedrunSplitsTest` (3), two speedrun tests in `MatchRegistryTest`.
  - New native fixture: `anAiRunnerRacesFromAFreshStartTimedByVanillaAdvancements`. A runner carrying an item is refused, and so is one without the dragon fight's leave. The race starts with the server's PvP off, which it does not need. The runner is set to the dragon goal at speedrun pace. Two advancements granted in vanilla's place: the iron split timed at 0:00.10 and Free the End at 0:01.10, which finishes it. Its own pace back, and refused again once it has the splits. The duel fixture now also checks what each player was shown: both on the boss bar, Ada 3, 2, 1, Fight!, Victory and Bram the same with Defeat, the bar taken down.
  - Four hand controls, each failing as expected: the fresh-start check (the race proposed carrying dirt), the finish (the race never ends), the pace given back (the runner left at speedrun pace) and the countdown shown once a second (each second shown again every tick).
  - Found on the way: starting a match checked the server's PvP, which a race does not need. Ending a race's goal went through the goal's start, which overwrote the pace just given back.
  - `runGametest` passed 290/290 twice. `./gradlew build` passed: 509 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `1ab0001cc284748c8599f88506ecb1ea15e5ca092fa7a0617bc032bea21fa53a`.
- M-00a (duel matches, the first of the match framework) and four fixtures fixed, on top of `5287416`.
  - New JUnit: `MatchRegistryTest` (5).
  - New native fixtures: `twoAiPlayersFightOnlyWhileTheDuelTheyJoinedRuns` and `anAiPlayerTakenOutOfTheGameForfeitsItsDuel`. A strike at the other player is refused before the match, through its countdown and after its end, with the server's PvP on. With the server's PvP off, no duel is proposed. While it runs, Ada (iron sword) beats Bram (wooden sword, leather chestplate) with three critical hits, as the ruleset predicts. A body taken out mid-duel forfeits it.
  - Four hand controls, each one rule reverted, each failing in its own check: the body's match rule (the strike before the match lands), the server's PvP (a duel proposed with it off), the command hold released at the start (Ada held, Bram wins), and a body's leaving (the duel runs on).
  - Found on the way: the test server starts with vanilla PvP off. The first duel ran with neither player hurt. The first no-gate control passed when it should have failed, since the leaked strike did no harm. PvP off is now its own refusal, and the fixture turns PvP on before its first check.
  - Four fixtures failed once each across the runs on this tree, each for a reason of its own, none of them M-00a's. Each is fixed:
    - `theHealthItBelievesIsWorkedOutFromTheHitsItSawLand` (E-41a): believed 20 after a hit that landed. Its zombie stood in daylight, and a burn the fixture did not control hurt it just before the strike. Inside the damage immunity that followed, the strike showed no hurt flash and was rightly not believed. Set alight by hand, the fixture failed the same way. The zombie now wears a carved pumpkin (no armour), which keeps it from burning.
    - `anAxeOnARaisedShieldPutsItOutOfUseForAHundredTicks` (E-41a): the player died to the zombie first ("slain by Zombie"). Its hits landed while the shield was not yet up or was turned away, before one landed on it. The player now has Resistance V, which takes all damage and leaves blocking and disabling as they are; the zombie wears a pumpkin.
    - `theRingIsFilledAndTheEndEntered` (E-39a): the player walked round the portal's ring for a minute knowing one frame, and never saw the rest. Twelve runs of it alone, with two setups, passed. The cause was not pinned down past the frames never reaching the player's knowledge from its background sweep. Beside the ring, the player now looks it over: every frame it can see from its eyes is known at once (`WorldKnowledge.look`, a bounded box with one sight line a frame).
    - `aHutIsBuiltFromItsOwnBlocksEachInItsState` (E-08b): built, it stood beside one scaffold column and waited for ever on another across the hut. The planner took scaffolding down by height alone, ties going by the scaffold set's hash order of absolute positions (so by where the test happened to run), and gave up when the one it picked was out of reach. Now each column comes down from its top, the highest first, of equal height the nearest. One it cannot reach waits while another comes down, and when none can be reached the planner names the column, so the runner walks over to it with the navigator. New JUnit: `ofScaffoldTopsAsHighTheNearestComesDownFirst`, `aColumnOutOfReachFromHereIsLeftForTheRestAndNamed`.
  - Runs on the way (each the whole suite): 289/289, then 288/289 (the belief fixture), 288/289 (the ring), 289/289, 287/289 (the hut and the axe), 289/289.
  - `runGametest` passed 289/289 twice with all four fixed. `./gradlew build` passed: 500 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `af8c5c2cfaab299886b8551e81e4152919567a8db3eadb53c9f9d3ee5f6f5bdb`.
- E-41a, third slice: each fight recorded and read back, on top of `e26e807`.
  - New JUnit: `EncounterRecorderTest` (3).
  - New native fixture: `aFightIsRecordedAndReadBack`. 40 frames in tick order under the ruleset's name, three hits seen to land, and the believed health falling from 20 to 0. The fight's choices are all there: close in, jump for a critical, wait for the swing, strike critically. A first version put the zombie eight blocks off, where the player never saw it; the record showed exactly that ("lost sight of the target").
  - `runGametest` passed 287/287 twice on the final tree. `./gradlew build` passed: 493 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `64228a08e3037f49a9224e76feab981839cc3e6f7124b51dbce31c4bf043f2fc`.
- E-41a, second slice: opponents' health as a player can know it, on top of `16fb83f`.
  - New JUnit: `HealthBeliefsTest` (4), `armourTakesFourPercentAPointOfWhatIsLeftEffective`.
  - New native fixture: `theHealthItBelievesIsWorkedOutFromTheHitsItSawLand`. A zombie hurt to 10 unseen was believed at 20. After one sword hit it was believed at 14.82 against the server's 4.82, the ruleset's estimate matching vanilla's damage to within 1e-3. Its control, reading the server's number, saw 10.
  - The first two suites failed two goal fixtures, both times (284/286). Each assumed the player knew a zombie's health it had not seen: one zombie spawned wounded, one healed mid-fight behind the player's back. With beliefs the players acted as players would, backing off from a zombie believed whole and finishing one believed nearly dead. The fixtures now stage what the player knows.
  - Two fixtures' expectations changed by design. The tactical observer now sees a zombie set to 14 health at its kind's 20. The weapon-choice fixture tests the finishing weapon for a known health directly, and fights a zombie the player saw no hits on with the sword.
  - `runGametest` passed 286/286 twice on the final tree. `./gradlew build` passed: 490 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `8e24515535e60c59597abafc2ede0ac8674c2a90c3042dd2edfa259235c70a39`.
- E-41a (the combat ruleset and adapter, Milestone 0 of the owner's combat design, in progress), on top of `417473e`.
  - New JUnit: `CombatRulesetTest` (5).
  - New native fixtures (`NativeRulesetGameTests`): `aSwingChargesTickByTickAsTheRulesetSays`, `aShieldBlocksOnlyOnceHeldUpFiveTicks`, `anAxeOnARaisedShieldPutsItOutOfUseForAHundredTicks`, `aSecondHitWithinTheImmunityLandsOnlyItsExcess` and `aStrikeReachesThreeBlocksToTheHitboxAndNoFurther`.
  - Hand controls: under the old four-block rule the far pig was struck; without the cooldown check a shield the axe had disabled was raised and blocking for 49 ticks.
  - Found on the way: a game-test step that fails is tried again the next tick, so the first versions' per-tick checks passed their controls. They now keep the first violation. And the test context's `spawnMob` clears a mob's goals: a zombie spawned with it never swung.
  - The manifest's counts had fallen behind (272 fixtures, 475 JUnit passed); they are brought up to date, and its list of native skills now names all 39 registered (fourteen, `native_stair` and `native_pillar` among them, were missing).
  - `runGametest` passed 285/285 twice on the final tree. `./gradlew build` passed: 485 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `39954f49062c4439e264d67bb866dda5af23a50ebfd104c3a27ce4626d000236`.
- F-10h (a staircase built up as it walks, in progress), on top of `fa05d18`.
  - New native fixtures (`NativeStairGameTests`): `aWallTenHighIsClimbedByAStaircaseInOneMovement` and `inTheOpenEachStepIsSetOnAFillerBlock`. They passed 4 of 4 and 5 of 5 alone on the final tree, the same each time: the wall in 79 ticks, never still more than a tick; the open climb in 43, never still. Each block was its own verified record, in one task.
  - Hand control, with stairs taken out of the route planner: the wall was climbed by a pillar in 138 ticks and the open climb by a pillar and a bridge in 163, standing still up to 8 and 11 ticks at a time.
  - Found on the way: a block placed before the jump stops the player against its side, so the block is set in the air. The flight first ended a step below the ledge, and the walk up onto it waited for another task; it is now the flight's last step. A failed flight set aside the player's own cell rather than its first step's.
  - M-05's rare start that never begins, found and fixed. An earlier pass of this tree failed the kiosk fixture (278/279), and the status line showed the body's chunk not simulated. A native body moved outside its own tick into a chunk nothing kept simulated was never ticked again. Its tickets now follow it wherever it is set down. New fixture: `aBodyMovedOutsideItsOwnTickIsStillTickedWhereItLands`; its control, without the fix, froze exactly as the stall did. See [M-05](evidence/M-05.md).
  - `runGametest` passed 280/280 twice on the final tree. `./gradlew build` passed: 480 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `312e6925eef402f84f8f83d2186e868a9d29795ec87792c999a87195017afd43`.
- E-07e (a piece of gold armour for piglins, in progress), on top of `fe4fb99`.
  - New JUnit: `aPieceOfGoldArmourIsFiveIngotsAndOneCraft`.
  - New native fixtures (`NativeGoldGameTests`):
    - `inTheNetherAPieceOfGoldIsMadeFromTheOreAndWorn` and `outOfTheNetherTheIronHelmetGoesBackOn`;
    - `aPiglinLeavesAPlayerWearingGoldAlone`, with its control `withoutGoldAPiglinGoesForThePlayer`;
    - `noGoldIsMinedWhileAPiglinIsNear`.
  - Hand controls: with the calm-piglin filter off, a strike on the calm piglin was offered for 88 ticks; with the piglin rule off, gold was mined with the piglin about.
  - Found on the way:
    - The game-test server simulates no chunk beyond the player's own, and the framework force-loads only the Overworld's test areas. In a Nether room a piglin one chunk away froze after a few ticks, and the first gold fixture passed with it frozen. The Nether fixtures now force-load their room and count the piglin's own ticks. Real servers simulate five chunks or more around a player.
    - A fixture that failed before taking its piglin away held the next fixture's gold back. Each room now clears leftover piglins first.
    - In the Nether gold counted only within twelve blocks, as the piece has no gate there. One suite failed the piglin fixture that way (276/277): freed 14 blocks from the seam, the player went on with the fortress search. In the Nether with no gold on, known ore up to 48 blocks away now counts.
    - One suite failed the kiosk fixture on M-05's rare start that never begins (276/277). The body had ticked twice and was then no longer ticked by its world. The status line now also reports the world's side; see [M-05](evidence/M-05.md).
  - `runGametest` passed 277/277 twice on the final tree. `./gradlew build` passed: 480 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `1ff2286eeee61721eb286956af1d0049c46d939d9142885aa1bde906f7ce7189`.
- E-07e (hoglins left alone, in progress), on top of `4373072`.
  - New native fixtures: `aHoglinAfterThePlayerIsLeftBelowNotFought` (its control, the rule off, never got up out of reach) and `aHoglinAlreadyOnThePlayerIsFoughtBack`, each 4 of 4 alone.
  - Found on the way:
    - An early version climbed with the hoglin already on it, was knocked off its pillar again and again, and died having never struck back (suite 3, 271/272). Too close to climb, it now fights.
    - `hazardArrivalDuringActiveWorkRevokesWorkWithoutOverlappingControllers` failed once (suite 2, 270/271). The retreat had happened, but an idle wait started before the fixture checked only the latest work. The fixture now notes the retreat while it waits; 3 of 3 alone after.
    - Suite 5 failed the kiosk fixture once more on M-05's rare start that never begins (271/272). The status line showed every gate open but the routine refresh never run, so the player's tick hook did not run. The line now also reports whether the body is ticking.
  - `runGametest` passed 272/272 twice on the final tree (suites 7 and 8). `./gradlew build` passed: 479 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `a5f489fafb2606a622c03e48483f5de0b8acf11ef1be1e08b9e4012f8cd28101`.
- F-25c6: a portal is gone through only on purpose, on top of `189a062`.
  - The fix for the bug found in M-05's suite 1: portal travel was allowed for the whole End goal, so a player working beside a lit portal could be carried through. It is now allowed only while the goal's step goes through a portal.
  - New native fixture: `aPlayerHeldInALitPortalIsNotTakenAcrossWhileItsStepIsNotATrip`. Its control, run by hand on the old rule, was carried into the Nether.
  - `runGametest` passed 270/270 twice. `./gradlew build` passed: 479 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `9327d9b1094424f5305b316d16567015e4727c313448a2432f36d745408c4129`.
- M-05 (schematics read into blueprints and built, in progress), with props for E-08b, on top of `843e643`.
  - New JUnit: `SchematicsTest` (4), `PropTest` (2); `BuildSimulation`, a whole build played through the planner as the runner plays it, now shared by `GeneratorsTest` and `PropTest`.
  - New native fixture: `aStructureSavedByVanillaIsReadAndBuiltTurnedAQuarter`. A kiosk is saved by vanilla's own structure writer, read from the schematic library, and built turned a quarter. Every block matches the original as vanilla turns it.
  - Alone, the build class passed 20 of 24 runs. Two failures were an unrecorded prop, now fixed. Two were a build that never began, its cause not yet known; see [M-05](evidence/M-05.md).
  - Suite 1 failed one fixture this work does not touch, 268/269: `whatTheEndFightStillLacksIsGatheredBeforeGoingDownToTheStronghold`. While digging stone for the End fight beside the fixture's lit Nether portal, the player stood in the portal and was carried into the Nether ("We Need to Go Deeper"); the goal then went on to look for a fortress. It was a real bug, fixed in the entry above: a walk or a dig beside a portal could take a player through by accident while its goal allowed portal travel.
  - `runGametest` then passed 269/269 twice (suites 2 and 3). `./gradlew build` passed: 479 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `61406cbbe87744a864626151779f0f52f916fa49db47df8556e37dc1395f090a`.
- E-08a (blueprints and the construction planner, complete) and E-08b (the native player building, in progress), taking over the world-design prototype ([building plan](building-plan.md)), on top of `08d94cc`.
  - New JUnit: `BlockSpecTest` (3), `BlueprintTest` (2), `PlacementTest` (2), `ConstructionPlannerTest` (14), `GeneratorsTest` (2: the hut, and whole huts of three sizes, each turned four ways, simulated step by step through the planner).
  - New native fixture: `aHutIsBuiltFromItsOwnBlocksEachInItsState`. It passed 5 of 5 alone on the final tree.
  - Found on the way. In the planner: a ridge slab with nothing to be placed against; scaffold columns chosen without checking what they reach; spots the player could not walk to. In the adapter: a navigator bug in every walk (a body over an edge whose goal was the block below it got "no walkable route"); the cell stood on misread over an edge; scaffold recorded before its step landed; a break refused where the server's reach and sight checks differ from the planner's. Each is fixed; see [E-08a](evidence/E-08a.md) and [E-08b](evidence/E-08b.md). Earlier runs of the fixture failed on each in turn (107, 110 and 112 of 112 placed but scaffold left; a crash of the fixture's own message once the runtime had stopped).
  - The core package is `dev.kindred.core.construction`. It was first `dev.kindred.core.build`, which the repository's `**/build/` ignore rule for Gradle output silently left out of git; it was renamed, and everything was run again on the renamed tree.
  - `runGametest` passed 268/268 twice. `./gradlew build` passed: 473 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `6100235e5b84aff944213f634793d17b605be2a1b49e5c5347971743524eef91`.
- E-39h (walled in against the dragon's wings) and E-07d (a long fall broken with a water bucket), both in progress, on top of `067bc69`.
  - New JUnit: `ApproachTest` (3), `FallClutchTest` (3).
  - New native fixtures: `wallsAtItsFeetHoldItOnItsTowerAgainstTheWings` and its control `theWingsFlingAPlayerOffABareTower`; `aLongFallIsBrokenWithWaterAndTheWaterTakenBack`, its control `withoutABucketAFallHurtsAsVanillaSays`, and `offAPillarTheFallIsBrokenWithWaterNotAPearl`. Each passed 3 of 3 alone before the suite.
  - Found on the way: vanilla spares a player that has just joined from harm for sixty ticks, and the first fall fixtures dropped the player inside them (a twelve-block fall hurt nothing). They now wait it out. The native body was already reporting falls to vanilla, so native players take fall damage as any player does. The clutch first waited out the hold after a commanded task; as a reflex it no longer does.
  - `runGametest` passed 267/267 twice. `./gradlew build` passed: 450 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `d7cf2879ee3f2f19d05de831255a6c32fe43d3c06cc41523605e7291989d1139`.
- E-39e (damage), E-39f (ender pearls), E-39g (the bed and recovery after a death in the End) and F-25c8 (the playbook and speedrun pace), all in progress, on `d636fa6` and the working tree committed after it.
  - New JUnit: `DamageModelTest` (4), `PlaybookTest` (4), two `BallisticsTest` cases, an `EndFightPlannerTest` case (the bed before going in), `NeedsAssessmentTest` cases (wool and the bed), a `StrategyAdviceTest` case and two `OpenAiCompatibleStrategistTest` cases (the advised way).
  - New native fixtures: `theFightsWeaponIsTheOneThatDealsTheMost`, `aPearlIsThrownUpOntoALedgeAndLandsThere`, `strandedOnAPillarItPearlsDownClearOfTheCrystals`, `aBedSetDownAndUsedSetsTheRespawnPoint`.
  - Dropped: a cage's roof reached by pearl. In suite 6 the throw the search chose (8 landings in 16 samples, none flagged as harmful) fell through the bars and blew the crystal up; see [E-39f](evidence/E-39f.md). Suites 3 to 6 failed only the pearl fixtures (260/262, then 261/262 three times) as the throw's choice was reworked. Suite 2 is void: a Gradle compile ran while it was running.
  - Suite 7 passed 262/262. Suite 8 failed two fixtures that had passed before:
    - `aHoglinWithLavaAtThePlayersBackNeverThrowsItIn`: a hoglin's toss, which vanilla turns by a random angle, threw the player sideways into the lava. Alone it failed 1 in 12 runs at the new full-charge swing and 0 in 12 at the old 0.9. The edge rule now checks a fan for heavy hitters, and the fixture passed 36 in 36 alone. See [E-39e](evidence/E-39e.md).
    - `theEndFightsBowAndArrowsAreMadeOnTheWayFromWhatItGathers`: all five chickens dropped no feathers (vanilla's 0 to 2 each; one run in 243). It passed 16 in 16 alone, and the fixture now has eight chickens.
  - `runGametest` then passed 262/262 twice (suites 9 and 10) on the final tree. `./gradlew build` passed: 444 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `dd3a045952d6aaf85cc2b2dc5ef545957ff058a07b1eb6817c9ffd31c394e61f`.
- E-39a to E-39d (the single player's End fight: into the End, the bow and the crystals, caged crystals, the dragon and home), all in progress, with F-25c7's queue for every task and review fixes, on `432ecdd`, `3279121` and `4faa7da`.
  - New JUnit: `EndFightPlannerTest` (4), `BallisticsTest` (4), two `StrongholdRunPlannerTest` cases.
  - New native fixtures: `theRingIsFilledAndTheEndEntered`, `withoutTheServersLeaveTheDragonGoalIsRefused`, `aCrystalOnItsPillarIsShotDownFromTheGround`, `wornArmourMidBreakIsNoLostItem` (no control run without the fix), `beforeItsPortalTheEndGoalTakesFeathersOnTheWay`, `aHoglinWithLavaAtThePlayersBackNeverThrowsItIn` (a control run by hand before the fix stood at the edge for 81 ticks; the fixture allows 20) and `underTheSeaWithABoatItSurfacesBeforePuttingTheBoatIn`.
  - The crystal fixture failed twice on its own request counting (a shot asked for while the last was still reserving its slice was refused but counted; then a check for an idle activity that is not yet loaded before the first request); the boat fixture counted the same way. Both now count only requests that were taken, with nothing running.
  - `runGametest` passed 258/258 twice on `4faa7da` (the main tree, then a clean worktree on the commit). `./gradlew build` passed: 431 JUnit results, four skipped (the opt-in live model tests).
  - Staged dragon runs 2 to 6 on seed 8675309 (an End kit and a teleport given by command, so not earned): the island's ten crystals cleared in about three minutes, both cages opened in earlier runs, and in run 6 the dragon killed (Free the End) and the player home after the credits. Recorded in [E-39b](evidence/E-39b.md), [E-39c](evidence/E-39c.md) and [E-39d](evidence/E-39d.md).
  - JAR SHA-256: `97d6c247daf11804eb7d7d3553970f6a3d64ae151cabf83abba3ffb0185062b7`.
- F-25c7 (what a larger task needs, assessed ahead and queued) and F-19e (the strategist's Minecraft guide and follow-ups), both in progress, on top of `a8d8b03`.
  - New JUnit: `NeedsAssessmentTest` (4), `TaskQueueTest` (5), two `StrongholdRunPlannerTest` cases, a `StrategyAdviceTest` case, two `OpenAiCompatibleStrategistTest` cases.
  - New native fixtures: `theEndFightsBowAndArrowsAreMadeOnTheWayFromWhatItGathers` and `whatTheEndFightStillLacksIsGatheredBeforeGoingDownToTheStronghold`. The memory round trip now covers the strategist's queue too.
  - Live consultations (opt-in `ClaudeStrategistLiveTest`, three requests to the Anthropic API): each reply valid, with follow-ups queued that fit the report and nothing it already held.
  - `runGametest` passed 251/251 twice. `./gradlew build` passed: 421 JUnit results, four skipped (the opt-in live model tests).
  - JAR SHA-256: `0a8c250834101bbe5919589aaecf22e0a77a8f111326f352fac72e27743c55bb`.
- F-10g (routes that change on the move, in progress), on top of `b3ae08d`.
  - New native fixtures: `aPillarDroppedInTheHallwayIsRunRoundWithoutStopping`, `twoThirdsOfTheHallwayBlockedAheadIsSlippedThroughWithoutStopping`, `aWitherSkeletonBesideTheWayIsGivenAWideBerth` and its control `walkingStraightPastAWitherSkeletonIsNoticed`. New JUnit: `MobSensesTest` (4).
  - Before the change the hallway fixtures stopped 42 and 35 ticks against the obstacle; after, none.
  - `runGametest` passed 249/249 twice. `./gradlew build` passed: 406 JUnit results, three skipped.
  - JAR SHA-256: `3045bcb96aae0f1bfedc0e81eb28696a75851afa361977c10365224a30537ed6`.
- F-10f (boats, in progress) and F-25c6's memory across restarts, on top of `b1c42bf`.
  - New: `aBoatIsLaunchedRowedAcrossAndTakenBackOnTheFarShore` (native) and `itMakesABoatFromWoodItCarriesButDoesNotWaitForOne` (JUnit).
  - `runGametest` passed 245/245 twice. `./gradlew build` passed: 402 JUnit results, three skipped.
  - Staged development runs 10 to 13 on seed 8675309 (gear and a boat handed over) are recorded in the evidence; they are not earned progress.
  - JAR SHA-256: `ae1126ccf3c55a070ec6d42d40da1e7538d381b332edabc1ba2cc3700e229bb7`.
- F-10e (routes that build and dig, in progress) with F-25c6's Nether exploration and its restart fix, on top of `8732b36`.
  - New native fixtures: `aRouteBridgesAGapAndDigsThroughAWall` (passed twice alone in a stress run) and `aBodySavedInAnUnloadedChunkReconnectsAfterARestart` (blocked for reconciliation with the fix set aside; passes with it).
  - The first suite run failed the route fixture once: another fixture's course left a way round its wall. With a wider clearing, `runGametest` passed 244/244 twice, and twice more on the final source.
  - `./gradlew build` passed: 401 JUnit results, three skipped (the opt-in live model tests).
  - Staged development runs 6 to 9 on seed 8675309 (a portal lit by command, a Nether kit handed over) are recorded in the evidence; they are not earned progress.
  - JAR SHA-256: `128ce112f621f9be39ba21d398d8cba469a4721648926f484c14cbc2bb2ede69`.
- F-25c6 (on from the lit portal to the End portal, in progress), on top of `f69d6dd`.
  - New: `StrongholdRunPlannerTest` (7) and `EyeFlightsTest` (4) pass. Two native fixtures, the portal crossing and a recorded throw, each passed alone in stress runs.
  - The crossing fixture with a debug count showed three dimension transits for one crossing before the fix and one after.
  - Staged development runs (a portal lit by command, kit handed over) on a second dev server, seed 8675309, are recorded in the evidence; they are not earned progress.
  - `runGametest` passed 242/242 twice. `./gradlew build` passed: 398 JUnit, three skips.
  - JAR SHA-256: `641f00c1302bd2c6bf76b116d96b7fb542f4839be4e17dc31b1274893816782c`.
- F-10d's live run: run 69 on `47ae8d8` (seed 8675309, sprinted, about 75 minutes) completed about 4,000 walks with no fall deaths.
- Out of flooded workings (F-25c4, live runs 60 and 69), on top of `3fe5110`, with live run 69 playing from its own worktree.
  - The new fixture drowned 3 of 3 in a stress run with the change set aside; with it, it passed 3 of 3.
  - On the way, the trace showed two more causes:
    - the runtime's own water escape kept choosing dry ground it could not reach and blocked the goal;
    - the nearest dry ground by distance was on top of the rock.
  - `runGametest` passed 240/240 twice. `./gradlew build` passed: 387 JUnit, three skips.
  - JAR SHA-256: `37b236404c8b6075fd953c48db926a47b5e39aa7d868b01b8246dc2c362b88fa`.
- E-10b (skin selector from a skins folder), on top of `47ae8d8`, with live run 69 playing from its own worktree on the same machine.
  - `SkinFilesTest` (3) passed. The new native fixture passed 2 of 2 alone in a stress run. In it a 64x128 image is refused with its reason in the log.
  - `runGametest` passed 239/239 twice. `./gradlew build` passed: 387 JUnit, three skips.
  - In game on a dev client (Xvfb, Mesa), on a second dev server (port 25566, flat world):
    - the selector showed two recoloured skins from the front;
    - picking one dressed Kindred at once;
    - the choice survived a server and client restart;
    - "Own skin" brought back the roster skin. Screenshots in `docs/evidence/artifacts/E-10b-2026-10-21/`.
  - JAR SHA-256: `8dc29103bf7f8122091f219fd0568c659c529b44d11f01c3c2a5b2a2373281b7`.
- F-10d (movement as a player moves), on top of `7cbe228`.
  - The new long-walk fixture failed against the old movement in a stress run: 166 to 170 ticks, no jumps, turns of up to 67 degrees a tick, six to eight reversals. The first version of the change jumped but swung round in the air (up to 180 degrees) and dropped its sprint, with 13 to 15 reversals; a per-tick trace showed why. With the fix: 112 to 114 ticks, seven jumps, at most 8.1 degrees a tick, one or two reversals.
  - The first full suite failed `goalClimbsOutOfAPitBelowItsWayBackWithNoPickaxe` once. Its course reaches into the Recoverer fixture's plot, whose setup can fill the pit's ore with stone. It now runs in a batch of its own.
  - `runGametest` then passed 238/238 twice. `./gradlew build` passed: 384 JUnit, three skips.
  - JAR SHA-256: `e9bbb0a9eb4734bdc54da6728b6f8091970f1c78a56216ff01e4c7b54d003ed7`.
- F-19d (the strategist from any provider), on top of `24709f3`: `./gradlew build` passed with 384 JUnit and three skips, among them 9 new model-module tests (the provider choice, and the OpenAI-compatible transport against a local fake server). The opt-in Claude live tests passed after the refactor. The release jar carries the model module but neither Gson (Minecraft's own is used) nor the Anthropic SDK. No native code path changed beyond how the bridge builds its strategist; the native suite is run with the next change.
- Out of a pit by pillaring, the stick reserve from a farther tree, and charcoal (F-25c4, F-25c5), on top of `e555b95`, with no live server running.
  - New fixtures failed before their fixes: the pit 3 of 3. The charcoal and stick-reserve checks are new behaviour.
  - The first two suites after the pillar crashed the test server: an uncertain pillar step (a drop picked up mid-jump failed the exact inventory check) made the runtime take the body away, and the recover fixture then read a missing player. Fixed by counting pickups, as the fight action does; the recover fixture then passed 2 of 2 alone.
  - `goalPunchesItsWayUpWithNoPickaxeLeft` now checks that the cobblestone never grows rather than staying at 24, since the pillar spends some.
  - `runGametest` passed 237/237 twice. `./gradlew build` passed: 375 JUnit, three skips.
  - JAR SHA-256: `d8996f8ac7cfd595b1fc31ff0ac128e40a81357c9b2c2dc9460ee969d45d3f80`.
- One note per lesson, and notes only from the report (live run 66), on top of `6a5ba9b`, with run 66 and sky-island run 13 playing on the same machine.
  - The memory fixture now also keeps run 66's reworded lesson once.
  - `runGametest` passed 235/235 twice. `./gradlew build` passed: 373 JUnit, three skips.
  - The two opt-in live model tests, run by hand with the new instructions, passed.
  - JAR SHA-256: `6d5e4c91bc7fe4a9bf76daa1b6944de5353887d4dccf3b675ed88c5956b2b5e9`.
- F-11c, renewal of a running native skill's paid slice, on top of `21b8dbf`, with live run 66 and sky-island run 13 playing on the same machine.
  - The new native fixture, obsidian broken with a diamond pickaxe with the test server held to 20 ticks a second, failed 2 of 2 in a stress run with the runtime change set aside ("Cancelled: Stopped or unavailable" after one slice). It passed 2 of 2 with it.
  - `runGametest` passed 235/235 twice.
  - `./gradlew build` passed: 373 JUnit, three skips; six new session tests among them.
  - JAR SHA-256: `19fa1aeefee627c56b7612df37b76df7af3b64e183b74956675584081e238424`.
- Logs at the top of a cut trunk (sky-island run 12), on top of `468e1e7`, with live run 66 and sky-island run 12 playing in real time on the same machine (load average about 2.6).
  - The new fixture failed 3 of 3 in a stress run before the fix, and passed 3 of 3 after it; the campaign class then passed 48/48.
  - The first full suite after it failed two fixtures, 232/234. Two more runs each failed one, `goalWalksBackUpTheWayItCameWhenItsPickaxeBreaksBelow`.
    - That fixture built its rock mass past the edge of the fixture's stone floor. There the plot is open two blocks down, and the foot of its staircase rested on whatever a neighbouring fixture had left. With the new batch the layout moved, the cell was open, the iron drop fell through, and the player followed it into a gap under its own route.
    - The fixture now lays a floor of its own under the mass; the goal is unchanged. It also showed that with no pickaxe, a walk back that cannot start (a two-block step) completes at once without moving and is asked for again until the no-progress rule moves the player on. That is left open.
    - The other failure, once in three runs, was `goalMakesObsidianFromLavaWithPouredWaterAndRecoversTheWater`: its five-second obsidian break was cancelled ("Stopped or unavailable") at the moment it would have completed. It passed in every run before and since; not explained.
  - After the fixture fix, `runGametest` passed 234/234 twice. `./gradlew build` passed: 367 JUnit, three skips.
  - JAR SHA-256: `82a8f2500ae8f932f90daa9a3b14a7e4bb424cece268281947cb09bedb7207b8`.
- Wood first limited to trees in sight (sky-island run 11), on top of `349c270`, with live run 65 and sky-island run 11 playing in real time on the same machine.
  - `runGametest` passed 233/233 twice, with the new fixture.
  - `./gradlew build` first failed one JUnit test, `AttentionWorkSchedulerTest.dirtyEventStormCoalescesAndRetainsDueAge`. Like its neighbour fixed earlier, it read the wall clock separately for the tick start and for each start attempt, and on the loaded machine the tick's soft time budget ran out in between. That test and one other in the class that asserted starts with fresh clock readings now use one reading each; the scheduler is unchanged. Rerun: 367 JUnit passed, three skips.
  - JAR SHA-256: `b92339982654fc7014f14bd91a1236014f252503ba2f48363f7de819566f6d38`.
- Jump crits, the room-for-a-workstation fix and the real-time strategist, on top of `383a932`, with no live server running.
  - `runGametest` passed 232/232 in two consecutive runs, including the new crit fixture. A log line for each fight's hits and crits was added after them and checked with the campaign class (46/46).
  - Before the room fix, one suite run failed the island-outcrop fixture, as it had once earlier today. A stress run of that fixture, ten copies in separate batches, failed 1 of 10 before the fix and passed 20/20 in two runs after.
  - `./gradlew build` passed: 367 JUnit, three skips, which are the opt-in live model tests (the pace benchmark among them, run by hand, see [F-19b](evidence/F-19b.md)).
  - JAR SHA-256: `234c52bfca89053340eea4d5c8af0a372c8c21d2d9856cac3583217aa68823a1`.
- The morning climb out of an island pit (sky-island run 8), on top of `4f2de8d`: `runGametest` passed 231/231 twice with the new fixture, while live run 63 and the sky server ran (load average about 2.4). `./gradlew build` passed: 367 JUnit, two skips. JAR SHA-256: `8ba5672f7c2d3a9cfbf3376272932e106503b393a059f3ecffc84f867ed5210f`.
- The recovery check for casts (sky-island run 7), on top of `3c1c73f`: `runGametest` passed 230/230 twice, with the new fixture, while live run 63 ran on the same machine (load average about 3). `./gradlew build` passed: 367 JUnit, two skips. JAR SHA-256: `40bfa055131af88344327f9b95b335a5944e01526f1a483228149faa2f884223`.
- F-19c (habits and a focus from the strategist), tested on top of `a077a04` with no live server running.
  - `./gradlew build` passed: 367 JUnit results, with zero failures and two skips. The skips are the paid live model tests; run once by hand, both passed, the new one returning focus `FOOD` and habit `MORE_FOOD` for a report with two hunger deaths.
  - `:companion-server-adapter:runGametest` passed 229/229 in two consecutive runs on the final tree, including the three new fixtures.
  - Before the finisher change, one suite run failed `goalFinishesAWoundedZombieInReachRatherThanTurningItsBack` (see [F-19c](evidence/F-19c.md)). That fixture alone passed 12/12 in a stress run both with and without the change.
  - `:companion-testkit:run` passed.
  - JAR SHA-256: `3122034dd6574a470b83e5b8a30ebdad17cdce671532e0ecec6bf080b4cf69cc`.
- Pool skip, leaves pour and coalesced strategist questions, tested on top of `45c40c0`.
  - `:companion-server-adapter:runGametest` passed 226/226 in two consecutive runs. The new cast fixture (water poured beside leaves rather than into them) failed before the fix with the uncertain outcome of sky-island run 5.
  - `./gradlew build` passed: 357 JUnit results, with one skip.
  - The strategist trigger change (a no-progress spell asks at most every two minutes) came after those runs; fixtures never switch the strategist on.
  - On the final tree, three suite runs made while two live servers sprinted on the same four cores (load average about 4) each had one or two timing failures, each time in different fixtures: the gather pause and resume, the break-pickup shaft, the finisher and the island outcrop.
  - With the live servers stopped, the final tree passed 226/226 twice in a row, and `./gradlew build` passed again (357 JUnit, one skip).
- F-19b (optional Claude strategist), tested as an uncommitted tree on top of `ffbb4c4`.
  - `./gradlew build` passed (37 tasks): 357 JUnit results passed, with zero failures and one skip. The skip is the live model test, which runs only with `KINDRED_LIVE_MODEL_TEST` and a key. Run once by hand, it returned validated advice for 1139 input and 591 output tokens.
  - `:companion-testkit:run` passed.
  - `:companion-server-adapter:runGametest` passed 225/225 in two consecutive runs on the final code. An earlier run of the same suite also passed 225/225; it was before a guard for a missing SDK that the fixtures never reach.
  - The two new fixtures: a cave left alone when advised to play safe; climbing out and healing when advised to surface and recover.
  - JAR SHA-256 of that tree: `fd92e9548f7f9521cb83adc5c48982bd8d7925baf44b653bd37e9a96233538da`. The jar nests `companion-model` but not the SDK.
  - Live run 61 (seed 8675309, development, not a release gate) consults the strategist; see [F-19b](evidence/F-19b.md).
- `./gradlew build` passed (37 tasks); 345 JUnit results, zero failures or errors (336 before the F-25c5 planner tests). `:companion-testkit:run` passed its contract checks and `:companion-testkit:runPersonalityDemo` printed all four preference scenarios.
- `./gradlew :companion-server-adapter:runGametest` passed 190/190 in two consecutive runs (188/188 twice before the lava-edge and night-shelter fixtures were added), then 191/191 with the break-pickup shaft fixture, 192/192 twice with the caving fixture, 193/193 twice with the cold-furnace fixture, 194/194 twice with the cover fixture, 195/195 twice with the aquifer staircase fixture, 196/196 twice with the progress watchdog fixture, 197/197 twice with the jump-down fixture, 199/199 twice with the [F-25c5](evidence/F-25c5.md) fixtures (one obsidian cast in place; a whole frame cast from a lava pool and lit without diamonds), 200/200 twice with the F-25c4 fixture for a fight broken off once badly hurt, 201/201 twice with the F-25c4 fixture for digging out of a block in the head space, 203/203 twice with the F-25c4 shield fixtures (closing in on a skeleton, facing a hissing creeper), 204/204 twice with a creeper that lights up mid-fight, and 205/205 twice in a row with a hissing creeper faced when badly hurt and the cast-site fixes (in the run before those two, `NativeDefensivePrerequisitesGameTests.hazardArrivalDuringActiveWorkRevokesWorkWithoutOverlappingControllers` failed once: it races a 40-tick wait against the hazard check, in code this work did not touch; not investigated further). After the tree-fact change the suite passed 205/205 once and failed once on `goalExploresACaveAndMinesIronItCouldNotSeeAtFirst`: the ore was mined but its drop landed a cell beyond, where the pickup walk found no route; the campaign tests then passed four runs in a row. That fixture is intermittent on where a drop lands. Then 206/206 twice in a row with the F-25c4 fixture for walling off a cave the player is no match for, and 207/207 twice in a row with the fixture for holding a passage, then 207/207 twice again with the spare-stick change (345 JUnit) after both tunnel fixtures were made to wait 20 ticks for sky light to settle (each had failed once when the player still counted as above ground on the first tick), and 208/208 twice with the fixture for fighting a mob already in the tunnel (one run before those two failed `NativeAutonomyGameTests.hungryNativePlayerAutonomouslyEats`, "exactly one apple consumed", while the classes were being recompiled under it; not seen before or since). Then 209/209 with the fixture for keeping away from a zombie when unarmed, and 211/211 with the fixtures for taking cover from a skeleton when unarmed and digging out of a block reaching into the head from beside; a second run of that build failed two campaign fixtures: the tunnel-mob fixture once (its first hit knocked the zombie out of reach and the goal walled it off; fixed: a foe it is already fighting a few blocks away still counts as pressing it) and the cave fixture (its iron drop flew out of the fixture's stone block). With the spare-stick reserve raised to four, two full runs passed 210/211, the cave fixture failing in both: its six sticks were now all reserved, so it made no torch, and once more the drop flew out. The fixture now gives nine sticks and a stone block one wider; the campaign class then passed 25/25 twice. Then 212/212 twice with the fixture for walling off a cave with a skeleton in view, and the iron pickaxe made from the first three iron (346 JUnit results). Then 214/214 twice with the fixtures for leaving caves alone until there is a shield and holing up from a provoked enderman. Then 214/214 twice again with the staircase changes (no step over a deep drop or into a danger zone, own pits filled, no jump down among mobs without a shield), which have no fixture of their own. Then the F-25c5 slice (c) fixtures (a cobblestone generator on a floating island, a sapling planted and the grown tree cut, leftover leaves broken for saplings) and the hearing rule for caving without a shield: one full run passed 217/217 and the build 351 JUnit results; the second full run failed the obsidian-from-lava fixture once (allowed to cave again with nothing in earshot, the player walked off while its obsidian was still in the water; fixed: it waits up to five seconds for a valuable drop to clear the water), after which the campaign class passed 30/31 and 31/31 (the one failure: the sapling fixture's grown tree had low leaves round its trunk, and the player set the bottom log aside after two approaches; intermittent). Two full runs on that committed code (`83f546c`) then passed 217/217 each, and two more with sealing skipping openings a mob stands in, with the build (351 JUnit results). Then 217/217 twice more with the climb toward the surface for water, with the build (351 JUnit results). Then 218/218 twice with the fixture for leaving an unprovoked enderman alone (shown failing without the tactical-observer change: the enderman was killed) and the wider staircase danger check, with the build (351 JUnit results). Then 218/218 twice with torches kept out of the dig path and workstations allowed on the step above, with the build (351 JUnit results). Then, with blocks seen past a corner, the sky-island watchdog and search changes, the table pickup and climbing out by hand (two new fixtures), 220/220 in one full run and 219/220 in the other: `goalFightsAMobAlreadyInTheTunnelRatherThanWallingOff` failed once (at ten health with an iron sword it backed off from the adjacent zombie below six health and was killed; see F-25c4), with the build (351 JUnit results); the campaign class alone passed 34/34 before the last change (waiting for a sapling is not time stuck). Then 221/221 twice with the walk back up the way it came, the kit packed before the work below (a spare pickaxe, a table's worth of wood), workstations kept off a sky island's edge and picked back up when dropped, and no staircase through a sky island's last layer, with the build (352 JUnit results). Then 222/222 twice with combat under the goal's one controller (a new fixture finishes a wounded zombie in reach and shows no tactical step cutting in; back-off at a sprint), with the build (352 JUnit results). On the way: the walk-back fixture first failed when mining its ore broke its own staircase (a two-block rise it could not walk) and once when it never saw the ore and a concurrent night fixture had it dig in on the surface (the ore is now in sight at the foot of the stair); the island outcrop fixture timed out when the island-edge placement rule refused every spot on the outcrop (narrowed to columns open to the void) and shared its player's name with the generator fixture (renamed). Then 223/223 twice with the stick reserve sized to the digging ahead, saplings picked up where trees grow only from planting, no walk home when already there, and a cancelled break that only picked up loose items recorded as no effect, with the build (352 JUnit results). One run of the campaign class before that crashed the GameTest server: a break cancelled just after a walk-over pickup was recorded as uncertain, the player was blocked for reconciliation as designed, and a fixture step then read the missing player (the fixture now checks for it, and the test script reports a stale results file or a crash instead of the previous run's results). Then 223/223 twice with a chosen fight or retreat held for a few seconds, no caving while hurt, a climb for food when hurt and out of it, more food for the work below, and no workstation placed on a wall, with the build (352 JUnit results); before the last change the outcrop fixture failed once when its table would not go on the island's edge wall. Then 223/223 twice with backing off along the way it came, cover when a way off fails, a night shelter dug by hand, a fight under way kept against a mob a hit knocked back, no iron pickaxe where there is no ground to dig unless the frame is mined, eight iron ore on the bundled island, and workstations kept off cells an entity overlaps (with a walk to open floor when nothing near will take one), with the build (352 JUnit results). Fixtures adjusted on the way: the break-off fixture's zombie is made whole when the player is hurt (it had been worn down enough to be finished, which the goal now does), the enderman fixture checks the wall in front of wherever the player stands, and the walk-back fixture's rock mass has a wall round its top. Before that, full runs failed the sky fixtures while they were concurrent with each other and with night fixtures (one island's player walked to another island's leaves; night came and it dug in through the island's floor onto blocks left below by other fixtures; a wait of five seconds that `native_wait` refuses); the islands now float twelve blocks up, keep their own daytime, count leaves and stone within eight blocks only, and the build tries other places around the trench when a cell is out of view. A temporary stress class (not committed) ran the cast fixture eight times at once at different spawn positions, three times: 24/24. New since the 19 October gate: [F-25b4](evidence/F-25b4.md) death settlement and vanilla respawn, [F-10c](evidence/F-10c.md) pathfinding goto, [E-03a](evidence/E-03a.md) roaming break, and the five [F-25c4](evidence/F-25c4.md) Nether-portal goal fixtures (obsidian made from lava with poured water; frame placement and ignition from owned blocks; one recorded fight with a mob that is after the player; a fight chase that stops at a lava edge; a night shelter dug and sealed from an empty inventory).
- Earlier runs of this suite on the same branch had two intermittent failures, both now fixed. The night-barricade test hit a tactical retreat and barricade loop beside a frozen zombie while other tests moved the shared clock; a retreat and a barricade now each rest before repeating, and the test keeps its own night and checks the placed block. In the obsidian fixture, the poured water pushed the player off its mining spot; it now holds position while mining. Later the same fixture failed twice in six runs when the mined obsidian stayed in the flowing water filling the hole: the break's pickup timed out, and a later pickup walk into the current was refused and the spot skipped. The goal now picks up obsidian, diamonds, raw iron and flint that a break left lying, but waits until the water is taken back. In the two passing runs after this change the break itself collected the obsidian, so the deferred pickup has not been exercised by a fixture yet.
- `AttentionWorkSchedulerTest.singleUseTokensAndInvalidatedRunningTokenRejected` failed once while a live server ran on the same machine: it read the wall clock separately for the tick start and each start attempt, and the scheduler's soft time budget for the tick ran out in between. The test now uses one clock reading; the scheduler is unchanged.
- A pre-existing livelock was found and fixed: the tactical layer proposed an urgent strike whenever a hostile was observed, even out of reach. Dispatch rejected it and it won again every tick, starving all other work. It is now proposed only when the strike can land.
- Development live runs (not a release gate): a dedicated server on seed 8675309 with `/tick sprint`. One AI player from an empty inventory earned wood, stone and iron tools, smelted iron in its own furnace, a bucket, three diamonds and a diamond pickaxe. It respawned after deaths and recovered its drops. Later runs added a worn iron chestplate, digging in at night, recorded fights won against cave mobs, and dropping surplus stone. A lit portal has not yet been reached live: deaths to cave mobs, creepers and lava still cost each run its tools. Since run 23: fight chases check their footing, creepers are fought hit and run or outrun, and the night shelter is sealed. See F-25c4 for the open steps.
- JAR SHA-256 at commit `34b4c83`: `6f3c2679a6cfedb5138ec9e332056e9d0beebb2bc546255b970c9e77b05a2fa5` (`kindred-mc-0.1.0-SNAPSHOT.jar`). Build, 336 JUnit and 188/188 GameTests were rerun on that commit.

## Vesp renamed Echo (E-10c) — 28 October 2026 (`claude/blissful-fermi-y4tt90`)

On `main` at `91f408a` with the change. Linux x64 cloud container (4 cores), OpenJDK 21.0.12.
- `./gradlew build`: 759 JUnit results, none failed, four skipped (the opt-in live model tests). This includes the new `CanonicalRosterTest` and the updated roster-skin and weapon tests.
- `NativePlayerRuntimeGameTests`, its gametest entrypoints narrowed for the runs (not committed): 3 of 3 runs, all three fixtures each time, including the new `starterEchoReconnectsAPlayerSavedAsVespInsteadOfMakingASecond`.
- The same fixture with the former-name match switched off fails as expected ("Echo's control-deck slot selects the saved Vesp").
- The full native suite was not rerun.
- Evidence: [E-10c](evidence/E-10c.md).

## Accounting periods, activity hours and death conservation — 28 October 2026 (`claude/blissful-fermi-y4tt90`)

F-11d to F-11g and F-07b, on `main` at `f5a39b9`. Linux x64 cloud container (4 cores), OpenJDK 21.0.12.
- Baseline, the full native suite on `main` (`f5a39b9`): 356 of 359. Failed: the portal goal's walk back up its staircase, the off-line librarian bring, and a stone-tools cabin short of its roof stairs (#82). All three are open on `claude/modest-faraday-r3spro`.
- Full suite on `3921f91`, which carries all five slices: 365 of 367. Every new fixture passed: `NativeAccountingGameTests` (6) and `NativeDeathConservationGameTests` (2). F-11c's real-time break and the hazard interrupt passed too. Failed: the pasture's cattle and the keep's roof stairs (#82), the two listed open in that branch's runs 44 to 46.
- `./gradlew build` on `3921f91`: 733 JUnit results, none failed, four skipped (the opt-in live model tests).
- Focused runs, each in a scratch worktree with its gametest entrypoints narrowed (not committed):
  - F-11e, 5 of 5;
  - F-11f, F-11g and F-07b, 3 of 3 each;
  - `NativeDefensivePrerequisitesGameTests.hazardArrivalDuringActiveWorkRevokesWorkWithoutOverlappingControllers` in all eight of those runs, its flake fixed on that branch in `fe4fb99`.
- The clock-behind fixture, trimmed and run on unchanged `main`, failed as the bug predicts: "Activity budget could not be loaded; stopped pending reconciliation."
- Found and fixed:
  - A renewal storm in the last 1.5 s before any slice deadline: a budget write every tick.
  - Continuing a paused native skill ignored the hours and treated a refusal as a fault.
  - Fixtures that hold the server to 20 ticks a second must park again after an early return: each `server.execute` from the IO thread unparks the server thread.
- Evidence: [F-11d](evidence/F-11d.md), [F-11e](evidence/F-11e.md), [F-11f](evidence/F-11f.md), [F-11g](evidence/F-11g.md), [F-07b](evidence/F-07b.md).

## Previous regression — 19 October 2026

The earlier serialized JDK 21 gate passed 179/179 twice on its source version. On the current E-15 source, two consecutive serialized JDK 21 runs passed 182/182 after E-14 outward-expedition and night-return assertions were changed to wait for activity to settle. The runs include portal/restart, actual-arrival hazard observation, observed-Blaze durable native attack, owned-frame assembly and assigned wart harvest fixtures. See [E-15 stabilization](evidence/E-15-stabilization.md).

The current-source `build`, contract demo and personality demo also passed under OpenJDK 21.0.2 (39 Gradle tasks: 9 executed, 30 up-to-date). The contract demo reported 5/5 checks; the personality demo reported all four preference scenarios.

The fixture harness now gives otherwise unpaced `TestServer` ticks a minimum
5 ms duration to allow asynchronous SQLite work to run. This test-only pacing
does not ship in the mod. Empty startup padding was replaced with a real tick
delay; the crop fixture no longer stands inside its crop or cancels its own
harvest. Bounded traversal corrects overshoot, waits for landing, and clears a
descending ledge before braking. The explicit outward-leg fixture prevents a
subsequent autonomous task from replacing its completion status.

Full build and both demos passed (39 tasks: 7 executed, 32 up-to-date). Current
JUnit report aggregate: 329 tests, zero failures/errors; up-to-date test results
were reused. The contract demo passed 5/5 checks and personality demo passed 4/4.
The final JAR excludes GameTest classes and the pacing initializer; its SHA-256 is
`c8c83d0295746a6c69ce8e4f5eba298d883d5f0ea857bc468314527c6bb0a1c6`.

E-15 portal entry/return, exact all-slot/component conservation and cross-dimension runtime restart recovery, policy-authorized owned-frame assembly, assigned Nether-wart harvesting, and an observed-Blaze candidate followed by verified durable native attack now pass native fixtures. E-15 remains open for earned hazard-aware resource trips and physical Blaze Rod acquisition, F-25b production qualification, ordinary-client testing and an earned playthrough. No production release gate is claimed.
Current native increment: [E-14](evidence/E-14.md). Full offline build, 304 JUnit results and all 175 native GameTests pass. Report 2026-10-18. Bounded expeditions, exploration and return planning qualified: waypoint and landmark observation tracking (`WaypointKind`, `Waypoint`); expedition readiness pre-flight checks (>= 14.0 HP, >= 2 food rations, daytime, clear weather, < 32 slots occupied); maximum distance bounding (`DEFAULT_MAX_EXPEDITION_RADIUS` = 64 blocks or custom radius) from home base/shelter anchor; multi-factor return triggers (nightfall and dusk `tod >= 11500`, thunderstorms, critical health <= 8.0 HP, low rations and hunger, full inventory loot capacity >= 32 slots, max radius reached); return route planning and breadcrumb backtracking routing along trail waypoints back toward home anchor via `native_traverse` with priority elevation (`URGENT` for night/storm/health; `PROJECT` for full inventory/dusk/radius); arrival at base detection resetting state to `IDLE_AT_BASE` upon arrival within <= 2.0 blocks; and thread-safe shared team landmark registry (`TeamCoordinator.shareWaypoint`). Four new native GameTests (175 total) and 6 new pure unit tests (304 total). Nether travel (E-15), equipment progression (E-16), and End expedition / Dragon skills (E-39) remain open.

Current native increment: [E-13](evidence/E-13.md). Full offline build, 298 JUnit results and all 171 native GameTests pass. Report 2026-10-18. Establish and maintain home shelter and farm qualified: hoe crafting (wood, stone, iron) and authentic durability wear; native soil preparation (`NativeTillAction`) under `EditPolicy.Kind.PLACE` converting dirt/grass to farmland when within water hydration range (<= 4 blocks); native crop planting (`NativePlantAction`) under `EditPolicy.Kind.PLACE` consuming single seed items with clearance checks; native mature crop harvest (`NativeHarvestAction`) under `EditPolicy.Kind.BREAK` with strict replanting conservation (immediate seed replanting resetting crop to age 0, routing surplus yield to 36-slot inventory); bed placement in designated shelter area; native night and thunderstorm bed sleeping (`NativeSleepAction`) with spawn point anchoring (`player.setSpawnPoint`); and shared multi-step team farm/shelter projects (`FarmHomeProjects`) with task dependencies, stock reservations, single-assignee ownership, and stop revocation. Four new native GameTests (171 total). Bounded expeditions (E-14), Nether travel (E-15), equipment progression (E-16), and End expedition / Dragon skills (E-39) remain open.

Current native increment: [E-11](evidence/E-11.md). Full offline build, 326 JUnit results and all 167 native GameTests pass. Report 2026-10-18. Shared projects and AI-player task assignments qualified: thread-safe multi-agent team coordination (`TeamCoordinator`) with strict task dependency ordering; atomic single-assignee ownership and contention rejection; material reservations against shared stock ledger preventing double-spending; fail-safe revocation and reservation release on player stop or death; periodic lease expiration; durable SQLite Schema 8 persistence (`V8__shared_projects.sql`) with startup crash recovery reconciling unfulfilled tasks and active reservations; PlayerRuntime integration prioritizing team project tasks at PROJECT priority, atomic claim/start dispatch, and completion/revocation runner observation. Four new native GameTests (167 total) and 11 new pure unit tests (326 total). Home/farm establishment and Dragon encounter remain open.

Current native increment: [E-12](evidence/E-12.md). Full offline build, 315 JUnit results and all 163 native GameTests pass. Report 2026-10-18. Personal milestone graph and standing progression policy qualified: pure directed acyclic progression graph (`MilestoneGraph`) with 15 progressive survival milestones (`GATHER_WOOD`, `CRAFT_WOOD_TOOLS`, `MINE_COBBLESTONE`, `CRAFT_STONE_TOOLS`, `CRAFT_FURNACE`, `SMELT_RESOURCES`, `CRAFT_IRON_TOOLS`, `EQUIP_IRON_ARMOR`, `CRAFT_SHIELD`, `SURVIVE_FIRST_NIGHT`, `ESTABLISH_SHELTER`, `SECURE_FOOD_SOURCE`, `MINE_DEEP_ORES`, `CRAFT_DIAMOND_GEAR`, `LOCATE_STRONGHOLD`); dual physical postcondition and historical achievement evaluation distinguishing `PHYSICALLY_MET`, `HISTORICALLY_ACHIEVED`, and `LOST_RECOVERY_REQUIRED` without erasing achievement history; active frontier and recovery frontier discovery; standing progression policy (`ProgressionPolicy`) generating prioritized routine/project recommendations (`native_craft`, `native_smelt`, `native_place`, `native_equip`, `native_mine`, `native_traverse`); PlayerRuntime integration prioritizing progression tool crafting and workstation placement over raw patch mining, and guarding pickaxe requirements; and direct spatial workstation lookups via `body.findNearbyBlock` preventing depletion of the per-tick block scan quota. Three new native GameTests (163 total) and 12 new pure unit tests (315 total). Team assignments, home/farm, and Dragon encounter remain open.

Current native increment: [E-07c](evidence/E-07c.md). Full offline build, 303 JUnit results and all 160 native GameTests pass. Report 2026-10-18. Defensive combat execution, entity retreat, and night shelter qualified: authentic native player attack cooldown ($>= 0.9f$), target reach check ($<= 4.0$ blocks), sightline raycast check, yaw/pitch orientation, and target damage; strict item conservation with at most 2 durability damage to the weapon, and bit-for-bit conservation of all other 35 inventory slots, armor slots, and off-hand slot under single-use `ActionAdmission`; shield blocking with active item mechanics, damage reduction, and synchronous clearing of active item on completion; emergency retreat from ignited creeper fuse ($<= 25$ ticks remaining) at URGENT need 98.0 with single-step verified escape direction away from the threat; emergency night barricade placement under `EditPolicy` at URGENT need 95.0 placing cobblestone block between player and hostile mob within designated work area; and player privacy preservation in combat and single `ActionArbiter` lease compliance. Four new native GameTests (160 total). Parent E-07 remains open for broader survival, night shelter, and team combat integration.

Current native increment: [E-07b](evidence/E-07b.md). Full offline build, 303 JUnit results and all 156 native GameTests pass. Report 2026-10-18. Pure tactical priority hierarchy, read-only threat/weapon evaluation, and bounded combat prediction foundation qualified: pure survival-first priority filter (`SURVIVABLE > EMERGENCY_ONLY > UNKNOWN > INELIGIBLE`) and lexicographic objective ordering (`RESOLVE_IMMEDIATE_SERIOUS_HARM > PREVENT_IMMINENT_IRREVERSIBLE_MATERIAL_LOSS > END_ENCOUNTER_SAFELY > FULFIL_SURVIVAL_OR_TEAM_TASKS > WAIT_FOR_MEANINGFUL_CHANGE`) in `TacticalPriorityPolicy`; dead companion rejection (`health <= 0.0f` -> INELIGIBLE); critical strike candidate gating on physical eligibility; pure combat prediction (`StandardCombatPredictor`) modeling 1.21.1 attack cooldown charge scaling ($0.2 + 0.8c^2$), critical 1.5x on base damage portion only, target-sensitive enchantments (Sharpness, Smite, Bane of Arthropods), target armor mitigation formula, item switch charge resets, 10-tick i-frame non-additivity (`Math.max(0, current - prev)`), unknown enchantment refusal yielding `SurvivalClass.UNKNOWN`, creeper fuse with forced ignition, and multi-enemy accumulated self-damage; read-only native tactical observation in `NativeTacticalObserver` faithfully capturing visible mob health/armor/toughness and 36-slot weapon inventory while strictly preserving player privacy; and shadow tactical evaluation in `PlayerRuntime.beforeNativeTick` executing read-only diagnostics with zero body inputs, zero inventory slot switches, and zero mutations. Four new native GameTests (156 total) and 52 new pure unit tests (303 total). Production defensive combat, active shield blocking, and tactical retreat from entities remain open.

Current native increment: [F-12a](evidence/F-12a.md). Full offline build, 251 JUnit results and all 152 native GameTests pass. Report 2026-10-17. Attention-state policy, fair multi-player round-robin scheduler, and budgeted native candidate planning qualified: pure attention state machine (`AttentionStateMachine`) with states {ROUTINE, ALERT, COMBAT, RECOVERY}, quiet hysteresis, threat freshness knowledge, attack deduplication, and body generation fencing; pure multi-player round-robin scheduler (`AttentionWorkScheduler`) with single-use `WorkToken` pattern, dirty event storm coalescing, soft 2ms time budget, and diagnostic counters; PlayerRuntime integration splitting essential path (unconditional every-tick execution of stop/authority checks, prepaid activity settlement, active runner ticks, immediate hazard retreat, and emergency eating) and scheduled routine planning path; cached routine candidates with conservative cache invalidation on 36-slot inventory fingerprint changes, setup changes, or body generation increments; and shared tick block scan budget (`MAX_BLOCK_CHECKS_PER_TICK = 128`) bounding workstation discovery, resource scanning, nearby mining, and 3D approach traversal. Four new native GameTests (152 total) and 21 new pure unit tests (251 total). Hostile mob combat, defense, shelter, and earned playthrough remain open.

Current native increment: [F-05d](evidence/F-05d.md). Full offline build, 237 JUnit results and all 141 native GameTests pass. Report 2026-10-17. Startup ledger admission barrier, connection callback fencing, and authority preemption qualified (Guides 01 and 02): fail-closed startup ledger scan reading unfinalized action rows (`SqliteCompanionStore.readStartupLedger`), blocking connect and native mutation for companions with unresolved ledger rows; connection token fencing (`ConnectionToken`) preventing stale async connection callbacks from attaching or transitioning after stop/halt/detach; self-swap refused as no-effect with single-take ActionAdmission and `FAILED` ledger state without physical inventory mutation (`NativeSwapAction`); and furnace block entity incarnation validation (`NativeSmeltAction`) refusing mutation when the block entity is replaced. Six new native GameTests (141 total) and 1 new persistence unit test (237 total). Hostile mob combat, defense, shelter, and earned playthrough remain open.

Current native increment: [F-04b](evidence/F-04b.md) and [F-05c](evidence/F-05c.md). Full offline build, 236 JUnit results and all 139 native GameTests pass. Report 2026-10-17. Prerequisites for defensive combat qualified: read-only candidate generation in `PlayerRuntime.evaluateNativeCandidates` proposing `native_swap` operations rather than mutating inventory; durable `native_swap` skill with ActionAdmission and exact 36-slot item component/count conservation; bounded danger observation during active skill execution in `beforeNativeTick` interrupting through `SkillRunner`/`ActionArbiter` cancellation and settlement barrier, preserving goals/checkpoints; delayed callback fencing; and mutation-time furnace authority/claim/revision recheck in `NativeSmeltAction`. Five new native GameTests (139 total) and 1 new core unit test (236 total). Hostile mob combat, defense, shelter, and earned playthrough remain open.

Current native increment: [E-07a](evidence/E-07a.md). Full offline build, 235 JUnit results and all 134 native GameTests pass. Report 2026-10-17. Autonomous health recovery, inventory food management, and environmental hazard retreat qualified: dynamic eating urgency scaling up to 95.0 (`Priority.URGENT`) at critical health (<= 6.0 HP), full 36-slot inventory scanning with automatic hotbar swapping, environmental hazard detection (fire, soul fire, lava, magma, cactus, sweet berries, powder snow) with immediate evasion (need 99.0), registered native retreat skill (`native_retreat`), synchronous stop cancellation, and 100% item conservation under durable accounting. Four new native GameTests (134 total). Hostile mob combat, defense, shelter, and earned playthrough remain open.

Current native increment: [E-04](evidence/E-04.md). Full offline build, 233 JUnit results and all 130 native GameTests pass. Report 2026-10-17. Registry-based crafting and assigned-furnace smelting fully qualified: 2x2 inventory crafting (E-04a), crafting table placement & 3x3 workstation tool crafting (E-04b), stone-tier progression & furnace crafting (E-04c), assigned-furnace smelting & fuel accounting (E-04d), and integrated iron-tier tools (iron pickaxe, iron sword) and shield with tool tier prioritization (netherite > diamond > iron > stone > gold > wood, with hotbar swapping) and end-to-end autonomous smelting-to-iron-pickaxe progression. Strict 100% item conservation and single-take ActionAdmission tracking verified across all operations. Two new native GameTests (130 total). Survival defense, hazards, and earned playthrough remain open.

Current native increment: [E-04d](evidence/E-04d.md). Full offline build, 233 JUnit results and all 128 native GameTests pass. Report 2026-10-17. Assigned-furnace smelting and fuel accounting: authentic furnace workstation interaction (Blocks.FURNACE, AbstractFurnaceBlockEntity), fuel loading and combustion accounting, smeltable ingredient insertion (raw iron/copper/gold, cobblestone, food, logs), output extraction with vanilla XP drops, strict 100% item conservation, durable ActionAdmission (native_smelt) ledger tracking, and autonomous smelting progression (extract_smelt and load_smelt candidates). Five new native GameTests. Iron-tier progression and earned playthrough remain open.

Current native increment: [E-04c](evidence/E-04c.md). Full offline build, 233 JUnit results and all 123 native GameTests pass. Report 2026-10-17. Stone-tier progression and furnace crafting: native mining on stone/cobblestone/pickaxe-mineables with authentic pickaxe wear and durable receipts, 3x3 stone tool crafting (stone pickaxe) at workstation with 100% item conservation, 3x3 furnace crafting from 8 cobblestone, authentic furnace placement into the world under EditPolicy, and autonomous stone progression prioritizing tool upgrades and workstation deployment over raw mining. Four new native GameTests. Furnace smelting, iron progression, and earned playthrough remain open.

Current native increment: [F-25c3](evidence/F-25c3.md). Full offline build, 233 JUnit results and all 119 native GameTests pass. Report 2026-10-17. Autonomous local survival progression linking physical eating, scoped log mining, 3D terrain approach traversal, and multi-step tool crafting progression (planks -> crafting table -> table placement -> sticks -> wooden pickaxe at 3x3 workstation) without human intervention under EditPolicy. Durability wear, exact item conservation, ActionAdmission verification, and stop latching/safety checks verified. Two new native autonomy GameTests. General navigation, furnace smelting, and earned playthrough remain open.

Current native increment: [F-10b](evidence/F-10b.md). Full offline build, 233 JUnit results and all 117 native GameTests pass. Report 2026-10-17. Bounded paid native 3D terrain traversal supporting 1-block step-up jump using native LivingEntity jump physics and safe 1–3 block step-down drop. Profile pass verifies clearance, full support surfaces, headroom and environmental hazards; mid-route dynamic obstruction immediately cancels motion ahead of collision and settles into idle without block alteration; zero teleportation. Four new native traverse GameTests. General navigation, multi-block climbing, furnace smelting, and earned playthrough remain open.

Current native increment: [E-04b](evidence/E-04b.md). Full offline build, 233 JUnit results and all 113 native GameTests pass. Report 2026-10-17. Native player block placement under EditPolicy, proximity workstation discovery, 3x3 workstation tool crafting (wooden pickaxe), unreachable workstation refusal with item preservation, exact ingredient and product conservation, durable ActionAdmission verification, and world/player save/reload persistence. Four new native craft/place GameTests. General navigation, 3D terrain traversal, furnace smelting, and earned playthrough remain open.

Current native increment: [E-04a](evidence/E-04a.md). Full offline build, 233 JUnit results and all 109 native GameTests pass. Report 2026-10-16. Native player 2x2 inventory crafting (oak planks, sticks, crafting table creation), exact ingredient and product conservation, durable ActionAdmission verification, insufficient ingredient refusal, and save/reload persistence. Five new native craft GameTests. General navigation, 3x3 table tool crafting, furnace smelting, and earned playthrough remain open.

Current native increment: [F-08](evidence/F-08.md). Full offline build, 233 JUnit results and all 104 native GameTests pass. Report 2026-10-16. Native player log gathering with survival mining timing, owned tool wear, patch containment, attributable drop collection into inventory, checkpoint resumption after pause/continue without duplicate harvesting, and save NBT persistence. Five new native gather GameTests. General navigation, multi-step crafting, client/crash/zero-human and earned playthrough remain open.

Current native increment: [F-25c2](evidence/F-25c2.md). Full offline build, 233 JUnit results and all 99 native GameTests pass. Report 2026-10-16T01:35:00Z. Bounded native autonomous candidate selection and skill dispatch pass under server edit policy: eating on hunger, equipping armor, scoped log mining in assigned patches, default server policy refusal, and stop latching/cancellation. Drop collection, general navigation, crafting, and earned playthrough remain open.

Current native increment: [F-08b](evidence/F-08b.md). Full offline build, 233 JUnit results and all 94 native GameTests pass. Report 2026-10-16T01:18:14Z. Scoped native log mining with owned tool wear, default server policy denial, stop cancellation, shared claim contention, and verification recovery pass. Scoped mining only; drop collection not claimed; no earned playthrough qualified.

Current native increment: [F-03a](evidence/F-03a.md). Full offline build, 233 JUnit results and all 88 native GameTests pass. Report 2026-10-16T00:25:05.098720800Z. Overflow-safe scope bounds, native access/loaded-world validation, immediate work revocation, acknowledged scope saves and stop-preserving metadata reopen pass. Scope grants no new mining capability; no earned playthrough qualified.

Current native increment: [F-08a](evidence/F-08a.md). Full offline build, 230 JUnit results and all 87 native GameTests pass. Report 2026-10-16T00:20:50.447167700Z. Actual native break events now produce lease/identity/target-bound receipts; external changes and cancellation do not. Includes registered world-tick mining and a native action owner-ack settlement guard. Runtime mining remains disabled; no earned resources or playthrough qualified.

Current native increment: [F-05b](evidence/F-05b.md). Full offline build, 230 JUnit results and all 85 native GameTests pass. Report 2026-10-16T00:17:39.157646900Z. Native equipment now requires durable intent before transfer and verified outcome before completion; held acknowledgements, post-effect write failure, uncertainty/native-save conservation and pending-action shutdown are tested. No full world crash, client or playthrough gate passed.

Current pure/SQLite increment: [F-05a](evidence/F-05a.md). Full offline build and 230 JUnit results pass: core 147, model 12, scheduler 35, persistence 35, testkit 1. Single-use durable action admission remains unconnected to native work. The separate last 82 native results belong to F-07a below; no native run or world-outcome qualification is claimed for this increment.

Current native increment: [F-07a](evidence/F-07a.md). Full offline build, 216 JUnit results and all 82 native GameTests pass. Report 2026-10-16T00:08:22.690829900Z. Four real armor slots and shield conserve exact named/damaged stacks across native file reconnect; failure, pending source change, curse/occupied slot and stop tests pass. Fixture equipment is supplied, not earned.

Current native increment: [F-10a](evidence/F-10a.md). Full offline build, 216 JUnit results and all 80 native GameTests pass. Native report 2026-10-16T00:04:22.454691800Z. Added real paid flat traversal, actual arrival, stop and unsafe/dynamic corridor checks. No ordinary-client, full navigation or earned survival qualification.

Current native increment: [F-04a](evidence/F-04a.md). Full offline build, both demos, 216 JUnit results and all 78 native GameTests pass. Final native report 2026-10-16T00:01:18.731583Z. Real runtime/SQLite tests cover exact timed food, synchronous stop, paid waiting, failed food, pending shutdown and retained spent allowance after metadata reopen. This is fixture evidence within one Minecraft process, not an earned playthrough or full world restart.

Current pure increment: [F-11b](evidence/F-11b.md), asynchronous prepaid sessions. Full build passes; scheduler 35 and total 216 JUnit results pass. No native use yet; the last 76 native results remain the separate F-25b3 run below.

Current pure increment: [F-11a](evidence/F-11a.md). Full offline build passes; scheduler 25 and total 206 JUnit results pass. The unused ActivityPermit adds no native behavior, so native tests were not rerun; the last 76/76 native results remain the separately recorded F-25b3 run below.

Current result: [F-25b3 native runtime lifecycle](evidence/F-25b3.md), 15 October 2026. Full build and both demos pass; 199 JUnit results and all 76 native GameTests pass. Final native report: 2026-10-15T23:42:09.993393700Z. Tests create three bodies, verify file receipts, preserve seven fixture apples and stop across metadata close/reopen, deny unauthorized sources and fence delayed/missing save loads. Runtime reopen uses one Minecraft process; it is not world crash/restart or earned playthrough evidence.

Explicit development native lifecycle and bounded paid wait/eat/flat walking are enabled. Autonomy, portals and implicit death revival remain disabled. Schema stays 7; dependencies unchanged; no client/zero-human/live release gate passed.

## Earlier lifecycle/identity-foundation result
Current result: F-25b2/F-25c1, 15 October 2026. [Native lifecycle evidence](evidence/F-25b2.md) and [identity/migration evidence](evidence/F-25c1.md).

Full offline build and both demos pass. All 74 native GameTests pass, including registration of three native players, one world tick path, real .dat reconnect and bad-save rejection. JUnit results: core 137, model 12, scheduler 18, persistence 31, testkit 1 = 199, zero failures. Native suite timestamp 2026-10-15T23:23:19.428684100Z. Schema is 7; no dependency/version change or live release gate. Ordinary clients, production activation, full crash/recovery and earned progression remain unqualified.

## Earlier mechanics-foundation result
Current result: native mechanics foundation, 15 October 2026. [F-25b1 evidence](evidence/F-25b1.md) records the new backend and all limits; [the tracker](feature-spec.md) controls completion.

Full offline build and both demos passed. All **70 native GameTests** passed, including ten new native server-player mechanics tests. Existing JUnit results remain **193**, zero failures/errors/skips; unchanged tasks reused valid reports. Native fixtures prove bounded timed eating, real slots/tool wear, mining/cancellation, movement, fall/damage, policy revocation, duplicate rejection and thread enforcement. They manually advance unregistered native entities and do not prove connected-player lifecycle or earned survival.

NativePlayerBody ships as a dormant backend; current production commands still create the legacy mob. F-25b player-manager connection/tracking, native-save/runtime migration and remaining mechanics are unqualified. Schema stays 6, dependencies and enabled gameplay stay unchanged, and no live release gate passed. Startup catch-up warnings are not performance qualification.

## Earlier architecture-transition result
Current result: 15 October 2026. [F-25a evidence](evidence/F-25a.md) is the current architecture-transition record; [the tracker](feature-spec.md) alone controls completion.

Full offline build, both demos and 60 native GameTests passed on Windows with OpenJDK 21.0.2 and the unchanged pinned stack. JUnit reports: core 136, optional model 12, scheduler 18, SQLite 26, demo 1; total **193**, zero failures/errors/skips. Up-to-date Gradle tasks reused valid prior results.

The production JAR contains PlayerRuntime/PlayerCommands and core PlayerIdentity/PlayerDecisionLoop. Retired SurvivalBehavior/DuelBehavior exist only in GameTest sources; neither they nor optional model code ship in the server JAR. F-07 and F-08 are reopened for equipment conservation and native mining/traversal qualification. Schema metadata now correctly reports the pre-existing version 6; no migration was added.

No live client, native server-player body, automatic progression, zero-human session or earned three-player playthrough was qualified. Fixtures that grant resources/reposition entities, including seven retired survival/duel tests, cannot establish those outcomes. Both initial and final cancellation recheck passed all 60 GameTests; startup reported 2570 ms and 2123 ms catch-up warnings respectively. This is not performance acceptance.

## Historical validation — not current requirements
Everything below is a dated record from the retired companion prototype. Completion labels, pending-work lists, module/class names, AT labels and instructions describe those historical builds only. They must not guide new implementation; use [the AI-player contract](../minecraft_player_spec.md) and current tracker.

# Development validation — 13 October 2026

Validated locally on Windows 11 x64 with Eclipse Temurin 21.0.12.1+1, Gradle 8.14.3, and the platform versions in `release-manifest.json`. These results are development evidence, not complete M0 or first-playable release acceptance.

## Projects, activity modes and capability-aware task proposals increment (night of 13 October)

Same machine and toolchain, after adding F-16 (discrete Companion / Independent modes, home / approved scope restriction, goal persistence across follow interrupts, intention authority invalidation via monotonic intentRevision, personality display with mode/scope, and honest explanation of personal progression availability):

```powershell
.\gradlew.bat build :companion-testkit:runPersonalityDemo :companion-server-adapter:runGametest
```

| Check | Result |
| --- | --- |
| Core | 90 JUnit tests passed |
| Scheduler | 18 JUnit tests passed |
| Real SQLite | 26 JUnit tests passed |
| Console contract demonstration | 1 JUnit test passed |
| Native GameTests (58 GameTests across entity, follow, social, mannerisms, work, perception, chores, duel, lifecycle, intentions, survival, and inventory) | 58 GameTests passed |
| Remapped distributable JAR | Built successfully |

Totals: **135 JUnit tests and 58 native GameTests**. The new native tests verify that switching between Companion and Independent modes advances intentRevision monotonically to invalidate old authority while strictly preserving inventory, traits, and stopped state; goals/intentions survive across follow interruptions without being deleted; mode and scope grammar accept optional target UUIDs; and personality status truthfully displays mode and scope alongside traits without adding a tenth slider. See `docs/evidence/F-16.md`.

## Assigned deposit and gather-to-deposit chain increment (late night of 13 October)

Same machine and toolchain, after adding F-09 (deposit chore with checkpoint resumption, verified partial transfer, stack merging, full/broken container honest blockers, and gather-to-deposit chain tested across 10 controlled layouts):

```powershell
.\gradlew.bat build :companion-testkit:runPersonalityDemo :companion-server-adapter:runGametest
```

| Check | Result |
| --- | --- |
| Core | 90 JUnit tests passed |
| Scheduler | 18 JUnit tests passed |
| Real SQLite | 26 JUnit tests passed |
| Console contract demonstration | 1 JUnit test passed |
| Native GameTests (previous 36 plus 6 deposit tests: exact deposit item conservation, stack merge conservation, full chest honest blocker, partial capacity checkpointing without double counting, replaced/broken chest refusal, and gather-to-deposit chain across 10 layouts) | 42 GameTests passed |
| Remapped distributable JAR | Built successfully |

Totals: **135 JUnit tests and 42 native GameTests**. The new native tests verify that items transfer into assigned containers with strict conservation, unaccepted excess rolls back into companion inventory, partial transfers checkpoint verified counts to prevent duplicate deposits on resumption, full and broken containers block honestly before mutation, and the gather-to-deposit chore chain functions reliably across 10 distinct physical world layouts. See `docs/evidence/F-09.md`.

## Resource claims and fencing increment (late night of 13 October)

Same machine and toolchain, after adding F-06 (expiring resource claims with fencing, runtime mutation gate integration, key release on commit/rollback, task release on observeRunner lifecycle transitions, and native competing-companion fixture):

```powershell
.\gradlew.bat build :companion-testkit:runPersonalityDemo :companion-server-adapter:runGametest
```

| Check | Result |
| --- | --- |
| Core (previous 89 plus ClaimRegistry releaseKey 1) | 90 JUnit tests passed |
| Scheduler | 18 JUnit tests passed |
| Real SQLite | 26 JUnit tests passed |
| Console contract demonstration | 1 JUnit test passed |
| Native GameTests (previous 35 plus 1 competing-companion claims test) | 36 GameTests passed |
| Remapped distributable JAR | Built successfully |

Totals: **135 JUnit tests and 36 native GameTests**. The new native tests verify that competing companions are denied simultaneous claims on the same target, commits release keys to waiting companions, and task halt/stop releases claims immediately regardless of expiry. See `docs/evidence/F-06.md`.

## Attributable log gathering and checkpointed progress increment (late night of 13 October)

Same machine and toolchain, after adding F-08 (gather_logs chore with initial/target checkpointing, verified contribution, patch containment, and attributable pickup):

```powershell
.\gradlew.bat build :companion-testkit:runPersonalityDemo :companion-server-adapter:runGametest
```

| Check | Result |
| --- | --- |
| Core | 89 JUnit tests passed |
| Scheduler | 18 JUnit tests passed |
| Real SQLite | 26 JUnit tests passed |
| Console contract demonstration | 1 JUnit test passed |
| Native GameTests (previous 32 plus 3 gather tests: partial gathering pause/resume preventing duplicate collection, patch containment refusal, pickup necessity) | 35 GameTests passed |
| Remapped distributable JAR | Built successfully |

Totals: **134 JUnit tests and 35 native GameTests**. The new native tests verify that gathering breaks only designated logs inside the patch, pickups attribute to inventory, pause/resume from checkpoints gathers only remaining need without re-gathering the initial count, and breaking without pickup does not produce false completion. See `docs/evidence/F-08.md`.

## Authoritative physical inventory and verified item transfer increment (late night of 13 October)

Same machine and toolchain, after adding F-07 (authoritative native slots, equipment helpers, inventory summaries with monotonic revisions, verified transfer primitives with strict conservation and excess rollback, and attributed pickup):

```powershell
.\gradlew.bat build :companion-testkit:runPersonalityDemo :companion-server-adapter:runGametest
```

| Check | Result |
| --- | --- |
| Core (previous 86 plus inventory summary 3) | 89 JUnit tests passed |
| Scheduler | 18 JUnit tests passed |
| Real SQLite | 26 JUnit tests passed |
| Console contract demonstration | 1 JUnit test passed |
| Native GameTests (previous 26 plus 6 inventory tests: transfer reconciliation, excess rollback on partial capacity, attributed pickup, visual equipment reflection, summary revisions, NBT persistence) | 32 GameTests passed |
| Remapped distributable JAR | Built successfully |

Totals: **134 JUnit tests and 32 native GameTests**. The new native tests verify that item slots persist across entity NBT saves, visual equipment reflects actual owned inventory, transfer deltas between source and destination match exactly with unaccepted excess returned to the source, and pickups attribute only the requested item. See `docs/evidence/F-07.md`.

## Bounded block perception increment (night of 13 October)

Same machine and toolchain, after adding F-24 (chunk-section scan with palette prefilter, exposure filter, and per-tick budget):

```powershell
.\gradlew.bat build :companion-testkit:runPersonalityDemo :companion-server-adapter:runGametest
```

| Check | Result |
| --- | --- |
| Core (previous 80 plus block perception 6) | 86 JUnit tests passed |
| Scheduler | 18 JUnit tests passed |
| Real SQLite | 26 JUnit tests passed |
| Console contract demonstration | 1 JUnit test passed |
| Native GameTests (previous 21 plus 5 perception tests: look command grammar, palette prefilter, buried block hiding, unloaded chunk refusal, 9-chunk area budget) | 26 GameTests passed |
| Remapped distributable JAR | Built successfully |

Totals: **131 JUnit tests and 26 native GameTests**. The new native tests prove that palette prefiltering skips uninteresting sections without visiting blocks, buried blocks are never located, unloaded chunks are never loaded, the scan stays within 16 sections and 2 detailed walks per tick (<50 ms/tick), and the `look` diagnostic reports truthful section stats and nearest exposed blocks. See `docs/evidence/F-24.md`.

## Work authority, skill runner, ledger, claims and movement skills (evening of 13 October)

Same machine and toolchain, after adding the F-03/F-04/F-05/F-06/F-10 slices (schema 5):

```powershell
.\gradlew.bat build :companion-testkit:runPersonalityDemo :companion-server-adapter:runGametest
```

| Check | Result |
| --- | --- |
| Core (previous 65 plus work setup/edit policy 3, claims 3, action record 3, skill runner 6) | 80 JUnit tests passed |
| Scheduler | 18 JUnit tests passed |
| Real SQLite (previous 22 plus setup round-trip and schema 4 → 5 fixture, ledger replay/transitions, crash-to-UNCERTAIN recovery, checkpoints) | 26 JUnit tests passed |
| Console contract demonstration | 1 JUnit test passed |
| Native GameTests (previous 17 plus setup/movement command grammar, storage identity by block+version, move_to blockers and fresh-position arrival, wait counting with pause/continue) | 21 GameTests passed |
| Remapped distributable JAR | Built; SHA-256 `64c158061898fb3ee153615b2feddfa9248c5bb65283057f12d220c12f4a2e71` |

Totals: **125 JUnit tests and 21 native GameTests**. The native tests check validation and identity boundaries in a real world; none shows a body traversing terrain to a marker, a live client, or two owners on one server. See `docs/evidence/F-03.md`, `F-04.md`, `F-05.md`, `F-06.md`, `F-10.md` and the F-01 run guide in `docs/live-qualification.md`.

## Mannerisms, tone drift, naming and pets increment (later on 13 October)

A second run on the same machine and toolchain after adding the E-32..E-37 core slices, schema 4 and the `quirk` commands:

```powershell
.\gradlew.bat build :companion-testkit:runPersonalityDemo :companion-server-adapter:runGametest
```

| Check | Result |
| --- | --- |
| Core (previous 37 plus mannerisms 7, attention 5, quirk feedback 4, tone drift 4, name forge 4, pet policy 3, notice remark 1) | 65 JUnit tests passed |
| Scheduler | 18 JUnit tests passed |
| Real SQLite including schema-4 mannerism persistence, stale/forged rejection and schema 1/2/3 → 4 migration fixtures | 22 JUnit tests passed |
| Console contract demonstration | 1 JUnit test passed |
| Native GameTests (previous 13 plus quirk command grammar, low-ceiling/no-lease sprint-jump refusal, stop clearing sprint/jump, habit feedback routing) | 17 GameTests passed |
| Remapped distributable JAR | Built; SHA-256 `fe287edda99830d96a628fa7363dab97f6258669a447bd08ccb5bb67bab79e59` |

Totals: **106 JUnit tests and 17 native GameTests**. The personality demo output was unchanged (delivery at helpfulness 100, crops at farming 100, stone at mining 100, urgent delivery still wins at farming 100).

The new native tests prove the command tree, the world-probed hard bounds for a sprint-jump, that `haltControls` revokes sprinting and a queued jump, and that a habit remark is answered through the ordinary direct-chat path without starting movement or editing the saved setting. They do **not** show a live body sprint-jumping across terrain, a visible attention pause, or two-player feedback behavior; those remain E-32/E-33/E-34 qualification work. Tone drift, the name forge and pet eligibility are pure policies with no native behavior in this build. See the evidence records under `docs/evidence/`.

## Automated results (foundation run)

| Check | Result |
| --- | --- |
| Core ownership, control fencing, cancellation, traits, identity, follow spacing, social policy and task preferences | 37 JUnit tests passed |
| Schedule windows, DST, rollback and reservation math | 18 JUnit tests passed |
| Real SQLite identity, quotas, optimistic writes, accounting, profiles, schema migration and restart | 20 JUnit tests passed |
| End-to-end console contract demonstration, including another reopen | 1 JUnit test passed |
| Native Minecraft/Fabric entity, startup, follow, social and personality command contracts | 13 GameTests passed |
| Remapped distributable JAR and sources JAR | Built successfully |

The final automated command was:

```powershell
.\gradlew.bat build :companion-testkit:runPersonalityDemo :companion-server-adapter:runGametest
```

The console demo recorded a durable five-second reservation, simulated reopening before settlement, and reported **5,000 ms charged**, **0 ms observed active**, and **115,000 ms remaining** from a two-minute allowance. The companion identity and explicit stop remained intact. This is a metadata/authority simulation, not actual gathering evidence.

The native tests start a real Minecraft GameTest server and check:

- Kindred's type is registered with Polymer as a server-only entity and maps to `minecraft:villager`.
- Its tracked-data entries use IDs and serializers understood by that vanilla representation.
- Native NBT serialization preserves entity UUID, companion UUID, owner UUID and the stop latch.
- Native navigation and queued movement are cancelled.
- Kindred's real SQLite writer initializes successfully inside Fabric before commands are admitted.
- Follow landing checks reject low ceilings, flooded destinations, damaging ground and missing support.
- Yield targets do not point through the owner, and revoked follow callbacks cannot restart native navigation or gaze.
- Social perception rejects threats behind opaque walls and beyond eight blocks.
- Public conversation requires opt-in, direct replies remain private, and chat while stopped does not start navigation.
- Companion exchanges terminate after two lines and consume both participants' allowances; inactive/private companions are excluded.
- Ambient recipients must be nearby and authorized, with shared listener cooldowns across companions.
- All nine traits and their aliases parse in the native command tree; out-of-range values are rejected.

The earlier native startup test caught a driver-discovery failure caused by the worker context class loader. Explicitly loading the JDBC driver through the persistence module's defining class loader fixed it. The current run logged `Kindred M0 ready` and passed all thirteen native tests, alongside 76 JUnit tests.

Migration fixtures upgrade schema 1 and schema 2 records to schema 3 and verify preserved identity, stop, charged allowance and saved social choices. New preferences default to neutral 50; all four survive reopen. Social profiles and personality revisions survive reopen; stale or removed-companion writes are rejected. The social tests cover observed-fact freshness, privacy changes, cooldowns, deterministic trait effects and dialogue/control separation.

Eight task-preference tests cover close choices, neutral/default values, blended and weak relevance, the five-point cap, hard eligibility filters, urgency, stable ties and checkpoint switching. The synthetic demonstration selected delivery at helpfulness 100, crops at farming 100, and stone at mining 100; an urgent delivery still won with farming 100. These are core decision comparisons, not live world work.

Machine-readable reports are generated in each module's `build/test-results/test` directory and `companion-server-adapter/build/gametest-results.xml`. Test-only classes and the GameTest mod descriptor are excluded from the distributable JAR.

The earlier foundation JAR was also loaded by a separate Fabric server launcher using only Kindred and Fabric API in its mods directory. Fabric discovered all nested Kindred, SQLite, Polymer and packet-tweaker dependencies and reached the normal first-install EULA gate. That packaging smoke check was not repeated for this behavior change; it did not start a playable server or accept the EULA. The current native GameTest run above provides the separate world/SQLite-startup checks.

Artifact: `companion-server-adapter/build/libs/kindred-mc-0.1.0-SNAPSHOT.jar`.

SHA-256 for the validated artifact: `9c5a317502db1bdf5b5993040b6472c32eb7627e9fcaa14f3bb357a72013d0c8`.

## Stage A shared-action correctness: placement fencing, gather action IDs and collision pickup (17 October 2026)

Run on Windows 11 x64, OpenJDK 21/24, Fabric/Minecraft 1.21.1:

```powershell
.\gradlew.bat build
.\gradlew.bat :companion-testkit:run
.\gradlew.bat :companion-testkit:runPersonalityDemo
.\gradlew.bat :companion-server-adapter:runGametest
```

| Check | Result |
| --- | --- |
| Full build (37 tasks) | BUILD SUCCESSFUL |
| Testkit contract demo | Passed (5/5 assertions) |
| Personality demo | Passed (4/4 decision checks) |
| Native GameTests (152 total) | All 152 GameTests passed cleanly |
| Remapped distributable JAR | Built (`companion-server-adapter/build/libs/kindred-mc-0.1.0-SNAPSHOT.jar`) |

New acceptance test coverage under `NativeStageAGameTests` and `NativeGatherGameTests` covers:
- `NativePlaceAction`: Destination replaceability and support block drift fencing, setup revision gating, claim revocation recheck, and component-aware inventory conservation.
- `NativeGatherAction`: Multi-break distinct action IDs and sequential substep indexing under a single task and lease; causal drop tracking distinguishing pre-existing drops; authentic native player collision pickup (`Intent.MOVE` permitted under `native_gather`) without remote insertion; and vanilla pickup delay and cannotPickup preservation.
- Full evidence record: `docs/evidence/F-05e.md`.

## Qualification still pending

Actual logins and rendering using vanilla 1.21.1, Fabric without Kindred, and optional Kindred clients have not been exercised. Native tests validate the required registration/presentation mechanisms, not the complete login protocol or visual experience.

Player-driven creation/follow commands, multiplayer ownership denial, real world restart/duplicate-body reconciliation, and the specified 100 movement-stop samples remain pending. Gathering/deposit, resource claims, autonomous admission, daily activity enforcement in the world and zero-player work are not enabled. No first-playable acceptance gate or performance target is claimed.

The presence expansion adds preferred formation targets, spacing hysteresis, owner-proximity yielding and waiting glances. These still require visual evaluation and continuous native movement tests over varied layouts. The new native tests exercise landing/cancellation contracts; they do not establish smooth path traversal, general doorway negotiation or player-like appearance.

The social increment supplies finite event-based dialogue rather than free-form model conversation. Native tests exercise real entity visibility and the observation/output routing boundary with captured recipients; they do not test live signed-chat transport or a sustained multiplayer social session. Name-addressed chat, commands, pacing and public/private behavior still require that live session. No durable relationship memories or completed-work claims are generated by conversation.

The activity preferences are saved and editable, with their core ranking policy tested independently. The native task director does not yet use that policy because physical work skills and autonomous admission are not installed. No live farming, mining or combat behavior is claimed.

## Shared Projects and AI-Player Task Assignments (E-11) — 18 October 2026

Run on Windows 11 x64, OpenJDK 21/24, Fabric/Minecraft 1.21.1, SQLite schema 8:

```powershell
.\gradlew.bat build
.\gradlew.bat :companion-testkit:run
.\gradlew.bat :companion-testkit:runPersonalityDemo
.\gradlew.bat :companion-server-adapter:runGametest
```

| Check | Result |
| --- | --- |
| Full build (37 tasks) | BUILD SUCCESSFUL |
| Testkit contract demo | Passed (5/5 assertions) |
| Personality demo | Passed (4/4 decision checks) |
| Pure JUnit test suites (326 total) | All 326 tests passed (0 failures, 0 errors) |
| Native Fabric GameTests (167 total) | All 167 GameTests passed cleanly |
| Remapped distributable JAR | Built (`companion-server-adapter/build/libs/kindred-mc-0.1.0-SNAPSHOT.jar`) |

New acceptance test coverage under `NativeTeamGameTests` covers:
- Cooperative task dependency ordering enforced across peers (`cooperativeTeamTaskOrderEnforcedAcrossPeers`).
- Single-assignee ownership and atomic contention rejection (`contendingClaimsRejectedWithSingleAssigneeOwnership`).
- Shared stock reservations preventing double-spending of limited materials across peers (`sharedStockReservationPreventsDoubleSpendingAcrossPeers`).
- Clean revocation and reservation release on player stop or death (`playerStopOrDeathRevokesTaskAndReleasesStockForPeers`).
- Durable persistence (Schema 8) with startup crash recovery reconciling unfulfilled tasks and active reservations (`SharedProjectStoreTest`).
- Full evidence record: `docs/evidence/E-11.md`.



## CI fully green, block 1: the native suite's flaky fixtures (F-22c1 to F-22c11) — 5 November 2026

Run in a Linux container (4 cores, 15 GB) with JDK 21 (Temurin), Minecraft 1.21.1, Fabric Loader 0.19.5 and Fabric API
0.116.17+1.21.1. Nothing else ran on the cores during the full suites.

```bash
bash ./gradlew --no-daemon build
bash ./gradlew --no-daemon :companion-server-adapter:runGametest   # build/gametest/world removed first
```

| Check | Build | Result |
| --- | --- | --- |
| JUnit | `7cfddd5` (`c52d2e8` for the count) | 931 tests, 0 failures, 6 skipped |
| Full native suite, before the fixes | `6effd66` plus F-22c1 and F-22c2 | 537 of 538; the librarian brought across a lake failed |
| Full native suite | `edefa00` (before F-22c9, the merge, F-22c10 and F-22c11) | 537 of 539: the hideout (a loop, F-22c10) and the voice fixture (F-22c11) |
| Full native suite | `c52d2e8` (merged with `cdec035`) | 542 of 545: the hideout and the farm ward stopped at their first steps (a regression in the first version of F-22c10), and the seed cabin's "Down the scaffold: Nothing solid to break" (F-22c9) |
| Full native suite, run 1 | `7cfddd5` | **545 of 545**, 53 minutes |
| Full native suite, run 2 | `7cfddd5` (code; `c807487` adds docs only) | **545 of 545**, 50 minutes |

The CI record before this block: 13 runs (378 to 393) had results; 1 was green. The Nether portal restart failed in 7.
Per-fixture before and after results are in each evidence file: [F-22c1](evidence/F-22c1.md) to
[F-22c11](evidence/F-22c11.md). The slow-store experiment is in [F-22c5](evidence/F-22c5.md).

After the block's first merge from main, CI on PR #25 found:
- **[F-22c12](evidence/F-22c12.md):** the lake bring left a rail.
- **[F-22c13](evidence/F-22c13.md):** the tree in water went ashore without its log, failing both runs on `b3f1590`.
  On a 25 ms store, 5 of 52 copies failed before the fix and 36 of 36 passed after.
  `NativeAtlasGameTests` passed 4 of 4.
- **[F-22c14](evidence/F-22c14.md):** the librarian off the line, given up with it aboard (it failed on main's `f4bce7a`
  too). On a 25 ms store, 1 of 4 copies failed before the fix and 6 of 6 passed after. `NativeBringGameTests` passed 7
  of 7.
- **[F-22c15](evidence/F-22c15.md):** the hideout's to and fro between two placements. 1 of 4 copies failed before the
  fix and 8 of 8 passed after. The build fixture classes passed 32 of 32. Main's `1c5ac61` was merged first (`a701f72`).
- **[F-22c16](evidence/F-22c16.md):** the base cabin, stopped with its player shut indoors by a scaffold on the door's
  step. `ConstructionPlannerTest.noScaffoldGoesUpOnADoorsStep` fails without the rule and passes with it.
  `:companion-core:test` passed. The build classes, the bunker's among them, passed 33 of 33.
- CI on `b2fe399` (run 42065936843): 560 of 561.
  - **[F-22c17](evidence/F-22c17.md):** the one failure, the hours fixture asking while the stopped break was still
    being settled.
  - On a 25 ms store, 6 of 6 copies failed before the fixture fix and 6 of 6 passed after.
  - `NativeAccountingGameTests` passed 7 of 7.
- CI on `78f081b`: one run green; the other 562 of 563.
  - **[F-22c18](evidence/F-22c18.md):** the strolling librarian's boat, aimed six times at a spot behind its lectern.
  - Not reproduced locally: 6 of 6 passed before the fix. After it, 6 of 6 and `NativeBringGameTests` 7 of 7.
- CI on `bbe5ae8`: 563 of 564.
  - **[F-22c19](evidence/F-22c19.md):** the made-rails bring took a cart's pause at the top of its climb for home.
  - Not reproduced locally: 8 of 8 passed before the fix, on a 25 ms store. After it, 8 of 8, and
    `NativeBringGameTests` 7 of 7.
- PR #25 merged as `fc38c94`. CI on its head `cb61d0b`: both runs green, native 565 of 565.
- Main's next CI (run 42114774287): 564 of 565.
  - **[F-22c20](evidence/F-22c20.md):** the life-first second-night cabin, its player stood on its own column over a
    scaffold block it could not reach, waiting.
  - Not reproduced locally: 4 of 4 before the fix and 4 of 4 after. The build classes and `NativeLifeFirstGameTests`
    passed 37 of 37.
- PR #31 merged as `e0368f9`. Main's CI on it (run 42138874868) was red; F-22c21 to F-22c25, from the E-40 branches,
  followed.
- Main's CI green three runs running: `c451f94` (run 42414280759), `eb680aa` (42444314816) and `15e3ee9`
  (42455260820). The block's definition of done is met.
- **[F-22c26](evidence/F-22c26.md):** the test server's view and simulation distances set to a live server's 10; it
  kept 0.
  - The new fixture, sand two chunks from a player, failed 0 of 3 before and passed 3 of 3 after.
  - Two full local suites with it, 49.5 and 53.7 minutes: 587 of 588 and 586 of 588.
  - Both failed the paid-slice break, whose single park per tick ended early (4.45 s and 4.43 s, and 4.37 s over 203
    ticks with its class alone). It parks until its 50 ms are up now: 21 of 21 in three runs of its class.
  - The second also failed the life-first hunt once (31 food against 32, open, product); its class passed 12 of 12 in
    three runs.
  - Neighbouring grounds: bring, ranch and pasture passed in both suites, and players' deaths were the same as in two
    suites without the change.
- **[F-22c27](evidence/F-22c27.md):** led off from the herd, the hunt goes back to where it saw game before it explores
  (product; PR #42's run 42498227499 and main's run 42455310230 failed the life-first hunt at 31 food against 32).
  - The new fixture, moved once to the field's north edge after its first kill, failed 3 of 6 before and passed 3 of 3
    after.
  - Its third class run chased off the field's south edge, a drop of three, and found no walkable route back up. The way
    back now uses the route builder, which may dig, stair and pillar: a second fixture, moved to the foot of that edge,
    failed 0 of 3 with the walk-only version and passed 3 of 3 after ("stairs up 3"), the first 3 of 3 again.
  - The ten classes that place huntable animals, three runs: 136 of 136 each.
- **[F-22c28](evidence/F-22c28.md):** the pit-climb fixture stages its fall into the pit (fixture; CI failed it three times on
  8 November, on #41's, #63's and #64's, and #71's runs, "Out of the pit and back up under open sky").
  - The player no longer falls into the pit: it takes the ore's drop from the stair. Its check for the pit was met on the
    test world's floor after it jumped off the walled plot, and the climb back up could never follow.
  - Now the fixture sets it down at the pit's foot once the ore is mined and its pickaxe broken, its walk down the stair
    behind it, and checks for the pit's own cell. `NativePortalCampaignGameTests`, three runs: 95 of 95 each.
  - Two other forms were tried first and are not kept: set down in the pit from the start (0 of 3, no way back behind
    it), and the ore at the pit's foot (2 of 3, the ore not seen from the plot's top). The benches ran beside the
    Factions evaluation, at the lowest priority.

- **[F-22c30](evidence/F-22c30.md):** a loaded cart rolling back fast is stopped on its rails at the line's open end (product;
  #70's run 42533785406: through the player's body and off the line's start, off the rails, and the bring gave up).
  - The staged roll-back fixture: 1 of 3 before, both failures CI's; after, 3 of 3 and 6 of 6, the cart met at the stop in 6.
  - F-22c25's fixture 3 of 3; `NativeBringGameTests`, 3 runs, 9 of 9 each.
  - Tried and not kept: pushing a derailed cart back (2 of 3, then 1 of 3); pushing from beside the stop (1 of 3).

- **[F-22c42](evidence/F-22c42.md):** the hungry search's field under a gapped roof is laid inside its own structure (fixture;
  #72's run 42584495579: "Back to the climb … back the way it came at -12, 0, -30", 32 blocks out beyond its north wall).
  - A throwaway copy (not committed) with stone laid 8 blocks over its origin beyond the walls on all four sides, as a test
    beside it could leave: 0 of 3, each with the CI's text. Over the north side only: 3 of 3, its search went another way.
  - The fixed fixture on `FixtureGround.WIDE` with sky access, its origin at the middle: a copy, 2 of 2;
    `NativePortalCampaignGameTests`, 1 run, 95 of 95.

- **[F-22c33](evidence/F-22c33.md):** a fixture's stand-in person is logged out as its test ends (fixture; #73's CI: the
  second-night fixture ran out of its ticks with full-length nights, a stand-in left awake in the world by earlier fixtures).
  - A throwaway reproduction (a test leaving a creative stand-in, then the second-night fixture): before, 91 s to the second
    bedtime and a 49 s second night ending at dawn (23461); after, 32 s and the night skipped (time 1). Locally both pass;
    CI's slower runners ran out of ticks.
  - `NativeLifeFirstGameTests` and `NativeNightShelterGameTests`, 3 runs, 7 of 7 each; the 20 classes that call
    `MockPlayers`, 1 run, 89 of 89.

- **[F-22c34](evidence/F-22c34.md):** a workstation is put down where nothing stands (product; #74's run 42556590202: its anvil
  refused 1318 times in a row for its tamed wolf in the cell, until the test's time ran out). The pet fixture's body is
  asserted at every use (fixture: the runtime's stop at tick 8000 removed it, and the step's exception stopped the server).
  - The staged fixture (its wolf sitting in the first cell): 0 of 3 before, 807 placements refused; after, 3 of 3.
  - `NativePetGameTests`, 3 runs, 2 of 2 each.
  - The other workstation users (`NativeBrewGameTests`, `NativeEnchantGameTests`, `NativeHouseGameTests`,
    `NativeKitNameGameTests`, `NativeNetheriteGameTests`), 1 run: 10 of 10.

- **[F-22c38](evidence/F-22c38.md):** a horse's swap or ride under way is kept to till it ends, not counted again (product;
  #82's run 42566194927: the saddle's swap planned four times while it waited on its record, and the saddle given up).
  - The staged fixture (each swap's and ride's record 1.5 s late): 0 of 3 before, as CI; 3 of 3 after.
  - `NativeHorseGameTests`, 3 runs, 3 of 3 each; `NativeRanchGameTests`, 1 run, 3 of 3.
  - Reopened (#87's run 42584555878: 24 mounts counted for 5 rides). The fixture now checks each mount counted was made.
    With the first form of the change, 0 of 3 ("counted 24, made 6"); with the step kept till a task of it has run, 3
    of 3. `NativeHorseGameTests`, 3 runs, 3 of 3 each; `NativeRanchGameTests`, 1 run, 3 of 3.

- **[F-22c32](evidence/F-22c32.md):** a boat a strolling villager steps into late is not broken under it (product; #72's CI on
  `a2c7baa`, the lake fixture: a break of the boat, planned while it stood empty, went on after the librarian stepped in).
  - The staged fixture (the seat staged once): 8 copies before, 5 of 8, all 3 staged copies failing as in CI; after, 8 of 8,
    both staged copies held and brought home.
  - `NativeBringGameTests`, 3 runs, 10 of 10 each.

- **[F-22c36](evidence/F-22c36.md):** the toss-cap fixture's asks all fall in one of the cap's days (fixture; #83's run
  42563294688: a cap day ended between the refused third ask and the command's toss, which the new day's cap let through).
  - The staged fixture (the server's tick 55 before a cap day ends): 0 of 3 before the guard; after, 3 of 3.
  - `NativeTrustGameTests`, 3 runs, 8 of 8 each.

- **[F-22c35](evidence/F-22c35.md):** a walk from a roof of slabs or stairs crosses them to the nearest stand (product;
  #78's run 42556777789: a cabin's builder on its roof, "no walkable route" eight times, the cabin eight blocks short).
  - The staged fixture (the player on a slab roof's middle): 0 of 3 before, as CI; 3 of 3 after.
  - `NativeNavigationGameTests`, 3 runs, 8 of 8 each; `NativeHouseGameTests`, `NativeBaseGameTests`,
    `NativeLifeFirstGameTests`, `NativeCompoundGameTests`, 1 run, 16 of 16.

- **F-22c37 (fixture diagnostics, in progress):** the gather pause-and-resume fixture's "Gather completed" failure names
  what ran instead (#87's run 42565807178: resumed, and not completed within the test). No assertion changed.
  `NativeGatherGameTests`, 3 runs, 5 of 5 each.

- **F-22c39 (fixture diagnostics, in progress):** the pasture-doorway fixture's "A calf born in the pen" failure names every
  cow about the pen (#91's run 42568179856: the ranch done with the calf in the pen, then no calf counted in it). No
  assertion changed. `NativeCompoundGameTests`, 3 runs, 6 of 6 each.

- **[F-22c40](evidence/F-22c40.md):** a scaffold column left too high to take down from the ground is reached from a scaffold
  beside it (product; #86's run 42566156809: fallen off its column, "out of reach to take down" eight times).
  - The staged fixture (the player put in the pit as its scaffold comes down): 1 of 3 before, the failures CI's; 3 of 3 after.
  - `:companion-core:test` 899 of 899; `NativeBuildGameTests`, 3 runs, 6 of 6 each; `NativeHouseGameTests`,
    `NativeBaseGameTests`, `NativeLifeFirstGameTests`, `NativeCompoundGameTests`, 1 run, 16 of 16.

- **F-22c41 (diagnostics, in progress):** the ranch's leaving and done lines name each animal by id, and what it gave up
  and why (#96's run 42583930289: "no other in sight" with a sheep in sight behind the pen's far fence). A ranch walk
  ending not completed is logged. No decision changed. `:companion-core:test --tests *Ranch*` green;
  `NativeOwnRanchGameTests` and `NativeRanchGameTests`, 3 runs, 9 of 9 each, the new lines printed.

- **[F-22c43](evidence/F-22c43.md):** cattle loose in the pasture keep out of its way in, behind a door and a fence; the
  pen's gate shut while the next is fetched (product; #98's run 42574813864: the player hemmed in under the pasture's
  east wall by its own cows, "Both cows penned: 0").
  - The new fixture (a cow following wheat toward the way in): 0 of 3 before, as CI; 3 of 3 after. `CompoundsTest`,
    `ConstructionPlanner*`, `Ranch*` pass. `NativeCompoundGameTests` 7 of 7 (the pasture build 3 of 3);
    `NativeRanchGameTests`, 3 runs, 3 of 3 each.
- **[F-22c44](evidence/F-22c44.md):** a pasture doorway left a block short is shut from the block's own drop, picked up
  where it lies (product; #101's run 42584569435: "Nothing in hand to place", a plank short, for good).
  - The staged fixture (a doorway plank left lying): 0 of 3 before, as CI; 3 of 3 after.
  - `NativeCompoundGameTests`, 3 runs, 7 of 7 each. `NativeHouseGameTests`, `NativeBaseGameTests`,
    `NativeLifeFirstGameTests`, `NativeBuildGameTests`, `NativeRanchGameTests`, `NativeOwnRanchGameTests`, 1 run, 24 of 25.
    The one failure is the life-first night fixture's hut, "built but for 13 oak planks", as on #87's CI before the
    change.

- **[F-25c4db](evidence/F-25c4db.md):** a shield in the off hand is raised between swings against a mob (product; the kept
  replay `kindred-43985-707`: three zombies fought with a shield that never came up).
  - The new fixture (a zombie, a stone sword and a shield): 0 of 3 before (the shield up 0 of ~42 ticks); 3 of 3 after.
  - The fight classes (combat, encounter, edge fight, water fight, duel benchmark), 1 run: 12 of 12.
  - Side figure, 707 restored, 3 runs of `ReplayGameTests` on main: 7 of 9 before, 9 of 9 after.

- **[E-71b1a](evidence/E-71b1a.md):** a walk out of a raised hall's open doorway no longer jumps into the door's leaf: the doorway-start and hinge-right cases 0 of 3 before, 3 of 3 after; class set ×3 119/119/118; corpus gate passes (3 flagged, all cleared).
- **[F-22c76](evidence/F-22c76.md)** (2026-11-21, night shelter): dug in for the night, a walk of its work whose way crosses open ground waits for daylight. Its fixture `NativeShelterWayGameTests` 3 of 3 fail before, 3 of 3 pass after; 19 related classes 146 of 146; on main d340ca7 merged in, the fixture 3 of 3 and `NativeRaisedDoorwayGameTests` 7 of 7. Corpus gate: 3 flagged, 0 confirmed.
- **[F-25c4dh3](evidence/F-25c4dh3.md)** (2026-11-22, combat): walled in and hungry, a zombie within 2 on the far side of the wall no longer holds back the meal; the staged fixture 0 of 3 before, 3 of 3 after; the class 5 of 5 ×3; corpus gate passes, death-scene failures 263 vs 261 of 1038 (one-sided Fisher p = 0.48).
- [F-22c104a1](evidence/F-22c104a1.md) (2026-11-22, test-only diagnostic): the second-zombie back-off test names each goal step with its health, food and the zombies' distances in its failure message; the class ×30 on main with it, 30 of 30 each.
- [F-22c104a1a](evidence/F-22c104a1a.md) (2026-12-16): pinched on one line by two mobs on foot, it holds with its weapon in hand rather than go back to work; the pinched fixture fails on main 10 of 10, passes 10 of 10; the second-zombie test 10 of 10 on both sides; classes ×3 143 of 143; corpus 308 of 472, 1 confirmed and cleared; the hold fired in no corpus scene.
- [F-22c104a2](evidence/F-22c104a2.md) (2026-12-16): struck from behind as it backs off by a mob still in reach five ticks after the blow, the back-off stops for the fight; `NativeStruckBackOffGameTests` kept pace fails on main 6 of 6, passes 6 of 6, the outrun control walks on both; 12 classes ×3 141 of 141; corpus 306 of 472, 2 confirmed, both cleared; deaths by kind within main's bar but lava, 7.67 against 7.33.
- **[F-25c4cr1](evidence/F-25c4cr1.md)** (2026-11-22, portal run): on the cast's descent with its last pickaxe, fewer than 2 sticks and less than 2 wood, it goes up for 2 logs first, then back to the cast with no loop; the planner fixture fails on main and passes after; `PortalRunPlannerTest` 45 of 45; the 8 portal classes 104 of 104 ×3; corpus gate passes, death-scene failures 268 vs 249 of 1038 (one-sided Fisher p = 0.18), the turn fired 0 times in the corpus. After #455's first CI: the turn only with the lava still to find and a stone pickaxe, its wood search bounded at 2400 daylight ticks; `NativeReserveBoundGameTests` fails without the bound and passes with it; the classes ×3 107 of 107 against main's 106 of 106. The gain is for E-40's iteration 28.
- [E-40c12a](evidence/E-40c12a.md) (2026-12-22, eval-only): a scenario's `cap=<hours>` (1 to 24) sets each player's daily activity cap through the operator's path, logged and read back into `eval-result.json`; no key, the default untouched and said; `EvalScenarioTest` and `EvalRecordTest` ×3, the eval GameTests (`NativeEvalCapGameTests` new) ×3 6 of 6, `test_eval` 58 of 58.
- [F-25c6p1](evidence/F-25c6p1.md) (2026-12-22, piglins seen and no gold worn: the running step on stops, no jump down toward them): `PortalRunCampaign.stopFor` stops the very task given for an onward step, `jumpDown` refuses landings within a seen piglin's follow range; `PiglinOnwardStopTest` 6/6; `NativePiglinLedgeGameTests` LEDGE and RUNNING main 0/10, branch 20/20; armed deaths 12/30 against main's 7/10 (not worse); Nether classes ×3 132/132; gate 51064584809 cleared by the lead.
- [F-25c6p2](evidence/F-25c6p2.md) (2026-12-22, a piglin it lost sight of still holds it): `PiglinSightMemory` keeps a piglin where it was last seen until its spot is seen empty, it is seen dead, or 600 ticks pass; F-25c6p's hold and F-25c6p1's stop read seen or remembered; `PiglinSightMemoryTest` 8/8 (each cell decided from the ray alone); REMEMBERED F-25c6p1's head 0/10, branch 20/20 and again 20/20 on 6c6cd796; the look about 24 µs a tick per player in the Nether; classes ×3 141/141.
- [F-25c6p4](evidence/F-25c6p4.md) (2026-12-22, golden boots at four ingots): GOLD_ARMOR's recipe at 4 gold, boots at four and the helmet kept at five; BOOTS F-25c6p2's head 0/10, branch 20/20; HELMET 20/20; a log-only line names the gold step's gate.
- [F-25c6p5](evidence/F-25c6p5.md) (2026-12-23, log-only diagnostic): a piglin fight's start and its first piglin blow each print health, armour, piglins seen within 8/16/at all, remembered unseen, the hitter seen or not, and whether the trail gives a way back; the never-seen count is marked a diagnostic no rule reads; the four piglin classes ×3 15/15, both lines in every run
- [E-40s](evidence/E-40s.md) (2026-12-22, eval-only): stage batches, a world kept at a console line and short runs from it, never qualifying; `StageBatchTest` 7 of 7; a real-server trial on `6927f5d8`: seed 202's world kept as Kindred saw a fortress, the fortress still known after both restarts, the kept world unchanged. No GameTests run.
- [F-25c4dh4](evidence/F-25c4dh4.md) (2026-11-22, log-only diagnostic): a fight's start and end, and a meal held back by a mob, each print how the player stood (health, food, saturation, armour, weapon, mobs within 8, light and Y); the fixture prints all three; `NativeBackOffFlipGameTests` 6 of 6 with it; the state line 13.5 us a call, twice a fight.
- [F-25c4dh5](evidence/F-25c4dh5.md) (2026-11-28): a back-off or creeper run takes the nearest walkable heading that still gains when straight away can't be walked, straight as before with a bowman after it, a turned back-off 6 blocks; `WayOffHeadingTest` 6 of 6; `NativeWayOffGameTests` 7 of 7 (tunnel, creeper and cap fail on main); 11 classes ×3 139 of 139, and 141 of 141 ×3 with two more after the merge with main 70a77e03; corpus 309 of 472, 6 flagged, all cleared; 43893 ×10 3 of 10 against main 4 of 10.
- [F-25c4eb](evidence/F-25c4eb.md) (2026-12-21): cover passes over a cell a living body's box is in, and a refused cell a while; `NativeCoverCellGameTests` (STAGED): main 10 of 10 fail each case, branch 20 of 20 each; 24 related classes ×3 clean on the branch; gate 50857918706's two confirms fail alike on main (cleared); control `NativeCoverBlazeCloseGameTests` 20 of 20 on branch and main; gate 50923747157 passes; merged in #713.
- [F-25c4fe](evidence/F-25c4fe.md) (2026-12-26): water a player below ground at night leaves for daylight no longer counts as at hand, so its spare pickaxe comes first; `NativeWaterAtHandGameTests` (STAGED): LAKE red 10 of 10 without it, 40 of 40 with it; its guards POOL and DAY 40 of 40; a short paired gate passes, the change never seen to act there.
- [F-22c197](evidence/F-22c197.md) (2026-12-26): shot at while it digs in for the night on an open ledge, a player with blocks to spare puts one in the line first, built up from two below; `NativeClosedShelterGameTests` (STAGED, two more cases): AIMED 13 of 20 dead without it, 40 of 40 closed in alive with it; a short paired gate passes, the change's line never printed there.
- [F-22c226](evidence/F-22c226.md) (2026-12-27, players see a lake as far out as they should): the game's one kept shape of still water is asked for at the mod's start, so a first look at deep water no longer makes all water a full block to sight lines (2 of 50 real servers); `NativeWaterShapeGameTests` (STAGED) 40 of 40, without it 0 of 10; the smallest set of classes that clashed 40 of 40, without it 0 of 10; 47 water, boat, cast and stronghold classes three times a side, no red. No gate, by the lead's word: both sides of a gate have it or neither.
- **[E-07d1](evidence/E-07d1.md)** (2026-11-23, survival): a clutch into water too shallow to break the fall, its bucket taken back from beside the pour, verifies instead of holding for reconciliation; a real shortfall still holds and is named; the pool fixture fails on main 2 of 2 and passes after; a pour not scooped back still verifies as "poured, water left"; six classes 109 of 109 ×3; corpus gate passes, deaths 258 vs 264 of 1038 (p = 0.64); the gain fixture-only.
- **[F-25c4dh1](evidence/F-25c4dh1.md)** (2026-11-22, combat): hurt in the open with a mob on foot after it within 16, it does not stop for the 4 s rest; the staged fixture 0 of 3 before, 5 of 5 after, its control 5 of 5; corpus gate passes by the three-part rule, deaths 250 vs 255 of 1038 (p = 0.62); the cost matched by a stand-in, 6 of 85 vs 7 of 67 deaths within 30 s; the gain fixture-only.
- [F-25c4eo](evidence/F-25c4eo.md), [F-25c4ep](evidence/F-25c4ep.md), [F-25c4et](evidence/F-25c4et.md), [F-25c4eu](evidence/F-25c4eu.md) (2026-12-23): the four water changes, counted once together at `8d390e1b` (Actions 51268895898). Twenty-seven cases, all STAGED, seven on games' own ground: branch 540 of 540; main 0 of 60 on the six places players were held or drowned at in full games; the flooded cave 10 of 10 with no spot over its bar; 80 classes x3, 1,011 of 1,011. Then the turn-back rule (F-25c4eo), counted at `bf278b49` (Actions 51306718985): its two STAGED cases 40 of 40 each, `7cf60103` 0 of 10 on the first; the flooded cave 10 of 10; the classes x3 1,040 of 1,041, not met as written for one dry stair test; four corpus scenes ten a side, 505 Sol drowned 3 of 10 against main's 10. The gate is to come.
- [F-25c4fl](evidence/F-25c4fl.md) (2026-12-23): afloat under a ledge a block too high, it gets up by blocks of its own. Counted at `0fac52ef` (Actions 51340030209): four STAGED cases 40 of 40 each, before 0 of 10 on the two of the fault; corpus 202 Echo out in 30 of 30, main 0 of 30; the classes x3 1,053 of 1,053. The gate is to come.
