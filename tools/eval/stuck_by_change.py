#!/usr/bin/env python3
"""Of a run's stuck minutes, how many lie where a change still to land has its own condition met.

    python3 tools/eval/stuck_by_change.py <run dir> [--landed ID,ID] [--played FILE] [--csv OUT]

<run dir> holds one folder a seed, as causes.py reads it. The stuck minutes and their causes are causes.py's; a player's
rows no more than a minute apart are one stay. For each stay it asks which change's condition is met, by the bot's own
lines and the recordings of its bag.

A CONDITION MET IS COUNTED AS A PLAYER FREED. That is an upper bound and not a forecast: nothing is played, a stay is
counted whole where its change's condition is met at all (#918's only for the minutes it waits past its reach), and a
freed player may be held by something else. docs/evidence/eval/stuck-by-change/README.md says what is left out.

--landed: changes already in the build that was run; their condition is not counted.
--played: a JSON object {"<seed> <player> <start tick>": "<change>"}: stays a change was played on and came free from.
"""
import argparse, csv, glob, json, math, re, subprocess, sys
from collections import Counter, defaultdict
from pathlib import Path

EVAL = Path(__file__).resolve().parents[2] / 'docs' / 'evidence' / 'eval'
sys.path.insert(0, str(EVAL / 'e40c15'))
import causes as C

BAR = 24
FIGHT = 'CANCELLED: A hostile mob is attacking; fight back first'
CONDITIONS = {
    'F-25c6n20': 'at least 20 walks "Back through the portal for food" refused to one place',
    'F-25c6k31': 'at least 20 digs "Dig its feet out" cancelled to fight back',
    'F-25c6k30': "at least 20 of the leg's moves elsewhere cancelled to fight back",
    'F-25c4fz': 'before the Nether, no pickaxe, and a recorded bag that makes a stone one',
    'F-35c2': 'walk to the portal and make a way to it take turns 6 times or more, a tenth of the stay',
    'F-35c3': 'climb to find another way and the way to the portal take turns 6 times or more, a tenth of the stay',
    'F-25c6k25': 'before the Nether, a farther start for its dig given up in this life',
    'F-25c4ey': 'hurt and out of food a tenth of the stay, an animal hunted within 256 blocks before',
    'F-25c4ev': 'at least 50 back-offs completed',
    'F-25c4ej': 'waits in the Overworld with every step of a look more than 192 from home (#918; these minutes only)',
}


def players(seed_dir):
    result = json.loads((seed_dir / 'eval-result.json').read_text())
    raw = list(C.M.lines(seed_dir))
    at = C.M.clock(raw, result['ticksRun'])
    lines = [(at(a), x) for a, x in raw]
    return {n: C.Player(seed_dir, n, p, lines, result['ticksRun']) for n, p in result['players'].items()}


def stays(seed_dir):
    out = []
    for cause, who, a, b, minutes, _ in sorted(C.read(seed_dir), key=lambda r: (r[1], r[2])):
        if minutes <= 0:
            continue
        last = out[-1] if out else None
        if last and last['who'] == who and a - last['end'] <= 1200:
            last['end'] = max(last['end'], b)
            last['min'] += minutes
            last['parts'].append((cause, a, b, minutes))
        else:
            out.append(dict(seed=seed_dir.name, who=who, start=a, end=b, min=minutes, parts=[(cause, a, b, minutes)]))
    return out


def bags(seed_dir, who):
    out = set()
    for f in glob.glob(f'{seed_dir}/replays/*/{who}-*/replay.json'):
        r = json.loads(Path(f).read_text())
        c = Counter()
        for i in r['inventory']:
            c[i['stack']['id'].split(':')[-1]] += i['stack']['count']
        out.add((r['tick'], tuple(sorted(c.items()))))
    return [(t, dict(c)) for t, c in sorted(out)]


def makes_pickaxe(c):
    of = lambda f: sum(v for k, v in c.items() if f(k))
    stone = c.get('cobblestone', 0) + c.get('cobbled_deepslate', 0)
    planks = of(lambda k: k.endswith('_planks')) + 4 * of(lambda k: k.endswith(('_log', '_stem', '_wood'))) - (0 if c.get('crafting_table') else 4)
    return stone >= 3 and planks >= 0 and (c.get('stick', 0) + planks // 2 * 4) // 2 >= 1


def turns(goals, one, other):
    n = ticks = 0
    last = None
    for (t0, _, g), (t1, _, _) in zip(goals, goals[1:]):
        k = 'a' if re.search(one, g) else 'b' if re.search(other, g) else None
        if k and last and k != last[0] and t0 - last[1] <= 200:
            n += 1
        if k:
            last = (k, t1)
            ticks += min(t1 - t0, 400)
    return n, ticks


def past_leash(p, stay):
    """Minutes of the stay it waits in the Overworld with every step of a look farther than 192 from its first goal."""
    if not p.goals:
        return 0
    home, total = p.goals[0][1], 0
    for _, a, b, minutes in stay['parts']:
        whole = C.Piece(p, a, b).all
        i = max(0, C.bisect_right(p.goal_at, a) - 1)
        while whole and i < len(p.goals) and p.goals[i][0] < b:
            t, at, what = p.goals[i]
            until = p.goals[i + 1][0] if i + 1 < len(p.goals) else b
            near = min(math.hypot(at[0] + dx - home[0], at[2] + dz - home[2]) for dx, dz in ((28, 0), (-28, 0), (0, 28), (0, -28)))
            if 'waiting for a feasible' in what and near > 192 and not what.startswith(('End: Fortress', 'End: Blaze')):
                total += minutes * max(0, min(b, until) - max(a, t)) / whole
            i += 1
    return total


def met(seed_dir, p, stay):
    """{change: minutes of the stay its condition covers}"""
    who, a, b = stay['who'], stay['start'], stay['end']
    q, length, out = C.Piece(p, a, b), max(1, b - a), set()
    goals = [g for g in p.goals if a <= g[0] <= b]
    refused = Counter(m[1] for x in q.lines for m in [re.search(r'BLOCKED: No walkable route toward (.*?) \[Back through the portal for food\]', x)] if m)
    if refused and max(refused.values()) >= 20:
        out.add('F-25c6n20')
    if sum(FIGHT in x and '[Dig its feet out' in x for x in q.lines) >= 20:
        out.add('F-25c6k31')
    if sum(FIGHT in x and bool(re.search(r'\[(try elsewhere|make a way elsewhere|dig toward elsewhere|climb away)', x)) for x in q.lines) >= 20:
        out.add('F-25c6k30')
    same_life = lambda t: not any(min(t, b) < d <= max(t, a) for d in p.deaths)
    bare = [c for t, c in bags(seed_dir, who) if same_life(t) and a - 1200 <= t <= b + 1200 and not any('pickaxe' in k for k in c)]
    if q.stage == 'End: Nether' and any(makes_pickaxe(c) for c in bare):
        out.add('F-25c4fz')
    n, t = turns(goals, r'- Walk to the portal', r'- Make a way to the portal')
    if n >= 6 and t >= .1 * length:
        out.add('F-35c2')
    n, t = turns(goals, r'Climb to find another way', r'Walk to the portal|Make a way to the portal')
    if n >= 6 and t >= .1 * length:
        out.add('F-35c3')
    born = max([d for d in p.deaths if d <= b], default=0)
    if q.stage == 'End: Nether' and any(born < t <= b and 'farther start for its dig' in x and 'given up' in x for t, x in p.lines):
        out.add('F-25c6k25')
    starving = any('Out of food and hurt' in x and (x.startswith('WAITING') or 'sets aside nothing' in x) for x in q.lines)
    if starving or q.share(r'hurt and out of food') >= .1:
        seen = [g[1] for g in p.goals if g[0] < b and re.search(r'(Hunt|Approach|Pick up) (cow|pig|sheep|chicken|rabbit)', g[2])]
        if min((math.hypot(v[0] - q.place[0], v[2] - q.place[2]) for v in seen), default=math.inf) <= 256:
            out.add('F-25c4ey')
    if sum('COMPLETED [Back off' in x for x in q.lines) >= 50:
        out.add('F-25c4ev')
    freed = {c: stay['min'] for c in out}
    leash = past_leash(p, stay)
    if leash:
        freed['F-25c4ej'] = leash
    return freed


def water_unseen(p, mine):
    """[(tick, minutes)]: three minutes or more under "Get out of the water" within 8 blocks, less what the stuck figure has.

    The bot's stuck clock takes that step for safety and does not run during it, so no figure holds this time."""
    out, goals = [], p.goals + [(p.total, p.goals[-1][1], '')] if p.goals else []
    i = 0
    while i < len(goals) - 1:
        j, wet = i, 0
        while j + 1 < len(goals) and math.dist(goals[j + 1][1], goals[i][1]) <= 8:
            if re.search(C.WATER, goals[j][2]):
                wet += goals[j + 1][0] - goals[j][0]
            j += 1
        if wet >= 3600:
            a, b = goals[i][0], goals[j][0]
            counted = sum(m * max(0, min(y, b) - max(x, a)) / max(1, y - x) for s in mine for _, x, y, m in s['parts'])
            if wet / 1200 > counted:
                out.append((a, wet / 1200 - counted))
            i = j
        i += 1
    return out


def circle_minutes(seed_dir):
    out = subprocess.run([sys.executable, str(EVAL / 'after-train' / 'circles.py'), f'{seed_dir}/console.txt={seed_dir}/eval-result.json'],
                         capture_output=True, text=True, check=True).stdout
    return float(re.search(r'in neither figure \| \| (-?[\d.]+)', out)[1])


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('run', type=Path)
    ap.add_argument('--landed', default='')
    ap.add_argument('--played', type=Path)
    ap.add_argument('--csv', type=Path)
    a = ap.parse_args()
    landed = {x for x in a.landed.split(',') if x}
    if landed - set(CONDITIONS):
        ap.error('no condition for ' + ', '.join(sorted(landed - set(CONDITIONS))))
    played = json.loads(a.played.read_text()) if a.played else {}
    unused, rows, every, unseen, by, alone = set(played), {}, [], [], Counter(), Counter()
    seeds = [s for s in C.SEEDS if (a.run / s / 'eval-result.json').exists()]
    if not seeds:
        ap.error(f'no games in {a.run}')
    for seed in seeds:
        d = a.run / seed
        who = players(d)
        row = rows[seed] = dict(now=0, circle=circle_minutes(d), met=0, played=0, water=0)
        held = stays(d)
        for n, p in who.items():
            unseen += [(seed, n, t, m) for t, m in water_unseen(p, [s for s in held if s['who'] == n])]
        for s in held:
            freed = {c: v for c, v in met(d, who[s['who']], s).items() if c not in landed}
            key = f"{seed} {s['who']} {round(s['start'])}"
            row['now'] += s['min']
            gain = max(freed.values(), default=0)
            row['met'] += gain
            if key in played:
                unused.discard(key)
                row['played'] += s['min'] - gain
            elif any(c == 'deep water' for c, *_ in s['parts']):
                row['water'] += s['min'] - gain
            for c, v in freed.items():
                by[c] += v
            if len(freed) == 1:
                alone[next(iter(freed))] += gain
            every.append(dict(s, met=freed, played=played.get(key)))
    if unused:
        ap.error('no such stay: ' + '; '.join(sorted(unused)))
    print('A condition met is counted as a player freed: an upper bound, nothing here is played.')
    print(f'Not counted, already in the build: {", ".join(sorted(landed)) or "none"}\n')
    print('| Seed | Stuck now | Left, conditions met | Left, and the stays played free | Left, and all other deep water |')
    print('|---|---|---|---|---|')
    columns = []
    for seed, r in rows.items():
        # The to-and-fro in no other figure is F-35c2's and F-35c3's; with both in the build it is simply left.
        left = r['now'] - r['met'] + (r['circle'] if {'F-35c2', 'F-35c3'} <= landed else 0)
        one = r['now'] + r['circle'], left, left - r['played'], left - r['played'] - r['water']
        columns.append(one)
        print(f'| {seed} | ' + ' | '.join(f'{v:.1f}' for v in one) + ' |')
    print('| **A game** | ' + ' | '.join(f'**{sum(c) / len(columns):.1f}**' for c in zip(*columns)) + ' |')
    print(f'| **Under {BAR}** | ' + ' | '.join(f'**{sum(v < BAR for v in c)} of {len(columns)}**' for c in zip(*columns)) + ' |')
    print('\n| Change | Its condition | Minutes it covers | Of them, no other change does |\n|---|---|---|---|')
    for c, text in CONDITIONS.items():
        print(f'| {c} | {text} | ' + ('in the build | |' if c in landed else f'{by[c]:.1f} | {alone[c]:.1f} |'))
    print('\nThe longest stays no condition is met in:')
    for s in sorted((s for s in every if not s['met'] and not s['played']), key=lambda s: -s['min'])[:12]:
        print(f"- {s['seed']} {s['who']}, tick {round(s['start'])}: {s['min']:.1f} min, {', '.join(sorted({c[0] for c in s['parts']}))}")
    print(f'\nIn no stuck figure, and in none of the sums above: {sum(m for *_, m in unseen):.0f} minutes under "Get out of the water" in one place')
    for seed, n, t, m in sorted(unseen, key=lambda u: -u[3]):
        print(f'- {seed} {n}, from tick {round(t)}: {m:.0f} min')
    if a.csv:
        with a.csv.open('w', newline='') as f:
            w = csv.writer(f, lineterminator='\n')
            w.writerow(['seed', 'player', 'tick', 'minutes', 'causes', *CONDITIONS, 'played free'])
            for s in every:
                w.writerow([s['seed'], s['who'], round(s['start']), f"{s['min']:.1f}", ' / '.join(sorted({c[0] for c in s['parts']})),
                            *(f"{s['met'][c]:.1f}" if c in s['met'] else '' for c in CONDITIONS), s['played'] or ''])


if __name__ == '__main__':
    main()
