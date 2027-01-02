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

## Results

2027-01-02, `391058dc`. [40 runs](https://github.com/Mathew-O/Kindred-MC/actions/runs/53292602308) of `NativeExperienceGameTests`; [five worlds](https://github.com/Mathew-O/Kindred-MC/actions/runs/53292600884), the seeds of the choice record.

| # | Result | Met |
| --- | --- | --- |
| 1 | 280 of 280 cases, the staged purpose ending `completed` in all 40 runs | yes |
| 2 | Same steps recorder off and on, 40 of 40 (a shut-in player only) | yes |
| 3 | Below | reported |
| 4 | 0 silent starts; 15 open at the stop | yes |

Five shards pass `experience.py` with no event lost; `choice_labels.py` relabels 2,231 starts, none differing.

**Goal starts: 2,189, over 30 purposes** (the whole goal was one long step before). `completed` 1,746, `cancelled` 418 (379 for another step of the plan, the rest interrupted), `blocked` 4 (set aside), died 6, open at the stop 15.

**What `completed` means, and doesn't.** All 1,746 are `by: left_plan`: the plan no longer held the purpose. None was checked in the world. Where the planner took another way, that reads as completed too; `seek_food` (8 of 26) is the likeliest case. Count it as "the plan moved past it", not as success.

**The count of starts is not a count of choices.** Smelting alone is 693 of them: waiting on a furnace and collecting from it take turns (`await_smelt` 348, most cut for another step; `collect_smelted` 345, nearly all completed). A reader comparing players should group or leave out such pairs.
