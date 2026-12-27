# Probe card: e40c15 (filled in 2026-12-27, before the batch starts)

**Read 2026-12-27: not passed.** The stuck bar and the deaths bar are missed. [The read](notes.md).

Written by Claude (RUNNER 2), 2026-12-23, at the lead's word, before the build exists. **The lead has read it and fixed the marks and both rules (2026-12-23).** It was filled in with
the build, and pushed, on 2026-12-27, before the batch started. No mark moves once it plays. Before that, two marks and the
start rule were set again on 2026-12-23 (F-25c6k24 from "if it is there" to required the last of them), at the lead's word: 89 of 505 Sol's minutes were in a pool, not over the flooded cave (LOOPS), so 142 became 98 and 57 became 102.

| | |
| --- | --- |
| Build | **main `2dd9f28854636bb8c5f8e27064fc2cde0a0780af`** (train 77, #1057), by the lead's word of 2026-12-27. It takes the place of main-t77: one batch, not two.<br>**The start rule is met, each checked by its head being in that commit:** F-25c4ew (#898), F-25c6k22 and k23 (#908), F-25c6k24, k24a, k24b, k20 (#936), F-25c6n11a (#961), F-25c6k3m (#888), #960, #955, #963, #943, F-25c6k24d (#965), E-40u with F-22c185 (#969), the water changes F-25c4eo, ep, et, eu (#929), F-35c2 with F-35c3 (#1053).<br>**Not in it:** F-25c6k25 (#994, open), F-25c4es (no code), F-25c4dh12 (#794, closed unmerged), E-07e4 (not built), F-25c6k24c (not built), F-25c4gg (in work).<br>**Much more is in it than this card was written for:** all of trains 71 to 77, so a fall in the totals is not these rows' alone.<br>**Why the joint change:** on 707's kept world with F-35c2, Sol passes the corridor every time and is through the portal in none of 6; two dug to its level and turned back for a spare pickaxe (k24b), four were refused at Y 19, "a drop past the step" (CI SPEED's runs, staged). **With the joint change: 6 of 6 through the portal,** below. |
| Compared with | [`e40c14-7e487ea`](../e40c14-7e487ea/notes.md) (main `2803b8ce` and #882), the same ten seeds, scenario and runners |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length | 288,000 ticks each (four game hours; 40 seed-hours in all) |
| Scenario | `goal=dragon; ticks=288000; cap=24` (earned; strategist off, no key) |
| **The numbers it should move** | **stuck minutes, official plus missed: down.** Deaths a game hour: read by the same rule as before |
| Stop rule | none on results: all ten seeds run. **A game cut short, by the server or by its runner, is not a figure:** its record says `complete` false or fewer than 288,000 ticks. It is in no sum, no median and no count, and is re-run whole on the same build. No seed is read before all ten are in, but a hungry crossing that ends starving, or in death at food 6 or less, a rise in deaths by the test, and a stay in water where the swim lifted a player (below), are told at once |

**Every row below can be counted by script, or says where a person must read:** [the dry run on e40c14](dry-run.md), and what the lead settled from it. `read.sh` does it in one go.

## Two rules, set now

Each seed gives one difference, e40c14's less e40c15's; both use [pairtest.py](../e40c11r-97a9e8f/pairtest.py), the exact one-sided signed-rank test.

| | It fell if | e40c14, in the seeds' order above |
| --- | --- | --- |
| **Stuck minutes, official plus missed** (new) | p of 0.05 or less, **and** the median seed falls by at least 24 minutes, the size of the bar itself | 82.1, 153.1, 81.0, 149.1, 28.4, 74.0, 299.0, 102.6, 48.9, 59.1; 1,077 in all |
| **Deaths** (as before) | p of 0.05 or less, **and** the median seed falls by at least 1 death | 7, 8, 5, 6, 2, 11, 7, 14, 14, 12; 86 in all |

- Anything short of that is "not shown", not "no change". A rise by the same test is told to the lead at once.
- **Why both halves for stuck:** batches move a lot by themselves. By this test e40c11r to e40c12r had p 0.065 with a median fall of 123 minutes, and e40c13 to e40c14 p 0.053
  with 58. Neither would have passed.
- **It says that the total fell, not which change did it.** The table of causes below is for that.

## The exit table

| Bar | e40c13 | e40c14 |
| --- | --- | --- |
| First iron pickaxe, median under 30 min | 21.9 | 23.9 |
| Portal lit, 7 of 10 seeds | 10 | 10 |
| **Stuck under 10% (24 minutes) on 7 of 10 seeds** (e40c13 and e40c14 here on official plus missed; e40c15 on the four columns below) | 0; 1,777 min | 0; 1,077 min |
| Deaths a game hour, median 0.5 or less | 1.5 | 1.875 |

**The stuck bar is judged on four columns together: official, missed, the time in a circle that is in neither, and the time held in one place under steps the bot's stuck clock skips** (the lead, 2026-12-26, before any e40c15 game; not changed after the first one). Under 24 minutes a game on 7 of 10 seeds, as before. A minute counts in one column only.

- **The circles** are LOOPS's (`circles.py`, #990, F-25c4fm).
- **The fourth is REFACTOR's** (`tools/eval/unclocked_stays.py`, #1020; the rule in full, with every stay, in `stuck-by-change/clock-not-running.md` there). A player keeps within 8 blocks of where it began, without dying, and spends three minutes or more under such steps. "Wait for daylight" and the first six minutes of digging by hand in a stay are left out. The six: eight blocks of stair up through deepslate by bare hand took 7,420 ticks, 6.2 minutes, in three staged plays of three; the rule takes six and never more.

| A game | Official | Missed | Circles in neither | Clock not running | Together | Under 24 | *Waiting for daylight* | *By hand, all of it* |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| e40c14 | 101.1 | 6.7 | 10.8 | 10.2 | **128.7** | 0 of 10 | 78 | 82 |
| main-t72c | 54.7 | 25.1 | 6.0 | 18.1 | **103.8** | 0 of 10 | 104 | 72 |

The last two are told, not judged. So are two more by COMMS (`waits.py`, F-25c6k36), as that change may turn some of today's to-and-fro into waiting: compare them only by that script.

| | e40c14 | main-t72c |
| --- | --- | --- |
| Minutes a player night on "Wait for daylight" | 2.50 | 2.51 |
| Nights with six turns or more between the night's dig and another errand | 39 of 136 | 27 of 122 |

**The readers' commits, set before the cut** (the lead, 2026-12-26). `read.sh` is run with both, and reports a failure without them:

- `KINDRED_EVAL_TOOLS`: a checkout of #1020 at `867c1e88166b1670f966e57eadd2726793955d04`. The fourth column is its `tools/eval/unclocked_stays.py`. #1020 lands together with this card afterwards.
  Its head has since moved to `7eeb92a3aeeff309e1482f24c4f0ce92ed047f9e` (checked 2026-12-27). Everything between the two is pages: nothing under `tools/eval` differs, so the figures here stand and either commit reads the same.
- `KINDRED_WAITS`: `docs/evidence/F-25c6k36-scripts/waits.py` at `5258711f7043166721bf2d3a7c2899bf84b0861d`. Told, not judged.

If either commit changes before the cut, it is changed here, with e40c14 and main-t72c read again by it.

The two rules above against e40c14 (p, and the median seed's fall) stay as they were set, on official plus missed.

The official figure adds the three players' stuck minutes over one game's 240 minutes. **It can pass 100%, and is not a share of the players' time.**

**F-25c4es stays out of this build (the lead, 2026-12-23),** so both stuck figures are counted as e40c14's were.

**707's shaft with the joint change (CI SPEED, 2026-12-23): 6 of 6 through the portal in 24,000 ticks;** its rule was 4 of 6 or more, so it is met. Crossed at ticks 12,719, 14,361, 17,086, 15,045, 13,904 and 15,111.
- **The build is `375d9a5f`,** #936's, #929's and F-35c2's changes together. It is not #936's final head, which has moved on since; the newer build's runs are below.
- A staged start at the shaft, not a whole playthrough. The bar was the portal alone: two of the six died in the Nether after it, 590 ticks on (lava, a ghast about) and 825 (burned).
- **The headway clock (F-25c6k6a) ran out in none of the six, but in 8 of 10 runs of 12,000 ticks on the same jar.** That is not explained, so these six do not clear it.
- Consoles: `claude/corpus-data-707-shaft-1223`, `707-shaft/consoles/all3L1` to `L6`.

**The same start on a newer build (CI SPEED, 2026-12-23): 10 of 11 through the portal in 24,000 ticks.** Twenty were planned, with a bar for twenty; the lead ended the set at eleven, so that bar is neither met nor missed.
- **The build is `bf6a3826`:** main with train 68, #929 at `e5cb76f1`, #936 at `8b621570` and F-35c2 at `e23bb58b`. The last three were not on main when the runs were played.
- **The one that did not cross** (longR1) was stuck for good in a pit over the portal from about tick 9,257: F-25c6k24d.
- **A fault in all ten that crossed:** Sol steps to and fro beside the portal for some 650 ticks before it goes anywhere: F-25c6n11a (NETHER LAVA).
- **None of the ten died early in lava, and that says nothing about the shore** where two of the first six died: none of the ten passed near it. The ten more, with both faults mended, are below.
- Staged, from the shaft's top, as the six were. Page: `707-shaft/README.md` on the same data branch.

**The same start again with both mends in (CI SPEED, 2026-12-23): 7 of 10 through the portal in 24,000 ticks,** at 13,019 to 15,277.
- **The build is `0eb66e5a5`:** main with train 69, F-35c2's joint head, F-25c6n11a and F-25c6k24d.
- **To and fro at the Nether portal: 0 of 7,** where it was 10 of 10 before F-25c6n11a.
- **Three never crossed.** Two circled about 100 blocks above the portal after their dig met water, one for 3,794 ticks, one for 3,214 and then again to the end. The third was killed by a skeleton on its first dig.
- **F-25c6k24d got one of the two out, late, so that circle can still turn up in this batch.**
- **The shore is still not answered:** nobody came near it.
- Whether e40c15 waits for anything more is the lead's to say.

## Stuck, cause by cause: what each fix should take away

**The marks here were changed on 2026-12-23, before any e40c15 game (the lead).** e40c14's minutes had been cut by hand, seed by seed (`cut14.py`, `causes14.py`), and the marks were half of that. e40c15 will be cut by rule, by
[causes.py](causes.py), so e40c14 was cut by it as well and each mark is half of that figure, rounded down. The old figure and mark stand in brackets. **"If all worked" is the most a fix could do.** A row whose fix is not in the build is counted, not judged. A marker that never comes is "not tried live".

| Cause | e40c14 | If all worked | Mark | Fix | Marker | In the build |
| --- | --- | --- | --- | --- | --- | --- |
| A flooded cave under it, and a climb that refuses its own steps | 190 (196) | 0 | 95 or fewer (98) | F-25c6k24 **and** F-25c6k22/k23 (neither cures it alone) | `(F-25c6k24)`; `F-25c6k22`, `F-25c6k23` | yes, both |
| In deep water, no way to dry ground (505 Sol's pool with it, 89) | 233 (205) | 0 | 116 or fewer (102) | F-25c4eo, ep, and the rest of that build for the pool | `F-25c4eo:`, `F-25c4ep:` | yes |
| No pickaxe, below ground, far from its portal | 103 (96) | 0 | 51 or fewer (48) | #841, F-25c6k16 | `its own way back` … `(F-25c6k16)` | yes, train 64 |
| Gravel round its feet | 85 (88) | 0 | 42 or fewer (44) | #898, F-25c4ew | `Dig its feet out at x, y, z`, in the goal and task lines (16 to 24 times in a whole corpus run with it, never on main) | yes |
| Food wanted in Prepare, no step gives a task | 80 (73) | 0 | 40 or fewer (36) | MODES, slice E | `(F-25c4ej)` on `food floor: … climbs out for its look`, `up at … for its look`, `its climb for a look given up` | yes |
| Hoglins: waited out, or behind cover from a blaze with one after it | 72 (69) | 0 | 36 or fewer (34) | F-25c6p9 (FACTIONS A) | `F-25c6p9: seal from the hoglin ends`, `F-25c6p9: cover held back`; the other two F-25c6p9 lines only tell | yes: the seal alone, its climb was taken out |
| No pickaxe, over its portal | 37 (37) | 0 | 18 or fewer (18) | none named. F-25c6k19 is tests only and changes no play (the lead took it off, 2026-12-23), so this row is counted and not judged unless a fix is named before the start | | |
| By the fortress, nothing to do | 24 (15) | 0, if it is F-25c6n10's case (not checked) | reported, no mark | #876, F-25c6n10 | `below the fortress's deck` | yes |
| Walk home refused | 12 (9) | 0 | reported, no mark | #895, F-25c6i7 | `walks home by legs to its portal` … `(F-25c6i7)`, once a spell, **if the build has F-25c6i8 part A;** with #895 only, `goes home for food to its portal at …, N off` with N over 96 and going down from line to line (MODES) | yes |
| At the portal's level, its ways in spent | 10 (6) | 0 | reported, no mark | #897, F-25c6k18 | `(F-25c6k18)` | yes |
| First dig refused for water | with deep water (6) | 0 | reported, no mark: the script can't tell it from deep water | #896, F-25c6k21 | `(F-25c6k21)` | yes |
| No fix in hand: one-offs and small causes | 232 (278) | 232 | none | | | |
| **All** | **1,077** | 232 | | | | |

- **Read each row against its own seeds too.** Half of these rows are one or two players on one seed, so a row can empty because that player went another way. A mark met
  is not proof the change did it: the marker must have come **at such a place**, and the row says where.
- **232 of the 1,077 minutes have no fix in hand, being built or claimed.** **By seed,** e40c14's minutes and what would be left "if all worked", every fix named above being in the build:

| Seed | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 | All |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| e40c14 | 82 | 153 | 82 | 149 | 28 | 74 | 298 | 102 | 48 | 59 | 1076 |
| Left, if all worked | 23 | 47 | 24 | 50 | 24 | 28 | 23 | 12 | 25 | 12 | 268 |

  By `causes.py`, from windows rounded to 0.1. "No pickaxe, over its portal" has no fix and is left in. **So the most this card's fixes could do leaves 4 of 10 seeds under 24 minutes,** and the bar wants 7, on four columns.

## The other changes: each one's own count

**The mark is half of e40c14's rate, and the marker seen at least once. With fewer than 5 chances here, no mark is judged.**

| Change | The count | e40c14 | Mark | Marker | In the build |
| --- | --- | --- | --- | --- | --- |
| #843, F-25c6k15a | errands for flint or gravel begun with no pickaxe since the start or a death (goal lines) | 363 of 4,106, on nine seeds | 4.4% or fewer | `(F-25c6k15a)` | yes, train 63 |
| Circles on #841's F-25c6k16 (F-25c6k16d) | one player's goal line with "its own way back" at the same cell five times or more within 1,200 ticks (`goal at <x y z>: … its own way back`); every one is listed for the lead. Not the line `its own way back from … to daylight`: that is printed once for a whole circle | not in that build | **0** | the goal line itself; if the build has F-25c6k16d, `its own way back is at its end at … with no open sky over it` | not required: seen in a test only, where the goal began before the light over a new roof was worked out |
| The water changes, by STRONGHOLD's count | minutes on water steps, and how the longest stays began (below) | 232; begun by a climb or a retreat up a fall about 30 (8675309 Kindred 20, 404 Sol 10); lifted by the swim 108 (606 Kindred 66, 8675309 Sol 42) | none set; STRONGHOLD expects the lifted ones nearly gone | `F-25c4eo:`, `F-25c4ep:` | yes |
| **Its own walk, whatever the cause** | Nether deaths by its own walk into lava or over an edge, per visit | 6 in 40, 15% | 7.5% or fewer, judged only if fixes for more than F-25c6n12's case are in | those fixes' own | yes: F-25c6n9, F-25c6n5c, F-25c6n17 and F-25c6n23 beside F-25c6n12, so it is judged |
| F-25c6n12 (NETHER LAVA) | of those, falls down a shaft its walk meant to jump: listed one by one | 1 of the 6 shown to be its case (101 Kindred 268172); three others did not fall on their staged ground | not judged: too few | `(F-25c6n12)` | yes |
| #892, F-25c6n9 | its own looks and stops, by its line | new | counted only: none of the six above is its case | `(F-25c6n9)` | yes |
| #812, F-25c6w1 | Nether deaths to magma cubes, per visit | 7 in 40 | 3 in 40 or fewer (7.5%) | `F-25c6w1` | yes |
| #902, F-25c6k7b | after a death, lives that loaded iron into a furnace and took none of it out (CENSUS 2's [loads.py](loads.py)); beside it, takes of loads | **24 of 31 lives, 77%.** Takes of loads: 8 of 51; lives that gave the chestplate up, as published: 6 of 40 (e40c13: 19 of 21; 4 of 34; 4 of 31) | **38% or fewer** (the lead, 2026-12-23, before any e40c15 game). CENSUS 2 agrees with the count: over both batches none of the 43 lives that took none made a shield, and 8 of the 9 that took some did. It won't reach zero: the change acts only in Prepare, in the Overworld, before a step that spends iron | `smelted taken out before its … (F-25c6k7b)` | on main |
| #901, F-22c169 | iron a teammate was promised and that was spent all the same | not logged before | none: each is listed | `does not make …: … are promised` … `(F-22c169)` | yes |
| E-07e4 | deaths in lava with a hoglin by, by a toss | 404 Sol 93289 and 202 Sol 280354 went into lava with a hoglin on them; no toss is shown | none: each is listed | none | no: not built |
| What a blaze barring the way home costs (F-25c6n14; no fix is built) | game minutes on "keeps its cover: its portal in the blaze's sight or gone" | 51, all 202 Sol (3,080 lines) | none, reported: it says whether the row is worth taking up again (the lead) | the line is the count | |
| **Arriving unfit** (reported, no row yet; the lead, 2026-12-23) | at each player's first crossing: health, food, pieces of armour worn, pickaxes held, and its shield (in hand, in the bag or none; CENSUS 2 counts it: 10 of the 16 players blazes have killed so far carried one, none recorded as using it); and whether it lived 9,600 ticks there, by the death line's own tick | to be counted as far as e40c14's log goes: **its crossing line gives food only;** main's since gives health as well | none: it decides if this is a row. Seen in [the fortress batch](../s1-fortress-3/no-climb.md), from nine kept worlds only | `steps through the portal from overworld: food … health …, armour …, pickaxes …, shield … (E-40u)`. Without E-40u in the build, armour is from the last fight line before it, with its age, and pickaxes and shield are not counted | E-40u: #938, with CI GREEN's F-22c185; yes, both (#969) |
| F-25c4ey | deaths on "hurt and out of food", per errand (CENSUS 2) | 23 of 91 | 11.5 of 91, 12.6%, or fewer | `(F-25c4ey)` on `goes back to where it saw animals` and `strikes off where it saw animals` | yes |
| F-25c6k26 (REFACTOR; **wanted, not required**, the lead, 2026-12-23) | nights a player could dig in for only because it brushed the snow off first, and how many of them ended alive | not possible before | none: the number | `digs in for the night: brushes the … off at … (F-25c6k26)` | yes |
| Digs still lost to a cover (F-25c6k24f) | digs that find no way down for what lies on the ground | not logged before | none: the number. **With F-25c6k26 in, the night's dig is not among them; without it, it is** | `F-25c6k24f: … finds no way down at …` | yes |
| #888, #840 and #794 | LOOPS and STRONGHOLD to give each one's count | none was given before the start | none: not judged | `F-25c6k3m:`; `F-25c6k8` | #888 and #840 yes; #794 no |
| #830, F-25c6p1 (met in e40c14) | Nether deaths by a piglin, per visit | 3 in 40; 5 with two in lava getting away from one | no new mark. More than 5 in 40, counted with the lava, is reported | `F-25c6p1` | yes |
| **Pearl hunts** (reported; F-25c6i17, **wanted if ready, not required,** the lead, 2026-12-23) | every fight begun by "An enderman in sight: its pearl", by health at its start: endermen within 8, whether it was begun again after a lost round, and how it ended (finished, pearl, broken off, dead). Beside it, deaths by an enderman | hunts: 50 of 65 enderman fights (e40c13: 26 of 40). Meetings a hunt opened, both batches, those that had an enderman within 8 in brackets: at 16 health or more 21 (8), with 6 pearls and no death by it; at 12 to 15 3 (2), 2 dead; at 10.6 1 (1), alive; under 10 6 (3), none hurt. Deaths by an enderman: 2, one a hunt's (e40c13: 1, a hunt's) | none. **This is the first batch with F-25c6i11's look,** which made the enderman of one scene deadlier (13 of 20 against 3), so the figures beside it are of an easier enderman | `An enderman in sight: its pearl - Fight enderman`, then `fight starts with enderman: health …` | yes |
| F-25c6i17, if it is in the build (LOOPS) | of the meetings its hunt was held off in, by stage: how many begin after all within 1,000 ticks, how many end "never begun", and for want of what (food and meals on that line) | not in that build | **in the Fortress stage half or more begun within 1,000 ticks, else the row reopens;** in the Pearls stage counted, not judged (the lead, 2026-12-26). A player that dies or whose run ends first leaves "held off" with no second line: counted apart | `F-25c6i17: … pearl hunt held off`, `begun after all`, `never begun, the meeting over` | yes |
| Low in the Nether and can't heal (LOOPS, #993) | such players, by what they did first; `tools/eval/low_nether.py`, which `read.sh` runs where the checkout has it | not counted here | the lead's mark for building a rule, printed by the script | none: a count | yes (#993) |
| A dig over a hole, its steps aside spent (F-25c6k24c) | minutes by the place after "no step down at …, time 4" with a drop on all four sides, with and without a water bucket | not in that build | ten or more with a bucket in the ten games: REFACTOR builds it (the lead, 2026-12-26) | `aside through the rock, time 4 (F-25c6k24)` | on main |
| #887, F-25c6n5d | deaths alight at the edge of a fire | 2 | not judged: too few | `(F-25c6n5d)` | yes |
| #867, F-25c6k13 | deaths at night on the shelter's or the wait's errand | 2 at most | not judged: too few | `F-25c6k13` | yes, train 63 |
| STRONGHOLD's F-25c4et, F-25c4eu | drownings while digging up; deaths on magma under bubbles | 1; 0 | not judged: too few | `F-25c4et:`, `F-25c4eu:` | yes |
| #891, F-25c4er | fights of 20 minutes or more that start again for ever | 0 | none judged: nothing to halve; each is listed | `F-25c4er:` | yes |
| #874, F-25c4en | hunts that strike one of the last two of a kind with 12 points or more in the bag | not logged before | none judged: should be 0 | `(F-25c4en)` | yes, train 63 |
| #884, F-25c6j7a | nights begun by its own lit portal, the trip due, that end without a crossing | not measured; STRONGHOLD to say how it is counted | none until then | `(F-25c6j7a)` | yes |
| #894, F-25c6i3f3 | deaths to a blaze's fire during a walk under way | 0 | none judged | `F-25c6i3f3:` | yes |
| #899, F-25c6i13 | deaths while resting with a ghast in sight | 1 at most | not judged: too few | `F-25c6i13:` | yes |
| #875, F-25c4dn1; #886 | nothing expected here | | none | | yes, both |

**Minutes on water steps, as STRONGHOLD counted e40c14:** `python3 tools/eval/water_minutes.py <the consoles' folder>`, STRONGHOLD's. Run again here on e40c14's ten consoles it gives the same 232 minutes, in 772 stays.
- It prints each stay of 5 minutes or more and gives no verdict: what began it is read by hand. Where a target is close to where the player went in, the console's "walk toward" lines settle it.
- A goal line counts when its words hold "out of the water" or "deep water". Its time runs to that player's next goal line or its death, by the console's clock where the "asked again at tick" marks are sparse.
- **A stay** is one place, within 6 across and 14 up or down of where it began; it ends at a goal further off or a death. The longest are read by hand.
- **Read each in this order (STRONGHOLD):**
  1. **On purpose:** as it went in, a climb or a retreat was taking it upward, by its own goal lines ("Climb …", "Back off …", "Hole up …") or its target. The step that took it in is what counts, not the
     walks after, which are the way out of the water.
  2. **Lifted,** if not: it rose well above where it went in, its target below or about level. **With the water changes in, one such stay is a fault in them: the lead and STRONGHOLD are told at once,
     before the table.**
  3. Neither: a water stay, in neither count. One that shows both is read with STRONGHOLD.
- **The total on purpose decides F-25c4ez:** under about 10 minutes over the ten seeds, that row closes.
- Water steps only, good to a few minutes, and **not to be added to the stuck minutes above.**

### Marks not met in e40c14, read a second time

Their own marks stand as they were. No second halving.

| Change | The count | e40c13 | e40c14 | Mark |
| --- | --- | --- | --- | --- |
| #861, #862 (F-25c4ej) | visits with an empty bag | 16 of 27 | 21 of 40 | 29% or fewer |
| the same | play with no food in the bag, "carried" (`food_share.py --floor`) | 52.0% | 54.6% | 26.0% or less |
| #834 (F-25c6k10) | looks cut short whose next goes the same way | 10 of 14 | 12 of 26 | 36% or fewer |
| #857 (F-25c6k11) | Prepare deaths soon after another, an hour; without 20261030 | 1.01; 1.12 | 0.69; 0.75 | 0.50; 0.56 |
| #847 (F-25c6k5) | has a pickaxe, no nearer a deep portal, minutes | 149 | 117 | 75 or fewer. 88 of the 117 are the stay in gravel; e40c14's "not met" stands |
| #882 (F-25c6k4b) | digs begun from a dry start, of those chosen | 0 of 13 | 0 of 2 | none: its minutes are in the first row above |

## Read by others, as for e40c14

**Not counted: first crossings with gold worn (F-25c6p4, p8).** No line says it, and F-25c6p8 is parked (the lead, 2026-12-23).

CENSUS 2: the Nether visits and what follows a death. MODES: food. RUNNER 2: this card, the causes, the deaths one row each, cut as [e40c14's](../e40c14-7e487ea/deaths.md).
CI SPEED: thinking time. Reported, deciding nothing: ticks over 50 ms, falls, and deaths while looking for food, hurt (21 in 7.7 player-hours).

## Settled before the start

1. The build and each "?" are filled in above, by what is on that commit.
2. Slice E's and F-25c6p9's lines are taken from the code.
3. **Not given before the start, so not judged:** a count for #888 and #840 (LOOPS, STRONGHOLD) and #884's nights. Only their lines are counted.
4. The most each seed could fall is under the table of causes.
