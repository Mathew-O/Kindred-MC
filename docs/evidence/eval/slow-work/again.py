"""After a stuck window in which steps took turns on one spot: does the same pair take turns again in the 6,000 ticks after the watchdog's move, and where."""
import csv,math
from turns import *
from turns2 import undo
n=back=0;late=[]
for b,f in(('c17','c17rows.csv'),('c18','c18rows.csv')):
    for r in csv.DictReader(open(f)):
        T=int(float(r['tick']));E=T+int(float(r['minutes'])*1200);G=goals(b,r['seed'],r['player']); L=[x for x in loops(G,T,E) if undo(x[4])]
        if sum(x[1] for x in L)<1200: continue
        top=max(L,key=lambda x:x[1]); K=set(top[4]); A=[x for x in loops(G,E,E+6000) if undo(x[4]) and len(set(x[4])&K)>=2]
        n+=1; back+=bool(A); at=[q for t,_,q,_ in G if t>=top[0]][0]; w=[q for t,_,q,_ in G if A and t>=A[0][0]][:1]
        late.append((b,r['seed'],r['player'],T,round(top[0]-T),'turns begin','again after',round(A[0][0]-E) if A else None,'blocks off',round(math.dist(at,w[0])) if w else None))
print(n,'windows with a minute or more of it; the same pair again within 5 minutes:',back)
for x in late: print(*x)
