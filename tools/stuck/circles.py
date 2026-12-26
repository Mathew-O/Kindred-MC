"""F-25c4fm: how long players went to and fro between "Climb to find another way" and the walk or made way to their portal.

    python3 -I tools/stuck/circles.py CONSOLE[=EVAL.json] ...

CONSOLE is a game's console, plain or .gz; EVAL is its eval-result.json, for the stuck spells. A circle is a run of a player's goal
lines that name only those two, no gap over 200 ticks, with at least 6 switches between them. "Near" ones end under 16 blocks from where
they began. Ticks are read from the "asked again at tick" lines, so a line's tick is that of the last such line before it, of any
player: good to some 20 to 60 ticks, too coarse for one circle of a few hundred ticks and good enough for a sum of minutes.

What it is not: the time a mend would win back. Some circles gain ground, and what a player would have done instead is not in a console.
The latched share of the official stuck minutes is not here either: the leg's clock counts a climb by hand as a wait, so a circle's
climbing is partly missing from it.
"""
import collections, gzip, json, os, re, sys

CLIMB = 'Climb to find another way'
GAP, SWITCHES, NEAR, SPELL = 200, 6, 16, 3600
TICK = re.compile(r'asked again at tick (\d+)')
GOAL = re.compile(r'INFO\]:? (?:\(\w+\) )?(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')


def kind(goal):
    """C for the climb, P for a step to the portal, None for anything else."""
    if CLIMB in goal:
        return 'C'
    return 'P' if 'Walk to the portal' in goal or 'Make a way to the portal' in goal else None


def circles(lines):
    """Each circle: (player, first tick, last tick, switches, from, to, whether a block was named to clear by hand)."""
    tick, runs, out = None, {}, []

    def close(player):
        run = runs.pop(player, [])
        switches = sum(a[2] != b[2] for a, b in zip(run, run[1:]))
        if switches >= SWITCHES:
            out.append((player, run[0][0], run[-1][0], switches, run[0][1], run[-1][1], any(g[3] for g in run)))

    for line in lines:
        m = TICK.search(line)
        if m:
            tick = max(tick or 0, int(m[1]))
        g = GOAL.search(line)
        if not g or tick is None:
            continue
        player, what = g[1], kind(g[5])
        run = runs.get(player)
        if what is None or run and tick - run[-1][0] > GAP:
            close(player)
        if what:
            runs.setdefault(player, []).append((tick, tuple(int(g[i]) for i in (2, 3, 4)), what, 'by hand' in g[5]))
    for player in list(runs):
        close(player)
    return out


def near(c):
    return max(abs(a - b) for a, b in zip(c[4], c[5])) < NEAR


def main(args):
    if not args:
        raise SystemExit(__doc__)
    rows, inside = [], 0
    for arg in args:
        path, _, record = arg.partition('=')
        with (gzip.open if path.endswith('.gz') else open)(path, 'rt', errors='replace') as f:
            found = circles(f)
        rows += [(os.path.basename(path),) + c for c in found]
        if record:
            with open(record) as f:
                players = json.load(f)['players']
            for c in found:
                if near(c):
                    spells = [q['tick'] for q in players.get(c[0], {}).get('stuck', [])]
                    inside += len({t for q in spells for t in range(max(c[1], q - SPELL), min(c[2], q))})
    span = lambda some: sum(r[3] - r[2] for r in some) / 1200
    close_by = [r for r in rows if near(r[1:])]
    long = [r for r in close_by if r[3] - r[2] >= 1200]
    print('| | circles | player-minutes |\n| --- | --- | --- |')
    for name, some in (('all', rows), ('near: end under 16 blocks from their start', close_by), ('near, a minute or more', long),
                       ('all, with a block to clear by hand', [r for r in rows if r[7]])):
        print(f'| {name} | {len(some)} | {span(some):.1f} |')
    print(f'| near, inside a listed stuck spell | | {inside / 1200:.1f} |' if any('=' in a for a in args) else '')
    print('\n| game | player | minutes | switches |\n| --- | --- | --- | --- |')
    by = collections.defaultdict(list)
    for r in rows:
        by[r[0], r[1]].append(r)
    for (game, player), some in sorted(by.items(), key=lambda kv: -span(kv[1])):
        print(f'| {game} | {player} | {span(some):.1f} | {sum(r[4] for r in some)} |')


if __name__ == '__main__':
    main(sys.argv[1:])
