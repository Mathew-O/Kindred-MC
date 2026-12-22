"""One line a death: health, food about a game minute (1,200 ticks) before, armour, shield, edibles in the bag at death. deathfacts.py <run> <seeds> [nether|overworld]"""
import json, re, sys
from pathlib import Path
run = Path(sys.argv[1]); want = sys.argv[3] if len(sys.argv) > 3 else None
FOOD = 'beef porkchop mutton chicken rabbit cod salmon bread apple carrot potato melon_slice sweet_berries glow_berries cookie dried_kelp beetroot rotten_flesh spider_eye golden_carrot golden_apple pufferfish tropical_fish poisonous_potato mushroom_stew'.split()
T = lambda l: sum(int(x) * k for x, k in zip(l[1:9].split(':'), (3600, 60, 1)))
for s in sys.argv[2].split(','):
    F = run / s; rate = json.load(open(F / 'run.json'))['ticksASecond']; L = [l for l in open(F / 'console.txt', errors='replace') if re.match(r'\[\d\d:', l)]
    inn = {}; hist = {}
    for l in L:
        m = re.search(r'\]: (\w+) steps through the portal from (\w+): food (\d+)', l)
        if m: inn[m[1]] = m[2] == 'overworld'; hist.setdefault(m[1], []).append((T(l), None, int(m[3])))
        m = re.search(r'\]: (?:F-[\w]+: )?(\w+) .*?health ([\d.]+), food (\d+)', l) or re.search(r'\]: (?:F-[\w]+: )?(\w+) .*?\(([\d.]+) health, food (\d+)', l)
        if m: hist.setdefault(m[1], []).append((T(l), float(m[2]), int(m[3])))
        else:
            m = re.search(r'\]: (?:F-[\w]+: )?(\w+) .*? on ([\d.]+) health', l) or re.search(r'\]: (?:F-[\w]+: )?(\w+) badly hurt \(([\d.]+) health', l)
            if m: hist.setdefault(m[1], []).append((T(l), float(m[2]), None))
        m = re.search(r'\]: (\w+) died at (-?\d+), (-?\d+), (-?\d+): \w+ (.*?) \(tick (\d+), (\w+), ([\w ]+), hunger (\d+), armour (\d+), holding ([^,]+), (a shield|no shield); doing "(.*?)" in "(.*?)"', l)
        if m:
            p = m[1]; r = None
            for f in (F / 'replays').glob('*/%s-%s/replay.json' % (p, m[6])): r = json.loads(f.read_text())
            d = r['dimension'].split(':')[1] if r else ('the_nether' if inn.get(p) else 'overworld')
            t = T(l) - 1200 / rate; h = [x for x in hist.get(p, []) if x[0] <= t and x[1] is not None]; g = [x for x in hist.get(p, []) if x[0] <= t and x[2] is not None]
            hp = '%g (%ds)' % (h[-1][1], (T(l) - h[-1][0]) * rate / 20) if h else '?'
            bag = '?' if not r else ' '.join('%s %d' % (i['stack']['id'][10:], i['stack'].get('count', 1)) for i in r['inventory'] if re.sub('^cooked_', '', i['stack']['id'][10:]) in FOOD) or 'none'
            if not want or want in d: print('|', s, '|', p, '|', m[6], '|', 'N' if 'nether' in d else 'O', '|', m[5][:52], '|', hp, '|', g[-1][2] if g else '?', '>', m[9], '|', m[10], m[12][:2] == 'a ' and 'shield' or 'no shield', '|', bag, '|', m[7], m[8], '|', m[13][:40], '|', m[14][:75], '|')
            inn[p] = False; hist[p] = []
