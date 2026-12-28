# every fight with a big cube of twenty games: what the player had, where it stood, how many cubes at once, blows given and taken
import pickle,collections,re,glob,json,math
from ep import load
M=pickle.load(open('meet2.pkl','rb')); out=[]; cons={}
F=collections.defaultdict(list)
def fr(b,s):
    if (b,s) in F: return F[b,s]
    for f in glob.glob(f'z{b}x/{s}/**/*.jsonl',recursive=True):
        A=open(f,errors='replace').read().split('\n')
        for l in A[1:]:
            if l.startswith('{"tick"') and 'magma_cube' in l: F[b,s].append(json.loads(l))
    F[b,s].sort(key=lambda r:r['tick']); return F[b,s]
for m in M:
    ids=collections.defaultdict(list)
    for x in m['g']:
        for c in(x[3] or []): ids[c[5]].append((x[0],c[0],c[4],c[1]))
    big={i:v for i,v in ids.items() if max(q[2] for q in v)>=12}; G=[]
    for i,v in sorted(big.items(),key=lambda e:e[1][0][0]):
        if G and v[0][0]-G[-1][1]<=200: G[-1][1]=max(G[-1][1],v[-1][0]); G[-1][2]|={i}
        else: G.append([v[0][0],v[-1][0],{i}])
    k=(m['b'],m['s'])
    if k not in cons: cons[k]=load(glob.glob(f"z{k[0]}/{k[1]}/*/console.txt")[0])
    L,tick=cons[k]
    for a,z,I in G:
        T=m['death'][0] if m['death'] else None; d=T and T<=z+600; end=T if d else z+300
        st=None
        for i,l in enumerate(L):
            if l.startswith(m['p']+' fight starts') and abs(tick(i)-a)<=60: st=l; break
        q=re.search(r'health ([\d.]+), food (\d+), saturation ([\d.]+), armour (\d+), weapon (\w+).*?mobs within 8 ([^;]*);.*?(?:drawing (\w+))?$',st) if st else None
        rs=[r for r in fr(*k) if a<=r['tick']<=end and any(c['type']=='magma_cube' for c in r['seen'])]
        if rs:
            # this player's frames only: by nearness to its first place
            p0=[x for x in rs if any(c['id'] in I for c in x['seen'])]; 
        ev=collections.Counter(); most=0; land=0
        for r in rs:
            if not any(c['id'] in ids for c in r['seen']): continue
            most=max(most,sum(c['type']=='magma_cube' for c in r['seen']))
            for e in r['events']:
                if 'hit-taken from=magma' in e: ev['taken']+=1
                if 'hit-landed' in e: ev['landed']+=1
        dec=collections.Counter(r['decision'] for r in rs if any(c['id'] in I for c in r['seen']))
        h0=[h[1] for h in m['H'] if h[0]<=a][-1]; mn=min(h[1] for h in m['H'] if a<=h[0]<=min(z+300,T or 1e9))
        edge=sum('edge' in l or 'lava' in l for i,l in enumerate(L) if m['p'] in l[:40] and a-20<=tick(i)<=z+20 and re.search('E-07e|n32|i20|h1',l))
        out.append((('DEAD' if d else 'lived'),round(mn,1),m['b'],m['s'],m['p'],a,'len',z-a,'hp',round(h0,1),q and dict(food=q[2],sat=q[3],armour=int(q[4]),drew=q[7],mobs=q[6]),'most cubes',most,dict(ev),'edge/lava lines',edge,dec.most_common(3)))
for o in sorted(out,key=lambda o:(o[0],o[1])): print(*o)
