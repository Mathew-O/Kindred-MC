"""F-25c4gx, 4: shields and crossings of later lives, the kit trial beside the others; and what "other" is. kit_games.py RUN ..."""
import sys
sys.dont_write_bytecode = True
H = __file__.rsplit("/", 1)[0] if "/" in __file__ else "."; sys.path.insert(0, H)
from shield import *
V = [v for r in sys.argv[1:] for v in lives(r)]
for v in V: walk(v)
for name, X in [(r.split("/")[-1], [v for v in V if v["run"] == r and v["n"]]) for r in sys.argv[1:]]:
    c = collections.Counter(); g = []; cr = []
    for v in X:
        k = next((x for x in v["walk"] if x[6] == "the_nether"), None); s = v["miles"].get("shield"); c["later lives"] += 1; c["got a shield"] += s is not None
        if s: g.append((s-v["born"])/1200)
        if k: c["crossed"] += 1; c["crossed with a shield"] += k[1] > 0; c["crossed, then died there"] += v["dead"] and v["walk"][-1][6] == "the_nether"; cr.append((k[0]-v["born"])/1200)
        c["made an iron chestplate"] += any("COMPLETED [Craft iron chestplate" in l for _, l in v["sp"])
        if s and (not k or k[0] > s): c["had a shield in the Overworld"] += 1; c["... and crossed after"] += bool(k)
    print(name, dict(c), "| minutes to a shield, middle", med(g), "| to the crossing", med(cr))
o = collections.Counter()
for v in V:
    if not v["n"] or v["run"].endswith("kit-t76"): continue
    last = None
    for t, l in v["sp"]:
        if t > v["miles"].get("shield", v["end"]): break
        if last: o[last[1]] += t-last[0]; last = (t, last[1])
        m = re.search(r"goal at \S+ \S+ \S+: (.*)", l)
        if m:
            g = re.sub(r"^\w+: ", "", m[1]); last = (t, re.sub(r"-?\d+", "N", g)[:70]) if not any(p and re.search(p, g) for _, p in STEP) else None
print("other, hours:", [(k, round(n/72000, 1)) for k, n in o.most_common(14)])
