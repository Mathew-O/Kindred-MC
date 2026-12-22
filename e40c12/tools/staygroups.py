"""Groups longstays.py's stays by cause, by fixed rules, and gives each group's share. staygroups.py <stays.json> ..."""
import json, sys
from collections import defaultdict
def share(r, *words): return sum(v for k, v in r['steps'] if any(w in k for w in words))
def group(r):
    if (r['seed'], r['player'], r['start']) == ('303', 'Kindred', 554): return 'G in a gravel hole with no tool'   # read by hand: never dug, no way up
    if share(r, 'Get out of the water') >= .45: return 'W water'
    if r['stages'][0][0] == 'End: Nether':
        return 'D at its own lit portal, cannot step in' if r.get('doorstep') else 'P no way to the lit portal'
    if share(r, 'by hand', 'before going up', 'Climb toward the surface', 'Head back up', 'Climb to find another way') >= .4: return 'U no pickaxe, below ground: up by hand'
    if share(r, 'waiting for a feasible step', 'nothing to do before daylight') >= .5: return 'V waiting in Prepare'
    return 'M mining, casting, fishing'
DOOR = {('202', 'Kindred', 97809), ('101', 'Echo', 40515)}
for f in sys.argv[1:]:
    d = json.load(open(f)); g = defaultdict(list)
    for r in d:
        r['doorstep'] = f.endswith('ls-r.json') and (r['seed'], r['player'], r['start']) in DOOR
        g[group(r)].append(r)
    tot = sum(r['minutes'] for r in d); off = sum(r['spellMinutes'] + r['latchedMinutes'] for r in d)
    print('==', f.split('/')[-1], 'stays', len(d), 'minutes %.0f' % tot, 'official inside %.0f' % off)
    for k, rs in sorted(g.items(), key=lambda kv: -sum(r['minutes'] for r in kv[1])):
        m = sum(r['minutes'] for r in rs); o = sum(r['spellMinutes'] + r['latchedMinutes'] for r in rs)
        print('%-42s %2d stays %4.0f min %3.0f%% | official %4.0f min %3.0f%% | seeds %s | by hand %.0f min' % (k, len(rs), m, 100 * m / tot, o, 100 * o / off, ','.join(sorted({r['seed'] for r in rs})), sum(r['minutes'] * share(r, 'by hand') for r in rs)))
        print('      ', '; '.join('%s %s %d-%d %.0f' % (r['seed'], r['player'], r['start'], r['end'], r['minutes']) for r in sorted(rs, key=lambda r: -r['minutes'])))
