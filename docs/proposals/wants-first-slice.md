# Slice 2, second design: every want on the table at once

2027-01-02, World & Social, for Engineering, second version with its five changes. A design, nothing built; it waits for the unarmed-player repair (#1319) and F-25c4il on main. For [choosing without a goal](choosing-without-a-goal.md). Lines are `PlayerRuntime.java` at `e198b0a7`.

## What has to change first

`evaluateScheduledRoutineCandidates` (line 5741 on) is a first-match chain: delivery, enchanting, netherite, brewing, naming, light, replant, mine and pets (5828 to 5855), then an open ranch, seeds, stable, plot, field or build (5857 to 5879), then store, reroll, bring and trade (5882 to 5896), then the goal (5898) or a base (5910). Each returns alone. In five games 68 of 105 starts had one kind on offer, and no pair went both ways.

Offering them all is not free. A producer does things as it is asked: it scans, sets its next look, speaks, and `baseDecision` begins a project. So the chain is left as it is, and wants are written as something new.

## The design

A **want** is named by its reason, not by a thing to fetch. It is a pure offer: asking for it changes nothing.

| Want | `need`, 0 to 1, from the player's own state | Ways to meet it (what is in sight and in the pack) |
| --- | --- | --- |
| Food | Hurt and food under 18, too hungry to heal: 0.5 + 0.5 x health lost / 20. Else (14 - food) / 14, not below 0 | Hunt an animal seen; take a ripe crop; eat what it holds |
| A safe night | 0 with a bed held or its own near; else rises from 0 at 6,000 ticks before dusk to 1 at dusk | A bed (wool from sheep, planks from trees); or dig in |
| Something to defend itself with | 0 with a sword or axe; else 0.3, and 0.7 for a day after a mob has hurt it | A wooden or stone sword; logs and stone are fetched for it |
| What lies past what it has seen | 0.1, rising to 0.3 over a day in which nothing new was seen | Walk past the edge of what it knows |

- **Score** = 100 x `need` x `reach`, where `reach` = 1 / (1 + d / 32) and d is the blocks to the nearest way it knows. There is no constant per kind. The worked cases assume a known way for each want named.
- **Nothing known to meet it:** the want is not dropped. Its way is to look: it is offered at its own `need`, with d the distance to the edge of what it has seen, and the record says what it looks for.
- **Keeping to it.** A want begun is kept until it is met, dropped for a recorded reason, or another scores at least **15 higher**. A threat breaks in as today; afterwards the want is taken up again, or the record says why not.
- **All at once.** Every want is offered to `TaskDirector` together.
- **When asked.** Only for a player with no goal and no open project, where today's chain ends with nothing. The two orders never mix in this slice.
- **Off by default** (a server setting). Off, the code path is today's, line for line.
- **Later reasons** (a teammate needing food) would be one more line under a want. Nothing is built for that now.
- **The record:** each want offered is written with its `need`, its d and its score. From the first row each carries `for` (`self`) and `source` (`own_state`), so a teammate's need later is a new value, not a new format.
- **Claims and reserved stock:** every way of meeting a want passes the existing claim and reserved-stock check, alone or not, so a want never takes what a teammate set aside.

### Five worked cases

| # | State | Scores | Taken |
| --- | --- | --- | --- |
| 1 | Morning, well, nothing held; sheep 12 blocks, oaks 20 | defence 0.3 x 0.62 = 18; past 0.1 x 0.50 = 5; night 0; food 0 | defence |
| 2 | 3,000 ticks to dusk, same places | night 0.5 x 0.73 = 36; defence 18 | night |
| 3 | As 2, health 10, food 12, a cow 24 blocks | food 0.75 x 0.57 = 43; night 36 | food if choosing afresh; **night if already begun** (7 is under the margin) |
| 4 | As 3, the cow 60 blocks | night 36; food 0.75 x 0.35 = 26 | night |
| 5 | Well, bed and sword held, nothing new for half a day | past 0.2 x 0.50 = 10 | past |

## How it is judged

| Measure | Bar |
| --- | --- |
| Off | the same steps as main, a shut-in player, recorder as in F-26e1 |
| **State pairs**, distances the same on both sides: health 10 against 20 with a cow and sheep; dusk near against morning with sheep and oaks | each goes both ways on the state: 16 of 20 each way |
| The same state pairs played by the two controls, fixed order and nearest first | both fail them. A pair that either control passes is thrown out |
| Staying: two wants within 5 of each other, 2,000 ticks | at most 1 change of mind, and none without a recorded reason |
| **Commitment pair:** same state and distances, two wants within the margin, one begun, a staged threat breaks in | the one begun is taken up after, 16 of 20 each way round; a control with what was begun hidden fails it |
| Deaths in earned play, on against off | not more than off by more than the off side's spread |
| Every start | has an ending, or `unknown`, at least 9 in 10 |
| Against it | the choice follows distance alone; one want always wins; or the player starves beside food it has seen |

A pair that differs only in distance is not used: nearest first would pass it.

**One read in earned play, told and not a bar:** the five development worlds of the E-73 baseline, the setting on and off, on the build with #1319, with a prediction written first: time with a skill running, wants begun and met, deaths. Held-out worlds stay unrun.

Every page and report calls these **authored choices**, never goals of the player's own.

## Predictions, written before any code

2027-01-02. **Commitment pair** (case 3: health 10, food 12, a cow 24 blocks, dusk near: food 43, night 36). The same options in sight; only what was begun differs. Of 20 each:

| | Food was begun | Night was begun |
| --- | --- | --- |
| Takes it up again after the threat (history present) | food 18 or more | night 18 or more |
| History hidden (control) | food 18 or more | night 2 or fewer: food, the higher score |
| While the threat is there: starts neither | 20 | 20 |
| Starts one within 200 ticks of its going | 16 or more | 16 or more |
| Endings `unknown` | 2 or fewer | 2 or fewer |

**Earned read** (five development worlds, on against off). Off: almost no time with a skill running for a player with no goal. On: more than 40% of it. A means of defence met in 4 worlds or more; a bed in 2 or fewer (three wool); food met only where animals are near. **After a bed and a sword the only want left is looking further, so time active rises and projects begun stay at 0.** That is this slice's limit. Deaths: not above off by more than off's own spread, though looking further is where I expect any rise.

## What the earned read reports before time active

2027-01-02, from the research director's review, accepted by Engineering; written before any code. Activity alone can't show self-direction. Each is reported first, with what it would have to be for the slice to count as more than a schedule.

| Measure | What it counts | More than a schedule only if |
| --- | --- | --- |
| Moments with two wants viable | two or more offered with a known way and `need` above 0, and which was taken | such moments occur, and neither of a pair always wins |
| Reversals under changed history | the commitment pair, and any pair met in earned play that goes the other way after a different past | at least the commitment pair reverses, with its control not |
| Returns after an interruption | of wants begun and broken into, how many are taken up again, against how many a fresh score would have picked | returns exceed what the score alone gives |
| Looking further, apart | share of time on "what lies past" when it is the only offer | reported on its own line and never counted as choosing |

**Prediction:** two-viable moments are common before a bed and a sword and vanish after; returns exceed the score alone only within the margin; after bed and sword nearly all time is looking further. The 2,189 goal starts of the five worlds are steps of an authored plan, not wants.

**Pens** (added 2027-01-02, before any count). An animal is *penned* where it stands within the fences, by the ranch's own test (`Ranch.inside`), of a pen in any player's record of its bases, finished or not. The food want and the night want's sheep leave it, and it gives neither want its distance. No want hunts until every player's record is read. The bar, one case each, counted with the rest: a cow penned in the player's own pen is left and the free cow beyond it taken; the same with the pen another player's. Both were red without the mend, 3 of 3 (the penned cow died), and green 5 of 5 with it.

**The two ticks of a row.** A recorded start is one event: its own `tick` is when the step was sent, and each entry of `choice.wants` carries `at`, when it was scored.

## After danger passes: one transition, read the same way before and after

2027-01-02, defined before any slice 2 code, and shared with the respawn repair (#1319), whose five repaired worlds are the "before". **Read from consoles alone, record off.** A *step* is a player's `native_*` line ending `COMPLETED`, `BLOCKED`, `CANCELLED` or `refused`; its *label* is the words in brackets with numbers and places taken out. A *flight step* is one labelled `Back off from …`, `Run from creeper` or `Take cover …`.

**The moment** (two kinds, counted apart):
- **After a death:** the player's `respawned at` line.
- **After a flight:** the first step that is not a flight step, following one that is.

**The window:** the player's next **20 steps**, cut short by its death. Steps, not seconds, because these consoles carry the clock and not the tick, and a sprinting server's clock is not the game's. Twenty, because a gather and a craft take about ten to thirty steps, and twenty waits of two seconds are forty seconds of standing.

**What it does next**, decided by the first step in the window that is not a `native_wait`, each counted apart:

| Column | The first step that is not a wait |
| --- | --- |
| `fled` | is a flight step |
| `took_up` | has the label family (its first three words) of the last step before the danger that was neither wait nor flight |
| `began` | is any other |
| `waited` | none: waits only, or no step |

Beside them: the number of waits before it, and moments where no earlier commitment exists (so `took_up` is impossible) on their own line.

**What changed in the world** in the window: `native_break` and `native_place` steps completed, `native_craft` steps completed, and items on `picked up` lines. A window with all four at nothing is told as **changed nothing**, whatever its column.

**Added 2027-01-02 from the review of 16:09, before any play is read; frozen against #1331's head `936437194`.**

- **One row a return.** A return is the first decision after safety returns: the step that decides the column above. Waits before it are counted in the row, and a run of flight steps with no other step between is one danger and one return.
- **Safe** means only this, checkable from the console: the player's `respawned at` line, or its first line of a step that is not a flight step after one that is.
- **What was begun** is read before the danger, and a return is put in one of three sets:
  - `nothing_begun`: the console carries the player's steps from its join or last respawn to the danger, and none is other than a wait or a flight. Not a failure to resume.
  - `history_unknown`: the console does not carry those steps. Nothing is guessed.
  - **begun:** the last step that was neither wait nor flight. Where it ended `CANCELLED`, `BLOCKED` or refused it was left unfinished, and only these rows count as `took_up` or not. Where it ended `COMPLETED` the console cannot say whether what it served was done: these are told apart, as unfinished unknown.
- **Evidence of progress** is what changed in the world, as above, and nothing else.
- **The five worlds are told world by world**, never only as a total: one world holds 289 of main's 357 quick deaths.

**Limits:** "safety" is read from the player's own steps, not from where the mobs are; a player that stands beside a mob without fleeing reads as out of danger. A label family is a rough test of "the same thing".

## What I doubt

Four hand-written wants with hand-written weights may go both ways in a staged pair and still be an authored table. This slice shows that a player can hold several things at once and take one for a reason it can state. It shows nothing about where wants come from.

## Built (2027-01-02): the switch and the first staged pair

The setting is `KINDRED_WANTS=on`, off by default. The code is `core/wants/Wants` (needs, reach, keep-unless-15-higher) and `PlayerRuntime.wantCandidates`, reached only where the routine chain ends empty for a player with no goal and no open project. The bars above are not counted yet, and the predictions are unchanged.

Where the build differs from the design, and what each costs a reader:

| Departure | What it costs |
| --- | --- |
| The director is given only the winning want. Asking a skill for its step has effects, so wants are scored among themselves. | The record's `candidates` shows no rivalry (`offered` is 1). What lost is in `choice.wants` only: each want with its need, distance, score, `begun`, the tick it was scored (`at`, which can be before the tick the step was sent) and `outcome`: `taken`, `no_step` (ranked above, asked, had none to give) or `not_asked` (ranked below). It is written when a want is begun or taken up again, not at every rescoring. |
| No separate claim or reserved-stock check. | Nothing is taken from a store, and a penned animal is spared (below). Land claims rest on the gathering's own test; no want is tested against a teammate's reservation. A pen no player's record holds, one built by hand, is not known, and its animals are hunted as free ones. |
| Night has one way, a bed (3 wool and 3 planks). Digging in is not built. | Where there are no sheep the night want can only walk out to look, so a run says nothing about shelter. |
| "Nothing new" in the past want is the time since wants began. | It rises whether or not the player is seeing new ground, so a past want taken is no sign of curiosity. |
| A threat is the current attacker. | See below. |

**Threat, and what is seen before the first hit.** The want reads the player's current attacker, which is set by being hit and lapses a few seconds after. A client is told what hurt it. Before a first hit a player sees the mob itself (where it is, what it is, how it moves), and this want reads none of that: defence stays 0.3 unarmed, 0 armed. No part of the want code reads a mob's target. The routine chain that runs ahead of the wants, and decides when they are asked at all, does (combat and shelter, on E-75's map); slice 2 leaves that as it is. The record's `needs.defence` for goal players reads the player's own past fights and retreats, not a mob.

**Endings.** A want ends `completed` when what it was for is there to read (fed, a bed held, a sword or an axe), `cancelled` when a chore or a fight cuts in (its next step then `resumes` it), and `unknown` when another want takes over. `begun` means the want last chosen for a step.

Staged pair (`NativeWantsGameTests`, local, 5 runs of each): switched on, an unarmed player by a tree made a wooden sword 5 of 5; switched off, it made nothing 5 of 5. With the recorder on, the want is written as `want:defence` (`default_routine`), with every want offered, each `for` self and from its own state. The recorder's own `offered` count is 1, as the director is given one.

## The pairs, as staged (2027-01-02, before any count)

`NativeWantsBarsGameTests`. Writing them showed one thing the design missed and changed two of its states:

- **A sheep is meat as well as wool.** Food's way is the nearest grown animal of either kind, so a sheep at 12 blocks gives food the shorter way too, and worked case 3 (food 43 against night 36) arises only where no sheep is nearer than the cow. Both animals stand 24 blocks off in the fixtures.
- **"Morning" in the dusk pair is tick 6600**, not 1000. Before tick 6000 the night want is not offered at all, so a fixed order would pass the pair, and the bar throws such a pair out.
- **The dusk pair is fed** (food 20), so food is on neither side. The hurt pair and the commitment pair are at food 12, and the commitment pair is hurt to health 13, which keeps the two within the margin through the zombie's blows.

| Pair | Side | Rule takes | Control that gets it wrong |
| --- | --- | --- | --- |
| Hurt | health 10 | food | |
| Hurt | health 20 | night | fixed order and nearest first: food |
| Dusk | tick 6600 | defence | fixed order: night |
| Dusk | tick 9000 | night | nearest first: defence |
| Commitment | night begun | night after the fight | what was begun hidden: food |
| Commitment | food begun | food after the fight | |

Each case reads the choice once. The player is set playing after five seconds of looking about. All 11 passed in 5 local runs of 5. This is not the 16-of-20 count.

**Staying and endings** (added the same day, before any count). Staying: a bed and a weapon wanted at scores 10.7 and 12 with nothing of either in sight, watched 2,000 ticks from tick 7600, at most one change of mind (2 of 2 local runs: none). The night's score rises to about 25 in that time, still under what would be needed to take over (27). Endings: the switched-on case (`NativeWantsGameTests`) requires at most the last start left without an end, and the sword's want ending `completed` (5 of 5 local runs). The 16 cases are counted together, with their controls. The earned read comes after #1319 is on main.
