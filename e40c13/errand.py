"""The errand each Overworld death came on: its last goal line that is not a fight, a hole-up, a drop or a torch. errand.py <run> [-v]"""
import json, re, sys
from collections import Counter
from pathlib import Path
run = Path(sys.argv[1]); C = Counter(); hours = Counter()
def kind(g):
    for k, r in (('hurt and out of food, looking for it', r'hurt and out of food|Out of food and hurt|heal before'), ("the kit: a shield, a chestplate (F-25c6k7)", r"Nether trip's kit|shield against fireballs"), ('out of the water', r'Get out of the water'),
                 ('a sword', r'A sword'), ('the night: a shelter, daylight', r'shelter for the night|daylight|Seal the shelter'), ('iron', r'Mine iron|iron ore|coal in view'), ('the portal\'s cast, lava', r'Cast|Fill a bucket'), ('flint, animals, other Prepare', r'flint|Gather \d+ food|animals|arrow|Pick up|bed|boat')):
        if re.search(r, g): return k
    return 'other: ' + re.sub(r'-?\d+', 'N', g)[:50]
for F in sorted(p for p in run.iterdir() if (p / 'eval-result.json').is_file()):
    dim = {}; last = {}; inn = {}
    for f in (F / 'replays').glob('*/*/replay.json'):
        d = json.loads(f.read_text())
        if d['kind'] == 'death': dim[f.parent.name] = d['dimension'].split(':')[1]
    for l in open(F / 'console.txt', errors='replace'):
        m = re.search(r'\]: (\w+) steps through the portal from (\w+)', l)
        if m: inn[m[1]] = m[2] == 'overworld'
        m = re.search(r'\]: (\w+) goal at -?\d+ -?\d+ -?\d+: (.*)', l)
        if m and not re.search(r'fight back|outmatched|Drop surplus|light the way|waiting for a feasible|on the way, for what|Wait for the drop|no progress here|no way on from here', m[2]): last[m[1]] = m[2]
        m = re.search(r'\]: (\w+) died at .*?\(tick (\d+).*?armour (\d+)', l)
        if m:
            p = m[1]; d = dim.get(p + '-' + m[2]); n = d == 'the_nether' if d else bool(inn.get(p)); inn[p] = False
            if not n: k = kind(last.get(p, 'none')); C[k] += 1; '-v' in sys.argv and print('  ', F.name, p, m[2], 'armour', m[3], '|', k, '|', last.get(p, '')[:90])
print(run.parent.name, sum(C.values())); [print('  %3d %s' % (n, k)) for k, n in C.most_common()]
