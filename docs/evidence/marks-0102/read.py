#!/usr/bin/env python3
"""What would count against two merged repairs, read from finished games' consoles.

In plain terms: F-25c4ig lets a player cut a vine it stands in; it must not fall from that. F-25c4ea5 lets a player held at its
portal for food climb by night; it must not die on that climb. This lists every such fall, hold and death, for a person to read.

    python3 read.py [--marked] [--started N] CONSOLE [CONSOLE ...]        (plain or .gz)

Met and gone wrong are told apart for each repair, by the rule agreed with Intelligence on 2027-01-02, before any game with them was read:
- F-25c4ig is met when a player brushes off the climbable plant its feet are in, told by the "F-25c4go: ... brushes the" line, which is said
  once a spell, so spells are counted and not cuts. Such a plant at its head alone can be either rule's: F-25c4go cut one in e40c22 (505,
  18:42:08), before F-25c4ig was written. Those are told apart, to be read. The line's other plants are F-25c4go's own.
  From the build that ends the line with "(F-25c4ig: it stands in a vine itself)" that ending alone decides: give --marked for its games, as
  a console with no such ending can't say whether its build had it.
- A dig refused for such a plant is F-25c4ig's moment too, but not helped. One or two before the cut are ordinary; over 1,200 ticks is a fault.
- F-25c4ea5 is met when a player climbs by night while held for food. "Asked by night for a way up and found none" is listed to be read: it is
  F-25c4ea5's only if the player was then held at its portal for food, as the climb for logs says the same. It is not added to "met".
- A fall is looked for after every plant cut, whichever rule cut it: after a climbable one it is put to F-25c4ig, else to F-25c4go.
A game that never met a repair says nothing of it, and a repair no game met is unverified, which is not a pass. F-25c4ea5 is silent where it
gives nothing by design (too near the sky, no sky known, in tonight's shelter), so "met in 0" doesn't say that nobody was held for food by night.
"Met, nothing to read" says only that none of the faults listed here was seen.

It judges nothing and compares with no earlier batch: those had three players a game. Each line it prints is to be read in its console.
Ticks are the last the console gave before a line, as most lines carry none: a span is right to some hundred ticks.
"""
import gzip
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'tools' / 'eval'))
import ended  # noqa: E402

CLIMBABLE = re.compile(r'(?:cave |weeping |twisting )?vines?(?: plant)?')
SPELL = re.compile(r'F-25c4go: (\w+) at (-?\d+), (-?\d+), (-?\d+) brushes the ([a-z ]+) off at (-?\d+), (-?\d+), (-?\d+) first')
MARK = re.compile(r'\(F-25c4ig: [^()]*\)\s*$')
ASKED = re.compile(r'(\w+) asked by night for a way up from .* and found none')
BRUSHED = re.compile(r'(\w+) native_break COMPLETED \[.*: brush off the ([a-z ]+) at (-?\d+), (-?\d+), (-?\d+)')
REFUSED = re.compile(r'(\w+) native_break (?:refused|BLOCKED): .*out of sight from (-?\d+), (-?\d+), (-?\d+): the line to its middle meets '
                     r'Block\{minecraft:(\w+)\}\S* at (-?\d+), (-?\d+), (-?\d+)')
FALL = re.compile(r'(\w+) hurt fast: .*\bby [^;]*\bfall [\d.]+;')
DIED = re.compile(r'(\w+) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+),')
CLIMB = re.compile(r'F-25c4ea5: (\w+) held for food climbs on by night from .*\(tick (\d+)\)')
TICK = re.compile(r'\bat tick (\d+)|\(tick (\d+)[),]')
FELL = re.compile(r'hit the ground too hard|fell |doomed to fall|was impaled')
# A refused dig is asked for again only after about 1,200 ticks, so refusals up to GAP apart are one hold.
AFTER_CUT, HELD, GAP, NIGHT = 200, 1200, 4000, 12000


def own(feet, cell):
    """Whether a block is in one of the two cells of a player whose feet are there."""
    return cell[0] == feet[0] and cell[2] == feet[2] and cell[1] - feet[1] in (0, 1)


def console(name):
    return gzip.open(name, 'rt', errors='replace') if name.endswith('.gz') else open(name, errors='replace')


def read(name, marked=False):
    tick, n, holds, found, last_cut, climbing = 0, dict.fromkeys(('ig', 'either', 'go', 'refused', 'climbs', 'asked'), 0), {}, [], {}, {}
    with console(name) as lines:
        for number, line in enumerate(lines, 1):
            at = TICK.search(line)
            if at:
                tick = int(at[1] or at[2])
            if m := SPELL.search(line):
                feet, cell = tuple(map(int, m.group(2, 3, 4))), tuple(map(int, m.group(6, 7, 8)))
                rule = 'ig' if MARK.search(line) else 'go' if marked or not CLIMBABLE.fullmatch(m[5]) or not own(feet, cell) else 'ig' if cell == feet else 'either'
                n[rule] += 1
                if rule == 'either':
                    found.append(f'  climbable plant at its head cut, read whose (F-25c4ig if its feet were in one too): {m[1]}, line {number}')
            if m := BRUSHED.search(line):
                last_cut[m[1]] = (tick, number, m[2])
            if m := CLIMB.search(line):
                n['climbs'] += 1
                climbing[m[1]] = (int(m[2]), number)
            if m := ASKED.search(line):
                n['asked'] += 1
                found.append(f'  asked, no way found, read whose (F-25c4ea5 if held for food at its portal): {m[1]}, line {number}')
            m = DIED.search(line)
            fell = FALL.search(line)
            who = m[1] if m else fell[1] if fell else None
            if who and (fell or FELL.search(m[5])) and who in last_cut and tick - last_cut[who][0] <= AFTER_CUT:
                rule = 'F-25c4ig' if CLIMBABLE.fullmatch(last_cut[who][2]) else 'F-25c4go'
                found.append(f'  {rule} FALL after a cut: {who}, line {number}, {tick - last_cut[who][0]} ticks after the {last_cut[who][2]} of line {last_cut[who][1]}')
            if m and who in climbing:
                since = int(m[6]) - climbing.pop(who)[0]
                if since <= NIGHT:
                    found.append(f'  F-25c4ea5 DEATH within a night of such a climb: {who}, line {number}, {since} ticks on: {m[5][:90]}')
            if m := REFUSED.search(line):
                feet, plant = tuple(map(int, m.group(2, 3, 4))), m[5].replace('_', ' ')
                if own(feet, tuple(map(int, m.group(6, 7, 8)))) and CLIMBABLE.fullmatch(plant):
                    n['refused'] += 1
                    hold = holds.get(m[1])
                    if hold is None or hold['feet'] != feet or tick - hold['to'] > GAP:
                        hold = holds[m[1]] = {'feet': feet, 'from': tick, 'to': tick, 'line': number, 'told': False}
                    hold['to'] = tick
                    if tick - hold['from'] > HELD and not hold['told']:
                        hold['told'] = True
                        found.append(f"  F-25c4ig HOLD over {HELD} ticks: {m[1]} at {feet}, its digs refused for the {plant} in its own cells, from line {hold['line']}")
    print(f"{name}: F-25c4ig spells {n['ig']}, either rule's {n['either']}, digs refused for such a plant {n['refused']}, F-25c4go spells {n['go']}, climbs for food by night "
          f"{n['climbs']}, asked and found none {n['asked']}")
    print(*found, sep='\n', end='\n' if found else '')
    wrong = {r: sum(f.startswith('  ' + r) for f in found) for r in ('F-25c4ig', 'F-25c4go', 'F-25c4ea5')}
    return {'F-25c4ig': (n['ig'], (n['refused'], n['either']), wrong['F-25c4ig']), 'F-25c4go': (n['go'], (), wrong['F-25c4go']), 'F-25c4ea5': (n['climbs'], (n['asked'],), wrong['F-25c4ea5'])}


def told(games):
    """One line a repair: how many games met it and how often; apart from that, its moment met without help; and what there is to read."""
    for repair, beside in (('F-25c4ig', ('digs refused', "either rule's, read whose")), ('F-25c4go', ()), ('F-25c4ea5', ('asked and found none, read whose',))):
        rows = [g[repair] for g in games]
        met = sum(r[0] > 0 for r in rows)
        yield (f'{repair}: ' + (f'met in {met} of {len(games)} games, {sum(r[0] for r in rows)} times' if met else f'UNVERIFIED, met in 0 of {len(games)} games')
               + ''.join(f'; {what}: {sum(r[1][i] for r in rows)}, in {sum(r[1][i] > 0 for r in rows)} games' for i, what in enumerate(beside))
               + f'; faults to read: {sum(r[2] for r in rows)}, in {sum(r[2] > 0 for r in rows)} games')


if __name__ == '__main__':
    names, number = ended.started(a for a in sys.argv[1:] if a != '--marked')
    if not names:
        sys.exit(__doc__)
    ends = {}
    for name in names:
        with console(name) as lines:
            ends[name] = ended.why_not(lines)
    print(*ended.told(ends, number), sep='\n')
    print(*told([read(name, '--marked' in sys.argv[1:]) for name in names]), sep='\n')
