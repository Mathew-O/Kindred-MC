# F-25c4fb — A foe out of a blow's reach is gone closer to, though it is near by the feet

Date: 2026-12-23
Agent / branch: Claude (LOOPS) / `claude/f25c4fb-low-foe-1223`, at the lead's word; found in #917's CI
Status: done 2026-12-23. Counted, every bar met; its gate, 51281007911, passed.

## The case

`NativeWayInGameTests.fromTheNearSideItStillGetsIn` on main `8fbcdc303` (with F-25c4er), Actions run 51261775503, job 158345334626. Digging down to its portal, the player met a silverfish 2.0
blocks off on its stair. It fought it 21 times, each to the fight's own limit, **and never swung**: some 6,300 of the scene's 8,000 ticks. Its food went from 20 to 0, it was hurt, and it sealed
itself in short of the portal's level.

**In play it's rare:** of 30 "has not swung" lines in e40c14's ten games, none has this sign.

`fromTheOtherNearStartItStillGetsIn`, red on #915 (job 158339842766), is not this: there is no fight in it. Its dig was refused on all four sides after it had sealed itself in (F-25c6k20).

## Why

**A fight counted a foe as in reach by the feet; a blow is measured from the eyes.** `NativeFightAction` stops closing in at 2.8 blocks, feet to feet. The game lets a blow land 3.0 from the eyes to
the body. A silverfish two down and close by is 2.0 off by the feet and 3.3 from the eyes. So the player stood on the lip and struck at it, `NativePlayerBody.attack` refused each time without a
word, and it never went closer. **Under a low roof, as in a stair, it stays so for good.** With room to jump, the jump takes it past 2.8, it closes in, and drops down to it.

F-25c4er let the silverfish be each time, and took it up again within 3 to 10 ticks, by the same measure from the feet.

**A first reading was wrong,** and was told to the lead as the likely cause: that the jump for a critical puts the foe out of reach, and a strike from the ground would land. Staged, the foe is out
of reach from the ground too. That mend would have changed nothing.

## What changes

- **On the ground, a foe near by the feet but out of a blow's reach is closed in on.** The same test as `attack`'s own.
- **F-25c4er's "in reach" is by the eyes too.** So a foe that cannot be struck stays let be.
- **It is said, once a fight each:** "goes closer to the …, D off by the feet, but E from its eyes", and "strike at the … refused: out of reach / hidden / not allowed now".

## Seen so far (not counted), two runs a side

| `NativeLowFoeGameTests`, STAGED: a silverfish that doesn't move, in a drop at the player's feet | Main `8fbcdc303` | With the mend |
| --- | --- | --- |
| Two down, a low roof | **never struck in 300 ticks, 2 of 2** | struck at tick 22 and 23 |
| Two down, room to jump | tick 21 | 22 and 23 |
| One down, a low roof | tick 17 | 17 |
| One down, room to jump | tick 19 | 19 |

The unreached-foe, combat, melee and edge-fight classes: 15 of 15, twice.

**The two guards, three runs a side:**

| | Main | With the mend |
| --- | --- | --- |
| Two down, lava in the floor past it | never struck; never in the lava, unhurt | the same: it goes closer once, then keeps back |
| A zombie on level ground, stone sword | first blow at tick 23 to 25, dead at 51 to 53, each blow a critical or the last | 23 or 24, dead at 51 or 52, the same |

## Criteria, before any count (the lead's)

| Case | Main ×10 | Branch |
| --- | --- | --- |
| Two down, a low roof | at least 7 fail | 40 of 40 |
| The three other drops | given | 40 of 40 |
| Guard: lava past it. Never in it nor alight, unhurt over 300 ticks | given | at least 19 of 20 (40 played: at least 38) |
| Guard: a zombie on level ground. Dead, with two blows or more a critical or the last; its median time no longer than main's by more than 5 ticks | at least 9 pass | at least 19 of 20 (40 played: at least 38) |

Then the fight, cover and way-off classes ×3, and one gate.

## What to know when reading the gate

- **It may never show this acting.** No such fight is in e40c14's ten games. The proof is the cases above, and the near starts of `NativeWayInGameTests` in F-25c6k20's forty runs, where a fight without a swing is
  counted apart (the lead).
- **What is expected, written before the gate was sent.** The sign of the fault, ten or more refused strikes in 40 ticks, is in none of 18 corpus runs at hand (the gates 51240689339, 51240924263 and 51252800154, both
  sides). Those runs have about 5 fights with silverfish or cave spiders each, and 37 with spiders of any kind. So: **"goes closer to the …" from none to a few a run.** Where it isn't in a scene's log, that
  scene's result is not this change's doing.
- **"Strike at the … refused" is not the change acting.** It only logs, once a fight, what was silent before. It can come in any ordinary fight where a strike is tried too high in a jump, so it may be common. The own-lines
  tool will take it for one of the change's lines, and deaths after it alone are cleared by that.
- **What it touches,** from the bodies' sizes (the lead's reading): only a low foe below the player. A zombie or a creeper two down is always within a blow when it is within 2.8 by the feet. A silverfish, a cave spider, and
  a spider in part of the range are not.
- **A hunt doesn't use this fight.** It strikes with `native_attack`, so no "goes closer to the chicken" is to be expected. Its blows can be refused in the
  same way, but there's no loop there: in e40c14's ten games 170 of some 2,400 hunting blows were refused as out of reach, never more than twice in a row for a player (164 single, 3 pairs). It steps closer or goes
  elsewhere by itself (the lead's count).

## The count (run 51276465280, on GitHub's runners)

`dda050889` against main `8fbcdc303` with the cases alone (`d8af4ab28`).

| Case | Main ×10 | Branch ×40 | Bar |
| --- | --- | --- | --- |
| Two down, a low roof | **0 pass**: never struck in 300 ticks | 40, struck at tick 21 to 23 | met |
| Two down, room to jump | 10, at 21 | 40, at 16 to 23 | met |
| One down, a low roof | 10, at 17 | 40, at 17 | met |
| One down, room to jump | 10, at 19 | 40, at 19 or 23 | met |
| Guard: lava past it | 10 | 40, never in the lava nor alight, unhurt | met |
| Guard: a zombie on level ground | 10, dead at 51 to 53, median 52 | 40, dead at 50 to 56, median 52 | met |
| 33 fight, cover, way-off and hearing classes ×3 | not run | 594 of 594 | met |

- **The guard's blows are the same:** three on each side, each a critical or the last, in all 50 runs.
- **It acted in all 120 plays of the three cases two down,** and in none of the 33 classes. Neither of its lines is in those.
- **By the lava neither side strikes the silverfish.** The player goes closer once, then keeps back.

## Its gate passed (run 51281007911)

`dc5e8ad78` against main `8fbcdc303`, three whole runs a side: 131.0 scenes failing a run against 128.7, p 0.341. No kind of death stands out (every corrected p is 1). None of its 17 scenes run alone, ten a side, is over the line. Two things were named for a read (the lead took both readings):

| Named | Read |
| --- | --- |
| e40a24-83321ac-707-sol-143252, 6 of 10 failed alone against 2 (p 0.085) | shot by a skeleton; neither of this change's lines comes in that scene in any of the ten plays |
| factions-e40a16seeds-b7b4bec-707-kindred-90496, slain by a zombie 43 ticks after "strike at the zombie refused" | unarmed at 4.2 health among three zombies; all six runs, on both sides, end so |

**It acted five times in the three runs** ("goes closer to the …"); the rest of its 22 lines are refused strikes, which it only logs.
