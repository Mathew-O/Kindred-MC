"""Each fight begun at health <= 6, with its situation from the player's own last goal line before it:
blocked (at or after its allowance onset), in Prepare (stage End: Prepare), fleeing (its task backs off, takes cover,
holes up, retreats or flees), else other (its stage and task). Usage: lowsituations.py <run> <seeds> [onsets json]"""
import json, re, sys
from pathlib import Path
run, seeds = Path(sys.argv[1]), sys.argv[2].split(',')
onsets = json.loads(sys.argv[3]) if len(sys.argv) > 3 else {}
ST = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) fight starts with (\w+): health ([0-9.]+)(.*)')
GOAL = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) goal at -?\d+,? -?\d+,? -?\d+: (.*)')
FLEE = re.compile(r'Back off|Take cover|Hole up|retreat|Flee|flee|Escape|escape|Keep behind cover')
rows = []
for s in seeds:
    last = {}
    for line in open(run / s / 'console.txt', errors='replace'):
        m = GOAL.search(line)
        if m: last[m.group(2)] = m.group(3).strip(); continue
        m = ST.search(line)
        if not m or float(m.group(4)) > 6: continue
        t, who, mob, h, rest = m.groups()
        goal = last.get(who, '')
        on = onsets.get(s, {}).get(who)
        if on and t >= on: sit = 'blocked'
        elif 'Prepare' in goal: sit = 'in Prepare' + (' (fleeing)' if FLEE.search(goal) else '')
        elif FLEE.search(goal): sit = 'fleeing'
        else: sit = 'other'
        mobs = re.search(r'mobs within 8 ([^;]*)', rest)
        rows.append((s, t, who, mob, h, sit, goal[:90], mobs.group(1) if mobs else ''))
print('| Seed | Wall time | Player | Mob | Health at start | Situation | Its last goal line | Mobs within 8 |')
print('|---|---|---|---|---|---|---|---|')
for r in rows: print('| ' + ' | '.join(r) + ' |')
from collections import Counter
print(); print('by situation:', dict(Counter(r[5].split(' (')[0] for r in rows)), 'total', len(rows))
