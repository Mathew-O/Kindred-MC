"""F-25c4he's base, the lead's count: later lives that ask for an iron chestplate, how many make one, and the iron boots, helmets and swords made before it. armour_iron.py RUN ...

By the console alone. A life ends at "died at"; later lives are those after a death. Asked: a goal line names "iron chestplate". Before it: before the life's first chestplate, or in a life without one."""
import collections
import re
import sys
from pathlib import Path

for run in sys.argv[1:]:
    rows = []
    for f in sorted(Path(run).glob("*/console.txt")):
        life = {p: None for p in ("Kindred", "Sol", "Echo")}
        for x in open(f, errors="replace"):
            m = re.search(r"\]: (Kindred|Sol|Echo) (died at .*\(tick \d+,|goal at .*iron chestplate|native_craft COMPLETED \[Craft iron (boots|helmet|sword|chestplate)\])", x)
            if not m:
                continue
            p, r = m[1], life[m[1]]
            if m[2].startswith("died"):
                life[p] = dict(seed=f.parent.name, player=p, asked=False, made=False, first=collections.Counter())
                rows.append(life[p])
            elif r is None:
                continue
            elif m[2].startswith("goal"):
                r["asked"] = True
            elif m[3] == "chestplate":
                r["made"] = True
            elif not r["made"]:
                r["first"][m[3]] += 1
    asked = [r for r in rows if r["asked"]]
    total = sum((r["first"] for r in asked), collections.Counter())
    print("%s: %d later lives, %d asked for an iron chestplate, %d of them made one; made before it: %s; iron so %d; lives with three pairs of boots or more %d, with two %d"
          % (Path(run).name, len(rows), len(asked), sum(r["made"] for r in asked), dict(total), 4 * total["boots"] + 5 * total["helmet"] + 2 * total["sword"], sum(r["first"]["boots"] >= 3 for r in asked), sum(r["first"]["boots"] == 2 for r in asked)))
