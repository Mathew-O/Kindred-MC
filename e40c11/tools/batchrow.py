"""Per-seed row and medians for a batch: stuck raw/latched/out/bar, deaths a game hour, first iron pickaxe, portal lit, Nether, against the exit bars."""
import json, statistics, subprocess, sys
from pathlib import Path
run, seeds, tools = Path(sys.argv[1]), sys.argv[2].split(','), Path(__file__).parent
rows = []
for s in seeds:
    d = json.load(open(run / s / 'eval-result.json'))
    ps = d['players']; run_min = d['ticksRun'] / 1200
    al = subprocess.run([sys.executable, '-I', str(tools / 'allowance.py'), str(run), s], capture_output=True, text=True).stdout
    team = [l for l in al.splitlines() if ' team:' in l][0]
    out = float(team.split('out ')[1].split(' ')[0]); raw = float(team.split('stuck raw ')[1].split(' ')[0])
    bar = float(team.split('for the bar ')[1].split(' ')[0]); active = float(team.split('over active ')[1].split(' ')[0])
    latched = sum(v.get('legLatchedTicks', 0) for v in ps.values()) / 1200
    first = lambda st: min([v['stages'][st] for v in ps.values() if st in v['stages']], default=None)
    deaths = sum(len(v['deaths']) + v.get('deathsNotListed', 0) for v in ps.values())
    rows.append(dict(seed=s, raw=raw, rawpct=100 * raw / run_min, latched=latched, out=out, bar=bar, barpct=100 * bar / active,
                     deaths=deaths, dph=deaths / (d['ticksRun'] / 72000),
                     iron=first('iron_pickaxe'), portal=first('portal_lit'), nether=first('nether_entered')))
m = lambda t: '-' if t is None else '%.1f' % (t / 1200)
print('| Seed | Stuck raw, team min (% of 240) | Of it latched | Out of allowance, player-min | Stuck for the bar (% of active) | Deaths (a game hour) | Iron pickaxe, min | Portal lit, min | Nether entered, min |')
print('|---|---|---|---|---|---|---|---|---|')
for r in rows:
    print(f"| {r['seed']} | {r['raw']:.1f} ({r['rawpct']:.1f}%) | {r['latched']:.1f} | {r['out']:.1f} | {r['bar']:.1f} ({r['barpct']:.1f}%) | {r['deaths']} ({r['dph']:.2f}) | {m(r['iron'])} | {m(r['portal'])} | {m(r['nether'])} |")
n = len(rows)
under = sum(r['barpct'] < 10 for r in rows)
iron = [r['iron'] / 1200 if r['iron'] is not None else float('inf') for r in rows]
print()
print(f"seeds {n}; stuck under 10% (bar figure): {under} of {n}; median deaths/h {statistics.median(r['dph'] for r in rows):.3f}; "
      f"median first iron pickaxe {statistics.median(iron):.1f} min; portals lit {sum(r['portal'] is not None for r in rows)} of {n}; "
      f"Nether entered {sum(r['nether'] is not None for r in rows)} of {n}")
