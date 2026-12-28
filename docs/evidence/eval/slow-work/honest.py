"""Ticks by kind of doing in the honest windows, and what a branch mine costs a block."""
from c18a import *
import statistics as S
B=collections.Counter();n=0;rows=[]
import re as _r
def tool(L,p,T,E):
    return None
for s,p,T,mi in W18:
    G=goals('c18',s,p);E=T+int(mi*1200);v,c=spend(G,T,E)
    bm=sum(x for g,x in v.items() if 'Branch mine' in g)
    if bm<1500: continue
    n+=1; d=sum(x for g,x in v.items() if 'Branch mine' in g and g.endswith('clear #')); dn=sum(c[g] for g in v if 'Branch mine' in g and g.endswith('clear #')); a=sum(x for g,x in v.items() if 'Branch mine' in g and 'advance' in g); an=sum(c[g] for g in v if 'Branch mine' in g and 'advance' in g)
    P=[q for t,g,q,_ in G if T<=t<E]; rows.append((s,p,T,P[0][1],round(d),dn,round(d/dn,1),round(a),an,round(a/max(1,an),1),round(3600-d-a)))
for r in rows: print(*r)
print(n,'windows; ticks a block dug',S.median(r[6] for r in rows),'ticks a step',S.median(r[9] for r in rows),'share dig',round(sum(r[4] for r in rows)/3600/n,2),'step',round(sum(r[7] for r in rows)/3600/n,2),'else',round(sum(r[10] for r in rows)/3600/n,2),'blocks forward a window',round(sum(r[8] for r in rows)/n))
