"""How often the first mark is reached (exact, one-sided, the sides shuffled within worlds, p 0.05), worked out before any run.
power.py STAGE RUNS [RUNS ...]: runs are drawn, with their world, from those of s1-fortress-4 (both its sides); the change is laid on them. 2,000 draws a cell, seed 1.
Two ways to count: `seer`, the player who saw the fortress (0 or 1 a run), and `all`, every player's first life (0 to 3 a run)."""
import random
import sys
from pathlib import Path

import blazes


def p(a, b):
    """The chance of the change's side having as few deaths as it had, or fewer. a, b: per world, a list of deaths a run."""
    dist = {0: 1.0}
    for x, y in zip(a, b):
        ways = {(0, 0): 1}
        for v in x + y:
            for (k, s), w in list(ways.items()):
                ways[k + 1, s + v] = ways.get((k + 1, s + v), 0) + w
        here = {s: w for (k, s), w in ways.items() if k == len(x)}
        whole, new = sum(here.values()), {}
        for s, q in dist.items():
            for t, w in here.items():
                new[s + t] = new.get(s + t, 0) + q * w / whole
        dist = new
    return sum(q for s, q in dist.items() if s <= sum(map(sum, a)))


def main():
    seer, pool = blazes.saw(sys.argv[1]), {w: [] for w in blazes.WORLDS}
    for folder in sys.argv[2:]:
        for f in sorted(Path(folder).glob('**/*-r[0-9]*/console.txt')):
            w = f.parent.name.rsplit('-r', 1)[0]
            pool[w].append([(who == seer[w], v[4]) for who, v in blazes.lives(f).items() if v[0]])
    random.seed(1)
    for way in ('seer', 'all'):
        every = [d for w in pool for r in pool[w] for d in r if way == 'all' or d[0]]
        print('%s: %d blaze deaths in %d runs, %d of them thrown into lava (%.0f%%)' % (way, len(every), sum(map(len, pool.values())), sum(d[1] for d in every), 100 * sum(d[1] for d in every) / len(every)))
        for name, keep in (('no change', lambda d: True), ('no player is thrown into lava any more', lambda d: not d[1]), ('a third fewer', lambda d: random.random() < 2 / 3), ('half', lambda d: random.random() < .5)):
            cells = []
            for n in (9, 18, 27):
                hit = 0
                for _ in range(2000):
                    draw = lambda: [[random.choice(pool[w]) for _ in range(n)] for w in pool]
                    count = lambda side, held: [[sum(held(d) for d in r if way == 'all' or d[0]) for r in w] for w in side]
                    hit += p(count(draw(), keep), count(draw(), lambda d: True)) <= .05
                cells.append('%d a side %.0f%%' % (4 * n, hit / 20))
            print('   %-40s %s' % (name, ', '.join(cells)))


if __name__ == '__main__':
    main()
