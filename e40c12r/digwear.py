"""For every long stay with no way to a lit portal: pickaxes made or picked up since the player's last death, each dig down
to the portal and how it ended, and any pickaxe had after. digwear.py <stays.json> <run>"""
import json, re, sys
from pathlib import Path
R = Path(sys.argv[2])
for r in sorted(json.load(open(sys.argv[1])), key=lambda r: -r['minutes']):
    if r['stages'][0][0] != 'End: Nether': continue
    p = r['player']; cur = 0; ev = []
    for l in open(R / r['seed'] / 'console.txt', errors='replace'):
        m = re.search(r'thinking at tick (\d+)|\(tick (\d+), (?:day|night)|asked again at tick (\d+)', l)
        if m: cur = max(cur, int(m[1] or m[2] or m[3]))
        if cur > r['end']: break
        m = re.search(rf'\]: {p} (died at .*|native_craft COMPLETED \[Craft \w+ pickaxe\]|picked up \d+ minecraft:\w+_pickaxe|lesson: learned SPARE_PICKAXE|dig down to the portal: .*)', l)
        if not m: continue
        t = m[1]
        if t.startswith('died'): ev = [(cur, 'DEATH')]
        elif 'pickaxe' in t and ('craft' in t or 'picked' in t): ev.append((cur, 'PICK ' + re.search(r'(\w+)[ _]pickaxe', t)[1]))
        elif 'lesson' in t: ev.append((cur, 'STRANDED'))
        else:
            sides = len(re.findall('cannot break', t))
            ev.append((cur, 'dig ' + ('begun ' + re.search(r'(\d+) below', t)[1] + ' below' if 'begun at' in t and 'not begun' not in t else 'NOT begun' if 'not begun' in t else 'GIVEN UP' if 'given up' in t else re.sub(r'\(dig down.*', '', t.split('portal: ')[1])[:46]) + (' cannot-break x%d' % sides if sides else '')))
    out = []
    for e in ev:
        if out and out[-1][1] == e[1]: continue
        out.append(e)
    picks = [e for e in ev if e[1].startswith('PICK')]; refused = [e[0] for e in ev if 'cannot-break' in e[1]]
    before = [e for e in picks if refused and e[0] <= refused[0]]; after = [e for e in picks if refused and e[0] > refused[0]]
    print(r['seed'], p, r['start'], round(r['minutes']), 'official', round(r['spellMinutes'] + r['latchedMinutes']), '| since death:', len(picks), 'picks; before first cannot-break', len(before), 'after', len(after)); print('     ', ' > '.join('%d %s' % e for e in out)[:620])
