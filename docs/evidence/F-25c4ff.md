# F-25c4ff — A hunter may stand beside its animal and never strike it

Date: 2026-12-23
Agent / branch: Claude (COMMS), `claude/f25c4ff-hunt-reach-1223`, at the lead's word; found in F-22c177's count
Build: stacked on F-25c4fb (#933, `bc5bb8b44`), whose `NativeFightAction.reaches` it uses
Status: counted, every bar met; its gate to read

## The fault

Two measures for one reach, at three places: the hunt for food (`PortalRunCampaign.hunt`), the hunt for one kind (`huntFor`, chickens for feathers) and sheep for wool (`BuildRunner`).
- **The walk** goes to within 2 of the animal's block, by whole blocks (`NativeGoToSkill.goalReached`). It has arrived two blocks along, up to 3.16 from centre to centre.
- **The strike** is asked for within 2.8, centre to centre. Farther than that the hunt asks for the walk again, which has arrived.
- **The blow** itself is taken within 3 of the eyes to the animal's body, in sight (`NativePlayerBody.attack`).

It ends when the animal moves, which in play it mostly does.

## How often: the mark for the next ten games

**e40c14 (build `7e487ea`, ten games): 138 spells, 138 seconds of console time.** Counted with:

    python3 tools/corpus/approach_spells.py CONSOLE.txt.gz ...

A spell is four or more "Approach …" walks completed in a row by one player, the same words each time, no other task of its ended between them, its last logged block the same. Its length is the
console's clock, first walk to last. **What it cannot tell:** the block is the goal lines', so a small move between two of them does not show; some of the 138 may be a player that follows an animal
step by step. Read it against another ten games counted the same way.

| Seed | Spells | Seconds | Longest, walks |
| --- | --- | --- | --- |
| 101 | 9 | 1 | 7 |
| 202 | 15 | 8 | 5 |
| 303 | 12 | 9 | 7 |
| 404 | 3 | 0 | 4 |
| 505 | 6 | 4 | 5 |
| 606 | 2 | 0 | 5 |
| 707 | 37 | 33 | 31 |
| 8675309 | 6 | 2 | 6 |
| 20261030 | 2 | 3 | 5 |
| 31102026 | 46 | 78 | 22 |

By animal: rabbit 84, pig 16, cow 12, sheep 9, chicken 7, sheep for wool 6, chicken for feathers 4.

## Criteria (committed before the fixture and the mend)

- **CHICKEN, STAGED:** a player with a stone sword and no food; a chicken that cannot move, two blocks along, at the far corner of its block (2.8 along and 0.8 across, 2.91 off). A blow reaches it
  from there.
- **RABBIT, STAGED:** the same with a rabbit at the very corner (2.96 along and 0.96 across, 3.11 off). A blow does not reach it from there (3.07 from the eyes), so the hunter must go closer.
- **Judged, each:** the animal dead within 200 ticks of the goal's start.
- **Main fails at least 7 of 10 of each; the mend passes 40 of 40.** "Main" is #933's head, the branch's base.
- **The mend** (narrowed after the first count, see below): one measure at all three places: it strikes where the blow would be taken (`NativeFightAction.reaches`; the animals are already only those in sight). Where the walk has ended and it still
  does not reach, it goes to within 1. One line when it strikes from past the old 2.8. One when it goes closer (added at the lead's word before the count).
- **Strikes refused** (added after the first count, before the second): in the three class rounds together at most 27, and never three in a row at one player's hunts
  (`tools/corpus/refused_strikes.py`). The base's first two rounds had 5 and 7, none in a row.
- **The hunting classes ×3:** every gametest class that stages a cow, pig, sheep, chicken or rabbit and either starts a goal or names a hunt: `NativeAttackWear`, `NativeBedRetry`, `NativeFactionPlay`,
  `NativeFollowUp`, `NativeFoodFloor`, `NativeFoodStock`, `NativeHerdPair`, `NativeHungryCrossing`, `NativeLessons`, `NativeLifeFirst`, `NativePortalCampaign`.
- **A paired gate,** against #933's head on the other side. Expected: spells of the kind above fewer on the branch; the line above seen.
- **Not staged:** the feathers and wool hunts. They ask the same one method as the food hunt, which is.

## The first count, and why the mend was narrowed (2026-12-23)

The mend first struck from wherever the blow would be taken (282ee5caf). It passed every bar set for it: 40 of 40 of each case, the base 0 of 10, the classes 144 of 144 three times. **Read further, it cost
strikes:** one is asked for from the edge of reach, the animal moves while the blow is readied, and it is refused. Three refused in a row set the animal aside for a minute.

| Hunting classes, a round each | Landed | Refused, out of reach | Three in a row |
|---|---|---|---|
| The base (bc5bb8b44) | 132, 130 | 5, 7 | 0 |
| The first mend (282ee5caf) | 130, 138, 135 | 19, 17, 23 | 2 |

**So past the old 2.8 it now strikes only where the walk to the animal has ended,** the place the fault is; while there is walking left it walks on, as before. Its lines are said once an animal, not at each look.

## The second count, of the narrowed mend (e96ffcb32; 2026-12-23, one Linux container, two servers at a time)

| | The base | The mend | Bar |
|---|---|---|---|
| CHICKEN | 0 of 10 (965bcd547) | **40 of 40**, dead after 12 to 14 ticks, struck from 2.91 off | base fails 7, mend 40 of 40 |
| RABBIT | 0 of 10 (965bcd547) | **40 of 40**, dead after 14 to 16 ticks, gone closer to | the same |
| The hunting classes, 144 cases a round | 2 of 2 rounds (bc5bb8b44) | 3 of 3 rounds | all pass |
| Strikes refused, a round | 5, 7 | 8, 7, 8: **23 in all** | at most 27 in all |
| Refused in a row | never two | never two | never three |

- **The base's failures are the fault itself:** "Approach …" to the end of the watch, 2.91 off, and 3.11 or 3.08 off.
- **In the hunting classes it rarely acts:** three strikes from past 2.8 in three rounds, each at a cow, and no walk closer.

