"""Out-of-allowance time per player (the server activity limit's daily allowance spent): onset = the first F-22c101
expiry drop or 'No allowance' blocker for that player; time out = from onset to the run's end, in game minutes, unless
the player completes native actions again later (then reported, not assumed). Stuck spells at or after onset are split off."""
import json, re, sys
from pathlib import Path
tickpat = re.compile(r'\btick (\d+)')
run = Path(sys.argv[1])
for s in sys.argv[2].split(','):
    c, r = run / s / 'console.txt', run / s / 'eval-result.json'
    if not c.exists(): print(s, 'no console'); continue
    res = json.load(open(r)) if r.exists() else None
    end = res['ticksRun'] if res else None
    players = list(res['players']) if res else ['Kindred', 'Sol', 'Echo']
    onset, firstwall, after = {}, {}, {p: 0 for p in players}
    last_tick = 0
    for line in open(c, errors='replace'):
        m = tickpat.search(line)
        if m: last_tick = max(last_tick, int(m.group(1)))
        for p in players:
            if not line.split(']: ', 1)[-1].startswith(p + ' '): continue
            if p not in onset and ('(F-22c101)' in line and 'reservation expired' in line or 'No allowance or eligible accounting interval' in line):
                onset[p] = last_tick; firstwall[p] = line[1:9]
            elif p in onset and ' COMPLETED' in line:
                after[p] += 1
    tot_out = 0; raw = 0; bar = 0
    for p in players:
        sp = res['players'][p]['stuck'] if res else []
        lt = res['players'][p].get('legLatchedTicks', 0) if res else 0
        o = onset.get(p)
        out = round((end - o) / 1200, 1) if o is not None and end else 0
        n_after = sum(1 for x in sp if o is not None and x['tick'] >= o)
        rawm = 3 * len(sp) + lt / 1200; barm = rawm - 3 * n_after
        tot_out += out; raw += rawm; bar += barm
        print(f"{s} {p}: onset {'tick %d (%s)' % (o, firstwall[p]) if o is not None else 'none'}; out {out} min; completed after onset {after[p]}; stuck raw {round(rawm,1)} min, spells after onset {n_after}, for the bar {round(barm,1)} min")
    run_min = (end or 288000) / 1200; active = run_min - tot_out / len(players)
    print(f"{s} team: out {round(tot_out,1)} player-min; stuck raw {round(raw,1)} ({round(100*raw/run_min,1)}% of {run_min:g}), for the bar {round(bar,1)} over active {round(active,1)} = {round(100*bar/active,1)}%")
