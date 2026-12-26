"""s1-fortress-4, one side: read.py STAGE RUNS OUT.json. STAGE: the first stage's folder (its consoles say who saw the fortress); RUNS: the side's
downloaded folder; every run is <seed>-r<n>. Prints the counts by world, each run, and F-25c4fi's figures from the fight records."""
import io
import json
import re
import statistics
import sys
import tarfile
from collections import Counter, defaultdict
from pathlib import Path

WORLDS = ('848677377', '101', '1530142077', '31102026')


def ranked(fights):
    """(place in time, header, frames), the frames left empty for a fight in which no blaze was seen."""
    return [(i, h, b if any(s['type'].endswith('blaze') for r in b for s in r['seen']) else None) for i, (h, b) in enumerate(sorted(fights, key=lambda f: f[0]['start']))]


def frames(run, player):
    """The player's fights against a blaze: (header, frames), in time order; and how many fights it has records of in all."""
    ids = {p['name']: p['uuid'] for p in json.loads((run / 'usercache.json').read_text())}
    pack, out, n = run / 'encounters.tar.gz', [], 0
    if not pack.exists():
        return [], 0
    with tarfile.open(pack) as tar:
        for m in tar:
            if not m.isfile() or ids[player] not in m.name:
                continue
            rows = [json.loads(x) for x in io.TextIOWrapper(tar.extractfile(m), encoding='utf-8') if x.strip()]
            n += 1
            body = [r for r in rows if 'self' in r]
            out.append((rows[0], body))
    return [f for f in ranked(out) if f[2]], n


def fight(head, body):
    kinds = {s['id']: s['type'] for r in body for s in r['seen']}
    events = [(r['tick'], e) for r in body for e in r['events']]
    blaze = lambda e: (m := re.search(r'target=(\w+)', e)) and kinds.get(m[1], '').endswith('blaze')
    seen = [(r, s) for r in body for s in r['seen'] if s['type'].endswith('blaze') and s.get('dy') is not None]
    near = [min((s for s in r['seen'] if s['type'].endswith('blaze') and s.get('dy') is not None), key=lambda s: s['distance'], default=None) for r in body]
    near = [s for s in near if s]
    high = [s for s in near if s['dy'] > 4]
    low = [s for s in near if s['dy'] <= 4]
    return dict(start=head['start'], frames=len(body), dropped=head.get('dropped', 0), outcome=head.get('outcome'), health=body[0]['self']['health'], fire=body[0]['self'].get('fireTicks'),
                last=body[-1]['self']['health'], lastfire=body[-1]['self'].get('fireTicks'), landed=sum(e.startswith('hit-landed') and bool(blaze(e)) for _, e in events),
                first=next((t - head['start'] for t, e in events if e.startswith('hit-landed') and blaze(e)), None), taken=sum(e.startswith('hit-taken') for _, e in events),
                killed=sum(e.startswith('killed') and bool(blaze(e)) for _, e in events), killed_other=sum(e.startswith('killed') and not blaze(e) for _, e in events), seen=len(near),
                dy=statistics.median(s['dy'] for s in near) if near else None, across=statistics.median((s['dx'] ** 2 + s['dz'] ** 2) ** .5 for s in near) if near else None,
                high=len(high), low=len(low), far=sum((s['dx'] ** 2 + s['dz'] ** 2) ** .5 > 3 for s in low), decisions=Counter(r['decision'] for r in body), end=body[-1]['tick'])


def main():
    stage, runs, saw = Path(sys.argv[1]), Path(sys.argv[2]), {}
    for w in WORLDS:
        for line in open(next(stage.glob('**/%s/console.txt' % w)), errors='replace'):
            m = re.search(r'\]: (\w+) sees a fortress at', line)
            if m:
                saw[w] = m[1]
                break
    out = {}
    for run in sorted(runs.glob('**/*-r[0-9]*')):
        if not (run / 'eval-result.json').exists():
            continue
        w, who = run.name.rsplit('-r', 1)[0], None
        who = saw[w]
        rec = json.loads((run / 'eval-result.json').read_text())
        said = [l for l in open(run / 'console.txt', errors='replace') if re.search(r'\b%s\b' % who, l)]
        died = next(((int(m[2]), m[1]) for l in said if (m := re.search(r'\]: %s died at [^:]*: \w+ (.*?) \(tick (\d+)' % who, l))), None)
        f, n = frames(run, who)
        # Its first life only: what a respawned player does is not the crossing.
        # A record's ticks are the world's, a death's the run's. Every fight has a line as it starts and a record, in the same order: its first life's are
        # as many as the start lines before its death.
        before = next((i for i, l in enumerate(said) if re.search(r'\]: %s died at' % who, l)), len(said))
        lines = [i for i, l in enumerate(said) if re.search(r'\]: %s fight starts with' % who, l)]
        first = sum(i < before for i in lines)
        fights = [fight(*x[1:]) for x in f if x[0] < first]
        odd = abs(len(lines) - n)
        life = said[:before]
        # Fire with no blaze named in the death line is still a blaze's if the last "hurt fast" line names its fireball (written before the other side played).
        hurt = next((l for l in reversed(life) if 'hurt fast' in l), '')
        fire = bool(died and 'Blaze' not in died[1] and re.search('burn|flames|fire', died[1]))
        won = sum(bool(re.search(r'%s fight ends COMPLETED' % who, l)) for l in life)
        out[run.name] = dict(world=w, who=who, complete=rec['complete'], ticks=rec['ticksRun'], died=died, blaze=bool(died and 'Blaze' in died[1]) or fire and 'small_fireball' in hurt, fire=fire,
                             killed=sum(x['killed'] for x in fights), rods=sum(int(m[1]) for l in life if (m := re.search(r'picked up (\d+) minecraft:blaze_rod', l))), completed=won, records=n, odd=odd, fights=fights)
    Path(sys.argv[3]).write_text(json.dumps(out, indent=1) + '\n')
    rows = list(out.values())
    print('runs %d, whole %d; fight records at the cap of 50: %s' % (len(rows), sum(r['complete'] for r in rows), [k for k, r in out.items() if r['records'] >= 50]))
    print('runs whose start lines and records differ in number:', {k: r['odd'] for k, r in out.items() if r['odd']})
    by = lambda f: ' '.join('%s %d' % (w, sum(bool(f(r)) for r in rows if r['world'] == w)) for w in WORLDS) + ' | all %d' % sum(bool(f(r)) for r in rows)
    print('killed by a blaze:', by(lambda r: r['blaze']))
    print('of the deaths, by fire with no blaze named:', by(lambda r: r['fire']))
    print('runs with a blaze killed (record):', by(lambda r: r['killed']))
    print('blazes killed %d, rods %d, console COMPLETED %d' % (sum(r['killed'] for r in rows), sum(r['rods'] for r in rows), sum(r['completed'] for r in rows)))
    print('causes', Counter(r['died'][1] if r['died'] else 'lived' for r in rows).most_common())
    F = [x for r in rows for x in r['fights']]
    blank = [x for x in F if not x['landed']]
    healthy = [x for x in F if x['health'] >= 16 and not x['killed']]
    print('fights with a blaze seen %d; no blow landed %d; begun at 16 or more and none killed %d, of them no blow %d' % (len(F), len(blank), len(healthy), sum(not x['landed'] for x in healthy)))
    for name, some in (('all', F), ('no blow landed', blank), ('begun at 16 or more, none killed', healthy)):
        seen = sum(x['seen'] for x in some)
        low = sum(x['low'] for x in some)
        d = sum((x['decisions'] for x in some), Counter())
        print('%s: frames with it seen %d of %d; more than 4 up %.0f%%; of the rest more than 3 across %.0f%%; median height %.1f, across %.1f; decisions %s' % (name, seen, sum(x['frames'] for x in some),
              100 * sum(x['high'] for x in some) / max(1, seen), 100 * sum(x['far'] for x in some) / max(1, low), statistics.median([x['dy'] for x in some if x['dy'] is not None] or [0]),
              statistics.median([x['across'] for x in some if x['across'] is not None] or [0]), ', '.join('%s %.0f%%' % (k, 100 * v / max(1, sum(d.values()))) for k, v in d.most_common(6))))
    for k, r in out.items():
        print(k, r['who'], r['died'] or 'lived', '| killed', r['killed'], 'rods', r['rods'], '| fights', '; '.join('%.0f>%.0f hit %d took %d%s %s' % (x['health'], x['last'], x['landed'], x['taken'], ' K%d' % x['killed'] if x['killed'] else '', x['outcome']) for x in r['fights'])[:260])


if __name__ == '__main__':
    main()
