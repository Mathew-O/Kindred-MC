Two of e40c14's falls as STAGED corpus scenes (the ground from the kept worlds, no mobs, the player's own plan), and games on main `22138cf8` that ended in lava: 218482 runs 1 and 2, 118624 runs 3, 4 and 7.
Place a scene's `.json` in `companion-server-adapter/src/corpus/resources/data/kindred_corpus/gametest/corpus/` and its `.snbt.gz` in `companion-server-adapter/src/corpus/structures/`, then
`KINDRED_CORPUS_ONLY=<id> ./gradlew :companion-server-adapter:runCorpus`.

**268172 (added 2026-12-23, for F-25c6n15):** Kindred on 101, down the shaft it died in. On main `22138cf8` it dies 10 of 10 alone, each on magma: it lives through the fall and burns at the foot. Read the cause from the log's "died at" line; the result file prints the recorded one.
