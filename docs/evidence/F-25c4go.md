# F-25c4go — A block hidden only by a plant: the plant first

Date: 2026-12-27
Agent / branch: Claude (REFACTOR), `claude/f25c4go-grass-in-line-1227`, on main `4e1099641` (train 76), at the lead's word
Status: in review, every bar met: the cases 40 of 40, the classes clean, its gate passed. Read by the lead; main with train 79 in

## The fault

On main-t76's seed 404 Kindred stood at -19, -48, -74 for 72 minutes, from tick 202,820 to the end, with a pickaxe and its lit portal six across and four down. It stood in tall grass. Every dig of the way it made was refused as "out of sight", the line to it meeting
the tall grass round its own eyes; the cell was set aside for longer each time (12 refusals in all, the last ones 5 minutes apart), and it waited. Rock lay on two sides and its own cover from a skeleton on the other two.

- **Where the line is asked:** `NativePlayerBody.miningEligible`, as each `native_break` is made.
- **Who cleared such a plant already:** the carried bed's room (F-25c4di1k) and the two stair digs (F-25c6k24f, F-25c6k26), by `coverOnLine`. A made way and the digs of a hole-up did not.
- **How often:** 26 refusals by a plant, a vine or snow in main-t72c, t73, t74 and t76, nearly all of a made way. Portal blocks and full blocks such as sand are not counted in it.

## The rule (the lead's)

A dig whose block is hidden only by a plant or a layer of snow brushes that off first, and breaks the block once it is seen.

- **One place for every dig:** `PortalRunCampaign.next`, where each step goes out (`coverFirst`). The step is given again by the plan as before; nothing is broken unseen.
- **What may go** (`wildCover`): grass, ferns, dead bush, snow layers, vines, glow lichen, sculk vein, and hanging and Nether roots and sprouts. **Never** a crop, sapling, flower, torch, rail or sign: the edit rules don't refuse those, so they are named by leaving them out. This now holds for the three older callers too.
- It must be in reach, without collision or fluid, 0.2 hard at most, and allowed by the edit rules. One that would not go is set aside and the dig asked for as before.
- **Not while it climbs,** on a vine or a ladder: the first thing in its line may be what it hangs on. The dig goes out as before.
- **An end to it:** three covers at most taken off for one block, counted as each is off and not as the step is given, and forgotten when it hasn't had one off for 6,000 ticks. Then the dig is given as before, refused and set aside: a vine that grows back holds nobody.
- Its line: "F-25c4go: … brushes the tall grass off at … first, which hides …", once a spell.

**With F-35c2 and F-35c3 (train 77):** the player keeps to a made way by how its steps end. A brush carries the step's own name, so it would have been taken for a step of the way done with nothing gained, or for the way's end where the plant would not go.
It is neither now (`StrongholdLeg.wayOf`, `KeptWayLegTest`): no verdict on the way, and no headway; the dig comes after it. The kept climb is told as its step is given out, before a brush is put in its stead, and judges by height and time alone: nothing to change there.

## The recorded moment

404's own ground at tick 206,580, played as a corpus scene for 3,600 ticks (it must leave the 8 blocks round it).

- **As recorded:** still there with the rule, 2 of 2. Its two digs were set aside by then for another 4,050 ticks, longer than the scene, so no dig is given and the rule has nothing to act on.
- **With those two refusals taken out of its memory:** out **3 of 3** with the rule, **0 of 3** on main (four digs refused each time). It brushes the grass off and digs out.

So the rule keeps a player from getting into this. A player already in it waits for its digs to come round.

## Is it reached by the corpus?

Yes, a little. In twelve whole runs already played (gate 52003738450, six a side, neither with this rule) the refusal it acts on stands once in each of seven, always at a hole-up's dig down, under snow or a fern. So it gets a gate of its own (the lead's word: none only if six runs had none).
The narrower list also touches the older callers there: sugar cane was brushed off three times.

## Bars, set before the count

STAGED (`NativeCoverInLineGameTests`): two cells for the player in rock, the plant in both, its portal in a cave of its own, two blocks of rock off and four below.

| Case | Main | With it |
|---|---|---|
| In tall grass: through its portal within 3,600 ticks | at least 7 of 10 fail | 40 of 40 |
| Guard, in sugar cane: whole after 3,600 ticks, a dig having been refused for it | – | 40 of 40 |
| Guard, in a rose bush: the same | – | 40 of 40 |
| Guard, by the step given out: with ripe wheat, then a torch, in the line to a block, the dig itself and not the plant; with tall grass the grass, but not from a vine it hangs on, and once three are off no more | – | 40 of 40 |
| Guard, by name: 25 blocks people plant or put down are left alone | – | 40 of 40 |

- **The classes beside it, three times each, clean:** `NativeBedRoomCoverGameTests` and `NativeUnderSnowGameTests` (the three older callers' own cases), `NativeGapJumpGameTests`, `NativeSealedPortalGameTests`, `NativeSnowSiteGameTests`.
- **The gate (the lead's):** its own, on the head with train 77.

**The count: met.** Run 52034090197, `42f62f975`, before train 77 and with it the change to `wayOf`: all five cases **40 of 40**. In tall grass through its portal after 186 to 292 ticks, the median 191, with no dig refused. Main, or the rule taken out: that case fails **10 of 10**.

**The classes: met.** On `6ce969570`, with train 77 and the change to `wayOf`: 40 cases three times each, clean (run 52034651830).

**The gate: passed.** Run 52035490466, `6ce969570` against main `2dd9f2885`, three whole runs a side and 498 scenes: 113.7 failing a run with the rule, 116.3 on main (p 0.745); no kind of death over its threshold; the eleven scenes played ten times a side all under theirs.
The rule acted once in each of the three, always at a hole-up's dig down: snow twice, short grass once. So the gate says "no broad harm" for a rule seldom reached there, and no more.

**With train 79 in** (`2717a08a0`): its changed lines as before the merge; its five cases and `NativeUnderSnowGameTests` once, green.

**Trials, uncounted.** With the rule: through its portal in 188 and 190 ticks with no dig refused; the cane and the roses whole with six and eight refused; all five cases green twice, the two older classes once. With the rule taken out the grass case fails 10 of 10.
**The guards can fail:** with sugar cane put on the list, the cane is brushed away and the guard by name fails too.
