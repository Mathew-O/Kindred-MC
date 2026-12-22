"""Overworld deaths and player-hours in End: Prepare, split by whether the player had died in the 24,000 ticks (20 game
minutes) before, for eval batches. prepare_recent.py <seeds,comma> <run dir> [<run dir> ...]
Stage: the player's last goal line of its own campaign (an interruption keeps it). Armed: from a sword crafted or picked
up until its death (nothing is kept at a death). Checked against the inventory in every replay (death and spell)."""
import json, re, sys
from bisect import bisect_right
from collections import Counter, defaultdict
from pathlib import Path
LINE = re.compile(r'^\[(\d\d):(\d\d):(\d\d)\] \[[^\]]*\]: (\w+) (.*)')
STAGE = re.compile(r'goal at -?\d+ -?\d+ -?\d+: ((?:Wood|Stone|Iron|Diamond|Obsidian|Portal|Nether|End)(?:: (?:Prepare|Nether|Blaze rods|Fortress))?)')
SWORD = re.compile(r'native_craft COMPLETED \[Craft [a-z]+ sword\]|picked up \d+ minecraft:\w+_sword')
DEATH = re.compile(r'died at .*?\(tick (\d+), .*?armour (\d+), holding')
def key(stage): return 'End: Prepare' if stage == 'End: Prepare' else 'End: later' if stage.startswith('End') else 'before End'
def read(folder, hours, deaths, check):
    res = json.load(open(folder / 'eval-result.json')); names = list(res['players']); total = res['ticksRun']
    snap = {}
    for f in (folder / 'replays').glob('*/*/replay.json'):
        d = json.load(open(f)); snap[(f.parent.name, d['kind'])] = d
    lines, marks, day, last = [], [], 0, 0
    for raw in open(folder / 'console.txt', errors='replace'):
        m = LINE.match(raw)
        if not m: continue
        t = int(m[1]) * 3600 + int(m[2]) * 60 + int(m[3])
        if t < last - 43200: day += 86400
        last = t; t += day
        k = re.search(r'thinking at tick (\d+)', raw)
        if k: marks.append((t, int(k[1])))
        if m[4] in names: lines.append((t, m[4], m[5]))
        k = DEATH.search(raw)
        if k: marks.append((t, int(k[1])))
    marks = sorted(set(marks)); times = [a for a, _ in marks]
    def tick(t):
        i = bisect_right(times, t)
        if i == 0: return marks[0][1] * 0 if t < times[0] - 600 else max(0, marks[0][1] - (times[0] - t) * marks[0][1] / max(1, times[0] - lines[0][0]))
        if i == len(marks): return min(total, marks[-1][1] + (t - times[-1]) * 50)
        (a, x), (b, y) = marks[i - 1], marks[i]; return x + (y - x) * (t - a) / max(1, b - a)
    for p in names:
        stage, armed, nether, at, seen, died = 'Wood', False, False, 0, 0, None
        def spend(now):
            nonlocal at
            if now > at and not nether and key(stage) == 'End: Prepare':
                edge = at if died is None else min(now, max(at, died + 24000))
                hours[(True, )] += (edge - at) / 72000; hours[(False, )] += (now - edge) / 72000
            at = max(at, now)
        for t, q, text in lines:
            if q != p: continue
            m = DEATH.search(text)
            if m:
                now = int(m[1]); spend(now); d = snap.get(('%s-%d' % (p, now), 'death'))
                if d:
                    real = any(e.get('stack', {}).get('id', '').endswith('_sword') for e in d['inventory'])
                    check[(armed, real)] += 1; where = d['dimension'].endswith('overworld'); armed = real
                else: where = not nether; check['no replay'] += 1
                if where and key(stage) == 'End: Prepare': deaths[(died is not None and now - died <= 24000, 'bare' if m[2] == '0' else 'armour', 'armed' if armed else 'unarmed')] += 1
                died = now
                seen += 1; armed = nether = False; continue
            m = STAGE.search(text); s = SWORD.search(text); g = 'steps through the portal from ' in text
            if m and m[1] != stage: spend(tick(t)); stage = m[1]
            if s and not armed: spend(tick(t)); armed = True
            if g: spend(tick(t)); nether = 'from overworld' in text
        spend(total)


for run in [a for a in sys.argv[2:] if a != '-v']:
    hours, deaths, check = defaultdict(float), Counter(), Counter()
    for seed in sys.argv[1].split(','): read(Path(run) / seed, hours, deaths, check)
    print('==', Path(run).name, '| Overworld deaths', sum(deaths.values()), '| timeline against replays (armed by lines, sword in inventory):', dict(check))
    for a in (True, False):
        n = sum(c for k, c in deaths.items() if k[0] == a); h = hours[(a, )]
        print('  %-44s %5.1f player-hours  %2d deaths  %.2f an hour  %s' % ('died in the 20 game minutes before' if a else 'had not', h, n, n / h if h > .05 else 0, {' '.join(k[1:]): c for k, c in deaths.items() if k[0] == a}))
    print('  %-44s %5.1f player-hours  %2d deaths' % ('End: Prepare in all', sum(hours.values()), sum(deaths.values())))
