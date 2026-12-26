"""Every stuck minute of a batch by what held the player, by rule alone: no seed, player or tick is named here.
causes.py <run folder> [seeds,comma] [-v]. The run folder has one folder a seed: console.txt, eval-result.json, replays/.
- What is counted: the official minutes (3 a spell, and the latched ticks) and tools/eval/missed_stuck.py's missed stays. The total is that script's.
- A spell is the 3,600 ticks before its tick. Latched time has no line of its own: it is laid from each "leg made no headway" to that player's next
  such line, death or crossing, at most 3,600 ticks where no "still without headway" line follows, and scaled so that each player's sum is
  its record's. So the minutes are exact by player, and only their split between that player's stalls is read.
- Each piece of 3,600 ticks or less gets the first rule in CAUSE that holds."""
import json
import re
import sys
from bisect import bisect_left, bisect_right
from collections import Counter, defaultdict
from pathlib import Path

for up in Path(__file__).resolve().parents:
    if (up / 'tools/eval/missed_stuck.py').exists():
        sys.path.insert(0, str(up / 'tools/eval'))
        break
import missed_stuck as M  # noqa: E402

SEEDS = '101 202 20261030 303 31102026 404 505 606 707 8675309'.split()
WATER = re.compile(r'out of the water|deep water')
PORTAL = re.compile(r'the walk to the portal, (-?\d+), (-?\d+), (-?\d+)|the portal at (-?\d+), (-?\d+), (-?\d+)')
GOT = re.compile(r'native_craft COMPLETED \[Craft \w+ pickaxe\]|picked up \d+ minecraft:\w+_pickaxe')


class Player:
    """One player's lines with their ticks, and what they say of its place, its pickaxe and its portal."""
    def __init__(self, folder, name, record, dated, total):
        self.name, self.record, self.total = name, record, total
        self.lines = [(t, x) for t, x in dated if re.search(rf'\b{name}\b', x)]
        self.at = [t for t, _ in self.lines]
        self.goals = []
        for t, x in self.lines:
            m = M.GOAL.match(x)
            if m and m[1] == name:
                self.goals.append((t, (int(m[2]), int(m[3]), int(m[4])), re.sub(r' \(tried elsewhere[^)]*\)', '', m[5])))
        self.goal_at = [g[0] for g in self.goals]
        self.portals, self.liquid, self.deaths, self.pick, self.crossed = [], [], [], [(0, False)], []
        for t, x in self.lines:
            m = PORTAL.search(x)
            if m:
                self.portals.append((t, tuple(int(v) for v in m.groups() if v is not None)))
            if 'dig down' in x and 'liquid' in x:
                self.liquid.append(t)
            if x.startswith(name + ' died at '):
                self.deaths.append(t)
                self.pick.append((t, False))
            elif x.startswith(name + ' steps through the portal'):
                self.crossed.append(t)
            elif GOT.search(x):
                self.pick.append((t, True))
            elif 'lesson: learned SPARE_PICKAXE' in x or (' goal at ' in x and 'by hand' in x):
                self.pick.append((t, False))
        self.packs, self.waters = [], []
        for p in (folder / 'replays').glob('*/%s-*/replay.json' % name):
            j = json.loads(p.read_text(encoding='utf-8'))
            self.packs.append((j['tick'], any('pickaxe' in i['stack']['id'] for i in j['inventory'])))
            self.waters.append((j['tick'], any(i['stack']['id'] == 'minecraft:water_bucket' for i in j['inventory'])))

    def ever_pick(self, t):
        """Whether it has had a pickaxe since its start or last death, broken since or not."""
        born = max([d for d in self.deaths if d <= t], default=0)
        return any(has and born <= at <= t for at, has in self.pick)

    def bucket(self, t):
        """A water bucket in its bag by the recording nearest to t in the same life, within 6,000 ticks; None when there is none."""
        cuts = [d for d in self.deaths]
        near = [(abs(at - t), has) for at, has in self.waters if abs(at - t) <= 6000 and not any(min(at, t) < d <= max(at, t) for d in cuts)]
        return min(near)[1] if near else None

    def pick_state(self, t):
        return self.pick[bisect_right([p[0] for p in self.pick], t) - 1][1]

    def has_pick(self, t):
        near = [has for tick, has in self.packs if 0 <= tick - t <= 400]
        return near[0] if near else self.pick_state(t)

    def pieces(self):
        """(start, end, minutes) of everything counted as stuck officially."""
        out = [(s['tick'] - M.SPELL, s['tick'], 3.0) for s in self.record['stuck']]
        latched = self.record.get('legLatchedTicks', 0)
        starts = [t for t, x in self.lines if ' leg made no headway: ' in x]
        still = [t for t, x in self.lines if ' leg still without headway ' in x]
        spans = []
        for i, t in enumerate(starts):
            end = min([x for x in starts[i + 1:i + 2] + self.deaths + self.crossed + [self.total] if x > t], default=t)
            if not any(t < x <= end for x in still):
                end = min(end, t + M.SPELL)
            spans.append((t, end))
        room = sum(b - a for a, b in spans)
        if latched and room:
            for a, b in spans:
                n = max(1, round((b - a) / M.SPELL))
                for i in range(n):
                    x, y = a + (b - a) * i / n, a + (b - a) * (i + 1) / n
                    out.append((x, y, (y - x) * latched / room / 1200))
        elif latched:
            out.append((0, 0, latched / 1200))
        return out


class Piece:
    """What a player's lines say of one stretch of ticks."""
    def __init__(self, p, a, b):
        self.p, self.a, self.b = p, a, b
        self.lines = [x for _, x in p.lines[bisect_left(p.at, a):bisect_right(p.at, b)]]
        i, self.time, self.count = max(0, bisect_right(p.goal_at, a) - 1), Counter(), Counter()
        ys = []
        while i < len(p.goals) and p.goals[i][0] < b:
            until = p.goals[i + 1][0] if i + 1 < len(p.goals) else b
            spent = max(0, min(b, until) - max(a, p.goals[i][0]))
            self.time[p.goals[i][2]] += spent
            self.count[p.goals[i][2]] += 1
            ys.append(p.goals[i][1])
            i += 1
        self.all = max(1, sum(self.time.values()))
        self.place = ys[-1] if ys else (0, 64, 0)
        self.stage = Counter()
        for g, t in self.time.items():
            self.stage[re.match(r'(End: [^:]+|[^:]+)', g)[1]] += t + 1
        self.stage = self.stage.most_common(1)[0][0] if self.stage else ''
        portal = min(p.portals, key=lambda x: abs(x[0] - b), default=None)
        self.across = self.over = None
        if portal:
            self.across = ((portal[1][0] - self.place[0]) ** 2 + (portal[1][2] - self.place[2]) ** 2) ** .5
            self.over = self.place[1] - portal[1][1]
        self.pick = p.has_pick(b)
        born = max([d for d in p.deaths if d <= b], default=0)
        self.liquid = any(born < t <= b + 2400 for t in p.liquid)

    def share(self, pattern):
        return sum(t for g, t in self.time.items() if re.search(pattern, g)) / self.all

    def said(self, pattern):
        return sum(1 for x in self.lines if re.search(pattern, x))

    def begun(self, pattern):
        return sum(n for g, n in self.count.items() if re.search(pattern, g))


IDLE, HOME, OVER = 'waiting for a feasible step', 'Back through the portal for food', 16
UP = r'by hand|Climb toward the surface|Climb to find another way|Head back up'
NETHER_WALK = lambda s: s.stage == 'End: Nether' and s.across is not None
CAUSE = [
    ('deep water', lambda s: s.share(WATER) >= .3 or (s.said(r'Route to .* is blocked') >= 5 and s.said('stuck count') >= 20)),
    ('home refused', lambda s: s.share(HOME) >= .5 or (s.begun(HOME) >= 5 and s.share(IDLE) >= .48)),
    ('hoglin', lambda s: s.share(r"hoglin's reach") >= .5 or s.share(r'Keep behind cover from blaze') >= .5),
    ('gravel', lambda s: s.said(r'BLOCKED: No walkable route .*\[Climb to find another way: to the wall\]') >= 50),
    ('way in', lambda s: NETHER_WALK(s) and s.over <= 4 and s.across <= 12),
    ('flooded cave', lambda s: NETHER_WALK(s) and s.across <= OVER and (s.liquid or s.said('climb: to the wall from .* refused') >= 20)),
    ('bare over portal', lambda s: NETHER_WALK(s) and s.across <= OVER and not s.pick),
    ('no pickaxe below', lambda s: NETHER_WALK(s) and not s.pick and (s.place[1] < 60 or s.share(UP) >= .1)),
    ('no pickaxe above', lambda s: NETHER_WALK(s) and not s.pick),
    ('walk', NETHER_WALK),
    ('idle by the fortress', lambda s: s.stage in ('End: Fortress', 'End: Blaze rods') and s.share(IDLE) >= .48),
    ('fortress, others', lambda s: s.stage in ('End: Fortress', 'End: Blaze rods')),
    ('prepare, no step', lambda s: s.stage == 'End: Prepare' and s.share(IDLE) >= .48),
    ('prepare, others', lambda s: s.stage == 'End: Prepare'),
    ('others', lambda s: True),
]


def read(folder):
    """[(cause, player, start, end, minutes, what)] for one seed's folder."""
    folder = Path(folder)
    result = json.loads((folder / 'eval-result.json').read_text(encoding='utf-8'))
    total, raw = result['ticksRun'], list(M.lines(folder))
    tick, out = M.clock(raw, total), []
    dated = [(tick(t), x) for t, x in raw]
    players = {n: Player(folder, n, r, dated, total) for n, r in result['players'].items()}
    todo = [(p, a, b, m) for p in players.values() for a, b, m in p.pieces()]
    for s in M.read(folder)[1]:
        if s['missed']:
            todo.append((players[s['player']], s['start'], s['end'], s['minutes'] - s['counted']))
    for p, a, b, m in todo:
        piece = Piece(p, a, b)
        cause = next(name for name, holds in CAUSE if holds(piece))
        out.append((cause, p.name, round(a), round(b), m, '%s | pick %s across %s over %s liquid %s | %s' % (piece.place, piece.pick,
                    None if piece.across is None else round(piece.across), piece.over, piece.liquid, (piece.time.most_common(1) or [('', 0)])[0][0][:80])))
    return out


def main():
    args = [a for a in sys.argv[1:] if a != '-v']
    run, seeds = Path(args[0]), args[1].split(',') if len(args) > 1 else SEEDS
    by, who, rows = Counter(), defaultdict(Counter), []
    for seed in seeds:
        for r in read(run / seed):
            by[r[0]] += r[4]
            who[r[0]][seed + ' ' + r[1]] += r[4]
            rows.append((seed, *r))
    print('total %.1f' % sum(by.values()))
    for cause, m in by.most_common():
        print('%7.1f  %-22s %s' % (m, cause, ', '.join('%s %.0f' % (k, v) for k, v in who[cause].most_common(9))))
    if '-v' in sys.argv:
        for r in sorted(rows, key=lambda r: (r[1], r[0], r[2], r[3])):
            print('%s | %s %s | %d to %d | %.1f | %s' % (r[1], r[0], r[2], r[3], r[4], r[5], r[6]))


if __name__ == '__main__':
    main()
