"""F-25c4ea9: how soon a player with an empty bag finds food where no portal holds it, and how much of that time is stuck: look9.py RUN_FOLDER... [-v]
A look: in the Overworld, nothing to eat in the bag, not held at its portal, from its first step for food or animals to the first food in the bag. It ends
unfed at its death, at a crossing, as a hold at the portal begins, or with the game. Nights count. Fresh: no food found in the 1,200 ticks before it, so not
the next piece of the same herd, eaten one by one. Through: a look a hold cut short, counted on through the hold and all to its next food, death or the end. Near: begun within 96 blocks, across, of a portal of its own."""
import json, math, re, sys
from collections import Counter
from pathlib import Path
sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parent.parent/'F-25c4ea4-scripts'))
from ea4 import holds, SEEDS, C, NAMES
FOOD = re.compile(r'picked up (\d+) minecraft:(cooked_)?(beef|porkchop|mutton|chicken|rabbit|cod|salmon|bread|apple|golden_apple|carrot|potato|baked_potato|melon_slice|sweet_berries|beetroot|tropical_fish)$')
STEP = re.compile(r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
LOOK = re.compile(r'for animals|for food|[Ff]ood before going|Gather \d+ food|hunt an animal|out of food|Out of food|food for the (work|run)|[Ss]tock some food|saw (game|animals)|\b[Ff]ish')
BAG = re.compile(r' food in the bag: (\d+) points?'); LIT = re.compile(r'built and lit a Nether portal! \(near (-?\d+), (-?\d+), (-?\d+)\)')
NEAR = 96


def looks(runs):
    out = []
    for run in runs:
        for s in SEEDS:
            f = Path(run)/s; total = json.loads((f/'eval-result.json').read_text())['ticksRun']; raw = list(C.M.lines(f)); tick = C.M.clock(raw, total); L = [(tick(t), x) for t, x in raw]; P = C.read(f); H = holds(f)
            stuck = lambda p, a, z: sum(r[4]*max(0, min(z, r[3])-max(a, r[2]))/(r[3]-r[2]) for r in P if r[1] == p and r[3] > r[2])
            for p in NAMES:
                held = [(h['a'], h['b']) for h in H if h['p'] == p]; own = [(t, x) for t, x in L if x.startswith(p+' ') or '<%s>' % p in x]; bag = 0; over = True; cur = None; at = None; portals = []; ate = -10**9; after = []

                def end(t, how, what=''):
                    nonlocal cur
                    if cur and t > cur['t']: cur.update(end=t, how=how, what=what, off=math.dist(cur['at'], (at[0], at[2])) if at else None, stuck=stuck(p, cur['t'], t)); out.append(cur)
                    cur = None
                for t, x in own:
                    m = LIT.search(x)
                    if m: portals.append((int(m[1]), int(m[3])))
                    if not x.startswith(p+' '): continue
                    m = STEP.match(x[len(p):])
                    if m: at = tuple(int(m[i]) for i in (1, 2, 3))
                    inhold = any(a <= t < b for a, b in held)
                    if cur and inhold: end(max(cur['t']+1, min(a for a, b in held if a <= t < b)), 'held at its portal')
                    if x.startswith(p+' died at '): end(t, 'died'); bag = 0; over = True; after.append((t, 'died')); continue
                    c = re.search(r' steps through the portal from (\w+)', x)
                    if c:
                        if c[1] == 'overworld':
                            end(t, 'crossed'); over = False
                            if at: portals.append((at[0], at[2]))
                        else: over = True; at = None
                        h = re.search(r'food held (.*?) \(F', x); bag = 0 if h and h[1] == 'none' else bag if not h else 1
                        continue
                    b = BAG.search(x)
                    if b: bag = int(b[1])
                    k = FOOD.search(x)
                    if k: end(t, 'food', k[3]); bag = 1; ate = t; after.append((t, 'food')); continue
                    if m and over and not cur and not inhold and not bag and LOOK.search(m[4]):
                        cur = dict(b=Path(run).name, s=s, p=p, t=t, at=(at[0], at[2]), step=m[4][:70], since=t-ate, near=min((math.dist((at[0], at[2]), q) for q in portals), default=None))
                end(total, 'the game over')
                for r in out:
                    if (r['b'], r['s'], r['p']) != (Path(run).name, s, p): continue
                    r['on'], r['onhow'] = (r['end'], r['how']) if r['how'] != 'held at its portal' else next(((t, h) for t, h in after if t >= r['end']), (total, 'the game over'))
                    r['onstuck'] = stuck(p, r['t'], r['on'])
    return out


def say(n, R, rows=None):
    T = [r['end']-r['t'] for r in R]; F = [r for r in R if r['how'] == 'food']; ft = sorted(r['end']-r['t'] for r in F); st = sum(r['stuck'] for r in R)
    if not R: print('\n%s: none' % n); return None
    print('\n%s: %d looks in %d games; ended %s' % (n, len(R), len({(r['b'], r['s']) for r in R}), dict(Counter(r['how'] for r in R))))
    print('  ticks: all to their end, mean %d, middle %d; the fed ones mean %s, middle %s' % (sum(T)/len(T), sorted(T)[len(T)//2], round(sum(ft)/len(ft)) if ft else '-', ft[len(ft)//2] if ft else '-'))
    print('  ticks looked for each food found: %s; stuck minutes per 1,000 ticks %.3f' % (round(sum(T)/len(F)) if F else 'none found', st/sum(T)*1000))
    print('  found:', dict(Counter(r['what'] for r in F)), '; off from where it began, middle', sorted(r['off'] for r in F if r['off'] is not None)[len(F)//2] if F else '-')
    return sum(T)/len(T), sum(T)/max(1, len(F)), st/sum(T)*1000


def price(n, R, on=False, cross=69, died=28, games=30, over=.40):
    """The price's own formula with these two numbers in it: the mean ticks to food, the unfed up to their end, and the stuck minutes per 1,000 of them."""
    T = [(r['on'] if on else r['end'])-r['t'] for r in R]; st = sum(r['onstuck'] if on else r['stuck'] for r in R); fed = sum((r['onhow'] if on else r['how']) == 'food' for r in R); m, e = sum(T)/len(T), sum(T)/max(1, fed); q = st/sum(T)*1000
    f = lambda t: (cross*t*q/1000/games, (died-over*cross*t/72000)/games)
    print('%-58s %3d looks, %3d fed | mean %6d middle %5d | ticks a food found %6d | stuck %.3f | by the mean: +%.2f stuck min, %.2f deaths saved | by ticks a food: +%.2f, %.2f' % (n, len(R), fed, m, sorted(T)[len(T)//2], e, q, *f(m), *f(e)))


if __name__ == '__main__':
    R = looks([a for a in sys.argv[1:] if a != '-v']); near = [r for r in R if r['near'] is not None and r['near'] <= NEAR]
    say('all', R); say('near its own lit portal', near); say('farther off, or no portal yet', [r for r in R if r not in near]); say('... with a portal, farther off', [r for r in R if r['near'] is not None and r['near'] > NEAR])
    if '-v' in sys.argv:
        for r in near: print('  ', r['b'], r['s'], r['p'], round(r['t']), 'near %d' % r['near'], r['how'], r['what'], round((r['end']-r['t'])/1200, 1), 'min; off', r['off'] and round(r['off']), 'stuck', round(r['stuck'], 1), '|', r['step'])
    print('\nTHE PRICE AGAIN (2.0 stuck minutes or fewer, 0.3 deaths or more)'); fresh = [r for r in near if r['since'] >= 1200]
    price('near, as asked', near); price('near, fresh', fresh); price('near, fresh, begun on no sight of an animal', [r for r in fresh if not re.search('in sight|Approach|Hunt |last saw', r['step'])])
    price('near, counted on through a hold', near, True); price('near, fresh, counted on through a hold', fresh, True); price('all, as asked', R); price('all, fresh', [r for r in R if r['since'] >= 1200])
    kept = lambda A: {'animal': sum(r['what'] in ('beef', 'porkchop', 'mutton', 'chicken', 'rabbit') for r in A), 'fish': sum(r['what'] in ('cod', 'salmon', 'tropical_fish') for r in A), 'crop or chest': sum(r['what'] in ('bread', 'apple', 'golden_apple', 'carrot', 'potato', 'baked_potato', 'melon_slice', 'sweet_berries', 'beetroot') for r in A)}
    ff = [r for r in fresh if r['how'] == 'food']; print('fresh near looks that found food:', kept(ff), 'off, middle', round(sorted(r['off'] for r in ff if r['off'] is not None)[len(ff)//2]), '; 113 or more', sum((r['off'] or 0) >= 113 for r in ff), 'of', len(ff))
    print('\nWhat was still to come for the looks unfed after so many ticks (the crossing players had been held 8,044 in the middle and found nothing):')
    for n, A in (('near', fresh), ('all', [r for r in R if r['since'] >= 1200])):
        for x in (2000, 4000, 8000):
            for on in (False, True):
                B = [dict(r, t=r['t']+x, stuck=r['stuck']*(1-x/(r['end']-r['t'])), onstuck=r['onstuck']*(1-x/(r['on']-r['t']))) for r in A if (r['on'] if on else r['end'])-r['t'] > x]
                price('%s, fresh, unfed after %d%s' % (n, x, ', on through a hold' if on else ''), B, on)
