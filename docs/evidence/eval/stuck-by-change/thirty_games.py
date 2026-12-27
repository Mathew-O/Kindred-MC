"""The sums of thirty-games.md from thirty-games.csv: minutes a row reaches, what is left by cause, games under 24.

python3 thirty_games.py [cause beginning ...]   the causes named are taken away as well
"""
import csv
import sys
from collections import defaultdict
from pathlib import Path

# Stuck minutes a game, the four columns of e40c17-spells.md's "Now".
NOW = {
    'e40c16 A': {'101': 65.1, '202': 207.0, '20261030': 12.0, '303': 71.3, '31102026': 61.9, '404': 51.3, '505': 430.5, '606': 47.2, '707': 48.5, '8675309': 51.7},
    'e40c16 B': {'101': 59.3, '202': 98.1, '20261030': 39.0, '303': 36.3, '31102026': 27.1, '404': 78.8, '505': 115.9, '606': 35.7, '707': 59.3, '8675309': 164.3},
    'e40c17': {'101': 19.1, '202': 44.7, '20261030': 63.3, '303': 17.2, '31102026': 38.2, '404': 44.4, '505': 81.3, '606': 279.8, '707': 33.0, '8675309': 57.6},
}
now = {(batch, seed): v for batch, games in NOW.items() for seed, v in games.items()}
reached, rows, left = defaultdict(float), defaultdict(float), defaultdict(lambda: defaultdict(float))
windows, players = defaultdict(int), defaultdict(set)
for r in csv.DictReader(open(Path(__file__).with_name("thirty-games.csv"))):
    game, minutes, got = (r["batch"], r["seed"]), float(r["minutes"]), float(r["reached"])
    reached[game] += got
    if r["row"]:
        rows[r["row"]] += got
    if minutes - got > 0.05:
        left[r["cause"]][game] += minutes - got
        windows[r["cause"]] += 1
        players[r["cause"]].add(game + (r["player"],))


def after(share, causes=()):
    return {g: now[g] - share * (reached[g] + sum(left[c].get(g, 0) for c in causes)) for g in now}


def said(name, games):
    print(f"{name}: {sum(v < 24 for v in games.values())} of {len(games)} under 24, {sum(games.values()) / len(games):.1f} a game")


if __name__ == "__main__":
    also = [c for c in left if any(c.startswith(a) for a in sys.argv[1:])]
    said("now", now)
    for name, share in (("wholly", 1), ("by half", 0.5)):
        said("all rows " + name, after(share))
        if also:
            said("  and " + "; ".join(also), after(share, also))
    for row, v in sorted(rows.items(), key=lambda q: -q[1]):
        print(f"{v:7.1f} {row}")
    base = {s: sum(v < 24 for v in after(s).values()) for s in (1, 0.5)}
    for c, games in sorted(left.items(), key=lambda q: -sum(q[1].values())):
        more = [sum(v < 24 for v in after(s, [c]).values()) - base[s] for s in (1, 0.5)]
        print(f"{sum(games.values()):7.1f} {windows[c]:3d} windows {len(players[c]):3d} players {len(games):3d} games +{more[0]} wholly +{more[1]} by half | {c}")
