"""Every Overworld -> Nether crossing (the lead's census, 2026-12-22): food, saturation and edible items held (the
crossing line itself, F-25c6j), health (the player's last logged health before it, with its age: fight lines, the hurt
spell's lines, a death; not logged at the crossing), whether a hurt spell was open (F-25c6i3's "badly hurt" line seen
and its "out of its hurt spell" not yet), the crossing hold's last line before it (F-25c6j1), and whether a day look was
spent since the player's last crossing (F-25c4ea's "its one look for animals ended at ..., none found"). FLAG: fewer than
3 edible items held and no day look spent. Usage: crossings.py <run> <seeds>"""
import re, sys
from pathlib import Path
from datetime import datetime
run, seeds = Path(sys.argv[1]), sys.argv[2].split(',')
T = lambda s: datetime.strptime(s, '%H:%M:%S')
CROSS = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) steps through the portal from overworld: food (\d+), saturation ([0-9.]+), food held (.*?) \(F-25c6j\)')
HEALTH = [re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) fight (?:starts with \w+|ends \w+): health ([0-9.]+)'),
          re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: F-25c6i3: (\w+) badly hurt \(([0-9.]+) health\)'),
          re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: F-25c6i3: (\w+) out of its hurt spell \(([0-9.]+) health\)')]
HURT_ON = re.compile(r'\]: F-25c6i3: (\w+) badly hurt')
HURT_OFF = re.compile(r'\]: F-25c6i3: (\w+) out of its hurt spell')
DIED = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) died at ')
HOLD = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) crossing held: (.*)')
FLOOR = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) (food floor: .*)')
# Day or night near a crossing (the world time is not logged; sleep skips nights, so ticks cannot give it): the nearest
# line within 30 s before it, any player's, that states it.
NIGHT = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (.*(?:not offered \(night\)|died at .*?, night,|for the night).*)')
DAY = re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (.*(?:food floor: \d+ of 3 edible, before going|died at .*?, day,).*)')
LOOK = re.compile(r'\]: (\w+) food floor: (?:its one look for animals ended at .*?none found; on with (going through)|\d+ of 3 edible, (before going through); nothing: its one look spent)')
def edible(held):
    if held.strip() == 'none': return 0
    return sum(int(m) for m in re.findall(r'(\d+) [a-z]', held))
rows = []
for s in seeds:
    health, hurt, hold, looked, last_cross, floor, light, lastdeath = {}, {}, {}, {}, {}, {}, None, {}
    for line in open(run / s / 'console.txt', errors='replace'):
        for pat in HEALTH:
            m = pat.search(line)
            if m: health[m.group(2)] = (m.group(1), float(m.group(3)))
        m = DIED.search(line)
        if m: health[m.group(2)] = (m.group(1), 20.0, 'respawned at full health after a death at'); hurt[m.group(2)] = False; lastdeath[m.group(2)] = m.group(1)
        m = HURT_ON.search(line)
        if m: hurt[m.group(1)] = True
        m = HURT_OFF.search(line)
        if m: hurt[m.group(1)] = False
        m = HOLD.search(line)
        if m: hold[m.group(2)] = (m.group(1), m.group(3).strip())
        m = FLOOR.search(line)
        if m: floor[m.group(2)] = (m.group(1), m.group(3).strip())
        m = NIGHT.search(line)
        if m: light = (m.group(1), 'night', m.group(2)[:90])
        else:
            m = DAY.search(line)
            if m: light = (m.group(1), 'day', m.group(2)[:90])
        m = LOOK.search(line)
        if m: looked[m.group(1)] = 'going through' + ('' if m.group(2) else ', its one look spent')
        m = CROSS.search(line)
        if m:
            t, who, food, sat, held = m.groups()
            n = edible(held); h = health.get(who); hd = hold.get(who)
            age = (f'{h[2]} ' if h and len(h) > 2 else '') + (f'{int((T(t) - T(h[0])).total_seconds())} s before' if h else '')
            look = looked.pop(who, None)
            flag = n < 3 and look is None
            k = last_cross.get(who, 0) + 1; last_cross[who] = k
            ld = lastdeath.get(who)
            since = ('first' if k == 1 else 're-crossing') + (f", {int((T(t) - T(ld)).total_seconds())} s after its last death" if ld else ', no death before it')
            fl = floor.get(who)
            lt = f"{light[1]} ({int((T(t) - T(light[0])).total_seconds())} s before: {light[2]})" if light and 0 <= (T(t) - T(light[0])).total_seconds() <= 30 else 'not logged within 30 s'
            rows.append((s, who, f'{k} ({since})', t, food, sat, held, str(n), f'{h[1]:.1f} ({age})' if h else 'not logged',
                         'yes' if hurt.get(who) else 'no', (hd[0] + ' ' + hd[1][:70]) if hd else 'none',
                         'yes (' + look + ')' if look else 'no', (f'{fl[0]} "{fl[1][:110]}"' if fl else 'none logged'), lt, 'FLAG' if flag else ''))
            hold.pop(who, None)
print('| Seed | Player | Crossing | Wall time | Food | Saturation | Edible held | Edible n | Last health logged | Hurt spell open | Crossing hold, last line | Day look spent | Last food-floor line | Day or night | Flag |')
print('|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|')
for r in rows: print('| ' + ' | '.join(r) + ' |')
print(); print(f"crossings {len(rows)}; under 3 edible {sum(int(r[7]) < 3 for r in rows)}; FLAG (under 3 edible, no day look) {sum(r[14] == 'FLAG' for r in rows)}; hurt spell open {sum(r[9] == 'yes' for r in rows)}")
