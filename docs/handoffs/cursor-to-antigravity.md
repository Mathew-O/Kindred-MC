# Cursor to Antigravity handoff — 30 December 2026

This handoff preserves Kindred-MC simulation/performance work and records the verified git, CI, and measurement state so Antigravity can resume without the Cursor conversation. Native Minecraft remains the release authority. Do not treat this page as a passed release gate.

Inspection time: about 10:35 PM ET on 2026-12-30. Both checkouts were clean of tracked edits. Foundation branch `feat/rust-acceleration` had no uncommitted work. Fidelity branch `feat/native-simulation-fidelity` had no uncommitted tracked edits; an unfinished fp12 native recapture existed only under `/tmp` and is now copied into this branch.

## Current Objective

Resume as lead simulation/performance engineer on Kindred-MC. Optional Rust acceleration is advisory. Native Minecraft GameTests and live play remain the release authority.

The assigned program is Phases 0–7 from the latest user brief:

0. Finish and merge the Rust/simulation foundation.
1. Native differential debugging with tick telemetry.
2. Combat fidelity.
3. Movement and pathing fidelity.
4. Rust closed-loop expansion.
5. Screening.
6. Evaluation methodology.
7. Dashboard.

Immediate continuation is Phase 1 on `feat/native-simulation-fidelity`. Foundation PR [#1272](https://github.com/Mathew-O/Kindred-MC/pull/1272) is open, marked ready, and not merged. The user instruction for this handoff is: do not merge into `main`.

## Completed Work

### Foundation on `feat/rust-acceleration` / PR #1272

Prior Antigravity work through `71c63f50` remains intact. Later Cursor work on this branch includes:

- Trace v2, strict Rust–Java differential comparison, world reuse, `.escene` sidecars, capability matrix, `kindred integrate --stream`, `kindred screen`, `kindred diagnose`.
- Corpus combat scaled to vanilla Java 1.21.1 Easy values: zombie melee 2.5, skeleton fire rate 60 ticks.
- Coverage **417/417** loaded ground captures. Unsupported-block skips **0**. Palette 50/64. `SCENE_FORMAT_VERSION = 12`. `ENGINE_SCENE_CACHE_VERSION = 5`.
- Production `companion-core` pathfinding/sight changes (`Side.ARRAY`, `LongObjMap`, `Sight`/`Navigator`/`Digger` allocation reductions) are intended prior work on #1272.
- Fabric/`settings.gradle` has **no Rust dependency**. `tools/rust` is optional tooling. The mod jar does not require the Rust CLI.
- Closed-loop screening eats parsed bread, cooked meat, and raw meat, and can drop one edible item or the iron chestplate.
- Optional `.github/workflows/rust-tools.yml` runs Python/Rust unit tests and Clippy. Native GameTests remain in `build.yml`.
- Current `origin/main` `82f3f99d` was merged into the foundation branch at `6ca7c211`. That merge brought dashboard/research/CODEOWNERS changes only.

Verified foundation measurements, independent remeasure on `3e73303b` unless noted:

| Class | Result |
|---|---|
| Corpus load | **417/417** |
| Rust vs Java trace replay | **417/417 strict** |
| Java vs historical native, survival | **178/284**, fp=24, ff=82 |
| Java vs historical native, kind-aware | **132/225**, fp=11, ff=82, unavailable=59 |
| Diagnose buckets on 82 survival false fails | zombie **24**, drowning **14**, skeleton **13**, spider **8**, spell **6**, other **17** |

These classes are not equivalent. Rust–Java agreement does not prove native fidelity. Historical native agreement is against stored corpus baselines, not against later recaptures.

A drowning swim-up trial was reverted in `a2236aea` and must not be reintroduced. Breath math and `die()` stay unchanged. Native-pass and native-fail drowning scenes can share the same start geometry.

### Phase 1 telemetry on `feat/native-simulation-fidelity`

Branch HEAD at inspection, before this handoff commit: `047d0e802b004c5981102deb43f185027a54dc57`. Merge-base with foundation: `a93547ce`. The branch is **108** commits ahead of that foundation head and does **not** contain later foundation commits `f40b6e39`, `6ca7c211`, or `a3b87c329`.

Completed Phase 1 machinery:

- Schema `kindred.native.telemetry` v1, JSON Lines.
- Opt-in capture via `KINDRED_NATIVE_TELEMETRY=<dir>` or `-Dkindred.native.telemetry=<dir>`.
- `NativeTelemetry` in the GameTest source set, hooked from `ReplayGameTests.play()`.
- End-record `alive` is body survival from the last tick sample. Replay pass/fail stays in `verdict`.
- Coordinates are scene-local. Position comparison uses displacement from each trace start (`cellDelta`).
- CLI: `capture-native`, `compare --traces`, `divergence`, `diagnose --deep`, `fidelity-report`. Existing `kindred compare <baseline> <candidate>` is unchanged.
- Progress log: [`docs/simulation-fidelity/PROGRESS.md`](../simulation-fidelity/PROGRESS.md).
- Historical corpus JSON still contains start state only. Historical baseline was **not** rewritten.

Targeted recapture recorded in `PROGRESS.md`:

- All **82** historical survival false fails, plus native-fail drowning `factions-110-d5057a4-110-kindred-254029`.
- Combined comparison of those **83** scenes: `compared=83 agreed=0 diverged=83 nativeMissing=0 simMissing=0`. Native recapture ends **73 pass / 10 fail**. Sim `alive` was false on all 83. First divergence native tick: t=0 on 4, t=5 on 37, t=10 on 27, later on 15. First-divergence fields: `cellDelta` 53, health 38, food 4, fire 3, air 2. The four t=0 health deltas are the native `Math.max(1, scene health)` staging clamp.
- **22 of 24** historical survival false-pass scenes recaptured through fp11. `PROGRESS.md` remaining-discrepancy text still says 105 scenes because 83 + 22 = 105.

CI history already recorded on the foundation branch, not re-run in this handoff:

- `3e73303b` required checks passed, including all 6 GameTest shards and required `build` (run `52874486014`).
- `a93547ce` required checks passed, including required `build` (run `52879828420`).
- `f40b6e39` required checks passed, including required `build` (run `52885041343`, completed 2026-12-31T02:57:27Z / 9:57 PM ET).

Later docs/main-merge heads restarted CI. See Testing Status for the actual current observation.

## Partially Completed Work

### Foundation merge

PR #1272 is open, not draft, not merged. Head `a3b87c3293c3b3b1e76e86c5a0571de743796d29`. Base `main` `82f3f99da68ca14863975125d6fb9320ce18be61`. GitHub reported `mergeable: true` and `mergeable_state: blocked`. Reviews: none. CODEOWNERS names `@Mathew-O` for all paths.

The user instruction for this handoff is do not merge into `main`. Even after CI finishes, do not merge #1272 unless required checks on the current head pass **and** review requirements are satisfied.

### Phase 1 recapture and diagnosis

`PROGRESS.md` header is stale: it still names HEAD `2fbe178f9`. Actual pre-handoff HEAD is `047d0e802`. Next-task text still says continue the remaining two historical survival false-pass scenes.

Those two scenes were recaptured after `047d0e802` and were **not** compared or committed by the previous worker:

| Scene | Historical role | Observed native end record |
|---|---|---|
| `e40a23-3115b1c-101-sol-96652` | remaining survival false pass | `verdict=fail`, `alive=false`, cause `R5541c37_1 was slain by Zombie` |
| `e40c4-b23acc0-303-kindred-216560` | remaining survival false pass | `verdict=pass`, `alive=true` |

Capture command completed in tmux session `native-capture-fp12` with `CAPTURE_EXIT:0` and wrote `/tmp/native-telemetry-fp12`. Gradle `runCorpus` exited 1 because one recapture failed its native pass rule; capture still wrote both traces. No `/tmp/sim-diff-fp12` directory exists. Java differential replay, `divergence`, and the `PROGRESS.md` update were not done.

This handoff preserves those traces at:

- [`docs/simulation-fidelity/observed/fp12/e40a23-3115b1c-101-sol-96652/run-1.jsonl`](../simulation-fidelity/observed/fp12/e40a23-3115b1c-101-sol-96652/run-1.jsonl)
- [`docs/simulation-fidelity/observed/fp12/e40c4-b23acc0-303-kindred-216560/run-1.jsonl`](../simulation-fidelity/observed/fp12/e40c4-b23acc0-303-kindred-216560/run-1.jsonl)

No combat, pathing, `die()`, or swim-up fidelity fix has been implemented on the Phase 1 branch. Observed tick deltas are recorded; causes beyond the first aligned delta remain inferred.

### Later phases

Phase 2 combat fidelity, Phase 3 movement/pathing, Phase 4 Rust closed-loop walking/combat/crafting, Phase 6 evaluation methodology, and Phase 7 dashboard work from this assignment have not started. Foundation screening already exists and is not a substitute for those phases.

## Remaining Work

1. Finish fp12: replay the two preserved scenes with `--backend differential`, compare against the preserved native traces, and record observed results in `PROGRESS.md`. Do not rewrite historical corpus baselines.
2. Keep observed field deltas separate from inferred causes. Recapture outcomes can disagree with stored baselines; comparison uses the newly observed trace.
3. After #1272 lands, rebase `feat/native-simulation-fidelity` onto updated `main` and open a draft PR. Do not rebase onto unmerged foundation unless that is an explicit later instruction. Do not merge during this handoff.
4. Wait for required checks on the current #1272 head. Do not invent a pass.
5. Phase 1 still needs diagnosis-driven fidelity work. Do not reintroduce the swim-up. Do not change `die()` without a paired Java/Rust commit and a new agreement measurement.
6. Then continue Phases 2–7: combat fidelity, movement/pathing, Rust closed-loop, screening follow-through, evaluation methodology, dashboard.
7. Native GameTests remain the release gate. Policy tests, Rust replay, and screening do not authorize native gameplay claims.

## Technical Context

Repository: [Mathew-O/Kindred-MC](https://github.com/Mathew-O/Kindred-MC). Java 21, Fabric, Minecraft 1.21.1, versions pinned in `release-manifest.json`. No silent upgrades.

Authority split:

- Native Minecraft / GameTests: release authority.
- Java `companion-sim`: current simulator under test.
- Optional Rust `tools/rust`: advisory replay, differential, screening, and fidelity comparison.

Important paths:

- Foundation handoff: `docs/rust-acceleration/HANDOFF.md`
- Phase 1 progress: `docs/simulation-fidelity/PROGRESS.md`
- Native capture: `companion-server-adapter/src/gametest/java/dev/kindred/fabric/NativeTelemetry.java`
- Replay hook: `ReplayGameTests.play()`
- Fidelity parser/aligner: `tools/rust/crates/kindred-sim/src/fidelity.rs`
- CLI: `tools/rust/crates/kindred-cli/src/main.rs`
- Java traces: `-Dkindred.sim.trace=<dir>`

Working commands:

```sh
python3 -m unittest discover -s tools/sim -v
cargo test --manifest-path tools/rust/Cargo.toml
cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings
cargo build --manifest-path tools/rust/Cargo.toml --release

BIN=tools/rust/target/release/kindred
"$BIN" corpus validate --jobs 4
"$BIN" replay --all --backend java --out /tmp/java_out --jobs 4
"$BIN" replay --all --backend rust --out /tmp/rust_out --jobs 4
"$BIN" replay --all --backend differential --out /tmp/diff_out --jobs 4
"$BIN" capture-native --scene e40a23-3115b1c-101-sol-96652 --scene e40c4-b23acc0-303-kindred-216560 --out /tmp/native-telemetry-fp12
"$BIN" replay --scene e40a23-3115b1c-101-sol-96652 --scene e40c4-b23acc0-303-kindred-216560 --backend differential --out /tmp/sim-diff-fp12
"$BIN" compare --traces --native docs/simulation-fidelity/observed/fp12 --sim /tmp/sim-diff-fp12/traces
"$BIN" divergence --native docs/simulation-fidelity/observed/fp12 --sim /tmp/sim-diff-fp12/traces
"$BIN" diagnose --deep --java-out /tmp/sim-diff-fp12/sim --native docs/simulation-fidelity/observed/fp12 --sim /tmp/sim-diff-fp12/traces
"$BIN" fidelity-report --native docs/simulation-fidelity/observed/fp12 --sim /tmp/sim-diff-fp12/traces --json
```

Hardware used for foundation measurements: 4 vCPU Intel Xeon, ~15 GiB RAM, rustc 1.83.0, OpenJDK 21.0.13, Python 3.12.3. Corpus baseline `9dfe82cf` / `pre_f27a21_f27a22`.

Known simulator limits that still matter:

- Java `SimRun.die()` does not reset air, burning, or exhaustion. Native Minecraft does. Rust matches the Java simulator, not native respawn.
- Native corpus replay stages health with `Math.max(1, scene health)`.
- Partial-block collision is cell-level. Stair stepping, soul-sand slow, dripleaf tilt, and ladder climbing are not modeled.
- Rust closed-loop has no mob AI, planner, crafting, tool wear, walking, or combat.
- Capture header `captureCause` is the original scene death, not the recapture outcome.

Worktrees at inspection:

- `/agent/repos/Kindred-MC` on `feat/rust-acceleration` at `a3b87c329`
- `/tmp/kindred-native-fidelity` on `feat/native-simulation-fidelity` at `047d0e802` before this handoff

Previous worker `bc-b10ebb9d-4152-528e-93a0-9e1f8fe93383` had been implementing Phase 1 recapture. Its committed work through `047d0e802` was left intact. Idle tmux capture sessions from that work remain on the inspection VM; they were not killed.

## Known Issues

- Historical native agreement is still 178/284 survival and 132/225 kind-aware. Phase 1 recapture did not rewrite those baselines.
- Combined 83-scene recapture agreed with the Java simulator on **0** scenes.
- Recapture outcomes can disagree with stored native baselines. Examples recorded in `PROGRESS.md` include `e40a15-dbf4e5c-404-kindred-36022` dying to a Zombie on recapture after a historical native pass, and `factions-110-d5057a4-110-kindred-254029` dying to a Drowned with air 300 after a historical drowned label.
- Drowning false fails remain an escape/pathing gap. A physics swim-up is not justified by start geometry.
- `PROGRESS.md` HEAD line is stale relative to `047d0e802`.
- Foundation `docs/rust-acceleration/HANDOFF.md` on `feat/rust-acceleration` is newer than the copy on the fidelity branch, which still describes #1272 as draft and an older `main` base.
- PR #1272 body still contains an older draft summary above the later Cursor update. Use the current head, this handoff, and live GitHub checks rather than the oldest PR text.
- GameTest shard 4 has a history of flakes on this repository. A single failed shard is not automatically a product regression; read the job log before changing code.
- `/tmp` telemetry from earlier recaptures exists only on the inspection VM. The committed record of those runs is `PROGRESS.md`.

## Testing Status

This handoff did **not** re-run corpus replay, native recapture, GameTests, or the Gradle suite.

Observed CI on foundation head `a3b87c329` at about 10:35 PM ET:

- Workflow [Build and test run 52890387146](https://github.com/Mathew-O/Kindred-MC/actions/runs/52890387146): **in_progress**.
- `changes`: success
- `support`: success
- `junit`: success, completed 10:17 PM ET
- `rust-tools` [run 52890387165](https://github.com/Mathew-O/Kindred-MC/actions/runs/52890387165): success
- `dashboard`: skipped
- `gametests (1)` through `gametests (6)`: **in_progress**, still on `Run native GameTests`
- required job `build`: **not started**; it waits on `junit` and `gametests`
- Combined commit status: **pending**

Do not treat #1272 as green. Earlier passes on `3e73303b`, `a93547ce`, and `f40b6e39` do not qualify the current post-merge head.

Fidelity branch `feat/native-simulation-fidelity` at `047d0e802`: **no GitHub Actions runs and no check runs**. There is no pull request for that branch, and `build.yml` runs on `pull_request` or pushes to `main`, not on an un-PR'd feature branch.

Local GameTests were not re-run for this handoff.

## Git State

- Repository: `Mathew-O/Kindred-MC` (`https://github.com/Mathew-O/Kindred-MC`)
- Branch name: continue from `feat/native-simulation-fidelity`. Foundation work remains on `feat/rust-acceleration`.
- Latest commit SHA:
  - Continuation branch before this handoff: `047d0e802b004c5981102deb43f185027a54dc57`
  - Foundation branch: `a3b87c3293c3b3b1e76e86c5a0571de743796d29`
  - `main`: `82f3f99da68ca14863975125d6fb9320ce18be61`
  - After this handoff is committed, use the new `feat/native-simulation-fidelity` HEAD. The GitHub blob for this file is the durable pointer.
- Pull request URL, if applicable:
  - Foundation: https://github.com/Mathew-O/Kindred-MC/pull/1272 (open, ready, not merged)
  - Fidelity: none
- Outstanding changes:
  - Both inspected checkouts were clean before this handoff.
  - Uncommitted fp12 native traces were preserved under `docs/simulation-fidelity/observed/fp12/`.
  - Fidelity branch is based on older foundation `a93547ce`, not current foundation `a3b87c329`.
  - No force-push. No merge into `main`.
- Merge requirements:
  - Do not merge #1272 unless required checks on the **current** head pass and review requirements are satisfied.
  - User instruction for this handoff: do not merge into `main`.
  - Branch protection previously required an up-to-date head; `main` is currently `82f3f99d`, and #1272 already contains that merge.
  - Required `build` on `a3b87c329` had not finished at inspection.
  - CODEOWNERS requires `@Mathew-O`. Recent unrelated PRs landed with 0 GitHub reviews; that history is not permission to skip current review rules.
  - Do not open or merge a fidelity PR until Phase 1 is ready and the foundation branch it depends on is actually on `main`, unless a later instruction says otherwise.

## Research Alignment

Kindred-MC builds persistent AI players that earn survival progress. Simulation and Rust tooling exist to make replay, screening, and diagnosis cheaper. They do not replace native qualification, earned inventory, or live playthrough evidence.

Research constraints that still bind this work:

- Native Minecraft remains authoritative.
- Do not invent achievements, grant gear, or rewrite historical corpus baselines to manufacture agreement.
- Separate observed telemetry from inferred causes.
- Keep optional hosted models out of the per-tick path.
- Production pathfinding/sight changes on #1272 are intended prior work; they are not a license to add further native movement changes without GameTest evidence.
- The companion-product roadmap is retired. Follow `minecraft_player_spec.md`, `docs/player-architecture.md`, `docs/feature-spec.md`, and `docs/validation.md`.

Dashboard and Research-tab work already on `main` (`#1273`, `#1274`, `#1275`) is separate from Phase 7 of this simulation assignment. Do not treat those merges as completion of the fidelity dashboard.

## Instructions for Antigravity

1. Start from `feat/native-simulation-fidelity`. Fetch first. Do not reset, force-push, or discard later commits.
2. Read this file, `docs/simulation-fidelity/PROGRESS.md`, and `docs/rust-acceleration/HANDOFF.md`. If those disagree with live git/CI, trust live git/CI and then the newest committed evidence.
3. Finish fp12 using the preserved traces. Record observed results. Do not rewrite historical baselines.
4. Do not reintroduce the drowning swim-up.
5. Do not merge #1272 or any other branch into `main` unless a later user instruction explicitly allows it **and** required checks on the current head pass **and** review requirements are satisfied.
6. Do not add a Rust dependency to the Fabric build.
7. Keep native telemetry opt-in. Disabled capture must stay a no-op.
8. After foundation merge, rebase the fidelity branch onto updated `main` and open a draft PR. Until then, leave the fidelity branch based on `a93547ce` unless a later instruction says to merge or rebase sooner.
9. Continue Phases 2–7 only after Phase 1 evidence is recorded. Combat and pathing fixes need native traces, not only Java/Rust agreement.
10. Follow `AGENTS.md`: claim tracker work before implementation, keep LIVE EDIT markers off finished docs, and never invent passed release gates.
11. Preserve unrelated work. If another checkout or worktree is dirty, inspect it before editing.
12. Report measurements with the class labels used here: load, Rust–Java strict, historical native agreement, recapture agreement, GameTest CI. Do not collapse them into one “simulator accuracy” number.

## Antigravity Takeover Update (2026-12-31)

- Built `tools/rust/target/release/kindred` cleanly (rustc 1.100.0, OpenJDK 21.0.13, Python 3.12.16). `python3 -m unittest discover -s tools/sim -v` passed (3/3).
- Completed `fp12` differential replay and aligned comparison against the preserved traces under `docs/simulation-fidelity/observed/fp12/` and recorded results in [`docs/simulation-fidelity/PROGRESS.md`](../simulation-fidelity/PROGRESS.md):
  - **Rust–Java strict:** 2/2 (`rustExecUs=1150`, `rustDiffWallMs=2`).
  - **Historical native agreement:** 0/2 survival (`fp=2, ff=0`), 0/2 kind-aware (`fp=2, ff=0, unavailable=0`).
  - **Recapture comparison (`compared=2 agreed=0 diverged=2`):**
    - `e40a23-3115b1c-101-sol-96652`: first divergence `t=5` (`simTick=10404`) `cellDelta` native `0 0 -1` vs sim `0 0 0`; native died to Zombie at `t=186` (matching historical cause), sim ended ALIVE.
    - `e40c4-b23acc0-303-kindred-216560`: first divergence `t=0` (`simTick=10290`) `health` native `1.000` vs sim `0.833` (staging clamp); native survived through `t=1200` with no hurts (disagreeing with historical Zombie death), sim ended ALIVE.
- All **107** targeted recapture scenes (82 historical survival false fails + 1 native-fail drowning + 24 historical survival false passes) are now recorded in `PROGRESS.md`.
- **PR #1272 CI observed on `a3b87c329` (run `52890387146`, completed):** 5/6 GameTest shards passed (`gametests (1, 2, 3, 4, 6)`), `changes`, `support`, `junit`, and `rust-tools` passed, `dashboard` skipped. **`gametests (5)` failed** on `nativecoverblazeclosegametests.badlyhurtwithablazecloseaboveitstillputsupitscover` (`Died: Coverclose, 5 ticks in: died true; health 0.0; first cover step at 3, first cover -1 ticks after; cover refused 0, cells passed over 0; its own box in the first cover cell true; the blaze alive`), causing required `build` to fail. PR #1272 was **not** merged (`CODEOWNERS` requires `@Mathew-O`).
- **Paired Java+Rust respawn reset (`SimRun.die()` + `SimAction::Respawn`):**
  - Reset `exhaustion = 0`, `air = 300`, and `burning = 0` on respawn in [`SimRun.java`](../../companion-sim/src/main/java/dev/kindred/sim/SimRun.java) and [`engine.rs`](../../tools/rust/crates/kindred-sim/src/engine.rs) to match vanilla Minecraft 1.21.1.
  - Updated [`capability.rs`](../../tools/rust/crates/kindred-sim/src/capability.rs), [`main.rs`](../../tools/rust/crates/kindred-cli/src/main.rs), and the two Rust respawn tests (`trace_v2_eat_and_respawn_match_java_die_semantics`, `chest_armor_reduces_hurt_and_respawn_clears_it`).
  - **Validation:** `cargo test` **31/31** passed, `cargo clippy --all-targets -- -D warnings` clean, release build clean, `python3 -m unittest discover -s tools/sim -v` **3/3** passed.
  - **Rust–Java strict differential replay (417 scenes):** **417/417 strict** (`actionsExecuted=216937`, `worldMutations=10012`; `javaSimWithTraceMs=21147`, `rustDiffWallMs=777`, `rustExecUs=426860`).
  - **Historical native agreement (417 scenes):** unchanged — survival-only **178/284** (62.7%; `fp=24, ff=82`, 107 intermittent, 26 unknown); kind-aware **132/225** (58.7%; `fp=11, ff=82, unavailable=59`). Diagnose buckets unchanged (`zombie_combat` 24, `other` 17, `drowning_escape_or_air` 14, `skeleton_combat` 13, `spider_combat` 8, `spell_native_stuck_sim_died` 6).
  - **fp12 parity check:** 2/2 strict, identical first-divergence records.
- **Recommended next steps:**
  1. Triage or rerun PR #1272 `gametests (5)` (`nativecoverblazeclosegametests.badlyhurtwithablazecloseaboveitstillputsupitscover`); note `6ca7c211` only merged docs/dashboard/CODEOWNERS from `origin/main` and earlier heads `3e73303b`, `a93547ce`, and `f40b6e39` passed all 6 shards.
  2. Obtain `@Mathew-O` review and merge PR #1272 once required checks pass.
  3. Rebase `feat/native-simulation-fidelity` onto updated `main` and open a draft PR.
  4. Advance Phase 2 combat fidelity (`zombie_combat` 24, `skeleton_combat` 13, `spider_combat` 8) using the captured native traces rather than Java/Rust-only assumptions. Do not reintroduce drowning swim-up.


