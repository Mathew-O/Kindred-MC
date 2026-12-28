"""The meals taken at 18 or 19 of 20 while a crossing was held: how many hurt, and would keeping them have ended the hold with food? meals.py RUN ... [-v]"""
import collections, os, re, sys
sys.dont_write_bytecode = True
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE + "/../nether-company", HERE + "/../deaths-reached/scripts"]
from company import *
import kit
FRESH = 600  # a health said longer ago than this is not taken for the health at the meal


def holds(g, w):
    """Each hold with its span and its own list of meals: what was in the bag, the bar before and after."""
    out = []
    for u, x, i in g.own[w]:
        m = re.search(r"crossing held (\d+) ticks.*?ended: (.*?); food (\d+), (\d+) to eat, ate (.*) \(F-", x)
        if not m: continue
        meals = [(kit_of(b), int(a), int(z)) for b, a, z in re.findall(r"([^()]*?) \(food (\d+) to (\d+)\)", m[5])]
        out.append(dict(end=u, line=i, ticks=int(m[1]), how=m[2], food=int(m[3]), meals=meals))
    return out


def kit_of(text): return [(int(n), k.strip().replace(" ", "_")) for n, k in re.findall(r"(\d+) ([a-z][a-z ]*)", text)]


def sure_hurt(bag, a):
    """By SurvivalPolicy.worthEating: unhurt it eats only what fills what is missing, a point over at most. So with nothing that small in the bag it was hurt."""
    p = [kit.POINTS.get(k, 0) for n, k in bag]
    return bool(p) and min(p) + a > 21


if __name__ == "__main__":
    G = games([a for a in sys.argv[1:] if not a.startswith("-")]); A = []
    for g in G:
        for w in WHO:
            hp = [(u, float(m[1] or m[2] or m[3])) for u, x, _ in g.own[w] for m in [re.search(r"\bhealth ([\d.]+)|\bat ([\d.]+) health|([\d.]+) health\b", x)] if m]
            food = [(u, int(m[1])) for u, x, _ in g.own[w] for m in [re.search(r"\bfood (\d+)\b", x)] if m and "to eat, ate" not in x]
            eats = [u for u, x, _ in g.own[w] if "native_eat COMPLETED" in x]; last = 0
            for h in holds(g, w):
                E = [u for u in eats if last < u <= h["end"]]; last = h["end"]; h.update(g=g, w=w, at=[])
                # its meals laid on its eatings, in order, the later the better where there are more eatings than meals
                k = len(E)
                for bag, a, z in reversed(h["meals"]):
                    k -= 1
                    while k >= 0:
                        b = next((v for u, v in reversed(food) if u < E[k]), None)
                        if b is None or abs(b-a) <= 1: break
                        k -= 1
                    u = E[k] if k >= 0 else None; near_ = [v for t, v in hp if u is not None and u-FRESH <= t <= u]
                    h["at"].insert(0, (u, near_[-1] if near_ else None))
                A.append(h)
    M = [(h, i, *m, *h["at"][i]) for h in A for i, m in enumerate(h["meals"])]; T = [m for m in M if m[3] in (18, 19)]
    print(len(A), "holds;", len(M), "meals;", len(T), "at 18 or 19; laid on an eating:", sum(m[5] is not None for m in T))
    c = collections.Counter()
    for h, i, bag, a, z, u, v in T: c["hurt, by the rule" if sure_hurt(bag, a) else "either, by the rule", "no health said" if v is None else "under 10" if v < 10 else "10 to under 18" if v < 18 else "18 to under 20" if v < 20 else "20"] += 1
    print("of these:"); [print("  %3d %s; last health said within %d ticks: %s" % (n, k[0], FRESH, k[1])) for k, n in sorted(c.items(), key=lambda z: -z[1])]
    hungry = [h for h in A if "hungry" in h["how"]]; pos = lambda h: [(m, at) for m, at in zip(h["meals"], h["at"]) if m[1] in (18, 19)]
    print("\nholds that ended hungry:", len(hungry), "; with any meal", sum(bool(h["meals"]) for h in hungry), "; with one at 18 or 19:", sum(bool(pos(h)) for h in hungry))
    surely = lambda m, at: sure_hurt(m[0], m[1]) or at[1] is not None and at[1] < 20
    print("  with one there surely hurt (by the rule, or by a health said):", sum(any(surely(m, at) for m, at in pos(h)) for h in hungry)); print("  the same, none under 10 said:", sum(any(surely(m, at) and not (at[1] is not None and at[1] < 10) for m, at in pos(h)) for h in hungry))
    # by the game's rule 1 health at 18 or 19 costs 6 exhaustion, 1.5 of the bar with no saturation left: it is healed whole before the bar is at 17 only when short of it by 1 at 18, by 2 at 19
    whole = lambda m, at: at[1] is not None and 20-at[1] <= (1 if m[1] == 18 else 2)
    print("  with one that would have been healed whole by the bar's fall to 17, and so kept:", sum(any(surely(m, at) and whole(m, at) for m, at in pos(h)) for h in hungry), "; health not said at any such meal:", sum(bool(pos(h)) and all(at[1] is None for m, at in pos(h) if surely(m, at)) and any(surely(m, at) for m, at in pos(h)) for h in hungry))
    could = lambda m, at: not (at[1] is not None and (at[1] >= 20 or not whole(m, at)))
    print("  the most there can be: with one that may have been hurt, and may have healed whole:", sum(any(could(m, at) for m, at in pos(h)) for h in hungry))
    X = [h for h in hungry if pos(h)]; print("  those", len(X), "by the meal's own size: a meal worth 3 or more at 19, or 4 or more at 18, was taken hurt;", collections.Counter(max((0 if not sure_hurt(m[0], m[1]) else 1) for m, at in pos(h)) for h in X))
    print("meals at 18 or 19 surely taken hurt:", sum(surely((m[2], m[3], m[4]), (m[5], m[6])) for m in T))
    v = sorted(m[6] for m in T if m[6] is not None and (sure_hurt(m[2], m[3]) or m[6] < 20)); print("health at the hurt ones, where said:", len(v), "middle", v[len(v)//2] if v else None, v)
    if "-v" in sys.argv:
        for h in hungry:
            if pos(h): print(h["g"].path.split("/")[-3], h["g"].seed, h["w"], h["end"], h["ticks"], h["how"][:50], [(m[0], m[1], m[2], at, "hurt" if surely(m, at) else "?") for m, at in pos(h)])
