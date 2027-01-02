# Slice 2, first design: every want on the table at once

2027-01-02, World & Social, for Engineering. A design, nothing built. For [choosing without a goal](choosing-without-a-goal.md). Lines are `PlayerRuntime.java` at `e198b0a7`.

## What has to change first

`evaluateScheduledRoutineCandidates` (line 5741 on) is a first-match chain: delivery, enchanting, netherite, brewing, naming, light, replant, mine and pets (5828 to 5855), then an open ranch, seeds, stable, plot, field or build (5857 to 5879), then store, reroll, bring and trade (5882 to 5896), then the goal (5898) or a base (5910). Each returns alone. In five games 68 of 105 starts had one kind on offer, and no pair went both ways.

Offering them all is not free. A producer does things as it is asked: it scans, sets its next look, speaks, and `baseDecision` begins a project. So the chain is left as it is, and wants are written as something new.

## The design

A **want** is a pure offer: asking for it changes nothing.

| Field | Meaning | Example |
| --- | --- | --- |
| kind | what it is | `want:wool`, `want:logs` |
| because | what the player knows that raises it | no bed in the pack; sheep seen 12 blocks off |
| matters | why, as a number from its own state | night in 3,000 ticks and nowhere to sleep |
| cost | from what it knows | blocks to walk; a tool it lacks |
| means | the skill to begin, only if chosen | `gather`, `huntFood`, `lookFor` |

- **All at once.** When on, after the chain's safety producers (duel to night, lines 5747 to 5767), every want is asked and all reach `TaskDirector` together.
- **The first set, small:** food when hungry, wool for a bed, logs when it holds none, and a look past the edge of what it has seen. Needs and opportunities only.
- **Scores come from `matters` and `cost`, never a constant per kind.** Side by side with constants is the same fixed order: armour at 75 beat the goal's step at 70 every time.
- **Off by default** (a server setting). Off, the code path is today's, line for line. The first slice is for a player with no goal.
- **Later reasons** (a teammate needing food) would be one more line under `because`. Nothing is built for that now.
- **The record:** each want offered is written with its `because`, so a pair going both ways can be read against what differed.

## How it is judged

| Measure | Bar |
| --- | --- |
| Off | the same steps as main on one seed |
| Staged pairs (sheep and oaks, bed or no bed) | each pair goes both ways on what is known: 16 of 20 each way |
| Every start | has an ending, or `unknown`, at least 9 in 10 |
| Against it | the choice follows distance alone; or one want always wins; or the player starves beside food it has seen |

## What I doubt

Four hand-written wants with hand-written weights may go both ways in a staged pair and still be an authored table. This slice shows that a player can hold several things at once and take one for a reason it can state. It shows nothing about where wants come from.
