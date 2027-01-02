#!/usr/bin/env python3
"""What would count against F-25c4iq, read from finished games' consoles: each walk back to lost armor, and how it ended.

    python3 walks.py CONSOLE [CONSOLE ...]        (plain or .gz)

A walk begins at "F-25c4iq: WHO sets out from". It ends at the first of: armor picked up; "lets go of"; the player's death; the console's end.
Counted against the rule, by its page: two deaths or more going back for one kit; deaths on the walk, two or more in ten walks; armor had in fewer than half of the walks; a place found empty
walked to again. A place is the same within 8 blocks. A game with no walk says nothing of the rule: UNVERIFIED, not a pass. Every line printed is to be read in its console.
Not told apart: armor picked up on the way that is not its own, and a kit some of which was had before.
"""
import collections
import gzip
import re
import sys

OUT = re.compile(r'\]:? (?:\(Kindred\) )?F-25c4iq: (\w+) sets out from (-?\d+), (-?\d+), (-?\d+) for what it dropped at (-?\d+), (-?\d+), (-?\d+), (\d+) off, (.*) \(tick (\d+)\)')
GO = re.compile(r'\]:? (?:\(Kindred\) )?F-25c4iq: (\w+) lets go of what it dropped at .*?-?\d+, -?\d+, -?\d+: (.*) \(tick (\d+)\)')
ARMOR = re.compile(r'(\w+) picked up \d+ minecraft:\w+_(?:helmet|chestplate|leggings|boots)\b')
DIED = re.compile(r'\b(\w+) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+),')


def read(name):
    walks, open_ = [], {}

    def end(who, how, number, tick=None):
        walk = open_.pop(who, None)
        if walk:
            walk.update(how=how, end=number, ticks=tick and tick - walk['tick'])

    with gzip.open(name, 'rt', errors='replace') if name.endswith('.gz') else open(name, errors='replace') as lines:
        for number, line in enumerate(lines, 1):
            if m := OUT.search(line):
                end(m[1], 'CUT: set out anew', number)
                walk = {'who': m[1], 'to': tuple(map(int, m.group(5, 6, 7))), 'off': int(m[8]), 'way': m[9], 'tick': int(m[10]), 'line': number, 'how': "the console's end", 'end': None, 'ticks': None}
                open_[m[1]] = walk
                walks.append(walk)
            elif m := DIED.search(line):
                end(m[1], 'DIED: ' + m[5][:80], number, int(m[6]))
            elif m := GO.search(line):
                # Said as it dies, before the line of its death.
                end(m[1], ('DIED: ' if 'died a second time' in m[2] else 'LET GO: ') + m[2], number, int(m[3]))
            elif m := ARMOR.search(line):
                end(m[1], 'HAD', number)
    return walks


def near(a, b):
    return sum((x - y) ** 2 for x, y in zip(a, b)) <= 64


def main(names):
    every, met = [], 0
    for name in names:
        walks = read(name)
        met += bool(walks)
        print(f'{name}: {len(walks)} walks')
        for w in walks:
            print(f"  {w['who']}, line {w['line']} to {w['end']}: {w['off']} off, {w['way']}; {w['how']}" + (f", {w['ticks']} ticks on" if w['ticks'] is not None else ''))
            same = [o for o in walks if o is not w and o['who'] == w['who'] and o['line'] < w['line'] and near(o['to'], w['to'])]
            if any('nothing more of it lies there' in o['how'] for o in same):
                print('    AGAINST: walked again to a place found empty')
            if w['how'].startswith('DIED') and any(o['how'].startswith('DIED') for o in same):
                print('    AGAINST: a second death going back for one kit')
        every += walks
    if not every:
        print(f'F-25c4iq: UNVERIFIED, no walk in {len(names)} games')
        return
    ends = collections.Counter(w['how'].split(':')[0] for w in every)
    print(f"F-25c4iq: met in {met} of {len(names)} games, {len(every)} walks: " + ', '.join(f'{k} {v}' for k, v in sorted(ends.items())))
    print(f"  deaths on the walk {ends['DIED']} of {len(every)} (against it: 2 or more in ten); armor had {ends['HAD']} of {len(every)} (against it: fewer than half)")


if __name__ == '__main__':
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    main(sys.argv[1:])
