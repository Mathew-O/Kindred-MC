"""Exact paired tests for two eval batches on the same seeds. pairtest.py 'old,...' 'new,...' ; or 'sim'.
Signed-rank, one-sided (new > old), zeros dropped, ties given their mean rank, every sign pattern counted."""
import sys, itertools, random, functools
def ranks(a):
    o = sorted(a); return [2 * o.index(x) + o.count(x) + 1 for x in a]          # twice the mean rank: whole numbers
def p_one_sided(d):
    d = [x for x in d if x]
    if not d: return 1.0
    r = ranks([abs(x) for x in d]); return tail(tuple(sorted(r)), sum(k for k, x in zip(r, d) if x > 0))
@functools.lru_cache(None)
def dist(r):
    c = {0: 1}
    for k in r:
        n = dict(c)
        for s, v in c.items(): n[s + k] = n.get(s + k, 0) + v
        c = n
    return c
def tail(r, w): c = dist(r); return sum(v for s, v in c.items() if s >= w) / 2 ** len(r)
def median(v): v = sorted(v); n = len(v); return (v[n // 2] + v[(n - 1) // 2]) / 2
def nb(m, k, g):
    lam = g.gammavariate(k, m / k); n, t = 0, g.expovariate(1)
    while t < lam: n += 1; t += g.expovariate(1)
    return n
if __name__ == '__main__':
    if sys.argv[1] == 'sim':
        g = random.Random(1)
        for k in (1.5, 3, 6):
            for old, new in ((2.25, 2.25), (6, 6), (2.25, 4), (2.25, 6), (4, 6)):
                hit = 0
                for _ in range(20000):
                    d = [nb(new, k, g) - nb(old, k, g) for _ in range(10)]
                    hit += p_one_sided(d) <= .05 and median(d) >= 1
                print(f'dispersion {k}: {old} -> {new} deaths a seed: called real {hit / 200:.1f}%')
    else:
        a, b = ([float(x) for x in s.split(',')] for s in sys.argv[1:3]); d = [y - x for x, y in zip(a, b)]
        print('differences', d, 'median', median(d), 'one-sided p', round(p_one_sided(d), 4))
