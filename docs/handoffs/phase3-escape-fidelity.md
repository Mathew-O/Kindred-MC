# Phase 3 Escape & Mechanical Fidelity — Handoff

Branch: `feat/phase3-escape-fidelity` (stacked on Phase 2 PR [#1281](https://github.com/Mathew-O/Kindred-MC/pull/1281) / `19f4d945`, which is based on merged Phase 1 `171c6f50`).
Last updated: 2026-12-31.
Machine-readable evidence: [`docs/simulation-fidelity/phase3-results.json`](../simulation-fidelity/phase3-results.json).

Rebase onto `main` after PR [#1281](https://github.com/Mathew-O/Kindred-MC/pull/1281) merges.

## Research alignment

- Native Minecraft GameTests remain the final release authority.
- All 417 historical scenes and original baselines (`pre_f27a21_f27a22`) are preserved.
- No scenario-specific rules, unconditional swim-up physics, privileged world knowledge, or automatic rescue mechanisms were introduced.
- Historical 199/85 split (`docs/simulation-fidelity/phase2-holdout.json`) is preserved for comparisons and should be treated as previously observed validation data going forward. A **fresh, untouched evaluation cohort** from new native captures is still needed before Phase 4 tuning.

## Phase 2.5 — Mechanical hypotheses evaluated independently

1. **H4 — Non-chestplate armor pieces (`iron_boots`, `iron_helmet`) — deferred (no impact on failures)**
   - Across all 417 scenes, only 5 carry non-chestplate armor (`iron_boots`: 4, `iron_helmet`: 1). All 5 already agree (`game=pass, survivalPass=true`). Deferred to avoid an unnecessary trace format change.
2. **H5 — Vanilla daylight undead burning (1 HP / 20 ticks instead of instant deletion) — REVERTED**
   - Fixed 5 false passes (`fp: 24→19` survival, `11→6` kind-aware, including all 4 daytime Zombie FPs: `e40a23-3115b1c-101-sol-113884`, `e40a23-3115b1c-101-sol-135766`, `e40a23-3115b1c-101-sol-96652`, `e40c4-b23acc0-303-kindred-216560`).
   - **Regressed 11 passing scenes (5 on holdout)** because `SimRun` lacks kiting/retreat against burning undead chasing for ~400 ticks. Holdout dropped `69.4% → 64.7%`. Reverted cleanly.

## Phase 3 — Drowning and escape behavior root cause

Inspection of `SimRun.java` vs `companion-server-adapter/.../PortalRunCampaign.java` established the root cause:

- **Native player:** `PortalRunCampaign.java:5382` defines `shortOfBreath = player.isSubmergedInWater() && player.getAir() < player.getMaxAir() / 2` and runs an explicit air-seeking escape task.
- **Simulated player (`SimRun.decide()`):** had **zero** oxygen/air awareness or swim-escape action. 13 of 16 drowning false fails had `moves_before_death=0` — the player sat motionless until drowning.
- **Category:** Simulation decision-loop / capability parity gap (NOT an air-drain physics bug and NOT unconditional buoyancy).

### Experiments

1. **H6 (superseded) — Depth-6 3D BFS `breathe()` in `SimRun.decide()`**
   - Cut `drowning_escape_or_air` `16 → 4`, reaching `194/284` (68.3%) survival and `60/85` (70.6%) holdout.
   - **Superseded** because horizontal BFS allowed escaping overhangs that real Kindred players drowned under, adding **5** survival false positives (`fp: 24 → 29`, kind-aware `11 → 15`).
2. **H6b (KEPT) — Vertical-only `breathe()` in `SimRun.decide()`**
   - Triggers strictly when `world.at(x, y + 1, z) == Block.WATER && air < 150` (matching native `shortOfBreath`).
   - Climbs `+1` block (`pass(10, false)`) **only** when a contiguous passable column leads straight up to open air within 6 blocks. No horizontal BFS under overhangs, no clipping through solids, no teleporting, no unconditional physics buoyancy.
   - Reaches **197/284 (69.4%)** survival, **149/221 (67.4%)** kind-aware, **60/85 (70.6%)** holdout, **`417/417` strict Rust–Java parity**.

## Full progression table (417 ground corpus scenes)

| Stage | DEV (n=199) | HOLDOUT (n=85) | Survival (n=284) | Kind-aware | Rust–Java | Kept? |
|---|---|---|---|---|---|---|
| BASE (`171c6f50`) | 125/199 (62.8%), fp=17, ff=57 | 53/85 (62.4%), fp=7, ff=25 | 178/284 (62.7%), fp=24, ff=82 | 132/225 (58.7%), fp=11, ff=82 | 417/417 | yes |
| H1 (10t i-frames) | 126/199 (63.3%), fp=17, ff=56 | 56/85 (65.9%), fp=7, ff=22 | 182/284 (64.1%), fp=24, ff=78 | 136/225 (60.4%), fp=11, ff=78 | 417/417 | yes |
| H1+H2 (+shield) | 129/199 (64.8%), fp=17, ff=53 | 58/85 (68.2%), fp=7, ff=20 | 187/284 (65.8%), fp=24, ff=73 | 141/225 (62.7%), fp=11, ff=73 | 417/417 | yes |
| H1+H2+H3 (+skel draw) | 131/199 (65.8%), fp=17, ff=51 | 59/85 (69.4%), fp=7, ff=19 | 190/284 (66.9%), fp=24, ff=70 | 144/225 (64.0%), fp=11, ff=70 | 417/417 | yes |
| +H5 (daylight burn) | 131/199 (65.8%), fp=13, ff=55 | 55/85 (64.7%), fp=6, ff=24 | 186/284 (65.5%), fp=19, ff=79 | 138/223 (61.9%), fp=6, ff=79 | 417/417 | **reverted** |
| +H6 (BFS breathe) | 134/199 (67.3%), fp=20, ff=45 | 60/85 (70.6%), fp=9, ff=16 | 194/284 (68.3%), fp=29, ff=61 | 147/223 (65.9%), fp=15, ff=61 | 417/417 | **superseded** |
| **+H6b (vert breathe)** | **137/199 (68.8%), fp=19, ff=43** | **60/85 (70.6%), fp=8, ff=17** | **197/284 (69.4%), fp=27, ff=60** | **149/221 (67.4%), fp=12, ff=60** | **417/417** | **yes** |

## Investigation of H6b's 3 regressions vs H3

- `factions-110-d5057a4-110-kindred-254029` (DEV): historical label was `drowned`, but Phase 1 native recapture swam up to `air=300` and died to a **Drowned** at `t=699`. Missing mechanic is `Drowned` mob AI, not swimming.
- `e40a20-79a9aad-202-echo-116900` (DEV): `air=300`, historical cause `no progress for 3600 ticks` (non-drowning timeout).
- `e40a20-79a9aad-31102026-echo-106260` (HOLDOUT): genuine holdout false positive under vertical-only air-seeking.

## Remaining failure distribution (`kindred diagnose`, 60 ff)

- `zombie_combat`: **18** (highest-impact remaining bottleneck)
- `other`: **14**
- `skeleton_combat`: **10**
- `drowning_escape_or_air`: **8**
- `spider_combat`: **6**
- `spell_native_stuck_sim_died`: **4**

## Recommended Phase 4 research direction

1. **Fresh untouched evaluation cohort:** Capture a new cohort of native replay scenes outside the 417 historical scenes and freeze criteria before inspecting it.
2. **Combat movement/kiting & threat parity (biggest bottleneck: `zombie_combat` 18 + `skeleton_combat` 10 + `spider_combat` 6 = 34/60 ff):** Once kiting/retreat matches native `NativeFightAction`, re-test **H5 (daylight undead burning)** to recover the 5 daytime false passes without regressing passing scenes.
3. **Drowned/aquatic mob representation:** Modeling `Drowned` explains `factions-110-d5057a4-110-kindred-254029` and separates aquatic combat from drowning.
4. **Overhang drowning (8 remaining ff):** Investigate whether the real Kindred player's `AirMemory` / `airChoice` differs from `SimRun` under ceilings before adding any horizontal escape.
