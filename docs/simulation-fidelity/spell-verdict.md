# The simulator's own verdict on a stuck spell

2027-01-02 · Simulation · branch `claude/sim-stuck-verdict-0102`, from main `c8967efe3`
Status: built at the Engineering lead's word; its definition and what would count against it were settled before any code. **Scored on old scenes the simulator's rules were tuned on: not held out.** No cohort scene was captured or used.

**In short: the simulator now answers every stuck spell, where it left 63 of 86 open. By the labels of 22 December two of the three things that count against it hold, by those of 28 December none does. The wrong answers come from how it plays, not from how it judges: it most often stays stuck fetching water.**

## The verdict

As the native replay judges (`ReplayGameTests`, F-27a21, F-27a22), from what happens first:

1. **Gained, passes:** a counter its route needs stands higher than ever before, before any death and within its time. The simulator already read these counters for its own watchdog, as the campaign does; the verdict never got them. The native replay ends there, so a death afterwards is not in it.
2. **Dead, fails.**
3. **Out, passes:** over 8 blocks off at the end, and for half its time, ticks with no step left out.
4. **Else fails.** It is never UNAVAILABLE.

Java says the gain in its trace (`gain`, trace format 3) and Rust judges the same: **417 of 417 strict matches.** No play changed: every scene's survival and every verdict on a death is as before.

## Two sets of labels

| | `baseline.json`, as it was | `labels-main-a7ef2cc3d.json`, new beside it |
| --- | --- | --- |
| Made from | Six runs of 22 December, runs 51054637434 and 51079454790, main `5395c9f0` with F-27a10 | Six runs of 28 December: main `a7ef2cc3d`'s side of gates 52268055773 and 52282290253, the first two of five against that main. Chosen before the score |
| Rule for a spell | Before F-27a21 and F-27a22 | The rule of today |
| Scenes | 472 | 498 |
| Spells with one answer in all six, on ground | 86: 67 pass, 19 fail | 84: 74 pass, 10 fail |

The old set is not touched.

## Score

Three readings of the same play. 95% by drawing whole seeds again.

| Labels | Reading | Failures caught | Passes called pass | Agree | Balanced accuracy |
| --- | --- | --- | --- | --- | --- |
| 22 Dec | Alive at the end (till now) | 1 of 19 | 63 of 67 | 64 of 86 | 0.496 [0.455, 0.557] |
| 22 Dec | Not out = failed, no counters | 16 of 19 | 15 of 67 | 31 of 86 | 0.533 [0.420, 0.595] |
| 22 Dec | **Its own verdict** | **9 of 19** | **46 of 67** | 55 of 86 | **0.580 [0.489, 0.718]** |
| 28 Dec | Alive at the end (till now) | 0 of 10 | 71 of 74 | 71 of 84 | 0.480 [0.466, 0.500] |
| 28 Dec | Not out = failed, no counters | 9 of 10 | 21 of 74 | 30 of 84 | 0.592 [0.529, 0.657] |
| 28 Dec | **Its own verdict** | **5 of 10** | **55 of 74** | 60 of 84 | **0.622 [0.486, 0.785]** |
| 28 Dec | *One native run in its place, added later the same day: [the ceiling](ceiling.md)* | 9 to 10 of 10 | 70 to 74 of 74 | 80 to 84 of 84 | 0.943 to 1.000 |

Always guessing "pass" agrees on 67 of 86 and 74 of 84: the verdict does worse than that on agreement, as every reading does.

**Against it, as set beforehand:**

| | 22 Dec | 28 Dec |
| --- | --- | --- |
| Balanced accuracy below 0.60 | **yes**, 0.580 | no, 0.622 |
| Under half of native passes called pass | no, 69% | no, 74% |
| Under half of native failures caught | **yes**, 47% | no, 50%, just |

By the bars sealed for a fresh cohort it would be undecided on both: the intervals hold 0.70, and there are fewer than 20 failures.

**Which is the right comparison: 28 December.** The verdict follows today's rule, and the old labels are from the rule before it and from another build. Of the 472 scenes in both, 108 have another label now, 19 of them from pass to fail or from fail to pass. But it has ten failures, so one scene moves the caught share by ten points. Neither set can show the simulator useful.

## Whose fault the wrong ones are

By the 28 December labels 24 of 84 are wrong. The rule is the native one, and the gains are real ones: of the 49 native passes where the simulator gains, 48 gained in the native runs too. So I lay all 24 to the play; a fault in reading the counters is not ruled out for the other.

| Native | Simulator | Scenes | What it was at |
| --- | --- | --- | --- |
| Passes | Stays stuck, alive | 17 | |
| Passes | Dies | 2 | |
| | *of those 19, its last step* | | fill a bucket with water 8; cast the frame 5; gather logs 5; mine iron 1 |
| Fails | Gains | 5 | 4 cast obsidian for the frame at once, where the native player can't; 1 fetches logs |

By the 22 December labels 31 of 86: 18 stay stuck, 3 die, 8 gain and 2 get out.

**The largest class is water for the bucket, 8 of 24.** That is what to mend first for spells.

## Again

```sh
kindred replay --all --backend differential --out OUT --jobs 4
python3 tools/sim/spell_verdict.py OUT/sim/report.json --labels old=tools/corpus/baseline.json new=tools/corpus/labels-main-a7ef2cc3d.json
```

`--before` takes a report from before this change, for the middle reading. [The numbers](spell-verdict-results.json).

## Left

- The sealed page for the fresh cohort scores a spell by survival where the simulator has no verdict. It has one now, so `cohort_score.py` should read it. To be written under that page's "After sealing" once it is on main.
- Retiring the old labels is the owner's to decide.
