"""What going up for food would cost (F-25c4ej, slice D, parked until e40c14): a rule replayed over a batch's consoles.

Usage: python3 -I meal_climb_cost.py CONSOLE[.gz] [CONSOLE[.gz] ...]     each a pair's server log of 240 game minutes
Prints, for each form of the rule, the climbs it would begin and their share of play, by console and in all, and what
today's climb "hurt and out of food" took.

How: each player's bag is rebuilt from pickups, meals, cooking and deaths, and set right at every "N of 3 edible" of the
food floor's and every "food in the bag: P points" (slice A's line; the consoles before it have none). Hunger is its last
reading, less a point each 2.9 minutes. The surface is the median height of its hunts and looks. A climb is begun by day, below
ground, in the portal's stages or End: Prepare, not in a fight or a cast; a round trip costs 0.2 minutes a block.
Limits: no climb is credited with the food it brings, and the looking on top is not counted.
"""
import bisect
import collections
import gzip
import re
import statistics
import sys

POINTS = {'beef': 3, 'porkchop': 3, 'mutton': 2, 'rabbit': 3, 'cod': 2, 'salmon': 2, 'bread': 5, 'apple': 4, 'cooked_beef': 8,
          'cooked_porkchop': 8, 'cooked_mutton': 6, 'cooked_chicken': 6, 'cooked_rabbit': 5, 'cooked_cod': 5, 'cooked_salmon': 6,
          'sweet_berries': 2, 'carrot': 3, 'potato': 1, 'baked_potato': 5, 'golden_apple': 4, 'melon_slice': 2, 'golden_carrot': 6}
STAGES = ('Wood', 'Stone', 'Iron', 'Diamond', 'Obsidian', 'Flint', 'Portal', 'End: Prepare')
NAMES = ('Sol', 'Echo', 'Kindred')
HEAD = r'(?:\]: |\((?:Kindred|Minecraft)\) )'
MINUTE, NIGHT, DRAIN = 1200, 12542, 2.9
LOOK = re.compile(r'goal at -?\d+ (-?\d+) .*(?:Hunt |Approach (?:cow|pig|sheep|chicken|rabbit)|Explore .* for (?:logs|animals))')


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


def moments(lines, of, name, surface):
    """(tick, y, a meal left, empty and hungry) at each goal line below; and the ticks of today's climb."""
    out, bag, y, stage, label = [], [], None, '', ''
    below_said, hunger, read, before, today = -1e9, 20, 0, None, 0
    head = re.compile(HEAD + name + r' (.*)')
    for k, line in enumerate(lines):
        m = head.search(line)
        if not m:
            continue
        said, t = m[1], of(k)
        if (q := re.match(r'picked up (\d+) minecraft:(\w+)', said)) and q[2] in POINTS:
            bag += [POINTS[q[2]]] * int(q[1])
        elif said.startswith('native_eat COMPLETED'):
            if bag:
                bag.remove(max(bag))
            hunger, read = min(20, hunger + 4), t
        elif q := re.match(r'native_smelt COMPLETED \[Cook (\d+)', said):
            bag = [8 if i < int(q[1]) and v <= 3 else v for i, v in enumerate(bag)]
        elif said.startswith('died at'):
            bag, hunger, read, y, below_said = [], 20, t, None, -1e9
        if q := re.search(r'health [\d.]+, food (\d+)', said):
            hunger, read = int(q[1]), t
        if q := re.match(r'food in the bag: (\d+) points, (\d+) items', said):
            n = int(q[2])
            bag = [int(q[1]) / n] * n if n else []
        if q := re.match(r'food floor: (\d+) of 3 edible(?:, not offered \(([^)]*)\))?', said):
            while len(bag) > int(q[1]):
                bag.remove(min(bag))
            while len(bag) < int(q[1]):
                bag.append(3)
            if q[2] == 'below ground':
                below_said = t
        if q := re.match(r'goal at -?\d+ (-?\d+) -?\d+: (End: \w+|\w+): ?(.*)', said):
            y, stage, label = int(q[1]), q[2], q[3]
        if y is None:
            continue
        below = y < surface - 3 and (y < surface - 8 or t - below_said <= MINUTE)
        ours = below and t % 24000 < NIGHT and stage in STAGES and not re.search(r'fight back|Cast|cast|obsidian|generator', label)
        points = sum(bag)
        out.append((t, y, ours and 0 < points <= 4, ours and points == 0 and hunger - (t - read) / MINUTE / DRAIN <= 18))
        if before is not None and t - before <= MINUTE and 'hurt and out of food' in label and 'limb' in label:
            today += t - before
        before = t
    return out, today


def main(paths):
    games = {}
    for path in paths:
        lines = (gzip.open if path.endswith('.gz') else open)(path, 'rt', errors='replace').read().split('\n')
        of, end = clock(lines)
        heights = [int(m[1]) for m in map(LOOK.search, lines) if m]
        surface = statistics.median(heights) if heights else 70
        games[path.split('/')[-1].split('.')[0]] = (surface, end, [moments(lines, of, name, surface) for name in NAMES])
    print('meal|empty  every(min)  at most(blocks)'.ljust(42), *(g.rjust(11) for g in games), '   climbs  of play')
    for halves in ((1, 1), (1, 0), (0, 1)):
        for every in (20, 40, 60):
            for deep in (999, 40, 25):
                row, climbs, minutes = [], 0, 0
                for surface, end, players in games.values():
                    cost = 0
                    for seen, _ in players:
                        last = -1e9
                        for t, y, meal, empty in seen:
                            if (meal and halves[0] or empty and halves[1]) and t - last >= every * MINUTE and surface - y <= deep:
                                last, climbs, cost = t, climbs + 1, cost + max(0, surface - y) * 0.2
                    minutes += cost
                    row.append(100 * cost / (3 * end / MINUTE))
                print(f"{'meal' if halves[0] else '-':>5}|{'empty' if halves[1] else '-':5} {every:6} {deep:12}".ljust(42), *(f'{v:10.1f}%' for v in row),
                      f'{climbs:8} {100 * minutes / sum(3 * g[1] / MINUTE for g in games.values()):7.1f}%')
    print("today, climbing hurt and out of food".ljust(42), *(f'{100 * sum(p[1] for p in g[2]) / (3 * g[1]):10.1f}%' for g in games.values()))


if __name__ == '__main__':
    main(sys.argv[1:])
