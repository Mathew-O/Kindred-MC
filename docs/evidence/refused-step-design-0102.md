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

## The case and the bar, written before any repair

2027-01-02. `NativePenAnimalInTheWayGameTests`: the 7x7 pen with a cow held on a corner post's cell or in the gateway, let go 30 seconds after the other 23 blocks stand, or never. On `c8967efe` all three fail (one local run each): the build ends at 23 of 24 about 27 seconds after the rest stands, and does not name the cow.

| # | Measure (20 plays a side) | Bar |
| --- | --- | --- |
| 1 | Post and gateway, cow let go | main fails at least 18 of 20 each; the repair builds all 24 in at least 19 of 20 each |
| 2 | Cow never leaves | the repair ends within two minutes of the other 23 standing and says a cow stood there, at least 19 of 20 |
| 3 | Other work while it waits (the goal's chestplate goes on) | every repair play |
| 4 | `NativeOwnRanchGameTests` and `NativeBuildGameTests` | no case fails more with the repair |

**At the limit (proposed):** the fences stay where they are and no animal is in the pen yet, since the ranch leads animals only into a finished one. The ranch is not ended; it comes back to the block after five minutes, as a base does.

**Against it:** other work carries the player out of reach and the pen is never returned to; or a pen with an animal that stays holds the player's ranch open for good.

**What the repair has to reach:** today the routine chain returns as soon as a build or a ranch is open, so nothing behind it is offered while it waits. Letting the chain fall through for a waiting build is the larger part of the change.

## Engineering's shape, and the bar restated before any code

2027-01-02. It replaces the proposal and rows 1 to 3 above; row 4 stands. The routine chain is not touched.

Wait up to 30 seconds for the cell to free. Then set the ranch aside with the come-back it already has (five minutes); with no ranch open, the chain offers the other work. On return the missing block is tried first. Give it up for good only after the third return, and say what stood there. The fences stay; no animal is in them yet.

| # | Measure | Bar |
| --- | --- | --- |
| 1 | Post and gateway, the cow let go within the 30 seconds, and let go after the ranch is set aside | main fails at least 18 of 20; the repair ends with all 24 in at least 19 of 20 each |
| 2 | The cow never leaves | given up only after the third return, saying what stood there; the waiting adds up to about two minutes in all (at most 2,600 ticks) |
| 3 | Between returns | other work done, in every repair play |

Lost animals or items are not at stake in these guards, as no animal is in the pen yet; every failure is read all the same.

**The committed fixture does not yet stage this.** It builds the pen directly; setting aside is the ranch's, so the cases move onto the ranch's own run before any count.

## The cases on the ranch's own run, before any repair

2027-01-02. The ranch as the operator starts it, five cases. On main (`c8967efe` with `2934ddc` merged), one local run: the cow let go 300 ticks after the other 23 stand, on a post and in the gateway, **passes** (main itself waits about 474 ticks before giving up, inside the 30 seconds asked); let go after 1,800 ticks, both fail; never let go, fails, given up after 474 ticks. So main's failing rows are the late releases and the never-leaves case; the early ones are guards. The 24-second wait is left as it is.

**What was not there to use:** a ranch has no come-back. Where its pen cannot be built it is finished for good. The repair keeps the ranch aside itself for five minutes; it is not kept over a restart.

## The repair, and one measure changed before any count

2027-01-02. **Waiting** is the span of the refused placements in each visit to the pen, summed; the first proxy (time from the last block standing to giving up, less three returns) counted the walk back as waiting.

- A ranch set aside is held by the runtime for five minutes and opened again; the routine chain is as before. On a visit after the first, one short round of waiting.
- **The harm named beforehand showed itself:** other work carried the player over 150 blocks off, too far for one walk, and the pen was given up on return. It now walks back in legs before touching the pen; three legs that do not go set the ranch aside again, which counts as a return.
- The first fixture's floor stood two blocks above the world's ground, so a player gone off could not walk back; it is level with it now.
- Not kept over a restart.

Local runs, not counted: the five cases with `NativeOwnRanchGameTests`, 23 of 23 in one run and 22 of 23 in another. The one failure: on the last visit the walk back never arrived, and the give-up said only that; it now says what had stood there too. A player that cannot get back loses the pen, which is a limit of this repair.

## The counted bar, before any counted play

2027-01-02, as Engineering asked. Main plays each case 20 times, the repair 40. Each play is watched 600 ticks past its end: a whole pen stays whole; a pen given up is said once and not taken up again.

| Case | Main red, of 20 | Repair green, of 40 | What it shows |
| --- | --- | --- | --- |
| Post, cow gone at 300 ticks | 2 or fewer (main waits long enough) | 38 or more | guard |
| Gateway, gone at 300 | 2 or fewer | 38 or more | guard |
| Post, gone at 1,800 | 18 or more | 38 or more | the ranch is held and comes back |
| Gateway, gone at 1,800 | 18 or more | 38 or more | the same |
| Cow never leaves | 18 or more | 38 or more | given up only after the third return, the cow named; waiting 2,600 ticks or less; other work between |
| Gone at 1,800, player put 150 blocks off while set aside (staged) | 18 or more | 38 or more | the walk back in legs |

Ranch and build classes, 20 runs a side: no case fails more with the repair.

**Two changes, not one.** The runtime holding the ranch and opening it again is shown by the late cases; walking back in legs by the carried-off case. Only the ranch gets the legs, because only the ranch is what this change sends a player away from: an open build still stops the chain from offering other work, so its builder is not carried off by it. A build too far for one walk for another reason (a bed at home, a goal before it) stops as on main; that is not touched here.

**The 22 of 23** was the never-leaves case: the walk back after the third return did not arrive, and the give-up's sentence left out the cow. The change to it is that sentence alone, no step of play.

**A fault of the repair, found in a local run before any counted play.** While the ranch was set aside, the goal's digging broke one of the pen's own fences. The pen's cells are now set aside from the goal's digging for as long as the ranch is, and every case asserts that no fence goes once the other 23 stand.

## Where it stands, 2027-01-02 14:15 UTC: not ready to count

Seven local cases, one run: 4 pass. Added since the bar: a way up when the player returns below its pen (`climbOut`), a case for it, and every give-up naming what stood there.

- **A finished or given-up pen is broken by its own player.** The watched-on step caught the goal's `native_break` on `oak_fence` right after the ranch ended, in the gateway cases and the never-leaves case. Nothing protects a pen once its ranch is closed, on main or here; the repair only covers the pen while it is set aside. A separate fault, not built.
- **Carried 150 blocks off**, the walk back in legs does not arrive within the case's time: legs are refused, "no walkable route", and the ranch is set aside again. Not yet traced.
- The counted bar's "a whole pen stays whole" stands as written; it fails today for the first reason.
