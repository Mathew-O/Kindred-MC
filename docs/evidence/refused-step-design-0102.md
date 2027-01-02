# One rule for a step refused for now? No: repair F-22c250 on its own

2027-01-02. A design page, asked for before any code. The rule considered: a refused step isn't asked again until what refused it changes, waiting doesn't count against it, and after a time the player moves on and says so.

**The test, set beforehand:** do the costliest repeated steps fit it? The figures and what refused each are Simulation's ([page](https://github.com/Mathew-O/Kindred-MC/blob/406331e9/docs/evidence/eval/e40c22-lost-time.md)).

| Step (e40c22, ten three-player games) | Minutes | Does the rule give time back? |
| --- | --- | --- |
| Wait at the portal for food | 144 | No. Night ends by itself; the rule would only ask at a better moment |
| Echo in a hole, no route out | 144 | No. Nothing changes, and nothing else is on offer: it needs a way out |
| Echo under the Nether's roof | 43 | No. The same |

| Step (eight-player games) | Seconds | Fits? |
| --- | --- | --- |
| Walk to fallen food | 8,837 | No. It is not refused: it ends where the player stands |
| Sol's walk off its site | 3,918 | In part. Its cause is the means, repaired as E-08c1 |
| Echo's pillar on another's land | 1,951 | Yes |

**Verdict: not worth building.** One of three fits in the eight-player games and none in e40c22. In two of the e40c22 cases the lack is a way out, which no retry rule supplies.

## F-22c250's own repair (proposed, not built)

**What happens now** (`BuildRunner`, read at `c8967efe`): a placement refused three times with a mob in the cell sets the block aside. When the rest is built it is tried again for five rounds (`OBSTRUCTED_ROUNDS`), each after a two-second wait, and then the build ends without it. An animal that stays about ten seconds costs the pen its gate or a post for good.

**Proposed** (Engineering's shape, 2027-01-02): the block is tried again once the cell is free, with other work meanwhile, up to a time limit (two minutes proposed). The pen is not given up for it, and is not complete without its gate. At the limit it says what stood there.

| Against it | |
| --- | --- |
| Other work can carry the player far off, and the walk back costs more than the wait would have | To be measured in the staged case |
| A base or a hall is retried the same way | The change is in `BuildRunner`, so every build takes it |

It starts after E-08c1's count. The shared rule is kept as an idea, to be looked at again if a third case turns up.

**Staged first:** an animal held in a fence post's cell for 30 seconds, and another in the gate's, then let go. Main should end without the block; the repair should place it. A third case with the animal never let go must end, and say so, within the limit.

## Not shown

How often F-22c250 happens outside CI (two reds are recorded), and whether an animal in play stands longer than two minutes.
