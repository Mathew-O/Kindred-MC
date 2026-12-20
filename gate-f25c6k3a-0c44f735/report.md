# Failure corpus on 0c44f735 (main 47f53374, the merge-base with origin/main): 312 of 472 scenes pass (66.1%) over 3 runs

Passing 312, failing 79, intermittent 81 (an intermittent scene passed some runs and failed others; it is not counted as a pass).

| Class | Pass | Intermittent | Fail | Scenes |
| --- | --- | --- | --- | --- |
| death: zombie | 74 | 30 | 23 | 127 |
| death: skeleton | 52 | 17 | 8 | 77 |
| death: drowned | 27 | 1 | 9 | 37 |
| stuck: hemmed in | 19 | 6 | 7 | 32 |
| stuck: busy-work loop | 24 | 1 | 3 | 28 |
| death: spider | 15 | 5 | 3 | 23 |
| stuck: mining for a find | 13 | 3 | 2 | 18 |
| death: lava | 8 | 3 | 7 | 18 |
| stuck: hole or pit | 11 | 2 | 2 | 15 |
| stuck: no walkable route | 10 | 1 | 2 | 13 |
| death: creeper | 7 | 4 | 2 | 13 |
| stuck: water loop | 3 | 1 | 6 | 10 |
| death: fell | 8 | 2 | 0 | 10 |
| death: suffocation | 10 | 0 | 0 | 10 |
| death: husk | 4 | 1 | 1 | 6 |
| death: other | 3 | 0 | 1 | 4 |
| death: slime | 3 | 0 | 0 | 3 |
| death: cave spider | 2 | 1 | 0 | 3 |
| death: phantom | 2 | 1 | 0 | 3 |
| death: enderman | 3 | 0 | 0 | 3 |
| death: witch | 1 | 1 | 1 | 3 |
| stuck: refused target repeated | 1 | 1 | 0 | 2 |
| stuck: waiting for daylight or a teammate | 1 | 0 | 1 | 2 |
| death: polar bear | 2 | 0 | 0 | 2 |
| waking: its death in the box | 2 | 0 | 0 | 2 |
| death: warden | 0 | 0 | 1 | 1 |
| death: zombie villager | 1 | 0 | 0 | 1 |
| death: fire | 1 | 0 | 0 | 1 |
| blocked: reconciliation, a falling block | 1 | 0 | 0 | 1 |
| stuck: ledge, aquifer side | 1 | 0 | 0 | 1 |
| death: badly hurt, the hungry climb dug on with a zombie in reach | 1 | 0 | 0 | 1 |
| death: stray | 1 | 0 | 0 | 1 |
| waking: its death outside the box | 1 | 0 | 0 | 1 |

| Kind | Pass | Intermittent | Fail | Scenes |
| --- | --- | --- | --- | --- |
| death | 224 | 66 | 56 | 346 |
| fixture | 3 | 0 | 0 | 3 |
| respawn | 3 | 0 | 0 | 3 |
| stuck | 82 | 15 | 23 | 120 |

| Mode | Pass | Intermittent | Fail | Scenes | Pass rate |
| --- | --- | --- | --- | --- | --- |
| factions | 50 | 15 | 8 | 73 | 68.5% |
| survival | 262 | 66 | 71 | 399 | 65.7% |

Waking scenes, its armour back on at the budget's end (reported, not the pass), by run: 2 of 3, 2 of 3, 1 of 3

Replay players still acting after their own batch, by run: 1, 1, 1 (should be 0)

Staged scenes (contract fixtures run as scenes):
- f-25c4bp1-gravel-707: pass (NativeBreakOutcomeGameTests.aBlockThatFallsFromItsCellBeforeItsBreakWhileSomethingIsPickedUpLeavesNoBreakToReconcile)
- f-25c4cp-ledge-505: pass (NativeCavernLedgeGameTests.onACavernsLedgeWithAnAquiferBehindItItGetsOffTheLedge)
- f-25c4dd-cornered-starving: pass (NativePortalCampaignGameTests.badlyHurtAndStarvingWithAZombieOnItItStopsItsClimbAndFights)

Baseline: 3354cb33 over 3 runs.

Flagged: passing on the baseline, now failing in 2 or more of 3 run(s): 6 — e40a14-80b7150-707-echo-51759, e40a17-7bc5b42-8675309-sol-7023, e40a20-79a9aad-8675309-kindred-94280, e40c1-eed2dc5-101-sol-13531, f29e-on-505-echo-43893, f29e-on-891567637-kindred-93075
Known intermittent among the flagged (expected; the rule is unchanged): 6 — e40a14-80b7150-707-echo-51759 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a17-7bc5b42-8675309-sol-7023 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a20-79a9aad-8675309-kindred-94280 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40c1-eed2dc5-101-sol-13531 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); f29e-on-505-echo-43893 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); f29e-on-891567637-kindred-93075 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs))
Confirmed (blocks): 1 — e40c1-eed2dc5-101-sol-13531 (branch failed 2 of 3, main passed 2 of 3)
Cleared: 5 — e40a14-80b7150-707-echo-51759 (branch failed 3 of 3, main passed 1 of 3); e40a17-7bc5b42-8675309-sol-7023 (branch failed 0 of 3, main passed 2 of 3); e40a20-79a9aad-8675309-kindred-94280 (branch failed 1 of 3, main passed 2 of 3); f29e-on-505-echo-43893 (branch failed 0 of 3, main passed 3 of 3); f29e-on-891567637-kindred-93075 (branch failed 1 of 3, main passed 1 of 3)
Gate: fails
Newly passing against the baseline: 29 — diag-factions303-079bdc2-303-echo-10360, diag-factions303-079bdc2-303-echo-27140, diag-holepit-079bdc2-202-echo-80627, diag-holepit-079bdc2-8675309-echo-34560, e40a13-fe2ba3b-101-echo-5287, e40a13-fe2ba3b-101-kindred-21933, e40a15-dbf4e5c-505-kindred-5689, e40a16-922f4fd-101-echo-18586, e40a17-7bc5b42-707-sol-48263, e40a20-79a9aad-101-sol-26800, e40a20-79a9aad-202-echo-110820, e40a20-79a9aad-202-kindred-57987, e40a20-79a9aad-20261030-kindred-131420, e40a20-79a9aad-31102026-echo-82240, e40a20-79a9aad-505-echo-52752, e40a20-79a9aad-505-kindred-8833, e40a20-79a9aad-8675309-kindred-109060, e40a20-79a9aad-8675309-kindred-119960, e40a20-79a9aad-8675309-kindred-127220, e40a20-79a9aad-8675309-kindred-90640, e40a22-d2389c9-707-kindred-68291, e40a23-3115b1c-101-sol-87674, f29e-on-101-sol-88809, f29e-on-4h-707-kindred-222518, f29e-on-4h-8675309-kindred-20101, f29e-on-4h-8675309-kindred-31280, factions-110-d5057a4-110-echo-154325, factions-e40a16seeds-b7b4bec-31102026-kindred-17463, factions-e40a16seeds-b7b4bec-707-sol-44222

Corpus world before each run (emptied every time):
- results-1: corpus world held 0 MB; emptied
- results-2: corpus world held 456 MB; emptied
- results-3: corpus world held 453 MB; emptied
- confirm-branch-1.1: corpus world held 454 MB; emptied
- confirm-branch-1.2: corpus world held 11 MB; emptied
- confirm-branch-1.3: corpus world held 12 MB; emptied
- confirm-branch-1.4: corpus world held 13 MB; emptied
- confirm-branch-1.5: corpus world held 11 MB; emptied
- confirm-branch-1.6: corpus world held 12 MB; emptied
- confirm-branch-2.1: corpus world held 12 MB; emptied
- confirm-branch-2.2: corpus world held 11 MB; emptied
- confirm-branch-2.3: corpus world held 12 MB; emptied
- confirm-branch-2.4: corpus world held 13 MB; emptied
- confirm-branch-2.5: corpus world held 9 MB; emptied
- confirm-branch-2.6: corpus world held 12 MB; emptied
- confirm-branch-3.1: corpus world held 12 MB; emptied
- confirm-branch-3.2: corpus world held 10 MB; emptied
- confirm-branch-3.3: corpus world held 12 MB; emptied
- confirm-branch-3.4: corpus world held 13 MB; emptied
- confirm-branch-3.5: corpus world held 12 MB; emptied
- confirm-branch-3.6: corpus world held 12 MB; emptied
- confirm-main-1.1: corpus world held 0 MB; emptied
- confirm-main-1.2: corpus world held 11 MB; emptied
- confirm-main-1.3: corpus world held 12 MB; emptied
- confirm-main-1.4: corpus world held 12 MB; emptied
- confirm-main-1.5: corpus world held 12 MB; emptied
- confirm-main-1.6: corpus world held 12 MB; emptied
- confirm-main-2.1: corpus world held 11 MB; emptied
- confirm-main-2.2: corpus world held 12 MB; emptied
- confirm-main-2.3: corpus world held 12 MB; emptied
- confirm-main-2.4: corpus world held 13 MB; emptied
- confirm-main-2.5: corpus world held 10 MB; emptied
- confirm-main-2.6: corpus world held 12 MB; emptied
- confirm-main-3.1: corpus world held 11 MB; emptied
- confirm-main-3.2: corpus world held 13 MB; emptied
- confirm-main-3.3: corpus world held 11 MB; emptied
- confirm-main-3.4: corpus world held 12 MB; emptied
- confirm-main-3.5: corpus world held 12 MB; emptied
- confirm-main-3.6: corpus world held 12 MB; emptied
