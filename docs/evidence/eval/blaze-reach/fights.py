"""Every recorded blaze fight of some games: why no blow landed, and the ticks its blaze was in a blow's reach and not struck.

python3 -I fights.py DIR...   each DIR a game's encounters.tar.gz unpacked (DIR/<player>/<fight>.jsonl)
Kinds: 'over it' (the blaze within 1.5 across and more than 2.8 up, by the medians), 'ledge' (15 % of the ticks or more a step back from an edge), 'out of sight', 'other'.
Reach: from the player's eyes to the blaze's body within 3.0, seen, and more than 2.8 off by the feet, as the fight measured before F-25c6i33.
"""
import collections, glob, json, math, os, sys
from statistics import median

def reach(me, foe):
    x, z = max(0, abs(foe['dx']) - .3), max(0, abs(foe['dz']) - .3)
    y = foe['dy'] - 1.62
    return math.sqrt(x * x + z * z + max(0, y, -(y + 1.8)) ** 2)

total = collections.Counter()
for d in sys.argv[1:]:
    for p in sorted(glob.glob(d + '/*/*.jsonl')):
        lines = [json.loads(x) for x in open(p)]
        head, frames = lines[0], lines[1:]
        if not frames or not frames[0]['seen'] or frames[0]['seen'][0]['type'] != 'blaze': continue
        placed = [(f, f['seen'][0]) for f in frames if f['seen'] and f['seen'][0].get('dx') is not None]
        if not placed: continue
        hits = sum(e.startswith('hit-landed') for f in frames for e in f['events'])
        across = median(math.hypot(s['dx'], s['dz']) for f, s in placed)
        up = median(s['dy'] for f, s in placed)
        back = [f['decision'].startswith('back from') for f in frames]
        kind = ('over it' if across < 1.5 and up > 2.8 else 'ledge' if sum(back) >= .15 * len(frames)
                else 'out of sight' if sum(f['decision'].endswith('out of sight') for f in frames) > .4 * len(frames) else 'other')
        near = [f for f, s in placed if s['visible'] and s['distance'] > 2.8 and reach(f['self'], s) <= 3]
        run = longest = 0
        for b in back:
            run = run + 1 if b else 0
            longest = max(longest, run)
        killed = head['outcome'].startswith('The target was')
        total['killed' if killed else kind] += 1
        print(os.path.basename(d), head['start'], len(frames), head['outcome'][:28], '| hits', hits, '|', 'killed' if killed else kind, '| across %.1f up %.1f' % (across, up),
              '| in reach', len(near), 'swing full', sum(f['self']['charge'] >= 1 for f in near), '| longest run of steps back', longest)
print(dict(total))
