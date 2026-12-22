"""Every Nether visit: crossed when, food and edibles, armour/sword/shield last known, fortress known, blaze fights, rods, how it ended. visits.py <run> <seeds>"""
import json, re, sys
from collections import Counter
from pathlib import Path
run = Path(sys.argv[1]); C = Counter(); rows = []
for s in sys.argv[2].split(','):
    F = run / s; kit = {}; inn = {}; tick = 0; dead = Counter(); fortknown = set()
    dim = {}
    for f in (F/'replays').glob('*/*/replay.json'):
        d = json.loads(f.read_text())
        if d['kind'] == 'death': dim[f.parent.name] = (d['dimension'].split(':')[1], d['food'], d['health'], [i.get('id', i.get('item', '')) if isinstance(i, dict) else str(i) for i in (d['inventory'] if isinstance(d['inventory'], list) else d['inventory'].values())])
    for l in open(F/'console.txt', errors='replace'):
        for m in re.finditer(r'\btick (\d+)', l): tick = max(tick, int(m[1])) if int(m[1]) < 288001 else tick
        m = re.search(r'\]: (\w+) fight starts with (\w+): health ([\d.]+)(.*)', l)
        if m and m[1] in inn and m[2].lower() == 'blaze': inn[m[1]]['blaze'] += 1
        m2 = re.search(r'\]: (\w+) fight starts with \w+: .*?armour (\d+), weapon (\w+)', l)
        if m2 and m2[1] in inn: inn[m2[1]].setdefault('arm', int(m2[2])); inn[m2[1]].setdefault('wpn', m2[3])
        m = re.search(r'\]: (\w+) sees a fortress at', l)
        if m: fortknown.add(m[1])
        m = re.search(r'\]: (\w+) picked up (\d+) minecraft:blaze_rod', l)
        if m and m[1] in inn: inn[m[1]]['rods'] += int(m[2])
        m = re.search(r'\]: (\w+) steps through the portal from (\w+): food (\d+), saturation ([\d.]+), food held (.*?) \(F-', l)
        if m:
            p = m[1]
            if m[2] == 'overworld':
                if p in inn: v = inn.pop(p); v['end'] = 'BACK, its way home not logged'; v['fort'] = p in fortknown; rows.append(v)
                inn[p] = dict(seed=s, p=p, wall=l[1:9], food=int(m[3]), held=m[5], after=dead[p], tick=tick, blaze=0, rods=0, fort0=p in fortknown)
            elif p in inn:
                v = inn.pop(p); v['end'] = 'HOME at food %s' % m[3]; v['fort'] = p in fortknown; rows.append(v)
        m = re.search(r'\]: (\w+) died at .*?: (.*?) \(tick (\d+).*?hunger (\d+), armour (\d+), holding ([^,]+), (a shield|no shield)', l)
        if m:
            p = m[1]; dead[p] += 1
            if p in inn:
                v = inn.pop(p); v['fort'] = p in fortknown; v['end'] = 'DIED %s: %s | hunger %s armour %s %s, %s' % (m[3], m[2][:60], m[4], m[5], m[6], m[7]); v['fooddeath'] = int(m[4]); v.setdefault('arm', int(m[5])); v['sh'] = m[7]; v['ticks'] = int(m[3]) - v['tick']; rows.append(v)
    for p, v in inn.items(): v['end'] = 'still in at the end'; v['fort'] = p in fortknown; rows.append(v)
for v in rows:
    e = 0 if v['held'] == 'none' else sum(int(x) for x in re.findall(r'(\d+) ', v['held']+' '))
    C['visits'] += 1; C['empty bag'] += e == 0; C['after a death'] += v['after'] > 0; C['ended ' + v['end'].split()[0]] += 1; C['fortress known by its end'] += v['fort']; C['fought a blaze'] += v['blaze'] > 0; C['blaze fights'] += v['blaze']; C['picked rods up'] += v['rods'] > 0; C['rods'] += v['rods']
    a = v.get('arm'); C['armour first logged inside: ' + ('not logged' if a is None else 'none' if a == 0 else '1 to 5' if a < 6 else '6 or more')] += 1; C['died in there, ' + v.get('sh','-')] += 'sh' in v
    C['died at hunger 6 or less'] += v.get('fooddeath', 99) <= 6; C['  of them went in with an empty bag'] += v.get('fooddeath', 99) <= 6 and e == 0
    if '-q' not in sys.argv: print(v['seed'], v['p'], v['wall'], 'food', v['food'], '| bag', e, '| deaths before', v['after'], '| fort', v['fort'], '| blaze', v['blaze'], 'rods', v['rods'], '|', v['end'])
print(run.parent.name, dict(C))
