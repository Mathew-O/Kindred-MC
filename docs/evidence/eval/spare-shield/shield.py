"""A spare shield where it wakes (F-25c4gx): does a shield help a later life, how long does it take, could one have been left? shield.py RUN ... ; reads lives as deaths-reached/scripts/kit.py does."""
import sys
sys.dont_write_bytecode = True
H = __file__.rsplit("/", 1)[0] if "/" in __file__ else "."
sys.path[:0] = [H + "/../deaths-reached/scripts"]
from kit import *
import statistics as S
def wood(n): return 4 if re.search(r"(_log|_stem|_wood|_hyphae)$", n) else 1 if n.endswith("_planks") else 0
WOOD = {"stick": 2, "crafting table": 4, "wooden pickaxe": 3, "wooden sword": 2, "wooden axe": 3, "shield": 6}
DONE = re.compile(r"native_craft COMPLETED \[Craft (?:an? )?([a-z ]+)\]")
med = lambda x: "%.1f" % S.median(x) if x else "-"

def walk(v):
    """Tick by tick of its lines: shields, iron and what is still wanted, wood in planks, where, and in which world."""
    sh = n = w = 0; had = set(); pos = None; world = "overworld"; out = []; miles = {}
    for t, l in v["sp"]:
        m = re.search(r"goal at (-?\d+) (-?\d+) (-?\d+)", l)
        if m: pos = tuple(map(int, m.groups()))
        m = re.search(r"steps through the portal from (\w+)", l)
        if m: world = "the_nether" if m[1] == "overworld" else "overworld"
        m = re.search(r"picked up (\d+) minecraft:(\w+)", l)
        if m:
            c, x = int(m[1]), m[2]; w += c*wood(x)
            if x in ("raw_iron", "iron_ingot"): n += c; miles.setdefault("iron", t)
            if x == "shield": sh += c; miles.setdefault("shield", t); miles.setdefault("found", t)
            if wood(x): miles.setdefault("wood", t)
            if re.search(r"(stone|iron|diamond|golden)_pickaxe$", x): miles.setdefault("pickaxe", t)
            if x == "iron_ingot": miles.setdefault("smelted", t)
        m = re.search(r"found minecraft:iron_ingot: holds (\d+)", l)
        if m: n = max(n, int(m[1]))
        m = DONE.search(l)
        if m:
            x = m[1].strip()
            if x in COST: n = max(0, n-COST[x]); had.add(x)
            w = max(0, w-(3 if x.endswith(" bed") else 5 if x.endswith(" boat") else WOOD.get(x, 0)))
            if x == "shield": sh += 1; miles.setdefault("shield", t)
            if x in ("stone pickaxe", "iron pickaxe"): miles.setdefault("pickaxe", t)
        if "native_smelt COMPLETED [Take smelted iron" in l: miles.setdefault("smelted", t)
        m = re.search(r"Load raw iron and fuel \((.*?)\)", l)
        if m and "coal" not in m[1]: w = max(0, w-1)
        out.append((t, sh, n, sum(COST[x] for x in ("bucket", "flint and steel", "iron pickaxe") if x not in had), w, pos, world))
    v["walk"], v["miles"] = out, miles
def at(v, t, i): return next((x[i] for x in reversed(v["walk"]) if x[0] <= t), 0 if i < 5 else "overworld")
def ticks(v, a, b, world):
    """Ticks in a world between two."""
    s, now, u = 0, "overworld", v["born"]
    for x in v["walk"] + [(b,)+(0,)*5+(None,)]:
        t = min(max(x[0], a), b)
        if now == world: s += max(0, t-max(u, a))
        u = max(t, a); now = x[6] or now
    return s
STEP = [("in the Nether", None), ("a mob: fight, back off, cover", r"fight back|Fight|Take cover|[Bb]ack off|hole-up|Run from|outmatched"), ("its dropped things", r"dropped at death|Recover dropped"),
        ("food", r"food|Hunt|hunt|animal|Eat|cook"), ("night, rest, healing", r"daylight|Rest|heal|bed|night|shelter"), ("wood", r"logs|planks|sticks|crafting table|tree|Wood"),
        ("furnace: stone, coal, smelting", r"furnace|[Ff]uel|coal|[Ss]melt"), ("pickaxe", r"pickaxe|[Cc]obblestone|for stone|Mine stone"), ("iron", r"iron|Iron")]
def steps(v, upto):
    c = collections.Counter(); last = None; world = "overworld"
    for t, l in v["sp"] + [(upto, "")]:
        t = min(t, upto)
        if last: c[last[1] if world == "overworld" else "in the Nether"] += max(0, t-last[0]); last = (t, last[1])
        m = re.search(r"steps through the portal from (\w+)", l)
        if m: world = "the_nether" if m[1] == "overworld" else "overworld"
        m = re.search(r"goal at \S+ \S+ \S+: (.*)", l)
        if m:
            g = re.sub(r"^\w+: ", "", m[1]); last = (t, next((k for k, p in STEP if p and re.search(p, g)), "other"))
        elif last is None: last = (v["born"], "other")
    return c

if __name__ == "__main__":
    runs = sys.argv[1:]; V = [v for r in runs for v in lives(r)]; nm = lambda r: r.rstrip("/").split("/")[-1]
    for v in V: walk(v)
    # the reckoning against the recordings
    q = collections.Counter(); di = collections.Counter(); dw = collections.Counter()
    for v in V:
        for f in glob.glob("%s/%s/replays/world/%s-*/replay.json" % (v["run"], v["s"], v["p"])):
            j = json.load(open(f)); t = j["tick"]
            if j["kind"] == "respawn" or not v["born"] < t <= v["end"] or not j["inventory"]: continue
            inv = collections.Counter()
            for e in j["inventory"]: inv[e["stack"]["id"][10:]] += e["stack"].get("count", 1)
            q[at(v, t, 1) > 0, inv["shield"] > 0] += 1
            if v["n"] == 0: di[at(v, t, 2)-inv["raw_iron"]-inv["iron_ingot"]] += 1; k = sum(wood(x)*c for x, c in inv.items()); dw[at(v, t, 4) >= 6, k >= 6] += 1
    print("shield reckoned, held:", dict(q), "| iron reckoned less held, first lives:", sorted(di.items()), "| six planks reckoned, held:", dict(dw))
    d = collections.Counter((at(v, v["end"], 1) > 0, "a shield" in v["sp"][-1][1]) for v in V if v["dead"]); print("at the deaths, reckoned and said:", dict(d))
    later = [v for v in V if v["n"]]; print("lives", len(V), "later", len(later), "first", len(V)-len(later))
    for T in (6000, 12000):
        print("\n## 1. Later lives still going %d ticks after waking, by a shield held then; hours and deaths in the Overworld from there\n\n" % T + HEAD)
        A = collections.defaultdict(lambda: ([0, 0, 0.], [0, 0, 0.])); X = [v for v in later if v["end"]-v["born"] > T]
        for v in X:
            a = v["born"]+T; on = at(v, a, 1) > 0; o = ticks(v, a, v["end"], "overworld"); neth = v["walk"][-1][6] == "the_nether"
            for k in (nm(v["run"]), "**all**"): add(A[k][on], v["dead"] and not neth, o)
            add(A["both worlds"][on], v["dead"], v["end"]-a)
            cr = next((x[0] for x in v["walk"] if x[0] > a and x[6] == "the_nether"), v["end"]) if at(v, a, 6) == "overworld" else a
            add(A["till it first crosses"][on], v["dead"] and cr >= v["end"], cr-a)
            for cap in (6000, 12000, 24000):
                b = min(v["end"], a+cap); add(A["the first %d ticks only" % cap][on], v["dead"] and not neth and v["end"] <= a+cap, ticks(v, a, b, "overworld"))
            pl = plated(v, a); add(A["with no chestplate then"][on], v["dead"] and not neth, o) if not pl else None
            for s in {x["s"] for x in X} - {v["s"]}: add(A["without seed " + s][on], v["dead"] and not neth, o)
        L = sorted((v for v in X), key=lambda v: -ticks(v, v["born"]+T, v["end"], "overworld"))
        for k in (1, 3): 
            for v in L[k:]: add(A["the %d longest left out" % k][at(v, v["born"]+T, 1) > 0], v["dead"] and v["walk"][-1][6] != "the_nether", ticks(v, v["born"]+T, v["end"], "overworld"))
        for k in A:
            if A[k][0][2] and A[k][0][1]: table(k, *A[k])
        c = ([0, 0, 0.], [0, 0, 0.])
        for v in X:
            a = v["born"]+T; u, sh, wo = a, at(v, a, 1) > 0, at(v, a, 6)
            for x in [x for x in v["walk"] if x[0] > a]+[(v["end"], 0, 0, 0, 0, 0, None)]:
                if wo == "overworld": c[sh][2] += (x[0]-u)/72000
                u = x[0]
                if x[6]: sh, wo = x[1] > 0, x[6]
            if v["dead"] and wo == "overworld": c[sh][1] += 1
        table("a shield held or not at each moment", *c)
    print("\n## 2. From waking to a shield, minutes; later lives")
    got = [v for v in later if "shield" in v["miles"]]; mn = lambda v, k: (v["miles"][k]-v["born"])/1200
    print("got one", len(got), "of", len(later), "of them picked up, not made", sum(v["miles"].get("found") == v["miles"]["shield"] for v in got), "| within 6,000 ticks", sum(mn(v, "shield") <= 5 for v in got), "within 12,000", sum(mn(v, "shield") <= 10 for v in got))
    x = sorted(mn(v, "shield") for v in got); print("minutes to it: quarter %.1f half %.1f three quarters %.1f" % tuple(x[int(len(x)*f)] for f in (.25, .5, .75)))
    for name, X in (("got one", got), ("never", [v for v in later if v not in got])):
        print(name, len(X), "lasted, median", med([(v["end"]-v["born"])/1200 for v in X]), {k: "%d by %s" % (sum(k in v["miles"] for v in X), med([mn(v, k) for v in X if k in v["miles"]])) for k in ("wood", "pickaxe", "iron", "smelted")})
        c = collections.Counter(); each = collections.defaultdict(list)
        for v in X:
            k = steps(v, v["miles"].get("shield", v["end"]))
            for a, b in k.items(): c[a] += b
            for a in [s[0] for s in STEP]+["other"]: each[a].append(k[a]/1200)
        tot = sum(c.values()); print("   share of the time", [(a, "%.0f%%" % (100*b/tot), "median %.1f" % S.median(each[a])) for a, b in c.most_common()], "hours", round(tot/72000, 1))
    last = collections.Counter(("no wood" if "wood" not in v["miles"] else "no pickaxe" if "pickaxe" not in v["miles"] else "no iron" if "iron" not in v["miles"] else "not smelted" if "smelted" not in v["miles"] else "all of it, no shield") for v in later if v not in got); print("never: had got as far as", last.most_common())
    print("\n## 3. First lives: one iron and six planks over, its own shield in hand, within 48 of where it woke")
    F = [v for v in V if v["n"] == 0]; c = collections.Counter(); far = []; sp = []; rows = []
    for v in F:
        c["first lives"] += 1; nx = next((u for u in V if u["n"] == 1 and (u["run"], u["s"], u["p"]) == (v["run"], v["s"], v["p"])), None)
        wake = nx and next((tuple(map(int, m.groups())) for t, l in nx["sp"] for m in [re.search(r"respawned at (-?\d+), (-?\d+), (-?\d+)", l)] if m), None)
        if v["dead"]: c["died"] += 1
        start = next((x[5] for x in v["walk"] if x[5]), None)
        d2 = lambda a, b: math.hypot(a[0]-b[0], a[2]-b[2])
        W = [x for x in v["walk"] if x[6] == "overworld"]; ok = lambda x, iron, near: x[1] > 0 and x[2]-x[3] >= iron and x[4] >= 6 and (not near or wake and x[5] and d2(x[5], wake) <= 48)
        c["had a shield"] += any(x[1] > 0 for x in W); c["... and an iron over"] += any(x[1] > 0 and x[2]-x[3] >= 1 for x in W); c["... and six planks, at one time"] += any(ok(x, 1, False) for x in W)
        c["... and within 48 of where it woke"] += any(ok(x, 1, True) for x in W); c["looser: any iron in hand, not only what is over, within 48"] += any(x[1] > 0 and x[2] >= 1 and x[4] >= 6 and wake and x[5] and d2(x[5], wake) <= 48 for x in W)
        c["looser: iron over and six planks within 48, no shield asked"] += any(x[2]-x[3] >= 1 and x[4] >= 6 and wake and x[5] and d2(x[5], wake) <= 48 for x in W)
        c["looser: with a shield within 48 of where it woke, whatever it held"] += any(x[1] > 0 and wake and x[5] and d2(x[5], wake) <= 48 for x in W)
        if wake and start: sp.append(round(d2(start, wake)))
        q = [d2(x[5], wake) for x in W if ok(x, 1, False) and x[5]] if wake else []
        if q: far.append(round(min(q)))
    for k, n in c.items(): print("  ", k, n)
    print("where it woke, blocks from where it began:", sorted(sp), "within 48:", sum(x <= 48 for x in sp), "of", len(sp)); print("nearest to it with all three in hand:", sorted(far))
    w = collections.defaultdict(list)
    for v in later:
        m = next((m for t, l in v["sp"] for m in [re.search(r"respawned at (-?\d+), (-?\d+), (-?\d+)", l)] if m), None)
        if m: w[v["run"], v["s"], v["p"]].append((int(m[1]), 0, int(m[3])))
    g = [math.hypot(a[0]-b[0], a[2]-b[2]) for x in w.values() for a, b in zip(x, x[1:])]; print("one waking to the next: within 48", sum(x <= 48 for x in g), "of", len(g))
