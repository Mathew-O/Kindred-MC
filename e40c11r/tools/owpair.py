"""Overworld deaths and Overworld first deaths by seed for two batches (dimension from the replay, else from the crossings), then
the card's test. owpair.py <pairtest dir> <old run> <new run> <seeds>"""
import json, re, sys
from pathlib import Path
sys.path.insert(0, sys.argv[1]); import pairtest
def count(F):
    dim, inn, dead, ow, first, noreplay = {}, {}, set(), 0, 0, 0
    for f in (F / 'replays').glob('*/*/replay.json'):
        d = json.loads(f.read_text())
        if d['kind'] == 'death': dim[f.parent.name] = d['dimension'].split(':')[1]
    tot = 0
    for l in open(F / 'console.txt', errors='replace'):
        m = re.search(r'\]: (\w+) steps through the portal from (\w+)', l)
        if m: inn[m[1]] = m[2] == 'overworld'
        m = re.search(r'\]: (\w+) died at .*?\(tick (\d+)', l)
        if m:
            d = dim.get('%s-%s' % (m[1], m[2])); noreplay += d is None
            here = d == 'overworld' if d else not inn.get(m[1]); tot += 1; ow += here; first += here and m[1] not in dead
            dead.add(m[1]); inn[m[1]] = False
    listed = sum(len(p['deaths']) + p.get('deathsNotListed', 0) for p in json.load(open(F / 'eval-result.json'))['players'].values())
    return ow, first, tot, listed, noreplay
old, new = Path(sys.argv[2]), Path(sys.argv[3]); A = []; 
print('| Seed | Overworld deaths, old | new | difference | First deaths there, old | new | All deaths, old | new |\n| --- | --- | --- | --- | --- | --- | --- | --- |')
for s in sys.argv[4].split(','):
    a, b = count(old / s), count(new / s); A.append((a, b)); assert a[2] == a[3] and b[2] == b[3], (s, a, b)
    print('| %s | %d | %d | %+d | %d | %d | %d | %d |' % (s, a[0], b[0], b[0] - a[0], a[1], b[1], a[2], b[2]))
for i, n in ((0, 'Overworld deaths (the main measure)'), (1, 'Overworld first deaths (the second)'), (2, 'all deaths (not in the rule)')):
    d = [b[i] - a[i] for a, b in A]; print('%s: %d to %d; differences %s; median %g; one-sided p %.4f' % (n, sum(a[i] for a, _ in A), sum(b[i] for _, b in A), d, pairtest.median(d), pairtest.p_one_sided(d)))
print('deaths with no replay, read from the crossings: old %d, new %d' % (sum(a[4] for a, _ in A), sum(b[4] for _, b in A)))
