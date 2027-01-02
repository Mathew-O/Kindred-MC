"""e40c19's marks that had no script: marks.py RUN ... [-v]      a RUN holds SEED/console.txt

Read from the consoles alone, so what is listed is read by hand before it counts. Ticks are those of the last line that names one.
- A spell: steps called off for the hazard, no more than 60 ticks apart. F-25c6n34: one in which lava touched the player or was at its feet, and two or more
  fights or steps back from a mob were cut. F-25c6i28: one of ten or more steps called off with the player alight and lava not touched.
- F-25c6p19: a surplus drop given under 10 health within 100 ticks of a fight, a step back or a mob's hit. Health is the last the lines named, no older than 200 ticks.
- F-25c4du2: frames given up because nothing held harvests a block, and the most obsidian cast in one plane within 7 of it.
- F-25c4hn: an empty furnace picked up again within 1,200 ticks of being set down with nothing put in it or taken from it; the row's own lines.
- F-25c4ey4: walks to water ended for want of a rod can't be told from others without one: every "no water to fish there", and the row's lines.
- F-25c6n35, F-25c6n40: first touches of lava with a walk in charge and no fight in 100 ticks; Nether deaths with lava in their last 300 ticks and a fight in the 200 before it. Whether a hop was in it is read from the recordings.
- F-25c4eo6, F-25c6k45, F-25c6k48, F-25c6i17a, F-25c6i33, F-25c6k24c, F-22c235, F-25c6p9: how often their lines come."""
import collections, math, re, sys
from pathlib import Path

WHO = ("Kindred", "Sol", "Echo")
OWN = re.compile(r"\]: (?:F-\w+: )?(Kindred|Sol|Echo)\b(.*)")
ROWS = ("F-25c4eo6", "F-25c6k45", "F-25c6k48", "F-25c6i17a", "F-25c6i33", "F-25c6k24c", "F-22c235", "F-25c6p9", "F-25c6n34", "F-25c6i28", "F-25c6p19",
        "F-25c6n35", "F-25c6n40", "F-25c4du2", "F-25c4hn", "F-25c4ey4", "F-25c4ea2", "F-25c4ho")
FIGHT = re.compile(r"fight starts|fight ends|native_(fight|retreat)|goal at .*(Fight|Back off)|hurt fast.*by (?!lava|onFire|inFire|fall)")


def lines(path):
    t = 0
    for x in open(path, errors="replace"):
        m = re.search(r"asked again at tick (\d+)|\(tick (\d+)[,)]", x)
        if m:
            t = max(t, int(m[1] or m[2]))
        m = OWN.search(x)
        if m:
            yield t, m[1], m[2], x


def read(path):
    out = collections.defaultdict(list); rows = collections.Counter()
    spell, health, fought, cast, furnace, touched, walk = {}, {}, {}, collections.defaultdict(list), {}, {}, {}
    swaps = collections.Counter()

    def spell_end(p):
        a = spell.pop(p, None)
        if a and a["lava"] and a["fights"] >= 2:
            out["F-25c6n34"].append((p, a["from"], a["to"], a["fights"], "fights or steps back cut"))
        if a and not a["lava"] and a["fire"] and a["n"] >= 10:
            out["F-25c6i28"].append((p, a["from"], a["to"], a["n"], "called off"))

    for t, p, s, x in lines(path):
        for r in ROWS:
            if r + ":" in x or r + ")" in x:
                rows[r] += 1
        if p in spell and t - spell[p]["to"] > 60:
            spell_end(p)
        m = re.search(r"health ([\d.]+)", s) or re.search(r"\(([\d.]+) health", s)
        if m:
            health[p] = (t, float(m[1]))
        if re.search(r"in lava at|lava at its feet|by [^;]*\blava \d", s):
            if t - touched.get(p, -9999) > 300 and walk.get(p, ("", 0))[0] == "goto" and t - fought.get(p, -9999) > 100:
                out["F-25c6n35"].append((p, t, "lava with the walk in charge", walk[p][1][:60]))
            touched[p] = t
        if "CANCELLED: Hazard/threat detected" in s and not s.startswith(" fight ends"):
            a = spell.setdefault(p, {"from": t, "to": t, "n": 0, "fights": 0, "lava": t - touched.get(p, -9999) <= 20, "fire": False})
            a["n"] += 1; a["to"] = t
            a["fights"] += bool(re.search(r"native_(fight|retreat) |\[Back off", s))
        if p in spell:
            spell[p]["lava"] |= touched.get(p) == t
            spell[p]["fire"] |= bool(re.search(r"alight|onFire", s))
        g = re.match(r" goal at (-?\d+) (-?\d+) (-?\d+): (.*)", s)
        if g:
            step = g[4].split(" - ", 1)[-1]
            walk[p] = ("goto" if re.search(r"^(Walk|Back to|Explore|Make a way.*walk on|Back through)", step) else "other", step)
            if "Drop surplus" in g[4] and p in health and health[p][1] < 10 and t - health[p][0] <= 200 and t - fought.get(p, -9999) <= 100:
                out["F-25c6p19"].append((p, t, health[p][1], step[:40]))
        if FIGHT.search(s):
            fought[p] = t
        m = re.search(r"Cast obsidian at (-?\d+), (-?\d+), (-?\d+)", s)
        if m and "COMPLETED" in s:
            cast[p].append(tuple(map(int, m.groups())))
        m = re.search(r"gives up the frame site at (-?\d+), (-?\d+), (-?\d+): (.*)", s)
        if m and "nothing it holds harvests it" in s:
            at, planes = tuple(map(int, m.group(1, 2, 3))), collections.defaultdict(set)
            for c in cast[p]:
                if math.dist(c, at) <= 7:
                    planes["x", c[0]].add(c); planes["z", c[2]].add(c)
            out["F-25c4du2"].append((p, t, max(map(len, planes.values()), default=0), "cast", m[4][:70]))
        if re.search(r"native_place COMPLETED \[Place a furnace", s):
            furnace[p] = t
        elif re.search(r"native_smelt|Wait by the furnace|Take smelted", s):
            furnace.pop(p, None)
        elif re.search(r"native_break COMPLETED \[Pick up (the )?furnace", s) and t - furnace.pop(p, -9999) <= 1200:
            swaps[p] += 1
        if "no water to fish there" in s:
            out["F-25c4ey4"].append((p, t, s.strip()[:40]))
        if s.startswith(" died at"):
            if t - touched.get(p, -9999) <= 300 and "the_nether" not in s:
                out["F-25c6n40, to read"].append((p, t, s.split(": ", 1)[-1][:60], "a fight %d ticks before" % (t - fought.get(p, -9999))))
            spell_end(p)
            for d in (furnace, touched):
                d.pop(p, None)
    for p in WHO:
        spell_end(p)
    if swaps:
        out["F-25c4hn"].append(dict(swaps))
    return out, rows


if __name__ == "__main__":
    for run in [a for a in sys.argv[1:] if a != "-v"]:
        n, games, rows = collections.Counter(), collections.defaultdict(set), collections.Counter()
        for path in sorted(Path(run).glob("*/console.txt")):
            out, r = read(path); rows += r
            for k, v in out.items():
                n[k] += len(v); games[k].add(path.parent.name)
                if "-v" in sys.argv:
                    for x in v[:12]:
                        print("  ", path.parent.name, k, x)
        print(run)
        for k in sorted(n):
            print("  %-20s %4d in %d games" % (k, n[k], len(games[k])))
        print("   lines:", dict(rows))
