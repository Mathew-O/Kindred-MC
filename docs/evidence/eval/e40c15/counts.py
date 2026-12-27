"""Every other mark and reported count of e40c15's card, from a batch's consoles and records, by rule alone.
counts.py <run folder> [seeds,comma]. The run folder is causes.py's. Ticks are read off the clock between dated lines, so they are good to some seconds.
Each row prints its figure, then its marker's lines by seed, or "marker never said". A list ends a row where the card asks for each one."""
import json
import re
import statistics
import sys
from collections import Counter, defaultdict
from itertools import product
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import causes as C  # noqa: E402
from loads import lives  # noqa: E402  (CENSUS 2's)

M, NAMES = C.M, ('Kindred', 'Sol', 'Echo')
OLD_STUCK = dict(zip(C.SEEDS, (82.1, 153.1, 81.0, 149.1, 28.4, 74.0, 299.0, 102.6, 48.9, 59.1)))
OLD_DEATHS = dict(zip(C.SEEDS, (7, 8, 5, 6, 2, 11, 7, 14, 14, 12)))
CROSS = re.compile(r'steps through the portal from (\w+): food (\d+), saturation [\d.]+, food held (.*?) \(F-25c6j\)(?:, health ([\d.]+))?'
                   r'(?:, armour (\d+) piece\(s\) (\d+) point\(s\), pickaxes (.*?)(?:, shield (in hand|in the bag|none))? \(E-40u\))?')
DIED = re.compile(r'^(\w+) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (.*)')
FIGHT = re.compile(r'fight starts with (\w+): health ([\d.]+), food (\d+).*?armour (\d+), weapon (\w+); mobs within 8 (\{[^}]*\}|none)')
OVER = re.compile(r'fight ends (\w+)(?: \((.*?)\))?: health ([\d.]+)')


class Seed:
    def __init__(self, folder):
        self.name = folder.name
        self.record = json.loads((folder / 'eval-result.json').read_text(encoding='utf-8'))
        self.total, raw = self.record['ticksRun'], list(M.lines(folder))
        tick = M.clock(raw, self.total)
        self.lines = [(tick(t), x) for t, x in raw]
        self.official, stays = M.read(folder)
        self.stuck = self.official + sum(s['minutes'] - s['counted'] for s in stays if s['missed'])
        self.players = {n: C.Player(folder, n, r, self.lines, self.total) for n, r in self.record['players'].items()}
        self.deaths, self.visits = [], []
        inside = {}
        for t, x in self.lines:
            m = DIED.match(x)
            if m:
                d = dict(who=m[1], at=(int(m[2]), int(m[3]), int(m[4])), how=m[5], tick=int(m[6]), rest=m[7], nether=m[1] in inside)
                self.deaths.append(d)
                if m[1] in inside:
                    v = inside.pop(m[1])
                    v.update(end=d['tick'], death=d)
                continue
            m = CROSS.search(x)
            if m:
                who = x.split(' ', 1)[0]
                if m[1] == 'overworld':
                    inside[who] = dict(seed=self.name, who=who, start=t, end=self.total, death=None, food=int(m[2]), held=m[3], health=m[4],
                                       pieces=m[5], picks=m[7], shield=m[8], first=not any(v['who'] == who for v in self.visits))
                    self.visits.append(inside[who])
                elif who in inside:
                    inside.pop(who)['end'] = t

    def said(self, pattern):
        return [(t, x) for t, x in self.lines if re.search(pattern, x)]


def signed_rank(diffs):
    """The exact one-sided p that the differences lean above 0 (docs/evidence/eval/e40c11r-97a9e8f/pairtest.py's test)."""
    diffs = [d for d in diffs if d]
    size = sorted(abs(d) for d in diffs)
    rank = {v: statistics.mean(i + 1 for i, w in enumerate(size) if w == v) for v in set(size)}
    ranks = [rank[abs(d)] for d in diffs]
    seen = sum(r for r, d in zip(ranks, diffs) if d > 0)
    return sum(sum(r for r, s in zip(ranks, signs) if s) >= seen - 1e-9 for signs in product((0, 1), repeat=len(ranks))) / 2 ** len(ranks)


def food_trips(s, p):
    """CENSUS 2's errands of "hurt and out of food" (visits-and-deaths/ey.py): one goes on while its goals come within 1,200 ticks and the player lives;
    it ended in death when the player died within 1,200 ticks of its last. Left out: begun within 60 ticks of a death, or 20 ticks long or less."""
    out, now = [], None
    for t, _, g in p.goals:
        if 'hurt and out of food' not in g:
            continue
        if now and t - now[1] <= 1200 and not any(now[1] < d <= t for d in p.deaths):
            now[1] = t
        else:
            now = [t, t]
            out.append(now)
    keep = [(a, b) for a, b in out if b - a > 20 and not any(0 <= a - d <= 60 for d in p.deaths)]
    return [(a, b, any(a <= d <= b + 1200 for d in p.deaths)) for a, b in keep]


def spans(p, pattern):
    """Ticks spent on goals whose words match."""
    ends = p.goal_at[1:] + [p.total]
    dead = sorted(p.deaths)
    spent = 0
    for (t, _, g), end in zip(p.goals, ends):
        if re.search(pattern, g):
            spent += min([end] + [d for d in dead if d > t][:1]) - t
    return spent


def last_errand(p, tick):
    for t, _, g in reversed([g for g in p.goals if g[0] <= tick]):
        if not re.search(r'fight back|outmatched|Pick up|Wait for the drop|inventory full|Interrupted', g):
            return g
    return ''


def fights(p):
    """Each fight: tick, foe, health, armour, mobs, whether the pearl hunt began it, how it ended, its last health and its end."""
    goal, now, out = '', None, []
    for t, x in p.lines:
        m = M.GOAL.match(x)
        if m:
            goal = m[5]
        m = FIGHT.search(x)
        if m:
            now = dict(tick=t, foe=m[1], health=float(m[2]), food=int(m[3]), armour=int(m[4]), mobs=m[6], hunt='its pearl' in goal, end='', left=None, until=t)
            out.append(now)
        m = OVER.search(x)
        if m and now:
            now.update(end=m[2] or m[1], left=float(m[3]), until=t)
            now = None
        if ' died at ' in x and now:
            now.update(end='dead', left=0.0, until=t)
            now = None
    return out


def main():
    run = Path(sys.argv[1])
    seeds = [Seed(run / s) for s in (sys.argv[2].split(',') if len(sys.argv) > 2 else C.SEEDS)]
    deaths = [(s, d) for s in seeds for d in s.deaths]
    visits = [v for s in seeds for v in s.visits]
    nether = [(s, d) for s, d in deaths if d['nether']]

    def row(name, figure, marker=None, listed=()):
        print('\n## %s\n   %s' % (name, figure))
        if marker:
            by = {s.name: len(s.said(marker)) for s in seeds}
            by = {k: v for k, v in by.items() if v}
            print('   marker %s: %s' % (marker, by or 'never said'))
        for x in list(listed)[:40]:
            print('   - ' + x)

    tell = lambda s, d: '%s %s %d: %s | %s' % (s.name, d['who'], d['tick'], d['how'], last_errand(s.players[d['who']], d['tick'])[:80])

    # The two rules and the exit table.
    stuck, died = {s.name: s.stuck for s in seeds}, {s.name: len(s.deaths) for s in seeds}
    for name, new, old, least in (('Stuck, official plus missed', stuck, OLD_STUCK, 24), ('Deaths', died, OLD_DEATHS, 1)):
        fall = [old[k] - v for k, v in new.items() if k in old]
        row('Rule: ' + name, 'all %.1f; by seed %s; fall: p %.4f, median %.1f (asked 0.05 and %d); rise: p %.4f' % (
            sum(new.values()), {k: round(v, 1) for k, v in new.items()}, signed_rank(fall), statistics.median(fall), least, signed_rank([-f for f in fall])))
    stage = lambda s, k: min([p[k] for p in (r['stages'] for r in s.record['players'].values()) if k in p], default=None)
    picks = [stage(s, 'iron_pickaxe') for s in seeds]
    row('Exit table', 'first iron pickaxe, median min %.1f; portal lit %d of %d; stuck under 24 min on %d; deaths a game hour, median %.3f' % (
        statistics.median(p / 1200 if p else 999 for p in picks), sum(any('portal_lit' in r['stages'] or 'nether_entered' in r['stages'] for r in s.record['players'].values())
                                                                       or bool(s.said(r'lit (?:its|the|their) portal|portal is lit|Portal lit')) for s in seeds), len(seeds),
        sum(v < 24 for v in stuck.values()), statistics.median(len(s.deaths) / (s.total / 72000) for s in seeds)))

    # The other changes.
    begun = [p.ever_pick(t) for s in seeds for p in s.players.values() for (_, _, was), (t, _, g) in zip([(0, 0, '')] + p.goals, p.goals)
             if re.search(r'flint|gravel', g, re.I) and not re.search(r'flint|gravel', was, re.I)]
    row('F-25c6k15a: errands for flint or gravel begun with no pickaxe since the start or a death', '%d of %d, %.1f%% (mark 4.4%%)' % (
        begun.count(False), len(begun), 100 * begun.count(False) / max(1, len(begun))), r'\(F-25c6k15a\)')
    circles = []
    for s in seeds:
        for p in s.players.values():
            at = defaultdict(list)
            for t, place, g in p.goals:
                if 'its own way back' in g:
                    at[place].append(t)
            circles += ['%s %s at %s, %d times from %d' % (s.name, p.name, k, len(v), v[0]) for k, v in at.items()
                        if any(b - a <= 1200 for a, b in zip(v, v[4:]))]
    row('Circles on its own way back (F-25c6k16d)', '%d (mark 0)' % len(circles), r'\(F-25c6k16d?\)', circles)
    own = [(s, d) for s, d in nether if re.search(r'swim in lava$|floor was lava$|hit the ground too hard$|fell from|doomed to fall$|went up in flames$|burned to death$', d['how'])]
    row('Its own walk into lava or over an edge, Nether', '%d in %d visits by the death\'s words alone; EACH IS READ BY HAND' % (len(own), len(visits)), r'\(F-25c6n12\)|\(F-25c6n9\)',
        [tell(s, d) for s, d in own])
    cubes = [(s, d) for s, d in nether if 'Magma Cube' in d['how']]
    row('#812: Nether deaths to magma cubes', '%d in %d visits, %.1f%%' % (len(cubes), len(visits), 100 * len(cubes) / max(1, len(visits))), r'\(F-25c6w1\)', [tell(s, d) for s, d in cubes])
    every = [life for s in seeds for life in lives(run / s.name / 'console.txt')]
    loads = lambda some: '%d takes of %d loads; %d of %d lives that loaded took none out' % (sum(r[2] for r in some if r[1]), sum(r[1] for r in some), sum(r[1] > 0 and r[2] == 0 for r in some), sum(r[1] > 0 for r in some))
    row('F-25c6k7b: iron loaded after a death and taken out again', '(mark: every life, none out in 38%% or fewer; here %.0f%%) ' % (100 * sum(r[1] > 0 and r[2] == 0 for r in every) / max(1, sum(r[1] > 0 for r in every))) + 'lives that gave the chestplate up: %s. Every life: %s' % (loads([r for r in every if r[0]]), loads(every)), r'\(F-25c6k7b\)')
    row('F-22c169: iron promised and spent', 'lines only: how often it held back', r'\(F-22c169\)', [x for s in seeds for _, x in s.said(r'\(F-22c169\)')])
    toss = [(s, d) for s, d in nether if re.search('lava', d['how']) and (re.search('Hoglin', d['how']) or 'hoglin' in ' '.join(x for t, x in s.players[d['who']].lines if 0 <= d['tick'] - t <= 200))]
    row('E-07e4: into lava with a hoglin by', '%d; whether it was a toss is read by hand' % len(toss), None, [tell(s, d) for s, d in toss])
    cover = [(s, p, spans(p, r'keeps its cover: its portal')) for s in seeds for p in s.players.values()]
    line = Counter()
    for s in seeds:
        for p in s.players.values():
            t = [t for t, x in p.lines if 'keeps its cover: its portal' in x]
            line[s.name + ' ' + p.name] += sum(min(b - a, 200) for a, b in zip(t, t[1:]))
    row('F-25c6n14: minutes on "keeps its cover: its portal"', '%.0f; %s' % (sum(line.values()) / 1200, {k: round(v / 1200, 1) for k, v in line.items() if v}), r'keeps its cover: its portal')
    first = [v for v in visits if v['first']]
    lived = lambda v: 'dead after %d' % (v['end'] - v['start']) if v['death'] and v['end'] - v['start'] <= 9600 else 'lived 9,600' if v['end'] - v['start'] >= 9600 else 'home or run over after %d' % (v['end'] - v['start'])
    row('Arriving unfit: first crossings', '%d; health said on %d, armour, pickaxes and shield on %d; shield %s; dead within 9,600 ticks %d' % (len(first), sum(v['health'] is not None for v in first),
        sum(v['pieces'] is not None for v in first), dict(Counter(v['shield'] or 'not said' for v in first)), sum(lived(v).startswith('dead') for v in first)), r'\(E-40u\)',
        ['%s %s %d: food %d, holds %s, health %s, armour %s, pickaxes %s, shield %s | %s' % (v['seed'], v['who'], v['start'], v['food'], v['held'], v['health'], v['pieces'], v['picks'], v['shield'], lived(v)) for v in first])
    dug = [(s, t, x) for s in seeds for t, x in s.said(r'\(F-25c6k26\)')]
    alive = sum(not any(d['who'] in x.split(':')[0] and 0 <= d['tick'] - t <= 12000 for d in s.deaths) for s, t, x in dug)
    trips = [x for s in seeds for p in s.players.values() for x in food_trips(s, p)]
    row('F-25c4ey: deaths on "hurt and out of food", per errand', '%d of %d, %.1f%% (mark 12.6%%)' % (sum(x[2] for x in trips), len(trips), 100 * sum(x[2] for x in trips) / max(1, len(trips))), r'\(F-25c4ey\)')
    row('F-25c6k26: nights dug in for only by brushing the snow off', '%d, %d with no death in the 12,000 ticks after' % (len(dug), alive), r'\(F-25c6k26\)')
    row('F-25c6k24f: digs lost to a cover', '%d lines' % sum(len(s.said(r'F-25c6k24f: .* finds no way down')) for s in seeds), r'F-25c6k24f')
    row('#840 F-25c6k8, #794 F-25c4dh12, #888 F-25c6k3m', 'markers only', r'F-25c6k8 entry|F-25c4dh12|F-25c6k3m')
    piglin = [(s, d) for s, d in nether if re.search(r'Piglin(?! Brute)', d['how']) and 'Zombified' not in d['how']]
    row('F-25c6p1: Nether deaths by a piglin', '%d in %d visits; of them in lava %d' % (len(piglin), len(visits), sum('lava' in d['how'] for _, d in piglin)), r'F-25c6p1', [tell(s, d) for s, d in piglin])

    # Pearl hunts, by meeting: one player's enderman fights with under 1,200 ticks between them.
    all_f, hunts, meets = 0, 0, []
    for s in seeds:
        for p in s.players.values():
            e = [f for f in fights(p) if f['foe'] == 'enderman']
            all_f += len(e)
            hunts += sum(f['hunt'] for f in e)
            group = []
            for f in e + [None]:
                if group and (f is None or f['tick'] - group[-1]['until'] > 1200):
                    a, b = group[0]['tick'], group[-1]['until']
                    if any(g['hunt'] for g in group):
                        pearls = sum(int(m[1]) for t, x in p.lines if a <= t <= b + 1200 and (m := re.search(r'picked up (\d+) minecraft:ender_pearl', x)))
                        dead = next((d for d in s.deaths if d['who'] == p.name and a <= d['tick'] <= b + 200), None)
                        meets.append(dict(who='%s %s %d' % (s.name, p.name, a), opened=group[0]['hunt'], met=any('enderman' in g['mobs'] for g in group), health=group[0]['health'], n=sum(g['hunt'] for g in group), pearls=pearls,
                                          dead=bool(dead and 'Enderman' in dead['how']), path=' > '.join('%s%.1f' % ('H' if g['hunt'] else 'd', g['health']) for g in group), last=group[-1]['left'], mobs=group[0]['mobs']))
                    group = []
                if f:
                    group.append(f)
    bands = defaultdict(lambda: [0, 0, 0, 0])
    for m in meets:
        if m['opened']:
            b = bands['16 or more' if m['health'] >= 16 else '12 to 15' if m['health'] >= 12 else '10 to 11' if m['health'] >= 10 else 'under 10']
            b[0] += 1
            b[1] += m['met']
            b[2] += m['pearls']
            b[3] += m['dead']
    row('Pearl hunts (F-25c6i17)', '%d of %d enderman fights; meetings a hunt opened, by health: %s; deaths by an enderman %d' % (hunts, all_f, {k: '%d meetings, %d met it, %d pearls, %d dead by it' % tuple(v) for k, v in bands.items()},
        sum('Enderman' in d['how'] for _, d in deaths)), r'F-25c6i11:|F-25c6i17', ['%s: %s, last %s, pearls %d%s, near %s' % (m['who'], m['path'], m['last'], m['pearls'], ', DEAD' if m['dead'] else '', m['mobs']) for m in meets])

    held, by_stage, never, unread = {}, defaultdict(Counter), [], 0
    for s in seeds:
        for t, x in s.said(r'^F-25c6i17: '):
            m = re.search(r'F-25c6i17: (\w+) pearl hunt (held off|begun after all|never begun, the meeting over): health ([\d.]+), food (\d+), meals (\d+), '
                          r'endermen in sight (\d+), at (\w+)(?:; instead: .*?)? \(tick (\d+)\)$', x)
            if not m:
                unread += 1
            elif m[2] == 'held off':
                held[s.name, m[1]] = (m[7], int(m[8]))
                by_stage[m[7]]['held off'] += 1
            else:
                stage_, since = held.pop((s.name, m[1]), (m[7], None))
                soon = m[2] == 'begun after all' and since is not None and int(m[8]) - since <= 1000
                by_stage[stage_]['begun within 1,000 ticks' if soon else m[2].split(',')[0]] += 1
                if m[2].startswith('never'):
                    never.append('%s %s: health %s, food %s, meals %s, endermen %s, at %s' % (s.name, m[1], *m.groups()[2:7]))
    row('F-25c6i17: hunts held off, by stage', '%s; with no second line %d%s. Mark: at FORTRESS half or more begun within 1,000 ticks; elsewhere counted' % (
        {k: dict(v) for k, v in by_stage.items()} or 'none', sum(v['held off'] * 2 - sum(v.values()) for v in by_stage.values()), '; NOT READ %d' % unread if unread else ''), r'F-25c6i17:', never)

    stood = []
    for s in seeds:
        for p in s.players.values():
            until = -1
            for t, x in p.lines:
                m = re.search(r'no step down at (-?\d+), (-?\d+), (-?\d+) \((.*)\); aside through the rock, time (\d+) \(F-25c6k24\)', x)
                if not m or int(m[5]) < 4 or m[4].count('a drop past the step') < 4 or t < until:
                    continue
                away = [g for g, at, _ in p.goals if g > t and max(abs(at[0] - int(m[1])), abs(at[2] - int(m[3]))) > 16]
                until = min(away[:1] + [d for d in p.deaths if d > t][:1] + [c for c in p.crossed if c > t][:1] + [p.total])
                stood.append(('%s %s %d' % (s.name, p.name, t), (until - t) / 1200, p.bucket(t)))
    tell_b = {True: 'with a water bucket', False: 'without', None: 'bucket not known'}
    row('F-25c6k24c: minutes by a hole with a drop on all four sides, its four steps aside spent', '%s (10 or more with a bucket: REFACTOR builds it). From the line until 16 across from it, a crossing or a death' % (
        {tell_b[k]: round(sum(m for _, m, b in stood if b is k), 1) for k in (True, False, None)}), r'aside through the rock, time \d+ \(F-25c6k24\)',
        ['%s: %.1f min, %s' % (w, m, tell_b[b]) for w, m, b in stood])
    alight = [(s, d) for s, d in deaths if re.search(r'burned to|went up in flames|walked into fire', d['how'])]
    row('F-25c6n5d: deaths alight', '%d by the death\'s words; at a fire\'s edge is read by hand' % len(alight), r'\(F-25c6n5d\)', [tell(s, d) for s, d in alight])
    night = [(s, d) for s, d in deaths if 'night' in d['rest'][:12] and re.search(r'for the night|daylight|shelter|night', last_errand(s.players[d['who']], d['tick']), re.I)]
    row('F-25c6k13: deaths at night on the shelter\'s or the wait\'s errand', '%d' % len(night), r'F-25c6k13', [tell(s, d) for s, d in night])
    wet = [(s, d) for s, d in deaths if re.search(r'^\w+ drowned', d['how'])]
    row('F-25c4et, F-25c4eu: drownings', '%d; while digging up is read by hand' % len(wet), r'F-25c4et:|F-25c4eu:', [tell(s, d) for s, d in wet])
    long_f = []
    for s in seeds:
        for p in s.players.values():
            run_f = []
            for f in fights(p) + [None]:
                if run_f and (f is None or f['foe'] != run_f[-1]['foe'] or f['tick'] - run_f[-1]['until'] > 200):
                    if run_f[-1]['until'] - run_f[0]['tick'] >= 24000:
                        long_f.append('%s %s %s from %d, %.0f min, %d fights' % (s.name, p.name, run_f[0]['foe'], run_f[0]['tick'], (run_f[-1]['until'] - run_f[0]['tick']) / 1200, len(run_f)))
                    run_f = []
                if f:
                    run_f.append(f)
    row('F-25c4er: fights of 20 minutes or more', '%d' % len(long_f), r'F-25c4er:', long_f)
    struck = [(s, x) for s in seeds for _, x in s.said(r'\(F-25c4en\)')]
    bad = [x for s, x in struck if (m := re.search(r', (\d+) of its kind in sight, (\d+) points', x)) and int(m[1]) <= 2 and int(m[2]) >= 12]
    row('F-25c4en: strikes at one of the last two with 12 points in the bag', '%d of %d strikes said' % (len(bad), len(struck)), r'\(F-25c4en\)', bad)
    row('F-25c6j7a: nights by its own lit portal', 'marker only; no count is set', r'\(F-25c6j7a\)')
    flames = [(s, d) for s, d in deaths if re.search(r'Blaze', d['how'])]
    row('F-25c6i3f3: deaths to a blaze', '%d by a blaze in all; during a walk under way is read by hand' % len(flames), r'F-25c6i3f3:', [tell(s, d) for s, d in flames])
    rest = [(s, d) for s, d in deaths if re.search('Ghast', d['how']) and re.search(r'[Rr]est|heal', last_errand(s.players[d['who']], d['tick']))]
    row('F-25c6i13: deaths while resting with a ghast in sight', '%d; by a ghast in all %d' % (len(rest), sum('Ghast' in d['how'] for _, d in deaths)), r'F-25c6i13:')

    # Marks read a second time, and what is reported.
    empty = [v for v in visits if v['held'].strip() in ('none', 'nothing', '')]
    row('F-25c4ej: visits with an empty bag', '%d of %d, %.1f%% (mark 29%%)' % (len(empty), len(visits), 100 * len(empty) / max(1, len(visits))), r'\(F-25c4ej\)')
    dry = [len(s.said(r'dry start for its dig down to the portal: chosen')) for s in seeds]
    row('F-25c6k4b: dry starts', '%d chosen' % sum(dry), r'dry start for its dig down')
    row('Reported: ticks over 50 ms, deaths by falling', '%d ticks; %d falls' % (sum(s.record['server']['ticksOver50ms'] for s in seeds), sum(bool(re.search(r'fell|hit the ground|doomed to fall', d['how'])) for _, d in deaths)))
    food = [(s, d) for s, d in deaths if 'hurt and out of food' in last_errand(s.players[d['who']], d['tick'])]
    hours = sum(spans(p, 'hurt and out of food') for s in seeds for p in s.players.values()) / 72000
    row('Reported: deaths while looking for food, hurt', '%d in %.1f player-hours' % (len(food), hours), r'\(F-25c4ey\)', [tell(s, d) for s, d in food])


if __name__ == '__main__':
    main()
