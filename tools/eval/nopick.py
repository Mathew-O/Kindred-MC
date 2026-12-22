"""The second stuck figure: the share of player time spent below ground with no pickaxe, digging by hand or waiting to.
nopick.py <run dir> <seeds,comma>. Overworld only. Read from the console, by one fixed rule:
- No pickaxe: from the start, a death, the lesson "Stranded without a pickaxe", or a step dug "by hand", until a pickaxe is
  crafted or picked up. (The moment one breaks is not logged, so the time before the next of these lines is missed.)
- Below ground: from a goal line below Y 60, or one that digs by hand or climbs toward the surface or home ("Climb toward the
  surface", "Climb to find another way", "Head back up"), until a goal line at Y 60 or higher, of another step, more than 16
  blocks sideways from the last such line; or a death.
Time in both at once counts. "By hand" is the part whose step says so. The official stuck figure is not touched by this."""
import json, re, sys
from pathlib import Path
GOAL = re.compile(r'\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
GOT = re.compile(r'\]: (\w+) (?:native_craft COMPLETED \[Craft \w+ pickaxe\]|picked up \d+ minecraft:\w+_pickaxe)')
UP = re.compile(r'by hand|Climb toward the surface|Climb to find another way|Head back up')
def read(folder):
    res = json.loads((folder / 'eval-result.json').read_text(encoding='utf-8')); total = res['ticksRun']
    st = {p: dict(pick=False, below=False, hand=False, nether=False, at=None, since=0, t=0, by=0) for p in res['players']}
    cur = 0
    def spend(s):
        if not s['pick'] and s['below'] and not s['nether']:
            s['t'] += cur - s['since']; s['by'] += (cur - s['since']) * s['hand']
        s['since'] = cur
    with open(folder / 'console.txt', encoding='utf-8', errors='replace') as console:
        for l in console:
            m = re.search(r'thinking at tick (\d+)|\(tick (\d+), (?:day|night)|asked again at tick (\d+)', l)
            if m: cur = min(total, max(cur, int(m[1] or m[2] or m[3])))
            m = GOAL.search(l)
            if m and m[1] in st:
                s = st[m[1]]; spend(s); x, y, z, text = int(m[2]), int(m[3]), int(m[4]), m[5]; s['hand'] = 'by hand' in text
                if s['hand']: s['pick'] = False
                if y < 60 or UP.search(text): s['below'], s['at'] = True, (x, z)
                elif s['below'] and max(abs(x - s['at'][0]), abs(z - s['at'][1])) > 16: s['below'] = False
                continue
            m = GOT.search(l)
            if m and m[1] in st: spend(st[m[1]]); st[m[1]]['pick'] = True; continue
            m = re.search(r'\]: (\w+) (died at|lesson: learned SPARE_PICKAXE|steps through the portal from (\w+))', l)
            if m and m[1] in st:
                s = st[m[1]]; spend(s)
                if m[2] == 'died at': s.update(pick=False, below=False, hand=False, nether=False)
                elif m[3]: s['nether'] = m[3] == 'overworld'
                else: s['pick'] = False
    cur = total
    for s in st.values(): spend(s)
    stuck = sum(3 * len(p['stuck']) + p.get('legLatchedTicks', 0) / 1200 for p in res['players'].values())
    return total, {p: (s['t'], s['by']) for p, s in st.items()}, stuck
if __name__ == '__main__':
    run, T, N, H = Path(sys.argv[1]), 0, 0, 0
    print('==', run.name); print('| Seed | Official stuck | No pickaxe, below ground | of it by hand | by player |'); print('| --- | --- | --- | --- | --- |'); vals = []
    for seed in sys.argv[2].split(','):
        total, got, stuck = read(run / seed); t = sum(v[0] for v in got.values()); h = sum(v[1] for v in got.values()); T += 3 * total; N += t; H += h; vals.append(100 * t / (3 * total))
        print('| %s | %.1f%% | **%.1f%%** (%.0f min) | %.1f%% | %s |' % (seed, 100 * stuck * 1200 / total, vals[-1], t / 1200, 100 * h / (3 * total), ', '.join('%s %.0f' % (p, v[0] / 1200) for p, v in got.items())))
    vals.sort(); n = len(vals); print('all: %.1f%%, by hand %.1f%%; median %.1f%%' % (100 * N / T, 100 * H / T, (vals[n // 2] + vals[(n - 1) // 2]) / 2))
