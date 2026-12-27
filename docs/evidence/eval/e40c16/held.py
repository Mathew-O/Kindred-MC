"""F-25c4gt's trial: how long the kit is held. held.py RUN      a RUN holds SEED/console.txt; read from the trial's own two lines, a life each."""
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "deaths-reached" / "scripts"))
from kit import lives

rows = []
for v in lives(sys.argv[1]):
    if not v["n"]:
        continue
    would = both = None
    for t, x in v["sp"]:
        if "F-25c4gt" in x and "would have crossed" in x:
            would = t
        m = re.search(r"has both a shield and an iron chestplate, (\d+) ticks", x)
        if m:
            both = t, int(m[1])
    rows.append(dict(v, would=would, both=both, crossed=any("steps through the portal from overworld" in x for _, x in v["sp"])))
held = [r for r in rows if r["would"]]
had = sorted(r["both"][0] - r["would"] for r in held if r["both"])
print("later lives %d; both pieces in %d; crossed %d" % (len(rows), sum(bool(r["both"]) for r in rows), sum(r["crossed"] for r in rows)))
print("gate's opening to both, ticks:", sorted(r["both"][1] for r in rows if r["both"]))
print("the kit's clock ran out in %d: both later %d, died without %d, held at the game's end %d" % (len(held), len(had), sum(not r["both"] and r["dead"] for r in held), sum(not r["both"] and not r["dead"] for r in held)))
print("from that clock to both, ticks:", had)
