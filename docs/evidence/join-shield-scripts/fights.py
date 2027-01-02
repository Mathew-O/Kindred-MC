"""The native fights in the join shield's runs, from their KHIT lines: blows given by weapon and foe, critical share, blows taken, when the first came.

    python3 fights.py RESULTS_DIR      # RESULTS_DIR holds js-without-1 .. js-with-6, each with run-1.log.gz
"""
import collections
import gzip
import re
import statistics as st
import sys
from pathlib import Path

HIT = re.compile(r"KHIT (\S+) (\d+) (gives|takes) (hurt|died) other=(\S+) how=(\S+) weapon=(\S+) base=(\S+) taken=(\S+) blocked=(\S+) critical=(\S+) distance=(\S+) health=(\S+) otherHealth=(\S+) armour=(\d+)")
MADE = re.compile(r"Replay 1 of (R\w+_1): made in")

base = Path(sys.argv[1])
for side in ("without", "with"):
    given, crit, dealt, taken, hurt, first, blocked = (collections.Counter() for _ in range(7))
    gaps, firsts, early, scenes = [], [], 0, 0
    for run in range(1, 7):
        made, last, seen = {}, {}, set()
        tick = 0
        for line in gzip.open(next((base / f"js-{side}-{run}").glob("run-*.log.gz")), "rt", errors="replace"):
            m = HIT.search(line)
            if not m:
                continue
            who, t, way, what, other, how, weapon, b, got, blk, cr = m.groups()[:11]
            t = int(t)
            if way == "gives" and what == "hurt" and how == "player":
                given[other, weapon] += 1
                crit[other, weapon] += cr == "true"
                dealt[other, weapon] += float(got)
                if (who, other) in last and t - last[who, other] < 60:
                    gaps.append((weapon, t - last[who, other]))
                last[who, other] = t
            elif way == "takes" and what == "hurt" and other != "none":
                taken[other] += 1
                hurt[other] += float(got)
                blocked[other] += blk == "true"
    print(side, "| blows given", sum(given.values()), "critical", f"{sum(crit.values()) / max(1, sum(given.values())):.0%}", "| blows taken", sum(taken.values()))
    for (o, w), n in given.most_common(12):
        print(f"   gives {o:12} {w:16} {n:5} blows, {crit[o, w] / n:4.0%} critical, {dealt[o, w] / n:.1f} a blow")
    for o, n in taken.most_common(8):
        print(f"   takes {o:12} {n:5} blows, {hurt[o] / n:.1f} a blow, {blocked[o]} blocked")
    by = collections.defaultdict(list)
    for w, g in gaps:
        by[w].append(g)
    print("   ticks between its own blows at one kind of foe, median:", {w: (st.median(g), len(g)) for w, g in by.items() if len(g) >= 30})
