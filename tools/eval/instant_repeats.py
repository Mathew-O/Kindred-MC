#!/usr/bin/env python3
"""Game time lost to instant repeats: one step that ends as it begins, asked for again at once, for half a minute or more (E-74).

    python3 tools/eval/instant_repeats.py <run dir or seed folder> [...]

The rule, fixed on the two eight-player worlds of E-74 before it was put here:
- A step is its words and its place as the console writes them, one player's: `Sol native_goto COMPLETED [To where it saw food fall]`.
- A second of game time is lost when that step ended in it at a rate of eight or more in twenty ticks. No step that does anything ends so often.
- A step counts once its lost seconds come to thirty or more in the run.
Seconds are of game time at twenty ticks a second. A run with `sprint=on` plays several of them in one second of the console's clock, so
there the pace is read from the lines that say their tick, over ten seconds; any other run is taken at twenty ticks a second.

`score.py` prints it beside the stuck minutes and never adds it to them: some of this time lies inside stuck spells and most does not. It
reads the console only. It does not see a repeat slower than the rate, nor one whose words or place change each time."""
import json
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path

import missed_stuck

ENDS, TICKS, LEAST, AROUND = 8, 20, 30, 5
ENDED = re.compile(r'(\w+) (native_\w+ (?:COMPLETED|BLOCKED).*)$')


def ends_of(raw):
    """{(player, step): {second: times it ended}} from missed_stuck.lines' (second, text)."""
    ended = defaultdict(Counter)
    for t, text in raw:
        m = ENDED.match(text)
        if m:
            ended[m[1], m[2]][t] += 1
    return ended


def pace_of(tick):
    """Ticks in one second of the console's clock, over the ten around it; never under twenty."""
    return lambda t: max(TICKS, (tick(t + AROUND) - tick(max(0, t - AROUND))) / (2 * AROUND))


def lost(ended, pace=lambda t: TICKS):
    """[{player, step, seconds, times}], most first: each step that lost LEAST game seconds or more, and how often it ended in them."""
    out = []
    for (player, step), seconds in ended.items():
        fast = [(pace(t) / TICKS, n) for t, n in seconds.items() if n >= ENDS * pace(t) / TICKS]
        total = sum(s for s, _ in fast)
        if total >= LEAST:
            out.append({'player': player, 'step': step, 'seconds': round(total), 'times': sum(n for _, n in fast)})
    return sorted(out, key=lambda r: (-r['seconds'], r['player'], r['step']))


def repeats_of(folder, result):
    """One run's lost steps from its console, or None where it kept no console."""
    folder = Path(folder)
    console = next((n for n in ('console.txt', 'latest.log') if (folder / n).is_file()), None)
    if console is None:
        return None
    raw = list(missed_stuck.lines(folder, console))
    sprinting = re.search(r'(?:^|;)\s*sprint\s*=\s*on\s*(?:;|$)', result.get('scenario', ''))
    rows = lost(ends_of(raw), pace_of(missed_stuck.clock(raw, result['ticksRun'])) if sprinting else lambda t: TICKS)
    return [r for r in rows if r['player'] in result['players']]


def main(folders):
    for given in map(Path, folders):
        for seed in [given] if (given / 'eval-result.json').is_file() else sorted(p for p in given.iterdir() if (p / 'eval-result.json').is_file()):
            result = json.loads((seed / 'eval-result.json').read_text(encoding='utf-8'))
            rows, played = repeats_of(seed, result), result['ticksRun'] * len(result['players']) // TICKS
            if rows is None:
                print('%s: no console' % seed)
                continue
            print('%s: %d of %d player-seconds' % (seed, sum(r['seconds'] for r in rows), played))
            for r in rows:
                print('  %6d s, %6d times  %s: %s' % (r['seconds'], r['times'], r['player'], r['step']))


if __name__ == '__main__':
    main(sys.argv[1:])
