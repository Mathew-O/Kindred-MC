# F-26f — One build played twice: how far the score moves by itself

**Status:** plan, 2027-01-02, written before any run. Engineering runs it. No result yet.

**Why.** e40c22's median is 6.5 deaths a game, interval 5 to 9. A target inside that can be met by luck, and a real gain of that size can be missed.

## What earlier pairs already say

Twelve times, two batches of one build were played on the same ten worlds (two game hours, goal Nether). `python3 docs/evidence/eval/same-build/pairs.py` reads them from the kept summaries.

| Measure, the team a game | Mean | One world, build unchanged: typical (sd) difference | A ten-world mean moved by |
| --- | --- | --- | --- |
| Deaths | 1.7 | 2.2 | up to 1.5; typically (rms) 0.6 |
| Minutes stuck | 16 | 18 | up to 14.7; typically (rms) 5.8 |

The four-hour dragon games have four times the deaths, so their spread is wider. It has not been measured; the run below does.

## The run

| Setting | Value |
| --- | --- |
| Build | One commit holding #1314 and the respawn repair; one jar for both batches. Its SHA is written here before the first starts |
| Worlds | The board's ten: 101, 202, 303, 404, 505, 606, 707, 8675309, 20261030, 31102026. None is an E-40 reserved or an E-73 held-out seed |
| Scenario | e40c22's to the letter: three players, `goal=dragon`, 288,000 ticks, no model |
| Batches | Two, the same settings, neither read before both are complete. 20 games, each 34 to 64 minutes of a runner |
| Left out | Nothing. A world that does not finish in either batch is run again under its own name and reported; if it fails again it is listed as missing in both |

**First measure:** the team's deaths a game. **Second:** the team's minutes stuck. The others on the board are shown, with no claim.

## How the spread is stated, fixed now

For each measure, over the ten worlds' differences (second batch minus first):

1. The mean difference between the batches. No cause is ever given for it: nothing changed.
2. The typical difference of one world: the root mean square, with its 95% interval by chi-square. Ten worlds fix it only to within about 0.7 to 1.8 times itself, so it is read beside the twelve pairs above.
3. **The smallest change a batch can show:** 2.8 × that difference ÷ √(worlds), for 80% power at 5%, two-sided. It is given for 10, 20 and 30 worlds.

The two batches' 20 games together become the new reference.

## How many games show one death a game

Estimated from the variance of one play over its mean: 1.4 in the twelve pairs, 0.8 between e40c22's own worlds, both applied to 6.8 deaths.

| Games with each build | Smallest drop in deaths a game it can show |
| --- | --- |
| 10 | 2.9 to 3.9 |
| 20 | 2.0 to 2.8 |
| 30 | 1.7 to 2.3 |
| **84 to 154** | **1** |

So one daily batch cannot show one death fewer. It can show a fall from 6.8 to about 3. Smaller repairs have to be proved on the case they repair, counted many times, and the board then shows whether several of them add up.

## What follows for targets

- A target is set only if it lies further from the reference than the smallest change its number of games can show.
- A gain on these ten worlds is a gain on worlds that have been worked on. Before it is called general, it is repeated on worlds nobody has tuned on.
- If the two batches come out much closer than estimated, the table above is too strict and is replaced by the measured one.
