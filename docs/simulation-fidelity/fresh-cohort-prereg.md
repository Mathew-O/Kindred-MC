# The fresh cohort: what would count, written before it is captured

2027-01-02 · Simulation · branch `claude/phase5-fresh-cohort-bar-0102`, from main `110e5c7b`
Status: **sealed 2027-01-02. The Engineering lead accepted the bars for each kind and the sizes: 54 games for deaths, 20 for spells. Nothing captured, no cohort scene exists; the capture waits for the lead's go.** Nothing above "After sealing" changes from here on; a later change is added there with its date and reason.

**The 0.617 told so far joins two kinds: deaths 0.693 (25 of 35 native failures caught) and stuck spells 0.497 (1 of 19, with no verdict of the simulator's own on 63 of 86).**

## What the history says once it is taken apart

The simulator was run again on the 417 ground scenes: 199 of 284 agree, balanced accuracy 0.617, 26 of 54 native failures caught, as reported. That one number joins two kinds of scene that have nothing in common:

| | Scenes | Agree | Always the majority | Failures caught | Passes called pass | Balanced accuracy, 95% |
| --- | --- | --- | --- | --- | --- | --- |
| Deaths | 196 | 133 | 161 | 25 of 35 (71%) | 108 of 161 (67%) | 0.693 [0.596, 0.836] |
| Spells (stuck) | 86 | 64 | 67 | **1 of 19 (5%)** | 63 of 67 (94%) | 0.497 [0.455, 0.557] |
| Both, and 2 wakings | 284 | 199 | 230 | 26 of 54 (48%) | 173 of 230 (75%) | 0.617 [0.565, 0.686] |

- **On a spell the simulator mostly has no answer.** For 63 of the 86 its own verdict is UNAVAILABLE. The score then asks whether the player lived, where the game asks whether it got out.
- **So the mixed score moves with the mix.** Today's games give four stuck moments above ground for each death; the history has under one for each two deaths. The unchanged simulator, no worse at either, would fall to about 0.54 mixed (0.52 without the cap below). Below 0.60 would then look like calibration that hasn't generalized, and wouldn't be.
- These figures are on scenes the rules were tuned on. Fresh ones should be expected to come out lower.

**So deaths and spells are scored apart, and the bars are on each. The mixed figure is told, with no bar.**

## Scenes

- **Worlds:** seeds from `kindred-simcohort-v1-N`, N from 1 up: the first four bytes of the label's SHA-256, big-endian, top bit cleared (E-73's way). The first 120 were checked: no two alike, none in any tracked file, none of E-40's reserved three, E-73's ten or today's f26e five. The first five: 224767043, 238597465, 790606290, 743798149, 144428224. Taken in order, none skipped for what it gave.
- **Games:** `e40-probe.yml` as the ladder runs it: three players, `goal=dragon`, 288,000 ticks, `cap=24`. Batch name `simcohort-v1-…`; it counts toward no E-40 rung. The training archive copies every probe: Research Data is asked to hold these seeds apart.
- **From each game:** every death and every spell caught in the Overworld. At most 8 of a kind from a seed, the first by SHA-256 of the scene's id, as one stuck player can give thirty of one place. Wakings and Nether scenes are out: the simulator has no ground for them. A scene with a block the simulator doesn't know is out, and counted.
- **No simulator output is looked at till the cohort is closed.** Choice and stop use the capture and the game's own results only.
- **Native label:** six runs of the corpus gate on the cohort's commit. Pass or fail only where all six agree, as in the history. The intermittent ones are counted and told.
- **Frozen:** the game and the simulator at one commit, main at the go. The scorer is `tools/sim/cohort_score.py`, committed with this page. It gives the table above from the history.

**To be made first:** `fresh-cohort-capture.yml` checks seeds and prints a plan; it has no step that captures anything. The path above uses tools that exist (`e40-probe.yml`, `tools/corpus/import.py`, `corpus-gate.yml` with `baseline_only`), but they haven't been joined. They are rehearsed on already known scenes, so a fault costs no cohort scene. The cohort's scenes stay on a branch of their own and don't join the corpus before the score.

## Measures

For each kind, with its counts: balanced accuracy, 95% by drawing whole seeds again (10,000 times); native failures caught, with Wilson's interval; agreement beside always guessing the majority, with Wilson's interval. Told with no bar: spells by the simulator's own verdict and how often it has none; the tiers of `confidence.py`; the mixed figure; Rust–Java parity.

## Bars, for each kind

| Result | When | Then |
| --- | --- | --- |
| **Useful** | At least 20 native failures; balanced accuracy's lower bound above 0.70; more than 65% of native failures caught | The simulator may rank and screen ideas of that kind before native runs. Native Minecraft still decides everything |
| **Not useful** | At least 20 native failures; the **upper** bound below 0.70 | No screening with it for that kind. Next work is that kind's largest class of divergence, on the old scenes, not more scenes |
| **Undecided** | Anything else | Said so. No bar moves, no screening. If the point is below 0.60, the largest class of divergence is next as well |

The verdict asks for the interval, since with few failures a point below 0.60 comes by luck: with 7 failures 18% of the time for a simulator as good as the history's on deaths, with 20 failures 5%.

**Scored once.** No rule, threshold or weight is changed on these scenes afterwards. Once scored they are old scenes.

## What it costs, and what each size can decide

From the last twenty ladder games (e40c20, e40c21): 2.9 Overworld deaths and, with the cap, 6.3 spells a game; a game takes about 50 runner-minutes. From the history: 13% of deaths and 16% of spells fail in all six runs. Labels add about 2 runner-hours for 300 scenes.

| Games | Runner-hours | Deaths: native failures to expect | Spells: native failures to expect |
| --- | --- | --- | --- |
| 20 | about 19 | 7: **cannot be decided** | 20 |
| 54 | about 50 | 20 | 54 |
| 108 | about 100 | 40 | 109 |

The handoff's 3.5 to 5 runner-hours counts the replays alone, not the games that make the scenes.

Chance to be found useful on deaths (reckoned, seeds taken as no more alike than scenes):

| True failures caught, passes called pass | 20 failures | 40 failures |
| --- | --- | --- |
| 71%, 67% (the history) | 4% | 3% |
| 80%, 80% | 53% | 78% |
| 85%, 85% | 86% | 99% |

## Before the capture, in this order (the lead's ruling)

A fresh cohort is spent once. None is spent on a simulator that has no verdict on a stuck spell.

1. A verdict of its own on stuck spells, from what the native replay judges by. Scored on the old scenes, and labelled as not held out.
2. Deaths, by the largest class of divergence, on the old scenes.
3. `fresh-cohort-capture.yml` made to capture, its estimate with the games that make the scenes in it, and rehearsed on known scenes.
4. The lead's go, then the capture, then one score.

The seeds are taken in order. If both kinds are captured at once, all 54 games serve both: the spells come with the deaths at no more cost. If spells are captured alone, it is the first 20, and deaths later go on from the 21st. **Which of the two applies is written under "After sealing" before the capture starts,** never chosen after a result.

## After sealing

Nothing yet.
