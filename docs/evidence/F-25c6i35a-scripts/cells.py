"""F-25c6i35a, a read: the drops' cells set aside after three walks, one or more of them ended in the cell. cells.py RUN_FOLDER... [-v]
For each: the thing asked for ("Pick up X"), whether the player had it after all, the ticks from its first of the three walks to its next step for something
else, and a death or a stuck piece within 1,200 ticks. Had: "picked up N X" by that player from 40 ticks before the first walk to 200 after the cell was set aside."""
import json, re, sys
from collections import Counter, defaultdict
from pathlib import Path
sys.dont_write_bytecode = True
sys.path[:0] = [str(Path(__file__).resolve().parent.parent/'F-25c4ea4-scripts')]
from ea4 import C, SEEDS
ASIDE = re.compile(r"(Kindred|Sol|Echo) sets aside the drop's cell at (-?\d+), (-?\d+), (-?\d+) after (\d+) pick-up walks")
GOT = re.compile(r'(Kindred|Sol|Echo) picked up (\d+) minecraft:(\w+)')


def cells(f):
    total = json.loads((f/'eval-result.json').read_text())['ticksRun']; raw = list(C.M.lines(f)); tick = C.M.clock(raw, total); L = [(tick(t), x) for t, x in raw]; P = C.read(f); out = []
    for i, (t, x) in enumerate(L):
        m = ASIDE.match(x)
        if not m or not re.search(r'pick-up walk ended, feet [^;]*? in its cell', x): continue
        p, own = m[1], [int(k) for k in re.findall(r't(\d+) (?:pick-up walk|approach)', x)]; walks = re.findall(r'feet [^;]*? (in|out of) its cell', x)
        thing = next((g[1].replace(' ', '_') for u, y in reversed(L[max(0, i-400):i]) for g in [re.search(re.escape(p)+r' goal at .*?Pick up (?:the )?([a-z ]+)', y)] if g), '?')
        span = own[-1]-own[0]; a = t-span; r = dict(s=f.name, p=p, t=t, cell=tuple(map(int, m.group(2, 3, 4))), thing=thing, span=span, inside=walks.count('in'), n=int(m[5]))
        got = [(u, g[1], g[3], y) for u, y in L[max(0, i-600):i+3000] for g in [GOT.match(y)] if g and a-60 <= u <= t+200]
        alike = lambda n: n == thing or thing in n or n in thing
        r['had'] = next((u-a for u, q, n, y in got if q == p and alike(n)), None); r['mate'] = next(((q, u-a) for u, q, n, y in got if q != p and alike(n)), None)
        after = next(((u, y) for u, y in L[i+1:i+4000] if y.startswith(p+' goal at') and 'Pick up' not in y and 'Wait for the drop' not in y), (total, '')); r['next'] = after[0]-a; r['step'] = after[1].split(': ', 1)[-1][:70]
        r['back'] = sum(1 for u, y in L[i+1:] if u <= t+1300 and ASIDE.match(y) and ASIDE.match(y).group(1, 2, 3, 4) == m.group(1, 2, 3, 4))
        r['death'] = next((u-t for u, y in L[i:] if y.startswith(p+' died at ') and u-t <= 1200), None); r['stuck'] = sum(q[4]*max(0, min(t+1200, q[3])-max(a, q[2]))/(q[3]-q[2]) for q in P if q[1] == p and q[3] > q[2])
        r['full'] = any(y.startswith(p+' ') and re.search(r'no slot|bag full|full bag', y) for u, y in L[max(0, i-200):i+100] if abs(u-t) <= 200); out.append(r)
    return out


if __name__ == '__main__':
    for run in [a for a in sys.argv[1:] if a != '-v']:
        R = [r for s in SEEDS if (Path(run)/s).is_dir() for r in cells(Path(run)/s)]; had = [r for r in R if r['had'] is not None]; left = [r for r in R if r['had'] is None]
        print('\n%s: %d cells; had it after all %d, not %d' % (Path(run).name, len(R), len(had), len(left)))
        print('  had:', Counter(r['thing'] for r in had).most_common()); print('  not:', Counter(r['thing'] for r in left).most_common())
        for n, A in (('had', had), ('not', left)):
            if A: print('  %s: ticks from its first walk to its next other step, middle %d, sum %d (%.1f minutes); the three walks themselves %d ticks; dead within 1,200: %d; stuck minutes within 1,200: %.1f in %d; a teammate had it %d; said full %d; again at the same cell %d' % (n, sorted(r['next'] for r in A)[len(A)//2], sum(r['next'] for r in A), sum(r['next'] for r in A)/1200, sum(r['span'] for r in A), sum(r['death'] is not None for r in A), sum(r['stuck'] for r in A), sum(r['stuck'] > 0 for r in A), sum(r['mate'] is not None for r in A), sum(r['full'] for r in A), sum(r['back'] > 0 for r in A)))
        if '-v' in sys.argv:
            for r in left+[r for r in had if r['next'] > 100 or r['death'] is not None]: print('   ', r['s'], r['p'], round(r['t']), r['cell'], r['thing'], 'span', r['span'], 'in', r['inside'], 'had', r['had'] and round(r['had']), 'mate', r['mate'], 'next %d' % r['next'], r['step'], 'death', r['death'] and round(r['death']), 'stuck %.1f' % r['stuck'], 'full', r['full'], 'back', r['back'])
