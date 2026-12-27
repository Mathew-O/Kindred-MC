"""The warning mark: games in which a player goes into the Nether again after a death. again.py RUN ...      a RUN holds SEED/console.txt"""
import re
import sys
from pathlib import Path

for run in sys.argv[1:]:
    games, crossings = [], 0
    for f in sorted(Path(run).glob("*/console.txt")):
        dead, n = set(), 0
        for x in open(f, errors="replace"):
            m = re.search(r"\]: (Kindred|Sol|Echo) (died at .*\(tick \d+,|steps through the portal from overworld)", x)
            if m and m[2].startswith("died"):
                dead.add(m[1])
            elif m and m[1] in dead:
                n += 1
        crossings += n
        if n:
            games.append("%s (%d)" % (f.parent.name, n))
    print("%s: %d games with a crossing after a death, %d crossings: %s" % (Path(run).name, len(games), crossings, ", ".join(games)))
