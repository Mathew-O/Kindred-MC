#!/usr/bin/env python3
"""Crossings into the Nether after a death, with a chestplate worn or without: deaths and Nether hours of each.

    python3 -I bare.py RUN [RUN ...] [--crossings]        a RUN holds SEED/console.txt

A trip, its end and its time are nether-deaths/scripts/figures.py's. Armour is the crossing line's own (E-40u), as it goes in.
Only gold and iron armour is reckoned with: no other kind is in these batches' logs. A set of worn points holds a chestplate where no set of that many pieces without one makes them; what cannot be told is listed.
The test, fixed before any count: given all deaths, those without a chestplate are binomial with their share of the hours; one-sided.
"""
import collections, itertools, math, pathlib, re, sys

sys.dont_write_bytecode = True
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent.parent / "nether-deaths" / "scripts"))
import figures

POINTS = {"helmet": (2,), "chest": (5, 6), "legs": (3, 5), "boots": (1, 2)}  # gold, iron


def plate(pieces, points):
    if pieces == 0:
        return False
    can = set()
    for kinds in itertools.combinations(POINTS, pieces):
        for v in itertools.product(*(POINTS[k] for k in kinds)):
            if sum(v) == points:
                can.add("chest" in kinds)
    return can.pop() if len(can) == 1 else None


def crossings(seed, path):
    _, trips, deaths = figures.read(seed, path)
    log, tick = figures.load(path)
    worn = {}
    for i, x in enumerate(log):
        m = re.match(r"(?:F-[\w-]+: )?(Kindred|Sol|Echo) steps through the portal from overworld: .*?armour (\d+) piece\(s\) (\d+) point", x)
        if m:
            worn[m[1], tick(i)] = (int(m[2]), int(m[3]))
    for t in trips:
        born = max((d["tick"] for d in deaths if d["player"] == t["player"] and d["tick"] < t["began"]), default=None)
        if born is not None:
            yield dict(t, worn=worn.get((t["player"], t["began"])), since=(t["began"] - born) / 1200)


HEAD = "| Batch | Without: crossings | deaths | hours | an hour | With: crossings | deaths | hours | an hour | without / with | p |\n" + "| --- " * 11 + "|"


def tail(k, n, p):
    return sum(math.comb(n, i) * p ** i * (1 - p) ** (n - i) for i in range(k, n + 1))


def row(name, c):
    (n0, d0, h0), (n1, d1, h1) = c[False], c[True]
    r0, r1 = d0 / h0 if h0 else 0, d1 / h1 if h1 else 0
    print("| %s | %d | %d | %.2f | %.2f | %d | %d | %.2f | %.2f | %s | %.4f |" % (name, n0, d0, h0, r0, n1, d1, h1, r1, "%.2f" % (r0 / r1) if r1 else "-", tail(d0, d0 + d1, h0 / (h0 + h1)) if h0 + h1 else 1))


def tally(trips, cap=float("inf")):
    c = collections.defaultdict(lambda: [0, 0, 0.0])
    for t in trips:
        c[t["plate"]][0] += 1
        c[t["plate"]][1] += t["ended"] == "died" and t["ticks"] <= cap * 1200
        c[t["plate"]][2] += min(t["ticks"], cap * 1200) / 72000
    return c


def main():
    runs = [a for a in sys.argv[1:] if not a.startswith("--")]
    every, total, doubt = [], collections.defaultdict(lambda: [0, 0, 0.0]), []
    print(HEAD)
    for run in runs:
        c = collections.defaultdict(lambda: [0, 0, 0.0])
        for f in sorted(pathlib.Path(run).glob("*/console.txt")):
            for t in crossings(f.parent.name, str(f)):
                k = plate(*t["worn"]) if t["worn"] else None
                if k is None:
                    doubt.append((run.rstrip("/").split("/")[-1], t["seed"], t["player"], t["began"], t["worn"], t["ended"]))
                if "--crossings" in sys.argv:
                    print("  ", t["seed"], t["player"], t["began"], t["worn"], k, t["ended"], "%.1f min" % (t["ticks"] / 1200), "%.0f since" % t["since"])
                every.append(dict(t, plate=k))
                for into in (c, total):
                    into[k][0] += 1
                    into[k][1] += t["ended"] == "died"
                    into[k][2] += t["ticks"] / 72000
        row(run.rstrip("/").split("/")[-1], c)
    row("**together**", total)
    print("\nNot judged, all batches together:\n\n" + HEAD.replace("Batch", "What is counted"))
    for cap in (5, 10, 30, 60):
        row("each stay's first %d minutes only" % cap, tally(every, cap))
    for seed in sorted({t["seed"] for t in every}, key=int):
        row("without seed %s" % seed, tally([t for t in every if t["seed"] != seed]))
    print("\nchestplate not told: %d %s" % (len(doubt), doubt))


if __name__ == "__main__":
    main()
