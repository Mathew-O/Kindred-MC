"""Per seed: stuck minutes split latched / unlatched, and causes by minutes from the console lines.
Unlatched: each spell (3 min) by its stage (the player's last 'goal at ...: <stage>' line in the spell's window, as
score.py picks the window) and score.py's own F-26c bucket. Latched: the leg's 'N ticks latched in all' increments,
each put on the End trip's first waiting step in that player's last WAITING line before it; the tail after the last
logged total on the last known step. Usage: stucksplit.py <score.py> <run> <seeds> [json out]"""
import importlib.util, json, re, sys
from collections import Counter, defaultdict
from pathlib import Path
spec = importlib.util.spec_from_file_location('score', sys.argv[1]); score = importlib.util.module_from_spec(spec); spec.loader.exec_module(score)
run, seeds = Path(sys.argv[2]), sys.argv[3].split(',')
GOAL = re.compile(r'goal at -?\d+, -?\d+, -?\d+: (End: [^:]+|[^:]+)')
WAIT = re.compile(r'WAITING (\w+) .*?tick (\d+).*?, (End: \w+|\w+), tried elsewhere.*?steps: (?:the End trip.s: )?(?:gate: [^;]*; )?([A-Z_]+ \([^:;)]*)')
LATCH = re.compile(r'\]: (\w+) leg still without headway .*?: (.*?), -, .*? (\d+) ticks latched in all')
out = {}
for s in seeds:
    res = json.load(open(run / s / 'eval-result.json')); players = res['players']
    windows = []
    orig = score.stuck_kind
    def spy(lines, _o=orig):
        windows.append(lines); return _o(lines)
    score.stuck_kind = spy
    kinds = score.stuck_kinds_of(run / s / 'console.txt', players)
    score.stuck_kind = orig
    causes = Counter(); i = 0
    for name, p in players.items():
        for k, spell in zip(kinds.get(name, []), p['stuck']):
            lines = windows[i]; i += 1
            stage = '?'
            for body in reversed(lines):
                m = GOAL.search(body)
                if m: stage = m.group(1).strip(); break
            causes[f'spell: {stage} / {k}'] += 3
    # latched
    last_step, total = {}, defaultdict(int)
    for line in open(run / s / 'console.txt', errors='replace'):
        m = WAIT.search(line)
        if m: last_step[m.group(1)] = f'{m.group(3)}: {m.group(4).strip()})'
        m = LATCH.search(line)
        if m:
            who, n = m.group(1), int(m.group(3))
            causes[f'latched: {last_step.get(who, "?")}'] += (n - total[who]) / 1200; total[who] = n
    for name, p in players.items():
        tail = p.get('legLatchedTicks', 0) - total[name]
        if tail > 0: causes[f'latched: {last_step.get(name, "?")}'] += tail / 1200
    latched = sum(v for k, v in causes.items() if k.startswith('latched'))
    spells = sum(v for k, v in causes.items() if k.startswith('spell'))
    top = sorted(causes.items(), key=lambda kv: -kv[1])
    out[s] = {'latched': round(latched, 1), 'unlatched': round(spells, 1), 'causes': [(k, round(v, 1)) for k, v in top]}
    print(f'== {s}: latched {latched:.1f}, unlatched {spells:.1f}, total {latched + spells:.1f}')
    for k, v in top[:6]: print(f'   {v:6.1f}  {k}')
if len(sys.argv) > 4: json.dump(out, open(sys.argv[4], 'w'), indent=1)
