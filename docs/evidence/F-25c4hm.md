# F-25c4hm: a tree it has reached, left uncut

Claude (LOOPS), 2026-12-27, at the lead's word; from F-25c4gs's second count. A read, no code.
Games: the thirty of e40c16 (arm A 52068583141, arm B 52070287297) and e40c17 (52113845892). Script: `F-25c4hm-scripts/trees_left.py`.

**A player after logs stood at a tree it knew 1,236 times: it cut there 797 times, a teammate had been first 17 times, and 422 times it left the tree uncut.** The one rule that can be shown behind such a leaving is that the logs hang out of reach. By the letter it meets the lead's mark for an outline (8 players and 40 minutes): 11 players, 287 minutes till the next log. **But only 81 of those minutes are spent on wood at all, 72 of them in one seed.** And the bigger part, seed 31102026, no line explains.

A visit: its goal is about logs, and it is within 5 blocks across of a log it knows, the log 3 below to 8 above its feet. It ends 8 across from all of them. Known: named by its own lines, and since then not cut by anyone nor forgotten. "Till its next log" runs to a log, a death or the game's end, other work in between included, each player's overlaps once.

## 1. How often it leaves, and what follows

| | Visits | Players | Minutes till its next log | On the stuck clock meanwhile | Died first |
| --- | --- | --- | --- | --- | --- |
| Cut a log there | 797 | 90 | | | |
| **Left it uncut** | **422** | **81** | **2,294** | **18 players** | **50** |
| The same with F-25c4gz's climbs off | 341 | 72 | 1,934 | 15 | 42 |

222 of the 422 were still after logs as they left, and 103 of those had one within 1,200 ticks. With none for 1,200 ticks: 119 visits, 36 players; with F-25c4gz's off 104 and 31.

## 2. What sent it away

| | Visits | Players |
| --- | --- | --- |
| Still after logs, off to another tree or to look, no reason said | 107 | 50 |
| Called off for food | 82 | 44 |
| Climbed for the surface from there, no reason said | 58 | 27 |
| Called off by a mob, or hurt | 36 | 21 |
| No walk to it found | 28 | 24 |
| Every log it knew there more than 5 over its feet | 25 | 17 |
| Called off for another step, water or lava, night, its bag, a craft, "try elsewhere" | 72 | |
| The game's own line named the rule: stranded 2, above its trunk reach 2, built in 1 | 5 | |
| Died there, the game's end, deep water, a teammate at that block | 9 | |

**Many of those with no reason are crowns.** In 71 visits with no log for 1,200 ticks after, the lowest log hung 4 or more over the player's feet; in 59 of the 71 the trunk below it had been cut before, by itself or a teammate. They are 39 trees, 16 of them come to more than once.

| Lowest known log over its feet | Visits it cut there | Left, still after logs | Of them no log within 1,200 ticks |
| --- | --- | --- | --- |
| 2 or less | 471 | 89 | 37 |
| 3 | 58 | 19 | 11 |
| 4 | 71 | 24 | 14 |
| 5 | 43 | 30 | 20 |
| 6 or more | 104 | 55 | 35 |

**What the code says of such a crown.** The gather takes a log only at most 5 over the player's feet, with ground at most 5 under it (`TRUNK_REACH`, `trunkFoot`); it never puts blocks under itself to reach one. But `treesInView` still takes the crown for a tree and walks to it, gives it up there, and sees the next.

**What the games' own lines say.** "Its gather found no logs", with the rule for each log near, came 43 times in the thirty games. "Above its trunk reach" is in 31 of them, for 22 players, and the commonest rule in 23; "stranded" in 13.

## 3. How much of it is that one rule

Left, still after logs, no log within 1,200 ticks, F-25c4gz's off:

| | Visits | Players | Minutes till its next log | **Of them with a goal about wood** | Seeds |
| --- | --- | --- | --- | --- | --- |
| All | 104 | 31 | 1,221 | **498** | 31102026: 295, 101: 180, all others 23 |
| **Lowest log 6 or more up, the trunk below cut: out of reach for certain** | **28** | **11** | **287** | **81** | 101: 72, 707: 8, 505: 1 |
| Lowest log 4 or 5 up: out of reach, or some other rule | 30 | 19 | 650 | 320 | 31102026: 270, 101: 44 |
| Under 4 up: some other rule, or a log it knew that is gone | 43 | 17 | 660 | 278 | 101: 137, 31102026: 133 |

The three lower lines share minutes, so they don't add up to the first.

- **475 of the 498 minutes are two worlds with few trees.** There the players go round the same crowns; elsewhere the next tree is near and it costs nothing.
- **In 31102026 the rule isn't known.** Its trees hang 3 to 5 up, where the gather could take them, and none of the games' lines there names a rule.

**404 Echo at Y -54** (arm A, tick 108,543): its walk to the log ended 4 blocks from it, and in the same second it began to climb. No line says why.

## What follows

**No outline yet; the log line first, F-25c4hm1 (the lead's word, 2026-12-27).** Marks for afterwards, over e40c18's ten games and only for the minutes with a goal about wood: one rule behind at least half of them is an outline.

**If it is reach,** the mend is what a person does: a block under its feet, twice, and the crown is in reach (`native_pillar` is there), then down again the same way. With no block to put down, that crown is no tree to walk to.

## F-25c4hm1: it says why it leaves a tree uncut (log only)

After wood a player turns from a tree it stands at, or from one its walk ended short of, with none of it cut: "F-25c4hm1: ... leaves a tree uncut: 3 log(s) known there, the lowest 6 over its feet, no trunk under it: 6 open, 0 leaves, then grass_block; nearest: ... above its trunk reach; ...; blocks in its bag 5; next: Explore north for logs; now: ...".

- **When:** the step it is given is for logs or trees, and is another than the last or goes elsewhere, not a cut. A climb's steps are one step. Only then are its known logs looked through, never each tick.
- **Which tree:** logs it knows within 5 across, 3 below to 8 above its feet, as in the count above. With none there, the tree it was walking to, if that walk ended in the last 40 ticks or the tree was given up, and it is within 32.
- **Once a tree** (four blocks by four), and at most once in 1,200 ticks a player. A tree told of is not told of again, though the rule may be another the next time.
- **No line** if it cut a log within 8 blocks of there in the last 600 ticks, if its next step goes to that same tree, or if it walks to another log first while one of these is free to take.
- **The rule** is `keptOut`'s, the first of the gather's that keeps a log out; "held until it is up" is F-25c4cr3's hold, which `keptOut` doesn't name. "Usable" in the line means that no rule of the gather kept it out: the step came from somewhere else.
- **"No trunk under it"** is what is there now. Whether it was cut or grew so the line doesn't say.
- **No decision reads it,** so no count and no gate, by the lead's word. When: `TreeLeft` (core, `TreeLeftTest`). The line: `PortalRunCampaign.treeLeftSaid`.

**Not told:** a tree left for food, a mob or the night (190 of the 422), as it is no rule of the gather that sends it away.

**Cases** (`NativeTreeLeftGameTests`, STAGED: a pen of bedrock thirteen across, open to the sky)

| Case | Asks |
| --- | --- |
| A crown: three logs, the lowest six up, nothing under them | the line once in 1,500 ticks more, with "above its trunk reach", its height, the trunk gone, five blocks in its bag |
| A trunk of five from the ground | it cuts it, no line |

Both, with `NativeCoveredWalkGameTests`, `NativeKnownLogsKeptOutGameTests` and `NativeLogsKeptOutGameTests`: 6 of 6 tests in each of three rounds, on main `2ba6daad4`. In the older classes the line came too, with their own staged reasons: "set aside" by the tree the fixture set aside, "built in" by the trunks with planks set against them, once with "given up 25 off".

## The line's first two batches, read (2026-12-28)

Claude (LOOPS), at the lead's word; no code. e40c18 (b81e971b4, run 52176815722) and e40c19 (3ffc8587d, run 52234822854), ten whole games each. Script: `F-25c4hm-scripts/left_lines.py`.

**In short: no one rule stands behind half of the minutes on wood that follow a tree left uncut; the largest has 39% and 36%. The two that say "hangs too high" have 66% and 71% together. Their minutes lie in three games of ten, then two, and what a mend could reach is about two of ten games a batch, each time the worlds with few trees. I would build nothing.**

**The lead, 2026-12-28: closed, not met.** The two "hangs too high" rules were named apart before the read and need different steps to mend, so they count as two. It opens again when 15 or more official stuck minutes in ten full games lie on a tree that hangs too high.

Counted: from a line to the player's next log, its death or the game's end, only while its goal is about logs or trees; with several lines each minute goes to the latest.

| The rule its line names | e40c18: lines | min | share | games with 5+ min | e40c19: lines | min | share | games with 5+ min |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Over 5 above its feet | 55 | 94.4 | **39%** | 31102026: 42, 404: 27 | 37 | 45.2 | 35% | 101: 30 |
| No ground within 5 under it | 13 | 66.4 | 27% | 202: 44, 31102026: 20 | 20 | 47.0 | **36%** | 31102026: 36 |
| Gone: no longer a log | 13 | 72.2 | 30% | 31102026: 48, 303: 23 | 12 | 13.1 | 10% | none |
| Tried before: no way to it, or its cut failed | 9 | 3.8 | 2% | none | 9 | 12.2 | 9% | 101: 10 |
| Built in | 1 | 0.2 | 0% | none | 6 | 9.6 | 7% | 404: 9 |
| Stranded, held till it is up, no landing, dangerous | 17 | 4.9 | 2% | none | 4 | 2.6 | 2% | none |
| **All** | 108 | 241.9 | | 5 games | 88 | 129.6 | | 6 games |
| Both "hangs too high" together | 68 | 160.7 | 66% | 31102026, 202, 404 | 57 | 92.1 | 71% | 31102026, 101 |

**Where those minutes go**

| | e40c18 | e40c19 |
| --- | --- | --- |
| All, as above | 241.9 | 129.6 |
| Less nights waited out with wood as the goal | 169.5 | 129.6 |
| Of those, in steps begun within 48 blocks across of the tree | 60.4 | 47.5 |
| ... and not climbing for the surface | 24.1 | 25.3 |
| ... games with 5 or more of them | none | 101: 8.2 |

- **Most of it is far from the tree:** climbing by hand out of a deep mine (202 Kindred 37, 101 Sol 23), looking for trees in a land with few (all of 31102026), nights.
- **404 Echo's 25 minutes in e40c18 are no crown.** It stood at Y 55 below a whole tree on higher ground and dug up by hand toward the surface with 333 blocks in its bag. That is F-25c4hg's matter.

**Far off isn't free, though: a tree cut there might have ended the dry spell.** So the most a mend for hanging crowns could give, as if each crown left (nothing under its lowest log) had ended it:

| | e40c18 | e40c19 |
| --- | --- | --- |
| All that follows a crown left | 81 | 79 |
| ... with two blocks in its bag to stand on | 9 | 40 |
| ... with three logs of it known, what a table and a pickaxe take | 12 | 4 |
| Games with 5 or more | 31102026: 60, 202: 10 | 31102026: 36, 101: 34 |

- **At the very most eight minutes a game, and some 70 of the 80 in two games of ten.** Those players mostly had an empty bag and knew of one log there.
- **How much the line misses:** the older count (`trees_left.py`) finds 23 trees left in e40c18 with no log for 1,200 ticks after; 15 have a line. After the other eight 67 minutes on wood follow, 64 of them in 31102026's same dry spells.
- **Since F-22c215's second step (in e40c19 only) logs are known by sight alone.** Lines went from 108 to 88. Whether that is the reason can't be told from them.

## Limits

- Places are known only where a line gives one, so a pass by a tree can be missed or a visit cut in two.
- "Lowest over its feet" takes the lowest place it stood in the visit, on a slope not always under the tree.
- The recordings hold the ground of 1 of the 71 visits looked for, so no crown was seen, only worked out from the cuts.
