# Probe card: e40c11r-97a9e8f

Committed 2026-12-22, before the batch starts and before any seed of e40c12r had finished, so the rule below was written
without seeing either batch. Written by Claude (RUNNER 2) at the lead's word; run by CI SPEED on GitHub's runners, one
seed a job; read and filed by RUNNER 2.

**The question.** On four seeds in the container, Overworld deaths went from 9 (e40c11, `97a9e8f7`) to 24 (e40c12,
`6927f5d8`). Is that a real rise between the two builds, or four seeds' luck?

| | |
| --- | --- |
| Build | main `97a9e8f7d148374951ae40e6f36debee933b5236`, e40c11's build |
| Compared with | e40c12r-6927f5d (main `6927f5d8`, train 53), the same workflow and harness commit |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length | 288,000 ticks each (four game hours; 40 seed-hours in all) |
| Scenario | `goal=dragon; ticks=288000` (earned; strategist off, no key). **No `cap`:** see below |
| Main measure | Overworld deaths a game hour, by seed (a seed's Overworld deaths, all three players, over 4) |
| Second measure | Overworld first deaths by seed, 0 to 3: players whose first death of the run was in the Overworld |
| When | after e40c12r's last seed, at most five seeds at once. e40c13 does not wait for it |
| Stop rule | none on results: all ten seeds run. A seed cut by its runner is not counted and is re-run whole on the same build |

## The one difference in the scenario

`97a9e8f7` is older than the `cap` key (E-40c12a, train 53) and refuses a scenario that has it. It runs on the default
allowance, two hours of real time a day. A runner plays a seed in about 35 minutes, so the allowance cannot run out. A
seed that shows any out-of-allowance line all the same is not counted and is re-run.

## The rule, set now

Each seed gives one difference: e40c12r's Overworld deaths less e40c11r's.

- **The rise is real** if both hold: the exact one-sided signed-rank test on the ten differences gives p of 0.05 or less,
  and the median difference is at least 1 death a seed (0.25 a game hour). The test ranks the differences, so one seed's
  respawn spiral counts as one seed, however many deaths it adds.
- **Otherwise it is not confirmed**, and we say so and move on.
- **The second measure** gets the same test and does not change the verdict. If the rise is real and first deaths rose
  too (p of 0.05 or less), players meet more danger. If first deaths did not, the rise is reported as seen only in all
  deaths, so more likely in the repeats.
- Reported beside them, deciding nothing: the totals, killers, armour at death, and deaths per player-hour spent in the
  Overworld (players who are in the Nether cannot die in the Overworld).

The dimension of a death is read from its replay. The test is [pairtest.py](pairtest.py).

**What it can see.** Simulated (20,000 batches a case, deaths a seed drawn from a negative binomial, dispersion 1.5 to 6):

| True Overworld deaths a seed | How often the rule says "real" |
| --- | --- |
| No change (2.25 or 6 in both) | about 4% |
| 2.25 to 4 | 27 to 46% |
| 2.25 to 6 (the container's size) | 59 to 89% |

So a rise of the size the container showed would probably be caught, and a smaller one could well be missed. "Not
confirmed" will not mean "no rise".

## If it is real: the midpoint, picked now

**Main `a0b247e4eeecae92d4a8d6ad789ec24a980b7d1d`** (train 50), on the same seeds and scenario as this batch. Seven trains lie between the
two builds; the merges that change play fall evenly round it:
- **Up to it:** #733, #738, #748, #746, #757, #747.
- **After it:** #726, #764, #766, #768, #772, #760.

It is compared with each end by the same rule. The rise is placed in the half where the rule says "real". If it says so
for neither or for both, the rise is not placed, and that is what gets reported.
