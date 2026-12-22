"""F-22c101 reservation drops per seed: total, per player, first line, and the storm's onset (first wall minute with >= 60 drops)."""
import re, sys
from collections import Counter
from pathlib import Path
pat = re.compile(r'^\[(\d\d:\d\d):\d\d\] .*\]: (\w+) (\w+) dropped, its reservation expired before acknowledgement \(F-22c101\).*at tick (\d+)')
run = Path(sys.argv[1])
for s in sys.argv[2].split(','):
    c = run / s / 'console.txt'
    if not c.exists():
        print(s, 'no console'); continue
    per, mins, first, onset = Counter(), Counter(), None, None
    for line in open(c, errors='replace'):
        m = pat.search(line)
        if not m: continue
        per[m.group(2)] += 1; mins[m.group(1)] += 1
        first = first or (m.group(1), int(m.group(4)))
        if onset is None and mins[m.group(1)] >= 60:
            onset = (m.group(1), int(m.group(4)))
    print(f"{s}: drops {sum(per.values())} {dict(per)}; first {first}; storm (>=60 a wall minute) from {onset}")
