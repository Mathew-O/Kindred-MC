"""The page's figures from search.py's rows: figures.py ROWS.json   (JSON=ROWS.json python3 -I search.py RUN ... --json)"""
import collections, itertools, json, math, re, statistics, sys
R = [r for r in json.load(open(sys.argv[1])) if not r["short"]]; med = lambda v: (lambda v: round(statistics.median(v), 1) if v else None)(list(v))
saw = {r["game"] for r in R if r["ended"] == "fortress seen"}; NO = [r for r in R if r["game"] not in saw]; YES = [r for r in R if r["game"] in saw]
G = lambda A: len({r["game"] for r in A}); told = lambda A: [r for r in A if r["told_at"] is not None]; ended = lambda A, e: [r for r in A if r["ended"] == e]
port = lambda r: tuple(map(int, r["portal"].split())); flat = lambda p, q: math.dist((p[0], p[2]), (q[0], q[2])); of = lambda g: sorted((r for r in R if r["game"] == g), key=lambda r: r["began"])
span = lambda r: zip(r["goals"], [x[0] for x in r["goals"][1:]] + [r["ticks"]])


def far(r):
    p = port(r); q = max((x for _, x in r["path"]), key=lambda x: flat(x, p)); return q[0]-p[0], q[2]-p[2]


def curve(A, n):
    """How far from its portal a trip had been once it had searched n ticks."""
    out = []
    for r in A:
        at = dict((u, p) for u, p in r["path"]); s = best = 0
        for (u, look, _), v in span(r):
            if u in at: best = max(best, flat(at[u], port(r)))
            s += v-u if look else 0
            if s >= n: out.append(best); break
    return len(out), med(out)


for name, A in (("no sighting", NO), ("a sighting", YES)):
    games = sorted({r["game"] for r in A}); first = [of(g)[0]["fortress_off"] for g in games]; s = sum(r["search"] for r in A); how = collections.Counter()
    for r in A: how.update({re.sub(r" \(tried.*", "", k): 0 for k in r["how"]}); [how.update({re.sub(r" \(tried.*", "", k): v}) for k, v in r["how"].items()]
    before = [sum(r["search"] for r in of(g) if r["began"]+r["ticks"] <= min(x["began"]+x["ticks"] for x in ended(of(g), "fortress seen"))) for g in games] if A is YES else [sum(r["search"] for r in of(g)) for g in games]
    print("\n## %s: %d trips, %d games; nearest fortress from the first portal %s, middle %s" % (name, len(A), len(games), sorted(first), med(first)))
    print("   ticks", med(r["ticks"] for r in A), "| search", med(r["search"] for r in A), "| got out", med(r["got_out"] for r in A), "| nearest it came", med(r["nearest_came"] for r in A), "| search a game, to the first sighting if any", med(before), sorted(before))
    print("   ended", {e: (len(ended(A, e)), G(ended(A, e))) for e in sorted({r["ended"] for r in A})})
    T = told(A); print("   told home for food %d in %d games: came home %d in %d, died %d; went in empty %d; told after %s ticks, %s of them searching" % (len(T), G(T), len(ended(T, "home for food")), G(ended(T, "home for food")), len(ended(T, "died")), sum(r["points_in"] == 0 for r in T), med(r["told_at"] for r in T), med(sum(min(v, r["told_at"])-u for (u, look, _), v in span(r) if look and u < r["told_at"]) for r in T)))
    D = [r for r in ended(A, "died") if r["told_at"] is None]; print("   died not told: %d in %d games" % (len(D), G(D)), dict(collections.Counter("lava" if "lava" in r["killer"] else "burned" if "burn" in r["killer"] else "a mob or a fall" for r in D)), "| all deaths in lava or fire", len([r for r in ended(A, "died") if re.search("lava|burn|fire$|into fire", r["killer"])]))
    W = [r for r in A if r["got_out"] >= 24]; q = lambda a, b: [r for r in W if a <= r["angle_off"] <= b]; print("   went 24 off: %d; within 45 degrees of it %d in %d games, over 90 %d in %d; ticks headed its way %.2f" % (len(W), len(q(0, 45)), G(q(0, 45)), len(q(91, 180)), G(q(91, 180)), sum(r["toward_ticks"] for r in A)/sum(r["headed_ticks"] for r in A)))
    print("   search", s, "by step", [(k, round(v/s, 2)) for k, v in how.most_common(5)])
    pairs = [(a, b) for a, b in itertools.combinations([r for r in A if r["got_out"] >= 48], 2) if a["game"] == b["game"] and math.dist(port(a), port(b)) < 24]
    for k in (True, False):
        P = [(a, b) for a, b in pairs if (a["player"] == b["player"]) == k]; c = [abs((math.degrees(math.atan2(*far(a))-math.atan2(*far(b)))+180) % 360-180) for a, b in P]; print("   pairs of trips by", "one player" if k else "two players", len(P), "within 45 degrees", sum(x <= 45 for x in c))
print("\n## by the nearest fortress's distance: trips, games that saw one of all, sightings, search ticks, told")
for a, b in ((0, 200), (201, 280), (281, 999)):
    A = [r for r in R if a <= r["fortress_off"] <= b]; g = [x for x in {r["game"] for r in R} if a <= of(x)[0]["fortress_off"] <= b]; print("  ", (a, b), len(A), "|", sum(x in saw for x in g), "of", len(g), "|", len(ended(A, "fortress seen")), "|", sum(r["search"] for r in A), "|", len(told(A)))
print("\n## by food points going in: trips, told, saw, ticks, search, got out")
for a, b in ((0, 0), (1, 11), (12, 23), (24, 999)):
    for n, B in (("all", R), ("no sighting", NO)): A = [r for r in B if a <= r["points_in"] <= b]; print("  ", (a, b), n, len(A), len(told(A)), len(ended(A, "fortress seen")), med(r["ticks"] for r in A), med(r["search"] for r in A), med(r["got_out"] for r in A))
print("\n## got out, by search ticks (trips that searched so long, middle)", {n: curve(R, n) for n in (1200, 2400, 4800, 9600, 19200)})
S = ended(R, "fortress seen"); see = [flat(r["path"][-1][1], tuple(map(int, re.search(r"at (-?\d+), (-?\d+), (-?\d+)", r["sight"]).groups()))) for r in S]; print("seen from: middle", med(see), "over 128:", sum(x > 128 for x in see))
print("\n## F-25c6v's metric: entry to first fortress seen, minutes"); P = collections.defaultdict(list)
for r in sorted(R, key=lambda r: (r["game"], r["began"])): P[(r["game"], r["player"])].append(r)
one = [v[0] for v in P.values()]; got = [v for v in P.values() if v[-1]["ended"] == "fortress seen"]; print("   players in", len(P), "| saw one", len(got), "| in the first trip", len(ended(one, "fortress seen")), "| Nether minutes to it", med(sum(r["ticks"] for r in v)/1200 for v in got), "| on the clock", med((v[-1]["began"]+v[-1]["ticks"]-v[0]["began"])/1200 for v in got), "| Nether minutes of those that never did", med(sum(r["ticks"] for r in v)/1200 for v in P.values() if v not in got))
T = {g: (min(r["began"]+r["ticks"] for r in ended(of(g), "fortress seen"))-of(g)[0]["began"])/1200 for g in saw}; print("   games", len(T), "of", G(R), "| first entry to first sighting, middle", med(T.values()), "|", {b: sorted(round(v, 1) for g, v in T.items() if g.startswith(b)) for b in sorted({r["batch"] for r in R})})
print("\n## the games without")
for g in sorted({r["game"] for r in NO}): A = of(g); print("  ", g, "| trips", len(A), "| fortress off", A[0]["fortress_off"], "| search", sum(r["search"] for r in A), "| told", len(told(A)), "| empty", sum(r["points_in"] == 0 for r in A), "| died", len(ended(A, "died")), "| got out", max(r["got_out"] for r in A), "| nearest", min(r["nearest_came"] for r in A), "| its way", sum(r["angle_off"] <= 45 for r in A if r["got_out"] >= 24), "of", sum(r["got_out"] >= 24 for r in A))
