"""Raw meals eaten with a furnace and fuel at hand (F-25c4ea2). usage: raw.py DEATHS.csv OUT.csv BATCH=DIR ...   (DIR/SEED/SEED/{console.txt,replays})
The bag is reckoned from pickups, crafts, placements and the bag's points (F-25c4ej), and set right at each recording's own inventory."""
import bisect, collections, csv, glob, json, os, re, sys
NAMES = ("Kindred", "Sol", "Echo")
RAW = dict(beef=3, porkchop=3, mutton=2, chicken=2, rabbit=3, cod=2, salmon=2)
GAIN = dict(beef=5, porkchop=5, mutton=4, chicken=4, rabbit=2, cod=3, salmon=4)
SAT = dict(beef=1.8, porkchop=1.8, mutton=1.2, chicken=1.2, rabbit=1.8, cod=.4, salmon=.4, rotten_flesh=.8, apple=2.4, bread=6, carrot=3.6, potato=.6, baked_potato=6, sweet_berries=.4, melon_slice=1.2)
FOOD = dict(RAW, rotten_flesh=4, apple=4, bread=5, carrot=3, potato=1, baked_potato=5, sweet_berries=2, melon_slice=2)
for k in RAW: FOOD["cooked_" + k] = RAW[k] + GAIN[k]; SAT["cooked_" + k] = 9
UNCOUNTED = {"rotten_flesh", "chicken"}
WOOD = {"stick": 2, "crafting table": 4, "wooden pickaxe": 3, "wooden sword": 2, "wooden axe": 3, "shield": 6}
THREAT = re.compile(r"fight back|hurt fast|A hostile mob is attacking|fight starts with|badly hurt|Take cover|[Bb]ack off|meal held back|mobs within \d+ \{|native_retreat|died at")
def wood(n): return 4 if re.search(r"(_log|_stem|_wood|_hyphae)$", n) else 1 if n.endswith("_planks") else 0
def lines(path):
    L = [re.sub(r"^\[[\d:]+\] \[[^\]]*\]:? ?(\(\w+\) )?", "", l.rstrip("\n")) for l in open(path, errors="replace")]
    at, tk = [], []
    for i, l in enumerate(L):
        m = re.search(r"asked again at tick (\d+)", l) or re.search(r" died at .*\(tick (\d+)", l)
        if m and (not tk or int(m[1]) >= tk[-1]): at.append(i); tk.append(int(m[1]))
    def tick(i):
        k = bisect.bisect(at, i)
        if k == 0: return tk[0]
        if k == len(at): return tk[-1]
        return int(tk[k-1] + (tk[k]-tk[k-1]) * (i-at[k-1]) / max(1, at[k]-at[k-1]))
    return L, tick
meals, check, drops, reads, threats, other = [], [], 0, {}, {}, collections.Counter()
def play(batch, s, p, own, snaps):
    global drops
    bag = collections.Counter(); coal = 0; w = 0; furn = 0; placed = []; pts = 0; pend = None; pos = (0, 0, 0); hunger = []; th = []; mine = []; snaps = list(snaps)
    def stated(): return sum(FOOD[k]*v for k, v in bag.items() if k not in UNCOUNTED)
    pl = [(k, int(m[1])) for k, (t, l) in enumerate(own) for m in [re.match(p + r" food in the bag: (\d+) points", l)] if m]
    pk = [k for k, _ in pl]
    for k, (t, l) in enumerate(own):
        while snaps and snaps[0][0] <= t:
            T, j = snaps.pop(0); inv = collections.Counter()
            for e in j["inventory"]: inv[e["stack"]["id"][10:]] += e["stack"].get("count", 1)
            c2 = inv["coal"] + inv["charcoal"]; w2 = sum(wood(n)*c for n, c in inv.items())
            check.append((furn > 0, inv["furnace"] > 0, coal > 0 or w > 0, c2 > 0 or w2 > 0, sum(bag[r] for r in RAW) > 0, sum(inv[r] for r in RAW) > 0, coal > 0, c2 > 0))
            furn, coal, w = inv["furnace"], c2, w2; bag = collections.Counter({n: c for n, c in inv.items() if n in FOOD}); hunger.append((T, j["food"]))
        if (m := re.search(r"\bfood (\d+)\b", l)): hunger.append((t, int(m[1])))
        if THREAT.search(l): th.append(t)
        if (m := re.search(r"goal at (-?\d+),? (-?\d+),? (-?\d+)", l)): pos = tuple(map(int, m.groups()))
        if (m := re.match(p + r" picked up (\d+) minecraft:(\w+)", l)):
            n, c = m[2], int(m[1])
            if n in FOOD: bag[n] += c
            if n in ("coal", "charcoal"): coal += c
            w += wood(n)*c
            if n == "furnace":
                furn += c
                if placed: placed.remove(min(placed, key=lambda q: sum((a-b)**2 for a, b in zip(q, pos))))
        elif " died at " in l and l.startswith(p):
            m = re.search(r"hunger (\d+)", l)
            if m: hunger.append((t, int(m[1])))
            bag.clear(); coal = w = furn = 0; pend = None
        elif (m := re.search(r"native_craft COMPLETED \[Craft ([^\]]*)\]", l)):
            n = m[1]
            if n == "furnace": furn += 1
            if n == "torch": coal = max(0, coal-1)
            w = max(0, w - (3 if n.endswith(" bed") else 5 if n.endswith(" boat") else WOOD.get(n, 0)))
        elif "native_place COMPLETED [Place a furnace]" in l: furn = max(0, furn-1); placed.append(pos)
        elif (m := re.search(r"native_smelt COMPLETED \[(Load|Cook|Add|Smelt|Take what)(.*)\]", l)):
            if m[1] != "Take what":
                f = re.search(r"fuel \((.*?)\)", m[2])
                if f and "coal" not in f[1] or coal == 0: w = max(0, w-1)
                else: coal -= 1
            if m[1] == "Cook":
                c = re.match(r" (\d+) (\w+)", m[2]); pend = (c[2], int(c[1])); bag[c[2]] = max(0, bag[c[2]]-int(c[1]))
            if m[1] == "Take what" and pend: bag["cooked_"+pend[0]] += pend[1]; pend = None
        elif "native_eat COMPLETED" in l:
            # the bag's points before and after this meal, if a line of them lies by it
            i = bisect.bisect(pk, k); d = None
            for a in (i-1, i):
                if 1 <= a < len(pl) and abs(own[pl[a][0]][0]-t) <= 45 and pl[a][1] < pl[a-1][1] and pl[a][0] not in used: d = pl[a-1][1]-pl[a][1]; used.add(pl[a][0]); break
            have = [n for n in bag if bag[n] > 0]
            fit = [n for n in have if n not in UNCOUNTED and FOOD[n] == d] if d else [n for n in have if n in UNCOUNTED]
            best = max(fit, key=lambda n: SAT.get(n, 1)*3+FOOD[n], default=None); how = "told"
            if not best and d: best = {8: "cooked_beef", 3: "beef"}.get(d); how = "by points"
            if not best and have: best = max(have, key=lambda n: SAT.get(n, 1)*3+FOOD[n]); how = "by rule"
            if best and bag[best] > 0: bag[best] -= 1
            near = any(sum((a-b)**2 for a, b in zip(q, pos)) <= 256 for q in placed)
            m = dict(batch=batch, seed=s, player=p, tick=t, item=best or "not known", how=how if best else "", furnace="held" if furn > 0 else "within 16" if near else "", coal=int(coal > 0), wood=int(w > 0),
                     raw_left=sum(bag[r] for r in RAW), y=pos[1], k=k)
            mine.append(m)
        elif (m := re.match(p + r" food in the bag: (\d+) points", l)):
            v = int(m[1])
            if stated() != v:  # one item out: put right; else left
                diff = v-stated()
                for n in sorted(bag, key=lambda n: n not in RAW):
                    if bag[n] > 0 and n not in UNCOUNTED and FOOD[n] == -diff: bag[n] -= 1; break
                other["points differ"] += 1
            else: other["points agree"] += 1
            if v == 0:
                for n in list(bag):
                    if n not in UNCOUNTED: bag[n] = 0
    reads[batch, s, p] = sorted(hunger); threats[batch, s, p] = th; meals.extend(mine)
used = set()
D = list(csv.DictReader(open(sys.argv[1])))
for a in sys.argv[3:]:
    batch, d = a.split("=")
    for f in sorted(glob.glob(d + "/*/*/console.txt")):
        s = f.split("/")[-2]; L, tick = lines(f)
        for p in NAMES:
            snaps = []
            for r in glob.glob(os.path.dirname(f) + "/replays/*/%s-*/replay.json" % p):
                j = json.load(open(r))
                if j["kind"] != "respawn" and j["inventory"]: snaps.append((j["tick"], j))
            used = set(); play(batch, s, p, [(tick(i), L[i]) for i in range(len(L)) if re.search(r"\b%s\b" % p, L[i][:70])], sorted(snaps, key=lambda x: x[0]))
n = len(check); print("recordings with a bag", n)
for name, a, b in (("furnace", 0, 1), ("fuel", 2, 3), ("coal", 6, 7), ("raw meat", 4, 5)):
    print("  %s: reckoned %d, held %d, both %d, said in error %d, missed %d" % (name, sum(c[a] for c in check), sum(c[b] for c in check), sum(c[a] and c[b] for c in check), sum(c[a] and not c[b] for c in check), sum(c[b] and not c[a] for c in check)))
print(dict(other)); print("meals", len(meals), collections.Counter(m["how"] or "not known" for m in meals))
def lvl(k, t, after=False):
    r = reads[k]
    x = [v for u, v in r if (t < u <= t+600 if after else t-600 <= u <= t)]
    return (x[0] if after else x[-1]) if x else None
for m in meals:
    key = (m["batch"], m["seed"], m["player"]); T = threats[key]; i = bisect.bisect(T, m["tick"])
    m["raw"] = m["item"] in RAW; m["fuel"] = m["coal"] or m["wood"]; m["could"] = bool(m["raw"] and m["furnace"] and m["fuel"])
    m["gain"] = GAIN.get(m["item"], 0) if m["could"] else 0
    m["to_mob"] = T[i]-m["tick"] if i < len(T) else ""; m["since_mob"] = m["tick"]-T[i-1] if i else ""
    m["food_before"] = lvl(key, m["tick"]); 
R = [m for m in meals if m["raw"]]; C = [m for m in R if m["could"]]
for b in sorted({m["batch"] for m in meals}) + [None]:
    r = [m for m in R if b in (None, m["batch"])]; c = [m for m in C if b in (None, m["batch"])]
    print(b or "both", "raw", len(r), "could", len(c), "held", sum(m["furnace"] == "held" for m in c), "coal", sum(m["coal"] for m in c), "points lost", sum(m["gain"] for m in c), collections.Counter(m["item"] for m in c).most_common(),
          "| furnace but no fuel", sum(bool(m["furnace"]) and not m["fuel"] for m in r), "| no furnace", sum(not m["furnace"] for m in r))
def quiet(m, need): return (m["to_mob"] == "" or m["to_mob"] >= need) and (m["since_mob"] == "" or m["since_mob"] >= 200)
q = sorted(m["to_mob"] if m["to_mob"] != "" else 10**6 for m in C)
print("ticks to the next mob it met: quarter %d, half %d, three quarters %d" % tuple(q[int(len(q)*x)] for x in (.25, .5, .75)))
for need in (100, 200, 300, 600, 1200): print("  at least", need, sum(x >= need for x in q), "of", len(q), "; and none in the 200 before", sum(quiet(m, need) for m in C))
print("food before told", sum(m["food_before"] is not None for m in C), "of", len(C), "at 6 or less", sum((m["food_before"] if m["food_before"] is not None else 99) <= 6 for m in C))
print("points lost where quiet for 300", sum(m["gain"] for m in C if quiet(m, 300)))
hit = collections.Counter(); rows = []
for d in D:
    key = ({"main-t76": "t76", "e40c15": "c15"}[d["batch"]], d["seed"], d["player"]); T = int(d["tick"]); prev = T-int(d["ticks_since_last_death"]) if d["ticks_since_last_death"] else 0
    for name, sel in (("any", lambda m: True), ("quiet", lambda m: quiet(m, 300))):
        ms = [m for m in C if (m["batch"], m["seed"], m["player"]) == key and max(T-6000, prev) <= m["tick"] < T and sel(m)]
        ok = low = False
        for u, v in reads[key]:
            if ms and ms[0]["tick"] <= u <= T:
                x = min(20, v + sum(m["gain"] for m in ms if m["tick"] <= u))
                if v < 18: low = True
                if v < 18 <= x: ok = True
        g = d["shape_if_not_reached"].startswith("Overworld: already under 10")
        hit[name, "meal", "all"] += bool(ms); hit[name, "18", "all"] += ok
        if g: hit[name, "meal", "29"] += bool(ms); hit[name, "18", "29"] += ok
        if name == "any" and ms: rows.append((d["batch"], d["seed"], d["player"], T, g, ok, [(m["item"], T-m["tick"], m["to_mob"]) for m in ms], [v for u, v in reads[key] if ms[0]["tick"] <= u <= T][-8:]))
print(len(D), "deaths;", sum(d["shape_if_not_reached"].startswith("Overworld: already under 10") for d in D), "of the group"); [print("  ", k, v) for k, v in sorted(hit.items())]
for r in rows: print("  ", *r)
with open(sys.argv[2], "w", newline="") as f:
    for m in meals: m.pop("k")
    w_ = csv.DictWriter(f, list(meals[0])); w_.writeheader(); w_.writerows(meals)
