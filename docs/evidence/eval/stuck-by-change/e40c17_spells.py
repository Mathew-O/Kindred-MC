"""e40c17's stuck windows, summed from e40c17-spells.csv: by game with what reaches them whole or by half, and what nothing reaches.

    python3 e40c17_spells.py
"""
import csv
from collections import defaultdict
from pathlib import Path

NOW = {"101": 19.1, "202": 44.7, "20261030": 63.3, "303": 17.2, "31102026": 38.2,
       "404": 44.4, "505": 81.3, "606": 279.8, "707": 33.0, "8675309": 57.6}
WITH = ["held at its portal for food, by night, deep", "its look for food and its way back take turns",
        "its climb by hand and its own way back turn each other round"]

rows = list(csv.DictReader(open(Path(__file__).with_name("e40c17-spells.csv"))))
reached, extra, left = defaultdict(float), defaultdict(lambda: [0.0] * len(WITH)), defaultdict(list)
for r in rows:
    m, got = float(r["minutes"]), float(r["reached"])
    reached[r["seed"]] += got
    if m - got > 0.05:
        left[r["cause"]].append((m - got, r["seed"], r["player"]))
        if r["cause"] in WITH:
            extra[r["seed"]][WITH.index(r["cause"])] += m - got
print("seed now wholly half +1 +2 +3")
under = [0] * 6
for seed, now in NOW.items():
    whole = now - reached[seed]
    e = extra[seed]
    line = [now, whole, now - reached[seed] / 2, whole - e[0], whole - e[0] - e[1], whole - sum(e)]
    under = [u + (x < 24) for u, x in zip(under, line)]
    print(seed, *("%.1f" % x for x in line))
print("under 24:", under)
for cause, q in sorted(left.items(), key=lambda kv: -sum(x[0] for x in kv[1])):
    print("%5.1f" % sum(x[0] for x in q), cause, "-", len(q), "windows,", len({x[1:] for x in q}), "players,", len({x[1] for x in q}), "games")
