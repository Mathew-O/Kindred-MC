"""F-25c4gy: later lives that had all a shield takes and made none. none_made.py RUN ... [-v]"""
import sys
sys.dont_write_bytecode = True
H = __file__.rsplit("/", 1)[0] if "/" in __file__ else "."; sys.path.insert(0, H)
from shield import *
def fresh(v):
    """The first tick at which it held an iron (ore or ingot) and six planks' worth of wood, and for how long in all; the same with an ingot."""
    ing = 0; first = None; tot = 0; last = None; I = None
    sm = v["miles"].get("smelted")
    for x in v["walk"]:
        if last and last[1]: tot += x[0]-last[0]
        ok = x[2] >= 1 and x[4] >= 6; last = (x[0], ok)
        if ok and first is None: first = x[0]
        if ok and sm and x[0] >= sm and I is None: I = x[0]
    return first, tot, I
if __name__ == "__main__":
    say = "-v" in sys.argv; V = [v for r in sys.argv[1:] if r != "-v" for v in lives(r)]
    for v in V: walk(v)
    X = [v for v in V if v["n"] and "shield" not in v["miles"] and all(k in v["miles"] for k in ("wood", "pickaxe", "iron", "smelted"))]
    print(len(X))
    for v in X:
        f, tot, I = fresh(v); b = v["born"]; m = lambda t: None if t is None else round((t-b)/1200, 1)
        cr = next((x[0] for x in v["walk"] if x[6] == "the_nether"), None)
        print("\n#", v["run"].split("/")[-1], v["s"], v["p"], "life", v["n"], "woke", b, "lasted", m(v["end"]), "died" if v["dead"] else "END", "| wood", m(v["miles"]["wood"]), "pick", m(v["miles"]["pickaxe"]), "iron", m(v["miles"]["iron"]), "smelted", m(v["miles"]["smelted"]), "| iron and six planks at", m(f), "for", round(tot/1200, 1), "min; after smelting", m(I), "| crossed", m(cr))
        print("   made:", [(m(t), g[1]) for t, l in v["sp"] for g in [DONE.search(l)] if g and g[1] not in ("stick", "torch")])
        a = min([t for t in (f, v["miles"]["smelted"]) if t is not None]); g = []
        for t, l in v["sp"]:
            if t < a: continue
            q = re.search(r"goal at \S+ \S+ \S+: (.*)", l); s = re.sub(r"-?\d+", "N", q[1].split(" - ")[0])[:95] if q else None
            if s and (not g or g[-1][1] != s): g.append([t, s, 0])
        for i, x in enumerate(g): x[2] = (g[i+1][0] if i+1 < len(g) else v["end"])-x[0]
        c = collections.Counter()
        for t, s, d in g: c[s] += d
        print("   ", " | ".join("%s %.1f" % (s, d/1200) for s, d in c.most_common(9)))
        w = collections.Counter(re.sub(r"-?\d+", "N", re.sub(r"^.*Prepare makings", "makings", l))[:120] for t, l in v["sp"] if t >= a and "for shield" in l); print("    shield:", w.most_common(4))
        print("    death:", v["sp"][-1][1][:330] if v["dead"] else "-")
