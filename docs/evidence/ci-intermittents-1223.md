# What the intermittent scenes cost CI, 2026-12-22 to 2026-12-23

Date: 2026-12-23
Agent / branch: Claude (CI GREEN), `claude/ci-green-1223-case-bar`, at the lead's word
Status: a count; the rule that came of it is in [the evidence README](README.md)

## The count

The latest 250 finished `build.yml` runs, 2026-12-22 12:37 to 2026-12-23 05:32 UTC, read from their results files. 147 of them have results from all five gametest
shards; the others were cancelled early or needed no games. A run counts once, its re-run with it.

| | Runs |
|---|---|
| With results from all five shards | 147 |
| Red in a shard | 44 |
| Red only for scenes the PR can't have touched | **39 (27%)** |
| Red for the PR's own scenes (#905's recipe guard, the bridge-halt PR's fixture reach, trains 56 and 59) | 4 |
| Not placed (#854, "Crouched throughout over lava: 185 of 187"), since filed as F-22c173 | 1 |

Whose a red is was judged by hand, from the files each PR changes and the failure's own words. Of ten trains, six were red, four of them with nothing wrong in them.

## The causes behind the 39

A run can count under two. The rate is the scene's failures over its plays in the same 250 runs, whoever's PR it was.

| Runs | Cause | Rate | Row |
|---|---|---|---|
| 7 | Blazewall, behind the fortress wall | 10 of 160 | F-22c160 |
| 5 | Ground kept past its recorded Nether span, several scenes | | F-22c151a, on main since train 58 |
| 3 | Obsidian pickup, "the step asked for and not taken" | 4 of 154, three scenes | F-22c118a, on main since train 62 |
| 3 | Bring, the librarian late into the boat | 3 of 164 | F-22c156c for two, on main since train 62; F-22c156e for the third, in train 64 |
| 2 | Bring, still in its cell the morning after | 2 of 164 | F-22c172 for one; F-22c156d for the other, on main since train 62 |
| 2 | Hungry crossing, an animal up its stair | 2 of 160 | F-25c6j2a |
| 2 | Replay `echo-73670` | 2 in about 500 | |
| 2 | Blaze spawner, one stuck spell | 2 of 153 | F-25c6k3k, on main since train 56 |

The other 21 causes were seen in one run each. The first five alone account for 15 of the 39 runs, so mending the worst few does not end it.

## The Bring failures, read side by side

Nine failures of six Bring cases, in eight of the 39 runs and one run cancelled early. Each scene's own steps were read from its job's log. They are in three groups, and each failure has its page already, so no new row is
filed:
- **Five on the lake, the librarian strolling:** two rowed across with no line along the bank past its boat (F-22c156c), one whose boat ran on along the bank
  (F-22c156e), one standing in the water where no boat could be put down (F-22c156d), one whose line back wanted more bridge than Hal had blocks (F-22c172).
- **Three in the cell, at the end:** a rail left on its floor, unreached (F-22c64's page, not mended); Hal up on the bed with its way out held shut by the librarian
  (F-22c82's first limit, not mended); the cart's item in the boat's box (F-22c132).
- **One at the start:** the rails' iron made into a pickaxe (F-22c169).

So the lake is what they share, and its four causes are mended once train 64 and F-22c172 are on main. The two not mended were seen once each in these runs.

## What the bars let in

A case that fails 1 time in 20 passes 19 or more of 20 about 3 times in 4, and 40 of 40 about 1 time in 8. One that fails 1 in 40 passes 40 of 40 about 1 time in 3.
One that fails 1 in 50 passes 40 of 40 almost half the time. So 40 of 40 keeps out most of the worst, and the count after 50 CI runs is there for the rest.
