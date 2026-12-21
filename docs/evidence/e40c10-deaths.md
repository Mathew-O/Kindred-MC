# e40c10 — deaths census, pairs 1–4

Date: 2026-12-21
Agent / branch: Claude (NETHER LAVA), `claude/food-floor-1221`, at the lead's word. Diagnosis only; no code here.
Build read: main `5de0ed68`, goal=dragon, 288000 ticks a seed, earned, strategist off. Consoles: `claude/corpus-data-e40c10-consoles-1221` @ `4aae66f9`.
Status: pairs 1–4 read; pair 5 (707, 8675309) to be added when it lands.

## Why

Deaths are the one rung-b exit criterion e40c10 is short of: a median of 0.625 deaths an hour against 0.5.

## Count

20 deaths over 8 seeds of 4 hours each (32 seed-hours): 0.625/h mean and median.
- Per seed: 101 3, 202 2, 20261030 4, 303 2, 31102026 1, 404 3, 505 1, 606 4.
- By kind: zombie 5, skeleton 5, lava 3, magma cube 2, and one each of suffocation, wolf, blaze, creeper and spider.

## The deaths

Columns:
- **Before:** health just before, if logged / armour points / food level.
- **Its step and its last 10 s:** taken from its own lines.

| # | Seed, player | Min | Where | Light | Before | Its step and its last 10 s | Killed by |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 101 Sol | 25 | OW Y23 | day, cover | ? / 6 / 14 | "Iron: hurt and out of food – Climb toward the surface for food", 44 deep. Back off from a zombie and the climb alternated about 8 times in 5 s. | zombie |
| 2 | 101 Echo | 51 | Nether Y28 | — | ~10 / 6 / 15 | "Make a way north for a fortress: bridge 12". "bridge stopped (hit)": a ghast knocked it off. It fell 57→32 onto a lava lake. "lava escape: the bank … refused, its way crosses lava" (F-25c6l4). | lava |
| 3 | 101 Echo | 201 | OW Y67 | day, cover | 8.5 / **0** / 15 | Hurt and out of food. Back off: "No walkable route". It fought holding dirt and was held at 1.0 (F-25c4dh7). | zombie |
| 4 | 202 Kindred | 62 | OW Y-53 | day, cave | 15.1 / 6 / 17 | A creeper, then two skeletons. "Take cover" native_place BLOCKED "no effect or obstructed", then a hole-up. | skeleton |
| 5 | 202 Kindred | 134 | Nether Y31 | — | 20.0 / 6 / 20 | Fought a piglin on "Make a way to the fortress: stairs up" and fell 42→32 onto a lava lake. The lava escape's bank was refused. Dead in about 2 s. | lava |
| 6 | 20261030 Sol | 41 | OW Y78 | day, sky | 5.2 / 6 / 12 | "Iron: hurt and out of food – Explore south for animals". | wolf |
| 7 | 20261030 Sol | 68 | OW Y82 | day, cover | 4.4 / 6 / 14 | Held to fight at 4.4 (F-25c4dh7), then backed off from a creeper. | zombie |
| 8 | 20261030 Sol | 72 | OW Y118 | **night**, cover | 5.0 / **0** / 15 | 4.4 min after death 7. Hole-up refused: "not a night's shelter", depth 7. | zombie |
| 9 | 20261030 Kindred | 226 | OW Y86 | day, cover | 6.6 / 6 / **0** | "hurt and out of food – Climb toward the surface", into gravel; "Dig out of the wall". | suffocation |
| 10 | 303 Sol | 104 | Nether Y58 | — | 1.8 / 6 / 12 | "Mine nether gold ore" among five or six magma cubes, held at 1.8 (F-25c4dh7). Tried elsewhere 12 times. | magma cube |
| 11 | 303 Kindred | 163 | Nether Y73 | — | 5.6, alight / 6 / 6 | "Keep behind cover from blaze", tried elsewhere 21 times. | blaze |
| 12 | 31102026 Sol | 29 | OW Y25 | day, cover | 1.0 / **0**, no shield / 9 | Wood stage. Back off: "No walkable route". "Take cover" BLOCKED twice, then it fought at 1.0. | zombie |
| 13 | 404 Echo | 49 | OW Y2 | day, cave | 11.7→5.7 / **0** / 6 | Hurt and out of food, two skeletons. "Take cover" BLOCKED 4 times in 3 s; back off: "No walkable route". | skeleton |
| 14 | 404 Sol | 66 | OW Y63 | day, sky | 11.3→4.9 / 6 / 11 | Two creepers, two skeletons, a zombie and a zombie villager within 8. Fight, run from the creeper, back off. | skeleton |
| 15 | 404 Kindred | 200 | OW Y64 | day, cover | 7.4→1.3 / 6 / 11 | "hurt and out of food – Explore west for animals". A skeleton, then a zombie, held at 1.3 (F-25c4dh7). | skeleton |
| 16 | 505 Echo | 177 | Nether Y29 | — | ~5 / 8 / 6 | The bridge "made no way". "Look round for a way on" walked off: 46→32 onto a lava lake. The lava escape's bank was refused. | lava |
| 17 | 606 Sol | 57 | OW Y23 | **night**, cave | ? / 6 / 11 | "outmatched – Hole up: seal"; a creeper came on it while it sealed. | creeper |
| 18 | 606 Sol | 58 | OW Y66 | **night**, sky | 3.4 / **0**, no shield / 16 | 20 s after death 17. Backed off from a skeleton, ran from a creeper. | spider |
| 19 | 606 Sol | 58.4 | OW Y69 | **night**, sky | 17.0 / **0** / 20 | 8 s after death 18. Fought a zombie holding dirt, held at 4.3 (F-25c4dh7). | skeleton |
| 20 | 606 Echo | 224 | Nether Y51 | — | 2.2 / 6 / **0** | A magma cube. F-25c6h1 acted: "does not back off from magma_cube toward the lava it sees … fights it where it stands". It fought at 2.2, starving. | magma cube |

## By preventable cause

Each death is counted once. "/h removed" is n over the 32 seed-hours. "Median" is the median deaths an hour with that group gone.

| Rank | Cause | Deaths | n | /h removed | Median | Rows |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Hurt and out of food: fights or hunts at low health, or starves | 1, 6, 9, 15, 20 | 5 | 0.16 | 0.5 | F-25c4ab, F-25c4ag (once up); F-25c6i3a (Nether, unfed); **F-25c4ea** (new: a food floor before going deep or through) |
| 2 | Escape refused, then a forced fight at low health: "Take cover" placement BLOCKED 2–4 times running and/or back off "No walkable route"; 3 of the 4 at armour 0 | 3, 4, 12, 13 | 4 | 0.125 | 0.5 | F-25c4db3, F-25c4dh8, F-25c4dh8a; new cover-placement row to MODES |
| 2 | A group fight held at low health; a creeper during a hole-up's seal | 7, 10, 14, 17 | 4 | 0.125 | 0.5 | F-25c4dh7, F-25c4dh8 |
| 4 | Respawn spiral: night, armour 0, within 4.4 min / 20 s / 8 s of the last death | 8, 18, 19 | 3 | 0.094 | 0.5 | F-25c4di1 (LOOPS) |
| 4 | Nether fall onto a lava lake, the lava escape's bank then refused | 2, 5, 16 | 3 | 0.094 | 0.5 | F-25c6n5b (reopened with these three), F-25c6l4 |
| 6 | Blaze cover churn, hungry | 11 | 1 | 0.03 | 0.625 | F-25c6i3, F-25c6i3a |

- Any one of groups 1–5 alone brings the median to 0.5. Food and escape together bring it to 0.25; food and the lava falls to 0.375.
- None of the 20 involved a pearl fight (F-25c6k3i): no player reached the pearl stage before dying.

## Method

- Every "<player> died at" line in each console, with its tick (minute = tick / 1200).
- **Dimension:** from the player's portal crossings and respawns, and its hazard lines' dimension.
- **Health:** the nearest fight, alight or "badly hurt" line in the 120 s before the death.
- **Its steps and events:** its own goal lines and its BLOCKED, refused, fight, hazard and lava-escape lines in the 10 s before.

Read by script from the consoles; nothing was replayed.
