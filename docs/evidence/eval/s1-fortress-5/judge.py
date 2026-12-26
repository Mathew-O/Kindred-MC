"""Marks 1 and 2 for one side against the base: judge.py BASE SIDE. Every player's first life counts; the run is the unit (deaths summed by run, whole runs shuffled within a world, exact, one-sided)."""
import sys
from pathlib import Path

import blazes
from power import p


def runs(folder):
    out = {w: [] for w in blazes.WORLDS}
    for f in sorted(Path(folder).glob('**/*-r[0-9]*/console.txt')):
        out[f.parent.name.rsplit('-r', 1)[0]].append(sum(bool(v[0]) for v in blazes.lives(f).values()))
    return out


base, side = runs(sys.argv[1]), runs(sys.argv[2])
print('world: base, side (runs)', '; '.join('%s: %d, %d (%d, %d)' % (w, sum(base[w]), sum(side[w]), len(base[w]), len(side[w])) for w in base))
print('1. p %.4f over all worlds; %s' % (p(list(side.values()), list(base.values())), ', '.join('without %s %.2f' % (o, p([side[w] for w in side if w != o], [base[w] for w in base if w != o])) for o in base)))
print('2. no more than the base in %d of 4 worlds' % sum(sum(side[w]) <= sum(base[w]) for w in base))
