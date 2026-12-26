"""How often s1-fortress-4's `strat.py`'s first mark (exact, one-sided, within worlds, p 0.05) is reached, if blaze deaths truly fall by a given share. Drawn 4,000 times a cell, from seed 1."""
import random, sys
from functools import lru_cache
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 's1-fortress-4'))
from strat import p
P = lru_cache(None)(p)
RATES = {'as in the 72 runs': (8/18, 5/18, 14/18, 1/18), '31102026 no longer lost, 3 in 4 there': (8/18, 5/18, 14/18, 3/4), 'no fewer than half anywhere': (.5, .5, 14/18, 3/4)}
random.seed(1)
draw = lambda q, n: sum(random.random() < q for _ in range(n))
for name, q in RATES.items():
    for fall in (0, 1/3, 1/2):
        row = []
        for n in (9, 18, 27):
            hit = 0
            for _ in range(4000):
                b = tuple(draw(x, n) for x in q); a = tuple(draw(x * (1 - fall), n) for x in q)
                hit += sum(a) < sum(b) and P(a, b, n) <= .05
            row.append('%d a side %.0f%%' % (4 * n, hit / 40))
        print('%s (%.0f of 36) | a fall of %.0f%% | %s' % (name, 9 * sum(q), 100 * fall, ', '.join(row)))
