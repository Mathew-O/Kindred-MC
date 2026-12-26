# F-25c4fn — A jump over a gap is kept to: no block after its landing first, no hop off a wall on the way to it

Date: 2026-12-23
Agent / branch: Claude (LOOPS), `claude/f25c4fn-gap-jump-1223`, at the lead's word
Status: open (counted, every bar met; the walking and crossing classes green; its gate passed)

## Where it comes from

The read of e40c14's falls (`7e487ea`, ten in thirty players). The death recordings hold health once a second and no places, so the ground was cut from the worlds that batch left and the walks walked again on it, each tick logged.

| Fall | How it began |
| --- | --- |
| 606 Echo, tick 221,230 | **into a gap its route jumps**; repeated on its ground |
| 8675309 Echo, 220,043 | **the same, five times over, till it was dead**; repeated on its ground |
| 8675309 Kindred, 243,100 | over such a gap, and a route from there jumps it; no fall in four tries from starts that were guessed |
| 404 Echo, 214,741 | stood on the tips of bamboo, which the route takes for floor (F-25c4fo) |
| 404 Echo, 24,051 | clearing its way to iron, round a corner over a shaft 26 deep; not walked again |
| 505 Kindred, 250,663 | "bridge" and "walk to the portal" by turns at the top of a waterfall (F-35c2) |
| 8675309 Sol, 277,290 | out of a waterfall's top to fight a spider; whether struck, the log doesn't say |
| 202 Kindred, 24,710; 505 Kindred, 188,998 | in or just after a fight, most likely knocked (F-25c6l3) |
| 303 Echo, 103,833 | off a bridge one wide, alight, a ghast seen three seconds before; most likely its fireball (F-25c6l3) |

- **In most of them the task changed after the fall had begun,** in the air. It was not the change that steered them over, but in 505 Kindred's.
- **e40c13's four:** two in or after a fight, two "below its way". No worlds at hand for them.

## The fault, in `NativeGoToSkill`

A route may jump a gap of one block, or of two with the food to sprint: two waypoints two or three apart on one level, no stand between.

1. **606:** the way jumps from 99, 72, 101 to 99, 72, 98 and turns back beside the landing to 98, 72, 99. The walk takes the nearest of its next few waypoints for the one it has got to (corners rounded, F-10g). The block after the landing is 2.2 off and the landing 3, so it
   made for that one, on foot, straight into the gap: down from 72 to 64.
2. **8675309:** on its way to the take-off at -24, 115, 199 its side touches a leaf block. Touching a wall is a jump (`horizontalCollision`). It hops at 198.9, flies over the take-off block and comes down at 200.7, short of the block at 201. Four down, up the tree again, and the same again.

F-25c6n9 mended the hop beside lava and fire only, and reckons a jump's flight there. Neither fault is in the flight.

**Tried in a scratch copy, once each:** with the rule both walks reach their goal. Without it both fell in every one of four plays.

## The rule

- While the next leg of its route is a jump over a gap, the walk takes no waypoint past the landing until it has landed: until it stands on the ground at the landing, or at any waypoint past it, as a sprint may carry it over.
- On the way to that jump, touching a wall is no hop, where the take-off is level with where it stands. A step up of the route's own stays a jump. When it has got no nearer for 20 ticks the hop is allowed again, so that it never hangs on a wall for good.
- Said once a walk, with this row's number.
- In the air a landing is not passed until the body is over its middle; past that it goes on to the next waypoint as before, and does not turn back.

## How often

"Below its way" is said for the first time of a walk 34 times in e40c14's ten games. Worlds are at hand for 27 of them. **7 of the 27 are at or beside a gap a route could jump** (606 Echo; 8675309 Echo twice and Kindred twice; 404 Echo; 606 Echo in the Nether). Two of the seven are shown to be this
fault; the other five are only at such a place. The other 20 are mostly in water, on digs or in fights.

## Cases and criteria, fixed before any counted run

`NativeGapJumpGameTests`, the walk alone.

| Case | Passes when | Bar |
| --- | --- | --- |
| Canopy (606's ground) | over the gap and at its goal, never down in it | main falls at least 7 of 10; the change 40 of 40 |
| Treetops (8675309's ground, too hungry to sprint) | the same | the same |
| Gapone, Gaptwo (STAGED: three wide, straight on, food to sprint) | the same | the change 40 of 40; its median time at most 5% over main's |
| Cornerone, Cornertwo (STAGED: a corner before the jump, another at its landing) | the same | the same |
| Soulside (STAGED on Treetops' ground: soul sand under the two blocks before its jump) | the same | the change 40 of 40; main's count reported |

- The walking and crossing classes ×3.
- Then the paired gate, as every walk is in reach. Falls first; they should be level or fewer.
- F-25c6n9's owner reads the change first. It lands after #911, which changes the same jump line; whichever of this and #929 lands second keeps the conditions of both.

Each case was played once on main's code before this was committed, to see that it stages right (uncounted): Canopy and Treetops fell, the four staged ways passed, 57 to 71 ticks.

With the change, once, uncounted: all six passed, with `NativeLavaSideWalkGameTests`' ten. The rule acted on Canopy, on Treetops, and on Cornertwo, where it takes the landing before it turns: 74 ticks against 71, close to that case's bar.

**Read by NETHER LAVA** (`b25919d21` against #911's head), before any count: clear of F-25c6n9's jumps, and it mends a fault there, as a landing the route turns at could be passed in the air while the body was short of it. Two changes from that read:
- On soul sand the feet are an eighth under the route's level, so once #911 is in, the hop there was not held back. The level is now the next waypoint's. **Read in the code, not shown:** Soulside passes on main with #911 and without this change (once), as its slower steps
  there never touch the leaf; a first staging, a way of soul sand against leaves, passed too. It stays as a guard. **It needs #911:** with this change alone it fell (once), as a walk without #911 takes every cell of soul sand for a step up and jumps all
  along it. With both, merged in a scratch copy, all seven cases and the ten by lava pass (once).
- Carried over the gap by a jump before its route had got to it, it would have turned back for the take-off. On the landing's own block it has landed, whatever its route's place. Read, not met.

## The count (2026-12-23, STAGED)

`3d339f890` against main `125f8881f` with the same fixtures and none of the code; the same machine, in turns, two plays with the change to one without. Bars fixed before it.

| Case | main (20 plays) | the change (40 plays) | Median ticks, main / the change |
| --- | --- | --- | --- |
| Canopy | **fell in 20 of 20** | over, no fall, 40 of 40 | - / 121 |
| Treetops | **fell in 20 of 20** | over, no fall, 40 of 40 | - / 200 |
| Gapone | 20 of 20 | 40 of 40 | 58 / 58 |
| Gaptwo | 20 of 20 | 40 of 40 | 58 / 58 |
| Cornerone | 20 of 20 | 40 of 40 | 71 / 71 |
| Cornertwo | 20 of 20 | 40 of 40 | 71 / 73 (+2.8%) |
| Soulside | 20 of 20 | 40 of 40 | 213 / 213 |

**Every bar is met.** Cornertwo is the one place where it costs time: two ticks, as the landing is taken before the turn. Each case plays almost the same every time (its ticks differ by three at most), so these counts say the fault is mended on this ground, and little about other ground.

**The walking and crossing classes three times (44 classes, 227 tests, its own seven among them):** 227 of 227 each, on `7cc22f41f`. The rule's line comes only in Canopy, Treetops and Cornertwo, so in the other 43 classes it is shown to do no harm, not to do good.

## Its gate (run 51341662021)

`7cc22f41f` against main `125f8881f`, three whole runs a side: 136.0 scenes failing a run against 135.3, p 0.472. Falls, read first, 3 against 5; no kind of death stands out (every corrected p is 1). By `paired.py` on its finished plays it passes; the lead took it so.

- **It acted for eight players:** its line came 4, 4 and 0 times. One died soon after, e40c14-7e487ea-606-echo-101032, at half a heart among five or six magma cubes, past its jump; that scene ends by magma cube in all six runs, on both sides.
- **13 scenes run alone, ten a side; two were named for a read:** e40a20-79a9aad-8675309-kindred-130860 failed 8 against 2 (p 0.0115, stops at 0.01) and …-112700 7 against 3 (p 0.089). Its line is in none of their 40 plays, and no route in the first jumps a gap, on either side (read by the lead): a player in a low tunnel by lava, and
  whether a zombie comes by decides it. In #916's gate the same scene failed 3 against 8.

**Which of its three places had a line when the gate was played:** two. The block after the landing not taken though nearer, and no hop off a wall. The third, a landing not passed while in the air short of its middle, was silent. It has a line since, once a walk, log only (the lead's reading). In the fixtures it speaks in Canopy, Cornertwo and,
alone, in Cornerone.

**Scene 112700 again, on Actions (2026-12-26, `c354f5dd8`, train 71 in):** ten plays, none of its lines, 6 failed. That didn't settle it: a fourth place says nothing, the landing itself nearer and not yet taken. So ten more (run 51886669032), with two lines added in the run alone, never pushed as code: that place's, and one for any route with a gap jump ahead, without which no part of the rule can act. 7 failed. In nine of the ten no route had such a jump, six of the seven failures among them; in the tenth one had, and none of the four places acted. The scene's failures are not this change's.

## Limits

- The hop allowed again after 20 ticks has no staged case: no wall was found that holds a walk so.
- The cut ground is not as it was: day, no mobs, the leaves kept from falling, bedrock under it. Canopy's goal is nearer than the recorded one, on the same route over the gap;
  Treetops starts where its first fall left it and goes by its recorded goal.
