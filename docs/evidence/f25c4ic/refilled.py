"""F-25c4ic's mark: cells dug away from a mob ("Hole up: dig away") and filled again ("Hole up: seal") from where they were dug: refilled.py RUN   (RUN/SEED/console.txt)"""
import re, sys
from pathlib import Path

GOAL = re.compile(r"\b(Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+): (.*)")
DIG, SEAL = (re.compile(r"Hole up: " + s + r" (-?\d+, -?\d+, -?\d+)") for s in (r"dig away from the [a-z ]+: clear", "seal"))
cells = again = head = 0
for path in sorted(Path(sys.argv[1]).glob("*/console.txt")):
    dug = {}
    for line in open(path, errors="replace"):
        g = GOAL.search(line)
        if not g:
            continue
        who, at = g[1], (g[2], g[3], g[4])
        d, s = DIG.search(g[5]), SEAL.search(g[5])
        if d:
            cells += dug.get(who) != (d[1], at)
            dug[who] = (d[1], at)
        elif s and dug.get(who) == (s[1], at):
            again += 1
            up = int(s[1].split(", ")[1]) - int(g[3]) == 1
            head += up
            print(path.parent.name, line[:10], who, "at", ", ".join(at), "filled", s[1], "again", "(at its head)" if up else "")
            dug.pop(who)
print(cells, "cells dug away,", again, "filled again from the same spot,", head, "of them at head height")
