#!/usr/bin/env python3
"""Whether two sides of a staged case played the same steps in the same order: same_steps.py NAME on1.log on2.log off1.log off2.log

NAME is the case's player. From each GameTest log: its goal lines, the ends of its skills and its WAITING lines, places and ticks taken out, from the
first WAITING line on (a run's start shifts by some ticks). Every pair is compared, so that two runs of one side show what chance alone does."""
import itertools
import re
import sys


def steps(path, name):
    out = []
    for line in open(path, errors='replace'):
        m = re.search(r'\(Kindred\) (.*)', line)
        if not m or name not in m[1] or not (' goal at ' in m[1] or ' native_' in m[1] or 'WAITING' in m[1]):
            continue
        waiting = re.search(r'WAITING .*?spell (\d+)', m[1])
        out.append('WAITING ' + waiting[1] if waiting else re.sub(r'-?\d{3,}|\(attempt \d+\)', '', m[1])[:120])
    first = next((i for i, step in enumerate(out) if step.startswith('WAITING')), 0)
    return out[first:]


name, logs = sys.argv[1], sys.argv[2:]
read = {path: steps(path, name) for path in logs}
for a, b in itertools.combinations(logs, 2):
    n = min(len(read[a]), len(read[b]))
    differ = [i for i in range(n) if read[a][i] != read[b][i]]
    print(a, b, 'of', n, 'differ', len(differ), [(read[a][i], read[b][i]) for i in differ[:2]])
