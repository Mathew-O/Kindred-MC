"""Do the deaths of the three players in one four-hour dragon game go together? e40c18 to e40c22, fifty games, the same ten worlds.

    python3 docs/evidence/eval/same-build/players.py        (reads the kept deaths.csv; standard library only)

e40c22 has no kept deaths.csv: its counts are typed from the summary of run 52355177573, which the build keeps for a while only.
"""
import collections
import csv
from pathlib import Path
import random
import statistics as st

HERE = Path(__file__).resolve().parents[1]
WORLDS, PLAYERS = ["101", "202", "20261030", "303", "31102026", "404", "505", "606", "707", "8675309"], ["Echo", "Kindred", "Sol"]
E40C22 = [[1, 2, 2], [0, 3, 3], [1, 1, 4], [2, 3, 3], [1, 0, 2], [1, 2, 4], [2, 1, 6], [1, 4, 0], [4, 2, 2], [8, 1, 2]]


def together(games):
    """The correlation within a game (one-way analysis of variance, three players a game)."""
    between, within = 3 * st.variance(st.mean(g) for g in games), st.mean(st.variance(g) for g in games)
    return (between - within) / (between + 2 * within)


def main():
    games = [list(g) for g in E40C22]
    for batch in ("e40c18", "e40c19", "e40c20", "e40c21"):
        with open(HERE / batch / "deaths.csv", encoding="utf-8") as rows:
            count = collections.Counter((r["seed"], r["player"]) for r in csv.DictReader(rows))
        games += [[count[w, p] for p in PLAYERS] for w in WORLDS]
    draw = random.Random(1)
    drawn = sorted(together([draw.choice(games) for _ in games]) for _ in range(4000))
    each = [n for g in games for n in g]
    print("%d games, %.2f deaths a player, variance over mean %.2f" % (len(games), st.mean(each), st.pvariance(each) / st.mean(each)))
    print("together within a game: %.2f (95%%: %.2f to %.2f, by whole games)" % (together(games), drawn[100], drawn[3899]))


if __name__ == "__main__":
    main()
