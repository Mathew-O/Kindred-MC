# E-40 — e40c22 read against the marks written before it

Date: 2027-01-02
Agent / branch: temporary worker for the Engineering lead, `claude/e40c22-read-0102`
Build: `4f8f7c9a204d2f9cddd5ac7cf84d9da80d1be538` (train 94), run 52355177573, ten three-player games, 288,000 ticks each, no model key. All ten whole. No reserved gate seed in it.
Status: read of three items. The card's other marks are **not read here**. E-40's exit bar is **not met**.

## Question

On the earned-progression track and the survival dependency under it: did e40c22 meet what was written before it ran, in the [card](https://github.com/Mathew-O/Kindred-MC/blob/claude/e40c22-card-1228/docs/evidence/eval/e40c22/card.md)? Every change in this build was written by a developer. Nothing here is a player learning.

## Verdicts

| Item | Bar written before | e40c22 | Verdict |
| --- | --- | --- | --- |
| 1. F-25c6n46, toe-held edges | Twenty games: 0 such deaths done, 1 read, 2 or more back | 0 shown, 3 that can't be decided, of 25 Nether deaths, ten games | **Undecided** |
| 2. Fortress trips turned home before a blaze | None: the card lists it "to tell" | 9 of 27 trips (e40c21: 11 of 30) | **No mark to meet** |
| 3. Stuck under 24 min on 7 of 10 seeds | as stated | 0 of 10; mean 77.2, median 60.2 | **Missed** |
| 3. Deaths a game hour, median 0.5 or less | as stated | 1.62; 68 deaths | **Missed** |
| 3. First iron pickaxe, median under 30 min | as stated | 20.9 min | **Met** |
| 3. Portals lit on 7 of 10 | as stated | 10 of 10 | **Met** |
| 3. Held, no pickaxe, too little wood: its row opens at 40 min in ten games | opens at 40 | 39.3 Overworld, 105.0 both worlds, by another rule than the 19.3 before | **Undecided** |

## 1. F-25c6n46

The card counts "Nether deaths by its own step with its middle over an open cell, by `toes2.py`". That script builds the ground from the seed with a module that is not committed, so it **was not run**. [takeoff.py](e40c22-read-scripts/takeoff.py) applies its test to the recorded fights; the console decides the rest, by hand.

The wider baseline, 24 of 115, is a different count: [nether-beginnings](nether-beginnings.md)'s class "Off an open edge over lava, or by its side", where deaths are "each in one group only, by what put the player over or killed it". By that class e40c22 has **6 of 25** (e40c21 4 of 29). The rule spoke 10 times in the ten consoles.

Console line numbers are in `batch-<seed>-console.txt` on `claude/corpus-data-e40c22-0102`. Ticks are the console's (`eval-result.json`'s plus 162).

| Game, player, tick | Lines | What they show | Own step off a toe-held edge? |
| --- | --- | --- | --- |
| 303 Sol 111792 | 57504, 57516, 57530 | recorder: skeleton hit on the ground at tick 111700, then in the air at Y 73 | no, knocked |
| 303 Sol 270552 | 131594, 131615, 131630 | recorder: blaze hit on the ground at tick 270473, then in the air at Y 68 | no, knocked |
| 101 Sol 135738 | 64060, 64078, 64089 | lost 1.5 health and rose from Y 67 in a gap in the recording; magma cubes there | no, knock inferred |
| 404 Sol 266928 | 142366, 142373, 142383 | cube hit (8.3 to 6.3 health) in a gap; "in the air, lava under its way" | no, knock inferred |
| 101 Sol 212849 | 102603, 102605, 102630, 102639 | a cube's hit at tick 212759 ends a fight at Y 70; one block west a walk is asked; then the fall | **unknown**: takeoff not recorded, no blocks kept there |
| 303 Sol 47914 | 26217, 26229, 26233, 26259 | walking along the fortress, alight from a blaze's shot, then down at the lava below the floor | **unknown**: shot or step, takeoff not recorded |
| 505 Echo 152874 (a fall, not over lava; grouped with piglins) | 74390, 74402, 74438 | backing off a piglin at 1.0 health, climbed, then hit the ground at Y 61 | **unknown**: takeoff not recorded |

With two or more of the unknowns its own step, the row would already be at "back out". The consoles cannot say. The two walking cases also may not be on a path that asks the rule (`toes2.py` reads fights only).

### All 25 Nether deaths, by that page's classes (hand judgement)

| Began | e40c22 | e40c21 | Forty games e40c18–21 |
| --- | --- | --- | --- |
| Piglins, brutes, hoglins, not over lava | 6 | 6 | 28 |
| Off an open edge over lava, or by its side | 6 | 4 | 24 |
| A ghast (two knocked into lava, footing unknown; two fireballs) | 4 | 0 | 3 |
| The fortress's own mobs | 3 | 5 | 18 |
| Its own bridge or perch shot off (303 Echo 250094, 31102026 Sol 159759) | 2 | 4 | 13 |
| Other mobs away from the fortress | 2 | 5 | 7 |
| Hurt and unfed on the way home | 1 | 4 | 14 |
| In no class: lava ran onto it on its bridge (404 Sol 125562) | 1 | 0 | 0 |
| Hop off a wall; held on magma | 0 | 1 | 8 |

## 2. Fortress trips

`again.py` and `empties.py`, unchanged; e40c21 rerun the same way gives its published 11.

| | e40c18–20 ([again.md](fortress-stages/again.md)) | e40c21 | e40c22 |
| --- | --- | --- | --- |
| Trips that came to a fortress / games | 86 / 19 of 30 | 30 / 8 of 10 | 27 / 5 of 10 |
| First turned home for food before a blaze was seen | 33 | 11 (5 games) | **9 (2 games: 303, 606)** |
| of those, nothing to eat going in | not retold | 5 | 5 |
| Rod home (trips) | 8 | 2 | 2 (303 only) |

Forty games before: 44 of 116. All nine are in two games, so 9 of 27 against 11 of 30 shows no change.

## 3. Standing columns

Four columns, minutes a game: official 74.0, missed 0.0, circles 0.1, clock not running 3.2 = **77.2** (e40c21: 80.5, 7.6, 1.3, 24.2 = 113.6). The former lead's 77.2, 0 seeds under 24 and 68 deaths are **confirmed**.

| Seed | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Stuck min | 79.0 | 131.1 | 186.8 | 25.6 | 55.6 | 57.0 | 63.3 | 96.3 | 31.2 | 46.4 |
| Deaths | 5 | 6 | 6 | 8 | 3 | 7 | 9 | 5 | 8 | 11 |
| Portal lit, min | 76.6 | 117.1 | 75.4 | 29.8 | 36.3 | 65.4 | 46.7 | 52.3 | 44.0 | 58.7 |
| In the Nether (of 3) | 2 | 1 | 1 | 3 | 2 | 3 | 3 | 2 | 3 | 2 |
| Picked up a rod (of 3) | 1 | 0 | 0 | 3 | 0 | 0 | 0 | 0 | 0 | 0 |

**Stuck by cause**, [causes.py](e40c15/causes.py)'s rules, official and missed minutes only (739.8 of 772; e40c21 881.0):

| Cause | e40c22 | e40c21 | Mostly |
| --- | --- | --- | --- |
| others (no rule holds) | 206.2 | 124.2 | 101 Kindred 43, 606 Sol 36, 202 Sol 30 |
| prepare, no step | 159.2 | 31.3 | 20261030 Echo 139 |
| walk to or from the portal | 121.0 | 96.0 | spread over many, 15 at most each |
| fortress, others; idle by the fortress | 63.2; 46.5 | 119.7; 227.4 | 202 Echo 49; 43 |
| prepare, others; no pickaxe below, above | 52.6; 38.0, 13.9 | 34.4; 11.3, 6.0 | |
| deep water; home refused; way in; bare over portal | 22.9; 9.8; 6.0; 0.6 | 6.0; 3.0; 6.2; 6.0 | (e40c21 also: flooded cave 119.4, hoglin 90.0) |

The longest holds, by player:

- **20261030 Echo, 147 min,** from tick 120,300 to the end, round -121, 20, 43, with a pickaxe. Why: **unknown**; not read past its "waiting for a feasible step".
- **202 Echo, 92 min,** 66 of them at -11, 123, -148 to the end, no pickaxe. F-25c4hg's climb by hand took it there from Y 40 (console ticks 192809, 199553). The same shape as the two players under the Nether's roof in e40c21.
- **101 Kindred, 59 min,** on the way back with rods, no pickaxe. Why: **unknown**.

Without the two that stood on one spot thirty minutes or more to their game's end (20261030 Echo, 202 Echo) the mean is about 53 and still no seed is under 24.

**A player lost:** 8675309 Kindred left play at tick 192,084, "Pillar effect cannot be verified; reconcile" (lines 102979–103000), for the last 80 minutes. None of that is in the stuck minutes.

**No pickaxe and too little wood** ([picks.py](e40c22-read-scripts/picks.py)): 39.3 min Overworld and 65.7 Nether; 101.9 more unknown (no kept moment near). The earlier 19.3 was a hand class, "below ground without a pickaxe", in [e40c21's rows](stuck-by-change/e40c21-rows.md). The same rule on e40c21 gives 49.4 and 24.0, with 307.2 unknown. The two are not comparable, and 39.3 plus unknowns may pass 40.

**Deaths by cause** (`eval-result.json`, [counts.py](e40c22-read-scripts/counts.py)):

| | e40c22 | e40c21 |
| --- | --- | --- |
| Zombie (with zombie villager) | 16 | 7 |
| Lava (Nether 11 in e40c22) | 12 | 7 |
| Skeleton's arrows (with one fall) | 12 | 9 |
| All deaths: Overworld, Nether | 68: 43, 25 | 55: 26, 29 |
| A player hour: Overworld, Nether | 0.39, 2.64 | 0.26, 1.47 |
| Nether player hours; trips in (home, dead, end) | 9.5; 60 (34, 24, 2) | 19.7; 58 (23, 29, 6) |

## Method and commands

Consoles and results: `claude/corpus-data-e40c22-0102`. Kept moments and fight recordings: the run's ten `e40-seed-*` artifacts (e40c21's: run 52330729566). Lay them out as `RUN/<seed>/{console.txt, eval-result.json, usercache.json, replays/}`, with `encounters.tar.gz` unpacked to `RUN/<seed>/enc/`. From the repository root, `S` being the ten seeds with commas:

```
python3 tools/eval/unclocked_stays.py RUN $S -v
python3 docs/evidence/eval/e40c15/causes.py RUN $S -v
python3 docs/evidence/eval/fortress-stages/again.py RUN -v     # and empties.py RUN
python3 docs/evidence/eval/e40c22-read-scripts/counts.py RUN   # and picks.py RUN, takeoff.py RUN
```

## What counts against, and limitations

- The stuck bar and the death bar are missed again; Nether deaths a player hour are higher than in e40c21.
- A lower stuck mean than e40c21's is **not** shown to be anything's doing: batches of one build differ by about 24 minutes a seed.
- One batch, other builds beside it. No change is judged by these totals.
- Classes of death and the reading of takeoffs are one reader's judgement; `toes2.py` itself was not run.
- The card's other marks (F-25c4ic, F-25c4eo7, F-25c4hx, F-25c6k52, F-25c6k45, F-25c4ea2, F-22c242 and those over more games) are unread.

## Next step

Before 2027-01-27, keep the kept moments and recordings of the seeds still in question (101, 303, 505, 202, 20261030): the corpus branch has consoles only. Then read 20261030 Echo's hold, and judge F-25c6n46 at twenty games with `toes2.py`'s ground module committed or `takeoff.py` agreed beforehand.
