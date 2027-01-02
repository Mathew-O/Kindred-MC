# F-25c4hx: shut in behind its own wall, no pickaxe

Date: 2026-12-28
Agent / branch: Claude (REFACTOR), claude/f25c4hx-own-wall-1228, at the lead's word; from [e40c19's stuck minutes](eval/stuck-by-change/e40c19-rows.md)
Status: **built, the form and the criteria agreed by the lead; counted, every bar met; its gate cleared as not reached. In review.** Base: main at eeaaa3816 with #1204 (F-25c4hg, the climb by hand) at a590e2783 taken in.

## What is seen

A player without a pickaxe shuts itself in from more mobs than it can fight, and stays: e40c19's 606 Sol for its last 67,000 ticks, 606 Echo in e40c18 for 10 minutes, 404 Sol in e40c19 for 5. 54.6 stuck minutes in e40c19, 10.5 in e40c18 (the mark's measure, below).

- **They hold it by their target alone.** `outmatchedBy` counts mobs within 12 that are after it, seen or not.
- **Nothing ends it without a tool.** After 1,200 ticks it would dig away from them, with a pickaxe. After 2,400 it is let go for one look, and begins again.
- **Once they do let go it can't open its wall:** F-25c4ft's opening asks for the block's drop, and is refused ("No owned tool can harvest cobblestone").

## The rule

1. **Its own wall is opened by hand** where nothing it holds harvests it.
2. **1,200 ticks behind a closed wall, no pickaxe, not one of them seen: they hold it no longer.** Its plan goes on, which by hand means a climb. The wall toward them stays set aside; the rest of its wall, the block over its head among it, does not. Only where its plan has no step is its own wall opened, on the far side.
3. **Once for a place.** The 1,200 are counted for 16 blocks round (`ShutIn`), so they don't begin anew one block further on.
4. **One of them seen, or a hit: held as before,** and the 1,200 begin again. With a pickaxe nothing changes.

Where they are is taken from where it last saw one of them; not lately, from the first block it put up. Its line, once a place: "F-25c4hx: X shut in N ticks behind its own wall at …, waits no longer".

5. **Once none of them is after it any more, its wall is opened as ever,** to their side too. The lead found this gap in the first form: there the far side stayed the only one, tried once, for as long as the player was within 16 blocks.

## Three ways out, tried on the same ground

Ten plays each of two, three zombies outside, no pickaxe, easy, alive and 16 from the nearest within 9,000 ticks. Not counted.

| | Away | Ticks | Deaths |
|---|---|---|---|
| **b2:** it digs away from them by hand, level, the wall toward them shut | 1 of 10 | 8,051 | 0 |
| **"b1" as I had it in those ten:** its far wall opened, then its plan | 10 of 10 | 5,406 to 5,422 | 0 |
| Its far wall really opened and stepped out by | 1 of 2 | 7,646; the other 15.0 off at 9,000 | 0 |
| **Built:** held no longer, no wall opened | 2 of 2 | 5,103 and 5,107 (an earlier draft of it 5,098) | 0 |

- **What I called b1 was not b1.** The block it dug out of the far wall was sealed again at once, twice; then its plan went on, because it was no longer held. That is what got it away.
- Really opened, the far wall costs its own two blocks by hand, and out there its climb is a staircase, three blocks a step. Shut in it goes up as a pillar, one block a step.
- So nothing is opened to them, which was the lead's tie-break, and the player is away sooner.

## Cases and criteria, set before the count

`NativeShutInGameTests`, STAGED: a tunnel one wide in solid stone, opening on a dark cave with three zombies in it, AI on, their target set on the player each tick, easy; iron sword, shield, iron chestplate, cobblestone, no pickaxe, 18.5 health, nothing to eat. The wall is its own.

| | Asked | With the change | Main |
|---|---|---|---|
| `withACrowdAfterItAndNoPickaxeItGetsAway` | alive and 16 from the nearest within 9,000 ticks of shutting itself in | 40 of 40 | red in at least 14 of 20 |
| `withABlockOfItsWallOverItsHeadItGetsAwayToo`, 606 Sol's own shape | the same | 40 of 40 | red in at least 14 of 20 |
| `withNothingOutsideItOpensItsWallByHand`: F-25c4ft's first case, its wall cobblestone, no pickaxe nor anything to make one of, its early moves spent | out by its own wall within 1,800 ticks | 40 of 40 | red in at least 14 of 20 |
| `onceTheyAreGoneItOpensItsWallTowardThem`: the same, STAGED as after a crowd that stood on the side both its walls that open lie on, and is gone. That wait is set as over by a hook for fixtures, not lived through | out by its own wall within 1,800 ticks | 40 of 40 | without point 5: red in at least 7 of 10 |
| `withOneOfThemInSightItsPlanWaits`: once it waits no longer the far wall is broken open, a fourth zombie down that way | no step of its plan begun with one in sight; alive 1,000 ticks on | 40 of 40 | told |
| With a pickaxe: `NativeFightsFromDigGameTests`, `onceItDigsAwayItDoesNotStepBackIntoTheDigItLeft` among its cases | as they are | with the classes, ×3: there the rule is not asked | – |

"Nothing outside" is judged by its own line, "Own shelter out … ok" or "… wrong": a red there is reported as `RejectedExecutionException`, thrown as the case stops its player after judging it, and only a "wrong" counts as a red. Deaths are told for every case, both sides. Then the classes that wall in, fight or climb by hand ×3, with times; one short gate for this and F-25c6k52.

**Trials of the built form, not counted:** crowd 5,103 and 5,107, main away in 0 of 2; block overhead 3,639 and 3,663, main 0 of 2; nothing outside 623 both times, main 0 of 2; the guard 0 steps in 2, one in sight for 134 and 139 ticks, main the same in 2 (139 and 118). Nobody died on either side.

**On the base above, two more plays each, not counted:** crowd 5,100 and 5,101; block overhead 3,636 and 3,639; nothing outside 621 to 623; the crowd gone 621 and 622, without point 5 not out in 1,800, 2 of 2; the guard 0 steps in 2. Main there, one play: not away, not away, not out. Nobody died.

**First forms, dropped before any count:** a pickaxe case of this class's own (the player fought the zombies instead of shutting itself in on both sides; the older class has the case); "nothing outside" with its early moves left, where main got out by one.

**What the stage can't show:** that the zombies' target holds through the wall as long in the game. There it did, by the console.

## The count, 2026-12-28

Of fb2035418, on GitHub runners: runs [52260215597](https://github.com/Mathew-O/Kindred-MC/actions/runs/52260215597) and [52260382718](https://github.com/Mathew-O/Kindred-MC/actions/runs/52260382718). Main is eeaaa3816 with #1204, the same tests.

| | With the change | Ticks | Main | Deaths, both sides |
|---|---|---|---|---|
| A crowd outside | **40 of 40** away | 5,080 to 5,118 | red 20 of 20 | 0 of 40, 0 of 20 |
| The same, a block of its wall over its head | **40 of 40** | 3,638 to 3,682 | red 20 of 20 | 0, 0 |
| Nothing outside | **40 of 40** out | 621 to 627, with the next | red 20 of 20, all by the "wrong" line at 1,800 | 0, 0 |
| The crowd gone again | **40 of 40** out | | without point 5: red 10 of 10, the same line | 0, 0 |
| One in sight, its plan waits | **40 of 40**, no step in any | in sight 38 to 152 ticks | 20 of 20, no step (118 to 173) | 0, 0 |

- In the first two the player was not hit once, on either side: 18.5 health to the end. The guard's lowest is 12.4 with the change, 14.5 on main (40 plays against 20).
- **Classes, seventeen, 194 cases, ×3: 582 of 582.** The list is by a search of main's shard logs (run 52253210032, two of its shards red by faults filed elsewhere) for a wait behind its wall, its wall opened, or F-25c6r1's step; `NativeWayInGameTests` and `NativePortalWalkInGameTests` were added for F-25c6k52. Times: 637 seconds, the middle of three each, against 614 in main's own run on other runners. No case is over 5 seconds slower.

## The gate, 2026-12-28

One paired gate for this and F-25c6k52, [52268055773](https://github.com/Mathew-O/Kindred-MC/actions/runs/52268055773), of a1c0615ea against main a7ef2cc3d (train 91 in, #1204 with it; own Java lines unchanged by that merge, one more play of each case green on it).

- **Cleared as not reached.** Neither rule's line, nor a wall dug "by hand", is in any log of the change's side: three whole runs, and the twelve scenes played alone. Neither rule does anything without its line. So the gate says nothing about whether they help or harm.
- Its own figures: 113.0 failing scenes a run against 113.7, p 0.584; no kind of death and no scene over a limit.
- It sent one scene for a read, factions-e40a16seeds-b7b4bec-101-kindred-87219, 8 of 10 red alone against 4 (p 0.085; it stops at 0.01). None of this change's lines is in its plays either.

## Mark, first ten full games

**The measure,** [`shut_in_minutes.py`](../../tools/eval/shut_in_minutes.py), the lead's rule, by place and not by the step's name: stuck minutes, all four columns, of a player with no pickaxe within 16 blocks of a wall it was shut in by, until it is 16 off, has a pickaxe or is dead.

| Ten games | By hand, as first told | By place |
|---|---|---|
| e40c17 | – | 12.5 (606 Echo 11.8) |
| e40c18 | 18.8 | **10.5** (606 Echo) |
| e40c19 | 51.0 | **54.6** (606 Sol 43.3, 404 Sol 4.8, 8675309 Sol 3.4, 707 Kindred 3.0) |

- **e40c18's 18.8 was too much:** three stays of 606 Echo behind a wall, 3.0, 3.6 and 12.2 minutes. In the first two it had a pickaxe. In the third its pickaxe broke on the last block of its dig away from a zombie, at tick 248,338, and the 10.5 are from there.
- A pickaxe that breaks has no line of its own in the console. It is taken as gone from the last block dug with it on, where the next thing said is a dig "by hand".
- **The bounds, set by the lead on these figures: 4 minutes or fewer done, 10 or more back,** between them read. The first ones, 5 and 20, stood on the 18.8 that was wrong.

Two deaths within 1,200 ticks of its line: to the lead. Told beside it: how often its line came, and the minutes after it; minutes behind a wall or a seal with a mob outside (22.3 in e40c19).

**e40c21, the first ten games with it:** 0.0 minutes, six stays. By the letter done. Its line never came: not met with in e40c21, so not shown to be its doing.
