"""Shield and armour at a crossing (the lead's ask, 2026-12-22). The crossing line logs no inventory, so: the player's
nearest replay snapshot (replays/world/<player>-<tick>/replay.json: at a death or a stuck spell; armour slots 36-39,
offhand 40) with its distance in ticks before or after the crossing tick, and as a cross-check its nearest death line's
"armour N, holding X, a shield|no shield". Usage: kitat.py <run> <seed> <player> <crossing tick>"""
import json, re, sys
from pathlib import Path
run, seed, who, at = Path(sys.argv[1]), sys.argv[2], sys.argv[3], int(sys.argv[4])
SLOT = {36: 'feet', 37: 'legs', 38: 'chest', 39: 'head', 40: 'offhand'}
best = None; best_dir = None
for d in (run / seed / 'replays' / 'world').glob(f'{who}-*'):
    try: r = json.load(open(d / 'replay.json'))
    except Exception: continue
    if best is None or abs(r['tick'] - at) < abs(best['tick'] - at): best, best_dir = r, d
if best:
    worn = [f"{SLOT[i['slot']]} {i['stack']['id'].split(':')[1]}" for i in best['inventory'] if 36 <= i['slot'] <= 39]
    off = [i['stack']['id'].split(':')[1] for i in best['inventory'] if i['slot'] == 40]
    anywhere = any(i['stack']['id'].endswith(':shield') for i in best['inventory'])
    dt = best['tick'] - at
    print(f"replay {best['kind']} at tick {best['tick']} ({abs(dt)} ticks {'after' if dt >= 0 else 'before'}, {abs(dt)/1200:.1f} min): "
          f"shield {'in the offhand' if off == ['shield'] else 'in the inventory' if anywhere else 'none'}; armour " + (', '.join(sorted(worn)) or 'none'))
    cnt = {}
    for i in best['inventory']:
        k = i['stack']['id'].split(':')[1]; cnt[k] = cnt.get(k, 0) + i['stack'].get('count', 1)
    iron = {k: cnt.get(k, 0) for k in ('iron_ingot', 'raw_iron', 'iron_ore', 'deepslate_iron_ore', 'iron_nugget')}
    ingots = iron['iron_ingot']
    # A table in the replay's block box (its snbt), nearest to the player; the box is where the snapshot was taken.
    tables = []
    snbt = (best_dir / 'replay.snbt')
    if snbt.exists():
        import math
        ax, ay, az = best['at']
        ox, oy, oz = best['origin']
        for m in re.finditer(r'pos: \[(-?\d+), (-?\d+), (-?\d+)\], state: "minecraft:crafting_table', snbt.read_text(errors='replace')):
            x, y, z = (int(v) for v in m.groups())
            tables.append(round(math.dist((x + 0.5, y, z + 0.5), (ax, ay, az)), 1))  # both in the box frame
    carried = cnt.get('crafting_table', 0)
    print(f"  iron held: ingots {ingots}, raw {iron['raw_iron']}, ore {iron['iron_ore'] + iron['deepslate_iron_ore']}, nuggets {iron['iron_nugget']}"
          f" (unspent armour it would make: helmet 5, boots 4, leggings 7: {'enough for ' + ', '.join(n for n, c in (('helmet', 5), ('boots', 4), ('leggings', 7)) if ingots >= c) if ingots >= 4 else 'not enough for any piece'})"
          f"; table carried {carried}; table in the snapshot's box: {('nearest ' + str(min(tables)) + ' blocks') if tables else 'none'} (box in {best['dimension'].split(':')[1]})")
else:
    print('no replay for this player')
DIED = re.compile(r'\]: ' + who + r' died at .*?\(tick (\d+),.*?armour (\d+), holding ([^,]+), (a shield|no shield)')
near = None
for line in open(run / seed / 'console.txt', errors='replace'):
    m = DIED.search(line)
    if m and (near is None or abs(int(m.group(1)) - at) < abs(near[0] - at)): near = (int(m.group(1)), m.group(2), m.group(3), m.group(4))
if near: print(f"nearest death line, tick {near[0]} ({(near[0]-at)/1200:+.1f} min): armour {near[1]}, holding {near[2]}, {near[3]}")
