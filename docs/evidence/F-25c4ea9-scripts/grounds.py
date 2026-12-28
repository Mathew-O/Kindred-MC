"""F-25c4ea9's play: its grounds, by the lead's rule. grounds.py RUN_FOLDER...   Of each batch's crossings with nothing in the bag after a hold that ended for "nothing gained",
sorted by the time to that player's next food (never fed = last), the middle one; and how that hold began: the tick, the time of day, the place, the bar and the health."""
import json, re, sys
from pathlib import Path
sys.dont_write_bytecode = True
sys.path[:0] = [str(Path(__file__).resolve().parent.parent/'F-25c4ea4-scripts'), str(Path(__file__).resolve().parent)]
from ea4 import holds, SEEDS, C, NAMES
from look9 import FOOD, STEP
CROSS = re.compile(r' steps through the portal from overworld: food (\d+), .*?food held (.*?) \(F-25c6j\), health ([\d.]+)')
for run in sys.argv[1:]:
    A = []
    for s in SEEDS:
        f = Path(run)/s; total = json.loads((f/'eval-result.json').read_text())['ticksRun']; raw = list(C.M.lines(f)); tick = C.M.clock(raw, total); L = [(tick(t), x) for t, x in raw]; H = holds(f)
        for p in NAMES:
            own = [(t, x[len(p):]) for t, x in L if x.startswith(p+' ')]
            for t, x in own:
                m = CROSS.search(x)
                if not m or m[2] != 'none': continue
                back = max([u for u, y in own if u < t and (' steps through the portal from the_nether' in y or y.startswith(' died at '))] or [0])
                h = next((h for h in reversed(H) if h['p'] == p and back-200 <= h['b'] <= t), None)
                if not h or 'nothing gained' not in h['end']: continue
                food = next((u for u, y in own if u > t and FOOD.search(y)), None)
                st = [(u, STEP.match(y)) for u, y in own if STEP.match(y)]; at = next((q for u, q in st if u >= h['a']), None); portal = next((q for u, q in reversed(st) if u <= t), None)
                bar = [(u, int(q[1]), float(q[2]) if q[2] else None) for u, y in own for q in [re.search(r'\bfood (\d+)\b(?:.*?([\d.]+) health)?', y)] if q and 'food floor' not in y and u <= h['a']+400]
                hp = [(u, float(q[1])) for u, y in own for q in [re.search(r'health ([\d.]+)', y)] if q and u <= h['a']+400]
                A.append(dict(s=s, p=p, cross=round(t), hold=round(h['a']), held=h['ticks'], day=h['lit'], to=round(food-t) if food else None, at=at and at.groups()[:3], step=at and at[4][:70], portal=portal and portal.groups()[:3], bar=bar[-1][1] if bar else None, hp=hp[-1] if hp else None, crossbar=int(m[1])))
    A.sort(key=lambda r: (r['to'] is None, r['to'] or 0)); mid = (len(A)-1)//2
    print('\n%s: %d crossings; the middle one is number %d' % (Path(run).name, len(A), mid+1))
    for i, r in enumerate(A): print('%s %2d' % ('->' if i == mid else '  ', i+1), r)
