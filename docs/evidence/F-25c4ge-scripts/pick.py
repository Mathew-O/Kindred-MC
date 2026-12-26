"""Each wait for day at Prepare: a pickaxe made or picked up since its last death, iron taken in since, and what it did last."""
import pickle,re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
exec(open('prep2.py').read().split("c=collections.defaultdict")[0])
C={}; out=collections.Counter(); by=collections.defaultdict(collections.Counter); shield=collections.Counter(); n=0; since=[]
for k in P:
    key=(k['b'],k['s'])
    if key not in C:
        L,tick=load('../zom/d',*key); ev=collections.defaultdict(list)
        for i,l in enumerate(L):
            m=re.match(r'(Kindred|Sol|Echo) (.*)',l)
            if not m: continue
            q=m[2]
            if q.startswith('died at'): ev[m[1]].append((tick(i),'died'))
            z=re.search(r'native_craft COMPLETED \[Craft (?:a spare )?(\w+) pickaxe',q) or re.search(r'picked up \d+ minecraft:(\w+)_pickaxe',q)
            if z: ev[m[1]].append((tick(i),'pick '+z[1]))
            z=re.search(r'picked up (\d+) minecraft:(raw_iron|iron_ingot)\b',q)
            if z: ev[m[1]].append((tick(i),'iron',int(z[1])))
            if re.search(r'native_craft COMPLETED \[Craft shield',q): ev[m[1]].append((tick(i),'shield'))
            if re.search(r'native_craft COMPLETED \[Craft iron chestplate',q): ev[m[1]].append((tick(i),'plate'))
        C[key]=ev
    E=[e for e in C[key][k['p']] if e[0]<=k['start']]; d=max((j for j,e in enumerate(E) if e[1]=='died'),default=-1); E2=E[d+1:]
    pk={e[1][5:] for e in E2 if e[1].startswith('pick')}; w=k['prep']/15; t=kind(k); g='logs or food' if t in('logs','food') else 'below' if t in('flint (gravel)','stone','iron','coal') else 'other'
    a='iron pickaxe' if pk&{'iron','diamond'} else 'stone pickaxe' if 'stone' in pk else 'wooden only' if pk else 'none'
    by[g][a]+=w; by['all'][a]+=w; have=any(e[1]=='shield' for e in E2) and any(e[1]=='plate' for e in E2)
    if a in('iron pickaxe','stone pickaxe'): shield['both shield and plate made' if have else 'shield or iron chestplate still to make']+=w
    since.append((k['start']-E[d][0] if d>=0 else None,w))
for g,v in by.items(): print(g,round(sum(v.values())),{a:round(b) for a,b in v.items()})
print('with a stone pickaxe or better:',{a:round(b) for a,b in shield.items()})
print('within 6,000 ticks of a death:',round(sum(w for t,w in since if t is not None and t<6000)),'within a day:',round(sum(w for t,w in since if t is not None and t<24000)))
