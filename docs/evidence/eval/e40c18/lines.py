"""The counts of e40c18's card that no other script gives: lines.py RUN ...      a RUN holds SEED/console.txt and SEED/replays

- blaze: a fight with a blaze that ends "The fight broke off" with no "fight: N hits" of that player since it began, or N = 0; and
  the player's death by a blaze within 1,200 ticks after.
- F-25c6n31: ways through to the Nether with "pickaxes none", of all, in the order of the games' ticks within each seed.
- same ore: goals "Back to where it saw iron ore at X" or a walk to it, begun anew 7 times or more within 3,600 ticks
  for one ore by one player; the most in any such stretch.
- F-25c4bi2: kept moments of a stuck spell with three "Pick up food" walks done in their log, by how many had all 36 slots taken;
  its two lines; and minutes at food 0 from its "leaves" line on, while that line is said again within 1,200 ticks.
- F-25c6k41, F-25c6k40, F-25c4ft: their lines, by game; k41's are spells, one player's lines within 1,200 ticks together."""
import collections
import glob
import json
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path[:0] = [str(Path(__file__).resolve().parents[1] / "deaths-reached" / "scripts")]
from facts import NAMES, read  # noqa: E402


def one(f):
    log, tick = read(str(f))
    r = collections.defaultdict(list)
    for p in NAMES:
        began = hits = None
        hung, ore, last, leaves = [], collections.defaultdict(list), None, []
        k41 = -9e9
        for i, x in enumerate(log):
            if p not in x[:120]:
                continue
            t = None
            if re.match(p + r" fight starts with ", x):
                began, hits = "with blaze" in x, 0
            m = re.match(p + r" fight: (\d+) hits", x)
            if m:
                hits = int(m[1])
            if began and re.match(p + r" fight ends BLOCKED \(The fight broke off\)", x):
                t = tick(i)
                if not hits:
                    r["blaze"].append((p, t))
                    hung.append(t)
                began = None
            if re.match(p + r" steps through the portal from overworld", x):
                r["crossing"].append((p, tick(i), "pickaxes none" in x))
            m = re.match(p + r" goal at \S+ \S+ \S+: .*?iron ore (?:it saw )?at (-?\d+, -?\d+, -?\d+)", x)
            goal = m[1] if m else None
            if goal and goal != last:
                ore[goal].append(tick(i))
            if re.match(p + r" goal at ", x):
                last = goal
            if re.match(p + r" died at ", x):
                t = tick(i)
                if "Blaze" in x and any(0 <= t - h <= 1200 for h in hung):
                    r["blaze death"].append((p, t))
            if x.startswith("F-25c6k41: " + p):
                t = tick(i)
                if t - k41 > 1200:
                    r["k41"].append((p, t))
                k41 = t
            if x.startswith("F-25c4bi2: %s leaves" % p):
                leaves.append((tick(i), "food 0" in x))
            for name in ("F-25c4bi2: %s threw", "F-25c6k40: %s", "F-25c4ft: %s opens its own"):
                if x.startswith(name % p):
                    r[name.split(":")[0] + (" threw" if "threw" in name else "")].append((p, tick(i)))
        for o, ts in ore.items():
            n, at = max((sum(a <= b < a + 3600 for b in ts), a) for a in ts)
            if n >= 7:
                r["ore"].append((p, at, o, n))
        r["bi2 leaves"] += [(p, t) for t, _ in leaves]
        r["bi2 at food 0, min"].append(sum(b - a for (a, z), (b, _) in zip(leaves, leaves[1:]) if z and b - a <= 1200) / 1200)
    for j in glob.glob(str(f.parent / "replays" / "*" / "*" / "replay.json")):
        d = json.load(open(j))
        if d["kind"] == "spell" and " ".join(d["log"]).count("native_goto COMPLETED [Pick up food]") >= 3:
            r["on food"].append((d["player"], d["tick"], sum(s["slot"] < 36 for s in d["inventory"])))
    return r


if __name__ == "__main__":
    for run in sys.argv[1:]:
        G = {f.parent.name: one(f) for f in sorted(Path(run).glob("*/console.txt"))}
        total = lambda k: sum(len(g[k]) for g in G.values())
        by = lambda k: {s: len(g[k]) for s, g in G.items() if g[k]}
        print(Path(run).name)
        print("  blaze fights broken off with no blow: %d %s; deaths by one within 1,200 ticks: %s" % (total("blaze"), by("blaze"), {s: g["blaze death"] for s, g in G.items() if g["blaze death"]}))
        none = {s: [c[:2] for c in g["crossing"] if c[2]] for s, g in G.items()}
        print("  F-25c6n31: %d of %d crossings with no pickaxe %s" % (sum(map(len, none.values())), total("crossing"), {s: v for s, v in none.items() if v}))
        print("  the same iron ore 7 times or more in 3,600 ticks: %d %s" % (total("ore"), {s: g["ore"] for s, g in G.items() if g["ore"]}))
        full = [(s, *x) for s, g in G.items() for x in g["on food"]]
        print("  F-25c4bi2: stuck on food in %d kept moments, %d with all 36 slots taken; lines: threw %d, leaves %d; at food 0 by its line %.1f min" % (
            len(full), sum(x[3] == 36 for x in full), total("F-25c4bi2 threw"), total("bi2 leaves"), sum(sum(g["bi2 at food 0, min"]) for g in G.values())))
        print("  F-25c6k41: %d spells %s; F-25c6k40: %d lines; F-25c4ft: %d walls opened" % (total("k41"), by("k41"), total("F-25c6k40"), total("F-25c4ft")))
