# Lead transition · Claude → Claude

Updated 2027-01-02 by the outgoing coordinator → its successor · E-40 (the earned dragon run) · survival pillar; E-73 and F-26 depend on the same body

Read against main `eb08e9dd394e8dfc46e6ef39c9f774d864c2a51b`. Each claim is marked. **[V]** verified: read in code, logs or Git. **[J]** my judgment. **[P]** a proposal nobody has approved. Session reports that I did not check myself say so. This note points at existing pages and does not copy them.

## Resume prompt

> You are the new lead for Kindred-MC, one session, working solo by default. Read AGENTS.md, docs/handoffs/README.md, docs/handoffs/merge.md, then docs/handoffs/lead-transition.md. Fetch main and the branches in its "Unfinished work" table and check their heads. Do not resume the old fleet. First action: publish e40c22's result on its card (docs only), then finish F-25c6i10: weigh the open question about sticks, merge main in, open its PR. Stop and report after that PR is green. Start no ladder batch, gate or new feature without the owner's word.

## The state in one minute

- **[V] The E-40 exit bar is not met.** Iron pickaxe and lit portal have been met in every batch since e40c15. Stuck time and deaths have never been met. The bar is in [mechanics-first](../proposals/mechanics-first.md#exit-criteria), must hold in two batches in a row, and is the owner's to move.
- **[V] The newest batch, e40c22, was never published.** Its numbers are [below](#results-and-what-they-mean).
- **[V] The old fleet stopped on 28 December with work half done.** On 2 January five sessions pushed their work in progress, at my request. Nothing runs under the fleet now.
- **[V] Main moved on without the fleet.** #1268 to #1287 added the dashboard, Rust tools, native telemetry, E-73 and F-26-index. One of them, #1272 (`50f858199`), changed core route code: `Digger`, `Navigator`, `Side`, `Sight`, `LongObjMap`. No ladder batch has run since.
- **[J] The next milestone is small:** land the three nearly finished fixes, then run one ladder batch on current main.

## Architecture, as I understand it

The design is in [player-architecture](../player-architecture.md). What it does not say:

- **[V] Where the decisions are.** `PlayerRuntime` (24,842 lines) collects candidate tasks each tick and ranks them. `PortalRunCampaign` (22,302 lines) holds the goal from empty hands to blaze rods. `StrongholdLeg` (6,680 lines) holds Nether walks, the way home, the stronghold and the End. `NativePlayerBody`, `NativeFightAction` and `NativeGoToSkill` move the body. `RoamingEdits` decides what may be dug or opened. Core's `route/` plans without touching the world.
- **[J] Priority is the real control flow.** Danger beats the goal, and the goal beats routine. Many bugs are two correct rules taking turns: a retreat ends, the goal walks back, the retreat starts again. Look for the pair before you blame either.
- **[V] A stuck spell is 3,600 ticks without headway** (`PortalRunCampaign.STUCK_TICKS`). Official stuck minutes are three per spell plus `legLatchedTicks / 1200`. Steps marked `passive` do not run that clock.
- **[J] The clock can be silenced by mistake.** A change that marks a step passive, or renames it, lowers the score and helps nobody. This is why there are four columns.
- **[J] "No walk found" has several meanings.** It can mean no way exists, the player was in the air when asked, or the search hit `Navigator.DEFAULT_MAX_NODES` (6,000). Treating all three as "never" caused several long stays. Ask which one it was.
- **[J] Every rule needs its own end.** The most common fault in reviewed changes was a correct rule that never let go.
- **[J] Widening a shared body rule reaches further than its row.** Crouch, rank, clock and hold are shared by fights, digs, bridges and water. Ask where else it acts.
- **[V] A kept moment is not the whole game.** It carries a 33×17×33 box of blocks, the goal's memory and mobs. It does not carry mob targets, breath or several in-memory holds.

## How I ran the research

### From a game to a fix

1. Run ten seeds. Read the totals, then the few longest stays and every death.
2. Find the place in the console log. Name the step the player repeated and the rule that sent it there.
3. Check the named rule in code **and** in a replay. A plausible story from a log was wrong often enough to make this compulsory.
4. Count how often the cause occurs in earlier batches. One rare death does not earn a build.
5. Write the criteria and the outcome that would end the idea. Do this before the count and never move them after.
6. Stage it from the kept ground. Main must fail at least 14 of 20. The change must pass at least 19 of 20, and a new CI case 40 of 40. Guard cases must still pass on main.
7. Run related test classes three times, comparing durations as well as passes.
8. Run one paired corpus gate if the change touches decisions. Then PR, merge, and read the row's mark over the next ten full games.

**[J] What made this work:** outcomes of the player, not side signs. "It alighted", "the line fired" and "fewer replans" all improved in changes that helped nobody.

### Diagnosis habits

- **[J] Ask what the player could know.** If a fix needs unseen blocks, it breaks the no-hidden-knowledge rule.
- **[J] Identical replays are one play.** Vary the starting cell, direction or health, or 20 of 20 means 1 of 1.
- **[J] Don't make a scene harder until main fails.** That produces a test of your scene. Go back to the kept ground.
- **[J] A scene changed after a counted red is the owner's decision.** A code change is yours, and the count restarts from zero.
- **[J] Do not call a red a flake until you have read its message** and compared it with a green play of the same test.
- **[V] Batch noise is large.** The same commit can differ by about 24 stuck minutes a seed ([bisect](../evidence/eval/e40a24-bisect.md)). Judge a change by its own line and its own place, never by a batch mean.

## Results and what they mean

**[V]** Ten seeds, 288,000 ticks (four game hours), three players. Stuck minutes are the four columns together. The bar is under 24 on 7 of 10 seeds, and 0.5 deaths an hour.

| Batch | Stuck mean (median) | Seeds under 24 | Deaths | Median deaths an hour | First iron pickaxe, min |
| --- | --- | --- | --- | --- | --- |
| e40c15 | 82.4 (58.9) | 2 | 85 | 2.12 | 24.4 |
| e40c16 A / B | 104.7 (56.8) / 71.4 (59.3) | 1 / 0 | 87 / 64 | 2.12 / 1.50 | 22.4 / 21.4 |
| e40c17 | 67.9 (44.5) | 2 | 70 | 1.75 | 22.5 |
| e40c18 | 57.4 (44.5) | 0 | 80 | 2.12 | 23.0 |
| e40c19 | 69.5 (40.2) | 1 | 61 | 1.50 | 24.6 |
| e40c20 | 99.2 (89.2) | 1 | 70 | 1.75 | 20.1 |
| [e40c21](../evidence/eval/e40c21/notes.md) | 113.6 (42.6) | 2 | 55 | 1.25 | 20.9 |
| **e40c22** | **77.2 (60.2)** | **0** | **68** | **1.62** | **20.95** |

**e40c22** is run `52355177573` on `4f8f7c9a2`. All ten seeds finished and every portal was lit.

| Seed | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Stuck min | 79.0 | 131.1 | 186.8 | 25.6 | 55.6 | 57.0 | 63.3 | 96.3 | 31.2 | 46.4 |
| Deaths | 5 | 6 | 6 | 8 | 3 | 7 | 9 | 5 | 8 | 11 |

- **[V] Not read yet:** the causes, and the marks on its [card](https://github.com/Mathew-O/Kindred-MC/blob/claude/e40c22-card-1228/docs/evidence/eval/e40c22/card.md). Blaze rods were picked up on 101 and 303 only. On 303 a player crossed home soon after a pick-up twice. I did not count "rods home" properly.
- **[V] Where to start reading.** Three players hold 250 latched minutes: 20261030 Echo 136, 202 Echo 68, 101 Kindred 46. Their goal lines pile up at -30, -55, -85 (in water) and -121, 20, 43 on 20261030; -11, 120, -148 in the Nether on 202; 51, 63, -60 (walking to a portal) on 101. Line counts show where to look, not the cause.
- **[V] One game sat blocked for reconciliation for 80 minutes.** It is counted apart from stuck time.
- **[J] Stuck time has no clear trend over nine batches. Deaths fall slowly.** A few very long stays carry each total. In e40c21 five places held 74% of it. They differ from batch to batch, so each fix removes one while another seed shows a new one.
- **[J] The death bar may need fewer Nether trips, not safer ones.** Over forty games the 115 [Nether deaths](../evidence/eval/nether-beginnings.md) had many separate causes. If every open row worked fully, I estimate 4.5 deaths a game against a bar of two. Shared or fewer trips are the untested idea.

## Running things on GitHub

Conventions are in [validation](../validation.md), [tools/eval](../../tools/eval/README.md) and [the gate's rule](../evidence/F-27a12.md). `gh pr` and other GraphQL commands may be refused in a cloud session. The REST calls below work.

```sh
R=repos/Mathew-O/Kindred-MC
# Ladder batch. The workflow's default scenario has no cap=24, so always pass the full line. Expensive: owner's word first.
gh api -X POST $R/actions/workflows/e40-probe.yml/dispatches -f ref=main -f "inputs[ref]=$FULL_SHA" -f 'inputs[batch]=e40c23' \
  -f 'inputs[seeds]=101,202,20261030,303,31102026,404,505,606,707,8675309' -f 'inputs[at_once]=10' \
  -f 'inputs[scenario]=starters=Kindred,Sol,Echo; goal=dragon; edits=on; ticks=288000; sprint=on; strategist=off; voice=off; keep=none; lessons=on; atlas=on; rescue=on; advice=on; cap=24'
# One paired gate for one branch
gh api -X POST $R/actions/workflows/corpus-gate.yml/dispatches -f ref=main -f "inputs[ref]=$FULL_SHA"
# Checks of a head (use the full SHA), a job's log, a batch's artifacts
gh api "$R/commits/$FULL_SHA/check-runs?per_page=100" --jq '.check_runs[]|"\(.name) \(.conclusion // .status)"'
gh api "$R/actions/jobs/$JOB/logs" > job.log
gh api "$R/actions/runs/$RUN/artifacts?per_page=50" --jq '.artifacts[]|"\(.id) \(.name) \(.expires_at)"'
gh api "$R/actions/artifacts/$ID/zip" > seed.zip
# The four stuck columns: one folder per seed, one seed per process, from the repository root
python3 tools/eval/unclocked_stays.py <folder> 101 -v
```

- **[V] Costs.** A seed takes about 40 to 68 minutes. A PR's six GameTest shards take about 35 to 60. Forty jobs run at once for the whole account, so a batch, a gate and several PRs queue behind each other. A second repository adds no machines.
- **[V] Expiry.** e40c22's seed artifacts go on 27 January 2027, its summary and jar on 28 March.
- **[V] Reading.** The gate's verdict is in job `paired_verdict`. In a shard log, search for "required tests failed". The play is printed above its "Fixture placement:" line. Useful console searches: `died at`, `steps through the portal from`, `sees a fortress at`, `picked up`, `goal at`.
- **[J] A green gate means "no broad harm" and nothing else.** Send one gate a branch, after the staged counts. A stopped branch needs changed code before another.
- **[V] One push cancels the same branch's running CI.** A PR in conflict with main gets no CI at all.
- **[V] The weekly main-against-main gate** starts by itself on Sundays at 04:17 UTC (`corpus-weekly.yml`), 20 runs a side. Sunday 3 January's will include #1272's route change. Read it first.
- **[V] Merging is now different.** Use [merge.md](merge.md). The fleet's merge trains are finished: they predate the up-to-date rule. `tools/support-batch-01/train.py` still settles tracker and test-list conflicts well.

## How I coordinated, and what I would change

**[V]** One lead and twelve long-lived sessions, each owning a class of cause: fortress trips, water, magma, hoglins and piglins, known ways, CI speed, flakes, batches and so on. The lead handed out row numbers, approved an outline with a numeric mark, read code before the count, and read the mark after ten full games.

- **[J] Worked:** one owner per cause, marks written first, reading code before spending a count, and closing rows that missed their mark.
- **[J] Did not work:** the size. Long sessions are costly to wake. The lead became the queue. Rows multiplied faster than the two missing bars moved. Evidence lived in sessions until the day they all stopped.
- **[P] Instead:** one lead per milestone under the [usage guide](README.md#claude-max-usage-guide), a temporary worker for one question, and a push after every result. At most two player fixes open at once, both chosen from the newest batch's longest stays or most common deaths.

## Unfinished work

**[V]** Heads and text conflicts with main were checked on 2 January. "Tracker" means only `docs/feature-spec.md` conflicts. Counts were made on trees from before #1272, so merge main and repeat the related classes before a PR.

| Row, branch `claude/…` | Head | State | Left to do | Conflict |
| --- | --- | --- | --- | --- |
| **F-25c6i10** blaze rods kept at home, `movement-1228-rods-kept` | `79d04bb95` | Counted 40/40 twice; gate `52359373569` passed (p 0.760) | Weigh the sticks question below; main in; PR | none |
| **F-25c4eo11** out over a water hole's lip, `f25c4eo11-lip-1228` | `6727d6755` | Second count reported complete, every bar met | Two more rounds of 54 water classes, main's side, gate, PR | none |
| **F-25c6n50** home with no pickaxe, `f25c6n50-way-home-1228` | `776e9cd75` | Trial: tunnel home 20/20, main 0/10. Merged tree not compiled | Settle the "shut in" case's measure, kept moments, count, gate | tracker |
| **F-25c6n31** nearest table, `f25c6n31-table-near-1228` | `91e116110` | Count stopped: change 11 of 40 runs, all pass; main 7 of 20, red as expected | 13 main, 14 young, 15 aged runs, classes, gate | tracker |
| **F-25c6i38** off magma in a fight, `f25c6i38-off-magma-1228` (on n31) | `d02d04391` | Both review changes written, **not compiled** | Compile, play, count | tracker |
| **F-25c6k53** own portal below, `f25c6k53-own-portal-below-1228` | `e8571bdb9` | Two of three review changes in, the third half | Page section "Handover", then count | tracker |
| **F-25c6p25** hoglin under a pillar, `f25c6p25-leftbe-1228` | `799d83984` | Waits for F-25c6i38 on main | Two cases 40 times from zero | test list, tracker |
| **F-25c4if** swim under way kept, `f25c4if-swim-under-way-1228` | `874eb0425` | JUnit green; no staged case tells main from the change | A case from the kept ground, or rest it | none |
| **F-22c268** pillar on grass, `movement-1228-pillar-grass` | `6c1adb282` | Pushed, not counted | Count | tracker |
| **F-25c6k54** climb makes no step, `f25c6k54-no-step-1228` | `e2a2d43e0` | Read: 31 stuck minutes at most in e40c21 | Decide build or rest | tracker |
| Docs: e40c22 card, `e40c22-card-1228` | `4a1c1a912` | Marks written, results missing | Fill in, PR | none |
| Docs: F-25c6w hole trial, `f25c6w-hole-read-1228` | `3c5a487fd` | Ready | PR | none |

- **[V, session report] The sticks question on F-25c6i10.** The errand for sticks began in 16 test plays on main and 6 with the change. In eleven plays it had not come by the play's end. Decide whether that is a harmless delay before the PR.
- **Seen with no row:** on e40c21's 505 two players sat in an air pocket near -13, 56, -31 for 65,000 and 38,000 ticks, hardly any of it official (session report). F-25c4ig, a log line for what a player sees when it uses a table or furnace, was ordered and not begun.
- **Older code saved on 2 January, unreviewed:** `f25c6j2a-cases-1223` (`ba85f9346`), `f25c6n10-below-deck-1222` (`554d758c7`), `f22c135k1-code-wip` (`f3402b76f`).
- **Not verified:** the sessions REFACTOR, RUNNER 2, LOOPS, CI GREEN and NETHER LAVA were not woken. My notes show their last work pushed or closed, and FACTIONS A's too. Small local leftovers are possible.

### Open pull requests

| PR | What | Status on 2 January |
| --- | --- | --- |
| [#1288](https://github.com/Mathew-O/Kindred-MC/pull/1288) | Private training archive, another agent's | Merged 2027-01-02 as b8166096; backfill verified (see [lead page](lead.md)) |
| [#1283](https://github.com/Mathew-O/Kindred-MC/pull/1283) | Adaptive native pacing, another agent's draft | Hold: 2 ms pacing may hide a survival failure |
| [#1279](https://github.com/Mathew-O/Kindred-MC/pull/1279) | E-74, fifty players, docs | Behind main |
| [#1020](https://github.com/Mathew-O/Kindred-MC/pull/1020) | Stuck minutes by change, tools and docs | Mergeable, never decided. Its sums are upper bounds |
| [#996](https://github.com/Mathew-O/Kindred-MC/pull/996), [#930](https://github.com/Mathew-O/Kindred-MC/pull/930) | Blaze fire counts; fortress climb in the air | Drafts. The first missed its mark, the gate stopped the second. Don't resend unchanged |
| [#501](https://github.com/Mathew-O/Kindred-MC/pull/501), [#254](https://github.com/Mathew-O/Kindred-MC/pull/254) | Long told walks; unreachable logs | Stale drafts waiting for the owner. **[P]** Close both, keep the rows |

### Main's own CI

**[V]** From 28 December to 1 January about half of main's builds were red, each by one or two intermittent GameTests. The repeat signs are on [the F-27a24 list](../evidence/F-27a24.md) or a row of their own. These have no open row that I know of:

| Test | Sign | Runs |
| --- | --- | --- |
| `NativeShutIn.withOneOfThemInSightItsPlanWaits` | "STAGING: opened at 2418"; F-25c4hx's class | `53220040295`, `52354917779` |
| `NativeKnownWay.cutSinceItGivesTheStairsUpAndDigs` | "Not through" | `52917304882`, `52882021582` |
| `NativeFramePlaceTaken.aBatInItsCornersPlaceIsWaitedFor` | "The tenth not cast at 1198" | `53107978173` |
| `NativeHungryCrossing.afterAWholeDayHeld…` | "Not back within 1000 ticks", not its listed sign | `53107978173` |
| `NativeFrameAgain.aFrameFarRoundIsNotGoneBackTo` | not read | `53047040921` |
| `NativeObsidianPickup.theWaterTakenBack…` | "Went exploring with its obsidian left in the water"; F-22c94's old sign, whose row is closed | `53036457539` |
| `NativeBring.aLibrarianThatStrollsIsHeldInABoat…` | not read | `52917304882` |

The CI results F-27a24 was to fetch on 30 December were not fetched. Those runs' short-lived files are expiring, so its second reading will have a gap.

## Decisions waiting for the owner

**[V]** Never answered. **[J]** I recommend yes to all eight. Numbers 2 to 7 change tests or how they are counted, and some exist only because a counted scene may not be changed without the owner.

1. **F-25c6p11**, piglins with crossbows: accept 18 of 20 where the bar was 19 (`claude/f25c6p11-crossbow-shield-1226`, `a8e53045b`, old and in heavy conflict).
2. **F-22c206**, hoglin shelter test: look from the moment its own seal ends.
3. **[F-22c160](../evidence/F-22c160.md)**, blaze shelter test: up to 40 more ticks, with the blaze kept there.
4. **F-25c6n25**, digging out by hand: a smaller closed room and a new count (`claude/f25c6n25-by-hand-1227`, `d3d311cf6`; conflicts in code).
5. **[F-25c4gc](../evidence/F-25c4gc.md)**, pickaxe first: cave tests start in the dark and are recounted (`claude/f25c4gc-pickaxe-first-1227`, `f0d011082`; conflicts in code).
6. **F-25c4ea5**, night climb: a second count on larger rock stands (`claude/f25c4ea5-night-climb-1227`, `2b7463412`). It held 63 stuck minutes in e40c21.
7. **[F-25c4ea6](../evidence/F-25c4ea6.md)**, trip clock: write a new test with a real portal and a second trip.
8. **F-25c4eo9** part A, drowning: accept although main drowned in 12 of 20 where my bar was 14 (`claude/f25c4eo9-head-out-1227`, `fa303f841`).

Still frozen until the owner speaks: F-22c138's `liquidNear` guard, and server performance changes under M-06k. Chests are settled: players may open only chests they placed themselves (F-25c6i10a).

## Do not repeat

Each has its evidence on the row's page. **[V]** for the outcome, **[J]** for "don't".

| Tried | Outcome |
| --- | --- |
| Changing how a player turns while searching for a fortress (F-25c6v3, v5) | No more ground covered: 1.02 times main over 24 grounds |
| Keeping away from magma cubes, or a hole to fight them from (F-25c6w, w3) | No better than main; the hole never killed the cubes |
| Taking down one's own pillar without a pickaxe (F-25c6p26) | 33 of 40 |
| Carrying the night's dig through (F-25c6k36) | Stopped by the gate |
| Rescue and strategist model calls in the ladder | No measured gain; the ladder runs without a model |
| Kit chest at spawn, better armour for later lives (F-25c4gl) | Too few players ever have the iron to spare |
| F-25c6n48, F-35c3a, F-25c4ge1, F-25c4hr, F-25c6p18, F-25c4ea9 | Counted or trialled, rest |
| Digging netherrack "faster" | Eight or nine ticks a block is already a person's pace |
| Forcing a swim up below 150 air in the simulator | Reverted; see [rust.md](rust.md) |

## Known limits and technical debt

- **[J] The campaign files are too large to change safely.** Almost every conflict is there, in the tracker or in the test lists. Split by goal stage only with no fix in flight.
- **[J] The tracker is 1.7 MB with rows of a thousand words.** Search it by ID. Put detail on the evidence page.
- **[J] GameTests share one world and server.** Neighbouring fixtures leak light, mobs, time and difficulty, which explains many intermittents. [The reach table](../validation.md) covers only part of it.
- **[V] The ladder plays on Easy and the GameTests on Normal by default.** Fights differ.
- **[V] The ladder is not repeatable tick for tick.** Load, chunk threads and random draws differ ([E-40](../evidence/E-40.md)).
- **[J] The ladder's ten seeds are now a training set.** Fixes were shaped on them. The three reserved seeds stay untouched, and [fresh cohorts](../../.github/workflows/fresh-cohort-capture.yml) are the honest check on generalization.
- **[V] About 2,000 `claude/*` branches remain**, many of them trial trees. I could not delete them from a cloud session. Names like `-count`, `-trial`, `-main`, `-mutant` are disposable once their page is on main.

## The owner's preferences

**[V]** From the owner's own words, unless a file is named.

- The dragon run comes first. The Factions server waits. Elytra come after the dragon stages.
- Finish a block, then merge it, within [merge.md](merge.md). Earlier blanket approvals do not override that page.
- Say where things stand in plain words: outcome first, short, no internal shorthand. Ask few questions and only real ones.
- Use GitHub's machines in parallel. Spend model usage sparingly.
- Development should not depend on the owner's own computer.
- "Repair the scene" in December applied to one test (Shallow) only. Do not read it as a general permission.
- Earned progress only, no hidden knowledge, no model call on a tick, no weakened test, no wider timeout to hide a stuck spell, pinned versions, no new runtime dependency. These are in [AGENTS.md](../../AGENTS.md) and [the contract](../../minecraft_player_spec.md) and were repeated often.

## What I know that the repository does not tell you

- **[J] Players rarely fail at the hard part.** They fail going home, hungry and hurt, or while fetching something small. The dragon stages have hardly been reached by earned play, so expect new faults there.
- **[J] The best fixes removed a wrong belief.** "No way there", "this place is used up" and "I am safe here", remembered too long, cost more minutes than poor pathfinding.
- **[J] The second-best fixes were permission to stop.** Going home without the prize beat another attempt.
- **[J] Most safety rules were right alone and wrong together.** Before adding one, list what it will interrupt and what will interrupt it.
- **[J] A lower stuck number can be a worse player.** A player resting for thirty minutes, sealed in, scores well in the official column. Read the "held" column and the told-beside figures.
- **[J] Deaths reset trouble.** A death can end a long stay, so a fix for deaths may raise stuck minutes and the reverse. Read both together.
- **[J] When a session is certain, ask for the log line.** Confident summaries were sometimes wrong, mine included. I once passed on a fact about a play I had not checked, and a session built on it.
- **[J] Most test reds were the test.** The dangerous ones were the few real faults filed as flakes. F-25c4ic, a player filling in its own way out again, showed in two batches' logs before anyone counted it.
- **[V] Two scheduled wakes lived outside Git; both were switched off on 2027-01-02** and one three-hourly lead check-in replaced them. As written at handover: an hourly coordinator check-in told its session to resume the fleet, and a one-off on 3 January at 04:20 UTC woke a worker for the weekly comparison (session report). Neither fits this transition. The owner decides; I changed neither.
- **[V] My working files go with my container:** 3,483 lines of run log, unpacked batches e40c15 to e40c22, and small scripts. What matters is here, on row pages or in `tools/`. Consoles of the batches before it are on `claude/corpus-data-…` branches. **e40c22's are only in its artifacts until 27 January.**

## Evidence and decisions

- **Checked for this note:** main's head and merged PRs since 28 December, every branch head and conflict in the table, gate `52359373569`, main's red runs, e40c22's ten result files and consoles, open PRs and live merge rules.
- **Not checked:** e40c22's causes and marks, session counts reported on 2 January, and whether #1272's route change moves play. Its CI passed; no paired gate or batch was found for it.
- **No experiment was run for this note and no runtime file changed.**
- **What would weaken its main claim:** two batches in a row whose longest stays share one cause. Then one large fix would beat the many small ones, and the "different places every time" reading is wrong.

## Next action

All **[P]**, in order. Each ends in a report to the owner.

1. **Publish e40c22** on its card. Read its longest five stays and its deaths by cause. Reading only.
2. **Read Sunday's weekly gate.** If it is stopped, pause gates and look at #1272 first.
3. **Land F-25c6i10, then F-25c4eo11.** They are closest to done and do not conflict. Then choose between F-25c6n50 and F-25c6i38 by what e40c22 shows.
4. **Run one ladder batch on main** (e40c23), with the owner's word. It is the first on the changed route code. Write its card before it starts.
5. **Test the trip idea on paper first.** From existing logs, compare deaths per Nether trip for first, later, ready and unready trips. Only then propose shared or fewer trips.
6. **Run E-73's baseline as its own milestone** in another lead session ([research handoff](research.md)). It changes no behavior and can run beside E-40.
7. **Keep dashboard, Rust and training work in their own topics.** They should not wait on this one or share its branch.

Update this note when e40c22 is published, when a row in "Unfinished work" merges or rests, or when the owner answers one of the eight decisions. Delete it when nothing in it is still open.
