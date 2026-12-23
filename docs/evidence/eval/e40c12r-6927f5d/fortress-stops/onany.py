"""On a fortress or under it, any seed: onany.py <bricks.pkl> <console>. Bricks from the run's own kept DIM-1 regions. Diagnosis only."""
import sys,pickle
from collections import defaultdict
from rod import *
br,sp,_=pickle.load(open(sys.argv[1],'rb'))
col=defaultdict(list)
for x,y,z in br: col[x,z].append(y)
def on(p): return any((p[0],p[1]-d,p[2]) in br for d in (1,2))
def near(p,r=24):
    return min((((p[0]-x)**2+(p[2]-z)**2+min((p[1]-1-y)**2 for y in ys))**.5 for (x,z),ys in col.items() if abs(x-p[0])<=r and abs(z-p[2])<=r),default=None)
for v in visits(sys.argv[2]):
    if v.get('knew') is None: continue
    tk=v['tkf'];t0=v['tick'];Q=[(tk(i),p,g) for i,p,g in v['pos']]+[(v['endtick'],None,'')]
    first=None;c=Counter();spd=(1e9,0);nb=(1e9,0);spells=0;prev=False
    for (a,p,g),(b,_,_) in zip(Q,Q[1:]):
        d=min(b-a,1200); o=on(p); spells+=o and not prev; prev=o
        if o and first is None: first=a-t0
        n=near(p); s=min(d3(p,x) for x in sp); spd=min(spd,(s,a-t0))
        if n is not None: nb=min(nb,(n,a-t0))
        if n is None or n>24: c['over 24 off']+=d; continue
        tops=max(y for (x,z),ys in col.items() if abs(x-p[0])<=24 and abs(z-p[2])<=24 for y in ys)
        c['on brick' if o else 'level (top %s)'%'within 3' if p[1]>=tops-6 else 'under by 7-12' if p[1]>=tops-12 else 'under by 13+']+=d
    print(v['seed'],v['who'],v['n'],'lasted',v['endtick']-t0,'first on',first,'spells',spells,dict(c),'nearest brick %.0f at +%d'%nb,'spawner %.0f at +%d'%spd,'|',v['end'][:50])
