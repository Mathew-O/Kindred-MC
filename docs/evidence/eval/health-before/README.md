# Where the health goes before the last trouble (main-t72c, t73, t74)

Claude (FACTIONS A), 2026-12-26, at the lead's word. A read, no code. This is for the dragon run's largest gap: 2.25 deaths an hour against a bar of 0.5.

**What it found:** in the lives that ended badly hurt, 78 of 81 Overworld lives had nothing to eat as their last trouble began. They lived a median 6.5 minutes under 6 health before the end. No single cause takes a quarter of all the health they lost: the zombie, with 17.5%, is only what arrives last. So **the lever is healing, and food,** which became F-25c4gl.

## How

- **The parser is CI SPEED's** (`food.py`'s lives, `away.py`'s `hp`, `tl.py`'s `THREAT`), on claude/deaths-left-t74-1226. The scripts here are [lows.py](lows.py), [lows2.py](lows2.py) and [wakes.py](wakes.py), run with its paths.
- **The batches:** main-t72c (run 51928218500), main-t73 (51958795321) and main-t74 (51981105459), every life of the three, 391 in all.
- **"The last trouble"** begins at the last run of `THREAT` lines with gaps of 300 ticks or less, as in its `all.py`. A life counts if the health last told before that was under 6. That's **104 lives: 81 Overworld, 19 Nether, and 4 with no replay to tell the world.** The world is the death's replay's `dimension`, not the portal lines.
- **Health lost** is taken from the last tick it was told at 14 or more to the trouble's start. It's split by cause from the "hurt fast" lines, which name a cause and an amount. Those tell 79% of the Overworld drop; the rest is slow loss with no line.

## Overworld: 81 lives (from 14 or more in 68); 760 health lost before the trouble

| Cause | Share of all the drop | Lives | Lives where it was a quarter or more of that life's drop |
| --- | --- | --- | --- |
| zombie | 17.5% | 18 | 16 |
| creeper | 13.7% | 10 | 7 |
| skeleton's arrow | 11.4% | 18 | 12 |
| fall | 11.2% | 12 | 4 |
| fire or lava | 6.5% | 4 | 3 |
| spider | 5.1% | 6 | 5 |
| in a wall | 3.2% | 4 | 4 |
| magma cube | 3.1% | 3 | 3 |
| enderman | 3.0% | 2 | 2 |

- **Food in the bag as the trouble began: none in 78 of 81.**
- **Ticks under 6 before death:** median 7,778 (about 6.5 minutes), quartiles 2,700 and 22,800.
- **The zombie losses:** 9 of their 133 points came below Y 50, and 41 with two or more mobs within 8. The steps were mostly "Fight zombie". The stage at the trouble was "End: Prepare" in 7 lives and "End: Nether" in 5.

## Nether: 19 lives (all from 14 or more); 202 health lost before the trouble

- **Fire is 70% of the drop, a quarter or more in 12 lives:** burning in 6 and a blaze's fireball in 5. It came in "Fight blaze", "Withdraw out of the blaze's sight" and "Rest behind cover", the ground of MODES' F-25c6i18.
- **No food in 18 of 19.** Median 1,877 ticks under 6.

## The mark, read two ways

The mark: a cause with a quarter or more of the health lost in those lives, in at least 10 of them, that no open row reaches.

| Reading | Overworld zombies | Overworld arrows | Nether fire |
| --- | --- | --- | --- |
| A quarter of **each life's** drop, in 10 or more lives | 16 lives: met | 12 lives: met (F-25c6p11 partly) | 12 lives: met (F-25c6i18) |
| A quarter of **all** the drop in those lives (the lead's meaning) | 17.5%: not met | 11.4%: not met | 70%: met (F-25c6i18) |

**By the lead's reading, no cause beyond what open rows reach.** Avoiding zombies would leave the player where it was: hurt, and unable to heal.

## What the lead counted beside it

23 of the thirty consoles, Overworld, later lives, by what the bag held five minutes before the death. A hurt player eats up what it has, so the bag at the death misleads.

| | Hours | Deaths | An hour |
| --- | --- | --- | --- |
| Nothing in the bag | 122.2 | 94 | 0.77 |
| Food in the bag | 30.5 | 15 | 0.49 |

Not proof, and by itself worth 0.4 deaths an hour at most. But looking for food takes 48 of the 360 player hours. This is the ground of F-25c4gl.
