"""F-25c4ea9's play, reckoned: play9.py MAIN_FOLDER LONGER_FOLDER   (each holds SEED-rN/console.txt and eval-result.json, made with the throwaway build)
A play: from the kept world to its player's first food in the bag, its death or the end. The price counts the longer look from the kept moment; beside it, from
the moment main lets that player through its portal again, the middle one of the ground's main plays (one fed before that: at its food). The formula is look9.py's own."""
import json, re, sys
from pathlib import Path
sys.dont_write_bytecode = True
sys.path[:0] = [str(Path(__file__).resolve().parent), str(Path(__file__).resolve().parent.parent/'F-25c4ea4-scripts')]
from ea4 import holds, C
from look9 import price
WHO = re.compile(r'STAGE9: (\w+) plays on at (.*?), (main\'s|the longer look\'s) side'); OVER = re.compile(r'STAGE9: OVER at (\d+): (food \w+|died) at (.*)')


def plays(root):
    out = []
    for f in sorted(Path(root).glob('*-r*')):
        text = (f/'console.txt').read_text(errors='replace'); who = WHO.search(text); over = OVER.search(text)
        total = json.loads((f/'eval-result.json').read_text())['ticksRun']; end = int(over[1]) if over else total
        P = [r for r in C.read(f) if r[1] == who[1]]; H = [h for h in holds(f) if h['p'] == who[1]]
        out.append(dict(g=f.name.split('-r')[0], n=f.name, p=who[1], at=who[2], end=end, how=over[2].split()[0] if over else 'unfed', what=over[2] if over else '', where=over[3] if over else '',
                        P=P, H=H, through=next((h['b'] for h in H if h['end'].startswith('let through')), None)))
    return out


stuck = lambda r, a, z: sum(s[4]*max(0, min(z, s[3])-max(a, s[2]))/(s[3]-s[2]) for s in r['P'] if s[3] > s[2])
main, longer = plays(sys.argv[1]), plays(sys.argv[2]) if len(sys.argv) > 2 else []
row = lambda r, a: dict(g=r['g'], t=min(a, r['end']), end=r['end'], how=r['how'], stuck=stuck(r, min(a, r['end']), r['end']))
middle = {}
for g in dict.fromkeys(r['g'] for r in main):
    same = sorted(r['end'] if r['through'] is None else r['through'] for r in main if r['g'] == g); middle[g] = same[len(same)//2]
for name, side in (('MAIN', main), ('THE LONGER LOOK', longer)):
    print('\n'+name)
    for r in side:
        print('  %-14s %-8s let through %s | %s at %d, stuck %.1f | %s' % (r['n'], r['p'], 'never' if r['through'] is None else round(r['through']), r['what'] or 'unfed', r['end'], stuck(r, 0, r['end']), r['where']))
print('\nmain is let through again, the middle one a ground:', {g: round(t) for g, t in middle.items()})


def plain(n, R):
    k = max(1, len(R)); print('   %s, a play of %d: %.2f stuck minutes, %.2f deaths (%d), %d ticks, unfed %d' % (n, len(R), sum(r['stuck'] for r in R)/k, sum(r['how'] == 'died' for r in R)/k, sum(r['how'] == 'died' for r in R), sum(r['end']-r['t'] for r in R)/k, sum(r['how'] == 'unfed' for r in R)))


through = [r for r in main if r['through'] is not None]
print('main fed or dead before it is let through again: %d of %d' % (len(main)-len(through), len(main)))
plain('main from its second letting through', [row(r, r['through']) for r in through]); plain('main from the kept moment, all', [row(r, 0) for r in main])
if longer:
    A, B = [row(r, 0) for r in longer], [row(r, middle[r['g']]) for r in longer]
    print('\n1. THE PRICE'); price('the longer look, from the kept moment', A); plain('the longer look', A)
    print('2. beside it'); price('the longer look, from main let through again', B) if sum(r['end']-r['t'] for r in B) else print('   none went on so long'); plain('the longer look', B)
