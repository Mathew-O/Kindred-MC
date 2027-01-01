# Simulation Confidence, Reliability & Future Learning Compatibility

Status: **Offline advisory baseline** (Phase 4C/4D). Native Minecraft GameTests remain the sole release authority.
Tool: [`tools/sim/confidence.py`](../../tools/sim/confidence.py)
Report: [`docs/simulation-fidelity/phase4-confidence-report.json`](phase4-confidence-report.json)

## 1. Prediction-time features (zero outcome leakage)

Tiers are assigned strictly from pre-run scene inputs — never native outcomes, future observations, scene IDs, or historical failure labels:

- `low_hp_staging_clamp`: `health < 1.0` (native corpus replay clamps start health with `Math.max(1, scene health)`)
- `low_air_submerged`: `air < 150` (submerged short-of-breath regime)
- `daylight_window`: `timeOfDay % 24000 < 12000 || > 23000` (exposed to the reverted H5/H9 daylight undead burning gap)
- `spell_kind`: `kind == "spell"` (3600-tick no-progress timeout depends heavily on planner/pathing parity)
- `very_low_hp`: `1.0 <= health <= 4.0` (single-hit lethal margin)

Advisory tiers:
- **`unsupported_or_ood`**: `low_hp_staging_clamp`
- **`uncertain`**: any of `low_air_submerged`, `daylight_window`, `spell_kind`, `very_low_hp`
- **`high_confidence`**: none of the above triggers

## 2. Measured reliability (H1+H2+H3+H6b+H7, 284 comparable scenes)

- **Overall:** `199/284 (70.1%)`, `balanced_accuracy = 0.617`, `fp = 28`, `fn = 57`
- **DEV (n=199):** `138/199 (69.3%)`, `balanced_accuracy = 0.610`, `fp = 20`, `fn = 41`
- **VAL (n=85, previously observed):** `61/85 (71.8%)`, `balanced_accuracy = 0.634`, `fp = 8`, `fn = 16`

| Tier | All (n=284) | Wilson 95% CI | DEV (n=199) | VAL (n=85) | fp / fn (All) |
|---|---|---|---|---|---|
| `high_confidence` | 27/42 (64.3%) | [0.492, 0.770] | 20/32 (62.5%) | 7/10 (70.0%) | **1 / 14** |
| `uncertain` | 169/232 (72.8%) | [0.668, 0.782] | 117/162 (72.2%) | 52/70 (74.3%) | 24 / 39 |
| `unsupported_or_ood` | **3/10 (30.0%)** | [0.108, 0.603] | 1/5 (20.0%) | 2/5 (40.0%) | 3 / 4 |

Key findings:
1. **`unsupported_or_ood` (`health < 1.0`) reliably isolates the worst error regime (`30.0%` agreement vs `71.5%` on the remaining 274 scenes at 96.5% coverage).**
2. **`high_confidence` passes are extremely clean (`fp = 1` out of 42 scenes; `0` fp on VAL)**, *but* `fn = 14` because nighttime scenes contain more active hostile mobs and the simulator is overly conservative at night.
3. **Do NOT claim calibrated confidence yet:** Wilson 95% intervals remain wide on small tiers, and no untouched fresh evaluation cohort exists yet (`docs/simulation-fidelity/phase4-fresh-cohort-spec.json`).

## 3. Phase 4D — Future experiential learning compatibility (architecture only)

No autonomous learning or persistent simulated memory is implemented in Phase 4. When future research (e.g., E-73 / experiential learning pillar) evaluates simulated experience:

- **Candidate strategy evaluation:** Use the simulator + Rust screening (`kindred screen`) solely to rank candidate strategies before spending native Fabric server time.
- **Counterfactual replay:** Replay the same scene under alternative task preferences/policies while tagging outputs with `provenance = "simulated"` and `simulator_commit = <sha>`.
- **Experience provenance:** Never write simulated outcomes into a player's native SQLite/memory store without an explicit `source` discriminator (`native_observed` vs `simulated_advisory`) and confidence tier.
- **Confidence-weighted evidence:** Down-weight or abstain on `unsupported_or_ood` (`hp < 1.0`, unmodeled aquatic mobs like `Drowned`) and require asymmetric caution for nighttime false negatives vs daytime false positives.
- **Native outcome confirmation:** A simulated prediction may *propose* a hypothesis or priority order; only a native Minecraft observation can promote a lesson into persistent player memory.
- **Protection against incorrect simulated experiences:** Keep simulated traces ephemeral/separate from native memories; expire or invalidate cached simulated priors whenever `SimRun` mechanics change; require matched-seed native confirmation to prevent feedback loops.
- **Overhead:** Full 417-scene differential replay runs in ~20s Java + ~0.77s Rust (`~32s` total including `javac` when uncached); `confidence.py` runs in `<0.1s` offline with zero runtime server cost.
