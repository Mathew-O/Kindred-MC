# How to run these

They were used once, from a working folder, and are kept as they were. Paths to put right first:

- `../gc` is where `tl.py` and `sel.py` (COMMS', from `zombies-t74.md`'s branch) and `z.csv` (its table of zombie deaths) lay. All three are here now.
- `../gc/d/BATCH/SEED.txt` is a game's `console.txt`; the batches are `c72`, `c73`, `c74` (main-t72c, t73, t74).
- `../gc/a/BATCH/SEED/SEED/` is the unpacked `e40-seed-SEED` artifact, for the replays.
- `../hc/docs/evidence/eval/hungry-climb/deaths.csv` is F-25c4gc's table, on `claude/ci-speed-1226-hungry-climb`.
- `all.py` moves into its own folder by an absolute path near the top.

`all.py` reads main-t74 only: the batch is the `'c74'` in its `load` call and in the replay's path. `food.py` in `../../food-stock/scripts` has every life of all three batches with all its lines.
