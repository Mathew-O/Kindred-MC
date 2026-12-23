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
| Not placed (#854, "Crouched throughout over lava: 185 of 187") | 1 |

Whose a red is was judged by hand, from the files each PR changes and the failure's own words. Of ten trains, six were red, four of them with nothing wrong in them.

## The causes behind the 39

A run can count under two. The rate is the scene's failures over its plays in the same 250 runs, whoever's PR it was.

| Runs | Cause | Rate | Row |
|---|---|---|---|
| 7 | Blazewall, behind the fortress wall | 10 of 160 | F-22c160 |
| 5 | Ground kept past its recorded Nether span, several scenes | | F-22c151a, on main since train 58 |
| 3 | Obsidian pickup, "the step asked for and not taken" | 4 of 154, three scenes | F-22c118a, on main since train 62 |
| 3 | Bring, the librarian late into the boat | 3 of 164 | F-22c156e for one of them |
| 2 | Bring, still in its cell the morning after | 2 of 164 | F-22c172 for one of them |
| 2 | Hungry crossing, an animal up its stair | 2 of 160 | F-25c6j2a |
| 2 | Replay `echo-73670` | 2 in about 500 | |
| 2 | Blaze spawner, one stuck spell | 2 of 153 | F-25c6k3k, on main since train 56 |

The other 21 causes were seen in one run each. The first five alone account for 15 of the 39 runs, so mending the worst few does not end it.

## What the bars let in

A case that fails 1 time in 20 passes 19 or more of 20 about 3 times in 4, and 40 of 40 about 1 time in 8. One that fails 1 in 40 passes 40 of 40 about 1 time in 3.
So 40 of 40 keeps out most of the worst, and the count after 50 CI runs is there for the rest.
