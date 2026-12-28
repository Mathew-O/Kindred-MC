"""Stuck windows in which two or three steps take turns on one spot: from 20 steps on within 5 blocks, no more than 3 kinds of step, nothing picked up but what it digs."""
import csv,sys
from slow2 import *
def kindof(g):
    a=g.split(' - ')[-1]; a=re.sub(r'(clear|dig|Mine .*? at|open its way at) #.*',r'\1',a); a=re.sub(r'\b(north|south|east|west)\b','WAY',a); a=re.sub(r'Drop surplus.*','Drop surplus',a)
    return a[:70]
def loops(G,a,b,box=5,kinds=3,least=20):
    P=[(t,kindof(g),q) for t,g,q,_ in G if a<=t<b]; out=[];i=0
    while i<len(P):
        j=i;K=[];lo=list(P[i][2]);hi=list(P[i][2])
        while j<len(P):
            t,k,q=P[j]
            if not k.startswith('Drop surplus'):
                nk=K if k in K else K+[k]
                if len(nk)>kinds: break
                K=nk
            l=[min(x,y) for x,y in zip(lo,q)];h=[max(x,y) for x,y in zip(hi,q)]
            if max(y-x for x,y in zip(l,h))>box: break
            lo,hi=l,h;j+=1
        n=j-i; end=P[j][0] if j<len(P) else b
        seq=[k for _,k,_ in P[i:j] if not k.startswith('Drop surplus')]
        turns=sum(1 for x,y in zip(seq,seq[1:]) if x!=y)
        if n>=least and turns>=least-1: out.append((P[i][0],end-P[i][0],n,turns,K)); i=j
        else: i+=1
    return out
if __name__=='__main__':
    tot=collections.Counter();games=collections.defaultdict(set);rows=[]
    for b,f in(('c17','c17rows.csv'),('c18','c18rows.csv')):
        for r in csv.DictReader(open(f)):
            T=int(float(r['tick']));mi=float(r['minutes']); G=goals(b,r['seed'],r['player']); L=loops(G,T,T+int(mi*1200)); s=sum(x[1] for x in L)
            if s<=0: continue
            save=sum(max(0,x[1]-600) for x in L); rows.append((b,r['seed'],r['player'],T,mi,round(s/1200,1),round(save/1200,1),r['cause'][:52],(r.get('row') or '')[:14],[k[:34] for k in max(L,key=lambda x:x[1])[4]]))
            tot[b,'loop']+=s; tot[b,'save']+=save; games[b].add(r['seed'])
    for r in sorted(rows,key=lambda r:-r[5]): print(*r)
    print({k:round(v/1200,1) for k,v in tot.items()},{k:len(v) for k,v in games.items()},len(rows))
