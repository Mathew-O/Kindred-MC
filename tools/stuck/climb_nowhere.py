#!/usr/bin/env python3
"""Climbs that get nowhere, counted from E-40's consoles (F-25c6k28, F-25c6k29).

Usage: climb_nowhere.py DIR   (DIR holds e40-seed-<seed>-1/<seed>/latest.log, the runs' artifacts unpacked)

The rule. Only a player's "goal at X Y Z: ... - Climb..." lines are read, each a climb's step from the cell it stands in. A stretch
runs from its last gain, a cell the climb had not been in or a height over its highest, to its last step before the next gain or the
climb's end, and counts from 300 ticks (STALL). More than 140 ticks (GAP) with no such line ends the climb and forgets its cells.
Ticks are the last one any "asked again at tick N" line gave; 1,200 are a game minute.

By the cells stood in over the stretch: one place, one level (F-25c6k28), or more levels (F-25c6k29, but for the climb "to find
another way", which is F-35c3's). A goal is printed only as it changes, so "one place" is too low.
"""
import collections
import glob
import os
import re
import sys

GOAL = re.compile(r': (Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+): (.*)$')
TICK = re.compile(r'asked again at tick (\d+)')
STALL, GAP = 300, 140


def stretches(path):
    """(player, start tick, ticks, kind, cells, the last goal) of each stretch in one console."""
    found, climbs, tick = [], {}, 0

    def told(player, climb):
        ticks = climb['last'] - climb['gain']
        if ticks < STALL:
            return
        cells = climb['since']
        kind = 'one place' if len(cells) == 1 else 'one level' if len({y for _, y, _ in cells}) == 1 else 'more levels'
        found.append((player, climb['gain'], ticks, kind, len(cells), climb['goal']))

    with open(path, errors='replace') as lines:
        for line in lines:
            at = TICK.search(line)
            if at:
                tick = max(tick, int(at[1]))
                continue
            goal = GOAL.search(line)
            if not goal or not goal[5].rsplit(' - ', 1)[-1].startswith('Climb'):
                continue
            player, cell = goal[1], (int(goal[2]), int(goal[3]), int(goal[4]))
            climb = climbs.get(player)
            if climb and tick - climb['last'] > GAP:
                told(player, climb)
                climb = None
            if not climb:
                climb = climbs[player] = {'cells': set(), 'top': -999, 'gain': tick, 'last': tick, 'since': set(), 'goal': ''}
            if cell not in climb['cells'] or cell[1] > climb['top']:
                told(player, climb)
                climb['cells'].add(cell)
                climb['top'] = max(climb['top'], cell[1])
                climb['gain'], climb['since'] = tick, set()
            climb['last'] = tick
            climb['since'].add(cell)
            climb['goal'] = goal[5]
    for player, climb in climbs.items():
        told(player, climb)
    return found


def main():
    rows = [(os.path.basename(os.path.dirname(p)),) + r for p in sorted(glob.glob(sys.argv[1] + '/e40-seed-*/*/latest.log')) for r in stretches(p)]
    if not rows:
        sys.exit('no stretch, or no console, under ' + sys.argv[1])
    for r in sorted(rows, key=lambda r: -r[3])[:20]:
        print(*r)
    count, ticks = collections.Counter(), collections.Counter()
    for r in rows:
        key = r[4], 'to find another way' if 'find another way' in r[6] else 'other climbs'
        count[key] += 1
        ticks[key] += r[3]
    for key in sorted(count):
        print('%s, %s: %d stretches, %.1f game minutes' % (*key, count[key], ticks[key] / 1200))


if __name__ == '__main__':
    main()
