#!/usr/bin/env python3
"""Each life after a death, from a batch's consoles and its results files: where the kit lay, and what came of it.

    python3 lives.py DIR        (DIR holds SEED.txt, the console, and SEED.json, the result, for each game)

Ticks within a life are the last the console gave. Iron is what the player picked up, so ore it smelted counts once.
"""
import collections
import glob
import json
import os
import re
import sys

WHO = ('Kindred', 'Echo', 'Sol')


def deaths(folder):
    for path in sorted(glob.glob(os.path.join(folder, '[0-9]*.json'))):
        seed = os.path.basename(path)[:-5]
        lines = open(os.path.join(folder, seed + '.txt'), errors='replace').read().splitlines()
        for key, player in json.load(open(path))['players'].items():
            who, rows = player.get('name', key), []
            for death in player['deaths']:
                head = re.compile(r'\]: %s died at %d, %d, %d: ' % (who, death['x'], death['y'], death['z']))
                at = next(i for i, line in enumerate(lines) if head.search(line) and not any(r['line'] == i for r in rows))
                rows.append({'seed': seed, 'who': who, 'n': len(rows) + 1, 'line': at, 'tick': death['tick'],
                             'pos': (death['x'], death['y'], death['z']), 'over': 'overworld' in death['dimension'],
                             'armour': int(re.search(r'armour (\d+)', lines[at])[1]), 'night': ', night' in lines[at],
                             'how': re.search(r'-?\d+: %s (.*?) \(tick' % who, lines[at])[1]})
            for i, row in enumerate(rows):
                row['next'] = rows[i + 1] if i + 1 < len(rows) else None
                life = [x for x in lines[row['line'] + 1:row['next']['line'] + 1 if row['next'] else len(lines)]]
                back = next((m for m in (re.search(r'%s.* respawned at (-?\d+), (-?\d+), (-?\d+)' % who, x) for x in life) if m), None)
                row['off'] = None if not back else round(sum((a - int(b)) ** 2 for a, b in zip(row['pos'], back.groups())) ** .5)
                row['flat'] = None if not back else ((row['pos'][0] - int(back[1])) ** 2 + (row['pos'][2] - int(back[3])) ** 2) ** .5
                tick, chest, iron, walks = row['tick'], None, 0, 0
                for x in life:
                    if m := re.search(r'at tick (\d+)|\(tick (\d+)[,)]', x):
                        tick = int(m[1] or m[2])
                    if who not in x:
                        continue
                    if chest is None and re.search(r'native_craft COMPLETED.*chestplate', x):
                        chest = tick - row['tick']
                    if m := re.search(r'%s picked up (\d+) minecraft:(?:raw_iron|iron_ingot)' % who, x):
                        iron += int(m[1])
                    walks += bool(re.search(r'%s goal at .*Recover ' % who, x))
                row.update(chest=chest, iron=iron, walks=walks, lived=(row['next']['tick'] if row['next'] else tick) - row['tick'])
            yield from rows


def main(folder):
    rows = list(deaths(folder))
    print(len(rows), 'deaths')
    print('\nIn armour, in the Overworld, 80 blocks or more from where it came back:')
    for r in rows:
        if r['over'] and r['armour'] and r['flat'] is not None and r['off'] >= 80:
            n = r['next']
            print(f"  {r['seed']} {r['who']} {r['n']}: {r['off']} off, {'night' if r['night'] else 'day'}, {r['how'][:30]}; walks back {r['walks']}; "
                  f"chestplate again after {r['chest']}; next death {'none, %d ticks to the end' % r['lived'] if not n else '%d ticks on, %s, armour %d' % (r['lived'], 'Overworld' if n['over'] else 'Nether', n['armour'])}")
    print('\nDied again in the Overworld with no armour:')
    for r in rows:
        n = r['next']
        if n and n['over'] and not n['armour']:
            print(f"  {n['seed']} {n['who']} {n['n']}: lived {r['lived']}, iron picked up {r['iron']}, {n['how'][:40]}; before it: {'Overworld' if r['over'] else 'Nether'}, armour {r['armour']}, {r['off']} off")
    print('\ncauses', collections.Counter(re.sub(r' (?:by|to|while).*', '', r['how']) for r in rows).most_common(6))


if __name__ == '__main__':
    main(sys.argv[1])
