"""The stuck minutes the official figure misses: a player that repeats one step for hours, and is not counted as stuck.
missed_stuck.py <run dir> <seeds,comma> [stays.json]. Read from the console and eval-result.json, by one fixed rule:
- A stay: 24,000 ticks (20 game minutes) or more in which a player stays inside a box 32 blocks on a side sideways, at any
  height, so that one shaft is one place, with no death and no milestone reached. Places come from its goal lines and stuck spells.
- A missed stay: one step fills at least 90% of it, and under a tenth of it is counted as stuck officially.
- A step is a goal line's words with its numbers left out, weighed by the time to that player's next goal line.
The figure printed beside the official one is official + (the missed stays, less what is already counted in them). The official
figure is not touched by this. Ticks between two dated lines are read off the clock, so a stay's ends are good to some seconds."""
import json
import re
import sys
from bisect import bisect_left, bisect_right
from collections import Counter, defaultdict, deque
from pathlib import Path

SPAN, LONG, SPELL, ONE_STEP, COUNTED = 32, 24000, 3600, 0.9, 0.1
LINE = re.compile(r'^\[(\d\d):(\d\d):(\d\d)\] \[[^\]]*\]: (.*)')
GOAL = re.compile(r'^(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
DATED = re.compile(r'thinking at tick (\d+)|\(tick (\d+), (?:day|night)|asked again at tick (\d+)')


def words(text):
    text = re.sub(r' \(tried elsewhere[^)]*\)', '', text)
    return re.sub(r'-?\d+(, ?-?\d+)*', 'N', text).strip()


def lines(folder, name='console.txt'):
    """Every console line as (seconds since the first day's midnight, text)."""
    day, last = 0, 0
    with open(folder / name, encoding='utf-8', errors='replace') as console:
        for line in console:
            m = LINE.match(line)
            if not m:
                continue
            t = int(m[1]) * 3600 + int(m[2]) * 60 + int(m[3])
            if t < last - 43200:
                day += 86400
            last = t
            yield t + day, m[4]


def clock(raw, total):
    """From a line's time to its game tick, between the lines that say theirs. Ticks never run backwards."""
    marks = []
    for t, tick in sorted({(t, int(next(g for g in m.groups() if g))) for t, text in raw for m in [DATED.search(text)] if m}):
        if not marks or tick >= marks[-1][1]:
            marks.append((t, tick))
    times = [t for t, _ in marks]

    def tick(t):
        i = bisect_right(times, t)
        if i == 0:
            return 0
        if i == len(marks):
            return min(total, marks[-1][1] + (t - times[-1]) * 52)
        (a, x), (b, y) = marks[i - 1], marks[i]
        return x + (y - x) * (t - a) / max(1, b - a)
    return tick


def longest(points):
    """The longest stretch of points inside the box: (ticks, first, last)."""
    ends, first, best = [(deque(), deque()) for _ in range(2)], 0, (0, 0, 0)
    for i, point in enumerate(points):
        for axis, (most, least) in enumerate(ends):
            v = point[1 + axis]
            while most and points[most[-1]][1 + axis] <= v:
                most.pop()
            while least and points[least[-1]][1 + axis] >= v:
                least.pop()
            most.append(i)
            least.append(i)
        while any(points[most[0]][1 + axis] - points[least[0]][1 + axis] > SPAN for axis, (most, least) in enumerate(ends)):
            first += 1
            for q in (q for pair in ends for q in pair):
                while q[0] < first:
                    q.popleft()
        if point[0] - points[first][0] > best[0]:
            best = (point[0] - points[first][0], first, i)
    return best


def read(folder):
    """(the official stuck minutes, every stay of LONG or more), for one seed's folder."""
    folder = Path(folder)
    result = json.loads((folder / 'eval-result.json').read_text(encoding='utf-8'))
    total, raw = result['ticksRun'], list(lines(folder))
    tick, stays, official = clock(raw, total), [], 0
    for name, player in result['players'].items():
        official += SPELL / 1200 * (len(player['stuck']) + player.get('stuckNotListed', 0)) + player.get('legLatchedTicks', 0) / 1200
        points, goals, latched, so_far = [], [], [], 0
        for t, text in raw:
            m = GOAL.match(text)
            if m and m[1] == name:
                points.append((tick(t), int(m[2]), int(m[4])))
                goals.append((tick(t), words(m[5])))
            m = re.match(name + r' leg still without headway .*? (\d+) ticks latched in all', text)
            if m:
                latched.append((tick(t), int(m[1]) - so_far))
                so_far = int(m[1])
        if player.get('legLatchedTicks', 0) > so_far and latched:
            latched.append((total, player['legLatchedTicks'] - so_far))
        points = sorted(points + [(s['tick'], s['x'], s['z']) for s in player['stuck']])
        cuts, done = sorted([d['tick'] for d in player['deaths']] + list(player['stages'].values()) + [total]), 0
        for cut in cuts:
            part = [p for p in points if p[0] <= cut][done:]
            done += len(part)
            todo = [part + [(cut, *part[-1][1:])]] if part else []
            while todo:  # The longest stay first, then what is left on each side of it.
                part = todo.pop()
                if len(part) < 2 or part[-1][0] - part[0][0] < LONG:
                    continue
                ticks, a, b = longest(part)
                if ticks < LONG:
                    continue
                todo += [part[:a], part[b + 1:]]
                stays.append(stay(name, part[a][0], part[b][0], part[(a + b) // 2][1:], goals, player['stuck'], latched))
    return official, sorted(stays, key=lambda s: (s['player'], s['start']))


def stay(name, start, end, at, goals, spells, latched):
    steps = Counter()
    for i in range(max(0, bisect_left([g[0] for g in goals], start) - 1), len(goals)):
        if goals[i][0] >= end:
            break
        until = goals[i + 1][0] if i + 1 < len(goals) else end
        steps[goals[i][1]] += min(end, until) - max(start, goals[i][0])
    overlap = lambda last, ticks: max(0, min(end, last) - max(start, last - ticks))
    counted = sum(overlap(s['tick'], SPELL) for s in spells) + sum(overlap(*piece) for piece in latched)
    step, spent = steps.most_common(1)[0] if steps else ('', 0)
    share = spent / (end - start)
    return {'player': name, 'start': round(start), 'end': round(end), 'minutes': (end - start) / 1200, 'at': list(at), 'step': step, 'share': share,
            'counted': counted / 1200, 'missed': share >= ONE_STEP and counted < COUNTED * (end - start)}


def main():
    run, seeds, all_stays, totals = Path(sys.argv[1]), sys.argv[2].split(','), [], [0, 0]
    print('| Seed | Official, team min (over the game) | Stays it missed, min | Official and missed (over the game) | Which |\n| --- | --- | --- | --- | --- |')
    for seed in seeds:
        official, stays = read(run / seed)
        game = json.loads((run / seed / 'eval-result.json').read_text(encoding='utf-8'))['ticksRun'] / 1200
        missed = [s for s in stays if s['missed']]
        extra = sum(s['minutes'] - s['counted'] for s in missed)
        totals[0] += official
        totals[1] += extra
        all_stays += [{'seed': seed, **s} for s in stays]
        print('| %s | %.1f (%.1f%%) | %.0f | %.1f (**%.1f%%**) | %s |' % (seed, official, 100 * official / game, extra, official + extra, 100 * (official + extra) / game,
              '; '.join('%s %.0f, %s' % (s['player'], s['minutes'], s['step'][:70]) for s in missed)))
    print('| all | %.0f | %.0f | **%.0f** | |' % (totals[0], totals[1], sum(totals)))
    if len(sys.argv) > 3:
        Path(sys.argv[3]).write_text(json.dumps(all_stays, indent=1) + '\n', encoding='utf-8')


if __name__ == '__main__':
    main()
