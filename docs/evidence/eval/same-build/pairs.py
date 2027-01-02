"""How far the score moves when nothing changes: every pair of two-hour E-40 batches of one build on the same ten seeds.

    python3 docs/evidence/eval/same-build/pairs.py        (reads the kept summaries; standard library only)
"""
import json
import math
from pathlib import Path
import re
import statistics as st

HERE = Path(__file__).resolve().parents[1]


def deaths(seed):
    return sum(p["deaths"] if isinstance(p["deaths"], (int, float)) else len(p["deaths"]) for p in seed["players"].values())


def stuck(seed):
    return sum(p["stuckMinutes"] or 0 for p in seed["players"].values())


batches = {p.parent.name: json.loads(p.read_text(encoding="utf-8"))["perSeed"] for p in sorted(HERE.glob("e40a*/summary.json"))}
pairs = [(a, again) for a in batches if (again := re.sub(r"^(e40a\d+)-", r"\1r-", a)) in batches and again != a]
pairs.append(("e40a24e-3360ef2", "e40a24h-3360ef2"))
for name, of in (("deaths", deaths), ("stuck minutes", stuck)):
    worlds, shifts, values = [], [], []
    for a, b in pairs:
        one = [of(batches[b][seed]) - of(batches[a][seed]) for seed in batches[a]]
        worlds += one
        shifts.append(st.mean(one))
        values += [of(batches[x][seed]) for x in (a, b) for seed in batches[a]]
    sd = math.sqrt(st.mean(x * x for x in worlds))  # About zero, not about their mean: nothing changed between the two.
    print("%s, the team a game: %d pairs, %d worlds, mean %.2f" % (name, len(pairs), len(worlds), st.mean(values)))
    print("  one world's difference: sd %.2f, variance of one play over the mean %.2f" % (sd, sd * sd / 2 / st.mean(values)))
    print("  a batch's mean moved by: %s; rms %.2f" % (", ".join("%+.1f" % x for x in shifts), math.sqrt(st.mean(x * x for x in shifts))))
