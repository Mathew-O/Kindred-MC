"""What each crossing's Nether stay came to: from the crossing (its tick: the player's nether_entered stage tick for a first
crossing; a later one by the console's tick marks) to the player's next death or the run's end. Its length in game minutes;
its food at death (the death line's hunger) or at the run's end (the last food in its own fight lines, with age); the
death's cause; any "starv" line or F-25c6k3j line of its own between. Usage: netherstay.py <run> <seed> <player> <wall time>"""
import json, re, sys
from pathlib import Path
from datetime import datetime
run, seed, who, at = Path(sys.argv[1]), sys.argv[2], sys.argv[3], sys.argv[4]
T = lambda s: datetime.strptime(s, '%H:%M:%S')
res = json.load(open(run / seed / 'eval-result.json'))
start = res['players'][who]['stages'].get('nether_entered')
DIED = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: ' + who + r' died at [^:]*: (.*?) \(tick (\d+).*?hunger (\d+)')
FOOD = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: ' + who + r' fight (?:starts|ends).*?food (\d+)')
starv = k3j = 0; death = None; food = None
for line in open(run / seed / 'console.txt', errors='replace'):
    if line[1:9] < at: continue
    body = line.split(']: ', 1)[-1]
    if body.startswith(who + ' ') or ('F-25c6k3j' in line and who in line):
        if 'starv' in body: starv += 1
        if 'F-25c6k3j' in line: k3j += 1
    m = FOOD.search(line)
    if m: food = (m.group(1), int(m.group(2)))
    m = DIED.search(line)
    if m:
        death = (m.group(1), m.group(2), int(m.group(3)), int(m.group(4))); break
end_tick = death[2] if death else res['ticksRun']
stay = f'{(end_tick - start) / 1200:.1f} game min' if start is not None else 'tick not known'
if death:
    print(f'died after {stay}: "{death[1]}", hunger {death[3]} at death; starving lines {starv}; F-25c6k3j lines {k3j}')
else:
    print(f'alive at the run end after {stay}; food at end: ' + (f'{food[1]} (its last fight line, {food[0]})' if food else 'not logged') + f'; starving lines {starv}; F-25c6k3j lines {k3j}')
