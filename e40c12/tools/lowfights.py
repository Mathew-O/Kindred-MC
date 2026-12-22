"""Count fights begun at health <= 6 per seed, and deaths in such a fight (from a deaths.py JSON)."""
import json, re, sys
from pathlib import Path
run, seeds = Path(sys.argv[1]), sys.argv[2].split(',')
deaths = json.load(open(sys.argv[3])) if len(sys.argv) > 3 else []
pat = re.compile(r'\]: (\w+) fight starts with (\w+): health ([0-9.]+)')
tot = [0, 0, 0]
for s in seeds:
    n = low = 0
    for line in open(run / s / 'console.txt', errors='replace'):
        m = pat.search(line)
        if m:
            n += 1
            low += float(m.group(3)) <= 6
    rows = deaths if isinstance(deaths, list) else deaths.get('deaths', [])
    dl = 0
    for d in rows:
        if str(d.get('seed')) != s:
            continue
        h = d.get('health_at_start')
        try:
            hv = float(str(h).split()[0])
        except (TypeError, ValueError):
            continue
        dl += hv <= 6
    print(f"{s}: fights {n}, begun at <=6 {low}, deaths in such a fight {dl}")
    tot[0] += n; tot[1] += low; tot[2] += dl
print(f"all: fights {tot[0]}, begun at <=6 {tot[1]}, deaths in such a fight {tot[2]}")
