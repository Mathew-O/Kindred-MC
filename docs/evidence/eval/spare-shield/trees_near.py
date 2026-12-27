"""F-25c4gy: as a later life at Prepare first goes for the shield's iron, how far is the last tree it took wood from, is it day, what wood has it. trees_near.py RUN ..."""
import sys
sys.dont_write_bytecode = True
H = __file__.rsplit("/", 1)[0] if "/" in __file__ else "."; sys.path.insert(0, H)
from shield import *
V = [v for r in sys.argv[1:] for v in lives(r)]; rows = []
for v in V: walk(v)
for v in V:
    if not v["n"]: continue
    pos = wp = None; wt = None; hit = None
    for t, l in v["sp"]:
        m = re.search(r"goal at (-?\d+) (-?\d+) (-?\d+)", l)
        if m: pos = tuple(map(int, m.groups()))
        m = re.search(r"picked up \d+ minecraft:(\w+)", l)
        if m and wood(m[1]) == 4: wp, wt = pos, t
        if re.search(r"makings → MINE_IRON .* for shield", l) and not hit: hit = (t, pos, wp, wt); break
    if not hit: continue
    t, p, q, u = hit; w = at(v, t, 4)
    rows.append(dict(v=v, t=t, wood=w, d=math.hypot(p[0]-q[0], p[2]-q[2]) if p and q else None, dy=q[1]-p[1] if p and q else None, day=t % 24000 < 12500, since=(t-u)/1200 if u else None, y=p[1] if p else None, got="shield" in v["miles"], none="smelted" in v["miles"] and "shield" not in v["miles"]))
print("later lives sent for the shield's iron at Prepare:", len(rows), "with a shield in the end", sum(r["got"] for r in rows))
short = [r for r in rows if r["wood"] < 6]; print("wood under six planks then:", len(short), "of them got one", sum(r["got"] for r in short), "| six or more:", len(rows)-len(short), "got one", sum(r["got"] for r in rows if r["wood"] >= 6))
for name, X in (("short of wood", short), ("... and smelted, no shield", [r for r in short if r["none"]])):
    k = [r for r in X if r["d"] is not None]
    for R in (16, 24, 48, 64): print(name, "last tree within", R, "across and 12 up or down:", sum(r["d"] <= R and abs(r["dy"]) <= 12 for r in k), "of", len(X), "| by day", sum(r["d"] <= R and abs(r["dy"]) <= 12 and r["day"] for r in k))
    print("   minutes since its last log:", med([r["since"] for r in k if r["since"] is not None]), "Y under 50:", sum((r["y"] or 99) < 50 for r in X))
fin = lambda r: (r["v"]["miles"]["shield"]-r["t"])/1200
print("minutes from there to the shield: wood short", med([fin(r) for r in short if r["got"]]), "wood in hand", med([fin(r) for r in rows if r["got"] and r["wood"] >= 6]))
