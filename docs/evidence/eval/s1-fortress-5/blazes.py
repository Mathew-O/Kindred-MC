"""Who was killed by a blaze in a stage batch's runs, every player's first life, from the consoles alone (the lead's rule, 2026-12-26).
blazes.py STAGE RUNS [-v]      STAGE: the kept worlds' run, for who saw the fortress. RUNS: folders <world>-r<n> with a console.txt.
A blaze's death is one of:
  named   the death line names a blaze ("fireballed by Blaze", "in lava to escape Blaze")
  fire    fire with no foe named, the last "hurt fast" line naming a small fireball
  thrown  lava, the death line silent, within 100 ticks of the last sign of a small fireball's hit, and no task of its own done in between;
          or one "hurt fast" line, a window of a few dozen ticks, that names both the small fireball and the lava.
          The sign: a "hurt fast" line that names it, or a hazard line "alight (fire ticks 80 to 100)": a small fireball lights for 100 ticks, fire and lava for longer.
Ticks are the console's own ("asked again at tick", 20 or so apart), so an age is right to about 20.
A shot that a shield stops is not said in the console: a player thrown so, with no other wound, is missed."""
import re
import sys
from collections import Counter
from pathlib import Path

WORLDS = '848677377', '101', '1530142077', '31102026'
NAMES = 'Kindred|Sol|Echo'
WITHIN = 100


def lives(console):
    """{player: (kind or None, tick, death's words, age of the last sign)} for each player's first death."""
    out, tick, sign, hurt, both = {}, 0, {}, {}, set()
    for line in open(console, errors='replace'):
        m = re.search(r'asked again at tick (\d+)', line)
        if m:
            tick = int(m[1])
            continue
        m = re.search(r'\]: (%s) (.*)' % NAMES, line)
        if not m or m[1] in out:
            continue
        who, said = m.groups()
        fire = re.search(r'alight \(fire ticks (\d+)\)', said)
        if said.startswith('hurt fast'):
            hurt[who] = said
            if 'small_fireball' in said and 'lava' in said:
                both.add(who)
        if said.startswith('hurt fast') and 'small_fireball' in said or fire and 80 <= int(fire[1]) <= 100:
            sign[who] = tick
        elif re.match(r'native_\w+ COMPLETED', said):
            sign.pop(who, None)
            both.discard(who)
        m = re.match(r'died at [^:]*: \w+ (.*?) \(tick (\d+)', said)
        if m:
            words, at = m[1], int(m[2])
            age = at - sign[who] if who in sign else None
            near = age is not None and age <= WITHIN or who in both
            kind = 'named' if 'Blaze' in words else 'fire' if re.search('burn|flames|fire', words) and 'small_fireball' in hurt.get(who, '') else 'thrown' if 'lava' in words and near else None
            out[who] = kind, at, words, age, 'lava' in words and near
    return out


def saw(stage):
    out = {}
    for w in WORLDS:
        for line in open(next(Path(stage).glob('**/%s/console.txt' % w)), errors='replace'):
            m = re.search(r'\]: (\w+) sees a fortress at', line)
            if m:
                out[w] = m[1]
                break
    return out


def main():
    seer, runs = saw(sys.argv[1]), {}
    for f in sorted(Path(sys.argv[2]).glob('**/*-r[0-9]*/console.txt')):
        runs[f.parent.name] = lives(f)
    world = lambda k: k.rsplit('-r', 1)[0]
    row = lambda f: ', '.join('%d' % sum(f(k, r) for k, r in runs.items() if world(k) == w) for w in WORLDS) + ' | all %d' % sum(f(k, r) for k, r in runs.items())
    dead = lambda r, p: bool(p in r and r[p][0])
    print('%d runs; by world %s' % (len(runs), ', '.join(WORLDS)))
    print('the player who saw the fortress, killed by a blaze:', row(lambda k, r: dead(r, seer[world(k)])))
    print('players killed by a blaze, of three a run:        ', row(lambda k, r: sum(dead(r, p) for p in r)))
    print('of them thrown into lava by a shot, named or not:  ', row(lambda k, r: sum(bool(v[4]) for v in r.values())))
    print('kinds', dict(Counter(v[0] for r in runs.values() for v in r.values() if v[0])))
    if '-v' in sys.argv:
        for k, r in runs.items():
            for p, v in r.items():
                if 'lava' in v[2]:
                    print(k, p, *v)


if __name__ == '__main__':
    main()
