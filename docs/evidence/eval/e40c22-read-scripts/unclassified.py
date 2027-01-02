"""The stuck minutes ../e40c15/causes.py leaves in "others", classed by what the player's own console lines show: unclassified.py RUN [-v]
RUN holds SEED/console.txt, eval-result.json, replays/. Read only, stdlib.

A window is one of causes.py's (3,600 ticks at most, official and missed minutes). A spell is one player's windows with 3,600 ticks or less
between them; its lines are the player's own, from its first window's start to its last window's end. A spell gets the first class of RULES
that holds. Windows that begin after the player left play (a reconciliation block) are "no lines at all": causes.py lays latched minutes
there by arithmetic. The signature says what the lines show, not why. The two holds named in HOLDS take every window of theirs, of any cause."""
import collections, re, sys
from pathlib import Path

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parent.parent / 'e40c15'))
import causes as C  # noqa: E402

GOAL = re.compile(r' goal at ')


def count(pattern):
    r = re.compile(pattern)
    return lambda lines: sum(1 for x in lines if r.search(x))


def same(pattern):
    """The most lines the pattern's one group gives for any one step."""
    r = re.compile(pattern)
    return lambda lines: max(collections.Counter(m[1] for m in map(r.search, lines) if m).values(), default=0)


def share(pattern):
    r = re.compile(pattern)
    return lambda lines: sum(1 for x in lines if GOAL.search(x) and r.search(x)) / max(1, sum(1 for x in lines if GOAL.search(x)))


# (name, the measure over the spell's lines, at least, the signature line's regex)
RULES = [(name, measure(pattern), least, pattern) for name, measure, pattern, least in (
    ('says it is not admitted to act', count, r'has started nothing for \d+ ticks on its goal: mayDecide=false admitted=false', 1),
    ('walk to its portal refused', count, r'BLOCKED: No walkable route toward [-\d, ]+ \[Walk to the portal\]', 3),
    ('held at the portal for food', count, r' crossing held: nothing to eat', 3),
    ('drops surplus between steps', share, r'inventory full - Drop surplus', 0.3),
    ('walk out for logs cancelled on sight', count, r'native_goto CANCELLED: [^\[]*the walk out to look for them is over', 3),
    ('digs about its cast', count, r'native_break COMPLETED \[Cast: ', 10),
    ('one other walk refused again and again', same, r'BLOCKED: No walkable route toward [-\d, ]+ \[([^\]]*?)(?: at [-\d, ]+)?\]', 10),
    ('branch mines', count, r'native_break COMPLETED \[Branch mine for ', 10),
    ('digs or walks "elsewhere"', share, r'no progress here for a while', 0.3))]
HOLDS = {('20261030', 'Echo'): 120300, ('101', 'Kindred'): 188440}


def spells(windows):
    out = []
    for a, b, minutes in sorted(windows):
        if out and a - out[-1][1] <= 3600:
            out[-1] = [out[-1][0], max(b, out[-1][1]), out[-1][2] + minutes]
        else:
            out.append([a, b, minutes])
    return out


def name_of(lines):
    if not lines:
        return 'no lines at all'
    return next((name for name, measure, least, _ in RULES if measure(lines) >= least), 'still unknown')


def main():
    run = Path(sys.argv[1])
    found, holds = [], []
    for seed in C.SEEDS:
        windows = C.read(run / seed)
        tick = C.M.clock(list(C.M.lines(run / seed)), 288000)
        said = [(tick(t), x) for t, x in C.M.lines(run / seed)]
        for who in sorted({w[1] for w in windows}):
            own = [(t, x) for t, x in said if re.search(rf'\b{who}\b', x)]
            gone = next((t for t, x in own if x.startswith(who + ': leaves the player list')), 10**9)
            for wanted, out in (([w for w in windows if w[1] == who and w[0] == 'others'], found),
                                ([w for w in windows if w[1] == who and w[2] >= HOLDS.get((seed, who), 10**9)], holds)):
                parts = [[(w[2], w[3], w[4]) for w in wanted if (w[2] >= gone) == after_it] for after_it in (False, True)]
                for a, b, minutes in spells(parts[0]) + spells(parts[1]):
                    lines = [x for t, x in own if a <= t <= b and t < gone]
                    after = next((x for t, x in own if t > b and GOAL.search(x)), 'none: the game ends' if b >= 284000 else 'none')
                    before = next((x for t, x in reversed(own) if t < a and GOAL.search(x)), 'none')
                    deaths = sum(x.startswith(who + ' died at ') for x in lines)
                    hits = ', '.join('%s %d' % (n, m(lines)) if m(lines) >= 1 else '%s %.2f' % (n, m(lines)) for n, m, least, _ in RULES if lines and m(lines) >= least)
                    out.append((seed, who, a, b, minutes, name_of(lines), len(lines), deaths, before, after, hits))
    total = sum(s[4] for s in found)
    print('"others": %.1f minutes in %d spells, %d of them of 5 minutes or more' % (total, len(found), sum(s[4] >= 5 for s in found)))
    minutes, long_minutes, n, long_n = (collections.Counter() for _ in range(4))
    for s in found:
        minutes[s[5]] += s[4]
        n[s[5]] += 1
        if s[4] >= 5:
            long_minutes[s[5]] += s[4]
            long_n[s[5]] += 1
    for name, m in minutes.most_common():
        print('%-38s all %6.1f (%4.1f%%) in %2d spells | 5 min and over %6.1f in %d' % (name, m, 100 * m / total, n[name], long_minutes[name], long_n[name]))
    for title, rows in (('spells of 5 minutes or more', [s for s in found if s[4] >= 5]), ('holds', holds)):
        print('\n' + title)
        for seed, who, a, b, m, name, lines, deaths, before, after, hits in sorted(rows, key=lambda s: -s[4]):
            print('%s %s tick %d to %d, %.1f min: %s | %d lines, %d deaths | all that hold: %s' % (seed, who, a, b, m, name, lines, deaths, hits))
            if '-v' in sys.argv:
                print('    before: %s\n    after: %s' % (before[:200], after[:200]))


if __name__ == '__main__':
    main()
