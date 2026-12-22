"""Long stays: every stretch of 24,000 ticks (20 game minutes) or more in which a player stays inside a box 32 blocks on
a side (about 16 of one point) sideways, at any height, so that one shaft is one place, with no death and no milestone reached. longstays.py <run> <seeds> <out.json>
Position: goal lines, stuck spells, deaths. Steps are weighed by the time to the player's next goal line."""
import json, re, sys
from bisect import bisect_right
from collections import Counter, defaultdict, deque
from pathlib import Path
SPAN, LONG = 32, 24000
LINE = re.compile(r'^\[(\d\d):(\d\d):(\d\d)\] \[[^\]]*\]: (.*)')
GOAL = re.compile(r'^(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
def norm(t):
    t = re.sub(r' \(tried elsewhere[^)]*\)', '', t); t = re.sub(r'-?\d+(, ?-?\d+)*', 'N', t); return t.strip()
def main():
    run, out = Path(sys.argv[1]), []
    for seed in sys.argv[2].split(','):
        F = run / seed; res = json.load(open(F / 'eval-result.json')); names = list(res['players']); total = res['ticksRun']
        raw, marks, day, last = [], [], 0, 0
        for l in open(F / 'console.txt', errors='replace'):
            m = LINE.match(l)
            if not m: continue
            t = int(m[1]) * 3600 + int(m[2]) * 60 + int(m[3])
            if t < last - 43200: day += 86400
            last = t; t += day; k = re.search(r'thinking at tick (\d+)|\(tick (\d+), (?:day|night)|asked again at tick (\d+)', m[4])
            if k: marks.append((t, int(k[1] or k[2] or k[3])))
            raw.append((t, m[4]))
        marks = sorted(set(marks)); best = []
        for a, x in marks:                                   # ticks never run backwards
            if not best or x >= best[-1][1]: best.append((a, x))
        marks = best; times = [a for a, _ in marks]
        def tick(t):
            i = bisect_right(times, t)
            if i == 0: return 0
            if i == len(marks): return min(total, marks[-1][1] + (t - times[-1]) * 52)
            (a, x), (b, y) = marks[i - 1], marks[i]; return x + (y - x) * (t - a) / max(1, b - a)
        spells = defaultdict(list)
        for f in (F / 'replays').glob('*/*/replay.json'):
            d = json.load(open(f)); spells[d['player']].append((d['tick'], d))
        for p in names:
            P = res['players'][p]; pts, goals, latch, tot = [], [], [], 0
            for t, b in raw:
                m = GOAL.match(b)
                if m and m[1] == p: k = tick(t); pts.append((k, int(m[2]), int(m[3]), int(m[4]))); goals.append((k, m[5]))
                m = re.match(p + r' leg still without headway .*? (\d+) ticks latched in all', b)
                if m: k = tick(t); latch.append((k, int(m[1]) - tot)); tot = int(m[1])
            if P.get('legLatchedTicks', 0) > tot and latch: latch.append((total, P['legLatchedTicks'] - tot))
            pts += [(s['tick'], s['x'], s['y'], s['z']) for s in P['stuck']]; pts.sort()
            cuts = sorted([d['tick'] for d in P['deaths']] + list(P['stages'].values()) + [total])
            i0, found = 0, []
            for c in cuts:
                seg = [q for q in pts if q[0] <= c][i0:]; i0 += len(seg)
                if not seg: continue
                seg.append((c, *seg[-1][1:])); todo = [seg]
                while todo:                                      # the longest stay first, then what is left on each side of it
                    seg = todo.pop()
                    if len(seg) < 2 or seg[-1][0] - seg[0][0] < LONG: continue
                    qs = [(deque(), deque()) for _ in range(2)]; s0 = 0; best = (0, 0, 0)
                    for b in range(len(seg)):
                        for ax in (0, 1):
                            mx, mn = qs[ax]; v = seg[b][1 + 2 * ax]
                            while mx and seg[mx[-1]][1 + 2 * ax] <= v: mx.pop()
                            while mn and seg[mn[-1]][1 + 2 * ax] >= v: mn.pop()
                            mx.append(b); mn.append(b)
                        while any(seg[qs[x][0][0]][1 + 2 * x] - seg[qs[x][1][0]][1 + 2 * x] > SPAN for x in (0, 1)):
                            s0 += 1
                            for x in (0, 1):
                                for q in qs[x]:
                                    while q[0] < s0: q.popleft()
                        if seg[b][0] - seg[s0][0] > best[0]: best = (seg[b][0] - seg[s0][0], s0, b)
                    if best[0] < LONG: continue
                    found.append((best, seg)); todo += [seg[:best[1]], seg[best[2] + 1:]]
            for (w, a, b), seg in found:
                x, y = seg[a][0], seg[b][0]; inside = [q for q in seg[a:b + 1]]
                steps, stages = Counter(), Counter()
                import bisect as B
                gi = B.bisect_left([g[0] for g in goals], x)
                for j in range(max(0, gi - 1), len(goals)):
                    if goals[j][0] >= y: break
                    d = min(y, goals[j + 1][0] if j + 1 < len(goals) else y) - max(x, goals[j][0])
                    steps[norm(goals[j][1])] += d
                    st = re.match(r'(End: \w+|Interrupted|\w+)', goals[j][1]); stages[st[1] if st else '?'] += d
                sp = sum(max(0, min(y, s['tick']) - max(x, s['tick'] - 3600)) for s in P['stuck'])
                la = sum(max(0, min(y, k) - max(x, k - n)) for k, n in latch)
                snaps = [d for k, d in sorted(spells[p], key=lambda z: z[0]) if x <= k <= y + 40]
                def kit(d):
                    ids = [e['stack']['id'].split(':')[1] for e in d['inventory'] if e.get('stack', {}).get('id')]
                    return ' '.join(sorted({i for i in ids if re.search('pickaxe|sword|helmet|chestplate|leggings|boots|bucket|shield', i)})) or 'none'
                end = 'death' if any(abs(d['tick'] - y) < 3 for d in P['deaths']) else 'milestone' if any(abs(v - y) < 3 for v in P['stages'].values()) else 'run over' if y >= total - 5 else 'walked off'
                mid = sorted(inside)[len(inside) // 2]
                ys = sorted(q[2] for q in inside); n19 = [m for g in goals if x <= g[0] <= y for m in re.findall(r'\((\d+)/\d+\)', g[1])]
                out.append(dict(height=[ys[0], ys[-1]], counts=[n19[0], n19[-1]] if n19 else None, seed=seed, player=p, start=round(x), end=round(y), minutes=round(w / 1200, 1), at=[sorted(q[k] for q in inside)[len(inside) // 2] for k in (1, 2, 3)],
                                stages=[(k, round(v / w, 2)) for k, v in stages.most_common(3)], steps=[(k[:150], round(v / w, 2)) for k, v in steps.most_common(12)],
                                spellMinutes=round(sp / 1200, 1), latchedMinutes=round(la / 1200, 1), kit=kit(snaps[len(snaps) // 2]) if snaps else 'no snapshot', food=[d['food'] for d in snaps][:12], ended=end))
        stuck = sum(3 * len(q['stuck']) + q.get('legLatchedTicks', 0) / 1200 for q in res['players'].values())
        mine = [r for r in out if r['seed'] == seed]
        print(seed, 'official stuck %.1f min' % stuck, '| long stays', len(mine), '%.0f min' % sum(r['minutes'] for r in mine), '| official stuck inside them %.1f' % sum(r['spellMinutes'] + r['latchedMinutes'] for r in mine))
    json.dump(out, open(sys.argv[3], 'w'), indent=1)
    for r in sorted(out, key=lambda r: -r['minutes']):
        print(r['seed'], r['player'], '%d-%d' % (r['start'], r['end']), '%.0f min' % r['minutes'], r['at'], 'y', r['height'], 'n', r['counts'], r['stages'][:2], 'spell %.0f latch %.0f' % (r['spellMinutes'], r['latchedMinutes']), r['ended'], '|', r['kit'], '|', '; '.join('%d%% %s' % (100 * v, k[:75]) for k, v in r['steps'][:3]))
main()
