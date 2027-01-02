"""reach.py: for each stay, the known tracks to that portal: how near the player stood to one, and the steps from there to the portal over the track's own places"""
import os,sys,re,heapq
sys.dont_write_bytecode=True; sys.path.insert(0,os.environ['GE1'])
from sleep import games
C={}
def con(run,seed):
    if (run,seed) not in C:
        for r,s,L,tick in games([run]):
            if s==seed: C[run,seed]=(L,tick)
    return C[run,seed]
def places(run,seed,p,a,b):
    L,tick=con(run,seed); T=[]; nether=False
    for i,x in enumerate(L):
        if not x.startswith(p+' '): continue
        t=tick(i)
        if 'steps through the portal from overworld' in x: nether=True
        elif 'steps through the portal from the_nether' in x or re.match(p+' died at',x): nether=False
        m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): ',x)
        if m and a<=t<=b and not nether: T.append((t,tuple(int(v) for v in m.groups())))
    return T
def path(track,P,start):
    """cheapest over the track's places: one after another, or within 2 of each other with no more than one up a block across"""
    N=list(dict.fromkeys(q for _,q in track)); idx={q:i for i,q in enumerate(N)}; adj=[[] for _ in N]
    seq=[q for _,q in track]
    def add(u,v):
        d=abs(u[0]-v[0])+abs(u[2]-v[2]); up=v[1]-u[1]
        if d>24 or up>d+1 or -up>d+3: return
        adj[idx[u]].append((idx[v],max(d,abs(up),1)))
    for u,v in zip(seq,seq[1:]): add(u,v); add(v,u)
    from collections import defaultdict
    g=defaultdict(list)
    for q in N: g[q[0]//3,q[1]//3,q[2]//3].append(q)
    for q in N:
        for dx in(-1,0,1):
            for dy in(-1,0,1):
                for dz in(-1,0,1):
                    for w in g[q[0]//3+dx,q[1]//3+dy,q[2]//3+dz]:
                        if w!=q and abs(w[0]-q[0])+abs(w[2]-q[2])<=2 and abs(w[1]-q[1])<=1: add(q,w)
    D={idx[start]:0}; h=[(0,idx[start])]; prev={}
    while h:
        d,i=heapq.heappop(h)
        if d>D[i]: continue
        if max(abs(N[i][k]-P[k]) for k in range(3))<=6: 
            return d,N[i]
        for j,c in adj[i]:
            if d+c<D.get(j,1e9): D[j]=d+c; heapq.heappush(h,(d+c,j))
    return None
J=[('c16a','505','Kindred',(-82,-25,2),(196040,45.8),[('Kindred',77017,88925),('Echo',45351,75000)]),
('c16a','505','Kindred',(-82,-25,2),(72600,4.5),[('Echo',30000,72600)]),
('c16a','404','Sol',(116,-50,-101),(92760,3.9),[('Sol',30000,38950),('Sol',41000,60000)]),
('c16a','31102026','Echo',(166,-53,-14),(255640,14.4),[('Echo',204761,206500),('Echo',216000,255640)]),
('c16a','31102026','Kindred',(-21,-53,165),(167520,3.0),[('Kindred',49000,73854)]),
('c16a','31102026','Kindred',(-21,-53,165),(241780,3.0),[('Kindred',49000,73854)]),
('c16b','404','Kindred',(15,-53,-231),(171400,3.3),[('Kindred',98161,108500)]),
('c19','505','Sol',(-82,-25,2),(76906,56),[('Echo',10700,38505),('Kindred',80000,101141),('Echo',120500,134060),('Echo',210900,219785)])]
for run,seed,p,P,(t0,mins),ways in J:
    st=places(run,seed,p,t0,min(t0+int(mins*1200*(3 if p=='Sol' and seed=='505' else 1.2)),288000))
    print('##',run,seed,p,'stay',t0,mins,'min, stood in',len(set(q for _,q in st)),'places')
    for w,a,b in ways:
        tr=places(run,seed,w,a,b)
        if not tr: print('  ',w,a,b,'no places'); continue
        best=min(((sum((u[k]-v[k])**2 for k in range(3))**.5,t,u,v) for t,u in st for v in set(q for _,q in tr)),key=lambda z:z[0])
        top=max(set(q for _,q in tr),key=lambda q:q[1])
        near=min(((u[0]-v[0])**2+(u[2]-v[2])**2,u,v) for t,u in st[:1] for v in set(q for _,q in tr) if v[1]>=top[1]-8)
        print('  %s %d-%d: nearest %.1f off, tick %d, at %s, track %s; steps from there %s; at its start %s, track top part %.0f off at %s, steps from there %s'%(w,a,b,best[0],best[1],best[2],best[3],path(tr,P,best[3]),near[1],near[0]**.5,near[2],path(tr,P,near[2])))
