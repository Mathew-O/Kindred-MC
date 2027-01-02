#!/usr/bin/env python3
"""What would count against two merged repairs, read from finished games' consoles.

In plain terms: F-25c4ig lets a player cut a plant it stands in; it must not fall from that. F-25c4ea5 lets a player held at its
portal for food climb by night; it must not die on that climb. This lists every such fall, hold and death, for a person to read.

    python3 read.py CONSOLE [CONSOLE ...]        (plain or .gz)

Met and gone wrong are told apart, for each repair. F-25c4ig is met when a player cuts a plant or has a dig refused for one in its own
cells, F-25c4ea5 when it climbs by night while held for food. A game that never met it says nothing of it, and a repair no game met is
unverified: that is not a pass. Nor is "met, nothing to read": it says only that none of the faults listed here was seen.

It judges nothing and compares with no earlier batch: those had three players a game. Each line it prints is to be read in its console.
Ticks are the last the console gave before a line, as most lines carry none: a span is right to some hundred ticks.
"""
import gzip
import re
import sys

PLANT = re.compile(r'vine|grass|fern|lichen|roots|sprouts|bush|flower|blossom|dripleaf|kelp|sugar_cane|plant')
BRUSHED = re.compile(r'(\w+) native_break COMPLETED \[.*: brush off the ([a-z ]+) at (-?\d+), (-?\d+), (-?\d+)')
REFUSED = re.compile(r'(\w+) native_break (?:refused|BLOCKED): .*out of sight from (-?\d+), (-?\d+), (-?\d+): the line to its middle meets '
                     r'Block\{minecraft:(\w+)\}\S* at (-?\d+), (-?\d+), (-?\d+)')
FALL = re.compile(r'(\w+) hurt fast: .*\bby [^;]*\bfall [\d.]+;')
DIED = re.compile(r'(\w+) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+),')
CLIMB = re.compile(r'F-25c4ea5: (\w+) held for food climbs on by night from .*\(tick (\d+)\)')
TICK = re.compile(r'\bat tick (\d+)|\(tick (\d+)[),]')
FELL = re.compile(r'hit the ground too hard|fell |doomed to fall|was impaled')
# A refused dig is asked for again only after about 1,200 ticks, so refusals up to GAP apart are one hold.
AFTER_CUT, HELD, GAP, NIGHT = 200, 1200, 4000, 12000


def read(name):
    opened = gzip.open(name, 'rt', errors='replace') if name.endswith('.gz') else open(name, errors='replace')
    tick, cuts, climbs, holds, found, refused = 0, [], {}, {}, [], 0
    last_cut, climbing = {}, {}
    with opened as lines:
        for number, line in enumerate(lines, 1):
            at = TICK.search(line)
            if at:
                tick = int(at[1] or at[2])
            if m := BRUSHED.search(line):
                cuts.append(m[1])
                last_cut[m[1]] = (tick, number, m[2])
            if m := CLIMB.search(line):
                climbs[m[1]] = climbs.get(m[1], 0) + 1
                climbing[m[1]] = (int(m[2]), number)
            m = DIED.search(line)
            who = m[1] if m else (f[1] if (f := FALL.search(line)) else None)
            if who and (FALL.search(line) or m and FELL.search(m[5])) and who in last_cut and tick - last_cut[who][0] <= AFTER_CUT:
                found.append(f'  F-25c4ig FALL after a cut: {who}, line {number}, {tick - last_cut[who][0]} ticks after the {last_cut[who][2]} of line {last_cut[who][1]}')
            if m and who in climbing:
                since = int(m[6]) - climbing.pop(who)[0]
                if since <= NIGHT:
                    found.append(f'  F-25c4ea5 DEATH within a night of such a climb: {who}, line {number}, {since} ticks on: {m[5][:90]}')
            if m := REFUSED.search(line):
                feet, cell = tuple(map(int, m.group(2, 3, 4))), tuple(map(int, m.group(6, 7, 8)))
                own = cell[0] == feet[0] and cell[2] == feet[2] and cell[1] - feet[1] in (0, 1)
                if own and PLANT.search(m[5]):
                    refused += 1
                    hold = holds.get(m[1])
                    if hold is None or hold['feet'] != feet or tick - hold['to'] > GAP:
                        hold = holds[m[1]] = {'feet': feet, 'from': tick, 'to': tick, 'line': number, 'told': False}
                    hold['to'] = tick
                    if tick - hold['from'] > HELD and not hold['told']:
                        hold['told'] = True
                        found.append(f"  F-25c4ig HOLD over {HELD} ticks: {m[1]} at {feet}, its digs refused for the {m[5]} in its own cells, from line {hold['line']}")
    print(f'{name}: plants cut {len(cuts)}, digs refused for a plant in its own cells {refused}, climbs for food by night {sum(climbs.values())}, to read {len(found)}')
    print(*found, sep='\n', end='\n' if found else '')
    return {'F-25c4ig': (len(cuts) + refused, sum('F-25c4ig' in f for f in found)), 'F-25c4ea5': (sum(climbs.values()), sum('F-25c4ea5' in f for f in found))}


def told(games):
    """One line a repair: how many games met it and how often, and apart from that what there is to read."""
    for repair in ('F-25c4ig', 'F-25c4ea5'):
        met = [g[repair] for g in games if g[repair][0]]
        if met:
            yield (f'{repair}: met in {len(met)} of {len(games)} games, {sum(n for n, _ in met)} times; '
                   f'to read {sum(n for _, n in met)}, in {sum(n > 0 for _, n in met)} of those {len(met)}')
        else:
            yield f'{repair}: UNVERIFIED, met in 0 of {len(games)} games'


if __name__ == '__main__':
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    print(*told([read(name) for name in sys.argv[1:]]), sep='\n')
