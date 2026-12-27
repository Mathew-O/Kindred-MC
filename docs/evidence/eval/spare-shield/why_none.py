"""F-25c4gy: each of the lives none_made.py finds, by why no shield came: the wood and iron it had at each point. why_none.py RUN ..."""
import sys
sys.dont_write_bytecode = True
H = __file__.rsplit("/", 1)[0] if "/" in __file__ else "."; sys.path.insert(0, H)
from none_made import *
V = [v for r in sys.argv[1:] for v in lives(r)]
for v in V: walk(v)
def table_row(X, name):
    n = collections.Counter(); waits = []
    for v in X:
        s = v["miles"]["smelted"]; i = v["miles"]["iron"]; b = v["born"]; m = lambda t: round((t-b)/1200, 1)
        tab = [t for t, l in v["sp"] for g in [DONE.search(l)] if g and g[1] == "crafting table"]
        got = [t for t, l in v["sp"] if re.search(r"picked up \d+ minecraft:crafting_table", l)]
        logs = [(t, l) for t, l in v["sp"] if t >= s and "for shield" in l and "GATHER_LOGS" in l]; mine = [t for t, l in v["sp"] if t >= s and "for shield" in l and "MINE_IRON" in l]
        spent = [g[1] for t, l in v["sp"] if t >= i for g in [DONE.search(l)] if g and g[1] in COST]
        stage = next((q[1] for t, l in v["sp"] if t >= s for q in [re.search(r"goal at \S+ \S+ \S+: (\w+): ", l)] if q), "?")
        most = max((x[4] for x in v["walk"] if x[0] <= i), default=0)
        done = v["miles"].get("shield"); w0, w1, i1 = at(v, i, 4), at(v, s, 4), at(v, s, 2)
        print(name, v["run"].split("/")[-1], v["s"], v["p"], v["n"], "| stage", stage, "| most wood before iron", most, "at first iron", w0, "at smelting", w1, "| iron then", i1, "| tables made by smelting", sum(t <= s for t in tab), "picked up", sum(t <= s for t in got), "| iron spent on", spent, "| shield: logs from", m(logs[0][0]) if logs else None, "to", m(logs[-1][0]) if logs else None, "lines", len(logs), "mine", len(mine), "| lasted", m(v["end"]), "shield", m(done) if done else None)
        n["Prepare" if stage == "End" else "Iron stage"] += 1; n["wood under six as it was smelted"] += w1 < 6; n["... at Prepare"] += w1 < 6 and stage == "End"; n["... and it went for logs for the shield"] += w1 < 6 and bool(logs); n["wood under six as it found its first iron"] += w0 < 6
        n["two tables or more by then"] += sum(t <= s for t in tab) >= 2
    print(name, len(X), dict(n), "\n")
X = [v for v in V if v["n"] and "shield" not in v["miles"] and all(k in v["miles"] for k in ("wood", "pickaxe", "iron", "smelted"))]
table_row(X, "NONE")
Y = [v for v in V if v["n"] and "shield" in v["miles"] and "found" not in v["miles"] and all(k in v["miles"] and v["miles"][k] <= v["miles"]["shield"] for k in ("wood", "pickaxe", "iron", "smelted"))]
table_row(Y, "MADE")
for nme, f in (("six planks as it was smelted", lambda v: at(v, v["miles"]["smelted"], 4) >= 6), ("fewer", lambda v: at(v, v["miles"]["smelted"], 4) < 6)):
    z = sorted((v["miles"]["shield"]-v["miles"]["smelted"])/1200 for v in Y if f(v)); print("made,", nme, len(z), "minutes from smelting to shield: quarter, half, three quarters", [round(z[int(len(z)*q)], 1) for q in (.25, .5, .75)] if z else "")
