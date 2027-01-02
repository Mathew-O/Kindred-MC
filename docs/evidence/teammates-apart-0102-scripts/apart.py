import glob, re, math, collections, statistics
G = re.compile(r'^\[(\d\d):(\d\d):(\d\d)\] \[Server thread/INFO\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)$')
share = collections.defaultdict(lambda: collections.Counter()); med = collections.defaultdict(list); starts = []; firstfar = []; dirs = collections.Counter()
hand = collections.Counter(); near_chat = 0; meets = []
for f in sorted(glob.glob('*/*/latest.log')):
    pos = {}; last = None; t0 = None; prev = -1; day = 0; spell = 0; first64 = None
    for line in open(f, errors='replace'):
        m = G.match(line.rstrip('\n'))
        if not m:
            h = re.search(r': (\w+) (handed|gave|has handed|handed over)\b', line)
            if h: hand[h[2]] += 1
            continue
        t = int(m[1])*3600 + int(m[2])*60 + int(m[3]) + day
        if t < prev - 3600: day += 86400; t += 86400
        who = m[4]; p = (int(m[5]), int(m[6]), int(m[7])); text = m[8]
        parts = text.split(':'); stage = parts[0] if parts[0] != 'End' else 'End: ' + parts[1].strip()
        if t0 is None: t0 = t
        d = re.search(r'Explore (north|south|east|west) for logs', text)
        if d and who not in pos: dirs[(who, d[1])] += 1
        if prev >= 0 and t > prev:
            live = {n: v for n, v in pos.items() if prev - v[0] <= 30}
            if len(live) >= 2:
                for n, (_, q, st) in live.items():
                    others = [math.dist(q, o[1]) for k, o in live.items() if k != n and (('Nether' in o[2]) == ('Nether' in st))]
                    w = t - prev if t - prev < 5 else 1
                    c = share[st]; c['all'] += w
                    if others:
                        md = min(others); med[st].append(md)
                        if md <= 16: c['16'] += w
                        if md <= 32: c['32'] += w
                    else: med[st].append(float('inf'))
                if first64 is None and all(math.dist(a[1], b[1]) > 64 for i, a in enumerate(live.values()) for j, b in enumerate(live.values()) if i < j) and len(live) == 3: first64 = t - t0
        pos[who] = (t, p, stage); prev = t
        if len(starts) < 99 and len(pos) == 3 and t - t0 < 3 and f not in [s[0] for s in starts]:
            q = [v[1] for v in pos.values()]; starts.append((f, round(max(math.dist(a, b) for a in q for b in q))))
    firstfar.append(first64)
print('start spread', [s[1] for s in starts]); print('first time all 64 apart, s', firstfar); print('first log heading', dict(dirs))
T = collections.Counter()
order = sorted(share, key=lambda s: -share[s]['all'])
for s in order:
    c = share[s]; T.update(c)
    if c['all'] > 600: print(f"{s:16} {c['all']/3600:6.1f} player-h  within16 {100*c['16']/c['all']:5.1f}%  within32 {100*c['32']/c['all']:5.1f}%  median {statistics.median(med[s]):.0f}")
print('ALL', round(T['all']/3600,1), 'player-h', round(100*T['16']/T['all'],1), round(100*T['32']/T['all'],1))
print('handover words', dict(hand))
