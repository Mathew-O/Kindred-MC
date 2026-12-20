# Failure corpus on 8d5faef8: 318 of 472 scenes pass (67.4%) over 3 runs

Passing 318, failing 73, intermittent 81 (an intermittent scene passed some runs and failed others; it is not counted as a pass).

| Class | Pass | Intermittent | Fail | Scenes |
| --- | --- | --- | --- | --- |
| death: zombie | 77 | 30 | 20 | 127 |
| death: skeleton | 53 | 17 | 7 | 77 |
| death: drowned | 28 | 1 | 8 | 37 |
| stuck: hemmed in | 20 | 6 | 6 | 32 |
| stuck: busy-work loop | 24 | 1 | 3 | 28 |
| death: spider | 13 | 8 | 2 | 23 |
| stuck: mining for a find | 9 | 8 | 1 | 18 |
| death: lava | 9 | 1 | 8 | 18 |
| stuck: hole or pit | 11 | 2 | 2 | 15 |
| stuck: no walkable route | 10 | 1 | 2 | 13 |
| death: creeper | 8 | 2 | 3 | 13 |
| stuck: water loop | 3 | 1 | 6 | 10 |
| death: fell | 10 | 0 | 0 | 10 |
| death: suffocation | 10 | 0 | 0 | 10 |
| death: husk | 4 | 0 | 2 | 6 |
| death: other | 3 | 1 | 0 | 4 |
| death: slime | 3 | 0 | 0 | 3 |
| death: cave spider | 2 | 1 | 0 | 3 |
| death: phantom | 3 | 0 | 0 | 3 |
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
| death | 233 | 61 | 52 | 346 |
| fixture | 3 | 0 | 0 | 3 |
| respawn | 3 | 0 | 0 | 3 |
| stuck | 79 | 20 | 21 | 120 |

| Mode | Pass | Intermittent | Fail | Scenes | Pass rate |
| --- | --- | --- | --- | --- | --- |
| factions | 54 | 10 | 9 | 73 | 74.0% |
| survival | 264 | 71 | 64 | 399 | 66.2% |

Waking scenes, its armour back on at the budget's end (reported, not the pass), by run: 2 of 3, 2 of 3, 2 of 3

Replay players still acting after their own batch, by run: 1, 1, 0 (should be 0)

Staged scenes (contract fixtures run as scenes):
- f-25c4bp1-gravel-707: pass (NativeBreakOutcomeGameTests.aBlockThatFallsFromItsCellBeforeItsBreakWhileSomethingIsPickedUpLeavesNoBreakToReconcile)
- f-25c4cp-ledge-505: pass (NativeCavernLedgeGameTests.onACavernsLedgeWithAnAquiferBehindItItGetsOffTheLedge)
- f-25c4dd-cornered-starving: pass (NativePortalCampaignGameTests.badlyHurtAndStarvingWithAZombieOnItItStopsItsClimbAndFights)

Baseline: 3354cb33 over 3 runs.

Flagged: passing on the baseline, now failing in 2 or more of 3 run(s): 8 — diag-holepit-079bdc2-8675309-echo-51440, e40a13-fe2ba3b-20261030-sol-106709, e40a17-7bc5b42-505-sol-120198, e40a17-7bc5b42-8675309-sol-7023, e40a20-79a9aad-8675309-kindred-94280, e40c1-eed2dc5-101-echo-59004, e40c1-eed2dc5-101-sol-13531, e40c1-eed2dc5-8675309-sol-114191
Known intermittent among the flagged (expected; the rule is unchanged): 4 — e40a17-7bc5b42-8675309-sol-7023 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40a20-79a9aad-8675309-kindred-94280 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40c1-eed2dc5-101-echo-59004 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs)); e40c1-eed2dc5-101-sol-13531 (added 2026-11-23 at the 3354cb33 re-baseline (LOOPS): it passed all 3 of that baseline's runs, and the 16cb7a2 baseline counts it intermittent (it failed some of its 6 runs))
Gate: fails
Newly passing against the baseline: 34 — diag-factions303-079bdc2-303-echo-27140, diag-factions303-079bdc2-303-sol-32660, diag-holepit-079bdc2-202-echo-80627, e40a13-fe2ba3b-101-kindred-21933, e40a13-fe2ba3b-606-echo-79225, e40a15-dbf4e5c-505-kindred-38374, e40a15-dbf4e5c-8675309-kindred-69308, e40a16-922f4fd-101-echo-18586, e40a16-922f4fd-505-kindred-76363, e40a17-7bc5b42-707-sol-48263, e40a20-79a9aad-101-sol-26800, e40a20-79a9aad-202-echo-110820, e40a20-79a9aad-20261030-kindred-131420, e40a20-79a9aad-505-kindred-8833, e40a20-79a9aad-707-echo-80020, e40a20-79a9aad-8675309-kindred-109060, e40a20-79a9aad-8675309-kindred-119960, e40a20-79a9aad-8675309-kindred-127220, e40a20-79a9aad-8675309-kindred-130860, e40a20-79a9aad-8675309-kindred-90640, e40a22-d2389c9-505-echo-129201, e40a23-3115b1c-101-sol-87674, e40a23-3115b1c-101-sol-90411, e40c1-eed2dc5-505-echo-42820, e40c4-b23acc0-303-kindred-235741, f29e-on-1530142077-echo-83228, f29e-on-4h-202-kindred-98508, f29e-on-4h-202-sol-244548, f29e-on-4h-20261030-sol-170874, f29e-on-4h-8675309-kindred-31280, factions-110-d5057a4-110-kindred-263604, factions-e40a16seeds-b7b4bec-20261030-sol-120608, factions-e40a16seeds-b7b4bec-404-kindred-143470, factions-e40a16seeds-b7b4bec-707-sol-44222
