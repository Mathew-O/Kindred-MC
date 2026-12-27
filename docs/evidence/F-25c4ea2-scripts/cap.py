"""How much of the loss fits the hunger bar, by the reading nearest each meal; and by world. usage: cap.py DEATHS.csv BATCH=DIR ...  (runs raw.py's reading again)"""
import sys, random, io, contextlib
src = open(__file__.replace("cap.py", "raw.py")).read(); args = sys.argv[1:]
sys.argv = ["raw.py", args[0], "/dev/null"] + args[1:]
with contextlib.redirect_stdout(io.StringIO()): exec(src.split("hit = collections")[0])
def bar(m, w):
    r = reads[m["batch"], m["seed"], m["player"]]; t = m["tick"]; near = [x["tick"] for x in meals if x is not m and (x["batch"], x["seed"], x["player"]) == (m["batch"], m["seed"], m["player"]) and abs(x["tick"]-t) <= w]
    a = [(t-u, min(v, 19)) for u, v in r if t-w <= u <= t-35 and not any(u <= x < t for x in near)]
    b = [(u-t, max(0, v-RAW[m["item"]]) if v < 20 else None) for u, v in r if t < u <= t+w and not any(t < x <= u for x in near)]
    c = sorted(x for x in a+b if x[1] is not None); return c[0][1] if c else None
for w in (100, 200, 400):
    K = [(m, bar(m, w)) for m in C]; K = [(m, b) for m, b in K if b is not None]
    fit = lambda m, b: min(RAW[m["item"]]+m["gain"], 20-b)-min(RAW[m["item"]], 20-b)
    g = sum(m["gain"] for m, _ in K); f = sum(fit(m, b) for m, b in K); tot = sum(m["gain"] for m in C)
    random.seed(1); r = sorted((lambda x: sum(fit(m, b) for m, b in x)/sum(m["gain"] for m, _ in x))([random.choice(K) for _ in K]) for _ in range(2000)) if K else [0]*2000
    print("reading within", w, ":", len(K), "meals; bar", sorted(collections.Counter(b for _, b in K).items()), "share that fits %.2f (%.2f to %.2f) => of %d: %d (%d to %d)" % (f/g, r[50], r[1949], tot, tot*f/g, tot*r[50], tot*r[1949]))
    print("    bar at 6 or less", sum(b <= 6 for _, b in K), "7-12", sum(7 <= b <= 12 for _, b in K), "13-17", sum(13 <= b <= 17 for _, b in K), "18-19", sum(b >= 18 for _, b in K))
