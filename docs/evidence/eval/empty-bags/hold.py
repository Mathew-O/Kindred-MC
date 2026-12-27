"""The trips that went in with nothing to eat: what held them, what let them go, what food they knew of. hold.py RUN ... [-v] [--csv]   RUN holds SEED/console.txt"""
import collections, csv, os, re, sys
sys.dont_write_bytecode = True
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE + "/../nether-company", HERE + "/../deaths-reached/scripts", HERE + "/../fortress-stages"]
from company import *
import near, stages
WINDOW, REACH = 12000, 96
KIND = r"(cow|pig|sheep|chicken|rabbit|mooshroom|goat|hoglin|cod|salmon|horse|donkey)"


def sightings(g, w):
    """Where it knew of animals, by its own lines: (tick, what, how many, place). What it struck off, or hunted to the last, is put as 0."""
    out = []
    for u, x, _ in g.own[w]:
        m = re.search(r"(goes back to where it saw animals: |saw animals before: |strikes off where it saw animals, )(\d+) by a (\w+), \d+ off, (\d+) ticks ago, at (-?\d+), (-?\d+), (-?\d+)", x)
        if m: out.append((u if "strikes" in m[1] else u-int(m[4]), m[3], 0 if "strikes" in m[1] else int(m[2]), tuple(map(int, m.groups()[4:])), u)); continue
        m = re.search(r" hunt: strikes a (\w+), (\d+) of its kind in sight", x)
        if m: out.append((u, m[1], int(m[2])-1, g.place(w, u)[0], u)); continue
        m = re.search(r"(?:Approach|Hunt) " + KIND + r"\b", x)
        if m and ("food stock" in x or "food floor" in x or " goal at" in x): out.append((u, m[1], None, g.place(w, u)[0], u)); continue
        m = re.search(r"an animal in sight (?!none)([a-z_]+)", x)
        if m: out.append((u, m[1], None, g.place(w, u)[0], u))
    return sorted((s for s in out if s[3]), key=lambda s: s[4])


def known(S, t, me):
    """Of these, what still stood at a tick: seen in the last 12,000 ticks and not since struck off, hunted to the last or found gone within 24 blocks. A most: an animal it only walked up to is counted though it may have eaten it."""
    live = []
    for seen, kind, n, at, said in S:
        if said > t: break
        if n == 0: live = [l for l in live if not (l[1] == kind and math.dist(l[3], at) <= 24)]; continue
        live = [l for l in live if not (l[1] == kind and math.dist(l[3], at) <= 24)] + [(seen, kind, n, at)]
    return sorted((math.dist(me, l[3]), l[1], l[2], t-l[0], l[3]) for l in live if t-l[0] <= WINDOW)


def why(g, w, t, since):
    """The hold's own last line before it went in."""
    a = [(u, x) for u, x, _ in g.own[w] if since <= u <= t and re.search(r"crossing held \d+ ticks", x)]
    if not a: return None
    u, x = a[-1]; m = re.search(r"held (\d+) ticks, (\d+) by day, (\d+) with no task; ended: (.*?); food (\d+), (\d+) to eat, ate (.*) \(F", x)
    return dict(at=u, ticks=int(m[1]), day=int(m[2]), idle=int(m[3]), how=m[4], food=int(m[5]), ate=m[7])


if __name__ == "__main__":
    runs = [a for a in sys.argv[1:] if not a.startswith("-")]; R = [dict(g=g, t=t) for g in games(runs) for t in g.trips]; near.ready(R); memo = {}
    for r in R:
        g, t, w = r["g"], r["t"], r["t"]["player"]; line = next((x for v, x, _ in g.own[w] if v == t["began"] and "steps through the portal from overworld" in x), "")
        r["held"] = re.search(r"food held (.*?) \(F-25c6j\)", line)[1]; r["empty"] = r["held"] == "none"
        q, at, goals = stages.look(g, t); r["at"] = at
        if not r["empty"]: continue
        before = [x["end"] for x in g.trips if x["player"] == w and x["end"] <= t["began"]] + [d["tick"] for d in g.deaths if d["player"] == w and d["tick"] <= t["began"]]
        r["since"] = max(before, default=0); r["hold"] = why(g, w, t["began"], r["since"]); go = r["hold"]["at"] if r["hold"] else t["began"]
        life = max((d["tick"] for d in g.deaths if d["player"] == w and d["tick"] <= t["began"]), default=0)
        r["earlier"] = None if r["hold"] else why(g, w, t["began"], life)
        if (id(g), w) not in memo: memo[id(g), w] = sightings(g, w)
        me = g.place(w, go)[0]; r["known"] = known([s for s in memo[id(g), w]], go, me); r["go"], r["me"] = go, me
        fish = [(u, x) for u, x, _ in g.own[w] if go-WINDOW <= u <= go and re.search(r"water (\d+) off|water it has seen to fish|no water to fish|Fish for food", x)]
        r["fish"] = fish[-1][1] if fish else None; rod = [x for u, x, _ in g.own[w] if go-WINDOW <= u <= go and re.search(r"a rod (none|to make|in|\w+)", x)]; r["rod"] = re.search(r"a rod (none|to make|[\w ]+)", rod[-1])[1] if rod else "not said"
    E = [r for r in R if r["empty"]]; print(len(E), "of", len(R), "went in with nothing to eat, in", len({r["g"].path for r in E}), "games")
    how = collections.Counter((r["hold"]["how"] if r["hold"] else "no hold: let through before, and not fed since" if r["earlier"] and "hungry" in r["earlier"]["how"] else "no hold: " + (r["earlier"]["how"] if r["earlier"] else "none in that life")) for r in E)
    print("\nwhat let it go:"); [print("  %3d %s" % (n, h)) for h, n in how.most_common()]
    H_ = [r for r in E if r["hold"]]; md = lambda v: sorted(v)[len(v)//2] if v else None
    print("held:", len(H_), "ticks, middle", md([r["hold"]["ticks"] for r in H_]), "by day", md([r["hold"]["day"] for r in H_]), "with no task", md([r["hold"]["idle"] for r in H_]), "; minutes from let go to going in, middle", round(md([r["t"]["began"]-r["go"] for r in H_])/1200, 1), "; ate meanwhile:", sum(r["hold"]["ate"] != "nothing" for r in H_), "; food as let go", sorted(collections.Counter(r["hold"]["food"] for r in H_).items()))
    print("food going in", sorted(collections.Counter(r["t"]["food_in"] for r in E).items()))
    N = [r for r in E if r["known"] and r["known"][0][0] <= REACH]
    print("\nanimals known, seen within 12,000 ticks, by its own lines (a most): any", sum(bool(r["known"]) for r in E), "; within 96:", len(N), "; within 96 and more than one of a kind said:", sum(any(k[0] <= REACH and (k[2] or 0) > 1 for k in r["known"]) for r in E), "; how far, middle", N and round(md([r["known"][0][0] for r in N])))
    print("fish: water or fishing said in the last 12,000 ticks", sum(bool(r["fish"]) for r in E), "rod:", collections.Counter(r["rod"] for r in E))
    if "-v" in sys.argv:
        for r in E: print(r["g"].path.split("/")[-3], r["g"].seed, r["t"]["player"], r["t"]["began"], r["t"]["ended"], round(r["t"]["ticks"]/1200, 1), "| food in", r["t"]["food_in"], "| hold", r["hold"] and "%d/%d by day, %s, food %d, ate %s, %.1f min before" % (r["hold"]["ticks"], r["hold"]["day"], r["hold"]["how"], r["hold"]["food"], r["hold"]["ate"][:40], (r["t"]["began"]-r["go"])/1200), "| earlier", r["earlier"] and r["earlier"]["how"][:60], "| known", [(round(k[0]), k[1], k[2], k[3]) for k in r["known"][:3]], "|", (r["fish"] or "")[:90], "|", r["rod"])
    print("\nhow far the count of known animals rests on its rules: within 96 of where it was as it was let go")
    for name, age, drop in (("as above", WINDOW, True), ("nothing struck off or hunted out", WINDOW, False), ("no limit of age", 10**9, True), ("neither", 10**9, False)):
        n = 0
        for r in E:
            S = memo[id(r["g"]), r["t"]["player"]]
            n += any(s[4] <= r["go"] and r["go"]-s[0] <= age and s[2] != 0 and math.dist(r["me"], s[3]) <= REACH for s in S) if not drop else any(math.dist(r["me"], s[3]) <= REACH and r["go"]-s[0] <= age for i, s in enumerate([s for s in S if s[4] <= r["go"]]) if s[2] != 0 and not any(v[4] > s[4] and v[2] == 0 and v[1] == s[1] and math.dist(v[3], s[3]) <= 24 for v in S if v[4] <= r["go"]))
        print("  %-36s %d" % (name, n))
    print("sightings read, a player and game:", sorted(len(v) for v in memo.values())[len(memo)//2], "in the middle")
    print("\nmeals taken while the crossing was held, all holds, by the bar before each:")
    HL = [x for g in {id(r["g"]): r["g"] for r in R}.values() for w in WHO for u, x, _ in g.own[w] if re.search(r"crossing held \d+ ticks", x)]
    M = [(int(a), int(b)) for x in HL for a, b in re.findall(r"\(food (\d+) to (\d+)\)", x)]
    print("  holds", len(HL), "ended", collections.Counter(re.search(r"ended: ([^;,]*)", x)[1] for x in HL).most_common(), "; with a meal", sum("(food " in x for x in HL), "; meals", len(M), "; at 18 or 19 of 20:", sum(a >= 18 for a, b in M), "at 17:", sum(a == 17 for a, b in M), "under:", sum(a < 17 for a, b in M))
    X = [r for r in E if r["hold"] and "(food " in " (" + r["hold"]["ate"]]; print("  of the 59: ate while held", len(X), "; had a meal at 18 or 19 in it", sum(any(int(a) >= 18 for a in re.findall(r"food (\d+) to", r["hold"]["ate"])) for r in X))
    if "--csv" in sys.argv:
        with open(HERE + "/trips.csv", "w", newline="") as o:
            c = csv.writer(o, lineterminator="\n"); c.writerow("batch,seed,player,went_in,ended,minutes,food_going_in,held_ticks,by_day,no_task,let_go_by,food_let_go,meals_while_held,minutes_from_let_go,known_within_96,nearest_known,fortress,blaze_seen".split(","))
            for r in E:
                k = [z for z in r["known"] if z[0] <= REACH]; h = r["hold"]
                c.writerow([r["g"].path.split("/")[-3], r["g"].seed, r["t"]["player"], r["t"]["began"], r["t"]["ended"], round(r["t"]["ticks"]/1200, 1), r["t"]["food_in"], *((h["ticks"], h["day"], h["idle"], h["how"], h["food"], len(re.findall(r"food \d+ to", h["ate"])), round((r["t"]["began"]-r["go"])/1200, 1)) if h else ("", "", "", "no hold", "", "", "")), " ".join("%s:%d" % (z[1], z[0]) for z in k), round(r["known"][0][0]) if r["known"] else "", "yes" if "seen" in r["at"] else "", "yes" if "blaze seen" in r["at"] else ""])
    print("\nbeside the ones with food:")
    print("  %-26s %5s %5s %5s %6s %7s %8s %6s %6s" % ("", "trips", "died", "home", "hours", "an hour", "fortress", "blaze", "rod"))
    def say(n, A):
        h = sum(r["t"]["ticks"] for r in A)/HOUR; d = sum(r["t"]["ended"] == "died" for r in A)
        print("  %-26s %5d %5d %5d %6.1f %7.2f %8d %6d %6d" % (n, len(A), d, sum(r["t"]["ended"] == "home" for r in A), h, d/h if h else 0, sum("seen" in r["at"] for r in A), sum("blaze seen" in r["at"] for r in A), sum("rod in the bag" in r["at"] for r in A))); return d, h
    F = [r for r in R if not r["empty"]]; a, b = say("nothing to eat", E), say("something", F); print("   so few with something, by the hours: p %.3f" % fewer(b[0], a[0]+b[0], b[1]/(a[1]+b[1])))
    say("something, ready", [r for r in F if r["ready"]]); say("something, not ready", [r for r in F if not r["ready"]])
    ten = lambda A: (sum(r["t"]["ended"] == "died" and r["t"]["ticks"] <= 12000 for r in A), sum(min(r["t"]["ticks"], 12000) for r in A)/HOUR)
    c, d = ten(E), ten(F); print("  first ten minutes: nothing %d in %.1f h, %.2f; something %d in %.1f h, %.2f; p %.3f" % (*c, c[0]/c[1], *d, d[0]/d[1], fewer(d[0], c[0]+d[0], d[1]/(c[1]+d[1]))))
    L = sorted(F, key=lambda r: -r["t"]["ticks"]); e = lambda A: sum(r["t"]["ended"] == "died" for r in A)/(sum(r["t"]["ticks"] for r in A)/HOUR); print("  with something, the longest left out: %.2f, the three longest: %.2f" % (e(L[1:]), e(L[3:])))
    md2 = lambda A: round(sorted(r["t"]["ticks"] for r in A)[len(A)//2]/1200, 1); print("  minutes in, middle:", md2(E), md2(F))
