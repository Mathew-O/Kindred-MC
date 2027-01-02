"""F-25c4ea2, the look before building: of the points lost that would have fitted, how many in the Overworld with no mob for 300 ticks after and 200 before.
usage: look.py DEATHS.csv BATCH=DIR ...   (runs raw.py's reading and cap.py's bar)"""
import sys, random, io, contextlib, os
HERE = os.environ.get("EA2", os.path.dirname(os.path.abspath(__file__)))
src = open(HERE + "/raw.py").read(); args = sys.argv[1:]
sys.argv = ["raw.py", args[0], "/dev/null"] + args[1:]
with contextlib.redirect_stdout(io.StringIO()): exec(src.split("hit = collections")[0])
exec("def bar" + open(HERE + "/cap.py").read().split("def bar")[1].split("for w in")[0])
# the world each meal was eaten in: the last portal stepped through in that life
world = {}
for a in args[1:]:
    b, d = a.split("=")
    for f in sorted(glob.glob(d + "/*/*/console.txt")):
        L, tick = lines(f)
        for p in NAMES:
            w = "overworld"; W = [(0, w)]
            for i, l in enumerate(L):
                m = re.match(p + r" steps through the portal from (\w+)", l)
                if m: w = "nether" if m[1] == "overworld" else "overworld"; W.append((tick(i), w))
                elif re.match(p + r" (died at|respawned at)", l): w = "overworld"; W.append((tick(i), w))
            world[b, f.split("/")[-2], p] = W
def where(m):
    W = world[m["batch"], m["seed"], m["player"]]; return W[bisect.bisect([t for t, _ in W], m["tick"])-1][1]
fit = lambda m, b: min(RAW[m["item"]]+m["gain"], 20-b)-min(RAW[m["item"]], 20-b)
parts = [("all", lambda m: True), ("Overworld", lambda m: where(m) == "overworld"), ("Nether", lambda m: where(m) == "nether"), ("Overworld, a mob near", lambda m: where(m) == "overworld" and not quiet(m, 300)),
         ("Overworld, quiet (the outline's reach)", lambda m: where(m) == "overworld" and quiet(m, 300)),
         ("... and coal, furnace in the bag", lambda m: where(m) == "overworld" and quiet(m, 300) and m["coal"] and m["furnace"] == "held")]
for name, sel in parts:
    ms = [m for m in C if sel(m)]; tot = sum(m["gain"] for m in ms)
    print(f"{name}: {len(ms)} meals, {tot} points by the item, {len({(m['batch'], m['seed'], m['player']) for m in ms})} players")
    for w in (100, 200, 400, 800):
        K = [(m, bar(m, w)) for m in ms]; K = [(m, b) for m, b in K if b is not None]
        if not K: print("   within", w, ": no reading"); continue
        share = lambda x: sum(fit(m, b) for m, b in x)/sum(m["gain"] for m, _ in x)
        random.seed(1); r = sorted(share([random.choice(K) for _ in K]) for _ in range(2000))
        print("   within %d: %d meals, bar 6 or less %d, 7-12 %d, 13-17 %d, 18-19 %d; fits %.2f => %d (%d to %d); seen to fit %d" % (w, len(K), sum(b <= 6 for _, b in K), sum(7 <= b <= 12 for _, b in K), sum(13 <= b <= 17 for _, b in K),
              sum(b >= 18 for _, b in K), share(K), tot*share(K), tot*r[50], tot*r[1949], sum(fit(m, b) for m, b in K)))
ms = [m for m in C if parts[4][1](m)]
print("by player", collections.Counter({(m['seed'], m['player']): 0 for m in ms}) or "", sorted(((sum(x["gain"] for x in ms if (x["seed"], x["player"]) == k), len([x for x in ms if (x["seed"], x["player"]) == k]), *k) for k in {(m["seed"], m["player"]) for m in ms}), reverse=True)[:10])
print("items", collections.Counter(m["item"] for m in ms), "how known", collections.Counter(m["how"] for m in ms), "under Y 50", sum(m["y"] < 50 for m in ms))
