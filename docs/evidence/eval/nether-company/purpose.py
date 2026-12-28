"""3. What each trip was for and brought back: purpose.py RUN ... [-v]"""
import collections, sys
sys.dont_write_bytecode = True
sys.path[:0] = [__file__.rsplit("/", 1)[0] if "/" in __file__ else "."]
from company import *
GOAL = re.compile(r" goal at -?\d+ -?\d+ -?\d+: (.*)")
HOME = "Back through the portal for food"


def look(g, t):
    w, a, b = t["player"], t["began"], t["end"]; q = [(u, x) for u, x, _ in g.own[w] if a <= u <= b]
    gl = [(u, m[1]) for u, x in q for m in [GOAL.match(x)] if m]
    got = collections.Counter()
    for u, x in q:
        m = re.search(r"picked up (\d+) minecraft:(blaze_rod|ender_pearl|gold_nugget|gold_ingot|\w*porkchop)$", x)
        if m: got[m[2]] += int(m[1])
    line = next((x for u, x in q if "steps through the portal from overworld" in x), "")
    home = next((u - a for u, x in gl if HOME in x), None)
    prev = [d["tick"] for d in g.deaths if d["player"] == w and d["tick"] <= a and d["world"] == "the_nether"]
    return dict(got=got, fortress=any("End: Blaze rods" in x for _, x in gl), home=home, bag=re.search(r"food held (.*?) \(F-25c6j\)", line)[1] if "food held" in line else "?",
                hp=t["health_in"], food=t["food_in"], after=a - prev[-1] if prev else None, recover=sum("Recover" in x for _, x in gl))


if __name__ == "__main__":
    G = games([a for a in sys.argv[1:] if a != "-v"]); T = [dict(t, g=g, **look(g, t)) for g in G for t in g.trips]; N = len(T)
    say = lambda what, A: print("%-78s %3d (%.0f%%), %s; %.1f hours" % (what, len(A), 100*len(A)/N, dict(collections.Counter(t["ended"] for t in A)), sum(t["ticks"] for t in A)/HOUR))
    say("all trips", T); say("saw or knew a fortress there", [t for t in T if t["fortress"]])
    say("took a rod", [t for t in T if t["got"]["blaze_rod"]]); say("took a pearl", [t for t in T if t["got"]["ender_pearl"]]); say("neither", [t for t in T if not t["got"]["blaze_rod"] and not t["got"]["ender_pearl"]])
    say("came home with a rod or a pearl of that trip", [t for t in T if t["ended"] == "home" and (t["got"]["blaze_rod"] or t["got"]["ender_pearl"])])
    say("a goal to recover its own things", [t for t in T if t["recover"]]); say("the next trip after its own death in the Nether", [t for t in T if t["after"] is not None])
    held = []
    for t in T:
        m = [w for w in WHO if w != t["player"] for y in T if y["g"] is t["g"] and y["player"] == w and y["got"]["blaze_rod"] and y["ended"] == "home" and y["end"] <= t["began"]]
        if m: held.append(t)
    say("began when a teammate had brought a rod home", held)
    for k in (0, 1, 3, 10): say("its own plan wanted it home for food within %d minutes of going in" % k, [t for t in T if t["home"] is not None and t["home"] <= max(20, k*1200)])
    say("  the same within one minute, nothing in the bag to eat", [t for t in T if t["home"] is not None and t["home"] <= 1200 and t["bag"] == "none"])
    say("home again within a minute", [t for t in T if t["ended"] == "home" and t["ticks"] <= 1200]); say("dead within a minute", [t for t in T if t["ended"] == "died" and t["ticks"] <= 1200]); say("dead within two minutes", [t for t in T if t["ended"] == "died" and t["ticks"] <= 2400])
    e = [t for t in T if t["home"] is not None and t["home"] <= 1200 or t["ended"] == "home" and t["ticks"] <= 1200]
    say("home for food within a minute, or home within one: any", e); say("  of these with neither rod nor pearl", [t for t in e if not t["got"]["blaze_rod"] and not t["got"]["ender_pearl"]]); say("  and no fortress seen", [t for t in e if not t["fortress"]])
    say("nothing to eat in the bag going in", [t for t in T if t["bag"] == "none"])
    if "-v" in sys.argv:
        for t in T: print(t["g"].path.split("/")[-3], t["seed"], t["player"], t["began"], t["ended"], round(t["ticks"]/1200, 1), "in: health", t["hp"], "food", t["food"], "bag", t["bag"], "| home wanted after", t["home"] is not None and round(t["home"]/1200, 1), "fortress", t["fortress"], dict(t["got"]))
    import exits
    seen = []
    for t in sorted(T, key=lambda t: (t["g"].path, t["began"])):
        o = exits.out(t["g"], t); d = next((p for u, p in t["g"].at[t["player"]] if u == t["end"]), None) if t["ended"] == "died" else None
        t["again"] = o is not None and any(x is t["g"] and end <= t["began"] and math.dist(p, o) <= 16 for x, end, p in seen)
        if o and d and math.dist(d, o) <= exits.BY and t["ticks"] <= 2400: seen.append((t["g"], t["end"], o))
    say("through a way out one of the three had died beside within two minutes", [t for t in T if t["again"]])
    say("that, or turned round within a minute", [t for t in T if t["again"] or any(t is x for x in e)])
    H = lambda A: (len(A), sum(t["ended"] == "died" for t in A), sum(t["ticks"] for t in A)/HOUR)
    for n, A in (("nothing to eat in the bag", [t for t in T if t["bag"] == "none"]), ("something to eat", [t for t in T if t["bag"] != "none"])): print(n, "trips %d, deaths %d, hours %.1f, an hour %.2f" % (*H(A), H(A)[1]/H(A)[2]))
    print("dead within a minute:")
    for t in T:
        if t["ended"] == "died" and t["ticks"] <= 1200:
            d = min((d for d in t["g"].deaths if d["player"] == t["player"]), key=lambda d: abs(d["tick"]-t["end"])); print("  ", t["g"].path.split("/")[-3], t["seed"], t["player"], d["tick"], d["death"], "| in: health", t["hp"], "food", t["food"], "bag", t["bag"], "| after", t["ticks"], "ticks")
