#!/usr/bin/env python3
"""Stuck minutes by a wall of its own, without a pickaxe (F-25c4hx's mark), counted by place and not by what the step says.

    python3 tools/eval/shut_in_minutes.py <run dir> [seeds,comma]

The rule, the lead's of 2026-12-28:
- It begins where a player with no pickaxe is shut in: a step "behind the wall" of "Hole up". That is the place.
- It ends once the player is 16 blocks from there, has a pickaxe, or is dead. Shut in again within the 16, it is the same stay.
- Its minutes are the stuck ones of all four columns (unclocked_stays.py) that fall between, whatever the step then is.
The pickaxe is as causes.Player.has_pick reads it. A break of the pickaxe has no line of its own there, so it is gone, too, from the
last block dug with it on: where the next thing said of it is a dig "by hand" and no block is dug otherwise in between. A wall closed as "Take cover" is not one of these."""
import json
import math
import re
import sys
from bisect import bisect_right
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import unclocked_stays as U

PLACE = 16
SHUT = re.compile(r'Hole up: (?:wait|recover) behind the wall')
DUG = re.compile(r'native_break COMPLETED \[')


def pickaxe(p):
    """Whether the player has a pickaxe at a tick, one that broke unsaid taken as gone."""
    dug = [t for t, x in p.lines if DUG.search(x) and not x.rstrip().endswith('by hand]')]
    said = [t for t, _ in p.pick]

    def has(t):
        if not p.has_pick(t):
            return False
        i = bisect_right(said, t)
        broke = i < len(p.pick) and not p.pick[i][1] and p.pick[i][0] not in p.deaths and bisect_right(dug, p.pick[i][0]) == bisect_right(dug, t)
        return not broke
    return has


def spans(p):
    """[(from, to, place)] a player is by a wall it shut itself in with, no pickaxe."""
    has = pickaxe(p)
    out, place, since = [], None, 0
    ends = sorted(p.deaths)
    for i, (t, at, what) in enumerate(p.goals):
        if place is not None:
            died = next((d for d in ends if since < d <= t), None)
            if died is not None or math.dist(at, place) > PLACE or has(t):
                out.append((since, died if died is not None else t, place))
                place = None
        if place is None and SHUT.search(what) and not has(t):
            place, since = at, t
    if place is not None:
        out.append((since, next((d for d in ends if d > since), p.total), place))
    return out


def within(a, b, whole):
    """The part of a to b that lies in the spans."""
    return sum(max(0, min(b, y) - max(a, x)) for x, y, _ in whole) / max(1, b - a)


def game(folder):
    result = json.loads((folder / 'eval-result.json').read_text(encoding='utf-8'))
    total, raw = result['ticksRun'], list(U.C.M.lines(folder))
    tick = U.C.M.clock(raw, total)
    lines = [(tick(t), x) for t, x in raw]
    loops, missed, out = U.circle_spans(folder, result['players']), [s for s in U.C.M.read(folder)[1] if s['missed']], []
    for name, record in result['players'].items():
        p = U.C.Player(folder, name, record, lines, total)
        pieces = p.pieces()
        mine = [(s['start'], s['end'], s['minutes'] - s['counted']) for s in missed if s['player'] == name]
        counted = [(a, b, min(1, m * 1200 / max(1, b - a))) for a, b, m in pieces + mine] + loops[name]
        under = {start: parts for start, _, parts in U.stays(p.goals, p.deaths, total)}
        fourth = []
        for start, minutes, _, _ in U.fourth(p.goals, p.deaths, total, counted):
            whole = sum(b - a for a, b, _ in under[start])
            fourth += [(a, b, minutes * (b - a) / whole) for a, b, _ in under[start]]
        for span in spans(p):
            columns = [sum(m * within(a, b, [span]) for a, b, m in some) for some in (pieces, mine, [(a, b, (b - a) / 1200) for a, b, _ in loops[name]], fourth)]
            out.append((folder.name, name, *span, columns))
    return out


def main():
    if len(sys.argv) < 2:
        raise SystemExit(__doc__)
    root = Path(sys.argv[1])
    seeds = sys.argv[2].split(',') if len(sys.argv) > 2 else [d.name for d in sorted(root.iterdir()) if (d / 'eval-result.json').exists()]
    rows = [r for seed in seeds for r in game(root / seed)]
    print('| Seed | Player | From tick | To | At | Official | Missed | Circles | Clock not running | Together |')
    print('|---|---|---|---|---|---|---|---|---|---|')
    for seed, name, a, b, at, m in sorted(rows, key=lambda r: -sum(r[5])):
        if sum(m) >= 0.05:
            print(f'| {seed} | {name} | {a:.0f} | {b:.0f} | {at[0]}, {at[1]}, {at[2]} | ' + ' | '.join(f'{v:.1f}' for v in m) + f' | **{sum(m):.1f}** |')
    print(f'\n{len(seeds)} games, {len(rows)} stays by a wall, {sum(sum(r[5]) for r in rows):.1f} stuck minutes.')


if __name__ == '__main__':
    main()
