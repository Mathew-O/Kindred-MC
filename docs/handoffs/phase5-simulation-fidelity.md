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
- `.github/workflows/fresh-cohort-capture.yml` stays in **dry-run mode** pending explicit maintainer approval of runner compute (~3.5–5 runner-hours).

## 6. Failed & deferred hypotheses (do not re-run blindly)

- **H4 — Non-chestplate armor (`iron_boots`, `iron_helmet`):** deferred — all 5 scenes carrying them already agree (`game=pass, survivalPass=true`).
- **H5 / H9 — Vanilla daylight undead burning (1 HP / 20 ticks):** reverted twice (before and after H7). Fixed 5 false passes (`fp: 28→23` survival, `13→8` kind-aware) but regressed 9 passing scenes (5 VAL, dropping VAL `71.8% → 67.1%`) because `SimRun` lacks combat kiting/retreat against burning undead.
- **H6 — Depth-6 3D BFS `breathe()`:** superseded by H6b — cut `drowning_escape_or_air` `16 → 4` but added 5 survival false positives (`fp: 24 → 29`) under overhangs.
- **Reverted Cursor drowning swim-up (`a2236aea`):** physics swim-up stays out.

## 7. Next research hypothesis (H12 — documented only, NOT implemented)

- **H12 — General combat kiting and retreat:** Align `SimRun.retreat()` / `SimRun.fight()` spacing, sprint-retreat speed, and low-health disengagement with native `NativeFightAction` (targeting the remaining 32/57 combat false fails: `zombie_combat` 16, `skeleton_combat` 10, `spider_combat` 6).
- **Success criterion:** Reduce combat false fails without increasing survival false positives (`<= 28`, ideally `<= 24`), improve `balanced_accuracy` (> `0.617`) and `native_failure_detection_rate` (> `0.481`) on both DEV and VAL, and maintain `417/417` strict Rust–Java parity.
- **Only after H12:** Re-test **H9** (daylight undead burning) to recover the 5 daytime false passes without regressing passing scenes.

## 8. Outstanding limitations

- **No untouched fresh evaluation cohort yet:** Historical 199/85 split (`phase2-holdout.json`) is previously observed data; do not claim calibrated confidence until `.github/workflows/fresh-cohort-capture.yml` runs on fresh disjoint seeds.
- **Native `Math.max(1, health)` staging clamp:** Scenes with `health < 1.0` (`unsupported_or_ood`, `3/10 = 30.0%` agreement) start differently from the Java simulator.
- **No `Drowned` trident/ranged or aquatic swim AI:** H10 separates `Drowned` identity and daylight-water burn behavior only.
- **High FPR (`0.518`, 28 missed native failures):** Simulator must remain advisory only and cannot replace native Minecraft release validation.

- **The fresh cohort's bars are written before its capture** (2027-01-02, proposed): [fresh-cohort-prereg.md](../simulation-fidelity/fresh-cohort-prereg.md). It splits section 3's figures by kind: deaths 0.693, spells 0.497. `fresh-cohort-capture.yml` has no capture step, and 3.5 to 5 runner-hours leave out the games that make the scenes.

## 9. Reproducible commands

```sh
python3 -m unittest discover -s tools/sim -v
cargo test --manifest-path tools/rust/Cargo.toml
cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings
cargo build --manifest-path tools/rust/Cargo.toml --release

BIN=tools/rust/target/release/kindred
"$BIN" replay --all --backend differential --out /tmp/phase5_out --jobs 4
"$BIN" diagnose --java-out /tmp/phase5_out/sim
python3 tools/sim/confidence.py --report /tmp/phase5_out/sim/report.json --out docs/simulation-fidelity/phase5-confidence-report.json
```

## 10. Exact restart instructions

1. Confirm PR [#1282](https://github.com/Mathew-O/Kindred-MC/pull/1282) merged into `main`, and fetch `origin/main`.
2. Confirm the Phase 5 PR (`feat/phase4-calibration-and-combat`) merged or rebase it onto updated `main`.
3. Create a fresh branch from updated `main` for **H12 (general combat kiting and retreat)**, keeping `.github/workflows/fresh-cohort-capture.yml` in dry-run mode unless maintainer authorizes compute.
4. Measure every hypothesis independently against `docs/simulation-fidelity/phase2-holdout.json`, report `balanced_accuracy`, `majority_class_baseline`, `native_failure_detection_rate`, `fpr`/`fnr`, and `417/417` strict Rust–Java parity, and never touch E-40 reserved gate seeds (`174715391`, `975300345`, `1558755810`).

