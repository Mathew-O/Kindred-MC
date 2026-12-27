# The 29 first lives that ended in the Overworld

Claude (COMMS), 2026-12-27, at the lead's word. A read, no code. Card e40c16, both arms, twenty whole games; the deaths from RUNNER 2's `e40c16/deaths.csv` (#1106), consoles from `claude/corpus-data-e40c16-1227`. NETHER LAVA read the 25 in the Nether (#1108).

## In short

- **The largest cause with no row: going down for the portal's lava with nothing to eat. Eight of the 29.** The mark for an outline was 8. In one of the eight, lava killed at 20 health, and food would not have changed that. **Without it, seven.** So it is met by the condition and missed by one if each has to be a death that food could have changed.
- **The food floor (F-25c4ea) is never asked there.** `PortalRunPlanner` asks for food before mining iron or diamond, and leaves out the cast's work by design. A player casting its portal has no more ore to mine, so nothing asks again until it is badly hurt.
- **Fifty games say the same.** First lives below ground at that work: 0.63 deaths an hour with an empty bag, 0.18 with food. All 15 deaths with an empty bag had the bar under 18; 8 hours with an empty bag and the bar at 18 or more had none.
- **21 of the 29 began their last trouble with nothing to eat and the bar under 18,** so not healing.

## The 29 by cause

| Cause | Deaths | Which | The row |
| --- | --- | --- | --- |
| **At the cast's work below, bag empty, bar under 18** | **8** | A 101 Sol, A 202 Kindred, A 20261030 Echo, A 707 Kindred, A 8675309 Echo, B 20261030 Sol, B 20261030 Echo, B 303 Echo (the one in lava) | **none** |
| Below at other work, bag empty, bar under 18 | 7 | A 20261030 Sol, A 31102026 Sol, B 505 Kindred (iron); A 8675309 Sol, B 31102026 Kindred (hurt, holed up or digging elsewhere); B 101 Echo, B 707 Echo (held at the crossing for food) | F-25c4ea; F-25c4gh in part; F-25c4ea1 |
| On its errand for food, near the surface, under 5 health for long | 4 | A 404 Kindred, A 707 Sol, A 707 Echo, B 707 Sol | F-25c4ey with ey3 (fishing) |
| A fight below, fed or nearly: too many, or lava or a fall beside it | 6 | A 202 Sol, A 303 Kindred, A 505 Sol (lava); A 505 Kindred (seven at Y 25, no armour), B 101 Sol (no armour), B 31102026 Sol (skeletons) | F-25c6n32 for the lava (its guard holds in the Overworld too); none for the rest |
| By night at the water, zombies then a skeleton | 1 | A 404 Echo | none; one |
| Sand on its head, digging out by hand | 1 | B 404 Sol | F-25c4ed near it; one |
| Its portal's lava side; then burning | 1 | B 606 Echo | F-25c6n26 |
| A polar bear, resting to heal beside it | 1 | B 707 Kindred | none; one |

- **21 were below Y 50.** 20 by day, 9 by night; 26 under cover. 7 wore no armour, 6 had no shield.
- **Killers:** zombies 10, skeletons 9, spiders 2; lava 4; one each by a fall, fire, sand and a bear. **So 21 of 29 fell to common mobs, most of them players that could not heal.**

## The eight

"First so": the bag empty and the bar under 18 at that work.

| Death | First so | Health then | How long before the last trouble | Of it by day at 12 health or more |
| --- | --- | --- | --- | --- |
| A 101 Sol 52614 | Y -33 | 20 | 3.7 min | 1.9 min |
| A 202 Kindred 179476 | Y -30 | 17 | 1.1 | 1.1 |
| A 20261030 Echo 71083 | **Y 63** | 13 | 11.5 | 1.9 |
| A 707 Kindred 98664 | **Y 63** | 16.1 | 13.0 | 2.0 |
| A 8675309 Echo 67696 | Y -18 | 20 | 22.7 | 5.1 |
| B 20261030 Sol 43466 | **Y 63** | 12 | 0.6, by night | 0 |
| B 20261030 Echo 60711 | **Y 52** | 17.5 | 28.9 | 13.8 |
| B 303 Echo 77521 | Y 1 | 11.2 | 8.7 | 3.9 |

- **Four were at the surface when it first held,** and went down.
- B 20261030 Echo was on its errand for food for its last 3,977 ticks. At the end the errand's step up and the cast's step down took turns, one block each.
- Six of the eight had chosen no site for a frame yet. They were on the way down to lava, or searching for it.

## Fifty games

First lives, under Y 50 in the Overworld: main-t74, main-t76, e40c15, e40c16's two arms.

| | With food: hours | deaths | an hour | Empty: hours | deaths | an hour | p |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **The cast's work** | 21.9 | 4 | 0.18 | 23.8 | 15 | **0.63** | 0.015 |
| ... by the bag 2,400 ticks before | 22.4 | 4 | 0.18 | 23.2 | 15 | 0.65 | 0.012 |
| ... by the bag 6,000 ticks before | 22.7 | 6 | 0.26 | 22.9 | 13 | 0.57 | 0.087 |
| Other work | 52.9 | 5 | 0.09 | 54.4 | 29 | 0.53 | <0.0001 |
| All of it, by the bag 6,000 ticks before | 78.2 | 18 | 0.23 | 74.4 | 35 | 0.47 | 0.008 |

- The bag as it was some minutes earlier is there because a player in trouble eats its last food. The difference shrinks and stays.
- **Not shown to be the cause.** A player with food may be doing better in other ways. And it differs by batch: at the cast main-t74 and e40c15 show no such difference; main-t76 and both arms of e40c16 make it.
- **Other work is the larger half,** 29 deaths, and a row covers it: the floor is asked there, and mostly answers "not offered (below ground)" or has spent its look. Why it doesn't feed them isn't read here.

## Does the floor feed a player when it is asked?

The lead's question before any code, with the mark: 40 % or more of the spells end with 12 points (`FoodStock.LOW`) in the bag as the player goes down, and it is built; less, and the outline is about why the look finds nothing, and waits for the games with fishing (e40c17).

A spell: asked at the surface, by day, unhurt, before going below, with under 12 points; it ends as the player is next under Y 50. e40c16's twenty games.

| Spells | Of them | 12 or more as it went down | 12 or more at some time | Empty as it went down | Minutes to 12, middle | Minutes to going down, middle |
| --- | --- | --- | --- | --- | --- | --- |
| **All** | **59** | **18 (31 %)** | 24 (41 %) | 21 | 0.9 | 4.9 |
| Game hunted or walked to | 31 | 18 (58 %) | 23 | 4 | 0.9 | 5.2 |
| Water | 0 | | | | | |
| **Neither** | **28** | **0** | 1 | 17 | 3.0 | 3.9 |
| Begun with an empty bag | 24 | 3 (12 %) | 3 | 19 | 1.4 | 5.8 |
| ... of these with no game | 16 | 0 | 0 | 16 | | 5.6 |

- **31 %: under the mark.** 41 % had 12 at some time; some of it was eaten before they went down. The question was the bag as it went down.
- **It feeds a player that has game in sight, within a minute, and nobody else.** Its look for game out of sight fed none of 28.
- Five more spells ended in a death. In the thirty games before (main-t74, main-t76, e40c15): 36 of 88, 41 %; with no game 6 of 38.

## An outline, kept for later

*The lead's word, 2026-12-27: points 1, 2 and 4 are the first build, if there is one; point 3, the climb from below, is left out of it. The exception from the moment a site is chosen stays, with corpus 404 kindred-127500 played on it. Live mark over twenty full games: deaths at the cast's work with an empty bag at most half as many an hour as the 0.63 here.*


1. **The floor is asked before the cast's work too,** as before ore: the bag under the floor, no site chosen for the frame, no lava in a bucket. F-25c4ea's exception stays from the moment a site is chosen: a fish at the cast's own water left a player in its loop (corpus 404 kindred-127500).
2. **At the surface:** its look, as it stands: by day, at 12 health or more, one a spell. That is where four of the eight were.
3. **Already below:** only with the bag empty and the bar under 18, the climb F-25c4ej has for its look, while there is day enough.
4. **While its errand for food is on, the cast has no turn** until it has eaten or the errand has ended.
5. **What it may cost:** the portal later. F-25c4ea's own cost line is the measure.
6. **What reaches it in the gate:** not counted yet.

## How far to trust it

- One cause a death, by my reading of its last minutes; several had two. The bag and the bar are the log's own lines, health the last one said.
- "At the cast's work" is the last goal that isn't a fight, a torch, a bed or the like.
- The page takes a bar's reading as it was last said; between two it may have fallen.

`FIRST=DIR python3 when.py`, `food.py` and `tl.py FROM TO` (DIR holds deaths.csv, con/A and con/B with SEED/console.txt); `python3 cast.py LAG RUN ...`; `python3 floor.py RUN ...`.
