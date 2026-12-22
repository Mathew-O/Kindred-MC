"""Classify every death in an eval run's seeds: kind, tick (first 30k?), day/night, sky/cover, armour, in hand,
weapon anywhere in inventory (death replay), health when the last fight or action began, action at death, stage."""
import sys, re, json, os
from collections import Counter
run = sys.argv[1]; seeds = sys.argv[2].split(','); out_json = sys.argv[3] if len(sys.argv) > 3 else None
TS = re.compile(r'^\[(\d\d):(\d\d):(\d\d)\]')
def sec(l):
    m = TS.match(l); return int(m[1])*3600+int(m[2])*60+int(m[3]) if m else None
DEATH = re.compile(r'\]: (\w+) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (day|night), (under the sky|under cover), hunger (\d+), armour (\d+), holding ([^,]+), ([^;]+); doing "(.*?)" in "(.*?)"')
WEAP = re.compile(r'_sword|_axe|^bow$|^crossbow$|^trident$|^mace$')
rows = []
for seed in seeds:
    f = f'{run}/{seed}/console.txt'
    if not os.path.exists(f): continue
    L = open(f, encoding='utf-8', errors='replace').read().split('\n')
    for i, l in enumerate(L):
        m = DEATH.search(l)
        if not m: continue
        p = m[1]; tick = int(m[6]); cause = m[5]
        kind = re.sub(r'^.*?(by|in|to escape) ', '', cause) if ' by ' in cause or 'escape' in cause else cause
        kind = cause.split(' by ')[-1] if ' by ' in cause else cause.replace(p + ' ', '')
        # health at the start of the last fight (or action) within ~4 s of console before
        hp = '-'; began = '-'; t = sec(l)
        for k in range(i - 1, max(0, i - 400), -1):
            if sec(L[k]) is not None and sec(L[k]) < t - 4: break
            mm = re.search(rf'\]: {p} fight starts with (\w+): health ([0-9.]+)', L[k])
            if mm: hp = mm[2]; began = 'fight ' + mm[1]; break
        rp = f'{run}/{seed}/replays/world/{p}-{tick}/replay.json'
        weapon = '?'; inv_weapons = []
        if os.path.exists(rp):
            d = json.load(open(rp))
            ids = [e['stack']['id'].replace('minecraft:', '') for e in d['inventory'] if e.get('stack', {}).get('id')]
            inv_weapons = sorted({x for x in ids if WEAP.search(x)})
            weapon = 'yes' if inv_weapons else 'no'
        rows.append(dict(seed=seed, player=p, kind=kind, tick=tick, first30k=tick < 30000, time=m[7], sky=m[8], hunger=int(m[9]),
                         armour=int(m[10]), holding=m[11], shield=m[12], weapon_in_inventory=weapon, weapons=inv_weapons,
                         health_at_start=hp, began=began, action=m[13], stage=m[14], at=f'{m[2]}, {m[3]}, {m[4]}'))
if out_json: json.dump(rows, open(out_json, 'w'), indent=1)
print('| seed | player | kind | tick | <30k | time, sky | armour | in hand | weapon in inv | health at start | action at death | stage |')
print('|---|---|---|---|---|---|---|---|---|---|---|---|')
for r in rows:
    print(f"| {r['seed']} | {r['player']} | {r['kind']} | {r['tick']} | {'yes' if r['first30k'] else ''} | {r['time']}, {r['sky']} | {r['armour']} | {r['holding']} | {r['weapon_in_inventory']}{(' ('+', '.join(r['weapons'])+')') if r['weapons'] else ''} | {r['health_at_start']}{(' ('+r['began']+')') if r['began']!='-' else ''} | {r['action']} | {r['stage'][:60]} |")
print()
c = Counter(r['seed'] for r in rows); print('per seed:', dict(c))
print('night+sky:', sum(r['time']=='night' and r['sky']=='under the sky' for r in rows), '| armour 0:', sum(r['armour']==0 for r in rows),
      '| no weapon in inventory:', sum(r['weapon_in_inventory']=='no' for r in rows), '| fight begun at health <=6:', sum(r['health_at_start']!='-' and float(r['health_at_start'])<=6 for r in rows),
      '| first 30k:', sum(r['first30k'] for r in rows), '| Nether stage:', sum(('Nether' in r['stage'] or 'Fortress' in r['stage'] or 'Blaze' in r['stage']) for r in rows))
