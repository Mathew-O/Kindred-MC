#!/usr/bin/env python3
"""The fourth stuck column: time in one place under steps the bot's own stuck clock does not count.

    python3 tools/eval/unclocked_stays.py <run dir> [seeds,comma] [-v]

The rule, set by the lead on 2026-12-26 before any e40c15 game:
- A stay is the time a player keeps within 8 blocks, in any direction, of where it began, without dying.
- In it, the time under steps the clock skips is added up: `passive` in PortalRunCampaign, by the goal line's words.
- "Wait for daylight" is left out: it is given only at night, below ground or in its shelter, the way in closed where it can be.
  The first six minutes of digging by hand in a stay are left out: eight blocks of stair up through deepslate by a bare hand
  took 7,420 ticks, 6.2 minutes, in a staged play, three of three; the rule takes six and never more.
- Three minutes or more left, and they count, less what the official figure, missed_stuck.py or a circle has already. A minute
  counts in one column only.
The four columns are official, missed, the near circles in neither (after-train/circles.py), and this. What the rule leaves out is
printed beside them, told and not judged. -v lists the stays. Ticks between two dated lines are read off the clock."""
import collections
import json
import math
import re
import sys
from pathlib import Path

EVAL = Path(__file__).resolve().parents[2] / 'docs' / 'evidence' / 'eval'
sys.path[:0] = [str(EVAL / 'e40c15'), str(EVAL / 'after-train')]
import causes as C
import circles

NEAR, LEAST, HAND, BAR = 8, 3600, 7200, 24
WAIT, BY_HAND = 'Wait for daylight', 'by hand'
SKIPPED = (WAIT, 'Rest to heal', 'Fight', 'Take cover', 'Run from', 'Back off', 'Close in', 'Seal the shelter', 'Dig in', 'Place a torch',
           'Get out of the water', 'Hole up', 'Hold the passage', 'Wait for the sapling')
STEP = re.compile(r'(?:: |- )(' + '|'.join(SKIPPED) + ')')


def step(goal):
    """The step of a goal line the clock does not count, or None."""
    m = STEP.search(goal)
    return m[1] if m else BY_HAND if goal.endswith(' ' + BY_HAND) else None


def timed(goals, deaths, total):
    """[(from, to, place, step)] for each goal, to the next goal, the player's death or the run's end."""
    out, ends = [], sorted(deaths) + [math.inf]
    for (t, at, what), after in zip(goals, [g[0] for g in goals[1:]] + [total]):
        out.append((t, min(after, next(d for d in ends if d > t)), at, step(what)))
    return out


def stays(goals, deaths, total):
    """[(from, place, [(from, to, step)])]: stays with three minutes or more under steps the clock skips, waiting left out."""
    all_, deaths, i, out = timed(goals, deaths, total), sorted(deaths), 0, []
    while i < len(all_):
        start, place = all_[i][0], all_[i][2]
        died = next((d for d in deaths if d > start), math.inf)
        j, under = i, []
        while j < len(all_) and all_[j][0] < died and math.dist(all_[j][2], place) <= NEAR:
            if all_[j][3] and all_[j][3] != WAIT:
                under.append((all_[j][0], all_[j][1], all_[j][3]))
            j += 1
        if sum(b - a for a, b, _ in under) >= LEAST:
            out.append((start, place, under))
            i = max(j, i + 1)
            continue
        i += 1
        while i < j and all_[i][2] == place:  # The same place begun later holds no more.
            i += 1
    return out


def fourth(goals, deaths, total, counted):
    """[(tick, minutes, main step, place)]; counted: [(from, to, share)], spans other columns have, by how much of each."""
    out = []
    for start, place, under in stays(goals, deaths, total):
        by = collections.Counter()
        for a, b, what in under:
            by[what] += b - a
        whole = sum(by.values())
        ticks = whole - min(by[BY_HAND], HAND)
        if ticks < LEAST:
            continue
        has = sum(min(b - a, sum(share * max(0, min(b, y) - max(a, x)) for x, y, share in counted)) for a, b, _ in under)
        ticks *= 1 - has / whole
        if ticks >= 1:
            out.append((start, ticks / 1200, by.most_common(1)[0][0], place))
    return out


def circle_spans(folder, record):
    """By player, the spans of its near circles that are in neither figure, and their ticks, as circles.py counts them."""
    lines = (folder / 'console.txt').read_text(encoding='utf-8', errors='replace').splitlines()
    latches, out = circles.latched(lines), collections.defaultdict(list)
    for c in circles.circles(lines):
        if circles.near(c):
            spells = [(q['tick'] - circles.SPELL, q['tick']) for q in record.get(c[0], {}).get('stuck', [])] + latches[c[0]]
            at = c[1]
            for a, b in sorted(spells) + [(c[2], c[2])]:
                if min(a, c[2]) > at:
                    out[c[0]].append((at, min(a, c[2]), 1))
                at = max(at, min(b, c[2]))
    return out


def game(folder):
    """The columns and what is left out, in minutes, and the stays, for one seed's folder."""
    result = json.loads((folder / 'eval-result.json').read_text(encoding='utf-8'))
    total, raw = result['ticksRun'], list(C.M.lines(folder))
    tick = C.M.clock(raw, total)
    lines = [(tick(t), x) for t, x in raw]
    row, found, loops = collections.Counter(), [], circle_spans(folder, result['players'])
    missed = [s for s in C.M.read(folder)[1] if s['missed']]
    for name, record in result['players'].items():
        p = C.Player(folder, name, record, lines, total)
        pieces = p.pieces()
        row['official'] += sum(m for _, _, m in pieces)
        mine = [(s['start'], s['end'], s['minutes'] - s['counted']) for s in missed if s['player'] == name]
        row['missed'] += sum(m for _, _, m in mine)
        row['circles'] += sum(b - a for a, b, _ in loops[name]) / 1200
        counted = [(a, b, min(1, m * 1200 / max(1, b - a))) for a, b, m in pieces + mine] + loops[name]
        stays_ = fourth(p.goals, p.deaths, total, counted)
        row['fourth'] += sum(s[1] for s in stays_)
        found += [(name, *s) for s in stays_]
        of = collections.Counter()
        for a, b, _, what in timed(p.goals, p.deaths, total):
            of[what] += (b - a) / 1200
        row['waiting'] += of[WAIT]
        row['hand'] += of[BY_HAND]
    return row, found


def main():
    args = [a for a in sys.argv[1:] if a != '-v']
    if not args:
        raise SystemExit(__doc__)
    seeds = args[1].split(',') if len(args) > 1 else C.SEEDS
    rows, found = {}, []
    for seed in seeds:
        rows[seed], some = game(Path(args[0]) / seed)
        found += [(seed, *s) for s in some]
    whole = lambda r: r['official'] + r['missed'] + r['circles'] + r['fourth']
    print('| Seed | Official | Missed | Circles in neither | Clock not running | Together | *Waiting for daylight* | *By hand, all of it* |')
    print('|---|---|---|---|---|---|---|---|')
    for seed, r in rows.items():
        print(f"| {seed} | {r['official']:.1f} | {r['missed']:.1f} | {r['circles']:.1f} | {r['fourth']:.1f} | **{whole(r):.1f}** | {r['waiting']:.0f} | {r['hand']:.0f} |")
    mean = {k: sum(r[k] for r in rows.values()) / len(rows) for k in ('official', 'missed', 'circles', 'fourth', 'waiting', 'hand')}
    print(f"| **A game** | {mean['official']:.1f} | {mean['missed']:.1f} | {mean['circles']:.1f} | {mean['fourth']:.1f} | **{whole(mean):.1f}** | {mean['waiting']:.0f} | {mean['hand']:.0f} |")
    print(f'\nUnder {BAR} minutes: {sum(whole(r) < BAR for r in rows.values())} of {len(rows)} games.')
    if '-v' in sys.argv:
        for seed, name, at, minutes, what, place in sorted(found, key=lambda s: -s[3]):
            print(f'- {seed} {name}, tick {round(at)}, at {place[0]}, {place[1]}, {place[2]}: {minutes:.1f} min, mostly "{what}"')


if __name__ == '__main__':
    main()
