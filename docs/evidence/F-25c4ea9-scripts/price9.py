"""F-25c4ea9's price, from whole games' logs: price9.py RUN_FOLDER... [-v]   (each RUN_FOLDER holds SEED/console.txt, eval-result.json, replays/)
With nothing to eat no clock lets a player through: it is held till it next picks up food. What would that have saved, and what would it cost?
 Gain: the deaths on crossings with nothing to eat, less OVER deaths an hour over the time they would have been held longer.
 Cost: the stuck minutes per 1,000 ticks of today's holds, times those ticks. Crossings of one player before the same piece of food are one stretch."""
import re, sys
from collections import Counter
from pathlib import Path
sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parent.parent/'F-25c4ea4-scripts'))
import json
from ea4 import holds, SEEDS, C, NAMES
OVER = .40
FOOD = re.compile(r'picked up (\d+) minecraft:(cooked_)?(beef|porkchop|mutton|chicken|rabbit|cod|salmon|bread|apple|golden_apple|carrot|potato|baked_potato|melon_slice|sweet_berries|beetroot|tropical_fish)$')
CROSS = re.compile(r' steps through the portal from (\w+): food (\d+), .*?food held (.*?) \(F-25c6j\)')
K = Counter(); rows = []; H = []; games = 0; per = Counter()
for run in [a for a in sys.argv[1:] if a != '-v']:
    for s in SEEDS:
        f = Path(run)/s; games += 1; b = Path(run).name
        total = json.loads((f/'eval-result.json').read_text())['ticksRun']; raw = list(C.M.lines(f)); tick = C.M.clock(raw, total); L = [(tick(t), x) for t, x in raw]; P = C.read(f)
        stuck = lambda p, a, z: sum(r[4]*max(0, min(z, r[3])-max(a, r[2]))/(r[3]-r[2]) for r in P if r[1] == p and r[3] > r[2])
        K['stuck'] += sum(r[4] for r in P)
        for h in holds(f):
            hungry = h['end'].startswith('let through hungry'); H.append((hungry, h['ticks'], h['lit'], stuck(h['p'], h['a'], h['b'])))
        for p in NAMES:
            own = [(t, x[len(p):]) for t, x in L if x.startswith(p+' ')]; where = 'overworld'; food = []
            for t, x in own:
                m = CROSS.search(x)
                if m: where = {'overworld': 'the_nether', 'the_nether': 'overworld'}.get(m[1], where)
                if x.startswith(' died at '): where = 'overworld'
                if FOOD.search(x): food.append((t, where))
            for i, (t, x) in enumerate(own):
                m = CROSS.search(x)
                if not m or m[1] != 'overworld' or m[3] != 'none': continue
                end, how = next(((u, 'died' if y.startswith(' died at ') else 'home') for u, y in own[i+1:] if y.startswith(' died at ') or ' steps through the portal from the_nether' in y), (total, 'in at the end'))
                nxt, w = next(((u, w) for u, w in food if u > t), (total, 'never'))
                rows.append(dict(g=(b, s), p=p, t=t, bar=int(m[2]), end=end, how=how, food=nxt, where=w, stuck=stuck(p, t, nxt), total=total))


def union(R):
    """Ticks from each crossing to the next food, each player's overlapping stretches once; and the stuck minutes that lie in them today."""
    n = s = 0
    seen = {}
    for r in sorted(R, key=lambda r: (r['g'], r['p'], r['t'])):
        k = (r['g'], r['p']); a = max(r['t'], seen.get(k, 0))
        if r['food'] > a: n += r['food']-a; s += r['stuck']*(r['food']-a)/(r['food']-r['t']); seen[k] = r['food']
    return n, s


rate = lambda A: sum(h[3] for h in A)/sum(h[1] for h in A)*1000
hungry = [h for h in H if h[0]]
print(games, 'games,', len(H), 'holds; stuck minutes in all %.1f a game' % (K['stuck']/games))
print('stuck minutes per 1,000 held ticks: all holds %.3f (%d ticks), let through hungry %.3f (%d holds, %d ticks)' % (rate(H), sum(h[1] for h in H), rate(hungry), len(hungry), sum(h[1] for h in hungry)))
for n, R in (('nothing in the bag, any bar', rows), ('... bar 6 or less', [r for r in rows if r['bar'] <= 6]), ('... bar 7 to 13', [r for r in rows if 7 <= r['bar'] <= 13]), ('... bar 14 or more', [r for r in rows if r['bar'] >= 14])):
    d = sum(r['how'] == 'died' for r in R); ticks, now = union(R); visit = sum(r['end']-r['t'] for r in R); w = Counter(r['where'] for r in R)
    print('\n%s: %d crossings in %d games, %d died there, %d home; %.1f hours in the Nether' % (n, len(R), len({r['g'] for r in R}), d, sum(r['how'] == 'home' for r in R), visit/72000))
    print('  next food:', dict(w), '; ticks to it, middle', sorted(r['food']-r['t'] for r in R)[len(R)//2])
    print('  held longer: %d ticks, %.1f hours in all, %.1f minutes a game' % (ticks, ticks/72000, ticks/1200/games))
    print('  GAIN: %.2f deaths a game, less %.2f in the Overworld over the time held longer = %.2f; less it over the visits\' own time = %.2f' % (d/games, OVER*ticks/72000/games, (d-OVER*ticks/72000)/games, (d-OVER*visit/72000)/games))
    print('  COST: %.2f stuck minutes a game at the hungry holds\' rate, %.2f at all holds\'; in those same stretches today %.2f' % (rate(hungry)*ticks/1000/games, rate(H)*ticks/1000/games, now/games))
if '-v' in sys.argv:
    for r in rows: print('  ', *r['g'], r['p'], r['t'], 'bar', r['bar'], r['how'], round((r['end']-r['t'])/1200, 1), 'min; food', r['where'], 'after', round((r['food']-r['t'])/1200, 1), 'min; stuck then', round(r['stuck'], 1))
