"""1. Deaths an hour in the Nether by company: near.py RUN ...   State at each STEP ticks: near (a mate within 32), far (one in, none within 32), alone."""
import collections, sys
sys.dont_write_bytecode = True
sys.path[:0] = [__file__.rsplit("/", 1)[0] if "/" in __file__ else "."]
from company import *
sys.path[:0] = [H + "/../deaths-reached/scripts"]


def state(g, w, t):
    m = g.mates(w, t)
    if not m: return "alone"
    if m[0][0] is None: return "unknown"
    return "near" if m[0][0] <= NEAR else "far"


def rows(G):
    """Each trip with its ticks by state, and by state within its first ten minutes; the state at its death, and 200 ticks before."""
    out = []
    for g in G:
        for t in g.trips:
            c, c10, n = collections.Counter(), collections.Counter(), collections.Counter()
            for u in range(t["began"], t["end"], STEP):
                s = state(g, t["player"], u); w = min(STEP, t["end"] - u); c[s] += w
                if u < t["began"] + 12000: c10[s] += w
                n[sum(1 for _ in g.mates(t["player"], u))] += w
            died = t["ended"] == "died"
            at = lambda b: state(g, t["player"], max(t["began"], t["end"] - b)) if died else None
            m = [x for x in g.mates(t["player"], max(t["began"], t["end"] - 1))] if died else []
            out.append(dict(g=g, t=t, c=c, c10=c10, n=n, died=died, s=at(1), s200=at(200), s600=at(600), m=m))
    return out


def ready(R):
    """A chestplate, a shield and 8 food points going in, as kit.py tells it; None where the crossing's line gives no kit."""
    import kit
    V = {}
    for r in R:
        run = r["g"].path.rsplit("/", 2)[0]
        if run not in V: V[run] = list(kit.lives(run))
        t = r["t"]; r["ready"] = None
        l = next((q for u, q, _ in r["g"].own[t["player"]] if u == t["began"] and "steps through the portal from overworld" in q), None)
        m = l and re.search(r"armour (\d+) piece\(s\) (\d+) point", l)
        if not m: continue
        held = re.search(r"food held (.*?) \(F-25c6j\)", l)[1]
        pts = sum(int(n)*kit.POINTS.get(x.strip().replace(" ", "_"), 0) for n, x in re.findall(r"(\d+) ([a-z ]+)", held if held != "none" else ""))
        plate = kit.bare.plate(int(m[1]), int(m[2]))
        if plate is None:
            v = next(v for v in V[run] if v["s"] == t["seed"] and v["p"] == t["player"] and v["born"] <= t["began"] <= v["end"])
            plate = any(u <= t["began"] and re.search(r"COMPLETED \[Craft (iron|golden) chestplate\]", x) for u, x in v["sp"])
        r["ready"] = bool(plate and "shield none" not in l and pts >= 8)


def table(title, R, which="c", when="s", states=("alone", "far", "near"), keep=lambda r: True, cap=None):
    R = [r for r in R if keep(r)]
    h, d = collections.Counter(), collections.Counter()
    for r in R:
        for s, v in r[which].items(): h[s] += v / HOUR
        if r["died"] and (cap is None or r["t"]["ticks"] <= cap): d[r[when]] += 1
    H1, D1 = sum(h.values()) - h["near"], sum(d.values()) - d["near"]
    r0 = D1 / H1 if H1 else 0; r1 = d["near"] / h["near"] if h["near"] else float("nan")
    p = fewer(d["near"], sum(d.values()), h["near"] / sum(h.values())) if h["near"] else float("nan")
    print("| %s | %s | %.2f | %.2f | %.2f | %.3f |" % (title, " | ".join("%.2f h, %d, %.2f" % (h[s], d[s], d[s]/h[s] if h[s] else 0) for s in states), r0, r1, r1/r0 if r0 else 0, p))
    return h, d


if __name__ == "__main__":
    G = games(sys.argv[1:]); R = rows(G)
    print("| | alone: hours, deaths, an hour | far | near | not near, an hour | near | near / not | p |\n|" + " --- |" * 8)
    table("**All**", R)
    table("state 200 ticks before the death", R, when="s200"); table("600 ticks before", R, when="s600")
    table("first ten minutes of each trip", R, "c10", cap=12000)
    L = sorted(R, key=lambda r: -r["c"]["near"])
    for k in (1, 3): table("the %d with the most near hours left out" % k, L[k:])
    L = sorted(R, key=lambda r: -r["t"]["ticks"])
    for k in (1, 3): table("the %d longest trips left out" % k, L[k:])
    for run in sorted({r["g"].path.split("/")[-3] for r in R}): table(run, [r for r in R if r["g"].path.split("/")[-3] == run])
    for s in sorted({r["t"]["seed"] for r in R}, key=int): table("without seed " + s, [r for r in R if r["t"]["seed"] != s])
    print("\nanyone else in, however far, against alone; by the kit of deaths-reached/kit-and-ready.md, first ten minutes, and at other distances")
    import kit
    ready(R)
    def pair(title, R, cap=None):
        h, d = [0., 0.], [0, 0]
        for r in R:
            c = r["c10"] if cap else r["c"]
            h[0] += c["alone"]/HOUR; h[1] += (sum(c.values())-c["alone"])/HOUR
            if r["died"] and (not cap or r["t"]["ticks"] <= cap): d[r["s"] != "alone"] += 1
        r0, r1 = d[0]/h[0], d[1]/h[1]
        print("| %s | %.2f h, %d, %.2f | %.2f h, %d, %.2f | %.2f | %.4f |" % (title, h[0], d[0], r0, h[1], d[1], r1, r1/r0, fewer(d[1], sum(d), h[1]/sum(h))))
    pair("all", R); pair("first ten minutes", R, 12000)
    pair("ready", [r for r in R if r["ready"]]); pair("not ready", [r for r in R if r["ready"] is False]); print("kit not said", sum(r["ready"] is None for r in R), "ready trips", sum(bool(r["ready"]) for r in R))
    L = sorted(R, key=lambda r: -(sum(r["c"].values())-r["c"]["alone"]))
    for k in (1, 3): pair("the %d with the longest company left out" % k, L[k:])
    for s in sorted({r["t"]["seed"] for r in R}, key=int): pair("without seed "+s, [r for r in R if r["t"]["seed"] != s])
    for far in (16, 32, 64, 96, 128, 200):
        h, d = 0, 0
        for r in R:
            t = r["t"]
            if r["c"]["alone"] == sum(r["c"].values()): continue
            for u in range(t["began"], t["end"], STEP):
                m = r["g"].mates(t["player"], u)
                if m and m[0][0] is not None and m[0][0] <= far: h += min(STEP, t["end"]-u)
            if r["died"] and r["m"] and r["m"][0][0] is not None and r["m"][0][0] <= far: d += 1
        print("within %d: %.2f hours, %d deaths, %.2f an hour" % (far, h/HOUR, d, d/(h/HOUR) if h else 0))
    n, d = collections.Counter(), collections.Counter()
    for r in R:
        for k, v in r["n"].items(): n[k+1] += v/HOUR
        if r["died"]: d[len(r["m"])+1] += 1
    print("\nin the Nether at once, player-hours and deaths:", {k: (round(n[k], 1), d[k]) for k in sorted(n)})
    print("near stretches: trips with any", sum(r["c"]["near"] > 0 for r in R), "of", len(R), "; most near minutes", [(r["g"].path.split("/")[-3], r["t"]["seed"], r["t"]["player"], round(r["c"]["near"]/1200), "of", round(r["t"]["ticks"]/1200), r["t"]["ended"]) for r in sorted(R, key=lambda r: -r["c"]["near"])[:12]])
    print("deaths near or with one in:", [(r["g"].path.split("/")[-3], r["t"]["seed"], r["t"]["player"], r["t"]["end"], r["s"], r["s200"], [(m[1], m[0] and round(m[0])) for m in r["m"]]) for r in R if r["died"] and r["m"]])
