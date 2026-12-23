"""F-25c6k7: the lives whose chestplate was given up: where the ticks from the gate to the 36,000 (or the end) went, by goal line."""
import sys
from gate import clock
from rod import *
def kind(g):
    g=re.sub(r'^End: ','',g); g=re.sub(r' \(tried elsewhere.*','',g)
    t=[('night: wait, shelter, bed',r'daylight|[Nn]ight|\bbed\b|sleep'),('fight, back off, hole up',r'fight back|outmatched|[Ff]ight |Hole up|Back off'),
       ('hurt and unfed: food',r'hurt and out of food'),('heal',r'heal before'),('food',r'[Ff]ood|animals|[Hh]unt|Fish'),
       ('sword: logs',r'A sword.*(log|tree|wood)'),('sword: the rest',r'A sword'),('spare pickaxe',r'pare pickaxe'),
       ('kit: logs',r'(hield|hestplate).*(log|tree|wood)'),('kit: iron, on the surface or not said',r'(hield|hestplate)'),
       ('flint, gravel, string, feathers',r'flint|gravel|string|feather|arrow'),('gold',r'gold'),('waiting for a feasible step',r'feasible'),
       ('stuck: try elsewhere, climb out',r'no progress|no way on|Climb'),('drops: own kit, surplus',r'drop|[Dd]ropped|Pick up'),('portal walk',r'ortal')]
    for n,r in t:
        if re.search(r,g): return n
    return 'other: '+re.sub(r'-?\d+','#',g)[:46]
if __name__=='__main__':
    T=Counter(); lives=[]; sub=Counter(); subend=Counter(); ends=Counter()
    for f in sys.argv[1:]:
        L=load(f); tk=clock(L); s=re.search(r'-(\d+)-console',f)[1]
        for w in ('Kindred','Echo','Sol'):
            cuts=[i for i,l in enumerate(L) if f'{w} respawned at' in l]+[len(L)-1]
            for n,(a,b) in enumerate(zip(cuts,cuts[1:]),1):
                g=next((i for i in range(a,b) if re.search(w+r' goal at .*: End: Prepare',L[i])),None)
                if g is None: continue
                ch=next((i for i in range(g,b) if w in L[i] and 'F-25c6k7)' in L[i] and 'chestplate' in L[i]),None)
                if ch is None: continue
                e=b
                for i in range(g,b):
                    if w+': its kit and food not had' in L[i]: e=i; break
                c=Counter(); prev=None; iron=0; made=[]; y=[]
                for i in range(g,e):
                    l=L[i]
                    if w not in l: continue
                    m=re.search(w+r' goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',l)
                    if m:
                        if prev: c[prev[1]]+=tk(i)-tk(prev[0])
                        prev=(i,kind(m[4])); y.append(int(m[2]))
                        if prev[1].startswith('kit'): sub[re.sub(r'-?\d+','#',re.sub(r'\b(north|south|east|west)\b','<w>',re.sub(r' \(tried.*','',m[4])))[:105]]+=1
                    m=re.search(w+r' picked up (\d+) minecraft:raw_iron\b',l); iron+=int(m[1]) if m else 0
                    m=re.search(w+r' native_craft COMPLETED \[Craft (stone pickaxe|wooden pickaxe|crafting table|stone sword|shield|furnace|iron \w+)',l)
                    if m: made.append(m[1])
                if prev: c[prev[1]]+=tk(e)-tk(prev[0])
                T.update(c); how='waived all' if e!=b else 'died' if ' died at' in ''.join(L[max(a,b-60):b]) and b!=len(L)-1 else 'run ended'
                ends[how]+=1; lives.append((s,w,n,tk(e)-tk(g),iron,Counter(made),how,c.most_common(4)))
    tot=sum(T.values()); print(len(lives),'lives',tot,'ticks',dict(ends))
    for k,v in T.most_common(24): print('%6d %4.1f%% in %d lives  %s'%(v,100*v/tot,sum(k in dict(x[7]) for x in lives),k))
    print('iron',sorted((x[4] for x in lives),reverse=True)); print('no pickaxe made',sum(not(x[5]['stone pickaxe'] or x[5]['wooden pickaxe']) for x in lives),'no table',sum(not x[5]['crafting table'] for x in lives))
    print('top step',Counter(x[7][0][0] for x in lives).most_common())
    for x in lives: print(*x[:5],dict(x[5]),x[6],[(a,b) for a,b in x[7][:3]])
    print('-- kit steps'); [print(n,k) for k,n in sub.most_common(25)]
