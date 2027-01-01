# Phase 5 Simulation Fidelity — Handoff

Branch: `feat/phase4-calibration-and-combat` (stacked on Phase 3 PR [#1282](https://github.com/Mathew-O/Kindred-MC/pull/1282), synced to `origin/main` `b6135a8b` / PR #1284 at `74ea586a`).
Last updated: 2027-01-01.
Evidence: [`docs/simulation-fidelity/phase5-confidence-report.json`](../simulation-fidelity/phase5-confidence-report.json), [`docs/simulation-fidelity/phase4-results.json`](../simulation-fidelity/phase4-results.json), [`.github/workflows/fresh-cohort-capture.yml`](../../.github/workflows/fresh-cohort-capture.yml).

## 1. PR #1282 status

- Previously failed shards 2 & 5 passed their reruns on `2a29da61` (run `53047082991`: `gametests (2)` 37m20s, `gametests (5)` 32m42s, `build` 12s).
- Synchronized `feat/phase3-escape-fidelity` with `origin/main` (`b6135a8b`, PR [#1284](https://github.com/Mathew-O/Kindred-MC/pull/1284) experiential learning proposal) at **`74ea586a`**; CI is running on the updated head.
- Once #1282 merges, rebase `feat/phase4-calibration-and-combat` onto updated `main` and open its PR.

## 2. Phase 5 implemented changes

1. **H10 — `Drowned` aquatic mob separation (paired Python + Rust + Java)**
   - Previously `tools/sim/corpus_scenes.py:172` and `tools/rust/crates/kindred-replay/src/lib.rs:341` silently collapsed `"drowned"` into `"zombie"`, so Drowned mobs burned in daylight while submerged and logged `"was slain by Zombie"`.
   - Files: `tools/sim/corpus_scenes.py`, `tools/rust/crates/kindred-replay/src/lib.rs` (`SCENE_FORMAT_VERSION` `12 → 13`), `companion-sim/src/main/java/dev/kindred/sim/SimRun.java`, `tools/rust/crates/kindred-cli/src/main.rs` (`drowned_aquatic_combat` bucket separate from `drowning_escape_or_air`).
   - Result: **417/417 strict Rust–Java parity**, `drowned_aquatic_combat: 1`, `zombie_combat: 17 → 16`, `drowning_escape_or_air: 8`.

2. **Evaluation methodology upgrade (`tools/sim/confidence.py`)**
   - Added `majority_class_baseline` and `native_failure_detection_rate` (specificity / TNR) alongside `balanced_accuracy`, `precision`, `recall`, `fpr`, `fnr`, Wilson 95% CIs, and coverage vs error.

3. **Bounded fresh-cohort capture workflow (`.github/workflows/fresh-cohort-capture.yml`)**
   - Manual `workflow_dispatch` only (never auto-triggered).
   - Refuses E-40 reserved gate seeds (`174715391`, `975300345`, `1558755810`) and existing eval seeds (`tools/eval/seeds-10.txt`).
   - Resource estimate: up to 6 shards × ~20 scenes, ~35–50 min wall time (~3.5–5 runner-hours), ~5–20 MB telemetry artifacts. Dry-run guard stays active until maintainer enables live server shards.

## 3. Complete Phase 5 metrics (417 ground corpus scenes, `H1+H2+H3+H6b+H7+H10`)

| Split | n | Agree | Raw % | Majority baseline | Balanced acc | Fail detection (spec) | Prec | Rec | FPR | FNR |
|---|---|---|---|---|---|---|---|---|---|---|
| **ALL** | 284 | 199 | 70.1% | **81.0%** | **0.617** | **0.481** | 0.861 | 0.752 | 0.518 | 0.248 |
| **DEV** | 199 | 138 | 69.3% | 80.9% | 0.610 | 0.474 | 0.857 | 0.745 | 0.526 | 0.255 |
| **VAL** | 85 | 61 | 71.8% | 81.2% | 0.634 | 0.500 | 0.869 | 0.768 | 0.500 | 0.232 |

- **Kind-aware agreement:** `151/221 (68.3%)`, `fp=13`, `ff=57`, `unavailable=63`.
- **Rust–Java strict parity:** **`417/417`** (`actionsExecuted=217392`, `worldMutations=10387`).
- **Remaining `kindred diagnose` (57 ff):** `zombie_combat` 16, `other` 12, `skeleton_combat` 10, `drowning_escape_or_air` 8, `spider_combat` 6, `spell_native_stuck_sim_died` 4, `drowned_aquatic_combat` 1.

*Why raw agreement alone misleads:* always predicting `"pass"` gets `81.0%` raw accuracy with `0.0%` native failure detection (`bal_acc = 0.500`). The simulator beats the majority baseline on balanced accuracy (`0.617` vs `0.500`) and catches `48.1%` (`50.0%` on VAL) of native failures, while `unsupported_or_ood` (`health < 1.0`) reliably isolates the `30.0%` failure regime.

## 4. Computational overhead breakdown (417 scenes, `--jobs 4`)

- `javacMs`: `9,898 ms` (cold compile)
- `importMs`: `1,935 ms`
- `javaSimWithTraceMs`: `19,432 ms`
- `rustInitUs`: `194,914 µs` (`194.9 ms`)
- `rustExecUs`: `449,126 µs` (`449.1 ms`)
- `rustDiffWallMs`: `819 ms`
- `totalMs`: `32,088 ms` (`total_wall_s=32.094 s`)
- `child_peak_rss_kb`: **`390,136 KB` (~381 MB peak RSS)**
- `child_user_s`: `98.343 s`, `child_sys_s`: `7.782 s`

*Note:* Rust replay (`~0.82 s`) is **not** an end-to-end simulation speedup; Java planning + trace generation dominates (`~19.4 s`).

## 5. Alignment with `docs/proposals/experiential-learning.md`

- No autonomous learning or persistent simulated memories were implemented.
- Per the proposal, simulated traces remain strictly advisory (`provenance = "simulated"`), never mixed with `native_observed` memories, and `unsupported_or_ood` / `uncertain` tiers must not become positive or negative learning labels.

## 6. Next steps (Phase 6)

1. Merge PR [#1282](https://github.com/Mathew-O/Kindred-MC/pull/1282) once CI passes on `74ea586a`.
2. Rebase `feat/phase4-calibration-and-combat` onto updated `main`, open its PR, and merge after CI passes.
3. Maintainer decision on enabling live server shards in `.github/workflows/fresh-cohort-capture.yml` to seal a fresh 100–120 scene untouched test cohort.
4. Implement general **combat kiting/retreat** (`zombie_combat` 16 + `skeleton_combat` 10 + `spider_combat` 6 = 32/57 ff) before re-evaluating H9 daylight undead burning.
