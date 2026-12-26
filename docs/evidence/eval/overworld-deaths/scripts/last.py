import re,sys
sys.path.insert(0,sys.argv[1]); from sel import sel; from tl import load,THREAT; from facts_hp import HP
D=sys.argv[1]
for f,d in (('main-t72c','t'),('e40c14','e')):
    for r,m in sel(D,f):
        L,tick=load(D,d,r['seed']); p=r['player'];T=int(r['tick'])
        n=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f"(tick {T}," in l)
        prev=next((i for i in range(n-1,-1,-1) if L[i].startswith(p+' respawned at')),0)
        own=[(tick(i)-T,L[i]) for i in range(max(prev,n-40000),n) if re.search(r'\b'+p+r'\b',L[i][:40])]
        hp=[(t,float(q[1])) for t,l in own for x,_ in HP for q in [x.search(l)] if q]
        low=None
        for t,h in reversed(hp):
            if h>11: break
            low=t
        held=[re.search(r'at ([\d.]+) health',l)[1] for t,l in own if t>-2400 and re.search(r'at [\d.]+ health',l) and 'held to fight' in l]
        brk=[t for t,l in own if t>-2400 and 'Badly hurt; break off' in l]
        fs=[(t,re.search(r'health ([\d.]+)',l)[1],sum(map(int,re.findall(r'=(\d+)',l.split('mobs within 8')[1].split(';')[0])))) for t,l in own if t>-1500 and 'fight starts with' in l and 'mobs within 8' in l]
        eat=[t for t,l in own if t>-6000 and 'native_eat COMPLETED' in l]; bag=[re.search(r'bag: (\d+) points',l)[1] for t,l in own if re.search(r'bag: \d+ points',l)]
        fl=[re.search(r'food floor: (\d+)',l)[1] for t,l in own if re.search(r'food floor: \d+',l)]
        nr=sum('takes no rest' in l or 'no rest to heal' in l for t,l in own if t>-3600)
        print(d,r['seed'],p,T,'| life',-own[0][0] if own else 0,'| <=11hp since',low,'lasthp',hp[-4:-1] and hp[-3:],'| held',held[:3],len(held),'brk',len(brk),'| fights',fs[:7],'| edible',fl[-1:] ,'bag',bag[-1:],'norest',nr)
