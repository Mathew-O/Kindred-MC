"""F-25c4if: the moves of F-25c4fp, "no step for 200 ticks", said while a walk or other task of its own was still under way: early.py RUN ... [-v]"""
import collections, glob, os, re, sys
sys.dont_write_bytecode = True
H = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [H + "/../eval/nether-deaths/scripts"]
import figures
C = collections.Counter(); K = collections.Counter(); P = collections.defaultdict(set); far = []
for r in [a for a in sys.argv[1:] if a[0] != "-"]:
    b = os.path.basename(r.rstrip("/"))
    for f in sorted(glob.glob(r + "/*/console.txt")):
        log, tick = figures.load(f); s = f.split("/")[-2]
        for w in ("Kindred", "Sol", "Echo"):
            L = [(i, x) for i, x in enumerate(log) if re.search(r"\b%s\b" % w, x[:60])]
            for k, (i, x) in enumerate(L):
                m = re.search(r"F-25c4fp: \w+ has had no step for \d+ ticks at (-?\d+), (-?\d+), (-?\d+) \((.*?)\); moves on toward (-?\d+), (-?\d+), (-?\d+)", x)
                if not m: continue
                C["moves"] += 1; end = next((y for _, y in L[k+1:k+400] if re.match(w + r" (native_\w+ [A-Z]+|died at)", y)), "")
                lab = re.search(r"\[(.*)\]$", end); lab = lab[1] if lab else end[:40]
                own = re.search(r"elsewhere|climb away|land first", lab)
                if own or not end: C["nothing else was under way"] += 1; continue
                q = re.sub(r"-?\d+", "N", lab); C["another task was under way"] += 1; K[q[:70]] += 1; P[q[:70]].add((b, s, w)); water = "Get out of the water" in lab
                if "-v" in sys.argv: print(b, s, w, tick(i), m[4][:60], "|", end[:110])
print(dict(C)); [print("  ", v, k, len(P[k]), "players") for k, v in K.most_common(20)]
