# Scoreboard

<!-- Written by tools/eval/scoreboard.py from docs/scoreboard.json. Do not edit by hand. -->

How well players do, in two kinds of play. Each panel is its newest full batch, not today's main unless the build says so.

## Goal play (E-40): three players, told to beat the dragon

Build `4f8f7c9a2`, [run 52355177573](https://github.com/Mathew-O/Kindred-MC/actions/runs/52355177573) of 2026-12-28. 10 worlds, 3 players each, 4 game hours. Seeds: 101, 202, 303, 404, 505, 606, 707, 8675309, 20261030, 31102026.

| Measure, per world | Mean or count | Median | Interval | Worlds | Bar |
| --- | --- | --- | --- | --- | --- |
| Deaths, the team | 6.8 | 6.5 | 5 to 9 (97%) | 10 |  |
| **Deaths, one player** | 2.3 | 2.2 | 1.7 to 3 (97%) | 10 |  |
| Deaths a game hour, the team | 1.7 | 1.6 | 1.2 to 2.2 (97%) | 10 | median 0.5 or less |
| Minutes stuck, the team (all four columns) | 77.2 min | 60.1 min | 31.2 min to 131.2 min (97%) | 10 | see below |
| **Minutes stuck, one player** (all four columns) | 25.7 min | 20.0 min | 10.4 min to 43.7 min (97%) | 10 |  |
| Worlds under 24 minutes stuck | 0 of 10 | | 0% to 28% (95%) | 10 | 7 of 10 |
| First iron pickaxe | 21.9 min | 20.9 min | 18.2 min to 27.9 min (97%) | 10 | median under 30 min |
| Worlds with a portal lit | 10 of 10 | | 72% to 100% (95%) | 10 | 7 of 10 |
| Worlds with the dragon killed | 0 of 10 | | 0% to 28% (95%) | 10 |  |

**Two advantages over a person.** Every score up to and including e40c22 was earned with them: furnaces and chests used through walls (E-75a), and full-strength hits straight after digging or placing (E-75b). Both are being removed. Later batches are not comparable with these on fights or cooking without saying so.

**One player** is the team's figure shared out over the players of its world, so it is one player in a team of 3. What one does alone is not measured here ([why it matters](evidence/F-26f-same-build.md#one-player-or-three)).

**Two stuck figures, never mixed.** *All four columns*, the one in this table: 772 minutes in the 10 games, 10.7% of 7,200 player-minutes. *The official clock alone*, used by pages that read a batch step by step: 740. The other 32 are minutes that clock does not count.

**Instant repeats** (a step that ends as it begins, asked for again at once; never added to the stuck minutes): 0 of 432,000 player-seconds in the 10 games, counted from 30 seconds a step, so 0 means under that, not never. What took e40c22's stuck time: [Simulation's read](evidence/eval/e40c22-lost-time.md).

## Open play (E-73): one player, no goal given

Build `110e5c7b3`, [run 53249737292](https://github.com/Mathew-O/Kindred-MC/actions/runs/53249737292) of 2027-01-02. 5 worlds, 1 player each, 4 game hours. Seeds: 191539772, 454770730, 1227042752, 1276493056, 1499433365.

| Measure, per world | Mean or count | Median | Interval | Worlds | Bar |
| --- | --- | --- | --- | --- | --- |
| Worlds with any project noted | 0 of 5 | | 0% to 43% (95%) | 5 | none set |
| Time with a skill running | 5.6% | 3.2% | 0.4% to 15.1% (93%) | 5 | none set |
| Different steps finished | 3.2 | 3 | 2 to 4 (93%) | 5 | none set |
| Deaths | 93 | 46 | 4 to 266 (93%) | 5 | none set |

## Hand-overs: did the piece arrive?

From the archive's earned games, all builds together (42 games with a hand-over, 19 builds), read 2027-01-02. Staged starts are left out.

| Measure | Count | Share | Interval |
| --- | --- | --- | --- |
| **Seen to reach the teammate** | 48 of 87 | 55% | 43% to 67% (95%, by whole games) |
| Seen not to | 33 of 87 | 38% | |
| Not known | 6 of 87 | 7% | |

In these builds "handed over" meant tossed. This is the number the repair of F-25c4ij has to move; games after it are counted apart.

## Targets

None is set. Retired ones stay as history.

| Target | Proposed 2027-01-02 | Now |
| --- | --- | --- |
| Goal play, by 9 January: deaths a game, the team | 5.5 | retired as a pass mark 2027-01-02 (Engineering and ChatGPT): one batch of ten worlds cannot show it ([why](evidence/F-26f-same-build.md)). e40c22: median 6.5, interval 5 to 9 |
| Goal play, by 9 January: minutes stuck a game, the team | 60 | retired as a pass mark 2027-01-02 (the same): one batch of ten worlds cannot show it ([why](evidence/F-26f-same-build.md)). e40c22: median 60, interval 31 to 131 |
| Goal play, by 16 January: deaths a game, the team | 4.5 | retired as a pass mark 2027-01-02 (the same): one batch of ten worlds cannot show it ([why](evidence/F-26f-same-build.md)). e40c22: median 6.5, interval 5 to 9 |
| Goal play, by 16 January: minutes stuck a game, the team | 45 | retired as a pass mark 2027-01-02 (the same): one batch of ten worlds cannot show it ([why](evidence/F-26f-same-build.md)). e40c22: median 60, interval 31 to 131 |

## Not measurable yet

| Measure | Value |
| --- | --- |
| Diversity of what it chooses to do | not measurable yet: needs a record of each choice with its options and source; today a finished step names only the code that offered it |
| Persistence with a project | not measurable yet: needs each project's start, interruption, resumption and end, under one project id |
| Adaptation to an obstacle or a changed place | not measurable yet: needs what the player observed and which options it had when it changed plan |
| Social initiative | not measurable yet: needs open play with two or more players, and who began each exchange, unprompted |
| Creativity in what it builds | not measurable yet: needs each finished structure with its site, its materials and whether it was copied, selected, changed or composed |
| Whether memory changes what it does | not measurable yet: needs copies of one saved world with the memory kept and cleared. Games on this page start fresh and never restart, so the recall of places after a restart plays no part in them |
| Learning carried to a new situation | not measurable yet: needs what it learned in one world tried in unfamiliar ones, against a player without it |

## How to read it

- **One world is one sample.** The interval for a median runs between two of the worlds' own values and its exact chance of holding the median is in brackets; for a count it is Wilson's. With five or ten worlds both are wide.
- **E-40's ten worlds are the same ones each batch** and have been worked on, so its figures describe those worlds, not new ones. E-73's are five development worlds.
- **One batch of ten worlds shows only a large change:** by [the estimate](evidence/F-26f-same-build.md), about 3 to 4 deaths a game. A smaller move from one batch to the next is not evidence of anything.
- The two panels are different experiments. Do not compare a figure across them.
- Minutes stuck add the three players' time and all four stuck columns of `tools/eval/unclocked_stays.py`. Stuck time is not measured in open play: its clock runs only under a goal.
- A skill running is not the same as useful activity: waiting while hurt counts as one.
- "Project noted" means the runtime wrote a base, build, ranch, field or horse line. No line is no note, not proof that nothing was tried.

To refresh: unpack a batch's seed artifacts and run `tools/eval/scoreboard.py read` (its header has the commands).
