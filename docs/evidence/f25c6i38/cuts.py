"""F-25c6i38: runs of a task begun and cut for a hazard, over and over: cuts.py RUN ... [LEAST]   A run ends 100 ticks after its last cut. RUN holds SEED/console.txt"""
import collections, glob, os, re, sys
sys.dont_write_bytecode = True
H = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [H + "/../eval/nether-deaths/scripts"]
import figures
A = sys.argv[1:]; LEAST = int(A.pop()) if A[-1].isdigit() else 100
CUT = re.compile(r"^(Kindred|Sol|Echo) native_(\w+) CANCELLED: Hazard/threat detected"); HP = re.compile(r"health ([\d.]+)"); n = 0
for r in A:
    for f in sorted(glob.glob(r + "/*/console.txt")):
        log, tick = figures.load(f); runs = {}; hp = {}; floor = {}
        def close(w):
            global n
            q = runs.pop(w, None)
            if q and sum(q["what"].values()) >= LEAST:
                n += 1; print(os.path.basename(r.rstrip("/")), f.split("/")[-2], w, q["a"], q["b"]-q["a"], "ticks |", dict(q["what"].most_common(3)), "| health", q["h"], "to", "dead" if q.get("dead") else q["h1"], "|", q["floor"][:70], "|", q["at"])
        for i, x in enumerate(log):
            m = re.match(r"(?:F-[\w-]+: )?(Kindred|Sol|Echo)\b", x)
            if not m: continue
            w = m[1]; h = HP.search(x); t = tick(i)
            if h: hp[w] = float(h[1])
            s = re.search(r"trigger hazard; saw (.*?) (?:under it|at its feet|\()", x)
            if s: floor[w] = s[1]; at = re.search(r"spell at (-?\d+, -?\d+, -?\d+)", x); floor[w+"at"] = at[1] if at else ""
            q = runs.get(w)
            if q and re.match(w + r" died at", x) and t-q["b"] <= 300: q["dead"] = 1; close(w); continue
            if q and t-q["b"] > 100: close(w); q = None
            c = CUT.match(x)
            if c:
                q = runs.setdefault(w, dict(a=t, b=t, what=collections.Counter(), h=hp.get(w), h1=hp.get(w), floor=floor.get(w, "?"), at=floor.get(w+"at", "")))
                q["b"] = t; q["what"][c[2]] += 1
            if q: q["h1"] = hp.get(w)
        for w in list(runs): close(w)
print(n, "runs of", LEAST, "or more")
