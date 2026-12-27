"""The turn for home for food, and what they had: food.py RUN ... """
import collections, glob, json, sys
sys.dont_write_bytecode = True
sys.path[:0] = [__file__.rsplit("/", 1)[0] if "/" in __file__ else "."]
from ends import *
import near, kit
R, runs = [], [a for a in sys.argv[1:] if not a.startswith("-")]
mid = lambda v: sorted(v)[len(v)//2] if v else None
ALL = [dict(g=g, t=t) for g in games(runs) for t in g.trips]; near.ready(ALL)
for r in ALL:
    g, t = r["g"], r["t"]; q, at, goals = look(g, t); first, best = turned(t, goals); w = t["player"]
    line = next((x for v, x, _ in g.own[w] if v == t["began"] and "steps through the portal from overworld" in x), "")
    held = re.search(r"food held (.*?) \(", line)[1]; pts = sum(int(n)*kit.POINTS.get(x.strip().replace(" ", "_"), 0) for n, x in re.findall(r"(\d+) ([a-z ]+)", held if held != "none" else ""))
    f = [(u, int(m[1])) for u, x in q for m in [re.search(r"\bfood (\d+)\b", x)] if m and "food floor" not in x]
    h = [(u, float(m[1] or m[2])) for u, x in q for m in [re.search(r"\bhealth ([\d.]+)|\(([\d.]+) health\)", x)] if m]
    last = lambda a, u: next((v for w, v in reversed(a) if w <= u), None)
    r.update(q=q, at=at, first=first, best=best, pts=pts, held=held, food=last(f, first) if first else None, hp=last(h, first) if first else None, f=f)
F = [r for r in ALL if "seen" in r["at"]]
g_ = lambda A: len({r["g"].path for r in A})
print("ready going in:", collections.Counter(r["ready"] for r in F), "of the 48; of the rest of the trips:", collections.Counter(r["ready"] for r in ALL if r not in F))
print("food points in the bag going in, the 48: middle", mid([r["pts"] for r in F]), "; under 8:", sum(r["pts"] < 8 for r in F), "none:", sum(r["pts"] == 0 for r in F), "24 or more:", sum(r["pts"] >= 24 for r in F))
print("knew of a fortress going in (its stage within half a minute):", sum(r["at"]["seen"]-r["t"]["began"] <= 600 for r in F))
for name, X in (("the 48", F), ("all 127", ALL)):
    T = [r for r in X if r["first"] is not None]
    print("\n%s: asked home for food %d in %d games, ended %s" % (name, len(T), g_(T), dict(collections.Counter(r["t"]["ended"] for r in T))))
    print("  food at the first ask", sorted(collections.Counter(r["food"] for r in T).items(), key=str)); print("  at food 16 or 17:", sum(r["food"] in (16, 17) for r in T), "in", g_([r for r in T if r["food"] in (16, 17)]), "games; of them at 18 health or more:", sum(r["food"] in (16, 17) and (r["hp"] or 0) >= 18 for r in T), "at 10 or more", sum(r["food"] in (16, 17) and (r["hp"] or 0) >= 10 for r in T))
    print("  minutes in to the first ask: middle", round(mid([r["first"]-r["t"]["began"] for r in T])/1200, 1), "; from the ask to the end: home", round((mid([r["t"]["end"]-r["first"] for r in T if r["t"]["ended"] == "home"]) or 0)/1200, 1), "died", round((mid([r["t"]["end"]-r["first"] for r in T if r["t"]["ended"] == "died"]) or 0)/1200, 1))
    print("  no blaze seen by then:", sum("blaze seen" not in r["at"] or r["at"]["blaze seen"] > r["first"] for r in T), "; no brick walked:", sum("on it" not in r["at"] or r["at"]["on it"] > r["first"] for r in T))
print("\nby the food taken in, the 48: points, minutes to the first ask")
for lo, hi in ((0, 1), (1, 8), (8, 16), (16, 24), (24, 99)):
    X = [r for r in F if lo <= r["pts"] < hi]; T = [r for r in X if r["first"] is not None]
    print("  %d to %d: %d trips, %d asked, after %s min in the middle; blaze seen %d, rod %d" % (lo, hi-1, len(X), len(T), T and round(mid([r["first"]-r["t"]["began"] for r in T])/1200, 1), sum("blaze seen" in r["at"] for r in X), sum("rod in the bag" in r["at"] for r in X)))
print("\nthe ones home: blaze seen, and what that player's next trips did")
for r in F:
    if r["t"]["ended"] != "home": continue
    nx = [x for x in ALL if x["g"] is r["g"] and x["t"]["player"] == r["t"]["player"] and x["t"]["began"] > r["t"]["end"]]
    print("  ", r["g"].path.split("/")[-3], r["g"].seed, r["t"]["player"], r["t"]["began"], "furthest", NAMES[far(r["at"])], "|", "; ".join("%d: %s, %s" % (x["t"]["began"], NAMES[far(x["at"])] if x["at"] else "no fortress", x["t"]["ended"]) for x in nx[:3]) or "no later trip")
print("\nat the death, by the recordings: blocks, arrows, bow, pickaxe, food items")
B = []
for r in F:
    p = "%s/replays/world/%s-%d/replay.json" % (r["g"].path.rsplit("/", 1)[0], r["t"]["player"], next((d["tick"] for d in r["g"].deaths if d["player"] == r["t"]["player"] and abs(d["tick"]-r["t"]["end"]) < 60), -1))
    if r["t"]["ended"] != "died" or not os.path.exists(p): continue
    inv = json.load(open(p))["inventory"]; inv = json.loads(inv) if isinstance(inv, str) else inv; I = collections.Counter()
    for e in inv: I[e["stack"]["id"][10:]] += e["stack"].get("count", 1)
    s = lambda pat: sum(c for n, c in I.items() if re.search(pat, n)); B.append((s(r"cobble|^dirt|granite|diorite|andesite|tuff|netherrack|^stone$|deepslate|planks|blackstone|basalt"), s("^arrow$"), s("^bow$"), s("_pickaxe$"), s("^gold")))
print(len(B), "recorded; blocks: middle", mid([b[0] for b in B]), "under 16:", sum(b[0] < 16 for b in B), "; arrows and a bow:", sum(b[1] > 0 and b[2] > 0 for b in B), "; no pickaxe:", sum(b[3] == 0 for b in B))
print("\nthe 33 by what they had seen at the first ask, and by health then")
T = [r for r in F if r["first"] is not None]
def say(n, A): print("  %-34s %2d in %2d games: %s" % (n, len(A), g_(A), dict(collections.Counter(r["t"]["ended"] for r in A))))
nb = lambda r: "blaze seen" not in r["at"] or r["at"]["blaze seen"] > r["first"]
say("no blaze seen", [r for r in T if nb(r)]); say("a blaze seen", [r for r in T if not nb(r)])
for lo, hi in ((0, 10), (10, 18), (18, 21)): say("health %d to under %d" % (lo, hi), [r for r in T if lo <= (r["hp"] or 0) < hi]); say("   and no blaze seen", [r for r in T if lo <= (r["hp"] or 0) < hi and nb(r)])
say("food 16 or 17, no blaze seen", [r for r in T if r["food"] in (16, 17) and nb(r)])
say("not asked at all", [r for r in F if r["first"] is None])
print("\nwho killed the 32, in how many games, and the minutes at the furthest stage")
K = collections.defaultdict(list)
for r in F:
    if r["t"]["ended"] != "died": continue
    d = cause(next(x for u, x in r["q"] if x.startswith(" died at"))); m = re.search(r"(Blaze|Wither Skeleton|Magma Cube|Ghast|Piglin|Hoglin|Skeleton)", d); n = m[1] if m else "lava, a magma cube by it" if "lava" in d else d
    K[n].append(r)
for n, A in sorted(K.items(), key=lambda kv: -len(kv[1])): print("  %-26s %d in %d games; into lava %d; had been asked home %d; stages %s; minutes since the last new stage, middle %.1f" % (n, len(A), g_(A), sum("lava" in cause(next(x for u, x in r["q"] if x.startswith(" died at"))) for r in A), sum(r["first"] is not None for r in A), dict(collections.Counter(NAMES[far(r["at"])] for r in A)), mid([r["t"]["end"]-max(r["at"].values()) for r in A])/1200))
print("\nsteps from one stage to the next:")
for a, b in zip(NAMES, NAMES[1:]):
    A = [r for r in F if a in r["at"]]; B = [r for r in A if b in r["at"]]; print("  %s: %d; then %s: %d" % (a, len(A), b, len(B)))
for r in F: r["last"] = NAMES[far(r["at"])]
print("ended with the furthest stage at:", {n: (sum(r["last"] == n for r in F), sum(r["last"] == n and r["first"] is not None for r in F), g_([r for r in F if r["last"] == n and r["first"] is not None])) for n in NAMES}, "(trips, asked home, in games)")
print("no blaze ever seen:", sum("blaze seen" not in r["at"] for r in F), "in", g_([r for r in F if "blaze seen" not in r["at"]]), "games; asked home", sum("blaze seen" not in r["at"] and r["first"] is not None for r in F), "; minutes from the fortress known to the end, middle", round(mid([r["t"]["end"]-r["at"]["seen"] for r in F if "blaze seen" not in r["at"]])/1200, 1))
print("rate: ready", [(k, sum(r["t"]["ended"] == "died" for r in F if r["ready"] is k), sum(r["ready"] is k for r in F), sum("blaze seen" in r["at"] for r in F if r["ready"] is k)) for k in (True, False)])
if "--csv" in sys.argv:
    import csv
    with open(os.path.dirname(os.path.abspath(__file__)) + "/trips.csv", "w", newline="") as o:
        c = csv.writer(o, lineterminator="\n"); c.writerow("batch,seed,player,went_in,minutes,ended,killer,ready,food_points_in,food_held,furthest,fortress_known,on_it,blaze_seen,blaze_fought,blaze_down,rod,asked_home,food_then,health_then".split(","))
        m = lambda r, u: "" if u is None else round((u-r["t"]["began"])/1200, 1)
        for r in F: c.writerow([r["g"].path.split("/")[-3], r["g"].seed, r["t"]["player"], r["t"]["began"], round(r["t"]["ticks"]/1200, 1), r["t"]["ended"], cause(next((x for u, x in r["q"] if x.startswith(" died at")), "")), "yes" if r["ready"] else "no", r["pts"], r["held"], NAMES[far(r["at"])], *(m(r, r["at"].get(n)) for n in ("seen", "on it", "blaze seen", "blaze fought", "blaze down", "rod in the bag")), m(r, r["first"]), r["food"] if r["first"] else "", r["hp"] if r["first"] else ""])
