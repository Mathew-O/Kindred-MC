# Failure corpus on 1c775829 (main c9559a07, the merge-base with origin/main): 311 of 472 scenes pass (65.9%) over 3 runs

Passing 311, failing 74, intermittent 87 (an intermittent scene passed some runs and failed others; it is not counted as a pass).

| Class | Pass | Intermittent | Fail | Scenes |
| --- | --- | --- | --- | --- |
| death: zombie | 69 | 34 | 24 | 127 |
| death: skeleton | 57 | 15 | 5 | 77 |
| death: drowned | 28 | 0 | 9 | 37 |
| stuck: hemmed in | 21 | 4 | 7 | 32 |
| stuck: busy-work loop | 24 | 1 | 3 | 28 |
| death: spider | 16 | 5 | 2 | 23 |
| stuck: mining for a find | 10 | 7 | 1 | 18 |
| death: lava | 8 | 2 | 8 | 18 |
| stuck: hole or pit | 10 | 2 | 3 | 15 |
| stuck: no walkable route | 8 | 3 | 2 | 13 |
| death: creeper | 9 | 3 | 1 | 13 |
| stuck: water loop | 2 | 2 | 6 | 10 |
| death: fell | 8 | 2 | 0 | 10 |
| death: suffocation | 9 | 1 | 0 | 10 |
| death: husk | 4 | 1 | 1 | 6 |
| death: other | 3 | 1 | 0 | 4 |
| death: slime | 3 | 0 | 0 | 3 |
| death: cave spider | 2 | 1 | 0 | 3 |
| death: phantom | 2 | 1 | 0 | 3 |
| death: enderman | 3 | 0 | 0 | 3 |
| death: witch | 2 | 0 | 1 | 3 |
| stuck: refused target repeated | 1 | 1 | 0 | 2 |
| stuck: waiting for daylight or a teammate | 1 | 1 | 0 | 2 |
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
| death | 228 | 66 | 52 | 346 |
| fixture | 3 | 0 | 0 | 3 |
| respawn | 3 | 0 | 0 | 3 |
| stuck | 77 | 21 | 22 | 120 |

| Mode | Pass | Intermittent | Fail | Scenes | Pass rate |
| --- | --- | --- | --- | --- | --- |
| factions | 50 | 17 | 6 | 73 | 68.5% |
| survival | 261 | 70 | 68 | 399 | 65.4% |

Waking scenes, its armour back on at the budget's end (reported, not the pass), by run: 1 of 3, 1 of 3, 1 of 3

Replay players still acting after their own batch, by run: 0, 0, 0 (should be 0)

Staged scenes (contract fixtures run as scenes):
- f-25c4bp1-gravel-707: pass (NativeBreakOutcomeGameTests.aBlockThatFallsFromItsCellBeforeItsBreakWhileSomethingIsPickedUpLeavesNoBreakToReconcile)
- f-25c4cp-ledge-505: pass (NativeCavernLedgeGameTests.onACavernsLedgeWithAnAquiferBehindItItGetsOffTheLedge)
- f-25c4dd-cornered-starving: pass (NativePortalCampaignGameTests.badlyHurtAndStarvingWithAZombieOnItItStopsItsClimbAndFights)

Baseline: 3354cb33 over 3 runs.

Flagged: passing on the baseline, now failing in 2 or more of 3 run(s): 13 — diag-holepit-079bdc2-8675309-echo-51440, diag-holepit-079bdc2-8675309-kindred-111140, e40a16-922f4fd-505-kindred-77615, e40a17-7bc5b42-505-sol-120198, e40a17-7bc5b42-8675309-sol-7023, e40a20-79a9aad-8675309-kindred-112700, e40a20-79a9aad-8675309-kindred-94280, e40c1-eed2dc5-101-echo-59004, e40c1-eed2dc5-101-sol-13531, e40c1-eed2dc5-8675309-sol-114191, e40c4-b23acc0-303-kindred-200600, factions-e40a16seeds-b7b4bec-303-sol-76362, factions-e40a16seeds-b7b4bec-707-kindred-88286
Known intermittent among the flagged (expected; the rule is unchanged): 8 — diag-holepit-079bdc2-8675309-kindred-111140 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a16-922f4fd-505-kindred-77615 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a17-7bc5b42-8675309-sol-7023 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a20-79a9aad-8675309-kindred-112700 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a20-79a9aad-8675309-kindred-94280 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40c1-eed2dc5-101-echo-59004 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40c1-eed2dc5-101-sol-13531 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); factions-e40a16seeds-b7b4bec-707-kindred-88286 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs))
Confirmed (blocks): 2 — e40a20-79a9aad-8675309-kindred-94280 (branch failed 2 of 3, main passed 2 of 3); factions-e40a16seeds-b7b4bec-707-kindred-88286 (branch failed 2 of 3, main passed 2 of 3)
Cleared: 11 — diag-holepit-079bdc2-8675309-echo-51440 (branch failed 0 of 3, main passed 3 of 3); diag-holepit-079bdc2-8675309-kindred-111140 (branch failed 0 of 3, main passed 3 of 3); e40a16-922f4fd-505-kindred-77615 (branch failed 0 of 3, main passed 3 of 3); e40a17-7bc5b42-505-sol-120198 (branch failed 3 of 3, main passed 1 of 3); e40a17-7bc5b42-8675309-sol-7023 (branch failed 2 of 3, main passed 0 of 3); e40a20-79a9aad-8675309-kindred-112700 (branch failed 0 of 3, main passed 2 of 3); e40c1-eed2dc5-101-echo-59004 (branch failed 1 of 3, main passed 0 of 3); e40c1-eed2dc5-101-sol-13531 (branch failed 1 of 3, main passed 2 of 3); e40c1-eed2dc5-8675309-sol-114191 (branch failed 3 of 3, main passed 0 of 3); e40c4-b23acc0-303-kindred-200600 (branch failed 3 of 3, main passed 0 of 3); factions-e40a16seeds-b7b4bec-303-sol-76362 (branch failed 0 of 3, main passed 3 of 3)
Gate: fails
Newly passing against the baseline: 23 — diag-holepit-079bdc2-202-echo-80627, e40a16-922f4fd-101-echo-18586, e40a16-922f4fd-505-kindred-76363, e40a17-7bc5b42-707-sol-48263, e40a17-7bc5b42-8675309-sol-38092, e40a20-79a9aad-202-echo-110820, e40a20-79a9aad-202-kindred-57987, e40a20-79a9aad-20261030-kindred-131420, e40a20-79a9aad-505-kindred-8833, e40a20-79a9aad-707-echo-80020, e40a20-79a9aad-8675309-kindred-109060, e40a20-79a9aad-8675309-kindred-119960, e40a20-79a9aad-8675309-kindred-130860, e40a20-79a9aad-8675309-kindred-90640, e40a23-3115b1c-101-sol-87674, e40c4-b23acc0-303-kindred-235741, f29e-on-4h-202-sol-244548, f29e-on-4h-8675309-kindred-20101, factions-110-d5057a4-110-echo-125906, factions-e40a16seeds-b7b4bec-20261030-echo-41484, factions-e40a16seeds-b7b4bec-20261030-sol-120608, factions-e40a16seeds-b7b4bec-31102026-kindred-17463, factions-e40a16seeds-b7b4bec-707-sol-44222

Corpus world before each run (emptied every time):
- results-1: corpus world held 0 MB; emptied
- results-2: corpus world held 453 MB; emptied
- results-3: corpus world held 454 MB; emptied
- confirm-branch-1.1: corpus world held 452 MB; emptied
- confirm-branch-1.2: corpus world held 13 MB; emptied
- confirm-branch-1.3: corpus world held 13 MB; emptied
- confirm-branch-1.4: corpus world held 13 MB; emptied
- confirm-branch-1.5: corpus world held 11 MB; emptied
- confirm-branch-1.6: corpus world held 10 MB; emptied
- confirm-branch-1.7: corpus world held 12 MB; emptied
- confirm-branch-1.8: corpus world held 13 MB; emptied
- confirm-branch-1.9: corpus world held 10 MB; emptied
- confirm-branch-1.10: corpus world held 9 MB; emptied
- confirm-branch-1.11: corpus world held 11 MB; emptied
- confirm-branch-1.12: corpus world held 12 MB; emptied
- confirm-branch-1.13: corpus world held 13 MB; emptied
- confirm-branch-2.1: corpus world held 9 MB; emptied
- confirm-branch-2.2: corpus world held 13 MB; emptied
- confirm-branch-2.3: corpus world held 12 MB; emptied
- confirm-branch-2.4: corpus world held 13 MB; emptied
- confirm-branch-2.5: corpus world held 11 MB; emptied
- confirm-branch-2.6: corpus world held 12 MB; emptied
- confirm-branch-2.7: corpus world held 12 MB; emptied
- confirm-branch-2.8: corpus world held 13 MB; emptied
- confirm-branch-2.9: corpus world held 13 MB; emptied
- confirm-branch-2.10: corpus world held 12 MB; emptied
- confirm-branch-2.11: corpus world held 12 MB; emptied
- confirm-branch-2.12: corpus world held 12 MB; emptied
- confirm-branch-2.13: corpus world held 13 MB; emptied
- confirm-branch-3.1: corpus world held 12 MB; emptied
- confirm-branch-3.2: corpus world held 13 MB; emptied
- confirm-branch-3.3: corpus world held 13 MB; emptied
- confirm-branch-3.4: corpus world held 12 MB; emptied
- confirm-branch-3.5: corpus world held 11 MB; emptied
- confirm-branch-3.6: corpus world held 11 MB; emptied
- confirm-branch-3.7: corpus world held 13 MB; emptied
- confirm-branch-3.8: corpus world held 13 MB; emptied
- confirm-branch-3.9: corpus world held 13 MB; emptied
- confirm-branch-3.10: corpus world held 12 MB; emptied
- confirm-branch-3.11: corpus world held 11 MB; emptied
- confirm-branch-3.12: corpus world held 12 MB; emptied
- confirm-branch-3.13: corpus world held 12 MB; emptied
- confirm-main-1.1: corpus world held 0 MB; emptied
- confirm-main-1.2: corpus world held 13 MB; emptied
- confirm-main-1.3: corpus world held 13 MB; emptied
- confirm-main-1.4: corpus world held 12 MB; emptied
- confirm-main-1.5: corpus world held 10 MB; emptied
- confirm-main-1.6: corpus world held 10 MB; emptied
- confirm-main-1.7: corpus world held 12 MB; emptied
- confirm-main-1.8: corpus world held 13 MB; emptied
- confirm-main-1.9: corpus world held 12 MB; emptied
- confirm-main-1.10: corpus world held 12 MB; emptied
- confirm-main-1.11: corpus world held 10 MB; emptied
- confirm-main-1.12: corpus world held 12 MB; emptied
- confirm-main-1.13: corpus world held 12 MB; emptied
- confirm-main-2.1: corpus world held 13 MB; emptied
- confirm-main-2.2: corpus world held 13 MB; emptied
- confirm-main-2.3: corpus world held 13 MB; emptied
- confirm-main-2.4: corpus world held 12 MB; emptied
- confirm-main-2.5: corpus world held 12 MB; emptied
- confirm-main-2.6: corpus world held 11 MB; emptied
- confirm-main-2.7: corpus world held 13 MB; emptied
- confirm-main-2.8: corpus world held 12 MB; emptied
- confirm-main-2.9: corpus world held 9 MB; emptied
- confirm-main-2.10: corpus world held 12 MB; emptied
- confirm-main-2.11: corpus world held 10 MB; emptied
- confirm-main-2.12: corpus world held 12 MB; emptied
- confirm-main-2.13: corpus world held 13 MB; emptied
- confirm-main-3.1: corpus world held 12 MB; emptied
- confirm-main-3.2: corpus world held 13 MB; emptied
- confirm-main-3.3: corpus world held 13 MB; emptied
- confirm-main-3.4: corpus world held 13 MB; emptied
- confirm-main-3.5: corpus world held 11 MB; emptied
- confirm-main-3.6: corpus world held 10 MB; emptied
- confirm-main-3.7: corpus world held 12 MB; emptied
- confirm-main-3.8: corpus world held 13 MB; emptied
- confirm-main-3.9: corpus world held 10 MB; emptied
- confirm-main-3.10: corpus world held 12 MB; emptied
- confirm-main-3.11: corpus world held 11 MB; emptied
- confirm-main-3.12: corpus world held 12 MB; emptied
- confirm-main-3.13: corpus world held 13 MB; emptied
