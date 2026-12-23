"""Share of play with no food in the bag (F-25c4ej's live bar), two ways, by player and in all.

Usage: python3 -I food_share.py CONSOLE.gz [CONSOLE.gz ...]

near:    ticks between two readings of the food at most 60 apart, the first of them none, over all of play. How e40c12's 23.2%
         was measured. A LOWER BOUND: time with no reading close by counts as fed. It moves with how often the line is
         said, so it does not compare two builds that say it at different times.
carried: each reading holds until the next, a food picked up, or a death (a new life has none), over all of play. The first
         reading holds from the start. What to compare builds by.
read:    how much of play lies between two readings at most 60 apart: what `near` can see at all.

A reading is "food floor: N of 3 edible", and "food in the bag: P points, N items" where a build says it (F-25c4ej slice A on);
--floor leaves the second out, to read a build that has it as one that has not.
"""
import bisect
import gzip
import re
import sys

NAMES = ('Sol', 'Echo', 'Kindred')
FOOD = re.compile(r'picked up \d+ minecraft:(?:cooked_)?(?:beef|porkchop|mutton|chicken|rabbit|cod|salmon|bread|apple|carrot|potato|baked_potato|golden_apple|golden_carrot|sweet_berries|melon_slice)\b')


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


def shares(path, floor_only=False):
    lines = gzip.open(path, 'rt', errors='replace').read().split('\n')
    of, end = clock(lines)
    out = {}
    for name in NAMES:
        said = re.compile(r'(?:\]: |\((?:Kindred|Minecraft)\) )' + name + r' (.*)')
        readings, events = [], []
        for k, line in enumerate(lines):
            m = said.search(line)
            if not m:
                continue
            if q := re.match(r'food floor: (\d+) of 3 edible', m[1]):
                readings.append((of(k), int(q[1])))
                events.append(readings[-1])
            elif not floor_only and (q := re.match(r'food in the bag: \d+ points, (\d+) items', m[1])):
                readings.append((of(k), int(q[1])))
                events.append(readings[-1])
            elif FOOD.match(m[1]):
                events.append((of(k), 1))
            elif m[1].startswith('died at'):
                events.append((of(k), 0))
        near = sum(b - a for (a, n), (b, _) in zip(readings, readings[1:]) if n == 0 and b - a <= 60)
        read = sum(b - a for (a, _), (b, _) in zip(readings, readings[1:]) if b - a <= 60)
        events = [(0, events[0][1])] + events + [(end, 0)] if events else []
        carried = sum(b - a for (a, n), (b, _) in zip(events, events[1:]) if n == 0)
        out[name] = (near, carried, read, end)
    return out


def main(args):
    floor_only = '--floor' in args
    total = [0, 0, 0, 0]
    print(f"{'console':44}{'player':9}{'near':>7}{'carried':>9}{'read':>7}")
    for path in (a for a in args if a != '--floor'):
        for name, row in shares(path, floor_only).items():
            total = [x + y for x, y in zip(total, row)]
            print(f"{path.split('/')[-1][:42]:44}{name:9}" + ''.join(f'{100 * v / row[3]:{w}.0f}%' for v, w in zip(row, (6, 8, 6))))
    print(f"{'all':53}" + ''.join(f'{100 * v / total[3]:{w}.1f}%' for v, w in zip(total, (6, 8, 6))))


if __name__ == '__main__':
    main(sys.argv[1:])
