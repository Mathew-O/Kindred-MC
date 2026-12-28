"""e40c21's marks that had no script: marks.py RUN ... [-v]      a RUN holds SEED/console.txt

From the consoles, ticks by the last line that names one; what is listed is read by hand before it counts.
- F-25c4ia: hazard spells of over 600 ticks, and one that a death or the game's end cut off, by its first line.
- F-25c6i35a: rods left with no slot free; drop cells set aside after three walks, one or more of them ended in the cell; throws for a drop.
- F-25c6k52: times sent to one stand by a lit portal ("no head room over it"), and whether the player was through a portal within 3,600 ticks of the last.
- F-22c242: the last sums each player told, a restart begins them anew.
- F-22c265: a clutch's water poured, its place not found.
- Treed spells with a baby hoglin.
- Deaths within 1,200 ticks of a line of F-25c4hx, F-25c4eo7, F-25c6k50."""
import collections, re, sys
from pathlib import Path

NAME = re.compile(r"\]: (?:.*?)\b(Kindred|Sol|Echo)\b(.*)")
TICK = re.compile(r"asked again at tick (\d+)|\(tick (\d+)[,)]")


def read(path):
    out, seen, t = collections.defaultdict(list), collections.Counter(), 0
    spell, sent, sums, new = {}, {}, {}, {}
    for x in open(path, errors="replace"):
        m = TICK.search(x)
        if m:
            t = max(t, int(m[1] or m[2]))
        m = NAME.search(x)
        if not m:
            continue
        p, s = m[1], m[2]
        m = re.search(r"hazard spell at (.*?) in \w+: trigger", s)
        if m:
            spell[p] = (t, m[1])
        m = re.search(r"hazard spell over at (.*?) after (\d+) ticks", s)
        if m:
            spell.pop(p, None)
        if m and int(m[2]) > 600:
            out["F-25c4ia: hazard spell over 600"].append((p, t, m[1], int(m[2])))
        for row in ("F-25c4hx", "F-25c4eo7", "F-25c6k50", "F-25c6k52", "F-25c6i35a", "F-25c4ia", "F-22c242"):
            if row + ":" in x:
                seen[row] += 1
                if row in ("F-25c4hx", "F-25c4eo7", "F-25c6k50"):
                    new[p, row] = t
        if "F-25c6i35a:" in x and re.search(r"(leaves|passes by) \d+ blaze_rod", s):
            out["F-25c6i35a: rod left"].append((p, t, s.strip()[:120]))
        if re.search(r"F-25c6i35a: \w+ threw", x):
            out["F-25c6i35a: threw for a drop"].append((p, t, s.strip()[:120]))
        if "F-22c265:" in x and "its place not found" in s:
            out["F-22c265: its place not found"].append((p, t, s.strip()[:100]))
        m = re.search(r"sets aside the drop's cell at (.*?) after (\d+) pick-up walks", s)
        if m:
            inside = len(re.findall(r"pick-up walk ended, feet [^;]*? in its cell", s))
            if inside:
                out["F-25c6i35a: cell set aside, 1 or more ended in it"].append((p, t, m[1], int(m[2])))
        m = re.search(r"walks to (.*?) to step up into the portal at (.*?), no head room over it", s)
        if m:
            a = sent.setdefault((p, m[1]), {"n": 0, "from": t, "through": None})
            a["n"] += 1; a["to"] = t
        m = re.search(r"steps through the portal from (\w+)", s)
        if m:
            for (q, _), a in sent.items():
                if q == p and a["through"] is None and t - a["to"] <= 3600:
                    a["through"] = t
        if re.search(r"treed spell at .*baby hoglin", s):
            out["treed by a baby hoglin"].append((p, t, s.strip()[:110]))
        m = re.search(r"so far: (\d+) blocks set against a face in sight.*?: (\d+) refused, (\d+) set elsewhere than asked, (.*?)(?: \(tick|$)", s)
        if m:
            sums.setdefault(p, []).append((int(m[1]), int(m[2]), int(m[3]), m[4]))
        if s.startswith(" died at"):
            if p in spell and t - spell[p][0] > 600:
                out["F-25c4ia: hazard spell over 600"].append((p,) + spell[p] + ("dead after", t - spell[p][0]))
            spell.pop(p, None)
            for (q, row), at in new.items():
                if q == p and t - at <= 1200:
                    out[row + ": dead within 1,200 of its line"].append((p, t, t - at))
    for p, a in spell.items():
        if t - a[0] > 600:
            out["F-25c4ia: hazard spell over 600"].append((p,) + a + ("to the end of the game", t - a[0]))
    for (p, stand), a in sent.items():
        out["F-25c6k52: 20 or more to one stand" if a["n"] >= 20 else "F-25c6k52: sent to a stand, under 20"].append((p, a["from"], stand, a["n"], "through at %s" % a["through"]))
    for p, told in sums.items():
        # A sum lower than the one before it is a restart's: the one before it is kept too.
        for a, b in zip(told, told[1:] + [(-1,)]):
            if b[0] < a[0]:
                out["F-22c242: sums"].append((p, 0) + a)
    return out, seen


if __name__ == "__main__":
    for run in [a for a in sys.argv[1:] if a != "-v"]:
        n, games, seen = collections.Counter(), collections.defaultdict(set), collections.Counter()
        for path in sorted(Path(run).glob("*/console.txt")):
            out, r = read(path); seen += r
            for k, v in out.items():
                n[k] += len(v); games[k].add(path.parent.name)
                if "-v" in sys.argv:
                    for x in v[:14]:
                        print("  ", path.parent.name, k, x)
        print(run)
        for k in sorted(n):
            print("  %-52s %4d in %d games" % (k, n[k], len(games[k])))
        print("   lines:", dict(seen))
