# The calf that slips out of the ranch: staging or behavior?

Date: 2027-01-02. Agent: Claude (World & Social), at the Engineering Lead's word. Diagnosis only: no code or test changed.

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
