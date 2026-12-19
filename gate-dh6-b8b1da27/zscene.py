import sys, re, collections, xml.etree.ElementTree as ET
sys.path.insert(0, sys.argv[1]); import death_count as dc
def scenes(p, want):
    out = {}
    for c in ET.parse(p).getroot().iter("testcase"):
        if "spacer" in (c.get("classname") or ""): continue
        n = c.get("name"); out.setdefault(n, None)
        for f in c.findall("failure"):
            m = dc.DEATH.search(f.get("message") or "")
            if m and "no progress" not in m.group(1): out[n] = dc.kind(m.group(1)); break
    return out
want = sys.argv[2]
mains = [scenes(p, want) for p in sys.argv[3:6]]; brs = [scenes(p, want) for p in sys.argv[6:9]]
rows = []
for n in set().union(*brs, *mains):
    b = sum(1 for r in brs if r.get(n) == want); m = sum(1 for r in mains if r.get(n) == want)
    if b != m: rows.append((b - m, n, b, m, [r.get(n) for r in mains], [r.get(n) for r in brs]))
for d, n, b, m, mk, bk in sorted(rows, reverse=True): print(f"{d:+d}\t{n}\tbranch {b}/3 main {m}/3\tmain {mk} branch {bk}")
