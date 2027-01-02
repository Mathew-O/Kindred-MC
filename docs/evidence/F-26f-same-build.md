# F-26f — One build played twice: how far the score moves by itself

**Status:** plan, written before any run. **Changed 2027-01-02: one player a game, not three**, decided by Engineering after the owner set the direction, one player first and teamwork later. Engineering runs it. No result yet.

**The reference is played with the players' record off** (F-26e), as the pilot was. [Why](#the-players-record-is-off).

**Why.** e40c22's median is 6.5 deaths a game, interval 5 to 9. A target inside that can be met by luck, and a real gain of that size can be missed.

## The plan: one player a game

Decided 2027-01-02 by Engineering. The question is now what one player does alone, and three-player games can't say ([why](#one-player-or-three)). The three-player plan is kept below as replaced.

| Setting | Value |
| --- | --- |
| Games | 60, or 120 if the pilot says so: ten worlds × Kindred, Sol and Echo × two (or four) |
| Worlds | 101, 202, 303, 404, 505, 606, 707, 8675309, 20261030, 31102026 |
| Scenario | e40c22's line with one starter in place of three: `goal=dragon`, 288,000 ticks, no model |
| Build | One commit, one jar for all: #1324, #1305, the respawn repair (#1319; no effect on a player with a goal), F-25c4ij if it passes, and E-75a's two fairness repairs. Its SHA is written here before the first counted game |
| When | Nights and quiet hours, in jobs that leave at least six runners free for a suite. Merges come first. They wait for E-75a's repairs, which change goal play, and not for #1319 |
| Build, as candidate | `a495cdc0f1ca51e1cd57959ad4683db27b3ed505`, main with #1331. Engineering fixes it at 18:00 UTC on 2027-01-02, not before. **This row, not the one above, is what it holds:** #1319's respawn repair and the mend for a build left unfinished after E-75a are not in it |
| Halves | Two, each with every world and every name equally often. Neither is read before both are complete |
| Unit | The world. **Its twelve games are averaged first and count as one, so every interval is over ten worlds, never 120 games.** Between the halves it is six games a world each, and ten differences |
| Read by | `tools/eval/one_player.py`, written before the first game. The scoreboard couldn't do it: it refuses a batch with the same world twice, and so has never averaged any |
| First measure | Deaths a game, one player |
| Shown, with no claim | Minutes stuck, and how far the player gets: first iron pickaxe, portal, the Nether, dragon |
| Left out | Nothing. An unfinished game is run again under its own name and reported; if it fails again it is listed as missing |

**These figures are not comparable with e40c22 or any earlier batch.** Those had three players who told each other places and used each other's portals. Three-player games are played again when the owner takes up teamwork.

## The pilot: six games, fixed before the first

It answers two things only: how long a one-player game takes, and how widely deaths scatter. **Its games are never reused, and never quoted as a result.** It runs on main once #1324 is merged, when no suite waits for runners.

| Label | Seed | Player |
| --- | --- | --- |
| `kindred-f26f-solo-pilot-1` | 2040792052 | Kindred |
| `kindred-f26f-solo-pilot-2` | 924775638 | Sol |
| `kindred-f26f-solo-pilot-3` | 1361310506 | Echo |
| `kindred-f26f-solo-pilot-4` | 177962935 | Kindred |
| `kindred-f26f-solo-pilot-5` | 1615710408 | Sol |
| `kindred-f26f-solo-pilot-6` | 1514628296 | Echo |

Each seed is the first four bytes of its label's SHA-256, big-endian, the top bit cleared, as for E-73. None was drawn again. None is one of the ten worlds, an E-40 reserved seed or an E-73 seed.

**Started 2027-01-02, 11:18 UTC, on `89050884e`**: Kindred [53289921454](https://github.com/Mathew-O/Kindred-MC/actions/runs/53289921454), Sol [53289923146](https://github.com/Mathew-O/Kindred-MC/actions/runs/53289923146), Echo [53289924853](https://github.com/Mathew-O/Kindred-MC/actions/runs/53289924853), two games each. Three departures from the plan, written down while they ran and before any result was read:
- The scenario was sent without e40c22's `cap=24`, by mistake. The allowance is charged in real time and is two hours unless set, so it can touch only a game that takes longer than that. Each batch's host note says how long its games took; one over two hours is not used and is run again with `cap=24`. The counted games carry `cap=24`.
- Each batch built its own jar from that commit, where one jar for all was meant. The jars' hashes are given with the result.
- The batches are named `f26f-pilot-<player>-89050884`, not by the labels above. Seeds and players are as in the table.

**The number of games, worked out once from the pilot:** N = (3.15 × √2 × *s* ÷ (0.3 × *m*))², where *m* is the pilot's mean deaths a game and *s* its standard deviation. That is the earlier formula, for a change of 3 in 10.

| N | What is done |
| --- | --- |
| Up to 60 | 60 games |
| Over 60, up to 240 | 120 games. Over 120 they show less than asked, and the page says how much: at 240, a change of about 4 in 10 |
| Over 240 | Deaths a game is not the first measure. It becomes each game's log(1 + deaths), at 60 or 120 games by the same rule |
| Over 240 for that as well | No counted game is played. That is reported, and another measure is sought |

- **Expected: about 120.** In the fifty three-player games a player had 2.2 deaths with a variance 1.27 times that, which gives N = 125. So 60 is the hopeful case.
- **Why the limit is 240 and not 120:** six games fix *s* only to within about 0.6 to 2.5 times itself. A limit at 120 would throw deaths out about half the time by chance alone.
- **What "not shown" then means:** with a computed 240, the 120 games show only a fall of about 4 in 10 deaths or more. A smaller gain can be real and go unseen, so "not shown" is never read as "no change". Engineering agreed to the limit on this footing, 2027-01-02, before the pilot.
- The six are six different worlds, so *s* holds the difference between worlds too. That errs towards more games.
- For log(1 + deaths), *s* is taken over the six logs, and 0.3 × *m* becomes the mean fall of the six logs when each game's deaths are cut by 3 in 10.
- **Why log(1 + deaths):** one player dying again and again in one place then counts as one bad game, not as the whole batch. It still falls when deaths fall. It says "fewer in a typical game", not "fewer in all".
- Later builds are compared at the same number of games, with one look, and claimed only if the 95% interval over the ten worlds lies wholly below zero.

### The pilot's answer, 2027-01-02

All six ran their 288,000 ticks. None was run again.

| | Real minutes | Deaths |
| --- | --- | --- |
| The six games | 14.9, 19.2, 23.0, 23.8, 23.9, 27.0; mean 22.0 | 1, 2, 2, 4, 4, 5; *m* 3.0, *s* 1.55 |

- **N = 58.8, so by the rule: 60 games.** (For log(1 + deaths) it is 60.3; that is not asked, as the first is under 240.)
- **It is a close call, and six games settle it poorly.** The fifty three-player games gave N = 125. If that is nearer the truth, 60 games show a fall of 3 in 10 about half the time, and reliably only one of about 4 in 10.
- Sixty games are about 22 runner hours, 120 about 44. The number may be raised only before the first counted game.
- **The missing `cap=24` touched nothing:** the longest game took 27 minutes of the two hours.
- The jars, in the order Kindred, Sol, Echo: sha256 `37c10191…`, `39c4cde3…`, `3d677c4f…`. The same commit, built three times.
- These six deaths are for the scatter alone. They say nothing of how the players do, and are not used again.

**Engineering's decision, 2027-01-02 11:52 UTC, before any counted game: 120 games.** This departs from the rule above, which gives 60, and it is said here as a departure.

- The rule's answer turns on *s* from six games, which the page itself says is known only to within 0.6 to 2.5 times. N = 58.8 against a limit of 60 is decided by chance as much as by the players.
- The other estimate we have, fifty three-player games, gives N = 125. If it is nearer the truth, 60 games would miss a real fall of 3 in 10 about half the time, and every later build would be compared at that number.
- Raising the number before any counted game cannot favour an answer. It is never changed again: later builds are compared at 120.
- The cost is about 22 more runner hours on the repository's own runners, once for the reference and again for each build compared. That is why builds are compared rarely, and several repairs at a time.
- One jar for all 120: the pilot built the same commit three times and got three different files. The counted games use the first batch's jar for every game, and its hash is recorded. The reader refuses the whole set if any game ran another.

**How they are sent:** twelve batches of ten worlds, each one player's one play, named `f26f-ref-<player>-p<1 to 4>`. Plays 1 and 2 are the first half, 3 and 4 the second. A game that doesn't finish is played again in a batch ending `-again`; both are reported. **The site holds a planned set back until the whole of it is played** (`tools/dashboard/sets.json`). GitHub's own run pages stay public, so nobody here looks them up, says them or acts on them before then.

- **No game ends early by doing well.** Each runs its 288,000 ticks whatever happens, the dragon's death included.
- **A game played again could hide a bad one,** if it was the play that brought the server down. So each that didn't finish is named with how it ended, and the result says how many there were. With three or more, nothing is read until Engineering has looked at them.

### What the reference won't tell

**How often a player turns from one choice to another, and back.** With the record off, its options are not written down. Raised by ChatGPT, 2027-01-02. What it did start is in the console.

**Whether a build that stood back from its storage is finished later** (`claude/body-build-resume-0102`). A player with the dragon goal starts no build: not one build line in the 16 such games read, e40c22's ten and the pilot's six. That is known beforehand. The 120 are searched for those lines all the same.

### The armor walk and a mob by the kit: four numbers, and their limits

Read by [`walks.py`](kit-after-death-scripts/walks.py), written before any of the 120 games was read (F-25c4iq, F-25c4ir). Each number stands with what it is out of: deaths that could have had the walk, those that set out, armor had, and deaths again on it or within 600 ticks of getting there. What would make each rule a loss is on [their page](kit-after-death.md). Two limits:
- **"Could have had a walk" takes in near kits too,** which the old rule fetched as well. So armor had isn't all gained by the new one.
- **It takes in things that burned with the player,** which the rule rightly doesn't go back for. So "set out" can be under "could have" with nothing wrong.

### The players' record is off

- **What happened, 2027-01-02.** Engineering decided to play the reference with the record on. Before any game, it was found to hold what the public console doesn't: a player's options and their scores, its health and food at each choice, and what the server knew of a mob. This repository's run files are public, and only sanitized aggregates may be published. So it is off until the owner decides.
- **Its cost would not have stopped it:** [+0.3% a tick, 95% −5.1% to +5.7%](choice-record-0102.md#bar-5-measured), with one player.
- **Nothing the reference is for needs it:** not deaths, the stuck clock or how far a world moves by itself.
- **`one_player.py` refuses a set that has it on in some games and off in others,** and one where a game doesn't say. `run.json` says it (`recorder`).
- **If the owner allows it:** thirty games on this same jar with it on, `f26f-record-<player>-p1`: ten worlds × Kindred, Sol, Echo × one. They are paired with the reference's play 1 by world and player (`--with 1 … --record-differs`), on deaths a game, one look: that is the record's first whole-game set, and a test of whether it changes play. Thirty pairs show only a large change.

## A "before" beside the reference: sixty games on the build before today's repairs

Asked for by Design, accepted in part by Engineering, 2027-01-02. **Written before any game of either build.** Played after the 120, when runners are free, and before the [memory pilot](F-26h-pilot.md).

| | Fixed at |
| --- | --- |
| Build | `c8967efe`, main just before #1314, one jar for all sixty |
| Games | 60: the same ten worlds × Kindred, Sol, Echo × two, with the same scenario line. Batches `f26f-before-<player>-p<1 or 2>` |
| Against which of the 120 | **Plays 1 and 2 only,** each game paired with the reference's of the same world, player and play. **Plays 3 and 4 are not used in this comparison.** Fixed 2027-01-02, before any game; `one_player.py --plays 4 … --with 2 …` reads exactly those |
| Statistic | The mean over the ten worlds of this build's deaths a game less the reference's in the same world |
| Claim | Only if its 95% interval lies wholly on one side of zero. Otherwise "not shown", and never "no change" |
| Also shown | Minutes stuck by the official clock, with no claim. That build has none of the lines the other readers need |
| The players' record | Off, as in the reference |
| Looks | One, when all sixty are in |

**Prediction (Engineering's, and mine): no difference is shown.**

**What it can show.** With sixty games against sixty, a difference of about 30% in deaths if games scatter as the pilot's six did, or about 44% if they scatter as the fifty three-player games did. That is at 80% power. (Against all 120 it would have been 26% and 38%.)

**What it can't:**
- **Which repair did it.** Everything merged between the two builds is in the one difference.
- **That the repairs did nothing, if none is shown.** Two of the changes take advantages away from the players (E-75a and E-75b), which should cost deaths, while the repairs should save them. They can cancel out.
- **That the players got better or worse at a fair game.** The older build still has the two advantages.
- **More than these ten worlds,** which have been worked on for weeks.
- The two builds aren't played side by side, but one after the other. A game's length is counted in ticks, so a slower runner shouldn't matter to it, but that isn't tested here.

## What earlier pairs already say

Twelve times, two batches of one build were played on the same ten worlds (two game hours, goal Nether). `python3 docs/evidence/eval/same-build/pairs.py` reads them from the kept summaries.

| Measure, the team a game | Mean | One world, build unchanged: typical (sd) difference | A ten-world mean moved by |
| --- | --- | --- | --- |
| Deaths | 1.7 | 2.2 | up to 1.5; typically (rms) 0.6 |
| Minutes stuck | 16 | 18 | up to 14.7; typically (rms) 5.8 |

The four-hour dragon games have four times the deaths, so their spread is wider. It has not been measured; the run below does.

## Replaced 2027-01-02: the three-player run

Not played. Kept as it was written; its rules for the spread and for claims carry over, its numbers don't.

| Setting | Value |
| --- | --- |
| Build | One commit holding #1314 and the respawn repair; one jar for both batches. Its SHA is written here before the first starts |
| Worlds | The board's ten: 101, 202, 303, 404, 505, 606, 707, 8675309, 20261030, 31102026. None is an E-40 reserved or an E-73 held-out seed |
| Scenario | e40c22's to the letter: three players, `goal=dragon`, 288,000 ticks, no model |
| Batches | Two, the same settings, neither read before both are complete. 20 games, each 34 to 64 minutes of a runner |
| Left out | Nothing. A world that does not finish in either batch is run again under its own name and reported; if it fails again it is listed as missing in both |

**First measure:** the team's deaths a game. **Second:** the team's minutes stuck. The others on the board are shown, with no claim.

## How the spread is stated

Written for the three-player run. For one player, read "batch" as "half".

For each measure, over the ten worlds' differences (second batch minus first):

1. The mean difference between the batches. No cause is ever given for it: nothing changed.
2. The typical difference of one world: the root mean square, with its 95% interval by chi-square. It takes that difference as centred on zero; a drift from the first plays to the second would show in the mean difference of point 1, given beside it with its own interval. With one jar there should be none. Ten worlds fix it only to within about 0.7 to 1.8 times itself, so it is read beside the twelve pairs above.
3. **The smallest change a batch can show:** 2.8 × that difference ÷ √(worlds), for 80% power at 5%, two-sided. It is given for 10, 20 and 30 worlds.

The two batches' 20 games together become the new reference.

## Replaced 2027-01-02: fixed before the first of the twenty games

Asked for by ChatGPT and Engineering, 2027-01-02. The repeat compares nothing, so its own size is fixed at 20 games and is never extended. What follows binds every later comparison with its reference.

| | Fixed at |
| --- | --- |
| **Statistic** | The mean, over the ten worlds, of the new build's deaths a game minus the reference's in the same world. Each world's plays are averaged first |
| **Smallest change that matters** | **2 deaths a game**, about 3 in 10 of today's 6.8 |
| **Games with each build** | **30:** three batches of the ten worlds. By the estimate that shows a change of 1.9 to 2.5; exactly 2 would take 27 to 49 |
| **If the repeat measures another spread** | (3.15 × the measured typical difference ÷ 2)², rounded up to a full batch: never under 20, never over 40. Worked out once, from the repeat alone, before any new build is played |
| **Claim** | Fewer deaths only if the 95% interval of the statistic lies wholly below zero. Otherwise "not shown", and never "no change" |
| **Looks** | One, when every game is in. No stopping early, no batch added after looking |

- 3.15 and not the 2.8 of the table below: the interval rests on ten worlds' means, so it is a *t* interval on 9 degrees of freedom. The table below is that much too hopeful.
- The reference has 20 games, so a first comparison at 30 also plays its build once more, in the same days as the new one.
- Over 40 games needed means that deaths a game can't judge a change of 2, and that is then what is reported.
- **Minutes stuck carry no claim.** A fall of 3 in 10 would take about 90 games with each build. They are shown, as *all four columns* or *the official clock alone*, always named.
- Why 2: one death costs too many games (84 to 154), and a change of 3 or more would leave most repairs that add up unseen. It is a choice, not a finding.
- **The unit is the world, and there are ten.** Each world's three plays of a build are averaged, the two averages are subtracted, and the test is on those ten differences. The 1.9 to 2.5 is worked out on that footing. More plays make each difference steadier; they never add a world.
- It supposes that a build helps every world alike. If it helps in proportion to the deaths a world has, the ten differences spread more and the range is 2.0 to 2.6. The test itself needs no change, as it takes the spread from the differences.
- So the result speaks for these ten worlds and no others.

## One player or three?

Asked by Engineering, 2027-01-02, after the owner's decision: one player first, teamwork later. **Decided the same day: one-player games,** on the same ten worlds. A new reference has to be played now anyway, so changing costs least today.

**Do the three lives in a game go together?** No sign of it. In the 50 games of e40c18 to e40c22 (same ten worlds, 2.2 deaths a player) the correlation between the players of one game is 0.02 (95%: -0.14 to 0.20). So one three-player game tells about as much on deaths as three games with one player. `python3 docs/evidence/eval/same-build/players.py` prints it.

| For a change of 3 in 10 deaths | Three players a game | One player a game |
| --- | --- | --- |
| Games with each build | 30 | 90 |
| Lives with each build | 90 | 90 |
| Smallest change shown, deaths a player | 0.6 to 0.8 | the same, if one player alone scatters as much |
| Machine time with each build | about 27 hours (53 minutes a game, e40c22) | about 18 hours, if as quick as the free-play games (12 minutes). Not measured with a goal |

| | What it hides |
| --- | --- |
| **Three players** | What one can do alone. Every world of e40c22 had a portal lit, yet only 18 of the 30 players have one to their name, and 22 entered the Nether, so some went through a teammate's. First iron pickaxe: 21 minutes for the first of three, 31 for the middle player. Players also tell each other places and take from the same ground |
| **One player** | Anything done together. It also can't be compared with e40c22, the twelve pairs or any earlier batch |

**Why not just divide by three?** For deaths and minutes stuck that works. For how far a player gets it doesn't: a player whose teammate lit the portal had no need to light one, so neither 10 of 10 nor 18 of 30 says what it would do alone.

**What was advised and not taken:** ten three-player games beside them, as a bridge to the older batches. Nine machine hours would have shown only a difference of about 1.2 deaths a player, half of today's.

- E-40 itself doesn't change. Its gate stays three players on its own reserved seeds.
- The 90 games in the table come from the scatter of players in a team. The pilot puts a measured number in its place.

**The risk.** One player alone may scatter more than one in a team. The pilot is played to find out.

*Corrected the same day.* This page first pointed to the five free-play games, with 4 to 266 deaths, and said the build must hold the respawn repair. That was the wrong warning. Those players had no goal, and the repair (#1319) acts only with no goal, so it changes nothing here. In the forty goal games of e40c18 to e40c21, 11 of 266 deaths came within two minutes of the last.

## How many games show one death a game

Estimated from the variance of one play over its mean: 1.4 in the twelve pairs, 0.8 between e40c22's own worlds, both applied to 6.8 deaths.

| Games with each build | Smallest drop in deaths a game it can show |
| --- | --- |
| 10 | 2.9 to 3.9 |
| 20 | 2.0 to 2.8 |
| 30 | 1.7 to 2.3 |
| **84 to 154** | **1** |

So one daily batch cannot show one death fewer. It can show a fall from 6.8 to about 3. Smaller repairs have to be proved on the case they repair, counted many times, and the board then shows whether several of them add up.

## Is there a steadier measure than deaths?

Asked by Engineering, 2027-01-02; answered from the same twelve pairs, no new runs. Each measure is given one and the same gain, 3 in 10: that share of the deaths taken out, or that share of the minutes. The table says how many games with each build would show it.

| Measure, a game | Two-hour games, twelve pairs (interval) | Four-hour games, roughly | Moves with deaths / with minutes stuck |
| --- | --- | --- | --- |
| Minutes to the first iron pickaxe | 32 (24 to 40) | 8 | 0.02 / 0.05 |
| Minutes to the first portal | 35 (29 to 41) | 31 | 0.16 / 0.26 |
| Deaths | 152 (103 to 202) | 20 to 37 | |
| Deaths, at most two a player | 135 (89 to 198) | not read | |
| Players who died at all | 168 (114 to 248) | not read | |
| Deaths cornered, alone | 299 (208 to 438) | not read | |
| Deaths in lava, alone | 1612 (1099 to 2355) | not read | |
| Minutes stuck, or stuck spells | 110 (84 to 145) | 72 | |

- **No measure replaces deaths.** The two steady ones are about speed. Between two plays of one world, a quicker pickaxe goes with neither fewer deaths nor less stuck time, and a quicker portal only faintly with either. Steering by the pickaxe would make players quick, not safe.
- **Deaths a player-hour is the same measure.** Every game is as long as the others, so it has the same scatter.
- **One cause alone is worse,** as it has fewer deaths to count. It pays only when a repair should remove nearly all of them, and then its own staged case is better still.
- **Rungs cannot tell builds apart now:** ten of ten worlds light a portal and none kills the dragon.
- **Longer games help deaths:** at four hours there are more of them, so the same share shows in far fewer games.
- **Minutes stuck are the worst of the main measures at four hours.** With ten worlds only a fall of about 60 minutes from today's 77 would show.

**Advice.** Keep deaths as the goal. Read the first iron pickaxe as an alarm for harm to the early game, which one batch may show. Read the portal's minutes as the measure of progress. Claim none of them for survival.

The four-hour column comes from e40c22's ten worlds, and for deaths from the pairs too; the repeat replaces it.

## What follows for targets

The January targets for deaths and minutes stuck were retired as pass marks on 2027-01-02. The scoreboard keeps them as history.

- By the estimate, a mean of about 3 deaths a game is the first target one ten-world batch could show. That stays an estimate until the repeat is in.

- A target is set only if it lies further from the reference than the smallest change its number of games can show.
- A gain on these ten worlds is a gain on worlds that have been worked on. Before it is called general, it is repeated on worlds nobody has tuned on.
- If the two batches come out much closer than estimated, the table above is too strict and is replaced by the measured one.
