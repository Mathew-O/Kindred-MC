"""Deaths beside the place a portal comes out, and who went through it after: exits.py RUN ... [-v]"""
import collections, sys
sys.dont_write_bytecode = True
sys.path[:0] = [__file__.rsplit("/", 1)[0] if "/" in __file__ else "."]
from company import *
BY = 24  # a death within this of the way out is beside it


def out(g, t):
    """Where it came out: its first place of the trip that is not where it stood in the portal at home."""
    a = g.place(t["player"], t["began"] - 1)[0]
    return next((p for u, p in g.at[t["player"]] if t["began"] <= u <= t["end"] and (a is None or math.dist(p, a) > 12)), None)


if __name__ == "__main__":
    G = games([a for a in sys.argv[1:] if a != "-v"]); T = []; none = 0
    for g in G:
        for t in sorted(g.trips, key=lambda t: t["began"]):
            e = out(g, t); none += e is None
            if e is None: continue
            d = next((p for u, p in g.at[t["player"]] if u == t["end"]), None) if t["ended"] == "died" else None
            before = [x for x in T if x["g"] is g and x["end"] <= t["began"] and math.dist(x["out"], e) <= 16]
            T.append(dict(t, g=g, out=e, by=bool(d and math.dist(d, e) <= BY), before=sum(x["by"] for x in before), quick=bool(d and math.dist(d, e) <= BY and t["ticks"] <= 2400), beforeq=sum(x["quick"] for x in before), last=before[-1]["by"] if before else None, times=len(before)))
    N = len(T); D = [t for t in T if t["ended"] == "died"]
    print("trips with the way out known", N, "; not known (gone within a step)", none, "; deaths", len(D), "; within %d of the way out: %d, of them within two minutes: %d" % (BY, sum(t["by"] for t in T), sum(t["quick"] for t in T)))
    H = lambda A: "%d trips, %d died, %d of them beside the way out; %.1f hours, %.1f deaths an hour" % (len(A), sum(t["ended"] == "died" for t in A), sum(t["by"] for t in A), sum(t["ticks"] for t in A)/HOUR, sum(t["ended"] == "died" for t in A)/max(sum(t["ticks"] for t in A)/HOUR, .001))
    print("a way out nobody of the three had died beside:", H([t for t in T if not t["before"]])); print("one where one had:", H([t for t in T if t["before"] == 1])); print("two or more:", H([t for t in T if t["before"] >= 2]))
    print("where the LAST through had died beside it:", H([t for t in T if t["last"]])); print("  died beside it within two minutes, ever:", H([t for t in T if t["beforeq"]]))
    B = [t for t in T if t["before"]]; print("games with any:", sorted({t["g"].path.split("/")[-3]+" "+t["seed"] for t in B}))
    for g in G:
        A = [t for t in T if t["g"] is g]; seen = []
        for t in A:
            s = next((s for s in seen if math.dist(s[0], t["out"]) <= 16), None)
            if s: s[1].append(t)
            else: seen.append((t["out"], [t]))
        for e, A in seen:
            if sum(t["by"] for t in A) >= 2: print("  ", g.path.split("/")[-3], g.seed, "out at", e, ":", ", ".join("%s %s%s after %.1f min" % (t["player"], t["ended"], " beside it" if t["by"] else "", t["ticks"]/1200) for t in A))
