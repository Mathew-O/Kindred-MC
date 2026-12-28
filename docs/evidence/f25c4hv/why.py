"""The minutes on old ground by what turned the look, and whether dry new ground could be walked to. The ground is the seed's as made: what players dug or built is not in it."""
import pickle,re,collections,math,heapq,sys
import numpy as np
from terrain import load
from win import L
R=416; O=pickle.load(open('old.p','rb')); D={'north':(0,-1),'south':(0,1),'east':(1,0),'west':(-1,0)}
G=re.compile(r'^(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)'); EX=re.compile(r'Explore (north|south|east|west) for animals')
homes={};fails=collections.defaultdict(list)
def prep(b,s):
    ev,r=L(b,s)
    for t,x in ev:
        m=G.match(x)
        if m: homes.setdefault((b,s,m[1]),(int(m[2]),int(m[4])))
        m=re.match(r'(\w+) native_goto BLOCKED.*\[Explore',x)
        if m: fails[b,s,m[1]].append(t)
def wet(T,x,z): return T[x+R,z+R] in('water','ice','seagrass','kelp','kelp_plant','tall_seagrass','bubble_column')
def ok(x,z): return -R<=x<R and -R<=z<R
TR={}
def trace(o):
    k=(o['b'],o['s'])
    if k not in TR:
        TR.clear();TR[k]=collections.defaultdict(list)
        for t,x in L(*k)[0]:
            m=G.match(x)
            if m: TR[k][m[1]].append((t,int(m[2]),int(m[4])))
    g=[q for q in TR[k][o['p']] if o['t']-12000<=q[0]<o['t']+1200]; P=set()
    for (t,a,b),(u,c,d) in zip(g,g[1:]):
        n=int(max(abs(a-c),abs(b-d)));
        if n>64: P|={(a,b),(c,d)};continue
        for i in range(0,n+1,4): P.add((round(a+(c-a)*i/max(1,n)),round(b+(d-b)*i/max(1,n))))
        P.add((c,d))
    M=np.zeros((2*R,2*R),bool)
    for x,z in P:
        if ok(x,z): M[x+R,z+R]=True
    return M
def spread(M,r):
    ys,xs=np.nonzero(M);out=np.zeros_like(M);yy,xx=np.ogrid[-r:r+1,-r:r+1];disc=xx*xx+yy*yy<=r*r
    for a,b in zip(ys,xs):
        a0,a1,b0,b1=max(0,a-r),min(2*R,a+r+1),max(0,b-r),min(2*R,b+r+1)
        out[a0:a1,b0:b1]|=disc[a0-a+r:a1-a+r,b0-b+r:b1-b+r]
    return out
def reach(H,T,at,near,far=128,h0=None):
    """shortest way over the surface, a step up of one, down of three, no water: to the first dry column in a chunk not stood in; its length and direction"""
    x0,y0,z0=at; st=None
    for r in range(0,5):
        for x in range(x0-r,x0+r+1):
            for z in range(z0-r,z0+r+1):
                if ok(x,z) and not wet(T,x,z) and abs(H[x+R,z+R]-y0)<=3: st=(x,z);break
            if st: break
        if st: break
    if not st: return ('below ground' if y0<H[x0+R,z0+R]-3 else 'no footing',None,None,0)
    seen={st:0};q=collections.deque([st]);best=None;n_=0;inside=0
    while q:
        c=q.popleft();d=seen[c]
        if not near[c[0]+R,c[1]+R]:
            n_+=1
            inside+=math.hypot(c[0]-h0[0],c[1]-h0[1])<=192
            if n_==64: best=(d,c)
        if d>=far: continue
        for dx,dz in D.values():
            n=(c[0]+dx,c[1]+dz)
            if n in seen or not ok(*n) or wet(T,*n): continue
            h=H[n[0]+R,n[1]+R]-H[c[0]+R,c[1]+R]
            if h>1 or h<-3: continue
            seen[n]=d+1;q.append(n)
    full=(n_,inside)
    return ('new ground' if best else 'shut in',best and best[0],best and best[1],full)
def turns(o,H,T):
    g=[(t,q,m[1]) for t,q,k in o['goals'] for m in [EX.search(k)] if m]; c=collections.Counter(); h=homes[o['b'],o['s'],o['p']]
    F=[t-o['t'] for t in fails[o['b'],o['s'],o['p']] if o['t']<=t<o['t']+1200]
    for (t,a,x),(u,b,y) in zip(g,g[1:]):
        if x==y: continue
        dx,dz=D[x]; ah=(b[0]+28*dx,b[2]+28*dz)
        if any(t<=f<=u for f in F): c['a walk refused']+=1
        elif math.hypot(ah[0]-h[0],ah[1]-h[1])>192 and math.hypot(ah[0]-h[0],ah[1]-h[1])>=math.hypot(b[0]-h[0],b[2]-h[1]): c['reach from home']+=1
        elif ok(*ah) and wet(T,*ah): c['water ahead']+=1
        else: c['else']+=1
    return c
if __name__=='__main__':
    for k in sorted({(o['b'],o['s']) for o in O}): prep(*k)
    out=[]
    for o in O:
        H,T=load(o['s']); c=turns(o,H,T); a=o['at'][len(o['at'])//2]; h=homes[o['b'],o['s'],o['p']]; M=trace(o); w=reach(H,T,a,spread(M,32),h0=h); w16=reach(H,T,a,spread(M,16),h0=h); kl=[k for _,_,k in o['goals']]; cl=sum('Climb' in k for k in kl)/len(kl)
        out.append((o['b'],o['s'],o['p'],o['t'],dict(c),w,o['stuck'],a, w[2] and round(math.hypot(w[2][0]-h[0],w[2][1]-h[1])),round(math.hypot(a[0]-h[0],a[2]-h[1])),w16[0],round(cl,1)))
    pickle.dump(out,open('why.p','wb'))
    for x in out: print(*x)
    print(collections.Counter(max(x[4],key=x[4].get) if x[4] else 'no turn' for x in out)); print('32',collections.Counter(x[5][0] for x in out),'16',collections.Counter(x[-2] for x in out)); print('new ground within the reach from home',sum(x[5][0]=='new ground' and x[5][3][1]>=64 for x in out)); tot=collections.Counter()
    for x in out: tot.update(x[4])
    print('turns',tot)
