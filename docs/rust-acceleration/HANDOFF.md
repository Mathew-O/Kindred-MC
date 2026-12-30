# Rust Acceleration — Handoff

Branch: `feat/rust-acceleration` (draft PR [#1272](https://github.com/Mathew-O/Kindred-MC/pull/1272), base `origin/main` `89f1fa47`).
Last updated: 2026-12-30 by Antigravity.

## Current state & completed slices

- **Phase 0 (`ca85d6fe`):** Fixed nested `baseline.json["scenes"]` parsing and strict schema validation in `tools/sim/corpus_scenes.py`; fixed zero-denominator reporting (`unavailable`) and added `report.json` in `SimCorpus.java`.
- **Phases 1–4 initial slice (`402ae45e`):** Standalone stable Rust workspace `tools/rust/` (`kindred-sim`, `kindred-replay`, `kindred-cli`), SHA-256 scene + `javac` caches, zero-regex SNBT scanner, `VoxelGrid` + 3D DDA sight sweep, `compare`, `benchmark`, advisory `select`.
- **Slice 1 — Exact `kind` & `ReplayVerdict` (`40e976ca`):**
  - Removed the guessed `"stuck"` classifier. Preserved exact corpus JSON `kind` (`death`, `spell`, `respawn`; zero `"stuck"` scenes exist in the corpus JSON), `pass_rule`, and `baseline_rule_version` (`9dfe82cf` → `pre_f27a21_f27a22`) in both `corpus_scenes.py` and `kindred-replay` (`schemaVersion: 2`).
  - Added pure `ReplayVerdict.java` mirroring `ReplayGameTests.Out` (`ROUND=8.0`, `withoutStep` subtraction, `budget / 2` half-budget, `played <= budget` F-27a22 cutoff, explicit `UNAVAILABLE` when `goalProgressTick` is unobservable). Wired read-only 1-tick observer into `SimRun.java` and dual reporting (`survival-only` vs `verdictMetrics` + `byKind`) into `SimCorpus.java`.
  - Added `ReplayVerdictCheck.java` (**35/35 checks passed**).
  - Updated `kindred-replay::compare_reports` to emit optional `verdict*` deltas alongside legacy survival-only deltas.
- **Slice 2 — Real block & hazard coverage (`c88e9f9b`):**
  - Added `MAGMA`, `BAMBOO`, `CHAIN`, `DRIPSTONE`, `NETHERRACK`, `FENCE`, `BASALT` to `SimWorld.Block` (**27/32** palette bits used), `SimWorld.java`, `SimWorldTerrainTest.java`, `corpus_scenes.py`, `kindred-sim`, and `kindred-replay` (`SCENE_FORMAT_VERSION = 3`).
  - Distinguished `solidShape()` (has any collision box) from `cube()` (full 1×1×1 standable/opaque cube): `MAGMA` sets `harms=true, scorches=true` and deals 1 hp / 20 ticks floor damage in `SimRun.surroundings()`; `DRIPSTONE` sets `harms=true, cube=false, opaque=false`; `BAMBOO`, `CHAIN`, and `FENCE` set `cube=false, bears=false, opaque=false` (never coerced to safe standable blocks or 1-block climbable steps).
  - Unlocked **+76 real corpus scenes** (`254 → 330`, +29.9%; unsupported-block skips `163 → 87`; all **3/3** `respawn` scenes now load).
- **Slice 3 — JFR-guided JVM optimization (`8258d11b`):**
  - Cached `Side.ARRAY` (eliminated `94 → 0` JFR samples from `Enum.values()` cloning).
  - Added zero-boxing open-addressed `LongObjMap.java` (Fibonacci multiply-shift + backward-shift deletion) for `Sight.known` and `Sight.refused` (eliminated `HashMap$TreeNode.find` `39 → 0` and `TreeNode.root` `27 → 0`). Verified with a **50,000-op differential test vs `HashMap` (100% match)**.
  - Made `Sight.cell()`, `Sight.reached()`, `Sight.exposed()`, and `Sight.faceSeen()` allocation-free on hot paths and moved `known`/`resting` checks before `exposed()` in `Sight.scan()`.
  - Reverted an experimental SplitMix64 change in `CellMemo.mix` after measuring it regressed wall time (`8,236 ms` vs `8,019 ms` — Fibonacci already achieves `max_bucket=4` at 1024 slots).

## Working commands

```sh
python3 -m unittest discover -s tools/sim -v
cargo test --manifest-path tools/rust/Cargo.toml
cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings
cargo build --manifest-path tools/rust/Cargo.toml --release

tools/rust/target/release/kindred inspect diag-holepit-079bdc2-8675309-kindred-85640
tools/rust/target/release/kindred replay --scene diag-holepit-079bdc2-8675309-kindred-85640
tools/rust/target/release/kindred replay --all --out /tmp/kindred_out
tools/rust/target/release/kindred compare /tmp/base/sim/report.json /tmp/cand/sim/report.json
tools/rust/target/release/kindred benchmark --scene diag-holepit-079bdc2-8675309-kindred-85640 --iters 200
tools/rust/target/release/kindred select --base origin/main
```

## Current test status

- `python3 -m unittest discover -s tools/sim -v`: **3/3 passed**.
- `cargo test --manifest-path tools/rust/Cargo.toml`: **11/11 passed** (8 `kindred-replay` incl. 498-entry Python parity at **330 loaded / 168 skipped**, 3 `kindred-sim`).
- `cargo clippy --manifest-path tools/rust/Cargo.toml --all-targets -- -D warnings`: **clean**.
- Pure Java checks (direct `jdk.compiler` + `java`, zero external deps): `ReplayVerdictCheck` (**35/35 passed**), `BlockCheck` (**27/32 palette bits verified**), `LongObjMapCheck` (**50,000 differential ops vs `HashMap`, 100% match**).
- Note: `Sight.best()` tie-breaking changed for 2 `spell` scenes (`diag-factions303-079bdc2-303-kindred-70340`, `diag-holepit-079bdc2-202-kindred-74540`) from `OUT` → `UNAVAILABLE` because `HashMap` bucket order is unspecified; all 169 `death`, 2 `respawn`, and 10 verdict false passes were unchanged.

## Measured corpus accuracy & coverage (baseline `9dfe82cf`, era `pre_f27a21_f27a22`)

| Slice | Loaded / Skipped | Survival-only (legacy) | Kind-aware `ReplayVerdict` | By kind (`comparable / unavail / agree / fp / ff`) |
| --- | --- | --- | --- | --- |
| Slice 1 (254) | 254 / 244 (163 unsup, 78 no-ground, 3 fix) | 115/194 (59.3%; fp=17, ff=62) | 86/156 (55.1%; fp=8, ff=62, **unavail=38**) | `spell`: 17/38/10/2/5 · `death`: 138/0/75/6/57 · `respawn`: 1/0/1/0/0 |
| Slice 2 (330) | **330 / 168** (87 unsup, 78 no-ground, 3 fix) | 141/242 (58.3%; fp=22, ff=79) | 104/193 (53.9%; fp=10, ff=79, **unavail=49**) | `spell`: 22/49/12/3/7 · `death`: 169/0/90/7/72 · `respawn`: 2/0/2/0/0 |

- **9 of the 11 historical `spell` false passes** are now honestly `UNAVAILABLE` (missing `goalProgressTick`); only 2 (`e40a20-79a9aad-20261030-kindred-{77460,81060}`) actually stayed > 8 blocks out for ≥ half the budget.
- **Exact first death cause across all 62 Slice-1 false failures:** Zombie **18 (29%)**, drowning **13 (21%)**, Skeleton **13 (21%)**, Spider **8 (13%)**, fall **3 (5%)**, Creeper **3 (5%)**, lava **2 (3%)**, starvation **2 (3%)**. (**42/62 = 67.7% mob combat**.)
- **Witch gap:** 4 corpus scenes contain `minecraft:witch` (unmapped); 2 of the 6 Slice-1 `death` false passes (`e40a14-80b7150-101-sol-84338` and `e40a23-3115b1c-101-sol-133523`) contain a witch.
- **Next top unsupported blocks (87 remaining):** `cobweb` (17), `melon` (11), `blackstone` (10), `nether_quartz_ore` (8), `big_dripleaf_stem` (4), `ice` (4), `big_dripleaf` (3), `chest` (3).
- **Top dropped inventory items (949 stacks in 330 scenes; 742 in 254):** `clay_ball`, `raw_copper`, `lapis_lazuli`, `bamboo`, `sandstone`, `netherrack`, `basalt`, `arrow`, `moss_block`, `rotten_flesh`, `white_wool`, `rabbit_hide`, `bone`, `leather`.

## Measured benchmarks

Hardware: 4 vCPU Intel Xeon Platinum 8581C @ 2.10 GHz, 15 GiB RAM, Rust `1.100.0` release, OpenJDK 21.

| Workload | Before | After | Notes |
| --- | ---: | ---: | --- |
| Corpus import (330 loaded) | Python ~7–9 s (254) | Rust cold `673 ms` med (n=3: 658–674), warm cache `205 ms` med (n=3: 151–239) | ~3.3× faster with SHA-256 scene cache |
| 330-scene `SimMain corpus` (quiet, n=3) | `7,944.5 ms` med (`[8191.0, 7944.5, 7848.3]`) | **`7,651.9 ms` med** (`[7114.3, 7651.9, 8241.9]`, **−3.7%**) | 1,182 → **1,039** JFR samples (**−12.1%**); `Side.values` `94 → 0`; `TreeNode` `66 → 0` |
| Sight sweep `r=12` (`diag-holepit`, `33×17×33`) | JVM `36.0 µs` (n=500) | Rust `31–33 µs` idle / `41 µs` loaded (n=50) | **18 KB `DirectByteBuffer` copy = `39.2 µs` ALONE** |

**Key architectural conclusion (Phase 6):** Copying even an 18 KB `33×17×33` voxel window across JNI/FFM (`39.2 µs`) costs **more than the entire sight sweep (`36.0 µs` JVM / `31–33 µs` Rust)**. Do **not** add per-tick JNI calls for sight sweeps. Native Rust simulation only pays off when the voxel world stays resident in Rust.

**Hash collision proof (`Cell.asLong` in `16,384` local coords, 4,096 buckets):** `HashMap<Long, ...>` produces `max_bucket=32` (`512` treeified buckets ≥ 8); Fibonacci multiply-shift produces `max_bucket=10` (`47` buckets ≥ 8). `CellMemo` at 1,024 slots already achieves `max_bucket=4`.

## CI audit (`.github/workflows/build.yml`, run `52836222439`)

- Total runner-minutes: **234.1 min** (wall max **37.1 min** on `gametests (4)`).
- Shard balance: `gametests (1..6)` = `32.0–37.1 min` (tight 5.1 min spread); `junit` = `21.5 min` (uses `clean build`, never reusing a cached build); `support` = `2.0 min`; `dashboard` = `1.1 min`.
- Setup + `setup-gradle` cache overhead is only **`0.2 min`** per shard; **`35.4 / 35.7 min` (99.2%)** is inside `Run native GameTests`.
- `support` job does not yet run `tools/sim` (`test_corpus_scenes.py`) or `tools/rust` (`cargo test`). No required gates were changed.

## Exact next engineering task (for Claude Code)

1. **Close the 67.7% mob-combat & 21% drowning false-fail gap** (`SimRun.java`): compare matched native logs for the 18 Zombie / 13 Skeleton / 8 Spider / 13 drowning false fails (retreat timing, shield/armor use, water escape, `witch` ranged hazard) to calibrate `SimRun` without distorting AI policy.
2. **Expose or approximate `goalProgressTick`** (optional read-only milestone counter in `SimRun`) only where genuinely observable; keep unobservable `spell` cases `UNAVAILABLE`.
3. **Expand remaining top block skips** (`cobweb` 17 — slow/hazard, `melon` 11, `blackstone` 10, `nether_quartz_ore` 8, `ice` 4 — slippery/translucent) using the same `solidShape()` vs `cube()` pattern (`27/32` bits used; **5 palette bits left** before widening `palette` from `int[]` to `long[]`).
4. **Add deterministic tie-breaking** (`Long.compare(ks[i], bestKey)`) in `Sight.best()` if strict cross-map determinism is desired.
5. **Opt-in CI checks & Phase 7:** wire `tools/sim` + `tools/rust` into an optional `support` step (cache Cargo only on `tools/rust/**` changes), investigate removing `clean` from `junit` `clean build` once measured, and evaluate whether a resident-world Rust sim loop pays off for multi-seed screening.

## Relevant files & limitations

- Java: `companion-sim/src/main/java/dev/kindred/sim/{ReplayVerdict,SimCorpus,SimRun,SimWorld}.java`, `companion-sim/src/test/java/dev/kindred/sim/{ReplayVerdictCheck,SimWorldTerrainTest}.java`, `companion-core/src/main/java/dev/kindred/core/route/{LongObjMap,Side,Sight,Navigator,Digger}.java`.
- Python/Rust: `tools/sim/{corpus_scenes,test_corpus_scenes}.py`, `tools/rust/crates/{kindred-sim,kindred-replay,kindred-cli}/`.
- Limitations: Maven Central returned `HTTP 429` in this VM (direct `jdk.compiler` works cleanly); shallow clone lacks commit `9dfe82cf`; `SimWorld.palette` is a 32-bit `int` (27/32 used — widen to `long[]` before adding >5 more blocks).
