"""Each death first or repeat for its player, with the game minutes since that player's last death (from a deaths.py JSON)."""
import json, sys
rows = sorted(json.load(open(sys.argv[1])), key=lambda d: (d['seed'], d['player'], d['tick']))
prev = {}; first = rep = rep0 = 0
for d in rows:
    k = (d['seed'], d['player'])
    if k in prev: gap = f"repeat, {(d['tick'] - prev[k]) / 1200:.1f} game min after its last"; rep += 1; rep0 += d['armour'] == 0
    else: gap = 'first'; first += 1
    prev[k] = d['tick']
    print(f"{d['seed']} {d['player']} tick {d['tick']}: {gap}; armour {d['armour']}; {d['kind']}")
print(f'first {first}, repeat {rep} (at armour 0: {rep0})')
