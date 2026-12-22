"""Of the digs down that came to their portal's level, how many got the player in, and how long it took (REFACTOR's definition,
for F-25c6k18). digin.py <run dir> <seeds,comma>
At the level: "dig down to the portal: from Y a to Y b, ended at the portal's level", or "ended in the portal" (in, at 0).
In: the player's next step through a portal from the Overworld, before a new dig begins, its death or the run's end.
Ticks are read between the console lines that carry one, so they are close, not exact."""
import json, re, statistics, sys
from bisect import bisect_right
from collections import Counter
from pathlib import Path
def read(F):
    res = json.load(open(F / 'eval-result.json')); names = list(res['players']); L, marks, day, last = [], [], 0, 0
    for raw in open(F / 'console.txt', errors='replace'):
        m = re.match(r'\[(\d\d):(\d\d):(\d\d)\] \[[^\]]*\]: (.*)', raw)
        if not m: continue
        t = int(m[1]) * 3600 + int(m[2]) * 60 + int(m[3])
        if t < last - 43200: day += 86400
        last = t; k = re.search(r'thinking at tick (\d+)|\(tick (\d+), (?:day|night)|asked again at tick (\d+)', m[4])
        if k:
            v = int(k[1] or k[2] or k[3])
            if not marks or v >= marks[-1][1]: marks.append((t + day, v))
        L.append((t + day, m[4]))
    T = [a for a, _ in marks]
    def tick(t):
        i = bisect_right(T, t)
        if i == 0: return 0
        if i == len(marks): return min(res['ticksRun'], marks[-1][1] + (t - T[-1]) * 100)
        (a, x), (b, y) = marks[i - 1], marks[i]; return x + (y - x) * (t - a) / max(1, b - a)
    out = []
    for p in names:
        open_ = None
        def close(how, t):
            nonlocal open_
            if open_: out.append((F.name, p, open_[1], how, round(tick(t) - tick(open_[0])), open_[2])); open_ = None
        for t, b in L:
            if not b.startswith(p + ' '): continue
            if 'dig down to the portal: begun at' in b: close('a new dig begun', t)
            m = re.search(r'dig down to the portal: from Y (\S+) to Y (\S+), ended (at the portal\'s level|in the portal)', b)
            if m:
                close('a new dig ended', t)
                open_ = [t, 'Y %s to %s' % (m[1], m[2]), False]
                if m[3] == 'in the portal': close('IN', t)
            if 'make a way into the portal: spent' in b and open_: open_[2] = True
            if re.search(r'steps through the portal from overworld', b): close('IN', t)
            if re.match(re.escape(p) + ' died at ', b): close('died', t)
        close('the run ended', L[-1][0])
    return out
if __name__ == '__main__':
    R = [r for s in sys.argv[2].split(',') for r in read(Path(sys.argv[1]) / s)]
    for r in R: print('  %s %s, dug %s: %s after about %d ticks%s' % (r[0], r[1], r[2], r[3], r[4], '; its ways in spent' if r[5] else ''))
    i = sorted(r[4] for r in R if r[3] == 'IN'); n = Counter(r[3] for r in R)
    print('digs at the level %d; got in %d; ticks to get in: median %s, longest %s; not in: %s' % (len(R), len(i), statistics.median(i) if i else '-', i[-1] if i else '-', {k: v for k, v in n.items() if k != 'IN'} or 'none'))
