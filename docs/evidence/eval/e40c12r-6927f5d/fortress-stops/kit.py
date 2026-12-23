"""F-25c6k7 per life after a death: what was gathered, made and waived, and where the time went. kit.py <console>..."""
import sys
from rod import *
for f in sys.argv[1:]:
    L=load(f); tk=visits(f)[0]['tkf']; s=re.search(r'-(\d+)-console',f)[1]
    for w in ('Kindred','Echo','Sol'):
        cuts=[i for i,l in enumerate(L) if f'{w} respawned at' in l]+[len(L)-1]
        for n,(a,b) in enumerate(zip(cuts,cuts[1:]),1):
            iron=0; made=[]; k=[]; c=Counter(); prev=None; pick=0; cross=None
            for i in range(a,b):
                l=L[i]
                if w not in l: continue
                m=re.search(w+r' picked up (\d+) minecraft:(raw_iron|iron_ingot|shield|iron_chestplate|iron_\w+)\b',l)
                if m:
                    if m[2] in('raw_iron',): iron+=int(m[1])
                    else: made.append('found '+m[2])
                m=re.search(w+r' native_craft COMPLETED \[Craft (iron [a-z ]+|shield|stone pickaxe|stone sword)',l)
                if m: made.append(m[1]+' +%d'%(tk(i)-tk(a)))
                m=re.search(w+r': (.*?) \(F-25c6k7\)',l)
                if m: k.append(('chest' if 'stalled' in m[1] else 'firm: '+m[1].split('Nether trip: ')[-1])+' +%d'%(tk(i)-tk(a)))
                if w+' steps through the portal from overworld' in l: cross=tk(i)-tk(a)
                g=re.search(w+r' goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',l)
                if g:
                    if prev: c[prev[1]]+=tk(i)-tk(prev[0])
                    h=g[4]; kind=('night' if re.search('daylight|night|bed',h) else 'food' if re.search('food|animals|[Hh]unt',h) else 'fight/hole up' if re.search('fight|outmatched|Hole',h) else 'iron' if 'iron' in h.lower() else 'shield/other kit' if 'shield' in h else 'logs' if 'logs' in h else 'flint' if 'flint' in h else 'to the portal' if 'ortal' in h else 'waiting' if 'waiting' in h else 'climbing out' if re.search('Climb|no way on',h) else 'other')
                    prev=(i,kind)
            print(s,w,'life',n,'lasted',tk(b)-tk(a),'| raw iron',iron,'|',', '.join(made[:8]) or 'nothing made','| k7',k or '-','| crossed',cross,'|',', '.join(f'{x} {y}' for x,y in c.most_common(6)))
