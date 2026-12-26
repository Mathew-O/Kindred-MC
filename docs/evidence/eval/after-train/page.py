"""Ten games after a train, on one page, by script alone (the lead, 2026-12-26). No mark is judged on it.
page.py RUN NAME [--beside OTHER.json ...] [--json OUT.json]. RUN: one folder a seed (console.txt, eval-result.json, replays/). Prints the page.
Stuck is the official figure, the stays it misses (tools/eval/missed_stuck.py) and the time in a circle that is in neither (LOOPS's circles.py, #990; a copy
is beside this file until it is on main). Deaths are by the death's own words (tools/corpus/death_count.py's kinds)."""
import json
import os
import re
import statistics
import subprocess
import sys
from collections import Counter
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = next(p for p in HERE.parents if (p / 'tools/eval/missed_stuck.py').exists())
# Scripts not on main yet are taken from another checkout: KINDRED_EVAL_TOOLS=<checkout of #1020> and KINDRED_WAITS=<COMMS's waits.py>.
TOOLS = Path(os.environ.get('KINDRED_EVAL_TOOLS', ROOT)) / 'tools/eval/unclocked_stays.py'
WAITS = Path(os.environ.get('KINDRED_WAITS', ROOT / 'docs/evidence/F-25c6k36-scripts/waits.py'))
sys.path[:0] = [str(HERE.parent / 'e40c15'), str(ROOT / 'tools/corpus')]
import causes as C  # noqa: E402
import death_count  # noqa: E402

ID = re.compile(r'\b((?:F|E|M)-\d+[a-z]?\d*(?:[a-z]+\d*)*)\b')
# Lines that tell what was seen or asked and not what a rule did. Each is written out so narrowly that a rule's own act in the same words is still counted: "walk toward" alone
# once hid F-25c6n11's 14,321 lines (the lead, 2026-12-26). `left_out` on the page gives what this leaves out, by row.
LOG_ONLY = re.compile(r'\bentry: |asked again at tick|food in the bag|: stuck count \d+ at |record written through|fight log sees|leaves \d+ \S+ lying|kept as|hurt fast|'
                      r'steps through the portal|leg (?:made no|still without|waiting)|thinking at tick')
# The food floor's line is a log of its own row and names the row that held it back (F-25c6j1's crossing), which did act.
FLOOR = re.compile(r'food floor: \d+ of'), 'F-25c4ea'


def fourth(run):
    """{seed: (minutes the stuck clock skips, waiting for daylight, digging by hand)} by REFACTOR's unclocked_stays.py, or {} where it is not to be had."""
    if not TOOLS.exists():
        return {}
    said = subprocess.run([sys.executable, str(TOOLS), str(run)], capture_output=True, text=True, check=True).stdout
    rows = [[c.strip(' *') for c in l.strip('|').split('|')] for l in said.splitlines() if re.match(r'\| \d+ \|', l)]
    return {r[0]: (float(r[4]), float(r[6]), float(r[7])) for r in rows}


def nights(run):
    if not WAITS.exists():
        return None
    said = subprocess.run([sys.executable, '-I', str(WAITS), *map(str, sorted(run.glob('*/console.txt')))], capture_output=True, text=True, check=True).stdout
    return [re.search(r'([\d.]+) minutes a night', said)[1], '%s of %s' % re.search(r'(\d+) nights with a dig for the night, (\d+)', said).group(2, 1)]


def stage(record, name):
    return min((p['stages'][name] for p in record['players'].values() if name in p['stages']), default=None)


def read(run):
    out = {'games': {}, 'kinds': Counter(), 'lines': Counter(), 'seen': Counter(), 'left_out': Counter(), 'causes': Counter()}
    circles = ROOT / 'tools/stuck/circles.py'
    circles = circles if circles.exists() else HERE / 'circles.py'
    for folder in sorted(p for p in run.iterdir() if (p / 'eval-result.json').exists()):
        record = json.loads((folder / 'eval-result.json').read_text(encoding='utf-8'))
        official, stays = C.M.read(folder)
        said = subprocess.run([sys.executable, '-I', str(circles), '%s=%s' % (folder / 'console.txt', folder / 'eval-result.json')], capture_output=True, text=True, check=True).stdout
        deaths, ids = [], Counter()
        for line in open(folder / 'console.txt', encoding='utf-8', errors='replace'):
            m = re.search(r'INFO\]:? \w+ died at \S+ \S+ \S+ (.*?) \(tick', line)
            if m:
                deaths.append(death_count.kind(m[1]))
            named = set(ID.findall(line))
            log = named if LOG_ONLY.search(line) else named & {FLOOR[1]} if FLOOR[0].search(line) else set()
            ids.update(named - log)
            out['left_out'].update(log)
        out['kinds'].update(deaths)
        out['lines'].update(ids)
        out['seen'].update(set(ids))
        for r in C.read(folder):
            out['causes'][r[0]] += r[4]
        out['games'][folder.name] = dict(complete=record['complete'], ticks=record['ticksRun'], official=round(official, 1), missed=round(sum(s['minutes'] - s['counted'] for s in stays if s['missed']), 1),
                                         circle=float(re.search(r'in neither figure \| \| (-?[\d.]+)', said)[1]), deaths=len(deaths), hours=record['ticksRun'] / 72000,
                                         pick=stage(record, 'iron_pickaxe'), nether=stage(record, 'nether_entered'),
                                         portal=bool(re.search(r'portal', ' '.join(k for p in record['players'].values() for k in p['stages']))) or stage(record, 'nether_entered') is not None)
    more = fourth(run)
    for s, g in out['games'].items():
        g['unclocked'], g['waiting'], g['hand'] = more.get(s, (None, None, None))
    out['nights'] = nights(run)
    return out


def main():
    args = sys.argv[1:]
    beside, save = [], None
    if '--json' in args:
        i = args.index('--json')
        save = args[i + 1]
        del args[i:i + 2]
    if '--beside' in args:
        i = args.index('--beside')
        beside = [json.loads(Path(a).read_text(encoding='utf-8')) for a in args[i + 1:]]
        del args[i:]
    now = dict(read(Path(args[0])), name=args[1])
    if save:
        Path(save).write_text(json.dumps(now, indent=1) + '\n', encoding='utf-8')
    all_ = beside + [now]
    games = lambda b: b['games'].values()
    stuck = lambda g: g['official'] + g['missed'] + g['circle'] + (g.get('unclocked') or 0)
    each = lambda f: ' | '.join(f(b) for b in all_)
    print('| | ' + ' | '.join(b['name'] for b in all_) + ' |\n|' + ' --- |' * (len(all_) + 1))
    print('| Games whole | %s |' % each(lambda b: '%d of %d' % (sum(g['complete'] for g in games(b)), len(b['games']))))
    for name, f in (('**Stuck minutes a game, mean** (bar 24)', stuck), ('official', lambda g: g['official']), ('stays it misses', lambda g: g['missed']), ('in a circle, in neither', lambda g: g['circle']),
                    ('held in one place, the stuck clock not running (#1020)', lambda g: g.get('unclocked') or 0), ('*told: waiting for daylight*', lambda g: g.get('waiting') or 0), ('*told: digging by hand, all of it*', lambda g: g.get('hand') or 0)):
        print('| %s | %s |' % (name, each(lambda b: '%.1f' % statistics.mean(f(g) for g in games(b)))))
    if any(g.get('unclocked') is None for b in all_ for g in games(b)):
        print('| **The fourth column is missing for one of these: read no sum** | |')
    print('| Stuck, median game; games under 24 | %s |' % each(lambda b: '%.1f; %d' % (statistics.median(stuck(g) for g in games(b)), sum(stuck(g) < 24 for g in games(b)))))
    print('| *told: minutes a player night on "Wait for daylight"; nights with six turns or more between the dig and an errand* (COMMS) | %s |' % each(lambda b: '; '.join(b.get('nights') or ['not read'])))
    print('| **Deaths**; a game hour, median | %s |' % each(lambda b: '%d; %.2f' % (sum(g['deaths'] for g in games(b)), statistics.median(g['deaths'] / g['hours'] for g in games(b)))))
    print('| First iron pickaxe, median min | %s |' % each(lambda b: '%.1f' % statistics.median(g['pick'] / 1200 if g['pick'] else 999 for g in games(b))))
    print('| Portal; Nether entered | %s |' % each(lambda b: '%d; %d' % (sum(g['portal'] for g in games(b)), sum(g['nether'] is not None for g in games(b)))))
    for title, key, form in (('Deaths by kind', 'kinds', '%d'), ('Stuck minutes by cause (causes.py; official and missed)', 'causes', '%.0f')):
        print('\n| %s | %s |\n|%s' % (title, ' | '.join(b['name'] for b in all_), ' --- |' * (len(all_) + 1)))
        for k in sorted({k for b in all_ for k in b[key]}, key=lambda k: -now[key].get(k, 0)):
            print('| %s | %s |' % (k, each(lambda b: form % b[key].get(k, 0))))
    names = sorted(now['lines'], key=lambda k: (any(b['lines'].get(k) for b in beside), k))
    print('\n**Lines of rows that acted** (lines, and games in brackets; those not in the others first; lines that only tell what was seen are left out):\n')
    print('; '.join('%s %d (%d)%s' % (k, now['lines'][k], now['seen'][k], '' if any(b['lines'].get(k) for b in beside) or not beside else ' **new**') for k in names))
    print('\n**Left out as only telling what was seen,** lines by row: ' + ', '.join('%s %d' % x for x in now['left_out'].most_common()))
    print('\n| Seed | ' + ' | '.join('%s: stuck, deaths' % b['name'] for b in all_) + ' |\n|' + ' --- |' * (len(all_) + 1))
    for s in now['games']:
        print('| %s | %s |' % (s, each(lambda b: '%.0f, %d' % (stuck(b['games'][s]), b['games'][s]['deaths']) if s in b['games'] else '')))
    worse = [k for k in now['kinds'] if beside and now['kinds'][k] >= 5 and now['kinds'][k] >= 2 * max(b['kinds'].get(k, 0) for b in beside)]
    worse += [k for k in now['causes'] if beside and now['causes'][k] >= 30 and now['causes'][k] >= 2 * max(b['causes'].get(k, 0) for b in beside)]
    print('\n**Twice as bad as every one beside it, to be read by hand:** %s' % (', '.join(worse) or 'nothing'))


if __name__ == '__main__':
    main()
