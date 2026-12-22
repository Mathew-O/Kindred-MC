# Prepare latch by gate term, e40c11, six seeds

- `census.py` is CENSUS 2's (`claude/census-latch-e40c11-1222`, 837bab86), unchanged except for its seed list (six
  seeds). Its 51 rows for 101, 202, 20261030 and 303 equal CENSUS 2's `spells.csv` exactly; 31102026 and 404 add 30.
- `terms.py` reads each spell's `prepared()` term from its own step list (spare: CRAFT "A spare pickaxe"; sword: CRAFT
  "A sword"; neither: the starving early return cut the list) and counts the co-listed food steps apart.
- This supersedes `tools/stucksplit.py`'s latched attribution (first listed step), which named co-listed food steps,
  not the gate. Its unlatched (spell) buckets stand.
