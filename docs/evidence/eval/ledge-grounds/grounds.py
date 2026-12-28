# F-25c6i34: the places of the recorded blaze fights at a ledge, with the ground of the nearest kept replay round them, for NativeLedgeProbeGameTests.
# python3 -I grounds.py LEDGE.json GAMES ENC OUT.json ; LEDGE.json is ledge.py's, GAMES/<arm>/... holds the games with their replays, ENC the fights' records unpacked.
import glob, json, sys
ledge, games, enc, out = sys.argv[1:]
reps = {}
for p in glob.glob(f'{games}/c1*/*/*/replays/world/*/replay.json'):
    a = p[len(games) + 1:].split('/'); d = json.load(open(p))
    reps.setdefault(a[1], []).append((a[0], d['dimension'], d['origin'], d['size'], d['tick'], p.replace('.json', '.snbt')))
kept = []
for g, s, st, pid, *_ in sorted(json.load(open(ledge))):
    f = [x for x in glob.glob(f'{enc}/{g}-{s}/{pid}/*.jsonl') if json.loads(open(x).readline())['start'] == st][0]
    ticks = [x for x in map(json.loads, list(open(f))[1:]) if x['seen'] and x['seen'][0].get('dx') is not None]
    back = [x for x in ticks if x['seen'][0]['visible'] and x['self']['onGround'] and (x['decision'].startswith('back from the edge') or x['decision'] == 'unsafe')]
    looks = []
    for n, x in [('mid', ticks[len(ticks) // 2])] + [(f'b{i + 1}', back[i]) for i in range(9, len(back), 10)][:12]:
        m, b = x['self'], x['seen'][0]
        looks.append([n, m['x'], m['y'], m['z'], m['x'] + b['dx'], m['y'] + b['dy'], m['z'] + b['dz'], m['health']])
    best = None
    for gg, dim, o, z, t, p in reps.get(s, []):
        inside = lambda q: all(o[i] + 1 <= q[i] < o[i] + z[i] - 1 for i in range(3))
        if 'nether' in dim and inside(looks[0][1:4]) and inside(looks[0][4:7]):
            k = abs(t - st) + (0 if gg == g else 10 ** 7)  # Another game's ground of that seed only where its own has none.
            if best is None or k < best[0]: best = (k, o, z, p)
    if best: kept.append(dict(name=f'{g}-{s}-{st}', origin=best[1], size=best[2], file=best[3], looks=looks))
json.dump(kept, open(out, 'w'))
print(len(kept), 'grounds')
