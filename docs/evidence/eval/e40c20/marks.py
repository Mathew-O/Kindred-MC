"""e40c20's marks that had no script: marks.py RUN ... [-v]      a RUN holds SEED/{console.txt,replays}

From the consoles, ticks by the last line that names one; what is listed is read by hand before it counts.
- F-25c4gb: "Cast: step closer" and "Cast: dig along to the frame" by turns, a player and frame search (turns no more than 1,200 ticks apart).
- F-25c4hs: the rock over a source opened: breaks whose claim ran out, "nothing was broken", are what digging obsidian by hand looks like.
- F-25c4hq: a cast's own block refused for something in the way, and whether that cell was set later.
- F-25c4hk, F-25c4hp: frames given up, the most obsidian cast in one plane within 7, the reason; the rows' lines.
- F-25c6i34: health lost while "waiting for a feasible step" in the Nether, with a blaze in the lines' "sees" or fought in the 200 ticks before; deaths within 1,200 ticks of "passes over".
- F-25c6n36: deaths whose kept moment has the player in lava one deep, a block for it in the hotbar.
- Rods: who came home with one."""
import collections, json, math, re, sys
from pathlib import Path

OWN = re.compile(r"\]: (?:F-\w+(?: [a-z ]+)?: )?(Kindred|Sol|Echo)\b(.*)")
XYZ = r"(-?\d+), (-?\d+), (-?\d+)"
STEP = re.compile(r"cobblestone|cobbled_deepslate|netherrack|dirt|andesite|diorite|granite|tuff|blackstone|basalt|^stone$|deepslate$")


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
    turn, cast, hp, wait, blaze, passed, refused = {}, collections.defaultdict(list), {}, {}, {}, {}, {}

    def turns_end(p):
        a = turn.pop(p, None)
        if a and a["n"] >= 10:
            out["F-25c4gb"].append((p, a["from"], a["to"], a["n"], "turns"))

    def wait_end(p, t, dead=False):
        a = wait.pop(p, None)
        if a:
            lost = a["hp"] - (0 if dead else hp.get(p, a["hp"]))
            if (a["blaze"] or t - blaze.get(p, -9999) <= 200) and lost > 0:
                out["F-25c6i34"].append((p, a["from"], t - a["from"], "ticks", round(lost, 1), "health"))

    for t, p, s, x in lines(path):
        m = re.search(r"F-25c(4hg|4hk back|4hk lets go|4hk reach|4hp takes up again|4hp gives the moulds free|4hp|4hq|4hs|4gb lets go|4gb mends|4gb stays|4hv|6i34|6n36)\b", x)
        if m:
            rows["F-25c" + m[1]] += 1
        if "F-25c6i34" in x:
            passed[p] = t
        if "home with its rods" in x:
            out["home with a rod"].append((p, t, s.strip()[:70]))
        if re.search(r"[Bb]laze", s) and re.search(r"sees \{[^}]*blaze|fight .*blaze|Fight blaze|blaze's", s):
            blaze[p] = t
            if p in wait:
                wait[p]["blaze"] = True
        m = re.search(r"health ([\d.]+)", s) or re.search(r"\(([\d.]+) health", s)
        if m:
            hp[p] = float(m[1])
        g = re.match(r" goal at (-?\d+) (-?\d+) (-?\d+): (.*)", s)
        if g:
            wait_end(p, t)
            if "waiting for a feasible step" in g[4] and re.search(r"Fortress|Blaze rods|Return", g[4]) and p in hp:
                wait[p] = {"from": t, "hp": hp[p], "blaze": False}
            kind = "closer" if "Cast: step closer" in g[4] else "along" if "Cast: dig along to the frame" in g[4] else None
            if kind:
                a = turn.get(p)
                if a and t - a["to"] > 1200:
                    turns_end(p); a = None
                a = turn.setdefault(p, {"from": t, "to": t, "n": 0, "last": kind})
                a["n"] += a["last"] != kind; a["last"] = kind; a["to"] = t
        m = re.search(r"native_place (\w+).*\[(Cast: [^\]]*?at %s)" % XYZ, s)
        if m:
            cell = tuple(map(int, m.group(3, 4, 5)))
            if m[1] == "COMPLETED":
                refused.pop((p, cell), None)
            elif "in the way" in s:
                refused[p, cell] = (t, re.search(r"in the way: ([^)]*)", s)[1])
        if "open the rock over" in s and "native_break BLOCKED" in s:
            out["F-25c4hs"].append((p, t, s.strip()[:60]))
        m = re.search(r"Cast obsidian at %s" % XYZ, s)
        if m and "COMPLETED" in s:
            cast[p].append(tuple(map(int, m.groups())))
        m = re.search(r"gives up the frame site at %s: (.*)" % XYZ, s)
        if m:
            at, planes = tuple(map(int, m.group(1, 2, 3))), collections.defaultdict(set)
            for c in cast[p]:
                if math.dist(c, at) <= 7:
                    planes["x", c[0]].add(c); planes["z", c[2]].add(c)
            n = max(map(len, planes.values()), default=0)
            if n >= 6:
                out["frames given up with 6 or more"].append((p, t, n, m[4][-90:]))
        if s.startswith(" died at"):
            wait_end(p, t, True); turns_end(p)
            if t - passed.get(p, -9999) <= 1200:
                out["F-25c6i34, dead after it passed over"].append((p, t, t - passed[p]))
            hp.pop(p, None)
    for p in ("Kindred", "Sol", "Echo"):
        turns_end(p)
    for (p, cell), (t, what) in refused.items():
        out["F-25c4hq"].append((p, t, cell, what, "never set after"))
    for d in sorted((path.parent / "replays" / "world").glob("*/replay.json")):
        r = json.load(open(d))
        if r["kind"] != "death" or "ether" not in r["dimension"]:
            continue
        text = (d.parent / "replay.snbt").read_text()
        blocks = {tuple(map(int, b.group(1, 2, 3))): b[4] for b in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)', text)}
        a = tuple(math.floor(v) for v in r["at"]); near = [(a[0], a[1] + i, a[2]) for i in (-1, 0, 1)]
        bar = [i["stack"]["id"][10:] for i in r["inventory"] if i.get("slot", 99) < 9 and STEP.search(i["stack"]["id"][10:])]
        if blocks.get(near[1]) == "lava" or "lava" in str(r.get("cause")) or "burn" in str(r.get("cause")):
            out["F-25c6n36, to read"].append((r["player"], r["tick"], [blocks.get(c, "-") for c in near], "one deep" if blocks.get(near[1]) == "lava" and blocks.get(near[0]) != "lava" and blocks.get(near[2]) != "lava" else "", bar[:3]))
    return out, rows


if __name__ == "__main__":
    for run in [a for a in sys.argv[1:] if a != "-v"]:
        n, games, rows, lost = collections.Counter(), collections.defaultdict(set), collections.Counter(), 0
        for path in sorted(Path(run).glob("*/console.txt")):
            out, r = read(path); rows += r
            for k, v in out.items():
                n[k] += len(v); games[k].add(path.parent.name)
                lost += sum(x[4] for x in v) if k == "F-25c6i34" else 0
                if "-v" in sys.argv:
                    for x in v[:14]:
                        print("  ", path.parent.name, k, x)
        print(run)
        for k in sorted(n):
            print("  %-40s %4d in %d games" % (k, n[k], len(games[k])))
        print("   F-25c6i34, health lost in all %.1f; lines: %s" % (lost, dict(rows)))
