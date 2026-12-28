"""F-25c4ea2, part 2: at how many crossings into the Nether with raw meat it had a furnace and fuel. usage: cross.py DEATHS.csv TRIPS.csv BATCH=DIR ...
(raw.py's reckoning of the bag, looked at as it steps through; the food by the crossing's own line)"""
import sys, io, contextlib, os, re, csv, collections
HERE = os.environ.get("EA2", os.path.dirname(os.path.abspath(__file__)))
src = open(HERE + "/raw.py").read(); args = sys.argv[1:]
sys.argv = ["raw.py", args[0], "/dev/null"] + args[2:]
crossings = []
hook = '        if (m := re.search(r"\\bfood (\\d+)\\b", l)): hunger.append((t, int(m[1])))\n'
assert src.count(hook) == 1
src = src.replace(hook, hook + '''        if (m := re.match(p + r" steps through the portal from overworld: (.*)", l)):
            near = any(sum((a-b)**2 for a, b in zip(q, pos)) <= 256 for q in placed)
            crossings.append(dict(batch=batch, seed=s, player=p, tick=t, line=m[1], furnace="held" if furn > 0 else "within 16" if near else "", coal=coal, wood=w, pos=pos,
                 since_mob=t-th[-1] if th else 10**6, checked=max([T for T, _ in used_snaps if T <= t], default=None)))
''').replace('T, j = snaps.pop(0); inv', 'T, j = snaps.pop(0); used_snaps.append((T, 0)); inv').replace('global drops\n', 'global drops\n    used_snaps = []\n')
with contextlib.redirect_stdout(io.StringIO()): exec(src.split("hit = collections")[0])
R3 = {"beef": 3, "porkchop": 3, "mutton": 2, "chicken": 2, "rabbit": 3, "cod": 2, "salmon": 2}
for c in crossings:
    held = re.search(r"food held (.*?) \(F-25c6j\)", c["line"]); c["held"] = held[1] if held else "?"
    c["raw"] = {k: int(n) for n, k in re.findall(r"(\d+) (beef|porkchop|mutton|chicken|rabbit|cod|salmon)\b", c["held"]) }
    for n, k in re.findall(r"(\d+) cooked (\w+)", c["held"]): c["raw"].pop(k, None) if False else None
    c["n"] = sum(c["raw"].values()); c["gain"] = sum(GAIN[k]*n for k, n in c["raw"].items())
    c["pick"] = "pickaxes none" not in c["line"]; c["bar"] = int(re.search(r"food (\d+)", c["line"])[1])
trips = {(r["batch"], r["seed"], r["player"], int(r["went_in"])) for r in csv.DictReader(open(args[1]))}
def fort(c): return any((c["batch"], c["seed"], c["player"]) == t[:3] and abs(c["tick"]-t[3]) <= 100 for t in trips)
def tab(name, cs):
    raw = [c for c in cs if c["n"]]; f = [c for c in raw if c["furnace"]]; both = [c for c in f if c["coal"] or c["wood"] >= 10]; q = [c for c in both if c["pick"]]
    print(f"{name}: {len(cs)} crossings; raw meat {len(raw)}; ... a furnace {len(f)} (held {sum(c['furnace'] == 'held' for c in f)}); ... coal {sum(c['coal'] > 0 for c in f)}, coal or 10 planks' worth {len(both)}, any wood {sum(c['coal'] > 0 or c['wood'] > 0 for c in f)}; ... and a pickaxe {len(q)}; no mob for 200 ticks {sum(c['since_mob'] >= 200 for c in q)}")
    print("    pieces a crossing", sorted(c["n"] for c in both), "points gained", sum(min(c["gain"], 10**6) for c in both), "| raw meat, fuel but no furnace", sum(not c["furnace"] and (c["coal"] > 0 or c["wood"] >= 10) for c in raw), "| neither", sum(not c["furnace"] and not c["coal"] and c["wood"] < 10 for c in raw))
tab("all", crossings); tab("to a fortress", [c for c in crossings if fort(c)])
for b in sorted({c["batch"] for c in crossings}): tab(b, [c for c in crossings if c["batch"] == b])
if "-v" in args or os.environ.get("V"):
    for c in sorted((c for c in crossings if c["n"]), key=lambda c: (c["batch"], c["seed"], c["player"], c["tick"])):
        print(c["batch"], c["seed"], c["player"], c["tick"], "F" if fort(c) else "-", "|", c["held"], "| furnace", c["furnace"] or "no", "coal", c["coal"], "wood", c["wood"], "pick", c["pick"], "bar", c["bar"], "mob", c["since_mob"], "bag seen", c["checked"], c["pos"])
P = {**R3, "cooked_beef": 8, "cooked_porkchop": 8, "cooked_mutton": 6, "cooked_chicken": 6, "cooked_rabbit": 5, "cooked_cod": 5, "cooked_salmon": 6, "bread": 5, "apple": 4, "carrot": 3, "golden_apple": 4, "baked_potato": 5}
def points(c, cooked, most=8):
    tot = left = 0; left = most
    for n, k in re.findall(r"(\d+) ([a-z ]+?)(?=,|$)", c["held"]):
        k = k.strip().replace(" ", "_"); n = int(n); tot += n*P.get(k, 0)
        if cooked and k in R3: g = min(n, left); tot += g*GAIN[k]; left -= g
    return tot
can = lambda c: c["n"] and c["furnace"] and (c["coal"] or c["wood"] >= 10) and c["pick"] and c["since_mob"] >= 200
for name, cs in (("all", crossings), ("to a fortress", [c for c in crossings if fort(c)])):
    now = sum(points(c, False) >= 24 for c in cs); then = sum(points(c, bool(can(c))) >= 24 for c in cs); ever = sum(points(c, True, 999) >= 24 for c in cs)
    q = [c for c in cs if can(c)]
    print(name, "24 points or more: now", now, ", with part 2 (eight pieces)", then, ", had all been cooked", ever, "of", len(cs), "| the", len(q), "it reaches: points", [(points(c, False), points(c, True)) for c in q], "sum gained", sum(points(c, True)-points(c, False) for c in q), "players", len({(c["batch"], c["seed"], c["player"]) for c in q}))
