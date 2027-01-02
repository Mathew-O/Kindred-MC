# every meeting with a magma cube in twenty games: when F-25c6w3's rule would first act, and what main's player came to
import json,glob,re,collections,pickle,math
from ep import load,SEEDS
def after(d,a): return d*(1-min(20,max(a/5,a-d/2))/25)   # vanilla, toughness left out
def blow(sz,a): return after(6 if sz>=4 else 4 if sz>=2 else 3,a)
def lost(h,a,sw,cubes):
    n=0;hit=0
    for sz,bh in cubes: n+=math.ceil(bh/after(sw,3*sz)-1e-9); hit=max(hit,blow(sz,a))
    return h-n*hit<6
SW={'wooden':4,'stone':5,'iron':6,'diamond':7,'golden':4,'netherite':8}
M=[]
for b in('c20','c21'):
  for s in SEEDS:
    L,tick=load(glob.glob(f'z{b}/{s}/*/console.txt')[0]); ids={}
    for l in L:
        m=re.search(r'(?:Allocated|UUID of player) (Kindred|Sol|Echo) (?:\(|is )([0-9a-f-]{36})',l)
        if m: ids.setdefault(m[2],m[1])
    F=collections.defaultdict(dict); size={}
    for f in glob.glob(f'z{b}x/{s}/**/*.jsonl',recursive=True):
        A=open(f,errors='replace').read().split('\n')
        try:h=json.loads(A[0])
        except: continue
        p=h['player']
        for x in A[1:]:
            if x.startswith('{"tick"'):
                r=json.loads(x); F[p][r['tick']]=r
                for c in r['seen']:
                    if c['type']=='magma_cube' and c['believedHealth']:
                        v=c['believedHealth']; z=4 if v>4.05 else 2 if v>1.05 else 1
                        size[c['id']]=max(size.get(c['id'],0),z)
    # whose recording: by the console's 'fight starts/ends' lines near its first and last tick at the same health
    ev=collections.defaultdict(list)
    for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) fight (?:starts|ends).*?health ([\d.]+)',l)
        if m: ev[m[2]].append((tick(i),m[1]))
    N={}
    for u in list(F):
        V=collections.Counter(); T=sorted(F[u])
        for j,t in enumerate(T):
            if j and t-T[j-1]==1 and j+1<len(T) and T[j+1]-t==1: continue
            for tt,n in ev.get(f"{F[u][t]['self']['health']:.1f}",[]):
                if abs(tt-t)<=25 and float(F[u][t]['self']['health'])<19.9: V[n]+=1
        N[u]=V.most_common(3)
    G2=collections.defaultdict(dict)
    for u,v in N.items():
        if v: G2[v[0][0]].update(F[u])
    print(s,N); F=G2
    for p in('Kindred','Sol','Echo'):
        S=[]; H=[]; D=[]; P=[]; arm=6; sw=5; K=[]
        for i,l in enumerate(L):
            if p not in l[:40]: continue
            t=tick(i)
            m=re.match(p+r' does not go after a magma cube ([\d.]+) off, at ([\d.]+) health',l)
            if m: S.append((t,float(m[1]),True,None)); H.append((t,float(m[2])))
            m=re.match(p+r' F-25c6i: .*? sees magma_cube ([\d.]+) off',l)
            if m: S.append((t,float(m[1]),True,None))
            m=re.match(p+r' (?:hurt fast|fight starts|fight ends).*?health ([\d.]+).*?armour (\d+), weapon (\w+)',l)
            if m: H.append((t,float(m[1])))
            if m: K.append((t,int(m[2]),None))
            m=re.search(r'drawing (\w+)_(?:sword|axe)',l)
            if m and l.startswith(p+' fight'): K.append((t,None,SW.get(m[1],5)))
            m=re.match(p+r' goal at (\S+) (\S+) (\S+): (.*)',l)
            if m: P.append((t,int(m[1]),int(m[2]),int(m[3]),m[4]))
            m=re.match(p+r' died at (\S+), (\S+), (\S+):.*\(tick (\d+)',l)
            if m: D.append((int(m[4]),l.split(': ',1)[1][:70])); H.append((int(m[4]),0.0))
        for t,r in F[p].items():
            H.append((t,r['self']['health'])); q=r['self']
            P.append((t,math.floor(q['x']),math.floor(q['y']),math.floor(q['z']),'(rec)'))
            cs=[(c['distance'],c['visible'],c['afterMe'],size.get(c['id'],4),c['believedHealth'],c['id']) for c in r['seen'] if c['type']=='magma_cube' and c['distance'] is not None]
            if cs: n=min(cs); S.append((t,n[0],n[1] and n[2],cs))
        S.sort(key=lambda x:x[0]); H.sort(); P.sort(); K.sort(key=lambda k:k[0])
        G=[]
        for x in S:
            if G and x[0]-G[-1][-1][0]<=600: G[-1].append(x)
            else: G.append([x])
        for g in G:
            a,z=g[0][0],g[-1][0]; d=next(((t,c) for t,c in D if a<=t<=z+600),None)
            # a death in the middle splits nothing here; the player comes back elsewhere
            hs=[h for t,h in H if a<=t<=(d[0] if d else z+100)]
            h0=[h for t,h in H if t<=a][-1:] or hs[:1]
            sizes=collections.Counter()
            for x in g:
                for c in(x[3] or []): sizes[c[5]]=c[3]
            big=max(sizes.values(),default=0)
            M.append(dict(b=b,s=s,p=p,a=a,z=z,death=d,hmin=min(hs,default=None),h0=h0[0] if h0 else None,sizes=dict(sizes),big=big,g=g,H=[(t,h) for t,h in H if a-50<=t<=z+650],K=K,P=[q for q in P if a-6000<=q[0]<=z+600],fought=bool(sizes)))
    print(b,s,ids and len(ids),len(M),flush=True)
pickle.dump(M,open('meet.pkl','wb'))
