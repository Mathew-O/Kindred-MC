# Prepare-latch census, e40c11 (build 97a9e8f)

Data only: CENSUS 2's census of the End trip's Prepare latch (F-25c6k3/F-25c6k3j), for STRONGHOLD's fix. It reads the
consoles and eval results on `claude/corpus-data-e40c11-consoles-1222` (a24e1612, folder `e40c11/`), seeds 101, 202,
20261030 and 303.

- `spells.csv`, `spells.json`: one row per latched spell (51). Columns: the steps waited on, start and latched ticks
  (exact, or lo–hi), how it ended, food and hunger near the start, animals in sight at the start or during (from the
  player's own lines only), CRAFT makings lines, and the other two players' stages.
- `summary.md`: totals per seed and player (they equal `legLatchedTicks`), minutes by step, food and makings findings,
  and the log formats relied on.

The build predates #733 (F-25c6j5) and #747 (F-25c6k3j). Re-run on e40c12 (current main) when it lands.

To reproduce:

```
OUT=out; mkdir -p $OUT
for s in 101 202 20261030 303; do zcat <DATA>/e40c11-97a9e8f-$s-console.txt.gz > $OUT/c$s.txt; done
python3 census.py <DATA> $OUT
python3 summary.py $OUT <DATA>
```

`<DATA>` is the `e40c11/` folder of the data branch.
