"""F-22c207's mark: climbs that turn and get nowhere. climbs.py RUN ...      a RUN holds SEED/console.txt

The rule is hungry-climb/scripts/turning.py's (CI SPEED), in what it counts: a climb is a run of steps up with no gap over 200 ticks; a turn is a change between "back the way it came"
or "its own way back" and any other step of it; "with a pickaxe" where "way up: depth" is said within 60 ticks of a step or in the climb, which the player says only with one that will do.
The mark: with a pickaxe, 6 turns or more, 1,200 ticks or more, 3 blocks up at most. Beside it the same with no such pickaxe, told."""
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "deaths-reached" / "scripts"))
from facts import NAMES, read


def climbs(log, tick, p):
    c, way = None, -9999
    for i, x in enumerate(log):
        if x.startswith(p + " way up: depth"):
            way = tick(i)
            if c:
                c["said"] += 1
            continue
        m = re.match(p + r" goal at (-?\d+) (-?\d+) (-?\d+): (.*)", x)
        if not m:
            continue
        t, y, g = tick(i), int(m[2]), m[4]
        if not re.search(r"Climb (?:toward the surface|out|to the)", g):
            if c and t - c["t1"] > 200:
                yield c
                c = None
            continue
        kind = "own" if "own way back" in g else "back" if "back the way it came" in g else "wall" if "to the wall" in g else "stair"
        if not c or t - c["t1"] > 200:
            if c:
                yield c
            c = dict(p=p, t0=t, y0=y, kind=None, turns=0, said=0)
        if c["kind"] and c["kind"] != kind and "back" in (kind, c["kind"]):
            c["turns"] += 1
        c["said"] += t - way <= 60
        c.update(kind=kind, t1=t, y1=y)
    if c:
        yield c


for run in sys.argv[1:]:
    every = []
    for f in sorted(Path(run).glob("*/console.txt")):
        log, tick = read(str(f))
        every += [dict(c, seed=f.parent.name) for p in NAMES for c in climbs(log, tick, p)]
    print(Path(run).name)
    for name, some in (("with a pickaxe (the mark)", [c for c in every if c["said"]]), ("no pickaxe that lasts (told)", [c for c in every if not c["said"]])):
        turning = [c for c in some if c["turns"] >= 6]
        stuck = [c for c in turning if c["t1"] - c["t0"] >= 1200 and c["y1"] - c["y0"] <= 3]
        print("  %s: %d climbs, %d with 6 turns or more; of those %d of 1,200 ticks or more and 3 up at most, %.1f minutes: %s" % (name, len(some), len(turning), len(stuck), sum(c["t1"] - c["t0"] for c in stuck) / 1200,
              ", ".join("%s %s %d (%.0f)" % (c["seed"], c["p"], c["t0"], (c["t1"] - c["t0"]) / 1200) for c in sorted(stuck, key=lambda c: c["t0"] - c["t1"])[:6])))
