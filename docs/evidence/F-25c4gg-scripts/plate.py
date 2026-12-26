"""Of the waits at Prepare with a stone pickaxe or better and the kit not made (gg.py): health at 10 or more, and iron known within reach or raw iron in the bag."""
import pickle,re,sys,collections,math
sys.path.insert(0,sys.argv[1]); from tl import load
sp=pickle.load(open('spells.pkl','rb')); P=[k for k in sp if k.get('prep',0)*2>k['n']]; C={}
exec(open(sys.argv[1]+'/facts_hp.py').read()); HP=[h for h,_ in HP]+[re.compile(r'health ([\d.]+)')]
def events(b,s):
    L,tick=load('../zom/d',b,s); ev=collections.defaultdict(list)
    for i,l in enumerate(L):
        m=re.match(r'(?:F-[\w-]+(?: \w+)?: )?(Kindred|Sol|Echo)\b:? ?(.*)',l)
        if not m: continue
        p,q=m[1],m[2]; add=lambda *e:ev[p].append((tick(i),)+e)
        if q.startswith('died at'): add('died'); continue
        z=re.search(r'native_craft COMPLETED \[Craft (?:a spare )?(\w+) pickaxe',q) or re.search(r'picked up \d+ minecraft:(\w+)_pickaxe',q)
        if z: add('pick',z[1])
        if 'native_craft COMPLETED [Craft shield' in q: add('shield')
        if 'native_craft COMPLETED [Craft iron chestplate' in q or re.search(r'picked up \d+ minecraft:\w+_chestplate',q): add('plate')
        z=re.search(r'picked up (\d+) minecraft:raw_iron\b',q)
        if z: add('raw',int(z[1]))
        if re.search(r'COMPLETED \[Load raw iron',q): add('loaded')
        for z in re.finditer(r'saw iron ore at (-?\d+), (-?\d+), (-?\d+)|memory kept unseen: IRON_ORE at (-?\d+), (-?\d+), (-?\d+)|(?:Walk to|Mine|Clear the way to|for) iron ore at (-?\d+), (-?\d+), (-?\d+)',q):
            c=tuple(int(x) for x in z.groups() if x); add('ore',c)
        z=re.search(r'native_goto (COMPLETED|BLOCKED).*(?:saw|to) iron ore at (-?\d+), (-?\d+), (-?\d+)\]',q)
        if z: add('try',tuple(map(int,z.groups()[1:])),z[1]=='COMPLETED')
        z=re.search(r'memory forgotten: IRON_ORE at (-?\d+), (-?\d+), (-?\d+)',q)
        if z: add('gone',tuple(map(int,z.groups())))
        z=re.match(r'goal at (-?\d+) (-?\d+) (-?\d+):',q)
        if z: add('at',tuple(map(int,z.groups())))
        if 'food floor' in q:
            if 'not offered (hurt)' in q: add('hp',11.9 if False else 'hurt')
            elif 'not offered (night)' in q or 'not offered (below ground)' in q or 'before going' in q: add('hp','12+')
        else:
            for h in HP:
                z=h.search(q)
                if z: add('hp',float(z[1])); break
    return ev
R=collections.Counter();H=collections.Counter();K=collections.Counter();both=collections.Counter();tot=0;rows=[]
for k in P:
    key=(k['b'],k['s']); C.setdefault(key,events(*key)) if key not in C else None
    E=C[key][k['p']]; B=[e for e in E if e[0]<=k['start']+40]; d=max((j for j,e in enumerate(B) if e[1]=='died'),default=-1); A=B[d+1:]
    if not {e[2] for e in A if e[1]=='pick'}&{'stone','iron','diamond'}: continue
    if any(e[1]=='plate' for e in A): continue
    w=k['prep']/15; tot+=w; life=B[d][0] if d>=0 else 0
    at=next((e[2] for e in reversed(A) if e[1]=='at'),None)
    # health: the nearest signal of this life before the wait, or the first inside it
    near=[e for e in A if e[1]=='hp'][-1:]; ins=[e for e in E if e[1]=='hp' and k['start']<e[0]<=k['end']][:1]
    sig=(ins or [None])[0] if ins and (not near or k['start']-near[0][0]>1200) else (near or [None])[0]
    age=None if sig is None else max(0,k['start']-sig[0]); v=None if sig is None else sig[2]
    h='unknown' if sig is None or age>6000 else 'ok' if v=='12+' or v!='hurt' and v>=10 else '10 to 12 or less' if v=='hurt' else 'under 10'
    if h=='10 to 12 or less':
        x=[e for e in A if e[1]=='hp' and not isinstance(e[2],str)][-1:]
        h='ok' if x and k['start']-x[0][0]<3000 and x[0][2]>=10 else 'under 12, not known if under 10' if not x or k['start']-x[0][0]>=3000 else 'under 10'
    ore=set();bad=set()
    for e in B:
        if e[1]=='try': (bad.discard if e[3] else bad.add)(e[2])
        if e[1]=='ore': ore.add(e[2])
        elif e[1]=='gone': ore.discard(e[2])
    dist=min((math.dist(at,o) for o in ore-bad),default=None) if at else None
    raw=0
    for e in A:
        if e[1]=='raw': raw+=e[2]
        elif e[1]=='loaded': raw=0
    kn='raw iron in the bag' if raw>0 else 'known within 32' if dist is not None and dist<=32 else 'known within 64' if dist is not None and dist<=64 else 'known farther' if dist is not None else 'none known'
    H[h]+=w;K[kn]+=w;both[h,kn]+=w; rows.append((*key,k['p'],k['start'],round(w,1),h,v,kn,None if dist is None else round(dist),raw))
print('minutes',round(tot),'waits',len(rows)); print('health',{a:round(b) for a,b in H.most_common()}); print('iron',{a:round(b) for a,b in K.most_common()})
g=lambda hs,ks:round(sum(b for (h,kn),b in both.items() if h in hs and kn in ks))
near=('raw iron in the bag','known within 32','known within 64')
print('BOTH, health 10 or more and iron within 64 or raw in the bag:',g(('ok',),near),'| within 32 or raw:',g(('ok',),near[:2]),'| any known:',g(('ok',),near+('known farther',)))
print('the same if every unknown health were 10 or more:',g(('ok','unknown','under 12, not known if under 10'),near))
import csv; w=csv.writer(open('plate.csv','w',newline='')); w.writerow('batch seed player start minutes health signal iron distance raw'.split()); w.writerows(rows)
