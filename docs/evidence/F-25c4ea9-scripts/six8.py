"""F-25c4ea8's one figure more: what the six small bags that cooking would have lifted to 12 points had to cook with. six8.py DIR   (DIR/BATCH/SEED/{console.txt,replays}); the six from fortress-stages/trips-e40c18-20.csv."""
import collections, csv, glob, json, re, sys
from pathlib import Path
for r in csv.DictReader(open(Path(__file__).resolve().parent.parent/"eval/fortress-stages/trips-e40c18-20.csv")):
    if not (1 <= int(r["points_in"]) <= 11 and int(r["if_cooked"]) >= 12): continue
    b, s, p, at = r["batch"], r["seed"], r["player"], int(r["went_in"]); d = "%s/%s/%s/" % (sys.argv[1], b, s); L = [re.sub(r"^\[[^]]*\] \[[^]]*\]: ", "", l) for l in open(d+"console.txt", errors="replace")]
    k = t = 0
    for i, l in enumerate(L):
        m = re.search(r"at tick (\d+), the answer|\(tick (\d+)[,)]", l); t = int(m[1] or m[2]) if m else t
        if l.startswith(p+" steps through the portal from overworld") and abs(t-at) < 400: k = i; break
    end = next((i for i in range(k, len(L)) if L[i].startswith(p+" died at ") or L[i].startswith(p+" steps through the portal from the_nether")), len(L)-1)
    A = []
    for f in glob.glob(d+"replays/world/%s-*/replay.json" % p):
        T = int(re.search(r"-(\d+)/replay", f)[1]); j = json.load(open(f)); v = j["inventory"]; v = json.loads(v) if isinstance(v, str) else v; c = collections.Counter()
        for e in v: c[e["stack"]["id"][10:]] += e["stack"].get("count", 1)
        if c: A.append((T, c))
    A.sort(key=lambda x: x[0]); bag = lambda x: x and (x[0]-at, {n: c for n, c in x[1].items() if re.search(r"^(cobblestone|cobbled_deepslate|blackstone|crafting_table|furnace|coal|charcoal|stick)$|_planks$|_log$|_stem$|_wood$", n)})
    after = next((x for x in A if x[0] > at), None); before = next((x for x in reversed(A) if x[0] <= at), None)
    use = lambda a, z: [re.sub(r".*native_", "", L[i]).strip()[:60] for i in range(a, z) if L[i].startswith(p+" native_") and "COMPLETED" in L[i] and re.search(r"craft|table|furnace|coal|fuel|smelt", L[i], re.I)]
    got = [L[i].strip()[len(p):60] for i in range(max(0, k-30000), k) if L[i].startswith(p+" picked up") and re.search(r"crafting_table|furnace|:coal|_log|_planks", L[i])]
    print("\n%s %s %s %d: %s points, %s cooked; %s after %s min" % (b, s, p, at, r["points_in"], r["if_cooked"], r["ended"], r["minutes"])); print("  bag after, ticks on:", bag(after)); print("  bag before:", bag(before)); print("  in the Nether it crafted or used:", use(k, end)[:12]); print("  before it, last:", use(max(0, k-12000), k)[-6:]); print("  last picked up before:", got[-6:])
