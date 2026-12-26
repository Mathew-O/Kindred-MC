"""F-25c4gg: the waits at Prepare of a player with a stone pickaxe or better and iron still to use: where it waited, how deep, its health by the last line, and whether it knew iron."""
import pickle,re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
sp=pickle.load(open('spells.pkl','rb')); P=[k for k in sp if k.get('prep',0)*2>k['n']]; C={}
exec(open(sys.argv[1]+'/facts_hp.py').read())
Y=collections.Counter();HPc=collections.Counter();T=collections.Counter();no=collections.Counter();n=0;tot=0;per=collections.Counter();coal=collections.Counter();dur=collections.Counter()
for k in P:
    key=(k['b'],k['s'])
    if key not in C:
        L,tick=load('../zom/d',*key); ev=collections.defaultdict(list)
        for i,l in enumerate(L):
            m=re.match(r'(Kindred|Sol|Echo) (.*)',l)
            if not m: continue
            q=m[2];p=m[1];t=None
            if q.startswith('died at'): ev[p].append((tick(i),'died',0)); continue
            z=re.search(r'native_craft COMPLETED \[Craft (?:a spare )?(\w+) pickaxe',q) or re.search(r'picked up \d+ minecraft:(\w+)_pickaxe',q)
            if z: ev[p].append((tick(i),'pick',z[1])); continue
            if 'native_craft COMPLETED [Craft shield' in q: ev[p].append((tick(i),'shield',1)); continue
            if 'native_craft COMPLETED [Craft iron chestplate' in q: ev[p].append((tick(i),'plate',1)); continue
            z=re.search(r'picked up (\d+) minecraft:(raw_iron|iron_ingot|coal|charcoal)\b',q)
            if z: ev[p].append((tick(i),z[2],int(z[1]))); continue
            z=re.match(r'goal at -?\d+ (-?\d+) -?\d+:',q)
            if z: ev[p].append((tick(i),'y',int(z[1])))
            for h,_ in HP:
                z=h.search(q)
                if z: ev[p].append((tick(i),'hp',float(z[1]))); break
        C[key]=ev
    E=[e for e in C[key][k['p']] if e[0]<=k['start']+40]; d=max((j for j,e in enumerate(E) if e[1]=='died'),default=-1); E=E[d+1:]
    pk={e[2] for e in E if e[1]=='pick'}
    if not pk&{'stone','iron','diamond'}: continue
    if any(e[1]=='shield' for e in E) and any(e[1]=='plate' for e in E): continue
    w=k['prep']/15; tot+=w; n+=1; per[k['b'],k['s']]+=w
    y=next((e[2] for e in reversed(E) if e[1]=='y'),None); Y['above 60' if y is None or y>=60 else '30 to 60' if y>=30 else '0 to 30' if y>=0 else 'below 0']+=w
    h=next((e for e in reversed(E) if e[1]=='hp'),None); HPc['unknown' if h is None or k['start']-h[0]>6000 else 'under 10' if h[2]<10 else '10 or more']+=w
    iron=sum(e[2] for e in E if e[1] in('raw_iron','iron_ingot')); T['iron taken in since: none' if iron==0 else 'iron taken in since: 1 to 8' if iron<9 else 'iron taken in since: 9 or more']+=w
print(n,'waits',round(tot),'min; games',len(per),'| by game',{f'{a[0]} {a[1]}':round(b) for a,b in per.most_common(12)})
for c in (Y,HPc,T): print({a:round(b) for a,b in c.most_common()})
ns=sum(b for a,b in per.items() if a[1] in('31102026','707','404')); print('in the seeds without sheep:',round(ns))
