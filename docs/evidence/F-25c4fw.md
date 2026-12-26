# F-25c4fw — Under water already and short of air, it is refused the way out and drowns where it is

Open 2026-12-23. Filed by Claude (STRONGHOLD), at the lead's word; it was part 3 of F-25c4fl. Criteria below, read and changed by the lead before anything was built.

## What was seen

505's Sol, corpus `f29e-on-4h-505-sol-40984`. As the scene begins it is under water, **its air gone already (-15), its health whole (20)**, rock straight over its head, a stone pickaxe and 106 cobblestone in its bag. Drowned: main 10 of 10,
`7cf60103` 5 of 10, `bf278b49` 3 of 10.

**The check at the start of a dive ([F-25c4eo](F-25c4eo.md)) decides which.** It asks whether the breath covers the way to the next air. With no air left that is never so, however short the way: every way out is refused.

| Twenty plays, `7cf60103` and `bf278b49` | Refused three times | Once or never |
| --- | --- | --- |
| Drowned | 8 | 0 |
| Lived | 1 | 11 |

- **What decides whether it is asked: a bob.** (Six more plays on `e5cb76f1`, each asking logged.) Its way to dry ground goes a block down first, and its body floats just at that block's height, 0.9 to 1.2 over it. Risen to a whole block over it, the way
  counts as a dive and the check is asked: refused, in both that drowned. Sinking, it never is: it swam out, in one. In the other three its first way went off level to another side and it was in the clear before it was refused anything.
- **Two that lived, read:** they swam on; one block on they knew of air four to seven blocks off, and had their heads out within some three seconds.
- **One that drowned, read:** it was refused twice, then sent "a way with its head out" to a place seven blocks further down, made no headway on it for about three seconds, and drowned waiting to put a block down.

## The rule proposed

A refusal is right only where waiting is safer than going. With its head under it is not.

1. **Its head in air: the check stays to the letter.**
2. **Its head under, air it knows** (seen, or its last): the nearest of that first, also where its breath does not cover it.
3. **Its head under and none known: the way it was about to take anyway,** planned as every walk is. Not refused, and nothing compared: to choose by the air behind rock would be to know what it has not seen (the lead's change). It says so once a
   time under: how far its next air is if it has seen it, else "not known"; its breath; and its health, which is what it has left once its breath is gone, 2 every 20 ticks.
4. **On its way it takes nearer air it comes to see.**
5. **It turns back (F-25c4eo's rule) only where its breath still brings it back.** Its air gone, nothing does, and it goes on.
6. **No refusal twice in one time under.** After one, what it does next is 2 or 3, never the same question again.

**Built** (2026-12-23, not counted). The walk asks once, stopped with "the air it knows first"; the place it was bound for is not set aside. The plan answers: the nearest air seen or its last, else that none is known, and from then till its head is out its
walks are not refused (`NativeGoToSkill`, `NativePlayerBody.Under`, `PortalRunCampaign.surface`). A walk with no goal or build behind it has no one to answer, and is as before.

**Changed after the lead read it** (2026-12-23, not counted):

- **The question is answered first in the plan,** before anything there can hand the turn on. A second need in the same time under, whoever planned the walk, is not a second refusal: it goes on.
- **Air it would not live to counts as none known:** 10 ticks a block, against the breath it has and then 10 ticks for each point of health (`DiveBreath.alive`). The figure is measured, below.
- **Point 4 is `PortalRunCampaign.airAskedFor`,** asked again as it goes on (about once a second), **and the stop in `stopFor`** that ends the walk under way for it. The first without the second did nothing: the plan said "up for air" and the walk ran on past the pocket.
- **Point 5 is in `NativeGoToSkill.turnsBack`,** by the same test: it goes on only where it would not be alive back at its last air. A first version went on as soon as its breath alone did not bring it back (count 51364741881, stopped at the
  lead's word before it was read): twelve blocks from air with 100 ticks left, on into the unknown, where going back costs some health.

**Ticks a block on a swim for air, head under.** 36 swims in the fixtures (the cases here, air first, pool, and 505 Sol four times), each timed from its head going under to its head out. Many are the same swim again: about ten are different.

| Swim | Blocks | Ticks | A block | Times |
| --- | --- | --- | --- | --- |
| Along the passage and up (AIR JUST IN REACH) | 19 | 189 | 9.9 | 4 |
| Up (pool) | 10 | 73 | 7.3 | 5 |
| Air first | 9 | 88 | 9.8 | 4 |
| Air first, held up on its way | 10 | 285 | 28.5 | 5 |
| 505 Sol | 6 | 83 | 13.8 | 1 |
| All shorter ones | 2 to 4 | 22 to 49 | 7.3 to 13.7 | 17 |

The median of all 36 is 12.25, of the 19 of five blocks or more 9.95. **Taken: 10,** the longer ones' rounded up: the short ones have the setting off in them, and how far it lives is a question of the long ones. The lead had expected 8 and asked for the median over all;
by that, 13, air 20 blocks back would be out of reach with no breath and whole health, and it was swum to with health to spare in each of four plays.

## The first count: two criteria missed (2026-12-23)

Count 51370521551 on `4f27a090`, against `e5cb76f1`.

| Criterion | Result |
| --- | --- |
| 505's Sol, forty a side | **1 drowned against 16,** one-sided p under 0.0001: met |
| NO AIR LEFT | before 0 of 10, new 40 of 40: met |
| The other six cases | 40 of 40 each: met |
| TOO LONG, ROUND THE CORNER | 40 of 40 each: met |
| Pool class, air first, deep walk x20 | 260 of 260, no spot over its bar: met |
| BREATH RUNS DOWN (51371916460, 51375692410) | the first condition 0 of 10, new 40 of 40, the line in all 40: met |
| The classes x3 | **1,061 of 1,062: not met.** The dry stair test, no line of these rules in its log: it went for a neighbouring fixture's logs, 19 blocks off (F-22c188) |
| Asked twice for the same air within 1,200 ticks | **9 times in 196 asks, all 505 Sol: not met** |

- **The one that drowned** asked, was told of no air, went on, and got nowhere in one cell for some 250 ticks. It glimpsed air ten blocks off once; its walk was stopped for that, and the next plan no longer saw it. Left as it is; two or more such in the next forty and it is a row.
- **Asked twice:** its breath back, it set out by the same way and came to the same question 219 ticks on.

**Two changes for that, so all is counted again:**

1. **Air once seen stays seen** (`NativePlayerBody.sawItsEnd`). Staged on 505 Sol's own ground it circled in F-25c4eo's rule before it ever asked: turned back for want of air in sight, it saw that air as it rose, which freed the way; it dived again, had "not seen" it, and turned back at the same place. Remembered, it goes on.
   Only while its breath alone gets it there (10 ticks a block left on its way), or while that air is no farther than its last; asked at each step (the lead's conditions). Air in sight is near and straight ahead; air it remembers may be a long way round. Its health is not counted: it has other
   air, and going back costs less. Counted in, it swam on to come out with half a point of health where it could have turned round.
2. **A mark on a way asked about twice was built, and taken out again.** Forty plays of 505 Sol on CI, a look and no count (51405009539 on `e2698c93`): one asked twice. It was eight blocks from air it had seen, and was sent back twelve to its last, for want of breath to spare; marked, it took the same way again, for
   it saw that air as it rose, which frees a way. The question itself was at fault:
   **with the next air on its way seen, and within its breath alone or no farther than its last, it is not asked, and goes on** (`NativeGoToSkill.onToSeenAir`).
3. **Air it set out for, asked for it, stays known until its head is out** (`PortalRunCampaign.glimpsed`). In the same forty two drowned, both in one cell where it bobs, as the one of the first count did. Point 4 stopped its walk for air ten blocks off; the next look, a little lower, did not see that air, and the walk it had just
   stopped was begun again, two and three times over. The same in eleven of the forty, two to five times each; nine of those lived.
   It has only been seen, with no way known to it from where it is, so a walk for it can end as near as it gets, its head still under. **A walk for it over and it no nearer, that air is dropped,** and it goes on by its own way, not holding to it again this time under (the lead's; `PortalRunCampaign.dropGlimpsed`, one line each time).

## The second count: three lines missed (2026-12-23)

Count 51411738325 on `462b9f88`, against #929's mended head `ddd7a8ea`.

| Criterion | Result |
| --- | --- |
| 505's Sol, forty a side | **none drowned against 12,** one-sided p 0.0001: met |
| Before and without sides | NO AIR LEFT and SEEN ONCE 0 of 10 before; TOO FAR and SEEN, THEN NOT 0 of 10 without their conditions: met |
| Twelve of the thirteen cases x40 | 480 of 480: met |
| SEEN ONCE x40 | **37 of 40: not met.** Three drowned |
| TOO LONG, ROUND THE CORNER x40; pool and air first x20; the flooded cave x20 | 80 of 80; 260 of 260; 40 of 40, no spot over its bar: met |
| The classes x3 | 1,085 of 1,086: not met. The staircase test, F-22c188 |
| Asked twice for the same air within 1,200 ticks | **3 of 266: not met.** Two plays of the flooded cave, 41 ticks apart |

**The three that drowned in SEEN ONCE hung in one cell for some 300 ticks,** a block over a way that went on beside them. Logged every five ticks: on a level leg deep under water the body hangs 0.97 to 1.03 blocks over its way. At a whole block over, it dives (F-25c4eo's rule); a hair under that, its head is under, so it swims up.
It hovers at the edge between the two, and a waypoint a block down never counts as reached. It is the bob of the first count's drowning and of the scouting plays' two, and of the slow swims all along: every play of this case lost some 100 ticks to it. The rule that dives is #929's; main has none.

**Asked twice, in the cave:** afloat over a fall sixteen deep, its breath whole at 297, it dipped for a tick, was asked as if under, and sent the one block back; the place not set aside, the same walk was given again. It cost 41 ticks and one or two of breath each time, no more.

**Two mends:**

1. **On a level leg under water it sinks to the way** (`NativeGoToSkill.steer`, `sinksTo`). The dive is #929's, so the mend is in #929 (the lead), with its own case there, LEVEL LEG.
2. **Only just under, two blocks at most from its air and its breath 280 or more, it is as with its head out:** refused as ever, that place set aside.

**SEEN ONCE is taken out of this row's cases.** With the first mend a player swims that way at once, 126 ticks with 187 of breath left where it took 492 to 851 and 43; it no longer turns back there, so the case shows #929's mend and not the memory of seen air. That rests on TOO FAR, NEARER AHEAD and the two glimpse cases.

**All is counted again from zero,** on #929's head with that mend and main `69a580f0` in it.

## Criteria

Built on #929's head, without F-25c4fl's ledge, so that each is measured alone.

1. **NO AIR LEFT** (STAGED: under rock in a flooded passage, its air at 0, health whole, the way out seven blocks on round a corner, a pickaxe in its bag): `e5cb76f1` fails at least 7 of 10, drowned; the new Java 40 of 40, its head out and alive.
2. **AIR BEHIND** (STAGED: under water with 60 ticks left, air it has been in three blocks back, a way of twenty ahead): 40 of 40 back at its last air, not on.
   **AIR TOO FAR BACK** (STAGED: the air it has been in 35 blocks back, its breath at 0, health whole, its way out ten on): 40 of 40 on and out, alive.
   **AIR JUST IN REACH** (STAGED: that air 20 back, its breath at 0, health whole, no air seen ahead, its way on 40 long): 40 of 40 back in its last air and alive.
   **BREATH RUNS DOWN** (STAGED, asked for by the lead while the count ran, on the same head: walking on by itself with breath enough for its way, twelve blocks from its last air its breath is cut to 100 ticks and the air at the far end, out of its
   sight, is shut): x20, at least 19 back in its last air and alive, the turn-back line said. With `turnsBack`'s first condition (`swumUnder * 12 > air`) at least 7 of 10 fail. With no condition at all it would always turn back and pass, so that is not the
   comparison. It is the only case here that goes through `turnsBack`: in AIR BEHIND and AIR JUST IN REACH the plan itself sends the player back.
   **AIR ON THE WAY** (STAGED: none known as it begins, the way out ten along, a pocket beside the passage in sight only from in it): 40 of 40, its head out in that pocket for 20 ticks and not past it first. What it does with its breath back is its own.
   **SEEN ONCE, TOO FAR** (STAGED: a level passage under rock, the air at its far end put in the player's memory as seen; walking on by itself, eight blocks from its last air and fourteen from that, its breath is cut to 60 ticks): back in its last air with at least 14 of 20 health,
   20 of 20; without the condition at least 7 of 10 not. It is on the level because on a way down this row's own question sends the player back in any case.
   **NEARER AHEAD** (STAGED: the same, twelve blocks from its last air and seven from the remembered one, its breath cut to 60): on, and out alive, 40 of 40; #929's head fails at least 7 of 10, as it turns back. Seven, not fewer: out of the passage the water is five deep.
   **SEEN, THEN NOT** (STAGED: as AIR ON THE WAY; once it swims for the pocket it has come to see, blocks are set into its line of sight and not into its way): its head out in the pocket within 300 ticks and the walk it had stopped not planned again, 40 of 40; without the memory at least 7 of 10 plan it again.
   **SEEN, THEN SHUT** (STAGED: the same, and the pocket is shut with stone, sight and way): it drops that air and is out at the far end within 600 ticks, alive, 20 of 20.
   **AIR UNSEEN** (STAGED: no air known, the nearest behind rock off its way, open water on its way): its own way, not the one behind the rock, 20 of 20. It guards point 3.
3. **HEAD OUT** (STAGED: at the mouth of a way further than its breath, its head in air): refused as now, 40 of 40; the rule says nothing.
4. **505's Sol, forty a side,** #929's head against the new Java. At most 4 of 40 drowned with it, in any case. Beyond that, by what the other side does:
   - it drowns 11 or more: a one-sided p of 0.05 or under as well;
   - it drowns fewer: this change drowns no more than it does. What the change does is then shown by NO AIR LEFT, NEARER AHEAD and the stopped walks, not by this scene.

   The other side was `e5cb76f1` in the first count and drowned 16. #929's mend may have brought that down by itself, and then no result here could reach 0.05: the lead's split, given at 18:52 UTC, before the first of count 51411738325's plays of this scene began (18:56). It was put on this page at 19:12, when one of their eight jobs, ten plays with the change, was done and not yet looked at.
5. No second refusal in one time under, in any play of any set. Over all plays, asked twice for the same next air within 1,200 ticks: none. Each play's walks stopped for air it has come to see are reported.
6. F-25c4eo's TOO LONG and ROUND THE CORNER 40 of 40; its other water cases x3, and x20 where the new line is said, at least 19; the flooded cave x10, no spot over its bar.
   The pool class (`NativePoolGameTests`) and the deep walk (`NativeDeepWalkGameTests`), which now ask for known air, x20.
7. The classes x3, all pass; one gate against `e5cb76f1`.

**The outcome is who is alive.** If a player drowns under the new rule where it lived without it, that is brought to the lead, not explained away.

## The third count, on `4a69ded0` (51887410285, 2026-12-26)

Every bar met but one, the classes'.

| Set | Result | |
| --- | --- | --- |
| NO AIR LEFT and NEARER AHEAD on `fbbd1c31`, before | 0 of 10 each | met |
| SEEN, THEN NOT and SEEN ONCE, TOO FAR without their conditions, `4d7e72ff` | 0 of 10 each | met |
| The twelve cases | 480 of 480 | met |
| Seen air | 80 of 80 | met |
| Pool and air first | 280 of 280 | met |
| Deep walk, the flooded cave in it | 40 of 40, no spot over its bar | met |
| 505's Sol, forty a side | drowned 0 with it, 12 on #929's head `6f3b24b9`; one-sided p 0.0001 | met |
| Asked twice for the same air within 1,200 ticks | 0 of 253 asks | met |
| The classes x3 | 1,087 of 1,089 | **not met** |

**The two reds** are both `NativePortalCampaignGameTests.goalWalksBackUpTheWayItCameWhenItsPickaxeBreaksBelow`, in runs 2 and 3: "Well down the staircase when it broke". By their logs it is F-22c188's fault: the errand "Gather a log for spare sticks" for the logs of
`NativeGatherGameTests` 18 blocks off, a block cut for it at the top of the stair, and the pickaxe broken there. The player is never in water and none of this change's lines is said. F-22c188's change to that test is on its own branch and was not in this count.

**Missed as written: 1,087 of 1,089.** At the lead's word its gate was sent on `cac35c4d` all the same (51902644058, the other side #929's head), F-22c188's change being to a test only; that change is merged into this branch after it, and the classes are run three times again. A red
there that is not F-22c188's stops it.

**The classes again, with F-22c188's test** (`33683924`, 51902700194): 363 of 363 three times, **1,089 of 1,089**.

## Its gate: passed (51902644058, 2026-12-26)

On `cac35c4d` against #929's head `6f3b24b9`, three runs a side: 123.7 failing scenes a run against 126.0 (p 0.708), no kind of death over its line, water 3 against 9 and drowned 15 against 13 over the three runs, fifteen scenes alone with none near 0.01. **No death within 200 ticks of one of this change's lines,** 18, 12 and 19 lines by run.
