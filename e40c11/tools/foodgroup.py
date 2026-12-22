"""F-25c4ea's food group: a death that began hurt and out of food, or with food 0. Per death: its death line's hunger,
and the player's own goal lines in the 10 s before it (a 'hurt and out of food' or 'Out of food' goal line counts).
Usage: foodgroup.py <run> <seeds>"""
import re, sys
from pathlib import Path
from datetime import datetime, timedelta
run, seeds = Path(sys.argv[1]), sys.argv[2].split(',')
DIED = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) died at [^:]*: (.*?) \(tick (\d+).*?hunger (\d+)')
GOAL = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) goal at [^:]*: (.*)')
T = lambda s: datetime.strptime(s, '%H:%M:%S')
n = 0; total = 0
for s in seeds:
    goals = []
    lines = open(run / s / 'console.txt', errors='replace').read().splitlines()
    for line in lines:
        m = GOAL.search(line)
        if m: goals.append((T(m.group(1)), m.group(2), m.group(3))); continue
        m = DIED.search(line)
        if not m: continue
        total += 1
        t, who, how, tick, hunger = T(m.group(1)), m.group(2), m.group(3), m.group(4), int(m.group(5))
        recent = [g for (gt, gw, g) in goals if gw == who and t - gt <= timedelta(seconds=10) and gt <= t]
        last = [g for (gt, gw, g) in goals if gw == who and gt <= t][-1:] 
        hof = any(re.search(r'hurt and out of food|Out of food|out of food', g) for g in recent + last)
        starved = 'starved' in how
        inn = hof or hunger == 0 or starved
        n += inn
        why = ('hurt and out of food (its goal line)' if hof else '') + (' food 0' if hunger == 0 else '') + (' starved' if starved else '')
        print(f"{s} {who} tick {tick}: {how}; hunger {hunger}; {'IN: ' + why.strip() if inn else 'not in'}; last goal: {(last[0] if last else '-')[:80]}")
print(f'food group {n} of {total} deaths')
