# H12 combat retreat · first experiment rejected

Tested locally against #1286 at 8f1b8bdd before merge. No runtime change retained. This tests simulator fidelity for survival decisions, not learned behavior.

NativeFightAction tries safe sprint headings before walking. In SimRun.retreat change only the walkTo speed argument from `creeper ? SPRINT : WALK` to `SPRINT`. Leave spacing, terrain selection and health thresholds unchanged.

Reproduce both variants with JDK 21. Export scenes using `python tools/sim/corpus_scenes.py . /tmp/scenes`, run SimCorpus with those scenes and a separate output directory per build, then run tools/sim/confidence.py with each report.json and the frozen Phase 2 split.

| Historical split | Agreement before → after | Balanced accuracy | False passes | False fails | Native failure detection |
|---|---|---|---|---|---|
| All | 199 → 198 / 284 | .617 → .608 | 28 → 29 | 57 → 57 | 26/54 → 25/54 |
| DEV | 138 → 137 / 199 | .610 → .596 | 20 → 21 | 41 → 41 | 18/38 → 17/38 |
| VAL | 61 → 61 / 85 | .634 → .634 | 8 → 8 | 16 → 16 | 8/16 → 8/16 |

Both Java runs played 417 scenes with zero errors. Only factions-110-d5057a4-110-echo-154325 changed in the scene reports, introducing a false pass. Kind-aware agreement fell from 151 to 150 of 221. No fresh captures or Rust parity run. Reject before promotion.

Next, sync with merged #1286 and isolate native attack spacing and cooldown timing against unchanged retreat speed. Use the Phase 5 acceptance criteria and require differential parity before adoption. Keep capture dry-run and E-40 seeds excluded.
