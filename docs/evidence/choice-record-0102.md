# F-26e1: the choice record

2027-01-02. Tooling only: no change to what a player does. A child of F-26e, asked for by Engineering for the open-ended play work (E-73).

## What the code allows

The routine producers in `PlayerRuntime.evaluateScheduledRoutineCandidates` are a first-wins chain: each returns before the next is asked. The scorer usually sees one authored project, so most "choices" are made by code order. The record says so rather than listing options nobody weighed. Asking the passed-over producers what they would offer could change play, and is not done.

## Row format (agreed with Research Data)

`kindred.experience.v1`, unchanged. Same switch (`KINDRED_EXPERIENCE=on`) and writer.

- **Start:** a `decision` when a non-urgent step of a new kind is chosen. `intention` and each candidate's `action` are kind words (`project:build`). `candidates`: every non-urgent option that reached the scorer, with its score. `observation.choice`: only what the player knew. `privileged.choice`: `source`, `label_rule`, `offered_by`, `kind`, `seeded`, `resumes`, and `others: not_evaluated`, so a short list is not read as all there was.
- **End:** an `outcome` with `outcomeOf`. Finished: `completed`. Interrupted: `cancelled`, naming what came instead. Given up: `blocked`. Resumed: a new `decision` with `resumes`. `observed` is true only where the effect was checked in the world. No event means unknown.

## Source labels, rule `v1`

The first line that fits:

1. `assigned`: a step of a goal or team task a person or team gave (`goalOrigin` assigned).
2. `default_routine`: a step of a standing goal, or the only kind that reached the scorer.
3. `selected`: two or more kinds reached the scorer.
4. `composed`: never written by `v1`. No code composes a project.
5. `unknown`: anything else, including a goal whose origin is not known or a producer the table does not name.

Whenever the source is not certain, it is `unknown`.

A build's variant hashed from the seed is `seeded` and is never counted as a separate choice.

## Bar, written before any code

| # | Measure | Bar |
| --- | --- | --- |
| 1 | Switch off: nothing in play changes (each hook one null check, no choice bookkeeping kept); recording written; `NativeExperienceGameTests` | unchanged; none; 3 of 3 |
| 2 | Switch on, staged player with a goal step and unworn armour both on offer: the start names both kinds, the chosen one and the source the rule gives | 20 of 20 |
| 3 | A reader given only the events (`goal_from`, `asked`, `candidates`, `offered_by`) reproduces `source` | every choice event |
| 4 | Every shard passes `tools/eval/experience.py`, no event lost | all |
| 5 | Overhead, the recorder's own bar ([handoff](../handoffs/experience-recorder.md)): mean tick on over off; size | at most 0.5 ms; at most 50 MB a player-hour |

**Against it:** a second reader cannot reproduce the labels; play differs with it on; or nearly every start reads `default_routine`, in which case the record cannot tell a later experiment anything about choosing and that is the result to report.

Bar 3 was reworded before any count: `goalOrigin` is written from `source` (Research Data's mapping), so a reader using it would be copying the answer. It uses `goal_from`, where the standing goal came from, and `asked` instead.

The record does not mark an option that came from something the player could not have seen (E-75's concern). It reads nothing the decision did not already hold, and changes no decision.

## Counts

2027-01-02, [run 53276321536](https://github.com/Mathew-O/Kindred-MC/actions/runs/53276321536), `570ac3ae`, `NativeExperienceGameTests` 20 times (4 tests a run).

| # | Result | Met |
| --- | --- | --- |
| 1 | Nothing written unasked, 20 of 20; the other tests 60 of 60. That play is unchanged rests on reading the code, not on a count | recording and tests yes |
| 2 | 20 of 20: `chore:equip` chosen over `goal:step`, both named, `selected` | yes |
| 3 | 20 starts relabelled by `tools/eval/choice_labels.py`, none differing | yes |
| 4 | 20 shards pass `experience.py`; none lost an event | yes |
| 5 | Mean tick +0.00 ms, 95% −0.36 to +0.37, over ten pairs; about 0.7 MB a player-hour. One player, a local machine ([below](#bar-5-measured)) | within the bar |

All 20 starts are one staged case, and the chosen one is always the armour: the `assigned` half of the fixture's check was never exercised in the world, only in unit tests. The share of starts in earned play with two or more kinds is not yet known.

## Bar 5 measured

2027-01-02, Research Data. Asked for by Engineering with a limit: over 5% of ticks a second, and it is told before anything is played.

**How.** The jar of run 53292600884 (`391058dca`), one player, goal dragon, 24,000 ticks a game, one game at a time on one machine, the order of off and on alternating. Seeds 1990709197, 565130020, 1670451435, 467708886, 678742818, each twice.

| Pair | Seed | Off, ms a tick | On |
| --- | --- | --- | --- |
| 2 | 565130020 | 6.45 | 6.66 |
| 3 | 1670451435 | 5.52 | 5.51 |
| 4 | 467708886 | 5.82 | 6.27 |
| 5 | 678742818 | 6.87 | 6.50 |
| 6 | 1990709197 | 6.53 | 6.63 |
| 7 | 565130020 | 7.84 | 7.86 |
| 8 | 1670451435 | 6.21 | 6.31 |
| 9 | 467708886 | 6.14 | 6.21 |
| 10 | 678742818 | 6.45 | 7.12 |
| 11 | 1990709197 | 7.01 | 5.80 |
| **Mean** | | **6.48** | **6.49** |

- **On less off: +0.3%, 95% −5.1% to +5.7%.** No cost is seen, and one of just over 5% is not quite ruled out.
- **The answer leans on pair 11,** the one pair much quicker with it on. Without it the other nine give +0.14 ms, about 2%. Seven of the ten are dearer with it on.
- **Pair 1 is left out** (5.88 off, 6.38 on): other work ran on the machine. That was decided and written down before any pair was read, and pair 11 was added in its place.
- **The machine alone moves a game more than this:** the same seed and setting played twice differ by 0.06 to 1.39 ms.
- **A profile** of one game of 72,000 ticks with it on: 2 of 32,639 samples of the server's thread were in the recorder, 0.01%. Waiting and memory clean-up don't show there.
- **Earlier, three players, before the choice lines:** +0.41 ms on 9.18, 4.5%.
- **Size:** 161 to 389 KB a game here, mean 247. A game of 72,000 ticks gave 561 KB. So 1 to 3 MB for a counted game of 288,000, by proportion and not measured.
- **Nothing about play.** Nobody died in any of the 22 games, so they can't say whether the record changes how often a player dies.

## Why bar 5 was left open at first

Engineering, 2027-01-02: overhead is not needed until someone wants the recorder on by default, which is the owner's decision. It is off by default, and forty plays would answer a question nobody is asking yet.

## Five earned plays: the guess, written before they run

Recorder on, `goal=dragon`, Kindred, Sol and Echo, 72,000 ticks, five fresh seeds (neither E-40's reserved seeds nor E-73's held-out ones). Read: the share of starts with two or more kinds on offer; and for each pair of kinds, how often each was chosen. A pair that only ever goes one way is counted apart, as a fixed order that both happened to reach.

**Guess:** between 30% and 50% of starts will have two kinds; nearly all of those will be the goal's step against armour to put on, won by the armour every time; no pair will go both ways.

## The reading, fixed before the plays are read

2027-01-02, with Research Data. Per seed: each pair of kinds both on offer, and how often each was chosen. Apart: starts where a third kind was chosen over both; starts with one kind on offer; starts labelled `unknown`; and resumed work, so that one interrupted project is not counted as many choices. The figure is "pairs that went both ways, of pairs seen"; a pair met fewer than five times is listed apart. A pair going both ways shows that the order is not fixed, not that the player weighed them: a rule on health or daylight would do the same.

## Five earned plays

2027-01-02, [run 53278645911](https://github.com/Mathew-O/Kindred-MC/actions/runs/53278645911), `f360176c`, seeds 1990709197, 565130020, 1670451435, 467708886, 678742818. All five shards pass `experience.py` with no event lost; `choice_labels.py` relabels 105 starts with none differing.

| Seed | Starts | Resumed | Two or more kinds | One kind | `unknown` | Armour over goal step | Third chosen over both |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1990709197 | 17 | 7 | 7 | 10 | 1 | 6 of 6 | 0 |
| 565130020 | 33 | 15 | 8 | 25 | 0 | 7 of 8 | 1 (gold boots) |
| 1670451435 | 19 | 8 | 8 | 11 | 2 | 6 of 6 | 0 |
| 467708886 | 19 | 8 | 8 | 11 | 2 | 6 of 6 | 0 |
| 678742818 | 17 | 7 | 6 | 11 | 0 | 6 of 6 | 0 |
| All | 105 | 45 | 37 (35%) | 68 | 5 | 31 of 32 | 1 |

**Pairs that went both ways: 0 of 2 met five times or more.** Armour against the goal's step: 31 to 0. A team hand-over against the goal's step: 5 to 0. Met once each, listed apart: armour against gold boots, gold boots against the goal's step.

Sources: `assigned` 60, `selected` 32, `default_routine` 8 (all night, alone on offer), `unknown` 5 (all a team hand-over, whose producer the `v1` table does not name).

**Against the guess:** 35% had two kinds (guessed 30% to 50%); most of those were armour against the goal's step and armour won (31 of 37); no pair went both ways. All three held.

**What it says:** in these plays there was no choosing to record. Every pair that met often enough always went the same way, so `selected` marks a fixed order, not a choice.

**What the record does not say:** the only outcomes written are interruptions (45, as many as the resumed starts). No start here has a finished or abandoned outcome, since only a build reports one and none was built. Steps a scorer never saw are not listed.

## Rule `v2` and endings, before any count of them

2027-01-02, Engineering and Research Data, after the five plays.

- **No `selected` from one record.** A start with two or more kinds on offer is `ranked_first`, with `goalOrigin` unknown. Whether a pair is a choice is the reader's to say, over many plays.
- **Every start gets an ending**, from the recorder: `completed`, `blocked` with a code (`pen_not_built`, `doorway_not_opened`, `no_wood`, `no_grass`, `not_enough_seeds`, `nothing_sown`, `nothing_at_hand`, `blocks_left`, `died`), `cancelled` where something else was started, or an outcome that says `ended: unknown` where the code cannot tell. The plot, the stable, night needs and the goal's own step are mostly of that last kind.

| Measure | Bar |
| --- | --- |
| The same five seeds: starts with no outcome event, leaving out those still open at the stop | at most 1 in 10 |
| The staged case, on the code it lands with | 40 of 40 on Actions |
| One seed, recorder off and on: the same steps | to be staged |

The share of `ended: unknown` is reported beside the first row: an outcome that says nothing is not an ending learnt.

## Off against on, one staged case

A player shut in a one-block cell of bedrock with a goal and a chestplate, 600 ticks, once with no recorder and once with it (`NativeExperienceGameTests`, after Simulation's method for F-22c281). Each side logs the order of what it was at, places and counts removed. Two local runs: the four steps (resume, put the chestplate on, done, no walkable route) were the same on both sides of each run. The cell keeps the player still, so this shows it for these steps only, not for play that wanders or fights.

## The five worlds again, with endings

2027-01-02, [run 53288377306](https://github.com/Mathew-O/Kindred-MC/actions/runs/53288377306), `ed52bb92`, the same seeds. All five shards pass `experience.py`; `choice_labels.py` relabels 120 starts with none differing.

**Starts with no ending: 0 of 105**, leaving out 15 still open at the stop (bar: at most 1 in 10). By kind:

| Kind | Completed | Blocked | Cut short | `unknown` | Open at the stop |
| --- | --- | --- | --- | --- | --- |
| Goal step | 0 | 5 (all died) | 50 | 0 | 15 |
| Armour put on | 37 | 0 | 0 | 0 | 0 |
| Night | 0 | 0 | 0 | 12 | 0 |
| Team hand-over | 0 | 0 | 0 | 1 | 0 |

`unknown`: 13 of 105 (12%). Sources: `assigned` 70, `ranked_first` 37, `default_routine` 12, `unknown` 1.

**The goal's step is the one that matters, and it is not learnt.** No start of it reads `unknown`, but none reads done or given up either: 50 were cut by something else starting and 5 ended in death. The record treats the whole goal as one long step. To know how a step ends it would have to start one where the plan's purpose changes (its stage and what the step is for), end it `completed` where the campaign moves past that purpose, and `blocked` where the campaign sets the step aside. That needs a hook in the campaign, not in the recorder.

## The class on the code it lands with

2027-01-02, [run 53291366274](https://github.com/Mathew-O/Kindred-MC/actions/runs/53291366274), `378aa4bc`: `NativeExperienceGameTests` 40 times, 240 of 240 cases. The shut-in player's steps were the same with the recorder off and on in 40 of 40 runs. `choice_labels.py` relabels 80 starts from the logs, none differing.
