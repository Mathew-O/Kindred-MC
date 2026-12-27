"""F-25c4gr: who came out, by the SLATE lines of the plays' logs.  usage: read.py LOG...
Out: more than 16 blocks from its start, or its feet within 2 blocks of a side of the kept ground (33 by 17 by 33) or in its top layer or above,
and from the first such second never again within 6 blocks of its start; alive to the end. A side it started beside doesn't count."""
import math
import re
import sys
from collections import defaultdict
LINE = re.compile(r"SLATE (\S+) (\d) (\d+) (\S+) (\S+) (\S+) (\S+) (\d+) (\d) (\S+) \| (\S*)")
plays = defaultdict(list)
for log in sys.argv[1:]:
    for line in open(log, errors="replace"):
        m = LINE.search(line)
        if m:
            plays[m[1], int(m[2])].append((int(m[3]), tuple(float(m[i]) for i in (4, 5, 6)), float(m[7]), int(m[8]), int(m[9])))


def verdict(trace):
    start = trace[0][1]
    def edges(p):
        return {n for n, yes in (("west", p[0] < 2), ("east", p[0] > 31), ("north", p[2] < 2), ("south", p[2] > 31), ("top", p[1] >= 16)) if yes}
    at_first = edges(start)
    out = None
    for tick, p, *_ in trace:
        if math.dist(p, start) > 16 or edges(p) - at_first:
            out = out or (tick, "/".join(sorted(edges(p) - at_first)) or "16 off")
        if out and math.dist(p, start) <= 6:
            out = None
    far = max(math.dist(p, start) for _, p, *_ in trace)
    gain = next((t for t, _, _, _, g in trace if g), None)
    end = trace[-1]
    alive = end[0] >= 5960
    return (out if alive else None), far, gain, end, alive


rows = defaultdict(dict)
for (scene, n), trace in sorted(plays.items()):
    who, arm = scene.rsplit("-", 1)
    rows[who].setdefault(arm, []).append(verdict(trace))
total = defaultdict(int)
for who, arms in rows.items():
    for arm in ("clean", "kept"):
        got = arms.get(arm, [])
        outs = sum(1 for v in got if v[0])
        total[arm] += outs >= 2
        print(f"{who:42} {arm:5} out {outs} of {len(got)}  " + "; ".join(
            (f"out {v[0][0]} {v[0][1]}" if v[0] else "in" if v[4] else f"ended early at {v[3][0]}") + f", far {v[1]:.0f}, gain {v[2]}, end hp {v[3][2]:.0f} food {v[3][3]}" for v in got))
print("players", len(rows), "out in 2 of 3:", dict(total))
