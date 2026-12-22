# Probe card: e40c13

Written 2026-12-22 by Claude (RUNNER 2) from train 59's list, before the train merged and before the batch was started. Run by CI SPEED on
GitHub's runners; read and filed by RUNNER 2. **Changed twice, the same day and still
before both,** for two changes taken out of the train; neither is in this build, and their lines were taken out here:
- #812 (F-25c6w1, magma cubes): two of its own cases failed in the train's CI.
- #830 (F-25c6p1, piglins seen and no gold worn): its tests were missing reach entries. It rides in train 60, so **e40c14 is its first live
  batch.** For that: in e40c12r 8 of 33 Nether deaths were by a piglin, and 1 more was in lava while fleeing one.

| | |
| --- | --- |
| Build | main `2fc0e7527230b44bd30b1bcd34e0aea9b7c8052c`, train 59's merge commit (#845, 17 members). The batch is `e40c13-2fc0e75` |
| Compared with | `e40c12r-6927f5d` (main `6927f5d8`, train 53), the same ten seeds, scenario and runners |
| Seeds | 101, 202, 20261030, 303, 31102026, 404, 505, 606, 707, 8675309 |
| Length | 288,000 ticks each (four game hours; 40 seed-hours in all) |
| Scenario | `goal=dragon; ticks=288000; cap=24` (earned; strategist off, no key) |
| **The number it should move** | **deaths a game hour, by seed:** down. e40c12r's median is 2.375 |
| Stop rule | none on results: all ten seeds run. A seed cut by its runner is not counted and is re-run whole on the same build |

It is the last picture before train 60's fixes for what the players do. **e40c14 will be compared with this batch, not with e40c12r.**

## The rule, set now

Each seed gives one difference: e40c12r's deaths less e40c13's.

- **Deaths fell** if the exact one-sided signed-rank test on the ten differences gives p of 0.05 or less, and the median difference is at
  least 1 death a seed (0.25 a game hour). It is e40c11r's test and script
  ([pairtest.py](../e40c11r-97a9e8f/pairtest.py)), turned round.
- **No-change band:** anything short of that. It is reported as "not shown", not as "no change". e40c12r
  averages 9.8 deaths a seed. By simulation (dispersion 1.5 to 6) the rule sees a fall by half, to 4.9, 42 to 79 times in 100, and a
  fall to 6 only 25 to 55 times. A modest real gain can well be missed.
- **A rise** by the same test the other way is told to the lead at once.
- The four exit bars are read as on any ten-seed batch. They do not decide this comparison.

## Both stuck figures

- **Official:** the three players' stuck minutes added together over the length of one game (240 minutes). **It can pass 100%, and it is
  not a share of the players' time.** The bar is under 10% on 7 of 10 seeds. e40c12r: 1 of 10.
- **Below ground with no pickaxe:** the share of all three players' time (`tools/eval/nopick.py`). It has no bar. e40c12r: 42.1%.

**Neither is expected to move much.** The largest cause, a pickaxe worn out at the dig down (F-25c6k6; 47% of the official stuck time), is
not fixed in this build. The one exception is 8675309, below.

## What train 59 changes for the players, and what each should move

Each has its own count. None decides the verdict; each says whether its change acted at all. A marker that never appears is reported
as "not tried live", not as a pass.

| Change | What it does | Should move | In e40c12r | Its marker |
| --- | --- | --- | --- | --- |
| #814, F-25c4ee (a) | unarmed and held to fight, it keeps away first | fights begun at 6 health or less with no sword or axe | 27, of 52 begun at 6 or less | `F-25c4ee:` |
| #819, F-25c6k7 | after a death, no going back to the Nether without a shield, and an iron chestplate where it can | deaths in the Nether after an earlier death with no shield | 15 of 19; 25 crossings came after a death | `(F-25c6k7)`, only when it gives one up |
| #824, F-25c6n5c | keeps its crouch at the open edge of a stopped bridge | falls from a bridge | 9 deaths by falling, of every kind | `F-25c6n5c:` |
| #825, F-25c6n6 | searches on along a fortress, not back to its first brick | walks back to the fortress; blaze rods | 38 goal lines; no rods; a fortress seen on 4 seeds | `(F-25c6n6)` |
| #829, F-25c6k4 | digs down to a portal under a sea from the shore | time by a portal it cannot reach, on **8675309** | 22 digs refused for liquid, all there; 7 long stays, 324 minutes, 87 official | `(F-25c6k4)` |
| #800, F-22c135k1 | aims only at End crystals it has seen | **nothing here:** no seed has reached the End | none | `F-22c135k1` |

**On the watch list:**
- **#819's own weak case.** In 3 of its 20 fixture runs the player picked up its crafting table, made another, ran short of planks and
  crossed on the 36,000-tick deadline with no shield. Every such give-up is listed.
- **#819 may cost time.** The kit takes work before each return, so fewer crossings and more time in Prepare are expected. Both are
  reported, with crossings that came after a death: a fall in Nether deaths that is only fewer visits is said to be that.
- **#829's early ends:** each dig from a dry start, and how it ended.
- **#814 when every way is spent:** each "it fights" line and what became of the player.

## What else lies between the two builds

e40c12r's build is six trains back, so **a difference between the batches is not train 59's alone.** Trains 54 to 58 also changed play:

| Change | Could move |
| --- | --- |
| #750, F-25c4di1h: at night in the open with nothing, it holes up where it stands | night deaths with no armour |
| #784, F-25c6j5b: the climb to a portal hands over only where the walk finds a route | time beside a portal |
| #786, E-07e2: no jump for a critical near lava or a drop | deaths by lava or falling |
| #790, F-25c4eg: a placement or bed refused with nothing placed is tried again | covers and seals that failed |
| #793, F-25c6y: no pickup or drop beside a hostile; a true weapon held again | deaths in a fight |
| #773 (a walk from water) and #799 (a loose librarian) | faction play and bases: nothing expected here |
| #798, F-22c135k: the dragon known from sight | the End: nothing expected here |

A change is credited only through its own count and marker. The verdict on deaths belongs to all of trains 54 to 59 together.

Train 59's others change nothing the players do: #796 (replay scenes), #822 (a log line), #831 (a server's stop; fewer hung stops), #832
(the no-pickaxe figure), #833 (test bounds), and the docs.

## Also read, deciding nothing

As for e40c12r: long stays by cause; deaths by dimension, armour, first or repeat; every crossing, with F-25c4ea1's flag; Overworld deaths
by stage, armed or not; players' thinking time refused (CI SPEED's count). Every Nether death becomes a corpus scene.

### Prepare's deaths, by whether the player had just died

Added 2026-12-22 20:43 UTC at the lead's word. The batch had started, two seeds were playing and none had finished, and nothing of it had been
read. **Descriptive only.** It decides nothing here.

Overworld deaths and player-hours in `End: Prepare`, split by whether the player had died in the 24,000 ticks (20 game minutes) before
([prepare_recent.py](prepare_recent.py)):

| | e40c11r: hours, deaths, an hour | e40c12r: hours, deaths, an hour |
| --- | --- | --- |
| Had died in the 20 minutes before | 7.6, 6, 0.79 | 11.4, **16**, **1.41** |
| Had not | 56.7, 9, 0.16 | 10.9, 4, 0.37 |
| **All of Prepare** | 64.3, 15, 0.23 | 22.2, 20, 0.90 |

All 22 of the deaths soon after another were with no armour and no sword. Most of e40c12r's are one seed's, 20261030.

**What it is for.** F-25c6k11 (the order of errands after a death) is aimed at the first row. It is not in this build, so e40c13 is its
"before", and **e40c14 should show the first row fall.** e40c14's card carries the same table.
