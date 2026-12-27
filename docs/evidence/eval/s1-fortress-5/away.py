"""Told, not judged (MODES, 2026-12-27, before any run of step 2's sides was read): from the first blaze seen, each player's first life,
  away   ticks until it is 16 or more blocks, level, from where it stood then. That it got away from the spot, not which way.
  rod    ticks until the first blaze rod it picks up.
away.py RUNS [RUNS ...]      RUNS: folders <world>-r<n> with a console.txt.
Seen: the first line that names a blaze in its sight, in a fight with it, braced or covered against it, or hurt by its fireball. A plan to look for blazes is not one.
Where it stands is its goal lines' and its death's. Ticks are the console's own, right to about 20."""
import re
import statistics
import sys
from pathlib import Path

WORLDS = '848677377', '101', '1530142077', '31102026'
SEEN = re.compile(r'A blaze in sight|fight starts with blaze|sees a blaze|Brace against blaze|Take cover from blaze|Withdraw out of the blaze|small_fireball|blaze=\d')


def lives(console):
    tick, out = 0, {}
    for line in open(console, errors='replace'):
        m = re.search(r'asked again at tick (\d+)', line)
        if m:
            tick = int(m[1])
            continue
        m = re.search(r'\]: (?:F-[\w-]+: )?(Kindred|Sol|Echo) (.*)', line)
        if not m:
            continue
        r, said = out.setdefault(m[1], dict(at=None, seen=None, spot=None, away=None, rod=None, dead=False)), m[2]
        if r['dead']:
            continue
        g = re.match(r'goal at (-?\d+) (-?\d+) (-?\d+)', said) or re.match(r'died at (-?\d+), (-?\d+), (-?\d+)', said)
        if g:
            r['at'] = int(g[1]), int(g[3])
        if r['seen'] is None and not said.startswith('died') and SEEN.search(said):
            r['seen'], r['spot'] = tick, r['at']
        if r['seen'] is not None:
            r['spot'] = r['spot'] or r['at']
            if g and r['away'] is None and r['spot'] and ((r['at'][0] - r['spot'][0]) ** 2 + (r['at'][1] - r['spot'][1]) ** 2) ** .5 >= 16:
                r['away'] = tick - r['seen']
            if r['rod'] is None and re.match(r'picked up \d+ minecraft:blaze_rod', said):
                r['rod'] = tick - r['seen']
        r['dead'] = said.startswith('died at')
    return out


def main():
    print('| Runs | World | Players that saw a blaze | What | did | middle ticks | half between | died first | never, alive at the end |\n' + '| --- ' * 9 + '|')
    for folder in sys.argv[1:]:
        rows = [(f.parent.name.rsplit('-r', 1)[0], r) for f in sorted(Path(folder).glob('**/*-r[0-9]*/console.txt')) for r in lives(f).values() if r['seen'] is not None]
        for w in WORLDS + ('all',):
            some = [r for k, r in rows if w in (k, 'all') or w == 'all']
            for what, name in (('away', '16 blocks away'), ('rod', 'first rod')):
                t = sorted(r[what] for r in some if r[what] is not None)
                q = [round(x) for x in statistics.quantiles(t, n=4)] if len(t) > 1 else t * 3 or ['-'] * 3
                print('| %s | %s | %d | %s | %d | %s | %s to %s | %d | %d |' % (Path(folder).name, w, len(some), name, len(t), q[1], q[0], q[2],
                      sum(r[what] is None and r['dead'] for r in some), sum(r[what] is None and not r['dead'] for r in some)))


if __name__ == '__main__':
    main()
