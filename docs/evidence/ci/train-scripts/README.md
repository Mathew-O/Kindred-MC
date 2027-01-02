# The train-merge scripts, as last used for train 95 (#1267)

Copied from a session's scratchpad on 2 January 2027, for reference. They won't run as they stand: paths point at that scratchpad (`S=…`), at worktrees in it and at saved files that weren't kept. They hold no credential.

- **Order of use:** `b95.sh` (calls `build95.sh`, which calls `hand99.sh` for each member), `reach88.py`, `train73.py steps origin/main`, `pre.sh`, two plays of the changed classes with `hunt`'s `reps2.sh`, `mk99.py` for the page, `push95.sh` (calls `pushguard.sh`).
- **Tracker clashes:** `train73.py resolve` settles what it has a rule for; `fixrows.py`, `fixtails.py` and `rows95.py` the rest. `fix1240.py` and `fix1241.py` are examples for one member each. The older ones `hand99.sh` names (`fix65.py` to `fix1230.py`) were left out.
- **Reading CI:** `st71.sh` (check states), `shardfail.sh` (failed cases). `rate4.py` needs a saved census that wasn't kept.
- **One change from the originals:** the word list for the model-name check is taken from `MODEL_NAMES` in `pre.sh` and `push95.sh`, so that no such name stands in the repository.
