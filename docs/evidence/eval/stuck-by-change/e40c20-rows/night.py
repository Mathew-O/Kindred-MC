"""How much of each window is night, by the game's own clock with its sleeps (e40c16/nights.py): night.py RUN PARTS.json NIGHT.json"""
import json, sys
from pathlib import Path

HERE = Path(__file__).resolve().parents[2]
sys.path[:0] = [str(HERE / 'e40c16'), str(HERE / 'deaths-reached' / 'scripts')]
from nights import days
from facts import read

parts, spans, out = json.load(open(sys.argv[2])), {}, {}
for o in parts:
    if o['seed'] not in spans:
        spans[o['seed']] = days(*read(f"{sys.argv[1]}/{o['seed']}/console.txt"))
    a, b = o['a'], o['b']
    out[f"{o['seed']} {o['who']} {int(a)}"] = sum(max(0, min(b, y) - max(a, x)) for x, y, _ in spans[o['seed']]) / max(1, b - a)
json.dump(out, open(sys.argv[3], 'w'))
