# F-26e3: a goal player's needs, written and not acted on

2027-01-02. Asked for by Design through Engineering: to show how often a player walking to a goal passes by a need. Log only, with the choice record; nothing reads it to decide.

With each start of a goal player, and every 600 ticks at a decision: `needs` with `food`, `night` and `defence` from 0 to 1 by the formulas of the [slice 2 design](../proposals/wants-first-slice.md), `past` unknown (state can't tell it), `for: self`, `source: own_state`. No ways to meet them and no distance, so this is not a want and not a score.

## Bar, written before any count

| # | Measure | Bar |
| --- | --- | --- |
| 1 | Staged: health 10, food 12, no weapon | the start and a checkpoint carry the needs, food 0.75, 40 of 40 with the class |
| 2 | Recorder off against on (the shut-in case) | the same steps |

**Limits:** checkpoints fall only where a decision is made, so a player long at one skill is sampled less. A threat is known only from its own choice to fight or fall back. A bed of its own further than 64 blocks counts as none.
