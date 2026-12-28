"""e40c21's stuck minutes by cause and row: causes.py PARTS.json NIGHT.json ROWS.csv
PARTS.json is ../e40c19-rows/parts.py's, NIGHT.json ../e40c20-rows/night.py's. G: the places already given out as reads, a player and the ticks between. W: every other window as read, by seed,
player and first tick; the holds for food at the portal are told apart by night and height. U: the stays the stuck clock doesn't count, from tools/eval/unclocked_stays.py -v."""
import collections, csv, json, sys

NAMES = dict(
    roof=("under the Nether's bedrock without a pickaxe", 'F-25c6n25', 'given out'), hole=('the water hole at -13 56 -30', 'F-25c4eo11', 'given out'), own=('its own portal by -300 40 43', 'F-25c6k53', 'given out'),
    pillar=('on a pillar over a hoglin', 'F-25c6p9', 'given out'), sol=('behind its wall with a pickaxe', 'F-25c4ic', 'given out'),
    deep=('held for food at its portal, by night, deep', 'F-25c4ea5', 'owner'), shallow=('held for food at its portal, near the surface or by day', '', ''),
    sea=('afloat in open water, no shore in sight', 'F-25c4if', 'read'), wall=('behind its own blocks, badly hurt', 'F-25c4id', 'rests'), shut=('behind its own blocks, hardly hurt: waits, opens, shuts again', '', ''), magma=('on magma: a fight begun and cut every tick', 'F-25c6i38', 'read'),
    fish=('fishes for food', '', ''), team=("waits for the team's portal", '', ''), nopick=('below ground without a pickaxe', '', ''), nostep=('no step in its plan: a drop or water beside it', '', ''),
    hoglin=("waits out of a hoglin's reach", '', ''), pool=('in the water of its own dig, looks for a way out', '', ''), fort=('round and round for a fortress or its blazes', '', ''), hungry=('badly hurt or hungry on top: looks for food', '', ''),
    climb=('climbs up to look for animals', '', ''), mine=('branch mines, ore and the furnace', '', 'honest'), way=('on its way to its portal, or up from a place, slowly', '', ''), piglin=('held from the blazes by a piglin, no gold worn', 'F-25c6p', 'in, as meant'),
    across=('in the Nether, no way back to its portal', '', ''), lava=('lava, water or obsidian for its portal', '', ''), wood=('looks for wood', '', ''), held=("holds off going back through, its clock's turn", 'F-25c6v', 'in, as meant'))
G = [('101', 'Kindred', 81000, 'roof'), ('606', 'Sol', 92000, 'roof'), ('101', 'Sol', 194000, 'sol'), ('202', 'Echo', 100000, 'own'), ('202', 'Kindred', 190000, 'own')]
W = {('101', 'Echo'): {25620: 'mine', 191280: 'wood', 246140: 'nopick', 249904: 'nopick'}, ('101', 'Kindred'): {73960: 'fort'}, ('101', 'Sol'): {192940: 'lava'}, ('202', 'Echo'): {14660: 'nostep', 18760: 'nostep'},
     ('202', 'Sol'): {85940: 'climb', 168860: 'way', 204440: 'hoglin'}, ('20261030', 'Echo'): {97800: 'hungry', 151360: 'fort'}, ('303', 'Kindred'): {111060: 'way', 114811: 'way'}, ('303', 'Sol'): {69080: 'mine', 205440: 'wall', 209258: 'wall'},
     ('31102026', 'Echo'): {71900: 'nopick', 75500: 'nopick', 79100: 'nopick'}, ('31102026', 'Sol'): {65700: 'fort', 75760: 'wood'}, ('404', 'Echo'): {169800: 'fish'}, ('404', 'Sol'): {167940: 'fish', 173060: 'fish', 223840: 'fish'},
     ('505', 'Echo'): {90060: 'hole'}, ('505', 'Kindred'): {31280: 'fish', 36080: 'team', 40540: 'team', 45020: 'team', 105740: 'pillar', 110540: 'pillar', 114141: 'pillar', 132400: 'held', 228940: 'hole'},
     ('505', 'Sol'): {179820: 'fort', 191020: 'fort', 269620: 'way', 273510: 'way'}, ('606', 'Echo'): {39460: 'team', 43840: 'team', 181380: 'shut'}, ('606', 'Kindred'): {112940: 'fort', 116679: 'fort', 259240: 'climb', 276620: 'way', 280412: 'way'},
     ('606', 'Sol'): {53360: 'lava', 84820: 'fort'}, ('707', 'Sol'): {30680: 'mine'}, ('8675309', 'Echo'): {265240: 'hungry', 269140: 'hungry'}, ('8675309', 'Kindred'): {213700: 'way', 235920: 'piglin', 239662: 'piglin'},
     ('8675309', 'Sol'): {164680: 'hoglin', 191460: 'hoglin', 229240: 'across', 233047: 'across'}}
U = [('505', 'Echo', 40496, 107.4, 'hole'), ('505', 'Kindred', 177747, 51.6, 'hole'), ('505', 'Echo', 247775, 25.1, 'hole'), ('505', 'Echo', 26075, 10.9, 'hole'), ('505', 'Echo', 280135, 6.4, 'hole'), ('707', 'Echo', 98690, 7.5, 'magma'),
     ('707', 'Kindred', 21392, 6.1, 'shut'), ('707', 'Kindred', 16164, 3.7, 'shut'), ('404', 'Echo', 249388, 5.3, 'nopick'), ('606', 'Echo', 172751, 4.9, 'shut'), ('8675309', 'Sol', 97819, 4.1, 'pool'), ('8675309', 'Sol', 88495, 3.5, 'pool'),
     ('303', 'Sol', 196505, 3.7, 'wall'), ('101', 'Sol', 197116, 1.7, 'sol')]
CIRCLES = {'101': .4, '202': 10.3, '404': .7, '606': .8, '707': .1, '8675309': .9}
SEEDS = '101 202 20261030 303 31102026 404 505 606 707 8675309'.split()


def rows(parts, night):
    out = []
    for o in parts:
        s, w, a = o['seed'], o['who'], int(o['a'])
        if o['m'] <= 0: continue
        k = W.get((s, w), {}).get(a) or next((g[3] for g in G if g[:2] == (s, w) and a >= g[2]), None)
        if k is None and (s, w) == ('31102026', 'Kindred') and a >= 242000: k = 'sea'
        if k is None and (s, w) == ('505', 'Kindred') and 105000 < a < 129000 or (s, w) == ('505', 'Sol') and a < 178700: k = k or 'pillar'
        if k is None and 'Look for food before going throu' in o['top'][0][0]: k = 'deep' if night[f'{s} {w} {a}'] >= .5 and o['pos'][1] <= 50 else 'shallow'
        if k is None:
            if o['m'] < .25: k = 'way'; print('small, taken as slow going:', s, w, a, o['m'], o['top'][0][0][:60])
            else: raise SystemExit(f'no cause for {s} {w} {a} {o["m"]} {o["top"][:1]}')
        out.append((s, w, a, o['m'], 'official or missed', k))
    return out + [(s, w, a, m, 'clock not running', k) for s, w, a, m, k in U]


def main():
    out = rows(json.load(open(sys.argv[1])), json.load(open(sys.argv[2]))); given = {k for k in NAMES if NAMES[k][2] == 'given out'}
    tot, win, games, who, per = collections.Counter(), collections.Counter(), collections.defaultdict(set), collections.defaultdict(set), collections.defaultdict(collections.Counter)
    for s, w, a, m, _, k in out: tot[k] += m; win[k] += 1; games[k].add(s); who[k].add((s, w)); per[s][k] += m
    for k, m in sorted(tot.items(), key=lambda x: (x[0] not in given, -x[1])): print(f'| {NAMES[k][0]} | {NAMES[k][1]} | {NAMES[k][2]} | {m:.1f} | {win[k]} | {len(who[k])} | {len(games[k])} |')
    print('all', round(sum(tot.values()), 1), 'given out', round(sum(tot[k] for k in given), 1), 'the rest', round(sum(m for k, m in tot.items() if k not in given), 1), 'circles', round(sum(CIRCLES.values()), 1))
    for s in SEEDS:
        c = CIRCLES.get(s, 0); now = sum(per[s].values()) + c; g = sum(m for k, m in per[s].items() if k in given) + (c if s == '202' else 0); rest = now - g; own = per[s]['deep']
        print(f'| {s} | {now:.1f} | {rest:.1f} | {rest - own:.1f} |', ', '.join(f'{k} {m:.1f}' for k, m in per[s].most_common() if k not in given), '| under 24 by one:', [f'{k} {rest - m:.1f}' for k, m in per[s].most_common() if k not in given and rest - m < 24 <= rest])
    with open(sys.argv[3], 'w', newline='') as f:
        w = csv.writer(f, lineterminator='\n'); w.writerow('seed,player,tick,minutes,column,cause,row'.split(','))
        for s, p, a, m, col, k in sorted(out): w.writerow((s, p, a, round(m, 2), col, NAMES[k][0], NAMES[k][1]))


if __name__ == '__main__': main()
