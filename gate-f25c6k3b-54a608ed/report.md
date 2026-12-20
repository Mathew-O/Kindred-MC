# Failure corpus on 54a608ed7 (main e8c0238c4, the merge-base with origin/main): 315 of 472 scenes pass (66.7%) over 3 runs

Passing 315, failing 70, intermittent 87 (an intermittent scene passed some runs and failed others; it is not counted as a pass).

| Class | Pass | Intermittent | Fail | Scenes |
| --- | --- | --- | --- | --- |
| death: zombie | 74 | 33 | 20 | 127 |
| death: skeleton | 55 | 15 | 7 | 77 |
| death: drowned | 28 | 1 | 8 | 37 |
| stuck: hemmed in | 20 | 6 | 6 | 32 |
| stuck: busy-work loop | 25 | 0 | 3 | 28 |
| death: spider | 14 | 7 | 2 | 23 |
| stuck: mining for a find | 10 | 7 | 1 | 18 |
| death: lava | 8 | 2 | 8 | 18 |
| stuck: hole or pit | 12 | 1 | 2 | 15 |
| stuck: no walkable route | 9 | 2 | 2 | 13 |
| death: creeper | 8 | 4 | 1 | 13 |
| stuck: water loop | 3 | 1 | 6 | 10 |
| death: fell | 9 | 1 | 0 | 10 |
| death: suffocation | 10 | 0 | 0 | 10 |
| death: husk | 4 | 1 | 1 | 6 |
| death: other | 3 | 1 | 0 | 4 |
| death: slime | 2 | 1 | 0 | 3 |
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
| death | 228 | 69 | 49 | 346 |
| fixture | 3 | 0 | 0 | 3 |
| respawn | 3 | 0 | 0 | 3 |
| stuck | 81 | 18 | 21 | 120 |

| Mode | Pass | Intermittent | Fail | Scenes | Pass rate |
| --- | --- | --- | --- | --- | --- |
| factions | 52 | 14 | 7 | 73 | 71.2% |
| survival | 263 | 73 | 63 | 399 | 65.9% |

Waking scenes, its armour back on at the budget's end (reported, not the pass), by run: 1 of 3, 2 of 3, 1 of 3

Replay players still acting after their own batch, by run: 1, 0, 1 (should be 0)

Staged scenes (contract fixtures run as scenes):
- f-25c4bp1-gravel-707: pass (NativeBreakOutcomeGameTests.aBlockThatFallsFromItsCellBeforeItsBreakWhileSomethingIsPickedUpLeavesNoBreakToReconcile)
- f-25c4cp-ledge-505: pass (NativeCavernLedgeGameTests.onACavernsLedgeWithAnAquiferBehindItItGetsOffTheLedge)
- f-25c4dd-cornered-starving: pass (NativePortalCampaignGameTests.badlyHurtAndStarvingWithAZombieOnItItStopsItsClimbAndFights)

Baseline: 3354cb33 over 3 runs.

Flagged: passing on the baseline, now failing in 2 or more of 3 run(s): 8 — e40a14-80b7150-101-echo-5557, e40a14-80b7150-8675309-kindred-128400, e40a16-922f4fd-707-kindred-14534, e40c1-eed2dc5-101-sol-13531, e40c1-eed2dc5-8675309-sol-114191, f29e-on-891567637-kindred-123297, f29e-on-891567637-kindred-93075, factions-e40a16seeds-b7b4bec-707-kindred-88286
Known intermittent among the flagged (expected; the rule is unchanged): 7 — e40a14-80b7150-101-echo-5557 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a14-80b7150-8675309-kindred-128400 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a16-922f4fd-707-kindred-14534 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40c1-eed2dc5-101-sol-13531 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); f29e-on-891567637-kindred-123297 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); f29e-on-891567637-kindred-93075 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); factions-e40a16seeds-b7b4bec-707-kindred-88286 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs))
Confirmed (blocks): 0
Cleared: 8 — e40a14-80b7150-101-echo-5557 (branch failed 0 of 3, main passed 3 of 3); e40a14-80b7150-8675309-kindred-128400 (branch failed 0 of 3, main passed 2 of 3); e40a16-922f4fd-707-kindred-14534 (branch failed 0 of 3, main passed 3 of 3); e40c1-eed2dc5-101-sol-13531 (branch failed 0 of 3, main passed 1 of 3); e40c1-eed2dc5-8675309-sol-114191 (branch failed 2 of 3, main passed 0 of 3); f29e-on-891567637-kindred-123297 (branch failed 1 of 3, main passed 3 of 3); f29e-on-891567637-kindred-93075 (branch failed 0 of 3, main passed 3 of 3); factions-e40a16seeds-b7b4bec-707-kindred-88286 (branch failed 0 of 3, main passed 3 of 3)
Gate: passes
Newly passing against the baseline: 31 — diag-factions303-079bdc2-303-echo-27140, diag-factions303-079bdc2-303-sol-32660, diag-holepit-079bdc2-31102026-echo-11660, e40a13-fe2ba3b-101-kindred-21933, e40a15-dbf4e5c-505-kindred-5689, e40a15-dbf4e5c-8675309-kindred-69308, e40a16-922f4fd-101-echo-18586, e40a16-922f4fd-505-kindred-76363, e40a17-7bc5b42-707-kindred-7797, e40a17-7bc5b42-707-sol-48263, e40a17-7bc5b42-8675309-sol-38092, e40a20-79a9aad-101-sol-26800, e40a20-79a9aad-202-echo-110820, e40a20-79a9aad-202-kindred-57987, e40a20-79a9aad-20261030-kindred-131420, e40a20-79a9aad-505-echo-52752, e40a20-79a9aad-505-kindred-8833, e40a20-79a9aad-707-kindred-42100, e40a20-79a9aad-8675309-kindred-119960, e40a20-79a9aad-8675309-kindred-90640, e40a22-d2389c9-202-kindred-48843, e40a23-3115b1c-101-sol-87674, e40c4-b23acc0-303-kindred-207782, f29e-on-4h-202-kindred-98508, f29e-on-4h-202-sol-244548, f29e-on-4h-8675309-kindred-20101, f29e-on-4h-8675309-kindred-31280, factions-110-d5057a4-110-echo-125906, factions-e40a16seeds-b7b4bec-20261030-sol-120608, factions-e40a16seeds-b7b4bec-31102026-kindred-17463, factions-e40a16seeds-b7b4bec-707-sol-44222

Corpus world before each run (emptied every time):
- results-1: corpus world held 0 MB; emptied
- results-2: corpus world held 454 MB; emptied
- results-3: corpus world held 455 MB; emptied
- confirm-branch-1.1: corpus world held 453 MB; emptied
- confirm-branch-1.2: corpus world held 12 MB; emptied
- confirm-branch-1.3: corpus world held 12 MB; emptied
- confirm-branch-1.4: corpus world held 12 MB; emptied
- confirm-branch-1.5: corpus world held 12 MB; emptied
- confirm-branch-1.6: corpus world held 12 MB; emptied
- confirm-branch-1.7: corpus world held 12 MB; emptied
- confirm-branch-1.8: corpus world held 12 MB; emptied
- confirm-branch-2.1: corpus world held 12 MB; emptied
- confirm-branch-2.2: corpus world held 12 MB; emptied
- confirm-branch-2.3: corpus world held 12 MB; emptied
- confirm-branch-2.4: corpus world held 12 MB; emptied
- confirm-branch-2.5: corpus world held 12 MB; emptied
- confirm-branch-2.6: corpus world held 10 MB; emptied
- confirm-branch-2.7: corpus world held 10 MB; emptied
- confirm-branch-2.8: corpus world held 12 MB; emptied
- confirm-branch-3.1: corpus world held 12 MB; emptied
- confirm-branch-3.2: corpus world held 12 MB; emptied
- confirm-branch-3.3: corpus world held 12 MB; emptied
- confirm-branch-3.4: corpus world held 12 MB; emptied
- confirm-branch-3.5: corpus world held 12 MB; emptied
- confirm-branch-3.6: corpus world held 10 MB; emptied
- confirm-branch-3.7: corpus world held 12 MB; emptied
- confirm-branch-3.8: corpus world held 12 MB; emptied
- confirm-main-1.1: corpus world held 0 MB; emptied
- confirm-main-1.2: corpus world held 12 MB; emptied
- confirm-main-1.3: corpus world held 10 MB; emptied
- confirm-main-1.4: corpus world held 12 MB; emptied
- confirm-main-1.5: corpus world held 12 MB; emptied
- confirm-main-1.6: corpus world held 10 MB; emptied
- confirm-main-1.7: corpus world held 12 MB; emptied
- confirm-main-1.8: corpus world held 12 MB; emptied
- confirm-main-2.1: corpus world held 12 MB; emptied
- confirm-main-2.2: corpus world held 12 MB; emptied
- confirm-main-2.3: corpus world held 12 MB; emptied
- confirm-main-2.4: corpus world held 12 MB; emptied
- confirm-main-2.5: corpus world held 12 MB; emptied
- confirm-main-2.6: corpus world held 10 MB; emptied
- confirm-main-2.7: corpus world held 13 MB; emptied
- confirm-main-2.8: corpus world held 12 MB; emptied
- confirm-main-3.1: corpus world held 12 MB; emptied
- confirm-main-3.2: corpus world held 12 MB; emptied
- confirm-main-3.3: corpus world held 12 MB; emptied
- confirm-main-3.4: corpus world held 12 MB; emptied
- confirm-main-3.5: corpus world held 11 MB; emptied
- confirm-main-3.6: corpus world held 10 MB; emptied
- confirm-main-3.7: corpus world held 12 MB; emptied
- confirm-main-3.8: corpus world held 12 MB; emptied
