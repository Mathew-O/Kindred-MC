from c18a import *
import math
for s,p,T,mi in W18:
    G=[(t,q,g) for t,g,q,_ in goals('c18',s,p) if T<=t<T+int(mi*1200)]
    # a change of dimension is a jump
    path=0;seg=[];cells=set()
    for (t,a,_),(u,b,_) in zip(G,G[1:]):
        d=math.dist(a,b); path+=d if d<40 else 0; cells.add(a)
    pts=[]; k=T
    for t,q,_ in G:
        if t>=k: pts.append(q); k+=600
    print(s,p,T,mi,'path',round(path),'cells',len(cells),'steps',len(G),'every 600:',' '.join('%d,%d,%d'%q for q in pts[:7]))
