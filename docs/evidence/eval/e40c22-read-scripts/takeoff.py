"""Every Nether death of a run, by how it left the ground in the fight recordings: takeoff.py RUN
RUN holds SEED/eval-result.json, usercache.json, replays/ and enc/ (encounters.tar.gz unpacked there). Read only, stdlib.

For each death kept moment in the Nether: the last fall of more than 3.5 in the recorded frames of the 400 ticks before it, the frames
round the takeoff, and for each frame on the ground whether the middle was over an open cell (F-25c6n46-scripts/toes2.py's test), from
the blocks of the kept moments of that seed nearest in time. "?" is a cell no kept moment holds. This is not toes2.py: that builds the
ground from the seed with a module that isn't committed. A death with no frames of its fall is decided by the console, by hand."""
import glob, json, math, re, sys
from pathlib import Path

SEEDS = '101 202 20261030 303 31102026 404 505 606 707 8675309'.split()
OPEN = re.compile(r'air|lava|fire|fungus|roots|sprouts|vines|torch|mushroom|button|water')


def moment(path):
    j = json.loads((path / 'replay.json').read_text(encoding='utf-8'))
    o, blocks = j['origin'], {}
    for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "([^"\[{]+)', (path / 'replay.snbt').read_text(encoding='utf-8')):
        blocks[o[0] + int(m[1]), o[1] + int(m[2]), o[2] + int(m[3])] = m[4].replace('minecraft:', '')
    return j, blocks


def toes(kept, x, y, z):
    def solid(c):
        b = next((blocks[c] for _, blocks in kept if c in blocks), None)
        return None if b is None else not OPEN.search(b)
    fy, cx, cz = math.floor(y - 0.01), math.floor(x), math.floor(z)
    here = [solid((cx, fy - k, cz)) for k in range(4)]
    edge = any(solid((math.floor(x + a), fy, math.floor(z + e))) for a in (-.3, .3) for e in (-.3, .3))
    if here[0] is None:
        return '?'
    return 'TOES' if here[0] is False and not any(here[1:]) and edge else 'open-middle' if here[0] is False else 'on'


def main():
    for seed in SEEDS:
        run = Path(sys.argv[1]) / seed
        uid = {e['name']: e['uuid'] for e in json.loads((run / 'usercache.json').read_text())}
        kept = [moment(Path(p).parent) for p in sorted(glob.glob(str(run / 'replays/*/*/replay.json'))) if 'the_nether' in Path(p).read_text()]
        for j, _ in kept:
            if j['kind'] != 'death' or 'nether' not in j['dimension']:
                continue
            end, frames = j['tick'], {}
            for path in glob.glob(str(run / 'enc' / uid[j['player']] / '*.jsonl')):
                for line in open(path, encoding='utf-8'):
                    if line.startswith('{"tick"'):
                        r = json.loads(line)
                        frames[r['tick']] = r
            near = [t for t in sorted(frames) if end - 400 <= t <= end + 5]
            falls, i = [], 0
            while i < len(near):
                if frames[near[i]]['self']['onGround']:
                    i += 1
                    continue
                k = i
                while k + 1 < len(near) and not frames[near[k + 1]]['self']['onGround'] and near[k + 1] - near[k] <= 2:
                    k += 1
                if frames[near[max(i - 1, 0)]]['self']['y'] - min(frames[near[q]]['self']['y'] for q in range(i, k + 1)) > 3.5:
                    falls.append(i)
                i = k + 1
            print('\n%s %s, console tick %d: %s' % (seed, j['player'], end, j['cause']))
            if not falls:
                print('   no fall in its frames%s' % (', last frame %d ticks before' % (end - near[-1]) if near else ', none within 400 ticks'))
                continue
            i = falls[-1]
            order = sorted(kept, key=lambda m: abs(m[0]['tick'] - near[i]))
            for t in near[max(0, i - 6):i + 3]:
                q = frames[t]['self']
                print('  ', t, q['x'], q['y'], q['z'], 'ground' if q['onGround'] else 'air', q['health'], frames[t]['decision'],
                      toes(order, q['x'], q['y'], q['z']) if q['onGround'] else '', ';'.join(map(str, frames[t]['events'])))


if __name__ == '__main__':
    main()
