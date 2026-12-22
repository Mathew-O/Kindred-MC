"""e40c13's card, count by count: each change's own figure, and whether its marker came. card13.py <run> [<run> ...]"""
import json, re, sys
from collections import Counter
from pathlib import Path
MARK = {'#814 F-25c4ee': r'F-25c4ee: ', '#819 F-25c6k7 (gives a kit up)': r'\(F-25c6k7\)', '#824 F-25c6n5c': r'F-25c6n5c: kept', '#825 F-25c6n6': r'\(F-25c6n6\)',
        '#829 F-25c6k4 chosen': r'dry start for its dig down to the portal: chosen', '#829 F-25c6k4 ended': r'dig down from its dry start', '#800 F-22c135k1': r'F-22c135k1'}
for run in sys.argv[1:]:
    C, M, by, ex, rows = Counter(), Counter(), Counter(), {}, []
    for F in sorted(p for p in Path(run).iterdir() if (p / 'eval-result.json').is_file()):
        dim = {}
        for f in (F / 'replays').glob('*/*/replay.json'):
            d = json.loads(f.read_text())
            if d['kind'] == 'death': dim[f.parent.name] = d['dimension'].split(':')[1]
        inn, dead = {}, set()
        for l in open(F / 'console.txt', errors='replace'):
            for k, r in MARK.items():
                if re.search(r, l): M[k] += 1; by[(k, F.name)] += 1; ex.setdefault(k, F.name + ' ' + l.strip()[:230])
            m = re.search(r'\]: (\w+) steps through the portal from (\w+)', l)
            if m:
                inn[m[1]] = m[2] == 'overworld'
                if inn[m[1]]: C['crossings after a death' if m[1] in dead else 'crossings before any death'] += 1
            m = re.search(r'\]: (\w+) fight starts with (\w+): health ([\d.]+), .*?weapon (\w+)', l)
            if m:
                C['fights'] += 1
                if float(m[3]) <= 6: C['fights begun at 6 or less'] += 1; C['  of them with no sword or axe (#814)'] += not re.search('sword|_axe|^axe', m[4])
            if 'dig down to the portal' in l and 'liquid under the step' in l: C['digs refused for liquid (#829)'] += 1; by[('liquid', F.name)] += 1
            if re.search(r'goal at .*(Walk to the fortress|Back to the fortress)', l): C['goal lines back to the fortress (#825)'] += 1
            m = re.search(r'\]: (\w+) died at .*?: (.*?) \(tick (\d+).*?armour (\d+), holding [^,]+, (a shield|no shield)', l)
            if m:
                p = m[1]; d = dim.get(p + '-' + m[3]); n = d == 'the_nether' if d else bool(inn.get(p)); C['deaths'] += 1; C['Nether deaths' if n else 'Overworld deaths'] += 1
                if n and p in dead: C['later Nether deaths'] += 1; C['  of them with no shield (#819)'] += m[5] == 'no shield'; C['  of them with no armour'] += m[4] == '0'
                if n and re.search('(?i)by Piglin', m[2]): C['Nether deaths by a piglin (#830, not in e40c13)'] += 1
                if re.search('fell|hit the ground|doomed to fall', m[2]): C['deaths by falling (#824)'] += 1; rows.append((F.name, p, m[3], m[2][:60], 'Nether' if n else 'Overworld'))
                dead.add(p); inn[p] = False
        r = json.load(open(F / 'eval-result.json')); C['blaze rods, players'] += sum('blaze_rods' in v['stages'] for v in r['players'].values())
        t = open(F / 'console.txt', errors='replace').read(); C['seeds that saw a fortress'] += 'sees a fortress at' in t
    print('==', run); [print('  %-52s %d' % (k, C[k])) for k in sorted(C, key=lambda k: k.strip())]
    print('  markers:'); [print('    %-34s %4d  %s' % (k, M[k], dict((s, n) for (a, s), n in by.items() if a == k) or 'NOT TRIED LIVE')) for k in MARK]
    for k, e in ex.items(): print('      e.g.', k, '|', e)
    print('  liquid by seed', dict((s, n) for (a, s), n in by.items() if a == 'liquid')); [print('  fall:', *x) for x in rows]
