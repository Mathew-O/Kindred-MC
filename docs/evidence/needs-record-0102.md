# F-26e3: a goal player's needs, written and not acted on

2027-01-02. Asked for by Design through Engineering: to show how often a player walking to a goal passes by a need. Log only, with the choice record; nothing reads it to decide.

With each start of a goal player, and every 600 ticks at a decision: `needs` with `food`, `night` and `defence` from 0 to 1 by the formulas of the [slice 2 design](../proposals/wants-first-slice.md), `past` unknown (state can't tell it), `for: self`, `source: own_state`. No ways to meet them and no distance, so this is not a want and not a score.

## Bar, written before any count

| # | Measure | Bar |
| --- | --- | --- |
| 1 | Staged: health 10, food 12, no weapon | the start and a checkpoint carry the needs, food 0.75, 40 of 40 with the class |
| 2 | Recorder off against on (the shut-in case) | the same steps |

**Limits:** checkpoints fall only where a decision is made, so a player long at one skill is sampled less. A threat is known only from its own choice to fight or fall back, and only while the record has been on since the game started: **a `defence` of 0.3 does not mean no mob came.** A bed of its own further than 64 blocks counts as none.

## Results

2027-01-02, [run 53303227301](https://github.com/Mathew-O/Kindred-MC/actions/runs/53303227301), `173e61e6`: `NativeExperienceGameTests` 40 times, 280 of 280 cases, the staged needs among them (bar 1); the shut-in player's steps the same off and on in 40 of 40 (bar 2). `choice_labels.py` relabels 80 starts from the logs, none differing. Not run: any earned play, so how often a player passes a need is not yet known.
