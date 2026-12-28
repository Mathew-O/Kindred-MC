"""Where trips to a fortress stop, by the first thing that turned or killed them (F-25c6i37): again.py RUN ... [--csv OUT] [-v]
Stages and trips are stages.py's, with two more: the rod carried 24 blocks clear of every brick it walked to and of where it was picked up, and the rod home."""
import collections, csv, math, os, re, sys
sys.dont_write_bytecode = True
sys.path[:0] = [os.path.dirname(os.path.abspath(__file__))]
from ends import *
import kit
RAW = {"beef": 8, "porkchop": 8, "mutton": 6, "chicken": 6, "rabbit": 5, "cod": 5, "salmon": 6, "potato": 5}  # What each gives cooked.
MORE = NAMES + ["rod out", "rod home"]
CLEAR = 24


def bag(x):
    """The crossing's food: points, points raw, points were it all cooked, and the words."""
    m = re.search(r"food held (.*?) \(", x); held = m[1] if m else "none"; p = r = c = 0
    for n, k in re.findall(r"(\d+) ([a-z ]+)", held if held != "none" else ""):
        v = int(n)*kit.POINTS.get(k.strip().replace(" ", "_"), 0); p += v; r += v if k.strip() in RAW else 0; c += int(n)*RAW[k.strip()] if k.strip() in RAW else v
    return p, r, c, held


def rodway(g, t, q, at):
    """Whether its rod was its own blaze's, when it was clear of the fortress with it, and whether it came home."""
    if "rod in the bag" not in at: return None
    u0 = at["rod in the bag"]; w = t["player"]; spots = [p for p in [g.place(w, u0, t)[0]] if p]
    for u, x in q:
        m = re.search(r"to the brick at (-?\d+), (-?\d+), (-?\d+)", x)
        if m: spots.append(tuple(map(int, m.groups())))
    at_ = [(u, p) for u, p in g.at[w] if u0 < u <= t["end"]]
    out = next((u for u, p in at_ if spots and min(math.dist(p[::2], s[::2]) for s in spots) >= CLEAR), None)
    if out is None and t["ended"] == "home": out = t["end"]
    if out is not None: at["rod out"] = out
    if t["ended"] == "home": at["rod home"] = t["end"]
    # A pile's rods come with the pile's other things within a second; a blaze's comes by itself after a hit.
    near = [x for u, x in q if abs(u-u0) <= 20 and re.search(r" picked up \d+ minecraft:", x)]
    return "a pile's" if len(near) > 4 else "its own"


def row(g, t, q, at, goals):
    w = t["player"]; rod = rodway(g, t, q, at); line = next((x for v, x, _ in g.own[w] if v == t["began"] and "steps through the portal from overworld" in x), "")
    p, raw, cooked, held = bag(line); m = re.search(r"overworld: food (\d+)", line); h = re.search(r"health ([\d.]+)", line)
    first, best = turned(t, goals); died = next((x for u, x in q if x.startswith(" died at")), ""); st = lambda u: MORE[max((MORE.index(n) for n in at if at[n] <= u), default=0)]
    before = max([x["end"] for x in g.trips if x["player"] == w and x["end"] <= t["began"]] + [0])  # Its last visit's end: a hold before that isn't this one's.
    why = next((x for v, x, _ in reversed(g.own[w]) if before < v <= t["began"] and re.search(r"crossing held \d+ ticks.*ended: ", x)), "")
    c = ("food", st(first)) if first is not None else ("killed", st(t["end"])) if died else ("the game's end", st(t["end"])) if t["ended"] != "home" else ("home, not told", st(t["end"]))
    return dict(batch=g.path.split("/")[-3], seed=g.seed, player=w, went_in=t["began"], minutes=round(t["ticks"]/1200, 1), ended=t["ended"], killer=cause(died), food_in=m and int(m[1]), health_in=h and float(h[1]), points_in=p, raw_in=raw, if_cooked=cooked, held_ticks=int((re.search(r"crossing held (\d+)", why) or [0, 0])[1]), held=held,
                let_through=re.search(r"ended: (.*?);", why)[1] if re.search(r"ended: (.*?);", why) else "", furthest=MORE[max((MORE.index(n) for n in at), default=0)], first_cause=c[0], at_stage=c[1], told_after="" if first is None else round((first-t["began"])/1200, 1), rod=rod or "", at=at, game=g.path)


if __name__ == "__main__":
    args = sys.argv[1:]; out = args.pop(args.index("--csv")+1) if "--csv" in args else None
    R = [row(*a) for a in all_of([a for a in args if not a.startswith("-")])]; G = lambda A: len({r["game"] for r in A})
    print(len(R), "trips in", G(R), "games")
    for n in MORE:
        A = [r for r in R if n in r["at"]]; print("  %-16s reached %2d in %2d games; furthest for %2d" % (n, len(A), G(A), sum(r["furthest"] == n for r in R)))
    N = [r for r in R if "rod home" not in r["at"]]; print(len(N), "trips with no rod home, in", G(N), "games: the first cause, by stage")
    C = collections.defaultdict(list)
    for r in N: C[(r["first_cause"], r["at_stage"])].append(r)
    for k, A in sorted(C.items(), key=lambda kv: (kv[0][0], MORE.index(kv[0][1]))): print("  %-14s %-16s %2d in %2d games; %s; home %d in %d games" % (k + (len(A), G(A), dict(collections.Counter(r["ended"] for r in A)), sum(r["ended"] == "home" for r in A), G([r for r in A if r["ended"] == "home"]))))
    F = [r for r in N if r["first_cause"] == "food"]; early = [r for r in F if MORE.index(r["at_stage"]) < 2]
    for n, A in (("told home for food", F), ("  before a blaze was seen", early), ("  ... and came home", [r for r in early if r["ended"] == "home"])):
        print("%s: %d in %d games; nothing to eat going in %d (in %d), all of it raw %d, some raw %d; let through by a clock %d; told within half a minute %d" % (n, len(A), G(A), sum(r["points_in"] == 0 for r in A), G([r for r in A if r["points_in"] == 0]), sum(r["points_in"] > 0 and r["raw_in"] == r["points_in"] for r in A), sum(r["raw_in"] > 0 for r in A), sum("let through" in r["let_through"] for r in A), sum(r["told_after"] <= .5 for r in A)))
        print("    let through:", dict(collections.Counter(r["let_through"] for r in A)))
    if "-v" in sys.argv:
        for r in R: print("  ", *(r[k] for k in ("batch", "seed", "player", "went_in", "minutes", "ended", "first_cause", "at_stage", "furthest", "food_in", "health_in", "points_in", "raw_in", "told_after", "let_through", "killer", "rod")), sep=" | ")
    if out:
        with open(out, "w", newline="") as o:
            c = csv.DictWriter(o, [k for k in R[0] if k not in ("at", "game")], extrasaction="ignore", lineterminator="\n"); c.writeheader(); c.writerows(R)
