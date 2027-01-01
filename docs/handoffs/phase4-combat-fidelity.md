# Phase 4 Combat Movement, Calibration & Learning Prep — Handoff

Branch: `feat/phase4-calibration-and-combat` (stacked on Phase 3 PR [#1282](https://github.com/Mathew-O/Kindred-MC/pull/1282) / `2a29da61`).
Last updated: 2026-12-31.
Machine-readable evidence: [`docs/simulation-fidelity/phase4-results.json`](../simulation-fidelity/phase4-results.json), [`docs/simulation-fidelity/phase4-confidence-report.json`](../simulation-fidelity/phase4-confidence-report.json), [`docs/simulation-fidelity/phase4-fresh-cohort-spec.json`](../simulation-fidelity/phase4-fresh-cohort-spec.json).

## 1. PR #1282 failure triage & H6b regression review

- **Shard 2 (`nativeunreachedfoegametests.oncethecreepercancomeitisfought`) and Shard 5 (`nativeshutopeninggametests.withfewblocksitswimsasever`) on run `53047082991`:** unrelated pre-existing flakes. PR #1282 modifies only `companion-sim/.../SimRun.java` and docs; neither `companion-server-adapter` nor `companion-core` depends on `companion-sim`. Both tests passed on `12241ce18` and `171c6f50`. Reran failed jobs (`gh run rerun 53047082991 --failed`).
- **All 3 H6b regressions vs H3 verified mechanically valid (H6b retained):**
  1. `factions-110-d5057a4-110-kindred-254029` (DEV): historical `drowned`, but Phase 1 native recapture swam up to `air=300` and died to a `Drowned` at `t=699`. Missing mechanic is `Drowned` mob AI.
  2. `e40a20-79a9aad-202-echo-116900` (DEV): `air=300`, `no progress for 3600 ticks` (matched H3 only by accidental drowning).
  3. `e40a20-79a9aad-31102026-echo-106260` (VAL): `air=300`, `no progress for 3600 ticks` (matched H3 only by drowning twice).

## 2. Phase 4A — Fresh untouched evaluation cohort

All 498 corpus JSONs (417 ground captures) are already in the repository and previously inspected. Capturing `>=100` fresh native-comparable scenes requires multi-seed live Fabric server runs outside this VM's compute/time budget. Frozen rules, E-40 reserved-seed exclusions (`174715391`, `975300345`, `1558755810`), existing eval-seed exclusions, and metrics are committed in [`phase4-fresh-cohort-spec.json`](../simulation-fidelity/phase4-fresh-cohort-spec.json).

## 3. Phase 4B — Combat & drowning hypotheses

- **H7 (KEPT, `dafa76d2`) — Ready weapon on first swing in `SimRun.fight()`:**
  - `if (swing > 0) { pass(12, false); ... }` — vanilla weapons start at full attack charge; cooldown applies after swinging.
  - **Survival:** `197/284 (69.4%)` → **`199/284 (70.1%)`** (`fp=27→28`, `ff=60→57`)
  - **VAL (30%):** `60/85 (70.6%)` → **`61/85 (71.8%)`** (`fp=8→8`, `ff=17→16`)
  - **Kind-aware:** `149/221 (67.4%)` → **`151/221 (68.3%)`** (`fp=12→13`, `ff=60→57`)
  - **Rust–Java strict:** **`417/417`**
  - Fixed: `diag-holepit-079bdc2-8675309-sol-16249`, `e40a17-7bc5b42-101-echo-5741`, `e40a20-79a9aad-202-kindred-57987`. Regressed: `e40c4-b23acc0-303-kindred-218103` (DEV, fail).
- **H9 (REVERTED) — Daylight undead burning (1 HP/20 ticks) on top of H7:**
  - Fixed 5 false passes (`fp: 28→23` survival, `13→8` kind-aware), **but** regressed 9 passing scenes (5 VAL), dropping VAL `71.8% → 67.1%`. Still blocked by missing combat kiting/retreat against burning undead.
- **H10 (`Drowned` mob AI) finding:** 7 historical scenes have `Drowned` as the lethal cause (4 impaled/trident, 3 slain/melee), plus `factions-110-d5057a4-110-kindred-254029` on recapture. Modeling aquatic `Drowned` (separate from drowning) is high-value Phase 5 work.
- **H11 (Water escape) finding:** Under H6b, only **1** of the 8 remaining drowning false fails still has `moves=0` (`factions-110-d5057a4-110-echo-64326`); the other 7 moved 7–140 times.

## 4. Phase 4C & 4D — Confidence & learning prep

See [`docs/simulation-fidelity/confidence.md`](../simulation-fidelity/confidence.md) and [`docs/simulation-fidelity/phase4-confidence-report.json`](../simulation-fidelity/phase4-confidence-report.json).
- `unsupported_or_ood` (`health < 1.0` staging clamp): **`3/10 (30.0%)`**. Excluding it lifts agreement to `196/274 (71.5%)` at `96.5%` coverage.
- `high_confidence` (night, `hp > 4.0`, `air >= 150`, non-spell): **`27/42 (64.3%)`** with only **`fp=1`** (0 fp on VAL), `fn=14` (overly conservative at night).
- No autonomous learning or persistent simulated memories were implemented.

## 5. Remaining failure distribution (`kindred diagnose`, 57 ff)

`zombie_combat`: **17**, `other`: **12**, `skeleton_combat`: **10**, `drowning_escape_or_air`: **8**, `spider_combat`: **6**, `spell_native_stuck_sim_died`: **4**.

## 6. Recommended Phase 5 direction

1. Merge PR #1282 once its rerun completes, rebase `feat/phase4-calibration-and-combat` onto updated `main`, and open the Phase 4 PR.
2. Execute `phase4-fresh-cohort-spec.json` via multi-seed Fabric captures to unlock an untouched final test cohort and real calibration claims.
3. Add **combat kiting/retreat** (`zombie_combat` 17 + `skeleton_combat` 10 + `spider_combat` 6 = 33/57 ff), then re-test **H9 (daylight undead burning)** to recover the 5 daytime false passes (`fp <= 24`).
4. Add **`Drowned`** aquatic mob support (separating aquatic combat from environmental drowning).
