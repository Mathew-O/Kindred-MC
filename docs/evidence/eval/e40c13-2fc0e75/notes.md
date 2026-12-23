# e40c13-2fc0e75: the read

Main `2fc0e752` (train 59), ten seeds, 288,000 ticks each, `goal=dragon; ticks=288000; cap=24`, on GitHub's runners (run 51159588607).
Its [card](card.md) was committed before it started. Read by Claude (RUNNER 2), 2026-12-22, all ten seeds in before any was opened. All ten
ran whole: exit 0, 0 item violations, no time out of allowance. Earned; no model key. Consoles and every table's source:
`claude/corpus-data-e40c13-consoles-1222` at `74237c0f`, `e40c13/`.

## The verdict: deaths did not fall by the card's rule. "Not shown"

**98 deaths in e40c12r, 77 here.** By seed the median fall is 0.5, where at least 1 was asked, and p is 0.145, where 0.05 was asked. One
seed, 20261030, gives 12 of the 21 fewer; without it the median is 0. It is not a rise either (p 0.87).

**Lost time did not fall against e40c12r: 1,777 minutes against 1,716.** The official figure alone says 1,242, but it misses five long stays
in which a player repeated one step for hours. e40c12r had none.

| | 101 | 202 | 20261030 | 303 | 31102026 | 404 | 505 | 606 | 707 | 8675309 | All |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| e40c12r | 2 | 5 | 22 | 14 | 4 | 8 | 4 | 11 | 14 | 14 | 98 |
| e40c13 | 4 | 6 | 10 | 11 | 6 | 4 | 4 | 4 | 13 | 15 | 77 |

## Against the exit bars

| Bar | e40c11r | e40c12r | e40c13 | |
| --- | --- | --- | --- | --- |
| First iron pickaxe, median under 30 min | 20.5 | 24.6 | **21.9** | met |
| Portal lit, 7 of 10 | 10 | 9 | **10** | met |
| Stuck under 10%, 7 of 10 seeds (official) | 0 | 1 | **0** (202 is at 10.0%) | not met |
| Deaths a game hour, median 0.5 or less | 1.125 | 2.375 | **1.5** | not met |
| Rung c: fortress, rods, a safe return, 8 of 10 | no rods | no rods | **rods on one seed, none brought home** | not met |

**Deaths an hour without the missed stays' time,** since a player held like that rarely dies: median 1.26, 2.375 and 1.5; over all ten
seeds 1.24, 2.45 and 2.08 (1.13, 2.45 and 1.93 with it).

## Stuck, both ways

The official figure adds the three players' stuck minutes over the length of one game (240 minutes). **It can pass 100%, and is not a share of
the players' time.** The second adds the stays it missed, by `tools/eval/missed_stuck.py`: 20 game minutes or more in one place, one step at
least 90% of it, under a tenth of it counted. **That rule was made after this batch was seen, so it decides nothing here.**

| Seed | e40c11r official | with missed | e40c12r official | with missed | e40c13 official | with missed |
| --- | --- | --- | --- | --- | --- | --- |
| 101 | 86.0% | 86.0% | 140.1% | 140.1% | 75.9% | 75.9% |
| 202 | 82.7% | 82.7% | 80.2% | 80.2% | 10.0% | 10.0% |
| 20261030 | 46.4% | **110.8%** | 15.6% | 15.6% | 47.0% | 47.0% |
| 303 | 80.5% | **118.7%** | 15.0% | 15.0% | 31.1% | 31.1% |
| 31102026 | 62.7% | 62.7% | 25.9% | 25.9% | 15.2% | 15.2% |
| 404 | 101.3% | 101.3% | 112.4% | 112.4% | 93.7% | 93.7% |
| 505 | 108.2% | 108.2% | 182.0% | 182.0% | 126.3% | 126.3% |
| 606 | 119.7% | 119.7% | 54.4% | 54.4% | 82.8% | **176.4%** |
| 707 | 45.6% | **108.2%** | 3.8% | 3.8% | 18.0% | **55.9%** |
| 8675309 | 46.8% | **159.8%** | 85.5% | 85.5% | 17.7% | **109.2%** |
| **All, minutes** | 1,872 | **2,540** | 1,716 | 1,716 | 1,242 | **1,777** |
| Kindred, Sol, Echo, official minutes | 519, 805, 548 | | 602, 577, 536 | | 353, 548, 341 | |

The five missed here (538 minutes, 3 of them counted officially):
- **606 Sol, 228 minutes to the end of the run:** "Get out of the water: to dry ground", 1,173 walks refused, near 280, 12, -8.
- **8675309 Sol, 198 minutes to the end of the run:** "Fight creeper". The fight breaks off and starts again about every two seconds, an
  iron sword in hand, mostly at full health, by its lava cast at 69, -54, 88 (F-25c4er).
- 707 Kindred 53 and 38, 8675309 Kindred 22: out of the water again.

**Below ground with no pickaxe:** 33.2% of all three players' time (e40c12r 42.1%). By seed: 101 64.2, 202 31.1, 20261030 33.0, 303 29.1,
31102026 51.8, 404 33.6, 505 18.2, 606 33.0, 707 27.1, 8675309 10.8.

## By seed

| Seed | Deaths: Overworld / Nether | Iron pickaxe, min | Portal lit | Nether entered | Crossings | Saw a fortress |
| --- | --- | --- | --- | --- | --- | --- |
| 101 | 3 / 1 | 39.1 | 63.5 | 71.7 | 1 | no |
| 202 | 4 / 2 | 16.9 | 179.9 | 188.7 | 2 | no |
| 20261030 | 9 / 1 | 17.4 | 38.1 | 38.7 | 2 | yes |
| 303 | 2 / 9 | 24.8 | 56.6 | 59.6 | 9 | yes |
| 31102026 | 4 / 2 | 52.4 | 61.5 | 103.1 | 2 | yes |
| 404 | 3 / 1 | 20.9 | 40.8 | 62.1 | 1 | no |
| 505 | 3 / 1 | 25.7 | 45.9 | 52.1 | 1 | no |
| 606 | 2 / 2 | 18.2 | 64.5 | 65.2 | 2 | no |
| 707 | 8 / 5 | 22.9 | 28.9 | 40.8 | 6 | no |
| 8675309 | 14 / 1 | 18.1 | 131.8 | 163.7 | 1 | no |

## The Nether

| | e40c11r | e40c12r | e40c13 |
| --- | --- | --- | --- |
| Visits (after an earlier death) | 15 (2) | 41 (25) | 27 (12) |
| Ended in death | 11 | 33 | **25** |
| Came home by a logged crossing | 2 | 6 | 2 |
| Went in with nothing to eat | 5 | 20 | **16** |
| The player knew a fortress | 3 | 19 | 11 |
| Visits that fought a blaze (fights) | 2 (3) | 6 (9) | 5 (**21**) |
| Blaze rods picked up | 0 | 0 | **4, by two players** |
| First armour logged inside: 6 or more, 1 to 5, none, not logged | 14, 0, 0, 1 | 19, 0, 19, 3 | 17, 1, 9, 0 |
| A shield in hand at death there | 10 of 11 | 17 of 33 | 19 of 25 |

- **Fewer deaths there is only fewer visits:** 25 of 27 ended in death, against 33 of 41.
- **The rods, both on 303:** Echo picked up 1 and Sol 3, and both died to blazes soon after.
- **Three flagged hungry crossings ended in death at food 6 or less** ([F-25c4ea1](../../F-25c4ea1.md)): 303 Kindred (15 going in, 6 at death,
  lava), 505 Sol (11, 5, a hoglin), 707 Echo (3, 3, a piglin). Hunger is not shown to be the cause.

## The card's counts

| Change | e40c12r | e40c13 | Did it act? |
| --- | --- | --- | --- |
| #814, F-25c4ee: fights begun at 6 health or less with no sword or axe | 27 of 52 | 16 of 42 | yes, on 4 seeds; "every way spent, it fights" 7 times |
| #819, F-25c6k7: later Nether deaths with no shield | 15 of 19 | 6 of 11 | yes; it gave up a part of the kit on all ten seeds, 25 lines of them the shield. **Six died on its errand,** all with no armour |
| #824, F-25c6n5c: deaths by falling | 9 | 4, all in the Overworld | 4 lines, on 2 seeds |
| #825, F-25c6n6: goal lines back to the fortress; rods | 38; 0 | 4; 4 | yes, on 303 and 31102026. Not shown to have brought the rods |
| #829, F-25c6k4: digs refused for liquid | 22, all on 8675309 | 14, on six seeds | it chose a dry start 13 times (606 twelve, 505 one), and **no dig got down from one**. On 8675309 its case did not come up |
| #800, F-22c135k1 | none | none | not tried live |

**The better shield count is mostly not #819's doing.** Of the five shields, one was crafted on the Nether trip's errand (303 Sol 218692), two
in the Iron stage, one picked up again after its death, and one picked up in the Nether after it crossed with none.

On 606 Kindred came back to its dry start and left at once for "another step, FOLLOW_UP" three times, was turned away on the way there four more,
and at last was refused the first step.

**Digs that reached the portal's level: 5, of which 4 got in,** within 54 to 341 ticks. 404 Kindred never did: about 57,000 ticks to the end of the
run, its ways in spent (F-25c6k18).

## End: Prepare, by whether the player had just died

| | e40c12r: hours, deaths, an hour | e40c13: hours, deaths, an hour |
| --- | --- | --- |
| Had died in the 20 minutes before | 11.4, 16, 1.41 | 14.8, 15, 1.01 |
| Had not | 10.9, 4, 0.37 | 17.0, 11, 0.65 |
| The first row without 20261030 | 9.1, 4, 0.44 | 13.4, 15, **1.12** |

e40c12r's first row was one seed's. Here it is spread over the others.

## The deaths, one by one

[deaths.md](deaths.md) has all 77, with which fix in flight would have changed each: none 50, likely 7, can't say 20.

## The Nether kit's clock, and the lives that never crossed again (CENSUS 2's read)

Added 2026-12-23, at the lead's word. **Reported only: no mark on e40c14's card rests on it.** CENSUS 2's scripts and full read are in #876 (`armour-after-a-death.md`).

> 36 lives after a death went on at the 36,000 limit without part of their kit. 12 crossed again, 7 died first, and 17 were still in the Overworld when the run ended.
> Eleven of those 24 had more than 100,000 ticks left. Seven of the 24 had lost their last pickaxe and could not dig down to a portal built at the lava; F-25c6k6 (#855)
> answers that and was not in this build.

The 36 and the 12 are also this page's own counts: 36 "goes on without" lines at that limit, and 12 crossings after a death.

What held some of them, by [REFACTOR's stuck table](../../E-40-e40c13-stuck.md):

| Life | What held it | Row |
| --- | --- | --- |
| 404 Sol, 20261030 Sol | over the portal with no pickaxe, every dig refused | F-25c6k6 (#855) |
| 505 Sol | has a pickaxe, the walk to a deep portal gets no nearer | F-25c6k5 (#847) |
| 101 Sol, 606 Echo | no pickaxe, below ground, far from the portal | F-25c6k16 (#841) |
| 505 Kindred, 606 Kindred | over the portal in or by water, digs refused for liquid | F-25c6k4b, then F-25c6k21 |
| 404 Kindred | at the portal's level, its ways in spent | F-25c6k18 |

## Players' thinking time (CI SPEED's count)

Refused for time by seed: 101 1.3%, 202 1.2, 20261030 2.3, 303 2.3, 31102026 1.1, 404 1.7, 505 4.6, 606 5.8, 707 1.1, 8675309 0.6. The median of
the ten seeds' mean slices is 437 microseconds; for the runners' batches before, 289 (e40c11r) and 492 (e40c12r). **The last two are not an
improvement:** seeds and the runners' CPUs move the number too much. Apart from this batch, on one kept world and one machine, e40c12r's
build took 3.8 times as long a slice as e40c11r's, slower in all three pairs. This build has not been tried that way.

## Not read here

The causes of the other long stays: REFACTOR's stuck table is on the same data.
