# F-25c4hg: up by hand, one block dug instead of three

A read of the twenty e40c16 games (runs 52068583141 and 52070287297), and a log line that came of it. No game played. [Scripts](f25c4hg/count.py) ([sums](f25c4hg/sum.py)); the rules below
were written before any figure.
**Result: not decided.** The recordings show the bag for 15 of the 183 climbs that count, 7% of the minutes at stake.

## What is seen

With no pickaxe a climb digs a staircase by hand: the block over the head, the landing, the landing's head. Three blocks a step; a pillar would dig one and put one down.
`wayUpBy` asks `pillarOut` first, but that acts only boxed in with the block over the head already open. The staged case here shows it: shut in a shaft
in solid stone the player digs one block, pillars, and digs the next, 10 to 11 up in 4,000 ticks. With one side open, as after its first step up a staircase, it goes on by the staircase.

## Rules

1. A climb: a player's run of "Climb ..." goals in one life with a dry block cleared by hand. A death ends it, or 1,200 ticks with no such goal.
2. A step counts by the blocks dug for it by hand. A pillar spares all but one of them, and their share of the time. Digging out from under water is left out.
3. The bag is the count of blocks `wayBlockSlot` takes (`SEALING`) in a kept moment of the same life, from 1,200 ticks before the climb to 1,200 after it.
   With no such moment the climb is out of both sides.
4. Spared: the first so many steps as there are blocks.
5. Taken out: climbs for logs for a crafting table (F-25c4gz) or the shield (F-25c4gy), and climbs with eight walks back or more (F-25c6k33).

**The lead's marks:** 100 minutes left or more, an outline; under 50, the row rests; between, it waits for ten games with F-25c4gz and F-25c6k33.

## Counted

| | Climbs | Steps | Digging, min | At most spared | Bag known: climbs | At most spared there | **Spared** |
|---|---|---|---|---|---|---|---|
| All by hand | 387 | 2,681 | 626.0 | 427.1 | 40 | 40.5 | **36.4** |
| with turns (F-25c6k33) | 149 | 1,265 | 272.6 | 185.6 | 21 | 26.4 | 24.8 |
| logs for a table (F-25c4gz) | 43 | 286 | 88.3 | 63.4 | 3 | 0.7 | 0.7 |
| logs for the shield (F-25c4gy) | 12 | 38 | 5.4 | 3.5 | 1 | 0.4 | 0.0 |
| **Left** | 183 | 1,092 | 259.7 | **174.6** | 15 | 13.0 | **10.8** |
| Left, every climb for logs out | 107 | 760 | 186.6 | 124.6 | 11 | 11.1 | 8.9 |

- **By the letter 10.8 minutes is under 50. It says little:** 161.6 of the 174.6 minutes are in climbs whose bag nobody recorded, all of the ten dearest among them.
- **The most it can be is 174.6** in twenty games. That is with a full bag every time.
- **Where the bag is known it is mostly enough:** in 9 of the 15 for every step, in 5 there was no block at all. With 6,000 ticks allowed instead of 1,200: enough in 28 of 37, none in 8, 37.4 minutes spared of 39.7.
  Were the others like these, some 145 to 164 minutes would be spared. That is a guess: a kept moment is made when a player is stuck, dies or respawns, so these climbs are no fair sample.
- **Stuck minutes:** of the 259.7 digging minutes left, at most 13.8 are in climbs that touch a stuck spell (taken as the 3,600 ticks before the watchdog's mark). So this would save time, and hardly show in the stuck columns.
- **Deaths:** 2 of the 183 climbs ended in a death within a minute.

The first figure given for this, 488 minutes, was by a looser rule: any step up after hand digging, with no edges to a climb, nothing taken out and no look at the bag. By the rules here the same thing is 427.1.

## What is not in it

Whether sand, gravel, water or lava over the head would have refused the pillar; it can only take away. Dirt dug by hand gives a block back; it can only add.

## The line (the lead's word, 2026-12-27)

Once a climb, as its first dry block is dug by hand:

`F-25c4hg: <who> digs its way up by hand from <where>: blocks in its bag <n>, blocks to go <n (how it knows) or not known>, for: <the climb>, makings: <what for>, now: <the goal> (tick <n>)`

- The bag is what `wayBlockSlot` would take. Blocks to go is `depthSeen`: open sky it sees or came in by, never ground it has not seen.
- A climb ends with a death or after 1,200 ticks without a step of it, as in the rules above. Digging out from under water does not begin one.
- Nothing else changes. No gate and no count, by the lead's word.

Code: `HandClimb` (core), `PortalRunCampaign.handClimbSaid`, `StrongholdLeg.makingsSaidLately`. Tests: `HandClimbTest`, `NativeHandClimbSaidGameTests` (STAGED).

**Played, main e511f4021 with this change:** with `NativeHandPillarAsideGameTests` and `NativeKeptClimbGameTests` 8 of 8, three times. The line came once a climb, "blocks in its bag 101", three up after 499 or 500 ticks.
Before that the case failed three of three: it asked for open cells left behind, and a player that pillars fills them. The line had come once and right there too. The case now asks for three blocks up.
Not staged: a climb whose blocks to go are known, and one with makings to name. Here the first is "not known" and the second is left out.

## What decides it

The first ten full games that have F-25c4gz, F-25c6k33 and this line in, by the marks above, doubled to twenty games' worth: **100 minutes or more, an outline; under 50, it rests.**
By the lead's word it never goes before a row that takes away stuck minutes: at most 13.8 of its minutes are such.

## Judged on e40c18: an outline (the lead's word, 2026-12-27)

Ten full games with F-25c4gz, F-25c6k33 and the line in, run 52176815722. The better clock counts, by the lead's word: `stuck_by_change.py`'s, which reckons ticks between known ones by lines. This page's own moves on only at the lines that name a tick, and runs short.

| Ten games | Climbs | Bag known | At most spared | Spared, bag known | Doubled |
|---|---|---|---|---|---|
| Left, by the rules above | 65 | 42 | 91.5 min | **80.2 min** | **160** (100 or more: an outline) |
| The same on this page's older clock | 112 | 37 | 88.0 | 37.0 | 74 |

- **The line gives the bag for 92 of all 148 climbs.** 23 of them had no block at all; each of the others had enough for every step.
- A step is 2.86 blocks dug by hand, at some 112 ticks a block.
- 7 of the 65 ended in a death within 1,200 ticks.

## Outline: with no pickaxe and blocks in the bag, up by a pillar

**Why the rule that is there doesn't act.** `wayUpBy` asks `pillarOut` first of all when there is no pickaxe, but it wants two things that a climb by hand never has together:
1. **"Boxed in": no side to walk out by.** After its first step the player stands on its own stair, and the stair behind it is a side to walk out by. So from the second step on it is never boxed in.
2. **Open head room.** `pillarOut` digs nothing. Under rock it gives nothing, and the climb digs its stair: over the head, the landing, the landing's head.

**404 Sol, 205,351 to 253,117, by this.** Under rock, then on its own stair, 442 blocks in its bag: `pillarOut` could act nowhere. 74 blocks up, 240 dug, 36.2 of 39.8 minutes digging.

**The rule, in `Digger.climb`.** Its dig would be by hand and a block to put down is in the bag:
- It digs the one block over its head, by the climb's own checks as they are: nothing with sand or gravel on it, water or lava beside it, an island's edge, or a cell set aside.
- Then, instead of digging the landing, it puts a block under itself (`native_pillar`), and again.
- **Where the step up needs no digging it is taken, as now.** Where the block over the head is refused it does what it does now: turns, a step aside, along under the water.
- Afloat, or with its feet not on ground: as now.
- A pillar refused twice from one cell: the stair from there, for 1,200 ticks, as beside the water (F-25c4bf).
- One line a climb, with the block count at its start.

**Before it, unchanged:** its own way back (F-25c6k16, F-25c6k48), its night seal, the way out from under water. And **F-25c4gc's rule *a*: a pickaxe from its makings comes first.** It would not have helped 404 Sol: 324 stone, 13 sticks and 3 planks, one plank short of a table. Where it does act, it takes climbs away from this row.

**What it changes besides time.** The shaft is one wide and shut below by its own blocks, so nothing follows it up. But it can't walk back down, and it uses a block a level.

**Cases, STAGED,** no pickaxe, solid stone, a small pocket at the bottom, no way back known:

| Case | Role | Met when |
|---|---|---|
| STONE, 101 cobblestone, eight up to open sky | bar | out on top within 2,400 ticks. Main needs some 8 x 2.86 x 150 = 3,400: red in at least 14 of 20; with it 40 of 40 |
| GRAVEL over the column at the fourth block | guard | on top alive within 6,000 |
| WATER beside the column at the fourth block | guard | on top alive within 6,000, no water let in from a pillar |
| NO BLOCKS | guard | the stair as on main |
| PICKAXE | guard | the stair as on main, no pillar |
| CAVE: the column opens into a cave | guard | goes on by walking or its step, no pillar in the open |

Each guard on main 18 of 20 or more, else it is a bar for the change only.

**Proof from 404 Sol's climb:** no moment was kept there (its next is 263,844). So its ground is made again from the run's seed at -157, -19, -231 with its bag, ten plays a side, 6,000 ticks each: blocks risen, told. Main's own pace was 74 in 47,800 ticks, some 9 in 6,000; with one block a level and deepslate at 300 ticks I expect 15 to 18. That is reckoned, not measured.

**Then** the climb classes three times with times (`NativeHandPillarAside`, `NativeKeptClimb`, `NativeHandClimbTurn`, `NativeHandClimbSaid`, `NativeNightClimb`, `NativeCoverClimb`, `NativeStrandedHigh` and those that stand on `Digger`), and a short gate.

**Proposed mark, first ten full games, on `stuck_by_change.py`'s clock, by the rules above:** minutes a pillar would have spared where the bag is known: 80.2 now. **20 or fewer: done. 50 or more: back.** Beside it: deaths within 1,200 ticks of a climb by hand, 7 of 65 now; more than 1 in 6 comes to the lead.

**Not in it:** the climbs taken out for their walks back (F-25c6k33, F-25c6k48) hold another 137.5 minutes where the bag is known. This rule would reach their digging too, but not the walks.

## The build (2026-12-28), on train 87's head `7936dcb38`

`Digger.climb` asks `handPillar` first; it only ever puts the block under the feet. The block over the head stays the climb's own to dig or refuse, in the same order as before, so a refused one is not asked for again by the pillar.

**It pillars only when all of this holds:**
- No pickaxe held, on its feet, not in water, and no liquid beside the cell over its head.
- The cell over its head is dug, and rock on all four sides of it: a shaft, not a cave.
- Every step up to be had from there would need digging by hand. One that needs none, or that a tool or a fist breaks at once, is taken as before.
- No mob after it within 16 blocks (the lead's third point). Then its stair as ever.
- More than eight blocks in the bag. Refused twice from one cell: not from there for 1,200 ticks.

**The blocks it uses** are `SEALING`, what it makes its ways and walls with already: dirt, coarse dirt, stone, cobblestone, cobbled deepslate, andesite, diorite, granite, tuff, netherrack. Never wood, ore or obsidian, nor what the task at hand keeps (`spendNever`). It keeps eight of them, and the last three stones a tool can be made of.

**In its own shaft `pillarOut` no longer acts,** or it would have spent the eight: boxed in there, the older rule took over from the second block on.

**A mob from above, asked by the lead.** Played once, not counted: a cave three high opens over the shaft with one mob in it; no weapon, no armour, 20 health.

| Killed | Main | Pillar, no stop for a mob | Pillar, with the stop |
|---|---|---|---|
| Zombie, after it from the start | 3 of 7 | 3 of 3 | 4 of 7 |
| Zombie, not after it yet | 3 of 4 | - | 0 of 4 |
| Spider or skeleton, after it from the start | 0 of 6 | 1 of 6 | 0 of 11 |
| Spider or skeleton, not after it yet | 0 of 2 | - | 0 of 8 |

- **No worse than main by these few plays, and no proof of better.** An unarmed player loses that fight on the stair as well.
- My first three zombie plays on main had no death, and I took the pillar for much the worse. Four more a side showed otherwise.

**Does its own way back lead down a pillar?** By the code, no: both walks back go to daylight or higher ground, never down. A later errand below digs anew, where a stair could have been walked.

## Together with F-25c4ea5, at nightfall (played, not counted)

Both branches merged in a throwaway tree; they merge without a conflict.

- **The cases above by night, no sky known:** it waits below for daylight, no pillar, on main and with both. So the pillar brings nobody up into the night by the climb for logs.
- **Held at its portal for food, 30 below the sky it knows, no pickaxe, 101 blocks, its old way filled (STAGED from F-25c4ea5's DEEP):** 4 of 4. Up on its own blocks from the third block, 9 under the sky after some 4,440 ticks, shut in on every side four ticks later, there until day, then out. The shaft is its shelter.
- With its old way only filled and still known it opens that way by hand first (F-25c6k16) and stood 10 under after 9,000 ticks, in one play. That is slower than its own blocks; the order of the two is as it was.

## Criteria for the count (written before it)

`NativeHandPillarGameTests`, STAGED: solid rock up to open sky, a pocket three long and two high, eight up.

| Case | Role | Met when | Main | With it |
|---|---|---|---|---|
| STONE | bar | on top alive within 2,400 ticks | red in at least 14 of 20 | 40 of 40 |
| DEEPSLATE | told | ticks to the top | told | told |
| GRAVEL, WATER | guards | on top alive within 7,000 | 18 of 20 or more each | 40 of 40 each |
| NO_BLOCKS, PICKAXE | guards | on top within 7,000, no pillar by hand | 18 of 20 or more each | 40 of 40 each |
| CAVE | guard | out into the cave, no pillar by hand in it | 18 of 20 or more | 40 of 40 |
| FEW, eleven blocks | bar for the change only | on top within 7,000, never fewer than eight left once it pillars | told | 40 of 40 |

**Played, not counted.** STONE after 1,042 to 1,194 ticks; main not on top at 2,400. DEEPSLATE 1,941 and 2,243, main 5,895. FEW spent three and kept eight. In the form that is counted: the class 8 of 8, eleven climb classes once 36 of 36. **Changed before any count:** the stop for a mob, "a shaft, not a cave", and the CAVE case, which had called a shaft in the rock beside the cave open.

Told beside the count: 404 Sol's ground from the seed, STAGED, ten plays a side.

## The count (2026-12-28), code `192cd4353` against train 87's head

| Case | Main, of 20 | With it, of 40 | Asked | Ticks to the top, median (least to most) |
|---|---|---|---|---|
| STONE | **0** | **40** | main red in 14 or more; 40 | with it 1,193 (1,191 to 1,194); main not on top at 2,400 |
| DEEPSLATE, told | 20 | 40 | - | with it 2,244 (2,239 to 2,245); main 5,896 (5,891 to 5,898) |
| GRAVEL, WATER, NO_BLOCKS, PICKAXE, CAVE | 20 each | 40 each | 18 or more; 40 | - |
| FEW | 20, told | 40 | 40 | - |

**Every bar is met.** STAGED, all of it: fixtures, no earned game.

**Climb classes,** eleven, three times a side: 36 of 36 each time on both. All cases together took 407, 409 and 399 s with it, 416, 421 and 406 s on main. The largest gap against it is within main's own spread:
`NativeStrandedHigh`'s ledge took 7.7, 7.7 and 4.1 s, on main 4.0, 8.0 and 4.1.

## 404 Sol's ground, from the seed (told, not counted)

STAGED: a server of its own on seed 404, Sol set down where e40c18's Sol began its climb (-157, -20, -230) in a pocket three long and two high. 324 cobblestone, 118 dirt, 13 sticks, 3 planks, 8 bread; no pickaxe, armour or weapon; morning, mobs as the game has them.
In the game it was night and Sol knew its way in; here it is a new player that knows no sky. Its 118 other blocks were not on record, so dirt stands for them. Ten plays a side, 6,000 ticks each.

| | Blocks risen in 6,000 ticks | Deaths |
|---|---|---|
| Main | 6 in nine plays, 18 in one | 0 |
| With it | **19 in all ten** | 0 |

- **The one main play with 18:** a skeleton shot at it, and it shut its pocket on every side. Boxed in, main's own `pillarOut` acts, and it rose by that. It is the same way up, had by chance.
- **One ground, not ten.** The nine and the ten are alike to the block, so this says how it goes there and no more.
- 15 to 18 was reckoned before it. Main's 6 is short of the game's own pace there, some 9.

**Seen beside it, on both sides:** the new Sol at once walks for logs at -124, -34, -218, with 42 solid cells on the straight line from its eyes. A log is remembered once it touches air within the sweep, seen or not. That is F-22c215's step 2 (stone and logs), open; nothing here changes it.

## The gate

Paired gate [52210351286](https://github.com/Mathew-O/Kindred-MC/actions/runs/52210351286) on `c1cf4f32f` (docs only since): **passes.** 109.0 failing scenes a run against main's 109.7 (p 0.58); no kind of death and none of the 14 scenes played alone over a limit.

- **The change's own line came in ten scenes,** 7 to 10 a run. All ten passed in each of three runs on both sides; none of them is among the 14.
- So it shows no broad harm. That it helps is the count's to say, and the ten games'.

## Still open: ten full games

By the mark proposed above, on `stuck_by_change.py`'s clock: minutes a pillar would have spared where the bag is known, 80.2 now. **20 or fewer: done. 50 or more: back.**
More than 1 climb in 6 dead within 1,200 ticks comes to the lead. Each death within 1,200 ticks of a pillar line with a mob over the shaft is named one by one.

## A standing case that leaned on main being slow (2026-12-28)

**`NativeWayBackGameTests`' SHUT ("its way shut for good, it gives it up for the climb") passed on main because main never gets out in its 1,800 ticks.** Watched for 9,000 ticks main is red in 3 of 3, and in the same way.

- Its own way back is shut by bedrock; it must be given up within 600 ticks and not asked for again. By hand on a stair main is 3 of the 9 blocks up when the case ends.
- With this change it is on top some 1,300 ticks in. It looks for logs, comes into the same old way from its open end, and is led back out of it. The case takes that for the shut way asked for again.
- Red with the change in 2 of 3 here, and in #1204's CI (run 52228679422). It was not among the eleven classes above: they were chosen too narrowly.

**The mend, of the scene of SHUT alone:** once the player stands under open sky, and four blocks or more from all of it, its old way from the bedrock's far side up to daylight is filled with stone, once, with a line. Up to that tick the play is block for block as before. What is asked, the 600 and the 1,800 stay.

**Criteria, written before any play of it:**

| | Asked |
|---|---|
| This change and the mend | 40 of 40, from zero |
| Main with the mend | 10 of 10, the way filled in in none |
| This change and the mend, the giving-up of F-25c6k16 taken out | red in at least 7 of 10 |
| The same on main | 10 plays, told |
| The class's other cases, and every class that says "by hand" or "own way back" | once; a red goes to the lead before the push |

**Counted (`7535a7d24`), every bar met:**

| | SHUT | The way filled in |
|---|---|---|
| This change and the mend | **40 of 40** | in all 40, after 1,470 to 1,474 ticks, 455 blocks |
| Main with the mend | **10 of 10** | in none |
| This change and the mend, the giving-up taken out | **red 10 of 10** | in none |
| Main, the giving-up taken out | red 10 of 10 | in none |

- With the giving-up taken out it is red because the player never digs: it asks for its way until some tick 85 and stands there. That it is asked for again later is not what those plays show.
- The class's nine other cases: all green in all 70 plays.
- Before the mend, on the merged head: SHUT red in 8 of 10. The 32 other classes that say "by hand" or "own way back" and had been left out, played once with the eleven and this change's own: 271 of 271 tests.

**Merged with main `3ffc8587d`:** its own lines are as counted. A step of this climb counts as a pillar of its own for F-25c6p9 too, which takes a block from under a player only with a hoglin after it close below, as it does with main's `pillarOut`; read in the code, not played.

## It walled a player in: no pillar under a block it may not dig (2026-12-28)

**Seen in e40c20 (10 full games, the first with this climb in).** 8675309 Kindred, no pickaxe, climbing for food, put netherrack under itself at -61, 12, 204 (tick 100,740). It stood there for the rest of its game, 165 minutes.

- The cell over its head was dug and dry, which is all that was looked at. The next one up, -61, 15, 204, has water beside it, so the climb may not dig it.
- On top of its block no side was left either: every pocket has water beside its head room. One lower there was a way on, and its own block shut it.

**The mend, a veto and nothing more** (`Digger.handPillar`): no pillar where the block over its head *after* it is solid and one the climb would not dig: a liquid beside it, set aside, an island's edge, sand or gravel on it, or not to be cleared by hand.
Then it digs its stair, as main did before this change. One line a climb: `F-25c4hg: <who> puts no block under itself at <where>, it could not dig <cell> from there; its stair instead: <the climb> (tick <n>)`. Once the stair has dug that block or gone round it, it pillars again.

**What it does not do:** it frees nobody who already stands on such a block.

**How often, from e40c20's consoles** ([script](f25c4hg/veto.py)): 669 pillars in 88 climbs. After 628 the block over its head was dug next, 5 had it open. After 34 another cell was dug, one player walked off, and after one, Kindred's, nothing was dug again.
So the veto could have stopped 36 at most, one in 19. A console doesn't say why a block was not dug, so how many of the 36 it would have stopped is not known.

**The scene, `NativePillarLookUpGameTests`, STAGED:** the ground of the kept moment (tick 104,380), its own bag, health 2.5 and hunger 5, set down at -61, 12, 204 with the netherrack out of the cell. The hour and the difficulty are held, water at the sides is held in by glass, three gravel blocks that hang over water or air are stone.

- **The first scene was wrong.** The water beside those blocks is the foot of a fall that comes in through the top of the recording. With nothing to feed it, it drained, and a side opened that Kindred never had. One play a side in it: main got out (18.7 off), the mend was 3.4 off at the end, had been 21.2.
- Now the seed's own ground stands over it up to Y 26, with the fall's source at Y 22. The case asks for the water when the player is set down, and `itsWaterStands` asks for it again after a whole watch with nobody there.
- **The measure was changed with it,** at the lead's word and before any count: from "more than 8 blocks off after 3,600 ticks" to the one below. The first fails a player that got out and came back by.

**Criteria, written before the count:**

| | Asked |
|---|---|
| Main, this scene | not out in at least 14 of 20 |
| With the mend | out in 40 of 40 |
| `itsWaterStands` | in every run, both sides |
| `NativeHandPillarGameTests`, unchanged, with the mend | 40 of 40 each case |
| The climbing classes | once a side, with times |

Out: more than 8 blocks from where it was set down at some tick of the 3,600, and alive at the end.

**Played, not counted:** main 0 of 1, never more than 1.2 off. With the mend 5 of 5, 23.9 off at the farthest in each. The kept moment itself, already on the block, with the mend: 0 of 5, told only.

**Counted (`41d6404a2` against main `a7ef2cc3d`), every bar met:**

| | Main | With the mend |
|---|---|---|
| Out of the scene | **0 of 20,** never more than 1.2 blocks off | **40 of 40,** 23.3 to 25.2 off at the farthest |
| `itsWaterStands` | 20 of 20 | 40 of 40 |
| `NativeHandPillarGameTests`, eight cases, unchanged | not played | 40 of 40 each |

One ground: forty plays are forty of one place.

**The climbing classes,** 46, once a side: 287 of 287 tests on both, 1,386 s with the mend and 1,426 on main; no test more than 4.5 s apart. They are the 43 of the first count and its mend, `NativeWayBackGameTests`, `NativeLavaBlockGameTests` and `NativeHandPillarGameTests`.
The veto spoke for three players in them (water, gravel and a lake's bed over the shaft), all green.

No gate, by the lead's word: it only takes pillars away, and then the stair is dug as before this change.

## Seen in e40c21: walled in under the Nether's bedrock (the lead's reading, 2026-12-28)

606 Sol and 101 Kindred climbed by hand in the Nether up to its bedrock roof and stood there, some 320 minutes together. **The veto isn't at fault:** it stopped at the bedrock as it should, 37 and 54 blocks after the climb had stopped making sense.

- Of seven hand climbs in the Nether in twenty games five came out after 10 to 19 blocks.
- F-25c6n25's digging by hand was tried on those two moments and doesn't free them: inside the bedrock layer a level tunnel meets bedrock after one to three blocks on every side (that page, "A trial at e40c21's ceiling").

## A draft of an end to it in the Nether (2026-12-28, no code): now F-25c6n50's

**Not to be built from here.** The lead gave this to CI SPEED as F-25c6n50 while it was being written. It stays for its table of the seven climbs.

**The seven,** e40c20 and e40c21, from the first block under its feet ([script](f25c4hg/nether.py)); all of them the watchdog's "climb away from here":

| Game | Player | From y | Risen | Minutes | |
|---|---|---|---|---|---|
| e40c20 505 | Echo | 44 | 10 | 0.6 | came out |
| e40c20 101 | Sol | 55 | 14 | 0.6 | came out |
| e40c20 707 | Kindred | 40 | 16 | 0.8 | came out |
| e40c21 20261030 | Echo | 41 | 19 | 2.9 | came out |
| e40c21 505 | Sol | 46 | 20 | 1.3 | 12 aside at y 66, still climbing; not followed further |
| e40c21 606 | Sol | 87 | 37 | 165.7 | to y 124, never left |
| e40c21 101 | Kindred | 70 | 54 | 175.3 | to y 124, never left |

**Why it climbs at all:** `relocateStep` walks first, then tunnels, then makes a way, then climbs. With no pickaxe its tunnel digs nothing (`tunnelStraight` without F-25c6n25's switch), so in solid rock every move ends in the climb, whichever way it was to go.

**Of the two halves I'd take the first, with another second half:**

1. **The climb ends 24 blocks over where it began, or at y 118.** All that came out did so by 20. 606 Sol would have stopped at y 111, 101 Kindred at y 94, both under the bedrock (from y 123).
2. **From there across by hand, not down.** Stopped so, it stands in whole rock and has no need of its own pillar's column. The move's own tunnel, toward the place it was going, by hand where the rock is soft: netherrack is 40 ticks a block, so 12 blocks across, two high, are some 960 ticks. Basalt is 125, and refused, as F-25c6n25 has it.
3. **Down first only for one that begins over y 94 or stands at y 118 already:** two to six blocks through its own column, then as 2.
4. **Not the same climb again:** none by hand in the Nether within 12 blocks across of one that ended so, for the rest of that visit. The next move goes across.

**What it stands on:** F-25c6n25's digging by hand (its `soonByHand`, `handTicks`) in the move's tunnel. Without that the end alone would leave them standing at y 94 and 111 in place of 124.

**Not known:** what rock lies about them at y 94 and 111. The kept boxes are higher or lower. To be made from the seeds before a case is drawn; if it is basalt at Sol's, this frees one of the two.

**Mark, proposed,** first ten full games: minutes in the Nether after a hand climb of 24 or more without having come 12 across. 341 in e40c21, none in e40c20. **20 or fewer: done. 100 or more: back.** A death within 1,200 ticks of its line goes to the lead.
