"""Two counts over whole games: would a kit of its own at home pay, and are ready trips safer? kit.py RUN ... [-v]; reads as reach.py does."""
import collections, math, sys
sys.dont_write_bytecode = True
H = __file__.rsplit("/", 1)[0]
sys.path[:0] = [H, H + "/../../nether-deaths/scripts", H + "/../../bare-crossings"]
from facts import *
import bare, figures
COST = {"shield": 1, "iron chestplate": 8, "bucket": 3, "iron pickaxe": 3, "iron sword": 2, "flint and steel": 1, "iron helmet": 5, "iron boots": 4, "iron leggings": 7, "iron axe": 3, "iron shovel": 1, "shears": 2}
POINTS = {"cooked_beef": 8, "cooked_porkchop": 8, "cooked_mutton": 6, "cooked_chicken": 6, "cooked_rabbit": 5, "cooked_salmon": 6, "cooked_cod": 5, "bread": 5, "beef": 3, "porkchop": 3, "rabbit": 3, "mutton": 2, "chicken": 2, "cod": 2, "salmon": 2, "apple": 4, "golden_apple": 4, "carrot": 3, "baked_potato": 5, "potato": 1, "melon_slice": 2, "sweet_berries": 2, "glow_berries": 2, "rotten_flesh": 0, "mushroom_stew": 6, "cookie": 2, "dried_kelp": 1, "beetroot": 1}

def tail(k, n, p): return sum(math.comb(n, i) * p**i * (1-p)**(n-i) for i in range(k, n+1))
def table(name, no, yes):
    (n0, d0, h0), (n1, d1, h1) = no, yes; r0, r1 = d0/h0, d1/h1 if h1 else 0
    print("| %s | %d | %d | %.1f | %.2f | %d | %d | %.1f | %.2f | %s | %.4f |" % (name, n0, d0, h0, r0, n1, d1, h1, r1, "%.2f" % (r1/r0) if r0 else "-", tail(d0, d0+d1, h0/(h0+h1))))
def add(c, dead, ticks): c[0] += 1; c[1] += dead; c[2] += ticks/72000
HEAD = "| | without: n | deaths | hours | an hour | with: n | deaths | hours | an hour | with / without | p |\n" + "| --- " * 11 + "|"

def lives(run):
    """Each life: its own lines, from the respawn to the death or the run's end."""
    for f in sorted(glob.glob(run + "/*/console.txt")):
        s = f.split("/")[-2]; L, tick = read(f); end = tick(len(L)-1)
        for p in NAMES:
            own = [(tick(i), L[i]) for i in range(len(L)) if re.search(r"\b%s\b" % p, L[i][:70])]
            a0, born, n = 0, 0, 0
            for a, (t, l) in enumerate(own):
                m = re.match(p + r" died at .*\(tick (\d+), ", l)
                if m: yield dict(run=run, s=s, p=p, n=n, born=born, end=int(m[1]), dead=True, sp=own[a0:a+1]); a0, born, n = a+1, int(m[1]), n+1
            yield dict(run=run, s=s, p=p, n=n, born=born, end=end, dead=False, sp=own[a0:])

def plated(v, at):
    """A chestplate on at a tick: the last armour said before it, or one made or picked up since."""
    on = False
    for t, l in v["sp"]:
        if t > at: break
        if re.search(r"Craft (iron|golden|diamond|leather) chestplate\]", l) and "COMPLETED" in l or re.search(r"picked up \d+ minecraft:\w+_chestplate", l): on = True
        m = re.search(r"armour (\d+), weapon", l)
        if m and t > v["born"]+60: on = int(m[1]) >= 5
    return on

def iron(v):
    """Net iron by tick, ingots and raw together, and what bucket, flint and steel and pickaxe still want. What lies in a furnace counts as held."""
    n, had, out = 0, set(), []
    for t, l in v["sp"]:
        m = re.search(r"picked up (\d+) minecraft:(raw_iron|iron_ingot)\b", l)
        if m: n += int(m[1])
        m = re.search(r"found minecraft:iron_ingot: holds (\d+)", l)
        if m: n = max(n, int(m[1]))
        m = re.search(r"native_craft COMPLETED \[Craft (?:an? )?([a-z ]+)\]", l)
        if m and m[1] in COST: n = max(0, n-COST[m[1]]); had.add(m[1])
        want = sum(COST[x] for x in ("bucket", "flint and steel", "iron pickaxe") if x not in had)
        out.append((t, n, want))
    return out

if __name__ == "__main__":
    runs = [a for a in sys.argv[1:] if a != "-v"]; V = [v for r in runs for v in lives(r)]; say = "-v" in sys.argv; nm = lambda r: r.rstrip("/").split("/")[-1]
    print("## 1a. Lives still going 12,000 ticks after waking, by a chestplate on at that moment\n\n" + HEAD)
    A = collections.defaultdict(lambda: ([0, 0, 0.], [0, 0, 0.]))
    for v in V:
        if v["n"] and v["end"]-v["born"] > 12000:
            v["on"] = plated(v, v["born"]+12000)
            for k in (nm(v["run"]), "**all**", "seed "+v["s"]): add(A[k][v["on"]], v["dead"], v["end"]-v["born"]-12000)
    for k in sorted(A, key=lambda k: (k[:4] == "seed", k == "**all**", k)): table(k, *A[k])
    print("later lives", sum(v["n"] > 0 for v in V), "still going", sum("on" in v for v in V))
    # how well the plate is told: against the next armour said within 2,400 ticks
    ok = [(v["on"], int(m[1]) >= 5) for v in V if "on" in v for m in [next((m for t, l in v["sp"] if v["born"]+12000 < t < v["born"]+14400 for m in [re.search(r"armour (\d+), weapon", l)] if m), None)] if m]
    print("told against the next armour said within two minutes:", collections.Counter(ok))
    print("\n## 1b. Iron held at one time before the first death, over what bucket, flint and steel and pickaxe still want")
    first = [v for v in V if v["n"] == 0]
    for need in (14, 9): print(need, "or more:", sum(any(n-w >= need for _, n, w in iron(v)) for v in first), "of", len(first), {nm(r): sum(any(n-w >= need for _, n, w in iron(v)) for v in first if v["run"] == r) for r in runs}, "of those that died", sum(any(n-w >= need for _, n, w in iron(v)) for v in first if v["dead"]), "of", sum(v["dead"] for v in first))
    print("most spare iron, by player:", sorted(max(n-w for _, n, w in iron(v)) for v in first))
    diff = []
    for v in first:
        k = iron(v)
        for f in glob.glob("%s/%s/replays/world/%s-*/replay.json" % (v["run"], v["s"], v["p"])):
            j = json.load(open(f)); t = j["tick"]
            if j["kind"] != "respawn" and 0 < t <= v["end"]:
                inv = j["inventory"]; inv = json.loads(inv) if isinstance(inv, str) else inv
                diff.append(([n for u, n, _ in k if u <= t] or [0])[-1]-sum(e["stack"].get("count", 1) for e in inv if e["stack"]["id"] in ("minecraft:raw_iron", "minecraft:iron_ingot")))
    print("rebuilt less recorded, over", len(diff), "recordings of first lives:", sorted(collections.Counter(diff).items()))
    print("\n## 2. Ready trips: a chestplate, a shield, 8 food points\n\n" + HEAD)
    B = collections.defaultdict(lambda: ([0, 0, 0.], [0, 0, 0.])); why = collections.Counter(); T = []
    for r in runs:
        for f in sorted(glob.glob(r + "/*/console.txt")):
            s = f.split("/")[-2]; log, tick = figures.load(f); _, trips, _ = figures.read(s, f); line = {}
            for i, x in enumerate(log):
                m = re.match(r"(?:F-[\w-]+: )?(Kindred|Sol|Echo) steps through the portal from overworld: (.*)", x)
                if m: line[m[1], tick(i)] = m[2]
            for t in trips:
                l = line.get((t["player"], t["began"])); m = l and re.search(r"armour (\d+) piece\(s\) (\d+) point", l)
                if not m: why["no kit said"] += 1; continue
                held = re.search(r"food held (.*?) \(F-25c6j\)", l)[1]; pts = 0
                for n, x in re.findall(r"(\d+) ([a-z ]+)", held if held != "none" else ""):
                    if x.strip().replace(" ", "_") not in POINTS: why["food not known: "+x] += 1
                    pts += int(n)*POINTS.get(x.strip().replace(" ", "_"), 0)
                plate = bare.plate(int(m[1]), int(m[2])); shield = "shield none" not in l
                doubt = plate is None
                if doubt:  # golden boots and an iron chestplate, or iron leggings and golden helmet, by the points alone: what that life had made tells
                    v = next(v for v in V if v["run"] == r and v["s"] == s and v["p"] == t["player"] and v["born"] <= t["began"] <= v["end"])
                    plate = any(u <= t["began"] and re.search(r"COMPLETED \[Craft (iron|golden) chestplate\]", x) for u, x in v["sp"]); why["told by what it had made: " + str(plate)] += 1
                t.update(run=r, plate=plate, doubt=doubt, shield=shield, pts=pts, ready=bool(plate and shield and pts >= 8), first=not any(v["dead"] and v["end"] < t["began"] for v in V if v["run"] == r and v["s"] == s and v["p"] == t["player"])); T.append(t)
    for t in T:
        for k in (nm(t["run"]), "**all**", "first lives" if t["first"] else "later lives"): add(B[k][t["ready"]], t["ended"] == "died", t["ticks"])
        for k, x in (("chestplate alone", t["plate"]), ("shield alone", t["shield"]), ("8 food points alone", t["pts"] >= 8)): add(B[k][x], t["ended"] == "died", t["ticks"])
    for k in B: table(k, *B[k])
    print(dict(why), "trips", len(T))
    for cap in (5, 10, 30):
        c = ([0, 0, 0.], [0, 0, 0.])
        for t in T: add(c[t["ready"]], t["ended"] == "died" and t["ticks"] <= cap*1200, min(t["ticks"], cap*1200))
        table("each trip's first %d minutes" % cap, *c)
    def part(name, T, ready=lambda t: t["ready"]):
        c = ([0, 0, 0.], [0, 0, 0.])
        for t in T: add(c[bool(ready(t))], t["ended"] == "died", t["ticks"])
        table(name, *c)
    part("chestplate told by the crossing line alone", [t for t in T if not t["doubt"]])
    longest = sorted(T, key=lambda t: -t["ticks"])
    part("the longest trip left out", longest[1:]); part("the three longest left out", longest[3:]); part("the ten longest left out", longest[10:])
    for s in sorted({t["seed"] for t in T}, key=int): part("without seed " + s, [t for t in T if t["seed"] != s])
    print("longest", [(nm(t["run"]), t["seed"], t["player"], round(t["ticks"]/1200), t["ready"], t["ended"]) for t in longest[:6]])
    D = {(d["run"], d["s"], d["p"], d["T"]): d for r in runs for d in load(r)}; q = collections.Counter()
    for t in T:
        if not t["ready"] or t["ended"] != "died": continue
        d = min((d for d in D.values() if d["run"] == t["run"] and d["s"] == t["seed"] and d["p"] == t["player"]), key=lambda d: abs(d["T"]-t["began"]-t["ticks"]))
        low = None; long = 0
        for u, l in d["sp"]:
            if u < t["began"] or u > d["start"] or hp(l) is None: continue
            if hp(l) < 10 and (food(l) is None or food(l) < 18): low = u if low is None else low
            else: low = None
            if low is not None: long = max(long, u-low)
        if low is not None: long = max(long, d["start"]-low)
        c = [long >= 600, d["armour"] < 5, not d["shield"]]; q["died"] += 1; q["low and unfed 600"] += c[0]; q["chestplate gone"] += c[1]; q["shield gone"] += c[2]; q["any"] += any(c)
        if say: print("  ", nm(t["run"]), key(d), "%.1f min" % (t["ticks"]/1200), d["cause"], "low for", long, "armour", d["armour"], "shield", d["shield"], "health as it began", d["hp"], "blocks at death", cnt(d, BLOCK.pattern) if d["rec"] else "?", c)
    print("ready trips that ended in death:", dict(q))
    b = [cnt(d, BLOCK.pattern) for d in D.values() if d["dim"] == "the_nether" and d["rec"]]; print("blocks in the bag at a Nether death:", len(b), "recorded,", sum(x >= 32 for x in b), "with 32 or more")
