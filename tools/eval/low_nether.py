"""Low in the Nether and unable to heal: what players do about it, and what becomes of them (F-25c6i17c).
low_nether.py <console.txt or .gz, or a run dir>... [--json out.json]. Reads the two lines a spell has, "low and can't heal" and
"no longer so", and prints the table by what the player did first, home for food or on with its search, and by its health.
- Dead: the spell ended by death within 2,400 ticks. A spell with no end in its console is counted apart, never as survived.
- The mark, set by the lead on 2026-12-26 before the batch: at six to ten health, if those who search on die at least twice as often
  as those who go home, at one-sided p of 0.05 or less, the blocks to the portal compared like with like, the rule is built.
- Like with like: the p is exact within each band of distance to the portal (under 64 blocks, under 128, farther, unknown) and
  the bands taken together; a band with only one of the two says nothing."""
import gzip
import json
import re
import sys
from math import comb
from pathlib import Path

BEGUN = re.compile(r"F-25c6i17c: (\w+) low and can't heal: health ([\d.]+), food (\d+), to eat (\d+), portal (\w+) blocks off, rods (\d+), now: (.*) \(tick (\d+)\)$")
ENDED = re.compile(r'F-25c6i17c: (\w+) no longer so: (\w+) after (\d+) ticks, health [\d.]+, food -?\d+, first: (.*) \(tick (\d+)\)$')
WITHIN, SIX = 2400, 6.0


def kind(step):
    """What a step is about: home, search, food or other; the plan's own words."""
    if 'Back through the portal' in step or 'home for food' in step:
        return 'home'
    if re.search(r'Find a Nether fortress|Look for blazes|Look for endermen|A blaze in sight|An enderman in sight', step):
        return 'search'
    return 'food' if re.search(r'food|animal', step.lower()) else 'nothing' if step == 'nothing' else 'other'


def band(off):
    return 'unknown' if off is None else 'under 64' if off < 64 else 'under 128' if off < 128 else 'farther'


def spells(lines, run=''):
    on, out = {}, []
    for line in lines:
        line = line.rstrip('\n')
        m = BEGUN.search(line)
        if m:
            on[m[1]] = {'run': run, 'player': m[1], 'health': float(m[2]), 'food': int(m[3]), 'off': None if m[5] == 'unknown' else int(m[5]),
                        'rods': int(m[6]), 'tick': int(m[8]), 'end': None, 'ticks': None, 'first': None}
            out.append(on[m[1]])
            continue
        m = ENDED.search(line)
        if m and m[1] in on:
            on.pop(m[1]).update(end=m[2], ticks=int(m[3]), first=kind(m[4]))
    return out


def dead(spell):
    return spell['end'] == 'dead' and spell['ticks'] <= WITHIN


def stratified_p(found):
    """One-sided exact p that searchers die as much more often as they did, given each band's numbers; None with nothing to compare."""
    ways, seen, compared = {0: 1.0}, 0, False
    for name in ('under 64', 'under 128', 'farther', 'unknown'):
        search = [dead(s) for s in found if s['first'] == 'search' and band(s['off']) == name]
        home = [dead(s) for s in found if s['first'] == 'home' and band(s['off']) == name]
        if not search or not home:
            continue
        compared = True
        n, m, k = len(search), len(home), sum(search) + sum(home)
        seen += sum(search)
        total = comb(n + m, k)
        chance = {a: comb(n, a) * comb(m, k - a) / total for a in range(max(0, k - m), min(n, k) + 1)}
        ways = {a + b: sum(p * chance[y] for x, p in ways.items() for y in chance if x + y == a + b) for a in ways for b in chance}
    return sum(p for a, p in ways.items() if a >= seen) if compared else None


def table(found):
    rows = ['| Health | First | Spells | Dead within 2,400 ticks | Out | Fed | Healed | No end seen |', '| --- | --- | --- | --- | --- | --- | --- | --- |']
    for label, part in (('6 to 10', [s for s in found if s['health'] >= SIX]), ('under 6', [s for s in found if s['health'] < SIX])):
        for first in ('home', 'search', 'food', 'other', 'nothing', None):
            g = [s for s in part if s['first'] == first]
            if g:
                rows.append('| %s | %s | %d | %d | %d | %d | %d | %d |' % (label, first or 'no end seen', len(g), sum(map(dead, g)), *(
                    sum(s['end'] == e for s in g) for e in ('out', 'fed', 'healed')), sum(s['end'] is None for s in g)))
    return rows


def mark(found):
    """The lead's mark on the spells begun at six to ten health: (met, words)."""
    part = [s for s in found if s['health'] >= SIX and s['end'] is not None]
    search, home = ([s for s in part if s['first'] == f] for f in ('search', 'home'))
    p = stratified_p(part)
    if not search or not home or p is None:
        return False, 'Mark: nothing to compare (search %d, home %d)' % (len(search), len(home))
    a, b = sum(map(dead, search)) / len(search), sum(map(dead, home)) / len(home)
    met = a > 0 and a >= 2 * b and p <= 0.05
    return met, 'Mark: search %.0f%% dead of %d, home %.0f%% of %d, p %.3f within bands of distance: %s' % (
        100 * a, len(search), 100 * b, len(home), p, 'met, the rule is built' if met else 'not met, the row rests')


def consoles(path):
    path = Path(path)
    return sorted(path.rglob('console.txt*')) if path.is_dir() else [path]


def main(args):
    out = args[args.index('--json') + 1] if '--json' in args else None
    found = []
    for arg in args[:args.index('--json')] if out else args:
        for file in consoles(arg):
            with (gzip.open if file.suffix == '.gz' else open)(file, 'rt', encoding='utf-8', errors='replace') as console:
                found += spells(console, str(file))
    print('\n'.join(table(found)))
    print(mark(found)[1])
    if out:
        Path(out).write_text(json.dumps(found, indent=1), encoding='utf-8')


if __name__ == '__main__':
    main(sys.argv[1:])
