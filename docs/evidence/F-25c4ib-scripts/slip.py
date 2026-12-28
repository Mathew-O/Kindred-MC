"""F-25c4ie: how often a cell dug away from a mob is filled again right after. slip.py GAMES BATCH [BATCH ...] (GAMES/BATCH/SEED/console.txt)"""
import collections, re, sys
from pathlib import Path

total = collections.Counter()
for batch in sys.argv[2:]:
    for folder in sorted((Path(sys.argv[1]) / batch).iterdir()):
        steps = collections.defaultdict(list)
        for line in open(folder / 'console.txt', encoding='utf-8', errors='replace'):
            m = re.search(r'INFO\]: (Kindred|Echo|Sol) (native_\w+ COMPLETED|goal at)(.*)', line)
            if m: steps[m[1]].append(m[2] + m[3])
        for name, of in steps.items():
            dug = filled = 0
            for i, step in enumerate(of):
                m = re.search(r'native_break COMPLETED \[Hole up: dig away from the [\w ]+: clear (-?\d+, -?\d+, -?\d+)', step)
                if not m: continue
                dug += 1
                filled += any(f'native_place COMPLETED [Hole up: seal {m[1]}]' in later for later in of[i:i + 8])
            if dug: print(batch, folder.name, name, 'dug', dug, 'filled again', filled)
            total['dug'] += dug
            total['filled again'] += filled
print(dict(total))
