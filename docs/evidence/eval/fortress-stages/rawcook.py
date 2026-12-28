"""What the trips that took raw meat into the Nether and died there had left to cook with: rawcook.py TRIPS.csv DIR   (DIR/BATCH/SEED/replays/world). At the death, not at the portal."""
import collections, csv, glob, json, re, sys
tot = collections.Counter()
for r in csv.DictReader(open(sys.argv[1])):
    if r["raw_in"] == "0" or r["ended"] != "died": continue
    end = int(r["went_in"])+float(r["minutes"])*1200; best = None
    for p in glob.glob("%s/%s/%s/replays/world/%s-*/replay.json" % (sys.argv[2], r["batch"], r["seed"], r["player"])):
        t = int(p.split("/")[-2].rsplit("-", 1)[1])
        if not int(r["went_in"]) <= t <= end+200: continue
        inv = json.load(open(p))["inventory"]; inv = json.loads(inv) if isinstance(inv, str) else inv; I = collections.Counter()
        for e in inv: I[e["stack"]["id"][10:]] += e["stack"].get("count", 1)
        if I and (best is None or t > best[0]): best = (t, I)
    if best is None: tot["no bag on record"] += 1; continue
    s = lambda pat: sum(n for k, n in best[1].items() if re.search(pat, k))
    furnace, stone, bench = s("^furnace$"), s("^(cobblestone|cobbled_deepslate|blackstone)$"), s("^crafting_table$") or s("_planks$") >= 4 or s("(_log|_stem|_wood)$")
    fuel = s("^(coal|charcoal|coal_block|blaze_rod)$") or s("(_planks|_log|_stem|_wood)$")
    k = ("a furnace" if furnace else "stone and a table for one" if stone >= 8 and bench else "stone for one, no table" if stone >= 8 else "no stone for one")+("; fuel" if fuel else "; no fuel")
    tot[k] += 1; print(r["batch"], r["seed"], r["player"], r["went_in"], "%s points, %s cooked |" % (r["points_in"], r["if_cooked"]), k, "| stone", stone, "| kept", int(end-best[0]), "ticks before the end")
print(dict(tot))
