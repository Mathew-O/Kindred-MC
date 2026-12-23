"""Players hungry in the Nether with nothing to eat (F-25c4eq): each visit's food, and what a turn-back rule would take.

Usage: python3 -I nether_hunger.py CONSOLE.gz [CONSOLE.gz ...]     server logs named ...-SEED-console...

How: a visit runs from "steps through the portal from overworld" to the way back, a death or the end. That line gives the
hunger and the bag; pickups and meals carry the bag on. Hunger between two readings with no rise is a straight line, else
its last reading less a point each 2.9 minutes. Distance home is from where it came out. "Bar" is hunger, "bag" the food
points carried. Time after a rule's line is Nether time it would give up; nothing is credited for what comes of going home.
"""
import bisect
import collections
import gzip
import math
import re
import sys

POINTS = {'beef': 3, 'porkchop': 3, 'mutton': 2, 'chicken': 2, 'rabbit': 3, 'cod': 2, 'salmon': 2, 'bread': 5, 'apple': 4, 'cooked_beef': 8,
          'cooked_porkchop': 8, 'cooked_mutton': 6, 'cooked_chicken': 6, 'cooked_rabbit': 5, 'cooked_cod': 5, 'cooked_salmon': 6,
          'sweet_berries': 2, 'carrot': 3, 'potato': 1, 'baked_potato': 5, 'golden_apple': 4, 'melon_slice': 2, 'golden_carrot': 6}
MINUTE, DRAIN = 1200, 2.9
LINE = re.compile(r'(?:\]: |\((?:Kindred|Minecraft)\) )(Sol|Echo|Kindred) (.*)')
CROSS = re.compile(r'steps through the portal from (\w+): food (\d+), saturation [\d.]+, food held (.*?) \(F-')


def clock(lines):
    at, tick = [], []
    for k, line in enumerate(lines):
        m = re.search(r'(?:asked again at tick|\(tick) (\d+)', line)
        if m and (not tick or int(m[1]) >= tick[-1]):
            at.append(k)
            tick.append(int(m[1]))

    def of(k):
        j = bisect.bisect_right(at, k) - 1
        if j < 0:
            return 0
        if j + 1 < len(at) and at[j + 1] > at[j]:
            return tick[j] + (tick[j + 1] - tick[j]) * (k - at[j]) / (at[j + 1] - at[j])
        return tick[j]
    return of, tick[-1]


def visits(path):
    lines = gzip.open(path, 'rt', errors='replace').read().split('\n')
    of, end = clock(lines)
    seed, open_, out, count = re.search(r'-(\d+)-console', path)[1], {}, [], collections.Counter()
    for k, line in enumerate(lines):
        m = LINE.search(line)
        if not m:
            continue
        who, said, t = m[1], m[2], of(k)
        if q := CROSS.match(said):
            if q[1] == 'overworld':
                if who in open_:
                    open_.pop(who).update(end='unlogged', t1=t)
                count[who] += 1
                bag = [POINTS.get(x.strip().replace(' ', '_'), 2) for n, x in re.findall(r'(\d+) ([a-z ]+)', q[3]) for _ in range(int(n))]
                v = open_[who] = dict(seed=seed, who=who, n=count[who], t0=t, bar0=int(q[2]), bags=[(t, sum(bag))], bag=bag, bars=[(t, int(q[2]))],
                                      at=[], fort=False)
                out.append(v)
            elif who in open_:
                v = open_.pop(who)
                v['bars'].append((t, int(q[2])))
                v.update(end='home', t1=t)
            continue
        if who not in open_:
            continue
        v = open_[who]
        if (q := re.match(r'picked up (\d+) minecraft:(\w+)', said)) and q[2] in POINTS:
            v['bag'] += [POINTS[q[2]]] * int(q[1])
            v['bags'].append((t, sum(v['bag'])))
        elif said.startswith('native_eat COMPLETED') and v['bag']:
            eaten = max(v['bag'])
            v['bag'].remove(eaten)
            v['bars'].append((t, min(20, max(0, v['bars'][-1][1] - (t - v['bars'][-1][0]) / MINUTE / DRAIN) + eaten)))
            v['bags'].append((t, sum(v['bag'])))
        elif said.startswith('died at'):
            q = re.search(r'hunger (\d+)', said)
            if q:
                v['bars'].append((t, int(q[1])))
            q = re.search(r'died at [^:]*: (.*?) \(', said)
            open_.pop(who).update(end='died: ' + (q[1] if q else '?'), t1=t)
            continue
        if q := re.search(r'(?:health [\d.]+|\([\d.]+ health), food (\d+)', said):
            v['bars'].append((t, int(q[1])))
        if q := re.match(r'goal at (-?\d+) (-?\d+) (-?\d+): (.*)', said):
            v['at'].append((t, (int(q[1]), int(q[2]), int(q[3])), q[4]))
        v['fort'] |= 'ortress at' in said or 'A Terrible Fortress' in said
    for v in open_.values():
        v.update(end='run ended', t1=end)
    for v in out:  # The first goal lines after a crossing can still carry the Overworld's place: drop what is before the jump.
        cut = 0
        for i in range(1, len(v['at'])):
            if v['at'][i][0] - v['t0'] > 600:
                break
            if math.dist(v['at'][i - 1][1], v['at'][i][1]) > 30:
                cut = i
        v['at'] = v['at'][cut:]
    return out, end


def bar(v, t):
    i = max(j for j, (a, _) in enumerate(v['bars']) if a <= t)
    a, h = v['bars'][i]
    if i + 1 < len(v['bars']) and v['bars'][i + 1][1] <= h and v['bars'][i + 1][0] > a:
        b, g = v['bars'][i + 1]
        return h + (g - h) * (t - a) / (b - a)
    return max(0, h - (t - a) / MINUTE / DRAIN)


def bag(v, t):
    return [p for a, p in v['bags'] if a <= t][-1]


def far(v, t):
    seen = [p for a, p, _ in v['at'] if a <= t] or [p for _, p, _ in v['at'][:1]]
    return math.dist(v['at'][0][1], seen[-1]) if seen else 0


def hit(v, rule):
    t = v['t0']
    while t < v['t1']:
        if rule(bar(v, t), bag(v, t), far(v, t)):
            return t
        t += 60
    return v['t1'] if rule(bar(v, v['t1']), bag(v, v['t1']), far(v, v['t1'])) else None


def main(paths):
    games = [visits(p) for p in paths]
    every, play = [v for g, _ in games for v in g], sum(3 * end for _, end in games) / MINUTE
    empty = [v for v in every if v['bags'][0][1] == 0]
    print(f"came in with an empty bag: {len(empty)} of {len(every)} visits")
    print(f"{sum(v['t1'] - v['t0'] for v in every) / MINUTE:.0f} of {play:.0f} minutes of play in the Nether; came in with bar and bag 12 or less together: {sum(v['bar0'] + v['bags'][0][1] <= 12 for v in every)}; "
          f"with an empty bag and 6 or less: {sum(v['bar0'] <= 6 for v in empty)}")
    search = [v for v in every if v['at'] and 'ortress' in v['at'][0][2] and v['bags'][0][1] <= 6]
    print(f"came in looking for a fortress with 6 points or less in the bag: {len(search)}, their bar {sorted(v['bar0'] for v in search)}")
    print('\nempty bag, bar 6 or less:')
    for v in every:
        t = hit(v, lambda h, b, d: b <= 0 and h <= 6)
        if t is not None:
            print(f"  {v['seed']:>9} {v['who']:<7} #{v['n']}  in with {v['bar0']:>2} + {v['bags'][0][1]:>2}  visit {(v['t1'] - v['t0']) / MINUTE:5.1f}  so from {(t - v['t0']) / MINUTE:5.1f}"
                  f"  for {(v['t1'] - t) / MINUTE:5.1f} min  ends at {bar(v, v['t1']):2.0f}  fortress {'yes' if v['fort'] else 'no '}  {v['end']}")
    print('\nrule'.ljust(43) + 'visits  at once  minutes given up  of play  died after')
    rules = [('bag empty, bar <= 6', lambda h, b, d: b <= 0 and h <= 6)]
    rules += [(f'bar + bag <= {k} + 0.025 a block home', lambda h, b, d, k=k: h + b <= k + 0.025 * d) for k in (6, 8, 10, 12)]
    for name, rule in rules:
        r = [(v, t) for v in every if (t := hit(v, rule)) is not None]
        lost = sum(v['t1'] - t for v, t in r) / MINUTE
        print(f"{name:42}{len(r):6}{sum(t - v['t0'] <= 60 for v, t in r):9}{lost:18.0f}{100 * lost / play:8.1f}%{sum(v['end'].startswith('died') for v, _ in r):12}")
    print('\nafter a visit      had an hour left  back in the Nether within it')
    for kind in ('died', 'home'):
        had = back = 0
        for g, end in games:
            for v in g:
                if v['end'].startswith(kind) and end - v['t1'] >= 60 * MINUTE:
                    nxt = [x['t0'] for x in g if x['who'] == v['who'] and x['t0'] > v['t1']]
                    had, back = had + 1, back + bool(nxt and nxt[0] - v['t1'] <= 60 * MINUTE)
        print(f'{kind:19}{had:16}{back:12}')


if __name__ == '__main__':
    main(sys.argv[1:])
