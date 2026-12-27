import sys,re,collections,json,csv,random
exec(open('away.py').read().split("print('=E episodes'")[0])
B=('c72','c73','c74'); NAMES=('Kindred','Sol','Echo')
V={}  # lives
for b in B:
  for s in SEEDS:
    L,tick=load('../gc/d',b,s)
    for p in NAMES:
      own=[(tick(i),l) for i,l in enumerate(L) if re.search(r'\b'+p+r'\b',l[:60])]; st=0;k0=0;n=0;end=own[-1][0]
      cut=[k for k,(t,l) in enumerate(own) if l.startswith(p+' died at')]+[len(own)]
      for c in cut:
        seg=own[k0:c+1]; dead=c<len(own); T=own[c][0] if dead else end
        V[b,s,p,n]=dict(t0=st,t1=T,dead=dead,ev=seg,first=n==0); st=T;k0=c+1;n+=1
def series(v,p):
    P=[(v['t0'],0)];Y=[];eat=[];h=[];port=[];neth=False;W=[]
    for t,l in v['ev']:
        m=re.match(p+r' food in the bag: (\d+) points, (\d+) items, at Y (-?\d+)',l)
        if m: P.append((t,int(m[1])));Y.append((t,int(m[3])))
        m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if m: Y.append((t,int(m[2])));W.append((t,m[4]))
        if 'native_eat COMPLETED' in l: eat.append(t)
        x=hp(l)
        if x is not None: h.append((t,x))
        m=re.search(r'steps through the portal from (\w+)',l)
        if m: port.append((t,m[1]))
    return P,Y,eat,h,port,W
at=lambda P,t:[x for u,x in P if u<=t][-1]
bins=[(0,0),(1,11),(12,23),(24,39),(40,999)]; nb=lambda x:next(i for i,(a,z) in enumerate(bins) if a<=x<=z)
G=[];NT=[];eats=collections.Counter();stock=[0,0]
for (b,s,p,n),v in V.items():
    P,Y,eat,h,port,W=series(v,p); v.update(P=P,Y=Y,eat=eat,h=h,port=port,W=W)
    # in the Nether by its own portal lines
    spans=[];cur=None
    for t,w in port:
        if w=='overworld': cur=t
        elif cur is not None: spans.append((cur,t,False));cur=None
    if cur is not None: spans.append((cur,v['t1'],v['dead']))
    for a,z,d in spans: NT.append((nb(at(P,a)),z-a,d,v['first'],(b,s),at(P,a)))
    inN=lambda t:any(a<=t<=z for a,z,_ in spans)
    below=None;v['entries']=[(a,'portal',at(P,a)) for a,_,_ in spans]
    for t,y in Y:
        if inN(t):
            if below is not None: G.append((nb(below[1]),t-below[0],False,v['first'],(b,s),below[1]));below=None
            continue
        if below is None and y<50: below=(t,at(P,t));v['entries'].append((t,'below',below[1]))
        elif below is not None and y>=58: G.append((nb(below[1]),t-below[0],False,v['first'],(b,s),below[1]));below=None
    if below is not None: G.append((nb(below[1]),v['t1']-below[0],v['dead'] and not inN(v['t1']),v['first'],(b,s),below[1]))
    # meals: for healing or for hunger, by the last health known within 400 ticks
    for e in eat:
        q=[x for u,x in h if e-400<=u<=e]; eats['hurt (16 or less)' if q and q[-1]<=16 else 'well' if q else 'not told']+=1
def table(X,name):
    print(name)
    for i,(a,z) in enumerate(bins):
        for f in(None,True,False):
            x=[g for g in X if g[0]==i and (f is None or g[3]==f)]; hrs=sum(g[1] for g in x)/72000; d=sum(g[2] for g in x)
            print('  ',f'{a}-{z}'.ljust(7),{None:'all',True:'first life',False:'later'}[f].ljust(10),'trips',len(x),'hours %.1f'%hrs,'deaths',d,'an hour %.2f'%(d/hrs if hrs else 0),'deaths a trip %.2f'%(d/len(x) if x else 0))
if __name__=='__main__':
    print('=T lives',len(V)); table(G,'below ground (under Y 50, till Y 58)'); table(NT,'into the Nether'); print('meals',eats)
