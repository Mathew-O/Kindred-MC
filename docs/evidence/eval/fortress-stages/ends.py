"""What ended each trip at a fortress: ends.py RUN ... [-v]   A trip has turned for home once its plan's step is the way back for food and it asks for no more search after."""
import collections, sys
sys.dont_write_bytecode = True
sys.path[:0] = [__file__.rsplit("/", 1)[0] if "/" in __file__ else "."]
from stages import *
HOME = "Back through the portal for food"
SEARCH = re.compile(r"Look for blazes|Find a Nether fortress|A blaze in sight")


def turned(t, goals):
    """The first ask for the way home, and the last search asked for after it; the tick from which home was asked for and search in under a tenth of what was asked."""
    first = next((u for u, x in goals if HOME in x), None)
    if first is None: return None, None
    after = [(u, HOME in x) for u, x in goals if (HOME in x or SEARCH.search(x)) and u >= first]
    best = None
    for i, (u, h) in enumerate(after):
        rest = after[i:]
        if h and sum(b for _, b in rest) >= .5*len(rest): best = u; break
    return first, best


def cause(d):
    m = re.match(r" died at [^:]*: \w+ (.*?) \(tick", d); return m[1] if m else ""


if __name__ == "__main__":
    A = all_of([a for a in sys.argv[1:] if not a.startswith("-")]); mn = lambda v: round(v/1200, 1); C = collections.defaultdict(list)
    for g, t, q, at, goals in A:
        first, best = turned(t, goals); d = next((x for u, x in q if x.startswith(" died at")), "")
        f = [(u, int(m[1])) for u, x in q for m in [re.search(r"\bfood (\d+)\b", x)] if m and "food floor" not in x]
        fd = lambda u: next((v for w, v in reversed(f) if w <= u), t["food_in"]) if u else None
        hp = lambda u: next((float(m[1]) for w, x in reversed(q) if w <= u for m in [re.search(r"health ([\d.]+)|\(([\d.]+) health\)", x)] if m and m[1]), t["health_in"]) if u else None
        stage = lambda u: NAMES[max((NAMES.index(n) for n in at if at[n] <= u), default=0)]
        bag = [(u, int(m[1])) for u, x in q for m in [re.search(r"food in the bag: \d+ points?, (\d+) items", x)] if m]
        row = dict(id="%s %s %s %d" % (g.path.split("/")[-3], g.seed, t["player"], t["began"]), game=g.path, end=t["ended"], by=cause(d), min=mn(t["ticks"]), far=NAMES[far(at)], first=first, best=best, kind="home, hungry" if t["ended"] == "home" else "died" if d else "still in")
        row["hungry"] = best is not None; row["stage"] = stage(best) if best else None
        row["txt"] = "far %s | first asked home %s (food %s, health %s) | for good %s at '%s' food %s, %s min before the end" % (row["far"], first and mn(first-t["began"]), fd(first), hp(first), best and mn(best-t["began"]), row["stage"], fd(best), best and mn(t["end"]-best))
        C[row["end"] + (" after turning for home, hungry" if best else "")].append(row)
    for k, R in sorted(C.items(), key=lambda kv: -len(kv[1])):
        print("\n%s: %d, in %d games; stage at the turn %s; furthest %s" % (k, len(R), len({r["game"] for r in R}), dict(collections.Counter(r["stage"] for r in R)), dict(collections.Counter(r["far"] for r in R))))
        for r in R: print("   ", r["id"], r["min"], "min |", r["by"], "|", r["txt"])
