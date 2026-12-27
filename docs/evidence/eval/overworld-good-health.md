# Overworld deaths begun in good health (e40c16, e40c17)

Date: 2026-12-27
Agent / branch: Claude (FACTIONS A), `claude/overworld-good-health-1227`, at the lead's word
Build: the e40c16 batch (arms A and B) and e40c17, as their deaths tables on main and `claude/e40c17-card-1227` give them
Status: read done; **they rest, no outline** (the lead's ruling). No code.

A read only. It proves nothing about any build; it says where the deaths were and whether one answer to a threat stands out.

## Which deaths

The rows of the two deaths tables whose shape is "not so hurt or able to heal" and whose killer is a zombie, skeleton or spider:
e40c16 33 (A 21, B 12), e40c17 18, **51** in all.

- **16 are reached by a row already coming**, each by its own condition as the console and the death's replay let it be read
  (the matchers are in `facts.py`, close to each row's own and not the same):
  - F-25c6p19 4: c16A 202 Kindred 179476, c16A 20261030 Echo 71083, c16A 8675309 Echo 160891, c16B 31102026 Sol 135457.
  - F-25c4gc 3 alone: c16A 404 Echo 161426, c16B 101 Echo 192677, c17 303 Echo 226162 (with he).
  - F-25c4he 5: c16A 606 Sol 180923, c16B 303 Sol 233940, c16B 404 Sol 232441, c17 202 Kindred 248947, c17 505 Kindred 260526 (with k35).
  - F-25c6k35 3 more: c16A 606 Kindred 205298 (with gc), c16B 8675309 Echo 223426, c17 202 Echo 195496.
  - F-25c4gz 1: c17 404 Sol 69797.
- **10 began under 14 health** and are left aside.
- **25 are read.** 19 by day under cover; 20 with 20 or more blocks in the bag; 18 with no armour; 5 with no weapon.
  The median from the start of the trouble to 10 health is 310 ticks.

Split at full health, as the lead asked: 21 of the 51 began at 20 health; 7 of them are reached, 14 read, and 7 of the 14 fought two or more first.
Of the 16 that began at 14 to 19.9, 5 are reached, 11 read, 3 of them fought two or more first.

The per-death table is [deaths.csv](overworld-good-health/deaths.csv): its start, the mobs after it at the start and at 10 health, day or night,
sky or cover, what it was doing, its first three answers and how long each held, its weapon and blocks, and the rows that reach it.

## Its first answer to the threat (the 25)

| First answer | 2 or more mobs | 1 mob |
| --- | --- | --- |
| Fight | 10 | 4 |
| Back off | 3 | 3 |
| None of these | 1 | 2 |
| Take cover | 0 | 1 |
| Dig in | 1 | 0 |

**The survived twins** ([twins.py](overworld-good-health/twins.py)): in the same consoles, an Overworld player went from 14 health or more to 10 or
less with a zombie, skeleton or spider near and did not die in the 1,200 ticks after: **98**. Fight with two or more near came first in 21 of them
(21 %), against 10 of 25 deaths (40 %). The bar was at most half, 20 %: it is missed, and **no answer here is a way out at 14 health or more**.
Back off, take cover and dig in are each too few to stand.

**With two or more near, fight first against any other first answer** (the two tables together): fighting first ended in death 10 of 31 times
(10 deaths, 21 survived), any other first answer 5 of 31 (15 deaths less those 10, 26 survived). Twice as often, but one-sided Fisher p = 0.12,
so no outline on it. The lead's ruling: the same count after e40c18 and the ten games after it; at p 0.05 or under it goes to the lead as
"begun with two or more after it, away from its dig, it doesn't start with the fight".

## The ten that fought two or more

F-25c6k35 (in train 84) is for deaths against two or more at once below ground near the player's own dig. For each of the ten, from
[ten.py](overworld-good-health/ten.py): Y where the trouble began, and the nearest block it dug in the 6,000 ticks before, counted as that rule
reads it (across, with 4 or fewer up or down; "none" where no dig lay within 4 up or down). A block's distance across is not its walk, so these
are at least the steps of its own way.

| Death | Killer | Sky or cover | Y | Dug blocks | Nearest dig across | Within 5 |
| --- | --- | --- | --- | --- | --- | --- |
| c16A 101 Echo 153445 | Spider | cover | 32 | 28 | none | no |
| c16A 303 Kindred 34286 | Zombie | cover | 63 | 8 | 14 | no |
| c16A 404 Echo 166185 | Skeleton | sky | 68 | 34 | 1 | yes |
| c16A 707 Kindred 98664 | Zombie | cover | -15 | 61 | 54 | no |
| c16A 707 Echo 246486 | Zombie | cover | 71 | 19 | 190 | no |
| c16A 8675309 Sol 171507 | Zombie | cover | -39 | 106 | none | no |
| c16B 303 Echo 77521 | Skeleton | cover | 5 | 7 | 41 | no |
| c17 505 Kindred 165528 | Skeleton | cover | 27 | 102 | none | no |
| c17 505 Kindred 229755 | Skeleton | cover | 55 | 25 | none | no |
| c17 8675309 Sol 106380 | Skeleton | cover | -47 | 129 | 1 | yes |

Below ground (under cover, under Y 60): 7 of the ten (and 34286 at Y 63 is near it). **Within 5 of its own dig: 2 of the ten, and 8 are farther
off**, so by this read F-25c6k35's rule does not reach most of them. Both within 5 were killed by skeletons, which its rule (a mob on foot) does
not count either. Its mark stands (the lead's ruling): it counts all such deaths, these ten and those it does reach, about six in ten games, and
the rule whole would leave two or three, so 4 or fewer can still be met.

## Armour

Death rate is deaths over deaths and survived twins (the 25 against the 98). "Plate" is armour 6 or more as the console gives it at the start,
which only an iron chestplate makes in these games; "some" is 1 to 5.

| Armour | Mobs | Died | Survived | Died of all |
| --- | --- | --- | --- | --- |
| none | 2 or more | 10 | 25 | 29 % |
| none | 1 | 8 | 30 | 21 % |
| plate | 2 or more | 4 | 18 | 18 % |
| plate | 1 | 2 | 20 | 9 % |
| some | 2 or more | 1 | 4 | 20 % |
| some | 1 | 0 | 1 | 0 % |
| **none** | all | **18** | **55** | **25 %** |
| **plate or some** | all | **7** | **43** | **14 %** |

The bare ones die at 1.8 times the rate of the others (1.6 against two or more, 2.3 against one): under the three times that would have gone into
the marks of F-25c4he and F-25c4gz. It stays on this page only.

## How to run it again

The scripts read the batches' consoles and death replays unpacked under `S` (`e16a` for e40c16 A, `gz2` for e40c16 B, `e17` for e40c17,
each `e40-seed-<seed>-1/<seed>/console.txt`) and the two deaths tables saved there as `c16deaths.csv` and `c17deaths.csv`; set `S` at their head.
`facts.py` writes `facts.json` into `S` and prints a line a death; `twins.py` prints the twins by first answer and by armour; `ten.py` the ten's table.
The console clock is the "asked again at tick N" / "thinking at tick N" lines alone.

## Remaining limitations and handoff

- Each row's condition is matched from the console and the replay, not by the row's own code; a death can be counted to a row it would miss.
- "Plate" is read from armour points, not from the item.
- Nothing here is a bar for any row. Next: none from this read.
