#!/usr/bin/env python3
"""What would count against F-25c4iq, read from finished games' consoles: each walk back to lost armor, and how it ended.

    python3 walks.py [--started N] CONSOLE [CONSOLE ...]        (plain or .gz; N is how many games were started)

A walk begins at "F-25c4iq: WHO sets out from". It ends at the first of: armor picked up (HAD); its place found with nothing there (EMPTY); let go for another reason, told by itself; the
player's death (DIED); set out anew; the console's end. AFTER is a death within 600 ticks of HAD or EMPTY: the walk took the player there, so it is counted with DIED.
Beside the walks stand the wakings after a death with no walk, and how many of each died again within 3,000 ticks of waking. The two aren't alike: a walk needs armor at the death and the Overworld.

Counted against the rule, by its page, from ten walks on: DIED and AFTER together in one walk of five or more; armor had in fewer than half; two deaths going back for one kit; a place found empty
walked to again. A place is the same within 8 blocks. A game with no walk says nothing of the rule: UNVERIFIED, not a pass. Every line printed is to be read in its console.
F-25c4ir, a mob seen by its things with nothing to fight with: each such spell, and what came first after it, armor had, a death, or neither. Against it: a death in one spell of five or more, from
ten on; armor had after fewer than half. By night: each night it was kept in for a hostile it saw, whether the old
rule would have gone out later that night, and what came after. LOST BY IT is such a night with the armor not had before the next death or the end. Against the rule: LOST BY IT in more than one in four
of all its moments, spells by day and nights together, from ten on.
Four numbers stand apart for each rule, each with what it is out of (Engineering, 2027-01-02): deaths that could have had it, those that did, armor had, and deaths again on it or within 600 ticks of
getting there. Could have: for F-25c4iq armor on at the death and woken in the same dimension, by whether a way in was remembered; for F-25c4ir killed by a mob and woken in the same dimension. That
takes in near kits that main fetched too, and things burned with the player, which neither rule goes back for.
Not told apart: armor picked up on the way that is not its own. Ticks of a pickup are the last the console gave before it, so right to some hundred.
"""
import collections
import gzip
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / 'tools' / 'eval'))
import ended  # noqa: E402

OUT = re.compile(r'\]:? (?:\(Kindred\) )?F-25c4iq: (\w+) sets out from (-?\d+), (-?\d+), (-?\d+) for what it dropped at (-?\d+), (-?\d+), (-?\d+), (\d+) off, (.*) \(tick (\d+)\)')
GO = re.compile(r'\]:? (?:\(Kindred\) )?F-25c4iq: (\w+) lets go of what it dropped at .*?-?\d+, -?\d+, -?\d+: (.*) \(tick (\d+)\)')
ARMOR = re.compile(r'(\w+) picked up \d+ minecraft:\w+_(?:helmet|chestplate|leggings|boots)\b')
MOB = re.compile(r'\]:? (?:\(Kindred\) )?F-25c4ir: (\w+) at .* sees an? (\w+) by what it dropped at .*\(tick (\d+)\)')
STAYS = re.compile(r'\]:? (?:\(Kindred\) )?F-25c4ir: (\w+) at .* stays in tonight, its kit at .*: (it saw a hostile|by the old rule it would go now)')
WOKE = re.compile(r'\]:? (?:\(Kindred\) )?F-25c4iq: (\w+) woke at .* \(tick (\d+)\)')
TICK = re.compile(r'\bat tick (\d+)|\(tick (\d+)[),]')
AFTER, AGAIN = 600, 3000
WORN = re.compile(r'\(tick \d+,.*?\barmour (\d+)')
BY_MOB = re.compile(r'\bwas (?:slain|shot|fireballed|blown up|pummeled|impaled|stung|killed) by |\bwhile (?:fighting|trying to escape) |\bto escape ')
DIED = re.compile(r'\b(\w+) died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+),')


def read(name):
    walks, open_, lives, arrived, now, spells, last = [], {}, [], {}, 0, [], {}

    def end(who, how, number, tick=None):
        walk = open_.pop(who, None)
        if walk:
            walk.update(how=how, end=number, ticks=tick and tick - walk['tick'])
            if how in ('HAD', 'EMPTY'):
                arrived[who] = (tick, walk)

    with gzip.open(name, 'rt', errors='replace') if name.endswith('.gz') else open(name, errors='replace') as lines:
        for number, line in enumerate(lines, 1):
            if m := TICK.search(line):
                now = int(m[1] or m[2])
            if (m := ARMOR.search(line)) or (m := DIED.search(line)):
                for spell in spells:
                    if spell['who'] == m[1] and not ARMOR.search(line) and spell['then'] == 'armor had' and int(m[6]) - spell['had'] <= AFTER:
                        spell['after'] = True
                    if spell['who'] == m[1] and spell['then'] is None:
                        spell['had'] = now
                        spell['then'] = 'armor had' if ARMOR.search(line) else 'DIED'
                        spell['end'] = number
            if (m := MOB.search(line)) or (m := STAYS.search(line)):
                for life in reversed(lives):
                    if life['who'] == m[1]:
                        life['spell'] = True
                        break
            if m := MOB.search(line):
                spells.append({'who': m[1], 'mob': m[2], 'line': number, 'then': None, 'end': None})
            if m := STAYS.search(line):
                if m[2].startswith('it saw'):
                    spells.append({'who': m[1], 'mob': 'NIGHT', 'line': number, 'then': None, 'end': None, 'go': False})
                else:
                    for spell in reversed(spells):
                        if spell['who'] == m[1] and spell['mob'] == 'NIGHT':
                            spell['go'] = True
                            break
            if m := WOKE.search(line):
                way = None if 'in another dimension' in line else 'sky' if 'died under the open sky' in line else 'known' if 'its own way in there' in line else 'none'
                armour, mob = last.pop(m[1], (0, False))
                lives.append({'who': m[1], 'tick': int(m[2]), 'walk': False, 'again': False, 'way': way, 'armour': armour, 'mob': mob, 'spell': False})
            elif m := OUT.search(line):
                for life in reversed(lives):
                    if life['who'] == m[1]:
                        life['walk'] = True
                        break
                end(m[1], 'CUT: set out anew', number)
                walk = {'who': m[1], 'to': tuple(map(int, m.group(5, 6, 7))), 'off': int(m[8]), 'way': m[9], 'tick': int(m[10]), 'line': number, 'how': "the console's end", 'end': None, 'ticks': None}
                open_[m[1]] = walk
                walks.append(walk)
            elif m := DIED.search(line):
                worn = WORN.search(line)
                last[m[1]] = (int(worn[1]) if worn else 0, bool(BY_MOB.search(m[5])))
                for life in reversed(lives):
                    if life['who'] == m[1]:
                        life['again'] = int(m[6]) - life['tick'] <= AGAIN
                        break
                tick, walk = arrived.pop(m[1], (None, None))
                if walk and m[1] not in open_ and int(m[6]) - tick <= AFTER:
                    walk['after'] = f'{int(m[6]) - tick} ticks after, line {number}: {m[5][:80]}'
                end(m[1], 'DIED: ' + m[5][:80], number, int(m[6]))
            elif m := GO.search(line):
                # Said as it dies, before the line of its death.
                end(m[1], 'EMPTY' if 'nothing more of it lies there' in m[2] else ('DIED: ' if 'died a second time' in m[2] else 'LET GO: ') + m[2], number, int(m[3]))
            elif m := ARMOR.search(line):
                end(m[1], 'HAD', number, now)
    return walks, lives, spells


def near(a, b):
    return sum((x - y) ** 2 for x, y in zip(a, b)) <= 64


def main(names):
    every, every_life, every_spell, met = [], [], [], 0
    for name in names:
        walks, lives, spells = read(name)
        every_spell += spells
        every_life += lives
        met += bool(walks)
        print(f'{name}: {len(walks)} walks')
        for w in walks:
            print(f"  {w['who']}, line {w['line']} to {w['end']}: {w['off']} off, {w['way']}; {w['how']}" + (f", {w['ticks']} ticks on" if w['ticks'] is not None else '') + (f"; DIED AFTER IT, {w['after']}" if 'after' in w else ''))
            same = [o for o in walks if o is not w and o['who'] == w['who'] and o['line'] < w['line'] and near(o['to'], w['to'])]
            if any(o['how'] == 'EMPTY' for o in same):
                print('    AGAINST: walked again to a place found empty')
            if w['how'].startswith('DIED') and any(o['how'].startswith('DIED') for o in same):
                print('    AGAINST: a second death going back for one kit')
        for x in spells:
            print(f"  F-25c4ir {x['who']}, line {x['line']} to {x['end']}: " + (f"kept in for the night{', the old rule would have gone out later' if x['go'] else ''}" if x['mob'] == 'NIGHT' else f"a {x['mob']} by its things") + f"; then {x['then'] or 'neither'}")
        every += walks
    for walk, what in ((True, 'with a walk'), (False, 'with none')):
        some = [life for life in every_life if life['walk'] == walk]
        print(f"wakings after a death {what}: {len(some)}; dead again within {AGAIN} ticks: {sum(life['again'] for life in some)}")
    could = [life for life in every_life if life['armour'] and life['way']]
    had = sum(w['how'] == 'HAD' for w in every)
    again = sum(w['how'].startswith('DIED') or 'after' in w for w in every)
    of = lambda n, d: f'{n} of {d}' + (f' ({100 * n / d:.0f}%)' if d else '')
    print(f"F-25c4iq, FOUR NUMBERS: could have walked {of(len(could), len(every_life))} wakings (a way remembered {sum(x['way'] == 'known' for x in could)}, dead under the open sky "
          f"{sum(x['way'] == 'sky' for x in could)}, no way known {sum(x['way'] == 'none' for x in could)}); set out {of(sum(x['walk'] for x in could), len(could))}; "
          f"armor had {of(had, len(every))} walks; dead again on it or within {AFTER} ticks {of(again, len(every))} walks")
    by_mob = [life for life in every_life if life['mob'] and life['way']]
    print(f"F-25c4ir, FOUR NUMBERS: killed by a mob {of(len(by_mob), len(every_life))} wakings; kept off by what it saw {of(sum(x['spell'] for x in by_mob), len(by_mob))}; "
          f"armor had after {of(sum(x['then'] == 'armor had' for x in every_spell), len(every_spell))} times kept off; dead before that, or within {AFTER} ticks of it {of(sum(x['then'] == 'DIED' or 'after' in x for x in every_spell), len(every_spell))}")
    nights = [x for x in every_spell if x['mob'] == 'NIGHT']
    lost = sum(x['go'] and x['then'] != 'armor had' for x in nights)
    print(f"F-25c4ir by night: kept in {len(nights)} nights, the old rule would have gone out in {sum(x['go'] for x in nights)}, LOST BY IT {lost} of its {len(every_spell)} moments (against it: more than one in four, from ten on)")
    every_spell = [x for x in every_spell if x['mob'] != 'NIGHT']
    then = collections.Counter(x['then'] or 'neither' for x in every_spell)
    print(f'F-25c4ir: {len(every_spell)} spells, ' + ', '.join(f'{v} {k}' for k, v in sorted(then.items())) if every_spell else f'F-25c4ir: UNVERIFIED, no such spell in {len(names)} games')
    if not every:
        print(f'F-25c4iq: UNVERIFIED, no walk in {len(names)} games')
        return
    ends = collections.Counter(w['how'].split(',')[0] if w['how'].startswith('LET GO') else w['how'].split(':')[0] for w in every)
    ends = collections.Counter({re.sub(r'-?\d+', 'N', k) if k.startswith('LET GO') else k: 0 for k in ends}) + collections.Counter(re.sub(r'-?\d+', 'N', k) for k in ends.elements())
    after = sum('after' in w for w in every)
    print(f"F-25c4iq: met in {met} of {len(names)} games, {len(every)} walks")
    for k, v in sorted(ends.items()):
        print(f'  {v} {k}')
    print(f"  died on the walk {ends['DIED']}, within {AFTER} ticks of getting there {after}: {ends['DIED'] + after} of {len(every)} (against it: one in five or more, from ten walks on)")
    print(f"  armor had {ends['HAD']} of {len(every)} (against it: fewer than half); there and nothing left {ends['EMPTY']}")


if __name__ == '__main__':
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    names, number = ended.started(sys.argv[1:])
    ends = {}
    for name in names:
        with gzip.open(name, 'rt', errors='replace') if name.endswith('.gz') else open(name, errors='replace') as lines:
            ends[name] = ended.why_not(lines)
    print(*ended.told(ends, number), sep='\n')
    main(names)
