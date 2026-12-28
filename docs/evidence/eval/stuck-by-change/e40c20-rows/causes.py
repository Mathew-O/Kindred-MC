"""e40c20's stuck minutes by cause and row, the 24 players that are not the six long stays: causes.py PARTS.json ROWS.csv
PARTS.json is ../e40c19-rows/parts.py's. Each window was read and has its cause in W, by seed, player and first tick; the holds for food at the portal are told apart by
night and height (NIGHT.json, by night.py). U: the stays the stuck clock doesn't count, from tools/eval/unclocked_stays.py -v. The near circles, 1.9 minutes, are left out."""
import collections, csv, json, sys

NAMES = dict(
    deep=('held for food at its portal, by night, deep', 'F-25c4ea5', 'owner'),
    shallow=('held for food at its portal, near the surface or by day', '', ''),
    wall=('behind its own blocks, badly hurt, held by mobs it does not see', '', ''),
    rest=('rests hurt behind its wall by night, too hungry to heal', 'F-25c6k49', 'rests'),
    turns=('two steps of its own that undo each other on the spot', 'F-25c4hr', 'coming'),
    pool=('up for air and down again on its way under water', 'F-25c4eo7', 'coming'),
    known=('to and fro over its own lit portal, a way of its own near', 'F-25c6k50', 'coming'),
    nostep=('no step in its plan: lava or a drop beside it, or night', 'F-25c4fp', 'in, left it'),
    hungry=('badly hurt, nothing to eat, no pickaxe: looks for food', '', ''),
    fort=('round and round for a fortress or its blazes', 'F-25c6v', 'in, left it'),
    climb=('climbs up from deep to look for animals', '', ''),
    mine=('branch mines and ore', '', 'honest'),
    lava=('lava, water or obsidian for its portal', '', ''),
    wood=('looks for wood on top', '', ''),
    across=('in the Nether, no way back to its portal', '', ''),
    hoglin=("waits out of a hoglin's reach", '', ''),
    team=("waits for the team's portal", '', ''),
    way=('on its way to its portal, or away from a place, slowly', '', ''))
W = {('101', 'Echo'): {181000: 'wood', 184801: 'way', 194500: 'wood', 198294: 'way'}, ('101', 'Kindred'): {221544: 'way'},
     ('202', 'Echo'): {71460: 'climb', 135240: 'climb', 271780: 'wall', 275624: 'wall'}, ('202', 'Kindred'): {47640: 'mine', 159420: 'fort'},
     ('202', 'Sol'): {47020: 'lava', 178480: 'hoglin'}, ('20261030', 'Echo'): {110700: 'way', 114425: 'way'}, ('20261030', 'Kindred'): {148020: 'climb'},
     ('20261030', 'Sol'): {171300: 'climb', 175540: 'climb'}, ('303', 'Echo'): {27220: 'mine', 132440: 'known', 136175: 'known', 145220: 'known', 148954: 'known'},
     ('303', 'Sol'): {49880: 'lava', 270100: 'fort', 273700: 'fort'}, ('31102026', 'Kindred'): {124920: 'climb', 222600: 'wood'},
     ('404', 'Kindred'): {2120: 'wood', 111060: 'lava', 116020: 'lava', 170400: 'climb', 254120: 'way', 257871: 'way'},
     ('404', 'Sol'): {20900: 'team', 39300: 'team', 219360: 'wall', 223098: 'wall'}, ('505', 'Kindred'): {85780: 'fort', 274200: 'nostep', 277984: 'nostep'},
     ('606', 'Echo'): {25620: 'mine', 40540: 'mine', 214900: 'known', 218676: 'known', 222256: 'known', 225835: 'known', 229414: 'known', 232994: 'known', 236574: 'known',
                       269220: 'wall', 273017: 'wall'},
     ('606', 'Kindred'): {141700: 'pool', 145459: 'pool', 156680: 'pool', 160441: 'pool'}, ('707', 'Kindred'): {80520: 'fort', 251020: 'turns', 254980: 'turns'},
     ('707', 'Echo'): {108500: 'nostep', 112240: 'nostep', 115851: 'nostep', 253820: 'nostep'}, ('707', 'Sol'): {22820: 'mine'}, ('8675309', 'Echo'): {53060: 'hoglin'},
     ('8675309', 'Sol'): {58340: 'mine', 131080: 'across', 134886: 'across', 138748: 'across', 283380: 'nostep', 287244: 'nostep'}}
U = [('404', 'Sol', 182021, 29.3, 'wall'), ('505', 'Sol', 160212, 15.1, 'turns'), ('606', 'Kindred', 129991, 14.9, 'pool'), ('606', 'Kindred', 235697, 6.1, 'turns'),
     ('8675309', 'Sol', 276342, 5.1, 'rest'), ('8675309', 'Sol', 255781, 4.0, 'rest')]
SIX = {('31102026', 'Sol'): 170.5, ('8675309', 'Kindred'): 165.0, ('404', 'Echo'): 102.0, ('505', 'Echo'): 86.8, ('101', 'Sol'): 81.8, ('303', 'Kindred'): 59.1}
CIRCLES = {'101': .2, '202': .2, '20261030': .1, '303': 0, '31102026': 0, '404': 0, '505': .1, '606': .2, '707': .7, '8675309': .3}
SEEDS = '101 202 20261030 303 31102026 404 505 606 707 8675309'.split()


def rows(parts, night):
    out = []
    for o in parts:
        who = (o['seed'], o['who'])
        if who in SIX or o['m'] <= 0:
            continue
        a = int(o['a'])
        k = W.get(who, {}).get(a)
        if k is None and 'Look for food before going throu' in o['top'][0][0]:
            k = 'deep' if night[f"{o['seed']} {o['who']} {a}"] >= .5 and o['pos'][1] <= 50 else 'shallow'
        if k is None and who == ('707', 'Echo'):
            k = 'hungry'
        if k is None:
            raise SystemExit(f'no cause for {who} {a} {o["m"]} {o["top"][:1]}')
        out.append((*who, a, o['m'], 'official or missed', k))
    return out + [(s, w, a, m, 'clock not running', k) for s, w, a, m, k in U]


def main():
    out = rows(json.load(open(sys.argv[1])), json.load(open(sys.argv[2])))
    tot, win, games, who, per = collections.Counter(), collections.Counter(), collections.defaultdict(set), collections.defaultdict(set), collections.defaultdict(collections.Counter)
    for s, w, a, m, _, k in out:
        tot[k] += m; win[k] += 1; games[k].add(s); who[k].add((s, w)); per[s][k] += m
    for k, m in tot.most_common():
        print(f'| {NAMES[k][0]} | {NAMES[k][1]} | {NAMES[k][2]} | {m:.1f} | {win[k]} | {len(who[k])} | {len(games[k])} |')
    print('all', round(sum(tot.values()), 1))
    coming, owner = {k for k in tot if NAMES[k][2] == 'coming'}, {k for k in tot if NAMES[k][2] == 'owner'}
    # A wall held by mobs unseen: F-25c4hx for one with no pickaxe (606 Echo), F-25c4ib's second act for 404 Sol, past its first ten minutes at the place.
    extra = {'606': per['606']['wall'], '404': per['404']['wall'] - 10}
    six = collections.Counter()
    for (s, _), m in SIX.items():
        six[s] += m
    table = {}
    for s in SEEDS:
        rest = sum(per[s].values()) + CIRCLES[s]
        c, o = sum(per[s][k] for k in coming) + extra.get(s, 0), sum(per[s][k] for k in owner)
        table[s] = [rest + six[s], rest, rest - c, rest - c / 2, rest - c / 2 + six[s] / 2, rest - c - o, rest - (c + o) / 2, rest - (c + o) / 2 + six[s] / 2]
    heads = ['now', 'without the six', 'coming wholly', 'coming half, six out', 'coming half, six half', '+owner wholly', '+owner half, six out', '+owner half, six half']
    print('seed |', ' | '.join(heads))
    for s, v in table.items():
        print(s, '|', ' | '.join(f'{x:.1f}' for x in v), '|', ', '.join(f'{NAMES[k][0][:26]} {m:.1f}' for k, m in per[s].most_common(3)))
    print('mean |', ' | '.join(f'{sum(v[i] for v in table.values()) / 10:.1f}' for i in range(8)))
    print('under 24 |', ' | '.join(str(sum(v[i] < 24 for v in table.values())) for i in range(8)))
    with open(sys.argv[3], 'w', newline='') as f:
        w = csv.writer(f); w.writerow('seed,player,tick,minutes,column,cause,row'.split(','))
        for s, p, a, m, col, k in sorted(out):
            w.writerow((s, p, a, round(m, 2), col, NAMES[k][0], NAMES[k][1]))


if __name__ == '__main__':
    main()
