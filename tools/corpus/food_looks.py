"""Why players short of food go to the Nether so (F-25c4ej, slice E): what the consoles say of each look for food.

Usage: python3 -I food_looks.py CONSOLE.gz [CONSOLE.gz ...]

visits:   each step through the portal from the Overworld with no food held, and why: "never asked" (no floor line "before going"
          in that life), "time" (a look of that life ended "its time up"), "none found", or "other" (broken off by a fight).
headings: looks' headings that ended 0 blocks out, and how many of them pointed past 192 blocks from home (its first goal line).
looks:    how the looks ended, and whether one had set out ("Explore" under the floor's step since the last).
herds:    stops at a herd, those within 200 ticks of each other taken as one meeting; paid: meat picked up in it.
waits:    WAITING lines of the End's Prepare in which a food step gave no task, by where the player stood; three minutes a line.
"""
import bisect
import collections
import gzip
import re
import sys

NAMES = ('Kindred', 'Echo', 'Sol')
MEAT = re.compile(r'picked up \d+ minecraft:(?:cooked_)?(?:beef|porkchop|mutton|chicken|rabbit)\b')
RING, STEP = 192, 28
WAY = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}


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
    return of


def main(paths):
    count = collections.Counter()
    for path in paths:
        lines = gzip.open(path, 'rt', errors='replace').read().split('\n')
        of, seed = clock(lines), path.split('/')[-1].split('.')[0]
        for name in NAMES:
            said = re.compile(r'(?:\]: |\((?:Kindred|Minecraft)\) )(?:F-\S+: )?(WAITING )?' + name + r' (.*)')
            home, ends, asked, out, life, meet, floor = None, [], False, False, 1, None, (0, '')
            for k, line in enumerate(lines):
                m = said.search(line)
                if not m:
                    continue
                t, x = of(k), m[2]
                if g := re.match(r'goal at (-?\d+) (-?\d+) (-?\d+): (.*)', x):
                    home = home or (int(g[1]), int(g[3]))
                    out |= 'Food before going' in g[4] and 'Explore' in g[4]
                if x.startswith('died at'):
                    ends, asked, out, life = [], False, False, life + 1
                if x.startswith('food floor'):
                    floor = (t, x)
                    asked |= 'before going' in x
                if g := re.match(r'food floor: its look (\w+) ended at (-?\d+), (-?\d+), (-?\d+), (\d+) blocks out', x):
                    count['headings'] += 1
                    if g[5] == '0':
                        dx, dz = WAY[g[1]]
                        far = ((int(g[2]) + STEP * dx - home[0]) ** 2 + (int(g[4]) + STEP * dz - home[1]) ** 2) ** .5 > RING
                        count['headings ended 0 out, ' + ('past the ring' if far else 'inside it')] += 1
                if 'its one look for animals ended' in x:
                    end = 'time' if 'its time up' in x else 'none found'
                    count[f"looks ended: {end}, {'had set out' if out else 'never set out'}"] += 1
                    ends.append(end)
                    out = False
                if re.match(r'food stock: \d+ of', x):
                    if meet is None or t - meet[0] > 200:
                        count['herds met'] += 1
                        meet = [t, False]
                    meet[0] = t
                if meet and t - meet[0] <= 200 and MEAT.match(x) and not meet[1]:
                    meet[1] = True
                    count['herds met, meat picked up'] += 1
                if m[1] and 'End: Prepare' in x and re.search(r'(?:HUNT|SEEK_FOOD|food for the)[^;]*: no task', x):
                    g = re.match(r'at (-?\d+), (-?\d+), (-?\d+) tick (\d+)', x)
                    told = floor[1] if int(g[4]) - floor[0] < 200 else ''
                    where = ('night' if 13000 <= int(g[4]) % 24000 <= 23000 or 'night' in told else 'hurt' if '(hurt)' in told
                             else 'the look spent' if 'spent' in told or 'its one look' in told
                             else 'below ground or in a pit' if 'below' in told or 'in a pit' in told or int(g[2]) < 50 else 'other')
                    count['minutes waiting, ' + where] += 3
                if x.startswith('steps through the portal from overworld'):
                    count['visits'] += 1
                    if 'food held none' in x:
                        why = 'never asked' if not asked else 'time' if 'time' in ends else 'none found' if ends else 'other'
                        count['visits, empty'] += 1
                        count['visits, empty: ' + why] += 1
                        count['visits, empty, after a death'] += life > 1
                        print(f'{seed:9} {name:8} minute {t / 1200:3.0f}, life {life}: {why}')
    for what, n in sorted(count.items()):
        print(f'{n:5}  {what}')


if __name__ == '__main__':
    main(sys.argv[1:])
