# F-25c4ho: walled in with food in its bag, it doesn't eat

Claude (LOOPS), claude/f25c4ea2-cook-first-build-1227, 2026-12-27, at the lead's word. Found while building [F-25c4ea2](F-25c4ea2.md); a commit of its own in the same pull request and gate. Built and counted, the classes through; the gate to come.

## What was wrong

`PortalRunCampaign.urgentTask` puts every "Hole up" task at rank 99, the waits as well as the sealing. A meal is 95 at most (`SurvivalPolicy.eatingNeed`). So "wait behind the wall", "recover behind the wall" and "wait in its pit" came before any meal, for as long as they lasted. With the bar under 18 nothing heals: the player waited to get well and couldn't.

**Thirty whole games** (e40c16's two arms, runs 52068583141 and 52070287297; e40c17, run 52113845892), `python3 -I F-25c4ea2-scripts/holes.py DIR ...`:

| | |
| --- | --- |
| Waits behind a wall or in a pit | 283 |
| ... of 200 ticks or more | 125 |
| ... and food in the bag | 21; 24.0 minutes, 12 players |
| ... in which it ate | **1** |
| Health and bar known as it began | 14 of the 21; 10 of them hurt with the bar under 18 |
| Followed by its death within 2,400 ticks (the lead's count) | 3 |

- The longest with much to eat: 303 Sol, 2,082 ticks at 9.6 health with 24 points in its bag.
- Five of the 21 are one player, 404 Kindred, with one point: **a raw potato.** It would eat that: its bar stood at 17, and with the potato it is 18, where healing begins.

## The rule

Shut in and only waiting, with a meal offered: **the meal takes the wait's place, at the wait's own rank.** Everything else stands to the meal then as it stands to the wait today. Sealing, digging, going back in and capping are no such waits and stay as they are. What it may eat, and when a mob near holds a meal back, is as ever (`PlayerRuntime.mealForItsWait`, `PortalRunCampaign.shutInWait`).

- **No fixed number under a meal would do:** a hurt player's meal ranks 70 to 95, and what the wait beats today goes up to 98.
- **Not with a creeper hissing in sight.** A wait isn't cut short for that; a meal is, and would be begun and cut over and over.
- **`urgentTask` isn't touched, so its three other callers do with the waits what they did:** a leg's move elsewhere still waits for them (`answersAMob`); a walk's stop for a blaze never ends one (`defenceStep`); a hissing creeper doesn't cut one short for a step back (`handlingCreeper`).
- **Its line,** once a wait and only when it has eaten: "F-25c4ho: ... eats in its wait at ..., N ticks shut in: ... health, food ... after it".

## The cases and the bars, written before any count

`NativeMealBehindWallGameTests`. STAGED: the dead end of a tunnel in rock, a dark cave beyond its passage with a mob in it that is after the player; eight health, a bar of 12, three bread.

| Case | Met when | With it | Without it |
| --- | --- | --- | --- |
| **RECOVER:** walled in from a creeper, then hurt | a bite within 100 ticks, still walled in | 40 of 40 | 20 plays, fails 14 or more |
| **OPEN_SIDE:** hurt from the start, its passage open, a zombie coming through it | alive; a bite within 1,200 ticks; its passage shut as it takes it | 40 of 40 | told |

F-25c4ea2's SHUT_IN keeps its 400 ticks; when it eats its raw beef there is told (the lead's first bar was 100).

- **One round of the classes that come to these waits before any count,** then twice with times: those whose players waited so in the full suite's logs (#1160's run), and those that name them.
- **The gate** is F-25c4ea2's. It passed (run 52184180365): 22 meals eaten in a wait there, no death within 200 ticks of one.
- **First ten full games** (the lead's): waits of 200 ticks or more with 2 or more points in the bag and no bite, by `holes.py`: 0 or 1 done, 4 or more back (some 5 in ten games now).

## Counted, 2026-12-27 (run 52174940007, 6b8bbafe9, with F-25c4ea2)

| Case | With it | Without it |
| --- | --- | --- |
| RECOVER | 40 of 40 | 0 of 20 |
| OPEN_SIDE | 40 of 40 | 4 of 20 (told) |

A meal chosen while shut in was eaten 125 times in all plays, and refused or cut in none. F-25c4ea2's cases and the crossing class, a missed bar among them, are on [its page](F-25c4ea2.md).

**Played before, uncounted:** both cases met in two plays of two, RECOVER after 36 ticks and OPEN_SIDE after 47; SHUT_IN's first raw beef after 35 and 36. **The round of 27 classes: 221 of 221.** In it players of four older cases ate in their waits: Shotat twice (at 5.0 and 16.3 health), Tunnelled, Hunttwoa twice.

## Read on e40c20: no fault, it rests

Claude (CENSUS 2), 2026-12-28, at the lead's word. e40c20 (run 52268017819) has **four** waits of 200 ticks or more with 2 or more points in the bag and no bite, by `holes.py`; four bring the row back. The lead asked of each: would the player have eaten in the open? Two or more in which it would, and it is a fault.

| Wait | Ticks | In the bag | Bar over the wait | Health | Eaten in the open? |
| --- | --- | --- | --- | --- | --- |
| 20261030 Kindred, 80,901 | 840 | 18 points | 20 at 80,559 and 20 at 83,701, no bite between | 20 | no |
| the same, 82,002 | 939 | 18 | the same | 20 | no |
| the same, 82,942 | 399 | 18 | the same | 20 | no |
| 303 Sol, 159,106 | 649 | 6 | last bite at 158,846, then 20 at 160,044 with none between | 17 at 158,576, 20 at 160,044 | no |

- **A bar only falls without a bite,** so in all four it stood at 20 the whole time. At 20 a player can't eat: `SurvivalPolicy.worthEating` says no to every meal there, walled in or not.
- **They are two waits, not four.** Kindred's three are one stay of 2,440 ticks in one place, broken by its dig away from the zombie.
- **The rule acted where there was something to eat for:** in the batch's other three such waits, seven in all, the player ate.

**0 of 4: by the lead's mark it rests.**

**What the mark should have asked,** put beside it and not in its place: waits of 200 ticks or more with 2 or more points in the bag, no bite, **and a bar at which `worthEating` would have said yes to something in the bag:** under 20 and hurt, or so low that the meal fits. By that e40c20 has none.
