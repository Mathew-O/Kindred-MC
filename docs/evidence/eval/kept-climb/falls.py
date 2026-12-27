"""F-35c3a: the falls after a kept climb that ended "no higher in 600 ticks", read from whole games' consoles.

python3 -I falls.py batch-*-console.txt.gz

For each such end: how far over its pit it stood, how far down it was within 600 ticks and up within 1,500, whether what followed went down
into the pit (a: only such a way would be shut), and each climb begun again with a walk to the portal really under way (b: that walk would end).
The pit is worked out from the climbs' own lines, by KeptClimb's rule with (a) in it. Ticks come from the "asked again at tick" lines, to
about 100.
"""
import bisect, collections, gzip, re, statistics, sys

WHO = '(Echo|Sol|Kindred)'
MOST, SAME, NO_JUMP, OVER = 24, 4, 1200, 3


def read(path):
    anchors, events, day, before = collections.defaultdict(list), collections.defaultdict(list), 0, None
    for n, l in enumerate(gzip.open(path, 'rt', errors='replace'), 1):
        m = re.match(r'\[(\d\d):(\d\d):(\d\d)\]', l)
        if not m: continue
        t = int(m[1]) * 3600 + int(m[2]) * 60 + int(m[3]) + day
        if before is not None and t < before - 40000: day += 86400; t += 86400
        before = t
        if m := re.search(r'asked again at tick (\d+)', l): anchors[t].append(int(m[1]))
        if m := re.search(r"F-35c3: " + WHO + r"(?:'s)? (keeps to its climb out from|climb out ends at) (-?\d+), (-?\d+), (-?\d+)[:,] (.*)", l):
            events[m[1]].append((n, t, 'begin' if m[2][0] == 'k' else 'end', tuple(map(int, m.group(3, 4, 5))), m[6].strip()))
        elif m := re.search(r'\]: ' + WHO + r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)', l):
            events[m[1]].append((n, t, 'goal', tuple(map(int, m.group(2, 3, 4))), m[5].strip()))
        elif m := re.search(r'\]: ' + WHO + r' native_goto (COMPLETED|BLOCKED|FAILED|CANCELLED)', l):
            events[m[1]].append((n, t, 'walked', None, ''))
    at = sorted(anchors)
    mean = [statistics.mean(anchors[x]) for x in at]
    def tick(t):
        i = bisect.bisect_left(at, t)
        if i < len(at) and at[i] == t or i == 0: return mean[i]
        if i == len(at): return mean[-1]
        return mean[i - 1] + (mean[i] - mean[i - 1]) * (t - at[i - 1]) / (at[i] - at[i - 1])
    return events, tick


ends = falls = shut = 0
for path in sys.argv[1:]:
    events, tick = read(path)
    for who, seen in events.items():
        pit, got, ended = None, False, -1e9
        for j, (n, t, kind, at, text) in enumerate(seen):
            now = tick(t)
            if kind == 'begin':
                if text.startswith('for 3 '):
                    out = pit and got and now - ended < NO_JUMP and at[1] > pit[1] + 1
                    if not out or abs(at[0] - pit[0]) > MOST or abs(at[2] - pit[2]) > MOST: pit = at
                for x in reversed(seen[max(0, j - 60):j]):
                    if x[2] == 'walked' or x[2] == 'goal' and 'Climb' in x[4]: break
                    if x[2] == 'goal' and re.search(r'Walk to the portal|walk on', x[4]):
                        if x[3] != at: print(path, who, n, 'b: begun again at', at, 'with a walk under way from', x[3])
                        break
            elif kind == 'end':
                if 'left alone' in text: got, ended = False, now; continue
                time_out, over = text.startswith('no higher'), at[1] - pit[1] if pit else 0
                got, ended = text.startswith(('up there', 'out in')) or time_out and over >= OVER, now
                if not time_out: continue
                ends += 1
                after = [(tick(x[1]) - now, x[3]) for x in seen[j + 1:j + 1500] if x[2] == 'goal' and tick(x[1]) - now <= 1500]
                down = at[1] - min([p[1] for d, p in after if d <= 600] or [at[1]])
                up = max([p[1] for d, p in after] or [at[1]]) - at[1]
                into = pit and any(p[1] <= pit[1] + 1 and abs(p[0] - pit[0]) <= SAME and abs(p[2] - pit[2]) <= SAME for d, p in after)
                stops = over >= OVER and into
                falls += down >= 3; shut += bool(stops)
                if down >= 3 or stops: print(path, who, n, 'at', at, 'pit', pit, 'over it', over, 'down', down, 'up', up, 'a: shut' if stops else 'a: no')
print(ends, 'time-outs,', falls, 'down three or more after,', shut, 'ways (a) would have shut')
