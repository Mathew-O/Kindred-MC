"""Each trip into the Nether by a player that knows no fortress yet, and how it stood to the nearest one: search.py RUN ... [-v] [--csv OUT]   RUN holds SEED/console.txt
fortresses.json is truth.py's, from the seed, DIAGNOSIS ONLY. Trips, places and deaths are read by nether-company/company.py."""
import collections, csv, json, math, os, re, statistics, sys
sys.dont_write_bytecode = True
H = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [H + "/../nether-company"]
from company import *
F = json.load(open(os.path.dirname(os.path.abspath(__file__)) + "/fortresses.json"))
FIND, HOME = "Find a Nether fortress", "Back through the portal"
TURNED = re.compile(r" - (?:Walk to the portal|Look round for a way back|.*to the portal|.*to its portal)")
KNOWS = re.compile(r" sees a fortress at")
DIR = {"north": (0, -1), "east": (1, 0), "south": (0, 1), "west": (-1, 0)}
FOOD = {"cooked beef": 8, "cooked porkchop": 8, "cooked mutton": 6, "cooked chicken": 6, "cooked rabbit": 5, "cooked salmon": 6, "cooked cod": 5, "bread": 5, "beef": 3, "porkchop": 3, "rabbit": 3, "mutton": 2, "chicken": 2, "cod": 2, "salmon": 2, "apple": 4, "golden apple": 4, "carrot": 3, "baked potato": 5, "potato": 1, "melon slice": 2, "sweet berries": 2, "glow berries": 2, "mushroom stew": 6, "cookie": 2, "dried kelp": 1, "beetroot": 1, "rotten flesh": 0}


def off(p, bbs):
    """How far a place lies from a fortress's pieces, level ground only, and the nearest point of them."""
    best = None
    for x0, z0, x1, z1 in bbs:
        q = (min(max(p[0], x0), x1), min(max(p[2], z0), z1)); d = math.dist((p[0], p[2]), q)
        if best is None or d < best[0]: best = (d, q)
    return best


def nearest(seed, p): return min((off(p, b) + (i,) for i, (_, b) in enumerate(F[seed]) if b), key=lambda r: r[0])


def points(line):
    m = re.search(r"food held (.*?) \(", line); n = 0
    for k, w in re.findall(r"(\d+) ([a-z ]+)", m[1] if m and m[1] != "none" else ""):
        n += int(k)*FOOD[w.strip()]
    return n


def angle(a, b):
    na, nb = math.hypot(*a), math.hypot(*b)
    return math.degrees(math.acos(max(-1, min(1, (a[0]*b[0]+a[1]*b[1])/na/nb)))) if na and nb else None


def killer(x):
    m = re.search(r" died at [^:]*: \w+ (.*?) \(tick", x); return m[1] if m else ""


def returned(g, t):
    """The tick of a way home the log has no line of: later than its arrival, it stands where no walk could have taken it."""
    A = [(u, p) for u, p in g.at[t["player"]] if t["began"] + 100 >= u >= t["began"] or t["began"] < u < t["end"]]; there = False
    for (u, p), (v, r) in zip(A, A[1:]):
        if math.dist(p, r) > 40 and math.dist(p, r) > .35*(v-u) + 20:
            if there: return v - 1
            there = True


def trip(b, g, t, knew):
    w, t0, t1 = t["player"], t["began"], t["end"]; back = returned(g, t); t1 = back or t1; q = [(u, x) for u, x, _ in g.own[w] if t0 <= u <= t1]
    seen = next((u for u, x in q if KNOWS.search(x)), None); stop = seen or t1
    goals = [(u, tuple(map(int, m.groups()[:3])), m[4]) for u, x in q for m in [re.match(r" goal at (-?\d+) (-?\d+) (-?\d+): (.*)", x)] if m]
    # The first goals of a crossing are still given at the Overworld's portal: the Nether's are those past its Nether step.
    k = next((i for i, (_, _, a) in enumerate(goals) if not re.match(r"End: (Nether|Prepare)", a)), None)
    if k is None: return dict(batch=b, seed=g.seed, player=w, began=t0, ticks=t1-t0, short=True, ended=t["ended"])
    N = [r for r in goals[k:] if r[0] <= stop]
    if not N: N = goals[k:k+1]
    at = [(u, p) for u, p, _ in N] + [(u, p) for u, p in g.at[w] if N[0][0] <= u <= stop]; at.sort(key=lambda r: r[0])
    port = N[0][1]; d0, near, which = nearest(g.seed, port); bbs = F[g.seed][which][1]
    P = [p for _, p in at]; close, ctick, cp = min((off(p, bbs)[0], u-t0, p) for u, p in at); anyc = min(nearest(g.seed, p)[0] for p in P)
    flat = lambda p: math.dist((p[0], p[2]), (port[0], port[2])); far = max(P, key=flat); to = (near[0]-port[0], near[1]-port[2])
    use = collections.Counter(); way = collections.Counter(); how = collections.Counter()
    for (u, p, a), v in zip(N, [r[0] for r in N[1:]] + [stop]):
        n = v-u; kind = "home" if FIND in a and TURNED.search(a) else "search" if FIND in a else "home" if HOME in a else "gold" if "gold" in a else "fight" if re.search(r"[Ff]ight|cover|Close on|retreat", a) else "other"
        use[kind] += n
        if kind != "search":
            use[re.sub(r"-?\d+(\.\d+)?|\(tried.*", "", a.replace("End: Fortress: ", "")).split(" - ")[0][:60].strip()] += n if kind == "other" else 0; continue
        m = re.search(r" (north|east|south|west)\b", a)
        if m: way[m[1]] += n
        how[re.sub(r" (north|east|south|west)\b.*| for a fortress.*|:.*", "", a.split(" - ")[-1])] += n
    first = next((x for u, x in q if "steps through the portal from overworld" in x), ""); died = "" if back else next((x for u, x in g_own(g, w, t0, t1) if " died at" in x), "")
    food = next((x for u, x in q if "goes home for food" in x), None); clock = next((x for u, x in q if "turns back toward its Nether entry" in x), None); hurt = next((x for u, x in q if re.search(r"goes home, badly hurt", x)), None)
    lead = [a for _, _, a in N]; tail = "home for food" if food or any("for food" in a and HOME in a for a in lead) else ""
    tail = tail or ("home for its clock" if clock else "") or ("home, hurt" if hurt else "")
    end = "fortress seen" if seen else ("died" if t["ended"] == "died" and not back else tail or "home, not told" if back or t["ended"] == "home" else "the game's end")
    turns = [re.search(r"its way (\w+) (ended, no way on|ended, no headway|seen out)", x) for _, x in q]; c = collections.Counter(m[2] for m in turns if m)
    un = [x for _, x in q if "unseen north" in x]; none = sum("none anywhere" in x for x in un)
    m = re.search(r"overworld: food (\d+)", first); h = re.search(r"health ([\d.]+)", first); toward = angle((far[0]-port[0], far[2]-port[2]), to)
    good = sum(n for s, n in way.items() if DIR[s][0]*to[0]+DIR[s][1]*to[1] > .707*math.hypot(*to)*.9999)
    return dict(batch=b, seed=g.seed, player=w, began=t0, ticks=stop-t0, short=False, ended=end, told=tail, killer=killer(died), search=use["search"], gold=use["gold"], home=use["home"], fight=use["fight"], other=use["other"], food_in=m and int(m[1]), points_in=points(first), health_in=h and float(h[1]),
                portal=" ".join(map(str, port)), fortress=" ".join(map(str, F[g.seed][which][0])), fortress_off=round(d0), nearest_came=round(close), nearest_at=ctick, nearest_place=" ".join(map(str, cp)), any_came=round(anyc), got_out=round(flat(far)), angle_off=toward and round(toward), headings=" ".join("%s %d" % r for r in way.most_common()), toward_ticks=good, headed_ticks=sum(way.values()),
                dead_ends=c["ended, no way on"], no_headway=c["ended, no headway"], seen_out=c["seen out"], none_anywhere=none, unseen_lines=len(un), how=dict(how), uses=dict(use), seen_after=seen and seen-t0, clock=bool(clock), last=lead[-1][:90], path=[(u-t0, p) for u, p in at], goals=[(u-t0, FIND in a and not TURNED.search(a), a) for u, _, a in N], told_at=min([u-t0 for u, x in q if 'goes home for food' in x and u <= stop] + [u-t0 for u, _, a in N if 'for food' in a and HOME in a], default=None), sight=next((x for u, x in q if KNOWS.search(x)), None), hungry='let in hungry' in (food or ''), game=(b, g.seed), known_before=knew, to=(round(to[0]), round(to[1])), farpt=(far[0]-port[0], far[2]-port[2]))


def g_own(g, w, a, b): return [(u, x) for u, x, _ in g.own[w] if a <= u <= b+20]


def all_of(runs):
    R, S, G = [], [], []
    for r in runs:
        b = os.path.basename(r.rstrip("/"))
        for g in games([r]):
            G.append((b, g.seed)); 
            for w in WHO:
                ks = [u for u, x, _ in g.own[w] if KNOWS.search(x)]; k = min(ks, default=None)
                for t in g.trips:
                    if t["player"] == w and (k is None or t["began"] <= k): R.append(trip(b, g, t, False))
    return R, G


if __name__ == "__main__":
    args = sys.argv[1:]; out = args.pop(args.index("--csv")+1) if "--csv" in args else None
    R, G = all_of([a for a in args if not a.startswith("-")]); L = [r for r in R if not r["short"]]; saw = {r["game"] for r in L if r["ended"] == "fortress seen"}
    if "-v" in args:
        for r in R: print(" | ".join(str(r.get(k)) for k in ("batch", "seed", "player", "began", "ticks", "search", "gold", "ended", "told", "killer", "food_in", "points_in", "portal", "fortress", "fortress_off", "nearest_came", "got_out", "angle_off", "headings", "dead_ends", "seen_out", "none_anywhere", "last")))
    med = lambda v: statistics.median(v) if v else None
    print(len(G), "games,", len(R), "trips by players that knew no fortress,", len(R)-len(L), "with no goal of their own in the Nether;", len(saw), "games saw one")
    for n, A in (("no sighting", [r for r in L if r["game"] not in saw]), ("a sighting", [r for r in L if r["game"] in saw])):
        gs = {r["game"] for r in A}; per = collections.Counter()
        for r in A: per[r["game"]] += r["search"]
        print("\n## %s: %d trips, %d games" % (n, len(A), len(gs)))
        print("   nearest fortress off, middle of trips", med([r["fortress_off"] for r in A]), "of games (its first portal)", med([next(r["fortress_off"] for r in A if r["game"] == g) for g in gs]), sorted(next(r["fortress_off"] for r in A if r["game"] == g) for g in gs))
        print("   ticks a trip", med([r["ticks"] for r in A]), "search a trip", med([r["search"] for r in A]), "search a game", med(list(per.values())), "all", sum(per.values()), "got out", med([r["got_out"] for r in A]))
        print("   nearest it came, middle", med([r["nearest_came"] for r in A]), "within 128:", sum(r["nearest_came"] <= 128 for r in A), "came nearer by", med([r["fortress_off"]-r["nearest_came"] for r in A]))
        f = [r for r in A if r["got_out"] >= 24]; print("   went 24 or more off", len(f), "of these toward it (within 45 degrees)", sum(r["angle_off"] <= 45 for r in f), "away (over 90)", sum(r["angle_off"] > 90 for r in f))
        print("   headed ticks", sum(r["headed_ticks"] for r in A), "toward", sum(r["toward_ticks"] for r in A))
        print("   ended", collections.Counter(r["ended"] for r in A).most_common()); print("   games by end", {e: len({r["game"] for r in A if r["ended"] == e}) for e in {r["ended"] for r in A}})
        print("   told home first", collections.Counter(r["told"] for r in A)); print("   use", {k: sum(r[k] for r in A) for k in ("ticks", "search", "gold", "home", "fight", "other")})
    if "--json" in args: json.dump([dict(r, game="/".join(r["game"])) if "game" in r else r for r in R], open(os.environ["JSON"], "w"))
    if out:
        with open(out, "w", newline="") as o: c = csv.DictWriter(o, [k for k in L[0] if k not in ("how", "uses", "game", "known_before", "short", "to", "farpt", "clock", "path", "goals", "sight")], extrasaction="ignore", lineterminator="\n", restval=""); c.writeheader(); c.writerows(R)
