"""F-25c4ea2: did eating more help? Fights begun under 14 health with the bar under 18, and how many of them follow a raw meal the outline would have cooked.
usage: good.py DEATHS.csv BATCH=DIR ..."""
import os, sys, io, contextlib
HERE = os.environ.get("EA2", os.path.dirname(os.path.abspath(__file__)))
with contextlib.redirect_stdout(io.StringIO()): exec(open(os.environ.get("LOOK", HERE + "/look.py")).read())
F = []; games = 0; deaths = {}
for a in args[1:]:
    b, d = a.split("=")
    for f in sorted(glob.glob(d + "/*/*/console.txt")):
        L, tick = lines(f); games += 1; s = f.split("/")[-2]
        for p in NAMES:
            last = -10**9
            for i, l in enumerate(L):
                if l.startswith(p + " died at"): deaths.setdefault((b, s, p), []).append(tick(i)); last = -10**9; continue
                m = re.match(p + r" fight starts with (\w+): health ([\d.]+), food (\d+)", l)
                if not m: continue
                t = tick(i); new = t-last > 200; last = t
                if new: F.append(dict(k=(b, s, p), t=t, mob=m[1], hp=float(m[2]), food=int(m[3])))
low = [x for x in F if x["hp"] < 14 and x["food"] < 18]
at = lambda x: where(dict(batch=x["k"][0], seed=x["k"][1], player=x["k"][2], tick=x["t"]))
print("games", games, "fights (200 ticks apart)", len(F), "under 14 health", sum(x["hp"] < 14 for x in F), "and the bar under 18:", len(low), "= %.1f a game" % (len(low)/games), "; Overworld", sum(at(x) == "overworld" for x in low))
print("a game:", dict(sorted(collections.Counter(x["k"][1] for x in low).items())), "players", len({x["k"] for x in low}))
reach = [m for m in C if where(m) == "overworld" and quiet(m, 300)]
for back in (6000, 3000):
    n = c = 0; who = set()
    for x in low:
        prev = max([t for t in deaths.get(x["k"], []) if t < x["t"]], default=0)
        ms = [m for m in reach if (m["batch"], m["seed"], m["player"]) == x["k"] and max(prev, x["t"]-back) <= m["tick"] < x["t"]]
        if ms: n += 1
        if ms and min(20, x["food"]+sum(m["gain"] for m in ms)) >= 18: c += 1; who.add(x["k"])
    print("  of them a meal it would have cooked in the", back, "ticks before:", n, "; the bar then 18 or more, at most:", c, "players", len(who))
dead = [x for x in low if any(0 <= t-x["t"] <= 600 for t in deaths.get(x["k"], []))]
print("  died within 600 ticks of the start:", len(dead), "of", sum(map(len, deaths.values())), "deaths")
print("--- looser: any raw meal with a furnace and fuel, any world, a mob near or not")
for back in (6000, 12000, 24000):
    n = c = 0
    for x in low:
        prev = max([t for t in deaths.get(x["k"], []) if t < x["t"]], default=0)
        ms = [m for m in C if (m["batch"], m["seed"], m["player"]) == x["k"] and max(prev, x["t"]-back) <= m["tick"] < x["t"]]
        n += bool(ms); c += bool(ms) and x["food"]+sum(m["gain"] for m in ms) >= 18
    print("  within", back, "in that life:", n, "; 18 or more then, at most", c)
print("--- any meal at all in the 6000 before, in that life:", sum(any((m["batch"], m["seed"], m["player"]) == x["k"] and max([t for t in deaths.get(x["k"], []) if t < x["t"]], default=0, key=lambda v: v) <= m["tick"] and x["t"]-6000 <= m["tick"] < x["t"] for m in meals) for x in low), "of", len(low))
FOOD_GOAL = re.compile(r"food for the work ahead|Hunt|hunt|[Ff]ish|for food|for animals|Approach (?:cow|pig|sheep|chicken|rabbit)|Pick up food|hungry|Stock some food|where it saw (?:food|game)")
mins = 0; pts = 0; per = collections.Counter(); perp = collections.Counter()
for a in args[1:]:
    b, d = a.split("=")
    for f in sorted(glob.glob(d + "/*/*/console.txt")):
        L, tick = lines(f)
        for p in NAMES:
            g = [(tick(i), l.split(": ", 1)[1]) for i, l in enumerate(L) if l.startswith(p + " goal at")]
            for (t, l), (u, _) in zip(g, g[1:]):
                if FOOD_GOAL.search(l) and not re.search("Pick up food", l): mins += (u-t)/1200; per[f.split('/')[-2]] += (u-t)/1200; perp[l.split(' - ')[-1].split(' at ')[0].split(':')[0].split(' (')[0][:44]] += (u-t)/1200
            for l in L:
                m = re.match(p + r" picked up (\d+) minecraft:(\w+)", l)
                if m and m[2] in RAW: pts += int(m[1])*RAW[m[2]]
print("minutes with a goal for food %.0f, %.1f a game (walks to food it can't pick up left out); raw meat and fish picked up %d points: %.2f minutes a point" % (mins, mins/games, pts, mins/pts))
bouts = []
for m in sorted(reach, key=lambda m: (m["batch"], m["seed"], m["player"], m["tick"])):
    if bouts and (bouts[-1][-1]["batch"], bouts[-1][-1]["seed"], bouts[-1][-1]["player"]) == (m["batch"], m["seed"], m["player"]) and m["tick"]-bouts[-1][-1]["tick"] <= 1200: bouts[-1].append(m)
    else: bouts.append([m])
wait = sum(200*len(b)+100 for b in bouts)/1200
print("bouts", len(bouts), "; the pieces' own cooking %.0f minutes, %.1f a game" % (wait, wait/games))
import statistics as st
v = [per[k] for k in sorted(per)]; print("by game", {k: round(x) for k, x in per.items()}, "spread (sd) %.0f, of a ten-game mean %.0f" % (st.stdev(v), st.stdev(v)/len(v)**.5)); print("at", [(k, round(x)) for k, x in perp.most_common(12)])
