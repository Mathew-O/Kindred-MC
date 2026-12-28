"""2. Each step through alone: where the other two were, and when the next of them went in or could have. waiting.py RUN ... [-v]"""
import collections, sys
sys.dont_write_bytecode = True
sys.path[:0] = [__file__.rsplit("/", 1)[0] if "/" in __file__ else "."]
from company import *
TEN = 12000


def goals(g, w):
    return [(t, m[1]) for t, q, _ in g.own[w] for m in [re.match(r" goal at -?\d+ -?\d+ -?\d+: (.*)", q)] if m]
def dead(g, w): return [d["tick"] for d in g.deaths if d["player"] == w]


def look(g, w, t, x):
    """A teammate at a crossing: its goal then, since when it last died, how far off, when it next goes in, and what it did in the next ten minutes."""
    gl = goals(g, w); now = next((q for u, q in reversed(gl) if u <= t), ""); after = [q for u, q in gl if t <= u < t+TEN]
    d = [u for u in dead(g, w) if u <= t]; nd = [u for u in dead(g, w) if t < u <= t+TEN]
    p = g.place(w, t)[0]; me = g.place(x["player"], t-1)[0]
    # stood at the crossing's own stage, or in Prepare with nothing said to be wanting but the crossing
    nxt = min((y["began"] for y in g.trips if y["player"] == w and y["began"] > t), default=None)
    go = "End: Nether: Through the portal to the Nether"
    way = now.startswith(go) or any(q.startswith(go) for q in after)  # the crossing itself its step, not food or a shelter before it
    return dict(w=w, now=now, way=way, end="End: " in now, atgate="End: Nether" in now, gate10=any("End: Nether" in q for q in after), since=t-d[-1] if d else None, off=math.dist(p, me) if p and me else None,
                nxt=nxt-t if nxt else None, dies10=bool(nd), prep10=any("End: " in q for q in after) or "End: " in now)


def kind(m):
    if m["since"] is not None and m["since"] < TEN: return "died in the last ten minutes"
    q = m["now"]
    if not m["end"]: return "no portal of its own yet"
    if m["atgate"]: return "at the crossing's stage"
    k = re.search(r"End: (\w+(?: \w+)?): (.*?) - ", q); why = k[2] if k else q
    if "hurt" in why or "Out of food" in why: return "Prepare: hurt or out of food"
    if "food" in why.lower(): return "Prepare: food"
    if "kit" in why: return "Prepare: the trip's kit"
    return "Prepare: other"


if __name__ == "__main__":
    G = games([a for a in sys.argv[1:] if a != "-v"]); T = [(g, t) for g in G for t in g.trips]
    lone = [(g, t) for g, t in T if not any(y is not t and y["began"] <= t["began"] < y["end"] for y in g.trips)]
    print(len(lone), "of", len(T), "steps through were made with neither of the others in")
    K, went, could, gate, n, off = collections.Counter(), 0, 0, 0, collections.Counter(), []
    waits, ALL = [], []
    for g, t in lone:
        M = [look(g, w, t["began"], t) for w in WHO if w != t["player"]]
        ALL.append(M)
        for m in M: K[kind(m)] += 1
        a = [m for m in M if m["nxt"] is not None and m["nxt"] <= TEN]; went += bool(a)
        b = [m for m in M if m["gate10"] or m["atgate"]]; gate += bool(b or a)
        c = [m for m in M if m["prep10"] and not (m["since"] is not None and m["since"] < TEN) and not m["dies10"] and "hurt" not in m["now"]]; could += bool(c or a)
        waits.append(min((m["nxt"] for m in M if m["nxt"] is not None), default=None)); off += [m["off"] for m in M if m["off"] is not None and m["end"]]
        if "-v" in sys.argv: print(g.path.split("/")[-3], g.seed, t["player"], t["began"], t["ended"], round(t["ticks"]/1200, 1), "|", "; ".join("%s %s, %s off, next in %s min%s" % (m["w"], kind(m), m["off"] and round(m["off"]), m["nxt"] and round(m["nxt"]/1200, 1), ", dies" if m["dies10"] else "") for m in M))
    print("where the other two were:", K.most_common())
    N = len(lone)
    print("another went in within ten minutes: %d (%.0f%%); or stood at the crossing's stage in them: %d (%.0f%%); or was past its portal's lighting, alive all ten, not hurt and not just dead: %d (%.0f%%)" % (went, 100*went/N, gate, 100*gate/N, could, 100*could/N))
    y = sum(any(m["way"] and not m["dies10"] or m["nxt"] is not None and m["nxt"] <= TEN for m in M) for M in ALL); far = sum(any((m["way"] and not m["dies10"] or m["nxt"] is not None and m["nxt"] <= TEN) and m["off"] is not None and m["off"] <= 200 for m in M) for M in ALL)
    print("went in, or had the crossing itself as its step within the ten minutes and lived through them: %d (%.0f%%); and within 200 blocks: %d (%.0f%%)" % (y, 100*y/N, far, 100*far/N))
    w = sorted(x for x in waits if x is not None); print("minutes to the next of them:", len(w), "of", N, "; middle", round(w[len(w)//2]/1200, 1), "; within 5, 10, 20, 40:", [sum(x <= k*1200 for x in w) for k in (5, 10, 20, 40)])
    off.sort(); print("how far off, those past the portal's lighting:", len(off), "middle", round(off[len(off)//2]), "within 100, 200, 400:", [sum(o <= k for o in off) for k in (100, 200, 400)])
    # when a second one comes in: how far from the first, and how long until they are near, if ever
    D, first = [], []
    for g in G:
        for t in g.trips:
            m = [x for x in g.mates(t["player"], t["began"]+20) if x[0] is not None]
            if not m: continue
            D.append(m[0][0]); best = min((x[0][0] for u in range(t["began"], t["end"], 20) for x in [[y for y in g.mates(t["player"], u) if y[0] is not None]] if x), default=None); first.append(best)
    D.sort(); first.sort(); print("came in with one there already:", len(D), "; how far from it as it came in: middle", round(D[len(D)//2]), "within 32, 100, 200:", [sum(d <= k for d in D) for k in (32, 100, 200)], "; nearest they ever were in that trip: middle", round(first[len(first)//2]), "within 32:", sum(d <= 32 for d in first))
