"""What an outline needs, from raw.py's OUT.csv: how sure, bouts, the wait, what it was at. usage: more.py OUT.csv BATCH=DIR ..."""
import collections, csv, re, sys
sys.argv, args = [sys.argv[0]], sys.argv[1:]
M = list(csv.DictReader(open(args[0]))); I = lambda x: int(x) if x != "" else 10**6
C = [m for m in M if m["could"] == "True"]; P = lambda ms: sum(int(m["gain"]) for m in ms)
print("how the item is known", collections.Counter(m["how"] for m in C), "points told by the bag", P([m for m in C if m["how"] != "by rule" and m["item"] != "chicken"]))
s = [m for m in C if m["furnace"] == "held" and m["coal"] == "1" and I(m["to_mob"]) >= 300 and I(m["since_mob"]) >= 200 and m["how"] != "by rule" and m["item"] != "chicken"]
print("strictest: held, coal, quiet, item told:", len(s), "meals", P(s), "points")
B = []
for m in sorted(C, key=lambda m: (m["batch"], m["seed"], m["player"], int(m["tick"]))):
    if B and all(B[-1][-1][k] == m[k] for k in ("batch", "seed", "player")) and int(m["tick"])-int(B[-1][-1]["tick"]) <= 1200: B[-1].append(m)
    else: B.append([m])
n = [int(b[0]["raw_left"])+1 for b in B]
print("bouts", len(B), "players' games", len({(m["batch"], m["seed"], m["player"]) for m in C}), "pieces held as one began", sorted(n)[::max(1, len(n)//10)], "one piece only", sum(x == 1 for x in n))
print("quiet long enough for all its pieces (200 each and 100)", sum(I(b[0]["to_mob"]) >= 200*x+100 and I(b[0]["since_mob"]) >= 200 for b, x in zip(B, n)), "points of those bouts", P([m for b, x in zip(B, n) if I(b[0]["to_mob"]) >= 200*x+100 and I(b[0]["since_mob"]) >= 200 for m in b]))
print("ticks its pieces take, all bouts:", sum(200*x+100 for x in n), "a game", sum(200*x+100 for x in n)/20)
print("day %d, night %d" % (sum(int(b[0]["tick"]) % 24000 < 12500 for b in B), sum(int(b[0]["tick"]) % 24000 >= 12500 for b in B)), "(by the tick, sleeping not taken off)")
print("Y under 50:", sum(int(b[0]["y"]) < 50 for b in B)); g = collections.Counter(); st = collections.Counter(); nether = 0
import glob, bisect
SRC = open(__file__.replace("more.py", "raw.py")).read(); exec("NAMES = (\"Kindred\", \"Sol\", \"Echo\")\ndef lines" + SRC.split("def lines")[1].split("meals, check")[0])
cache = {}
for a in args[1:]:
    b, d = a.split("=")
    for f in glob.glob(d+"/*/*/console.txt"):
        L, tick = lines(f)
        for p in NAMES: cache[b, f.split("/")[-2], p] = [(tick(i), l) for i, l in enumerate(L) if re.match(p+r" (goal at|steps through)", l)]
for b in B:
    m = b[0]; own = cache[m["batch"], m["seed"], m["player"]]; k = bisect.bisect([t for t, _ in own], int(m["tick"]))
    goal = next((l for t, l in reversed(own[:k]) if "goal at" in l), ""); port = next((l for t, l in reversed(own[:k]) if "steps through" in l), "")
    nether += "from overworld" in port; x = re.sub(r"^\w+ goal at \S+ \S+ \S+: ", "", goal); st[x.split(":")[0]] += 1; g[re.sub(r"-?\d+", "N", x.split(" - ")[0])[:70]] += 1
print("in the Nether", nether, "| stage", st.most_common(), "\nat", *g.most_common(16), sep="\n  ")
RAWV = dict(beef=3, porkchop=3, mutton=2, chicken=2, rabbit=3, cod=2, salmon=2)
K = [m for m in C if m["food_before"] != ""]
cap = lambda m: min(RAWV[m["item"]]+int(m["gain"]), max(0, 20-int(m["food_before"]))) - min(RAWV[m["item"]], max(0, 20-int(m["food_before"])))
print("bar known in the 600 ticks before:", len(K), "bar", sorted(collections.Counter(int(m["food_before"]) for m in K).items()), "\n points as counted", P(K), "that fit the bar", sum(map(cap, K)), "=> of all", round(P(C)*sum(map(cap, K))/P(K)))
q = [m for m in K if I(m["to_mob"]) >= 300 and I(m["since_mob"]) >= 200]; print(" quiet:", len(q), P(q), sum(map(cap, q)))
import random; random.seed(1); r = sorted(sum(cap(m) for m in x)/P(x) for x in ([random.choice(K) for _ in K] for _ in range(2000))); print(" share that fits, 95 in 100 between %.2f and %.2f" % (r[50], r[1949]), "=> of all", round(P(C)*r[50]), "to", round(P(C)*r[1949]))

