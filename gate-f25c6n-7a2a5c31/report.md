# Failure corpus on 7a2a5c315 (main 47f533741, the merge-base with origin/main): 307 of 472 scenes pass (65.0%) over 3 runs

Passing 307, failing 75, intermittent 90 (an intermittent scene passed some runs and failed others; it is not counted as a pass).

| Class | Pass | Intermittent | Fail | Scenes |
| --- | --- | --- | --- | --- |
| death: zombie | 68 | 36 | 23 | 127 |
| death: skeleton | 59 | 9 | 9 | 77 |
| death: drowned | 28 | 0 | 9 | 37 |
| stuck: hemmed in | 21 | 5 | 6 | 32 |
| stuck: busy-work loop | 24 | 2 | 2 | 28 |
| death: spider | 14 | 6 | 3 | 23 |
| stuck: mining for a find | 9 | 9 | 0 | 18 |
| death: lava | 8 | 2 | 8 | 18 |
| stuck: hole or pit | 11 | 2 | 2 | 15 |
| stuck: no walkable route | 9 | 2 | 2 | 13 |
| death: creeper | 6 | 5 | 2 | 13 |
| stuck: water loop | 2 | 2 | 6 | 10 |
| death: fell | 8 | 2 | 0 | 10 |
| death: suffocation | 9 | 1 | 0 | 10 |
| death: husk | 4 | 2 | 0 | 6 |
| death: other | 3 | 1 | 0 | 4 |
| death: slime | 3 | 0 | 0 | 3 |
| death: cave spider | 1 | 2 | 0 | 3 |
| death: phantom | 2 | 1 | 0 | 3 |
| death: enderman | 3 | 0 | 0 | 3 |
| death: witch | 2 | 0 | 1 | 3 |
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
| death | 223 | 67 | 56 | 346 |
| fixture | 3 | 0 | 0 | 3 |
| respawn | 3 | 0 | 0 | 3 |
| stuck | 78 | 23 | 19 | 120 |

| Mode | Pass | Intermittent | Fail | Scenes | Pass rate |
| --- | --- | --- | --- | --- | --- |
| factions | 51 | 16 | 6 | 73 | 69.9% |
| survival | 256 | 74 | 69 | 399 | 64.2% |

Waking scenes, its armour back on at the budget's end (reported, not the pass), by run: 2 of 3, 2 of 3, 1 of 3

Replay players still acting after their own batch, by run: 0, 0, 1 (should be 0)

Staged scenes (contract fixtures run as scenes):
- f-25c4bp1-gravel-707: pass (NativeBreakOutcomeGameTests.aBlockThatFallsFromItsCellBeforeItsBreakWhileSomethingIsPickedUpLeavesNoBreakToReconcile)
- f-25c4cp-ledge-505: pass (NativeCavernLedgeGameTests.onACavernsLedgeWithAnAquiferBehindItItGetsOffTheLedge)
- f-25c4dd-cornered-starving: pass (NativePortalCampaignGameTests.badlyHurtAndStarvingWithAZombieOnItItStopsItsClimbAndFights)

Baseline: 3354cb33 over 3 runs.

Flagged: passing on the baseline, now failing in 2 or more of 3 run(s): 11 — diag-factions303-079bdc2-303-sol-58760, diag-holepit-079bdc2-8675309-echo-45700, diag-holepit-079bdc2-8675309-kindred-111140, e40a14-80b7150-8675309-kindred-128400, e40a16-922f4fd-505-echo-6085, e40a16-922f4fd-505-sol-8079, e40a17-7bc5b42-505-sol-120198, e40a17-7bc5b42-8675309-sol-7023, e40a20-79a9aad-8675309-kindred-112700, e40c1-eed2dc5-101-sol-13531, e40c1-eed2dc5-8675309-sol-114191
Known intermittent among the flagged (expected; the rule is unchanged): 9 — diag-factions303-079bdc2-303-sol-58760 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); diag-holepit-079bdc2-8675309-echo-45700 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); diag-holepit-079bdc2-8675309-kindred-111140 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a14-80b7150-8675309-kindred-128400 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a16-922f4fd-505-echo-6085 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a16-922f4fd-505-sol-8079 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a17-7bc5b42-8675309-sol-7023 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a20-79a9aad-8675309-kindred-112700 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40c1-eed2dc5-101-sol-13531 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs))
Confirmed (blocks): 0
Cleared: 11 — diag-factions303-079bdc2-303-sol-58760 (branch failed 0 of 3, main passed 3 of 3); diag-holepit-079bdc2-8675309-echo-45700 (branch failed 0 of 3, main passed 3 of 3); diag-holepit-079bdc2-8675309-kindred-111140 (branch failed 0 of 3, main passed 2 of 3); e40a14-80b7150-8675309-kindred-128400 (branch failed 1 of 3, main passed 1 of 3); e40a16-922f4fd-505-echo-6085 (branch failed 0 of 3, main passed 3 of 3); e40a16-922f4fd-505-sol-8079 (branch failed 0 of 3, main passed 3 of 3); e40a17-7bc5b42-505-sol-120198 (branch failed 3 of 3, main passed 0 of 3); e40a17-7bc5b42-8675309-sol-7023 (branch failed 3 of 3, main passed 1 of 3); e40a20-79a9aad-8675309-kindred-112700 (branch failed 1 of 3, main passed 2 of 3); e40c1-eed2dc5-101-sol-13531 (branch failed 1 of 3, main passed 2 of 3); e40c1-eed2dc5-8675309-sol-114191 (branch failed 1 of 3, main passed 0 of 3)
Gate: passes
Newly passing against the baseline: 26 — diag-factions303-079bdc2-303-echo-27140, diag-factions303-079bdc2-303-sol-32660, diag-holepit-079bdc2-202-echo-80627, e40a13-fe2ba3b-101-kindred-21933, e40a15-dbf4e5c-303-kindred-66804, e40a15-dbf4e5c-8675309-kindred-69308, e40a16-922f4fd-101-echo-18586, e40a16-922f4fd-505-kindred-76363, e40a17-7bc5b42-707-sol-48263, e40a20-79a9aad-101-sol-26800, e40a20-79a9aad-202-echo-110820, e40a20-79a9aad-202-kindred-57987, e40a20-79a9aad-20261030-kindred-131420, e40a20-79a9aad-707-echo-80020, e40a20-79a9aad-8675309-kindred-119960, e40a20-79a9aad-8675309-kindred-130860, e40a20-79a9aad-8675309-kindred-90640, e40a23-3115b1c-101-sol-87674, e40c4-b23acc0-303-kindred-196504, f29e-on-101-sol-88809, f29e-on-4h-202-kindred-98508, f29e-on-4h-8675309-sol-185291, factions-110-d5057a4-110-kindred-231984, factions-e40a16seeds-b7b4bec-20261030-sol-120608, factions-e40a16seeds-b7b4bec-31102026-kindred-17463, factions-e40a16seeds-b7b4bec-707-sol-44222

Corpus world before each run (emptied every time):
- results-1: corpus world held 0 MB; emptied
- results-2: corpus world held 454 MB; emptied
- results-3: corpus world held 453 MB; emptied
- confirm-branch-1.1: corpus world held 452 MB; emptied
- confirm-branch-1.2: corpus world held 13 MB; emptied
- confirm-branch-1.3: corpus world held 13 MB; emptied
- confirm-branch-1.4: corpus world held 13 MB; emptied
- confirm-branch-1.5: corpus world held 12 MB; emptied
- confirm-branch-1.6: corpus world held 12 MB; emptied
- confirm-branch-1.7: corpus world held 12 MB; emptied
- confirm-branch-1.8: corpus world held 11 MB; emptied
- confirm-branch-1.9: corpus world held 11 MB; emptied
- confirm-branch-1.10: corpus world held 12 MB; emptied
- confirm-branch-1.11: corpus world held 12 MB; emptied
- confirm-branch-2.1: corpus world held 12 MB; emptied
- confirm-branch-2.2: corpus world held 13 MB; emptied
- confirm-branch-2.3: corpus world held 13 MB; emptied
- confirm-branch-2.4: corpus world held 13 MB; emptied
- confirm-branch-2.5: corpus world held 13 MB; emptied
- confirm-branch-2.6: corpus world held 12 MB; emptied
- confirm-branch-2.7: corpus world held 12 MB; emptied
- confirm-branch-2.8: corpus world held 11 MB; emptied
- confirm-branch-2.9: corpus world held 11 MB; emptied
- confirm-branch-2.10: corpus world held 12 MB; emptied
- confirm-branch-2.11: corpus world held 9 MB; emptied
- confirm-branch-3.1: corpus world held 12 MB; emptied
- confirm-branch-3.2: corpus world held 13 MB; emptied
- confirm-branch-3.3: corpus world held 13 MB; emptied
- confirm-branch-3.4: corpus world held 13 MB; emptied
- confirm-branch-3.5: corpus world held 11 MB; emptied
- confirm-branch-3.6: corpus world held 12 MB; emptied
- confirm-branch-3.7: corpus world held 12 MB; emptied
- confirm-branch-3.8: corpus world held 11 MB; emptied
- confirm-branch-3.9: corpus world held 11 MB; emptied
- confirm-branch-3.10: corpus world held 12 MB; emptied
- confirm-branch-3.11: corpus world held 12 MB; emptied
- confirm-main-1.1: corpus world held 0 MB; emptied
- confirm-main-1.2: corpus world held 13 MB; emptied
- confirm-main-1.3: corpus world held 13 MB; emptied
- confirm-main-1.4: corpus world held 13 MB; emptied
- confirm-main-1.5: corpus world held 12 MB; emptied
- confirm-main-1.6: corpus world held 12 MB; emptied
- confirm-main-1.7: corpus world held 12 MB; emptied
- confirm-main-1.8: corpus world held 11 MB; emptied
- confirm-main-1.9: corpus world held 11 MB; emptied
- confirm-main-1.10: corpus world held 12 MB; emptied
- confirm-main-1.11: corpus world held 12 MB; emptied
- confirm-main-2.1: corpus world held 10 MB; emptied
- confirm-main-2.2: corpus world held 13 MB; emptied
- confirm-main-2.3: corpus world held 13 MB; emptied
- confirm-main-2.4: corpus world held 13 MB; emptied
- confirm-main-2.5: corpus world held 12 MB; emptied
- confirm-main-2.6: corpus world held 12 MB; emptied
- confirm-main-2.7: corpus world held 12 MB; emptied
- confirm-main-2.8: corpus world held 11 MB; emptied
- confirm-main-2.9: corpus world held 11 MB; emptied
- confirm-main-2.10: corpus world held 12 MB; emptied
- confirm-main-2.11: corpus world held 12 MB; emptied
- confirm-main-3.1: corpus world held 10 MB; emptied
- confirm-main-3.2: corpus world held 13 MB; emptied
- confirm-main-3.3: corpus world held 13 MB; emptied
- confirm-main-3.4: corpus world held 13 MB; emptied
- confirm-main-3.5: corpus world held 12 MB; emptied
- confirm-main-3.6: corpus world held 12 MB; emptied
- confirm-main-3.7: corpus world held 12 MB; emptied
- confirm-main-3.8: corpus world held 11 MB; emptied
- confirm-main-3.9: corpus world held 12 MB; emptied
- confirm-main-3.10: corpus world held 12 MB; emptied
- confirm-main-3.11: corpus world held 12 MB; emptied
