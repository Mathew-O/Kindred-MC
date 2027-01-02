# F-26e2: how each step of a goal ends

2027-01-02. Log only, with the choice record (F-26e1); no change in play. Asked for by Engineering: in five games the whole goal was recorded as one long step, 0 completed and 50 cut short.

## What is written

- A **start per purpose** of the plan: the step it gave a task for (its action and item, as `privileged.choice.purpose`). `intention` stays `goal:step`.
- Its **end**, once the goal's next purpose is seen: `blocked` (`set_aside`) where the campaign set its task aside; `completed` where the plan no longer holds it (`by: left_plan`, not checked in the world); `cancelled` (`another_step`) where the plan still holds it. Death and interruption as before.
- A step the campaign gives outside its plan (night, the way out, the watchdog's moves) starts nothing: it counts with the purpose before it.

## Bar, written before any code

| # | Measure | Bar |
| --- | --- | --- |
| 1 | Staged: a player gathering logs is given the logs | a start naming the purpose, then `completed` for it, 40 of 40 with the class |
| 2 | Recorder off against on (the shut-in case) | the same steps |
| 3 | Five worlds, the same seeds: goal starts ending `completed` or `blocked` | reported, with `cancelled` and open apart; no bar, since nothing says what it should be |
| 4 | Every start still has an ending | at most 1 in 10 silent |

**Against it:** a purpose leaves the plan without having been reached (the planner took another way), and reads `completed`. `by: left_plan` marks every such row, so a reader can set them apart.
