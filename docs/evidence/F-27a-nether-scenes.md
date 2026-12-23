# F-27a — e40c12's 16 Nether deaths as corpus scenes, and five kinds of death named

Date: 2026-12-23
Agent / branch: Claude (RUNNER 2), claude/e40c12-nether-scenes-1222, at the lead's word
Build: main `262cc554` (train 60) with the 16 scene files and no code (`ec3e0422`), run 51193824499, three whole-corpus runs

**These are STAGED scenes:** each is played from a kept moment of an earned game, seconds before a death. None is earned progress.

## The scenes

Every Nether death with a replay in e40c12's first four seeds (main `6927f5d8`): 101 three, 202 five, 303 eight. The corpus had almost none there.

**What was put back by hand, from the consoles only,** since these were recorded before F-27a13 kept a player's portals:

- **14 have their portals:** the Overworld portal the player walked into, and the Nether portal the console names. For 202 Sol and 303 Kindred it is
  named only for the teammate who used the same Overworld portal.
- **The same 14 have the fortress the player last said it saw,** always from a line before the death. Without it a scene recorded in "Blaze rods" could play as
  "Fortress".
- **101 Kindred 64983 and 303 Sol 106935 are as recorded.** No line names their Nether portal, only the spot they came out on.

## How they play on main, three runs

| Scene | Recorded death | Deaths in 3 | Died by | Goal lines in "End:", runs 1, 2, 3 |
| --- | --- | --- | --- | --- |
| 101 Echo 220495 | lava | 3 | lava | 2 of 2, 2 of 2, 3 of 3 |
| 202 Kindred 212013 | hoglin | 3 | piglin 2, hoglin 1 | 6 of 7, 8 of 8, 5 of 6 |
| 202 Kindred 236651 | piglin | 3 | piglin | **0 of 6, 0 of 3, 0 of 3** |
| 202 Kindred 265419 | piglin | 3 | burning 2, a fall by a piglin 1 | 10 of 10, 15 of 15, 28 of 28 |
| 202 Sol 243424 | hoglin | 3 | hoglin | **0 of 3, 0 of 4, 0 of 4** |
| 303 Echo 102155 | burning | 3 | burning | 3 of 3, 3 of 3, 4 of 4 |
| 303 Sol 106935 | lava | 3 | lava | 2 of 2 in each, as "Fortress" |
| 303 Echo 186308 | blaze | 2 | blaze | 7 of 7, 8 of 8, 7 of 7 |
| 101 Kindred 64983 | magma cube | 1 | magma cube | 83 of 83, 90 of 90, 9 of 9 |
| 202 Sol 216492 | piglin | 1 | piglin | 28 of 34, 85 of 86, **0 of 6** |
| 303 Echo 249134 | piglin | 1 | piglin | 117 of 118, 71 of 72, 101 of 102 |
| 303 Kindred 236979 | piglin | 1 | lava | 106 of 107, 100 of 101, 4 of 5 |
| 101 Echo 247183 | magma cube | 0 | | 143 of 143, 24 of 24, 115 of 115 |
| 303 Echo 156135 | wither skeleton | 0 | | 32 of 33, 40 of 40, 39 of 40 |
| 303 Echo 226916 | wither skeleton | 0 | | 43 of 43, 69 of 69, 30 of 30 |
| 303 Echo 269895 | withered | 0 | | 69 of 69, 71 of 71, 65 of 65 |

**Three play as something other than "End:", and it is not a lost memory.** 202 Kindred 236651 and 202 Sol 243424 play as "Iron" in every run, 202 Sol 216492 in the
run it died. In the first two the log of run 1 has the portals and fortress put back. They start under attack, are given only defence or a drop, and die within seconds, before any
step of the End's plan is asked for. 303 Sol 106935 plays as "Fortress" and not the "Blaze rods" it was recorded in, being one of the two left as they were.

**What each can show.** The seven that die every time can show a fix that works. The four that never die can only show harm. All 16 are kept, at the lead's word.

## Five kinds named in the counter

**These five names and their caps were used by no gate (2026-12-23).** The 16 scenes reach main in the same train as the paired gate ([F-27a12](F-27a12.md)), which reads no caps, so every gate with them is a paired
one. Its kinds stand in `death_count.py`: piglin, hoglin and magma cube as here; a blaze's deaths and burning are both `fire`; the zombified piglin, the wither skeleton and water have names of their own. Nor does
`baseline.json` need writing again for these scenes: only the old rule reads it. What follows is kept as it was measured.

`tools/corpus/death_count.py` put piglins, hoglins, blazes, magma cubes and burning in "other". With these scenes "other" would have gone from 4 at worst to 11. The five are named after every older
kind, so none of those can lose a death to them, and the mobs come before the fire.

**Checked on nine runs of main** (51054637434, 51079454790 and 51193824499, three each), the old script against the new: with the five added back to "other", every
older kind is the same in every run. Still "other": husks, phantoms and one enderman. A zombified piglin would count as
"piglin": "zombie" is not in its name. **None of the five occurs in the 472 older scenes.**

## Their caps

By the rule of the others: the worst of the runs there are, lava by its three-run mean. **They rest on three runs,** so they are looser grounds than the rest.

| Kind | The 16 scenes, runs 1, 2, 3 | Cap |
| --- | --- | --- |
| piglin | 2, 3, 3 | 3 |
| hoglin | 1, 1, 2 | 2 |
| blaze | 1, 1, 0 | 1 |
| magma cube | 0, 0, 1 | 1 |
| burning | 2, 2, 1 | 2 |
| lava, mean | 2, 2, 3 (2.33) | 7.67 and 2.33: **10.0** for a branch with the scenes in it |

The older kinds' caps are in [F-27a10](F-27a10.md) and do not change: none of the 16 died by one of them.

## Flagged scenes until `baseline.json` is written again (the lead, 2026-12-23)

`tools/corpus/baseline.json` is from `9dfe82cf`, older than trains 57 to 60, and a gate's own report flags against it. It will be written from run 51193824499, these 16 scenes
included, once six scenes that pass in it and failed two or more of that run's three are settled. Until then, for a gate on `262cc554` or later:

- **its flagged scenes are compared with run 51193824499 by hand;**
- **a scene that passed all three of that run's and fails two or more of the branch's three is flagged too,** though the old file does not flag it. Both come from
  `python3 -I tools/corpus/report.py results-1.xml results-2.xml results-3.xml --baseline NEW`, where NEW is the `baseline.json` in that run's artifact
  `corpus-report-51193824499-1`. **A branch without these 16 scenes gets four of them flagged for not being there:** leave out every `e40c12-6927f5d-…` it names;
- **the six are in no verdict:** `e40a17-7bc5b42-505-sol-66039`, `e40a20-79a9aad-606-echo-70440`, `e40a20-79a9aad-8675309-kindred-34442`,
  `e40c1-eed2dc5-8675309-echo-87200`, `f29e-on-101-sol-88809` and `factions-e40a16seeds-b7b4bec-707-kindred-90496`.
