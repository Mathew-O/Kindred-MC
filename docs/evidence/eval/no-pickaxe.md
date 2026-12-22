# The second stuck figure: below ground with no pickaxe

Set 2026-12-22 at the lead's word. It stands beside the official stuck figure on every probe card from e40c13 on. The official
figure and its 10% bar are unchanged.

**Why.** Every stay of 20 game minutes or more in one place was listed for e40c12's four container seeds and e40c12r's first
five runner seeds. About three quarters of that time was a player with no pickaxe. Digging up by hand counts as progress, so
the official figure gave the container's nine such stays (312 minutes) no stuck time at all.

**The figure:** the share of all player time spent below ground with no pickaxe, digging by hand or waiting to. Script:
`tools/eval/nopick.py`; its rule is in its head.

| Batch (main `6927f5d8`) | Seed | Official stuck | No pickaxe, below ground | Of it, digging by hand |
| --- | --- | --- | --- | --- |
| e40c12, container | 101 | 49.1% | 34.6% | 12.7% |
| | 202 | 15.0% | 29.2% | 8.4% |
| | 20261030 | 85.0% | 45.4% | 8.8% |
| | 303 | 79.4% | 47.4% | 5.4% |
| | **all four** | | **39.2%** | 8.8% |
| e40c12r, runner, ten | 101 | 140.1% | 64.7% | 14.7% |
| | 202 | 80.2% | 34.7% | 10.7% |
| | 20261030 | 15.6% | 29.7% | 14.7% |
| | 303 | 15.0% | 41.7% | 21.9% |
| | 31102026 | 25.9% | 57.0% | 21.0% |
| | 404 | 112.4% | 44.3% | 6.2% |
| | 505 | 182.0% | 65.9% | 4.4% |
| | 606 | 54.4% | 40.9% | 15.6% |
| | 707 | 3.8% | 24.8% | 10.9% |
| | 8675309 | 85.5% | 17.3% | 3.8% |
| | **all ten** | | **42.1%** | 12.4% |

- **The two figures are not on one scale.** The official one is the three players' stuck minutes added together, over the length
  of one game (240 minutes), so it can pass 100%; it is not a share of the players' time, which would be a third of it. Every
  card says so. This one is over all three players' time, 720 minutes a seed.
- **They overlap and are not added.** A player waiting at a lit portal it cannot dig down to counts in both.
- Container and runner batches are not compared or pooled.

**How it was checked,** on the same nine seeds:
- **No pickaxe:** against the inventory in 315 replays the rule was right 304 times. The other 11 all say "has one" of a player
  with none (the moment one breaks is not logged), so the figure is a little low. It never called a pickaxe missing that was there.
- **Below ground:** of 58 deaths it placed below ground, 57 were under cover by the death's own line.
- `test_nopick.py`: digging and the waits between, mining with a pickaxe, a cave high in a hill, a death, the Nether left out.

**What it is not:** time lost. Some of it is a player walking on below ground with none, or sealed in for the night.
