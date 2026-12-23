# e40c14-7e487ea: the read

Build `7e487ead` (main `2803b8ce`, train 62, and #882), ten seeds, 288,000 ticks each, `goal=dragon; ticks=288000; cap=24`, on GitHub's runners
(run 51222108962). Its [card](card.md) was pushed before it started. Read by Claude (RUNNER 2), 2026-12-23, all ten seeds in before any was
opened. All ten ran whole: exit 0, 0 item violations. Earned; no model key. Consoles and every table's source:
`claude/corpus-data-e40c14-consoles-1223` at `26dfe383`, `e40c14/`.

## The verdict: deaths did not fall, and are not shown to have risen

**77 deaths in e40c13, 86 here.** By the card's test the fall has p 0.60 and the rise p 0.41, where 0.05 was asked. Six seeds
rose and four fell. That is "not shown" either way, not "no change".

| | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 | All |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| e40c13 | 4 | 6 | 10 | 11 | 6 | 4 | 4 | 4 | 13 | 15 | 77 |
| e40c14 | 7 | 8 | 5 | 6 | 2 | 11 | 7 | 14 | 14 | 12 | 86 |

Overworld 52 to 53, Nether 25 to 33.

## Against the exit bars

| Bar | e40c12r | e40c13 | e40c14 | |
| --- | --- | --- | --- | --- |
| First iron pickaxe, median under 30 min | 24.6 | 21.9 | **23.9** | met |
| Portal lit, 7 of 10 | 9 | 10 | **10** | met |
| Stuck under 10%, 7 of 10 seeds, official plus missed | 1; 1,716 min | 0; 1,777 min | **0; 1,077 min** | not met |
| (the official figure alone) | 1; 1,716 | 0; 1,242 | 0; 1,011 | |
| Deaths a game hour, median 0.5 or less | 2.375 | 1.5 | **1.875** | not met |
| Rung c: fortress, rods, a safe return, 8 of 10 | no rods | 4 rods, none home | **no rods** | not met |

### By seed

| Seed | Iron pickaxe, min: e40c13, e40c14 | Portal lit, min: e40c13, e40c14 | Deaths a game hour: e40c13, e40c14 |
| --- | --- | --- | --- |
| 101 | 39.1, 31.6 | 63.5, 83.9 | 1.00, 1.75 |
| 202 | 16.9, 35.2 | 179.9, 65.7 | 1.50, 2.00 |
| 20261030 | 17.4, 26.3 | 38.1, 128.7 | 2.50, 1.25 |
| 303 | 24.8, 40.9 | 56.6, 55.1 | 2.75, 1.50 |
| 31102026 | 52.4, 18.1 | 61.5, 203.7 | 1.50, 0.50 |
| 404 | 20.9, 19.9 | 40.8, 39.5 | 1.00, 2.75 |
| 505 | 25.7, 16.4 | 45.9, 39.3 | 1.00, 1.75 |
| 606 | 18.2, 18.4 | 64.5, 36.4 | 1.00, 3.50 |
| 707 | 22.9, 30.3 | 28.9, 114.1 | 3.25, 3.50 |
| 8675309 | 18.1, 21.5 | 131.8, 65.6 | 3.75, 3.00 |

**Deaths an hour without the missed stay's time:** median 1.875, 2.17 over all (e40c13: 1.5 and 2.08).

**Stuck time is down by 700 minutes, 39%, and still over the bar on every seed. Deaths have not moved. The food change missed both its
marks.**

No rule was set for the fall in stuck time. By seed the same test gives p 0.053. 468 of the
700 are missed stays, which nothing in this build aims at. The figure can pass 100%, and is not a share of the players' time.

| Seed | e40c13, with missed | e40c14 official | with missed |
| --- | --- | --- | --- |
| 101 | 75.9% | 34.2% | 34.2% |
| 202 | 10.0% | 63.8% | 63.8% |
| 20261030 | 47.0% | 33.8% | 33.8% |
| 303 | 31.1% | 62.1% | 62.1% |
| 31102026 | 15.2% | 11.8% | 11.8% |
| 404 | 93.7% | 30.8% | 30.8% |
| 505 | 126.3% | 124.6% | 124.6% |
| 606 | 176.4% | 15.0% | **42.8%** |
| 707 | 55.9% | 20.4% | 20.4% |
| 8675309 | 109.2% | 24.6% | 24.6% |
| **All, minutes** | 1,777 | 1,011 | **1,077** |

By player, official minutes: Kindred 212, Sol 449, Echo 349. The one missed stay: 606 Kindred, 67 minutes, "Get out of the water: to dry ground".

**Below ground with no pickaxe:** 25.3% of all three players' time (e40c13: 33.2%).

## The card's marks: 2 met, 7 not

| Change | The count | e40c13 | Mark | e40c14 | |
| --- | --- | --- | --- | --- | --- |
| **F-25c4ej, food before the trip** | visits to the Nether with an empty bag | 16 of 27 | 29% | **21 of 40, 52.5%** | **not met** |
| the same | play with no food in the bag, "carried" | 52.0% | 26.0% | **54.6%** | **not met** |
| #830, F-25c6p1 | Nether deaths by a piglin, per visit | 7 in 27 | 13% | **3 in 40, 7.5%** | met |
| #834, F-25c6k10 | looks cut short whose next goes the same way | 10 of 14 | 36% | **12 of 26, 46%** | not met |
| #857, F-25c6k11 | `End: Prepare` deaths soon after another, an hour | 1.01 | 0.50 | **0.69** | not met |
| the same | without 20261030 | 1.12 | 0.56 | **0.75** | not met |
| #855, F-25c6k6 | no pickaxe, over its portal, "cannot break", minutes | 315 | 157 | **37** | met |
| #882, F-25c6k4b | over its portal in or by water, minutes | 209 | 105 | **291** | not met |
| #847, F-25c6k5 | has a pickaxe, no nearer a deep portal, minutes | 149 | 75 | **117** | not met |

Every marker came. **"Not met" is "has not worked yet", and "met" is not proof the change did it.**

- **#830's three are deaths *by* a piglin. Two more died in lava getting away from one** (303 Kindred, 202 Sol), where e40c13 had none. With them it is
  5 in 40, 12.5%, still inside the mark.
- **#834:** after a fight 11 of 18 (e40c13: 10 of 10), after a death 1 of 8 (0 of 4).
- **F-25c4ej's own cost line is crossed by a hair:** the median iron pickaxe is 23.90 minutes, against its 23.8. Portals are 10 of 10.

**Why the food change did not show is MODES's read.** What this read saw on the way: all 21 empty-bag crossings came after a rule let the player go without
(8 on a first trip, "stalled" or "nothing more to be had here"; 12 at the 36,000-tick limit after a death; 1 after its one look), and of F-25c4ej's 334
ends, 258 were "no game in sight" and 6 "full".

## Stuck, by what held them

Cut by REFACTOR's rules for [e40c13](../../E-40-e40c13-stuck.md), by its section 2. `cut14.py` on the data branch is that cut.

| What held it | e40c13 | e40c14 | Who |
| --- | --- | --- | --- |
| Over its portal in or by water: digs refused for liquid | 209 | **291** | 505 Echo 131, 505 Sol 121, 101 Echo 33 |
| Prepare: nothing to be had | 85 | 142 | 707 Sol 22, 101 Kindred 21, 404 Sol 18, others |
| No pickaxe, below ground, far from its portal (#841, not in) | 272 | 131 | 20261030 Echo 51, 404 Sol 20, 202 Sol 15, 202 Kindred 12 |
| Looking for the fortress or its blazes | 45 | 123 | 202 Sol 51, 202 Echo 36 |
| Has a pickaxe, no nearer a deep portal | 149 | 117 | 303 Sol 88 |
| The Iron stage | 54 | 60 | 202 Kindred 18, 505 Kindred 12 |
| No pickaxe, over its portal | 315 | 37 | 303 Kindred |
| Casting the frame | 27 | 30 | 20261030 Sol 12 |
| In deep water with no way out | | 26 | 8675309 Sol |
| Wood | 18 | 15 | 31102026 Echo 12 |
| "Back through the portal for food" refused | 18 | 9 | |
| At its portal's level, its ways in spent | 46 | 6 | |
| The rest | 3 | 24 | |

### The same minutes by cause: 1,077, the missed stay with them

`causes14.py` on the data branch splits the rows above further. "None" is a cause with no fix in hand on 2026-12-23.

| Cause | Minutes | Who | Row | Where the fix is |
| --- | --- | --- | --- | --- |
| A flooded cave between it and its portal, then a climb that refuses its own steps | 196 | 505 Echo 131, 101 Echo 33 (its world not looked at), 505 Sol 32 | F-25c6k24 **and** F-25c6k22/k23 | all being built; neither cures it alone |
| In deep water, no way to dry ground | 204 | **505 Sol 89, in the pool under its own shelter** (below), 606 Kindred 67, 8675309 Sol 29, 404 Sol 20 | F-25c4eo, F-25c4ep; for the pool, the water changes' build `f498a786` | built; classes and gate to come |
| No pickaxe, below ground, far from its portal | 96 | 20261030 Echo 51, 202 Sol 15, 202 Kindred 9, five others 3 each | F-25c6k16 | #841, train 64 |
| Gravel round its feet | 88 | 303 Sol | F-25c4ew | #898, waiting for a gate |
| Prepare: food wanted, no food step gives a task | 73 | 707 Sol 19, 101 Kindred 18, 707 Echo 9, five others | F-25c4do (a log only) | none |
| Prepare, one-offs | 57 | 19 spells | | none |
| Iron, one-offs | 42 | 505 Kindred 12, others | | none |
| No pickaxe, over its portal | 37 | 303 Kindred | F-25c6k19 | being built |
| Behind cover from a blaze, a hoglin after it | 36 | 202 Sol | | none |
| On a pillar or ledge, waiting a hoglin out | 33 | 202 Echo 21, 505 Echo 9, 404 Sol 3 | nearest: F-25c6i6 | none |
| Casting, or mining for lava | 30 | 20261030 Sol 12, others | | none |
| Has a pickaxe, no nearer a deep portal | 26 | 505 Kindred 8, 404 Sol 6, others | F-25c6k5 | in this build |
| Looking for a fortress, one-offs | 24 | 8675309 Kindred 9, others | | none |
| Iron stage, nothing to do, one spot | 18 | 202 Kindred | | none |
| Above ground with no pickaxe, far from its portal | 15 | 707 Kindred 9, others | | none |
| Above the lava sea, no way on | 15 | 202 Echo | | none |
| By the fortress, nothing to do | 15 | 202 Sol | F-25c6n10? not checked | #876, train 64 |
| Wood | 15 | 31102026 Echo 12, 31102026 Kindred 3 | | none |
| Sent for logs and for iron by turns | 12 | 404 Sol | | none |
| Walk home refused | 9 | 101 Kindred 6, 202 Sol 3 | F-25c6i7 | #895 |
| At the portal's level, its ways in spent | 6 | 101 Echo, 606 Kindred | F-25c6k18 | #897 |
| First dig refused for water | 6 | 404 Echo, 404 Kindred | F-25c6k21 | #896 |
| The rest | 24 | | | |

**Minutes left if a fix worked fully:** the most it could do, not a forecast. The bar is 24 minutes a seed.

| | All | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Now | 1,077 | 82 | 153 | 81 | 149 | 28 | 74 | 299 | 103 | 49 | 59 |
| #841 and F-25c4ew | 893 | 82 | 126 | 30 | 58 | 22 | 71 | 299 | 96 | 49 | 59 |
| #895 to #897 as well | 872 | 73 | 123 | 30 | 58 | 22 | 65 | 299 | 93 | 49 | 59 |
| F-25c6k24 with k22/k23, and the water changes, as well | 471 | 40 | 123 | 30 | 58 | 22 | 45 | 47 | 27 | 49 | 30 |

**Everything in hand, working fully, still leaves only one seed of ten under the bar.** Seven more would then be within 25 minutes of it: 606 (3 over), 20261030 and
8675309 (6), 101 (16), 404 (21), 505 (23) and 707 (25); 303 would be 34 over and 202 99.

- **303 Sol:** 26,346 walks refused, each with its feet in gravel at -87, 23, 67 (CI SPEED's finding, counted again here).
- **505 Echo, and 32 of Sol's 121 minutes: two causes.** The flooded cave under them put them there: every dig met water (REFACTOR's reading of the kept world; e40c13's 505 was turned
  back by the same water). The climb kept them there: it had marked its own steps on the last climb and refused them on the next, in 141 of Echo's 146 stays at that
  foot, 104 minutes (LOOPS's finding, not counted again here).
- **The other 89 of 505 Sol's are neither** (LOOPS's reading of the kept world; [the 33 held places](https://github.com/Mathew-O/Kindred-MC/blob/claude/f25c4es-no-effect-1223/docs/evidence/F-25c4es.md)).
  From tick 151,351 to 258,574 it stayed in a pool at -82, 62, 35 and beside it: its way out went level, one block under the water, beneath its own shelter's cobblestone, and it
  floated up against that. LOOPS staged it: main holds it 4 of 4, `f498a786` lets it out 4 of 4. **An earlier form of this page had these minutes under the flooded cave,** at 285
  and 115. The table of minutes left is the same, as its last row has both fixes; F-25c6k24 with k22/k23 would take 196 by itself, not 285.
- **202 Sol** stood behind cover for most of 45 minutes, at 3 health and food 5. Its wait there was cancelled 10,344 times: "A hoglin is after it; out of its reach first".

**F-25c6k4b's lines:** 2 starts chosen (404 Sol, 505 Sol), both back from the water, **no dig begun from either.** One was left for "stage Nether", and one ended
"no walkable route". By the card, starts chosen and still no dig begun is not working.

## The Nether

**CENSUS 2 reads the visits and what follows a death.** Here, only what the card's counts rest on: 40 visits (24 after an earlier death) against 27 (12).
**33 of 40 ended in death, 83%, against 25 of 27, 93%.** No blaze rods, against 4. `nether-visits.txt` on the data branch has each visit.

- **Five flagged hungry crossings ended in death at food 6 or less** ([F-25c4ea1](../../F-25c4ea1.md)): 20261030 Kindred (0 going in, 0 at death, fire), 404 Kindred (7, 0, a
  skeleton), 20261030 Echo (6, 6, lava), 606 Echo (10, 6, lava), 8675309 Sol (20, 4, a ghast). Hunger is not shown to be the cause of any.
- A fortress was seen on three seeds: 202, 303 and 404.

## The other counts

| | e40c13 | e40c14 |
| --- | --- | --- |
| #839: beside its own portal, the walk in refused, minutes | 0 | 3 (101 Echo, within the 6 above); 8 walks in by its new stand, on 5 seeds |
| #849: along the fortress | | 72 bricks reached and 30 given up, on 202, 303 and 404 |
| #856: still unarmed 24,000 ticks after Prepare's gate | not measured | 3 of 53, 6%: under the quarter that would move it to 36,000 |
| Digs that reached the portal's level, and got in | 4 of 5 | 11 of 14 |
| Lives that began below Y 50 after a death (#840, not in) | 36 of 77 | 48 of 86 |
| "too far for one route [Back through the portal for food]" (not in) | 24,802, on 303 | 7,189, on 202 Sol |
| The kit's errand: deaths, in player-hours | 6 in 6.2 | 3 in 9.4 |
| Looking for food, hurt: deaths, in player-hours | 15 in 6.1 | 21 in 7.7 |
| Deaths by falling (#824, #854) | 4 | 10; #854's rule struck from the ground 6 times, none just before a fall |
| Drowned (Water 2, not in) | 3 | 1 |
| Ticks over 50 ms | 6,812 | 9,484: 821, 1,358, 368, 1,855, 651, 123, 2,706, 181, 164, 1,257 |

Late ticks are in the seeds' order on the card. The runners' CPUs differ from seed to seed, so this is not a measure of the build by itself.

**`End: Prepare`, by whether the player had just died:** in the 20 minutes before, 19.0 player-hours and 13 deaths (0.69); had not, 17.0 and 10 (0.59). e40c13:
14.8 and 15 (1.01), 17.0 and 11 (0.65).

## The deaths, one by one

[deaths.md](deaths.md) has all 86, with which fix not in the build would have changed each: none 52, likely 5, can't say 29.

## Players' thinking time (CI SPEED's count)

| | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 | Median |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Refused for time, e40c14 | 2.3% | 4.3 | 2.7 | 4.5 | 0.9 | 2.7 | 4.6 | 1.2 | 0.6 | 2.6 | 2.6 |
| the same, e40c13 | 1.3% | 1.2 | 2.3 | 2.3 | 1.1 | 1.7 | 4.6 | 5.8 | 1.1 | 0.6 | 1.5 |
| Mean slice, microseconds, e40c14 | 575 | 835 | 693 | 1,024 | 296 | 546 | 747 | 368 | 226 | 436 | 561 |
| the same, e40c13 | 444 | 296 | 488 | 604 | 367 | 345 | 913 | 1,160 | 430 | 227 | 437 |

**CI SPEED does not read this as a slower build:** six seeds rose and four fell, and one player asking for the same long way moves a seed's figure two or three times
over. 26,071 long plans here against 19,008; 202 and 20261030 made over half. The runners' processors differ too.

## Not read here

COMMS's two lines (not in this build). F-25c6n8's own question, ticks from a fortress seen to a spawner, is the
fortress batch's.
