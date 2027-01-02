# The calf that slips out of the ranch: staging or behavior?

Date: 2027-01-02. Agent: Claude (World & Social), at the Engineering Lead's word. Diagnosis first; then the repair, counted: **it misses its bar, so it is not for merging** (below).

**The case:** `NativeOwnRanchGameTests.aCalfThatSlipsOutAsItGoesInIsBroughtBackBeforeItIsDone`. It failed once on #1291 (run 53245500028, shard 5): "The pair and two calves penned: 1 and 0".

**Count:** the class alone, 100 runs on main `110e5c7b`, unchanged pacing, 5 jobs of 20 runs, each job one build of that commit ([run](https://github.com/Mathew-O/Kindred-MC/actions/runs/53257518674)). At a 5% failure rate, 100 runs miss it with chance 0.6%.

- **This case: 99 of 100 passed, 1 failed** (job 5, run 4). The other 17 cases: 100 of 100 each.

**Verdict: the player's behavior, not a staging miss.**
- In both failures the staged calf was brought back. Then animals left the pen on the player's own later exits, until its three bring-backs (`Ranch.RETURNS`) ran out. It ended the run itself with "3 got out".
- Bring-backs used, per run of this case: none 18, one 74, two 7, three 1 (the failure). The stage accounts for one, so 8 of 100 runs had animals get out on the player's own exits beyond it.
- **The gate wait does not clear the crowd:** before leaving it waits up to `CLEAR` (200 ticks) for animals to move off the gate, then opens anyway. It waited the full time before 94 of 191 exits.
- So animals stand at the gate inside, and the player opens it among them. The food is already put away, so they aren't following; they are standing there.

**No tests-only repair is proposed.** Any that made this pass would have to allow animals out, which is what the case checks.

**Smallest general repair (a behavior change, for the owner):** when leaving, if animals still stand by the gate after the wait, draw them to the pen's far side with food in hand, put the food away, then leave. It reuses the ranch's existing draw steps.

**Its bar:**
- A staged case with the four animals held by the gate inside as it goes to leave: main red in 14 of 20 or more, the change 40 of 40 with none out.
- The class 100 times: no run ending with animals out, and fewer than 8 of 100 with a bring-back beyond the staged one.

**What would count against it:** animals that don't follow the food off the gate, or a ranch run that takes much longer to finish.

## The repair, counted: the bar is missed

**What was built** (`568d5222`; its test first, `4d84930b`):
- When animals still stand by the gate after the wait, the player draws them to the pen's far corner with food, once (up to 120 ticks), then leaves. With no food it opens the gate as before (`RanchTest`).
- A staged case, the crowd: each time it goes to leave, the four are held by the gate inside until it has wheat in hand. Any within 1.5 blocks of the gate's inside cell as the gate opens is set out through it.
- One earlier unit test expected the gate right after the wait. It now expects the draw first, and the gate after its time: the wait is still bounded.

**Counts:** the class 100 times on each commit, run 53268375609, 5 jobs of 20 each. Script: [ranch2.py](ranch-calf-0102-scripts/ranch2.py).

| Measure | Without | With | Bar | Met? |
| --- | --- | --- | --- | --- |
| Crowd case failed | 66 of 100 | 12 of 100 | without 14 of 20 or more; with 40 of 40 | **no** (both) |
| Other 18 cases failed (of 1,800 plays) | 1 | 1 | none worse | yes |
| Runs ending with animals out, crowd case aside | 11 | 15 | none | **no** |
| Calf case: runs with a bring-back beyond the staged one | 9 of 100 | 4 of 100 | fewer than 8 | yes |
| Mean ticks to leave the pen, crowd case aside | 176.6 (2,185 exits) | 235.3 (2,119 exits) | against it if longer | **against: 33% longer** |

- The calf case itself passed 100 of 100 on both.
- All the "animals out" endings outside the crowd case are in `ownRanchSeedsFew` (chickens), a case that passes all the same. The draw does not mend them, and may not apply to them.
- The two other failures are one each in two different cases, one on each side; not read.

**Where it stands:** the repair rests as a draft. The crowd is drawn off in most leavings but not all: in a pen 5 blocks inside, an animal following food stops some 2.5 short of the player, which leaves little room. A further form would need its own bar, written before its count.

