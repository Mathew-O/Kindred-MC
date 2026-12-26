#!/usr/bin/env python3
"""Minutes on water steps in a batch's consoles, and how the longest stays began (F-25c4ez).

    python3 tools/eval/water_minutes.py DIR [--ticks 288000] [--top 12] [--least 5]

DIR holds the batch's `*-<seed>-console.txt.gz` files. A goal line is a water step when its words hold "out of the water" or
"deep water"; its time runs to the player's next goal line or its death. Ticks are read between the nearest "asked again at tick"
lines of any player, by the console's clock: good to a few minutes, no better. A stay is one place, within 6 across and 14 up or
down of where it began, until a goal is given further off or the player dies.

For each of the longest stays it prints what was under way as it began, the highest Y it reached, and the first walk targets
logged after. It gives no verdict: "on purpose" is a climb or a retreat whose own target is well above where it went in; "lifted" is a
rise with the target below or about level. Read each by hand.
"""
import argparse
import bisect
import collections
import glob
import gzip
import os
import re

WHO = r"(Kindred|Sol|Echo)"
WATER = re.compile(r"out of the water|deep water", re.I)


def near(a, b):
    return max(abs(a[0] - b[0]), abs(a[2] - b[2])) <= 6 and abs(a[1] - b[1]) <= 14


def read(path):
    marks, lines, day, last = {}, collections.defaultdict(list), 0, 0
    for line in gzip.open(path, "rt", errors="replace"):
        m = re.match(r"\[(\d+):(\d+):(\d+)\]", line)
        if not m:
            continue
        s = int(m[1]) * 3600 + int(m[2]) * 60 + int(m[3]) + day
        if s < last - 3600:  # Past midnight.
            day += 86400
            s += 86400
        last = s
        if k := re.search(r"asked again at tick (\d+)", line):
            marks[s] = int(k[1])
        if g := re.search(rf" {WHO} goal at (-?\d+) (-?\d+) (-?\d+): (.*)", line):
            lines[g[1]].append(("goal", s, (int(g[2]), int(g[3]), int(g[4])), g[5].strip()))
        elif d := re.search(rf" {WHO} died at", line):
            lines[d[1]].append(("died", s, None, ""))
        elif w := re.search(rf" {WHO} walk toward (-?\d+), (-?\d+), (-?\d+):.*? at (-?\d+), (-?\d+), (-?\d+)", line):
            lines[w[1]].append(("walk", s, (int(w[5]), int(w[6]), int(w[7])), (int(w[2]), int(w[3]), int(w[4]))))
        elif t := re.search(rf" {WHO} native_goto \w+.*\[(.*)\]", line):
            lines[t[1]].append(("task", s, None, t[2]))
    return marks, lines, last


def clock(marks, last, ticks):
    keys = sorted(marks)

    def at(s):
        i = bisect.bisect(keys, s)
        if i == 0:
            return marks[keys[0]]
        if i == len(keys):
            a = keys[-1]
            return ticks if s >= last else marks[a] + (ticks - marks[a]) * (s - a) / max(1, last - a)
        a, b = keys[i - 1], keys[i]
        return marks[a] + (marks[b] - marks[a]) * (s - a) / (b - a)

    return at


def stays(lines, last, tick):
    found, cur, goals = [], None, [i for i, e in enumerate(lines) if e[0] in ("goal", "died")]
    for n, i in enumerate(goals):
        kind, s, at, words = lines[i]
        end = lines[goals[n + 1]][1] if n + 1 < len(goals) else last
        if kind == "died":
            cur = None
            continue
        spent, wet = tick(end) - tick(s), bool(WATER.search(words))
        if cur and near(at, cur["at"]):
            cur["wet"] += spent if wet else 0
        elif wet:
            before = lines[goals[n - 1]][3] if n else ""
            cur = {"at": at, "wet": spent, "tick": tick(s), "before": before, "line": i}
            found.append(cur)
        else:
            cur = None
        if cur:
            cur["last"] = goals[n + 1] if n + 1 < len(goals) else len(lines)
    return found


def main():
    ask = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ask.add_argument("dir")
    ask.add_argument("--ticks", type=int, default=288000, help="the run's length in ticks")
    ask.add_argument("--top", type=int, default=12, help="how many of the longest stays to print")
    ask.add_argument("--least", type=float, default=5, help="print none shorter, in minutes")
    a = ask.parse_args()
    files = sorted(glob.glob(os.path.join(a.dir, "*console.txt.gz")))
    if not files:
        raise SystemExit(f"no *console.txt.gz in {a.dir}")
    rows = []
    for path in files:
        seed = os.path.basename(path).split("-")[-2]
        marks, players, last = read(path)
        if not marks:
            print(f"{seed}: no tick marks, not counted")
            continue
        tick = clock(marks, last, a.ticks)
        for who, lines in players.items():
            rows += [(c["wet"], seed, who, c, lines) for c in stays(lines, last, tick)]
    print(f"{len(files)} consoles, water steps {sum(r[0] for r in rows) / 1200:.0f} minutes in {len(rows)} stays")
    for wet, seed, who, c, lines in sorted(rows, key=lambda r: -r[0])[:a.top]:
        if wet / 1200 < a.least:
            break
        span = lines[c["line"]:c["last"]]
        top = max(e[2][1] for e in span if e[2])
        targets = list(dict.fromkeys(e[3] for e in span if e[0] == "walk"))[:3]
        ended = next((e[3] for e in span if e[0] == "task"), "-")
        print(f"{wet / 1200:6.1f} min  {seed} {who} in at {c['at']}, tick {c['tick']:.0f}, up to Y {top}\n"
              f"            goal before: {c['before'][:110]}\n            walk first ended after: {ended}\n            walk targets after: {targets}")


if __name__ == "__main__":
    main()
