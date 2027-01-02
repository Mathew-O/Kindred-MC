#!/usr/bin/env python3
"""F-25c4ik: the same fields for later lives in runs with a goal. Usage: python3 -I laterlives.py CONSOLE[.gz]...  (one line a later life, then totals)."""
import collections
import sys

from importlib.machinery import SourceFileLoader
from pathlib import Path

relives = SourceFileLoader("relives", str(Path(__file__).resolve().parent / "relives.py")).load_module()


def main(paths):
    total = deaths = 0
    rows = []
    for p in paths:
        with relives.opened(p) as f:
            deaths += sum(relives.DIED.search(line) is not None for line in f)
        rows += [(Path(p).name.split(".")[0], x) for x in relives.lives(p)]
    for name, x in rows:
        gap = x["tick"] - x["before"]["tick"]
        print(name, x["player"], gap, "by", x["by"], "| last by", x["before"]["by"], "| hand", x["hand"], "armour", x["armour"], "food", x["food"],
              "| woke", round(relives.flat(x["woke"], x["before"]["at"])), "from last death, died", round(relives.flat(x["woke"], x["at"])), "from waking |", x["time"], "sky" if x["sky"] else "cover",
              "| fights", x["fights"], "| doing", x["doing"])
    gaps = [x["tick"] - x["before"]["tick"] for _, x in rows]
    print({"deaths": deaths, "laterLives": len(rows), **{f"within{n}": sum(g <= n for g in gaps) for n in (600, 1200, 2400, 6000)},
           "emptyHanded": sum(x["hand"] == "nothing" for _, x in rows), "noArmour": sum(x["armour"] == 0 for _, x in rows),
           "noFight": sum(x["fights"] == 0 for _, x in rows), "byWalker": sum(x["by"] in relives.WALKERS for _, x in rows),
           "nativeRetreatSteps": sum(v for _, x in rows for k, v in x["steps"].items() if k.startswith("native_retreat"))})


if __name__ == "__main__":
    main(sys.argv[1:])
