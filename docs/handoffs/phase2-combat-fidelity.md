# Phase 2 Simulation Fidelity — Handoff

Branch: `feat/phase2-combat-drowning-fidelity` (based on `cbff4965`, which is PR [#1278](https://github.com/Mathew-O/Kindred-MC/pull/1278) synced with `origin/main` `c967a8ce`).
Last updated: 2026-12-31.

Rebase onto `main` after PR [#1278](https://github.com/Mathew-O/Kindred-MC/pull/1278) merges.

## Research alignment

Kindred-MC studies whether an autonomous player can experience Minecraft the way a human would. Simulation fidelity work makes offline replay, differential debugging, and screening more faithful to vanilla Java Minecraft 1.21.1 and native Kindred player behavior (`NativeFightAction`). Native Minecraft GameTests remain the final release authority. No historical corpus baselines were rewritten, no scenarios were hardcoded, and no failing cases were removed.

## Held-out validation split

Locked before any Phase 2 edits in [`docs/simulation-fidelity/phase2-holdout.json`](../simulation-fidelity/phase2-holdout.json) (`kindred.fidelity.holdout` v1, seed `phase2-v1`):

- Deterministic SHA-256 stratified 70/30 split of the **284** survival-comparable scenes:
  - **DEV (70%):** 199 scenes
  - **HOLDOUT (30%):** 85 scenes (used only to measure generalization, never for tuning individual scenes)

## Implemented changes (strict Rust–Java parity maintained)

1. **H1 — Vanilla 10-tick damage invulnerability window (`hurtTime` i-frames)** (`5dd60585`)
   - Files: `companion-sim/src/main/java/dev/kindred/sim/SimRun.java`, `tools/rust/crates/kindred-sim/src/engine.rs`
   - Why: `SimRun.hurt()` previously had zero i-frames; 15 of 49 combat false-fail scenes took stacked same-tick or `<10`-tick hits (impossible in vanilla Minecraft 1.21.1).
   - Mechanism: Track `lastHurtTick` (`-100`) and `lastHurtAmount` (`0`) in both Java and Rust (reset on `new`, `reset`, and `Respawn`). Within 10 ticks, equal-or-smaller hits deal 0 damage (and emit no trace op); larger hits apply only `(amount - lastHurtAmount)`. Java emits pre-iframe raw `amount` so Rust applies the exact same rule to both traced hits and environmental damage.
   - Unit test added: `engine::tests::hurt_iframes_block_equal_and_apply_excess_within_10_ticks`.

2. **H2 — Align `SimRun.fight()` shielding with native `NativeFightAction` (F-25c4db)** (`22b34121`)
   - File: `companion-sim/src/main/java/dev/kindred/sim/SimRun.java`
   - Why: `NativeFightAction.java:822-826` raises an off-hand shield while the swing recovers against any non-creeper `HostileEntity` (originally fixed for replay `e40a16-922f4fd-707-kindred-43985`). `SimRun.fight()` only guarded creepers/skeletons, and `SimRun.mobs()` did not check `!shielded(mob)` for zombie/spider melee hits.
   - Mechanism: Guard any hostile mob when holding a shield during swing recovery (`pass(12, false)`) and block frontal zombie/spider melee hits while `shielded(mob)`.

3. **H3 — Vanilla 20-tick skeleton bow draw cooldown** (this commit)
   - File: `companion-sim/src/main/java/dev/kindred/sim/SimRun.java`
   - Why: `Mob` previously initialized `cooldown = 0`, causing every staged skeleton to release a full-charge arrow instantaneously at `t=5` before the player could react or raise a shield.
   - Mechanism: Initialize `this.cooldown = "skeleton".equals(kind) ? 20 : 0;` (vanilla full bow draw time).

## Verified before-and-after measurements (417 ground corpus scenes)

| Split / Metric | BASE (`cbff4965`) | H1 (i-frames) | H1+H2 (+F-25c4db shield) | **H1+H2+H3 (+skeleton draw)** |
|---|---|---|---|---|
| **DEV (70%, n=199)** | 125/199 (62.8%), fp=17, ff=57 | 126/199 (63.3%), fp=17, ff=56 | 129/199 (64.8%), fp=17, ff=53 | **131/199 (65.8%), fp=17, ff=51** |
| **HOLDOUT (30%, n=85)** | 53/85 (62.4%), fp=7, ff=25 | 56/85 (65.9%), fp=7, ff=22 | 58/85 (68.2%), fp=7, ff=20 | **59/85 (69.4%), fp=7, ff=19** |
| **ALL SURVIVAL (n=284)** | 178/284 (62.7%), fp=24, ff=82 | 182/284 (64.1%), fp=24, ff=78 | 187/284 (65.8%), fp=24, ff=73 | **190/284 (66.9%), fp=24, ff=70** |
| **KIND-AWARE (n=225)** | 132/225 (58.7%), fp=11, ff=82 | 136/225 (60.4%), fp=11, ff=78 | 141/225 (62.7%), fp=11, ff=73 | **144/225 (64.0%), fp=11, ff=70** |
| **Rust–Java strict** | 417/417 | 417/417 | 417/417 | **417/417** |

- **Regressions:** H1 caused 1 temporary regression (`diag-factions303-079bdc2-303-kindred-84180`, DEV), which H2 cleared. H2 vs H1: **0 regressions**. H3 vs H2: **0 regressions**.
- **False positives:** unchanged across all stages (`fp=24` survival, `fp=11` kind-aware).
- **Fixed scenes:**
  - H1: `e40a16-922f4fd-202-echo-86114` (HOLDOUT), `e40a16-922f4fd-505-kindred-77615` (DEV), `e40c1-eed2dc5-8675309-kindred-171479` (HOLDOUT), `e40c1-eed2dc5-8675309-sol-26517` (DEV), `factions-e40a16seeds-b7b4bec-303-sol-90379` (HOLDOUT).
  - H2: `diag-factions303-079bdc2-303-kindred-84180` (DEV), `e40a13-fe2ba3b-707-sol-48414` (HOLDOUT), `e40a14-80b7150-101-kindred-21957` (DEV), `e40a14-80b7150-202-kindred-35766` (HOLDOUT), `e40a16-922f4fd-707-kindred-43985` (DEV).
  - H3: `e40a16-922f4fd-202-kindred-136005` (HOLDOUT), `e40a17-7bc5b42-8675309-kindred-16523` (DEV), `e40a20-79a9aad-20261030-echo-74065` (DEV).

`kindred diagnose` survival false-fail buckets:

| Bucket | BASE | H1 | H1+H2 | H1+H2+H3 |
|---|---|---|---|---|
| `zombie_combat` | 24 | 21 | 17 | 18 |
| `skeleton_combat` | 13 | 13 | 14 | 10 |
| `spider_combat` | 8 | 7 | 6 | 6 |
| `drowning_escape_or_air` | 14 | 14 | 14 | 16 |
| `spell_native_stuck_sim_died` | 6 | 7 | 6 | 6 |
| `other` | 17 | 16 | 16 | 14 |
| **Total ff** | **82** | **78** | **73** | **70** |

*(Note: 2 scenes that previously died earlier to skeletons survived longer and now hit the drowning escape gap.)*

## Drowning finding (reverted swim-up stays out)

13 of the 16 remaining `drowning_escape_or_air` false fails have **`moves_before_death=0`**: the simulated player never attempts to swim/move upward out of water. Because native-pass and native-fail drowning scenes can share the same start geometry, the reverted physics swim-up remains **out**. Fixing drowning requires an AI/pathing escape policy grounded in native telemetry, not unconditional upward buoyancy.

## Remaining work / next steps

1. Merge PR [#1278](https://github.com/Mathew-O/Kindred-MC/pull/1278) (`cbff4965`) once CI passes.
2. Rebase `feat/phase2-combat-drowning-fidelity` onto updated `main` and open a PR.
3. Remaining high-leverage Phase 2/3 items:
   - Armor pieces beyond `iron_chestplate` (`iron_boots`: 4 scenes, `iron_helmet`: 1 scene — small but generalizable vanilla armor points).
   - Non-instant daylight undead burning (`SimRun.mobs()` line 2345 currently deletes zombies/skeletons instantly in daylight rather than burning over ~15s).
   - Phase 3 movement/pathing escape for drowning (`moves_before_death=0` AI decision gap) and `spell_native_stuck_sim_died` (6).
