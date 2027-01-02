#!/usr/bin/env python3
"""F-25c4ik: the count's lines, by arm and scene. Read-only; standard library. A line with no arm is the code as shipped, shown as 9.
Usage: gunzip -c counts.txt.gz | python3 -I arms.py /dev/stdin"""
import collections
import math
import re
import sys

LINE = re.compile(r"F-25c4ik count (?:arm=(\d) )?scene=(\w+) play=(\d+) (pass|FAIL): (dead|alive) (\d+) ticks .*?, struck (\d+) times for ([\d.]+); its foe at ([\d.]+) at the lowest, never more than ([\d.]+) blocks off; steps begun \{(.*?)\}(.*)")


def wilson(k, n, z=1.96):
    p, d = k / n, 1 + z * z / n
    half = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / d
    return f"{100 * max(0, (p + z * z / (2 * n)) / d - half):.0f} to {100 * min(1, (p + z * z / (2 * n)) / d + half):.0f}%"


rows = {}
for path in sys.argv[1:]:
    with open(path, encoding="utf-8", errors="replace") as f:
        for m in filter(None, map(LINE.search, f)):
            key = (m[2], int(m[1] or 9), int(m[3]))
            if key in rows:
                print("PLAYED TWICE", key)
            rows[key] = m
groups = collections.defaultdict(dict)
for (scene, arm, play), m in rows.items():
    groups[scene, arm][play] = m
for (scene, arm), g in sorted(groups.items()):
    n, k = len(g), sum(m[4] == "pass" for m in g.values())
    alive = sum(m[5] == "alive" for m in g.values())
    harm = sorted(float(m[8]) for m in g.values())
    blows = sum("native_attack" in m[11] or "native_fight" in m[11] for m in g.values())
    waits = sum(int(x) for m in g.values() for x in re.findall(r"native_wait=(\d+)", m[11]))
    steps = collections.Counter()
    for m in g.values():
        for name, count in re.findall(r"(native_\w+)=(\d+)", m[11]):
            steps[name] += int(count)
    line = f"{scene:9}{arm} pass {k}/{n} ({wilson(k, n)}) alive {alive} | harm median {harm[n // 2]} most {harm[-1]} none in {sum(h == 0 for h in harm)} | plays with a blow {blows} | foe hurt in {sum(0 <= float(m[9]) < 20 for m in g.values())} | {dict(steps)}"
    b = groups.get((scene, 2))
    if b and arm > 2:
        both = [p for p in g if p in b]
        line += f" | more harm than B in {sum(float(g[p][8]) > float(b[p][8]) for p in both)}, less in {sum(float(g[p][8]) < float(b[p][8]) for p in both)} of {len(both)}"
    print(line)
    for p, m in sorted(g.items()):
        if m[4] == "FAIL" and arm and "-q" not in sys.argv:
            print("    play", p, m[5], m[6], "struck", m[7], "for", m[8], m[11], m[12])
