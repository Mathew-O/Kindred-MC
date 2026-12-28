"""F-25c4hu: a move elsewhere that goes to and fro itself. Reads all.p, which ../f25c4hr/rule.py writes where it is run."""
import os,sys; sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','f25c4hr'))
import pickle,re,collections
from rule import *
A={(b,s,p):P for b,s,p,P in pickle.load(open('all.p','rb'))}
MV=re.compile(r'elsewhere|climb away')
def find(P,least=20,long=600,box=5,kinds=3):
    """runs by turns within the box in which the move elsewhere has at least one of the taking-turn steps; gain breaks it"""
    from bisect import bisect_right
    G=P['g'];gt=[t for t,_ in P['gain']];out=[];i=0;n=len(G)
    while i<n:
        lo=list(G[i][1]);hi=list(G[i][1]);K=collections.Counter();turn=0;prev=None;j=i;base=bisect_right(gt,G[i][0]);cells=set()
        while j<n:
            t,q,k,_=G[j]
            if bisect_right(gt,t)>base: break
            drop=k.startswith('Drop surplus')
            if k not in K and len(K)>=kinds and not drop: break
            l=[min(a,b) for a,b in zip(lo,q)];h=[max(a,b) for a,b in zip(hi,q)]
            if max(b-a for a,b in zip(l,h))>box: break
            lo,hi=l,h;cells.add(q)
            if not drop: K[k]+=1;turn+=k!=prev;prev=k
            j+=1
        m=sum(K.values());end=G[j-1][0]
        if m>=least and end-G[i][0]>=long and turn>=m-1-m//10 and sum(c for k,c in K.items() if MV.search(k))>=0.4*m: out.append((G[i][0],end,m,len(cells),dict(K),lo,hi,j)); i=j
        else: i+=1
    return out
sp=[]
for w,P in A.items():
    q=None
    for h in find(P):
        c=[(x+y)/2 for x,y in zip(h[5],h[6])]
        if q and h[0]-q['e']<=3000 and max(abs(a-b) for a,b in zip(c,q['c']))<=8: q['e']=h[1];q['n']+=1;q['by']+=h[1]-h[0]
        else: q=dict(w=w,s=h[0],e=h[1],n=1,by=h[1]-h[0],h=h,c=c,P=P);sp.append(q)
if __name__=='__main__':
    T=collections.defaultdict(lambda:[0,0,0,0])
    for x in sp:
        P=x['P']; e,mv,die,g=after(P,(x['s']+600,x['s'],None,x['h'][5],x['h'][6]))
        off=[t for t,w in P['mv'] if w=='dog' and x['s']<=t-3600+3600 and t>=x['s'] and t-3600<=x['e']]
        ov=sum(max(0,min(t,x['e'])-max(t-3600,x['s'])) for t in off)
        a=T[x['w'][0]];a[0]+=1;a[1]+=x['by'];a[2]+=ov;a[3]+=(e if e is not None else 12000)
        x['stuck']=ov
        print(*x['w'],x['s'],x['e'],'by',x['by'],'stuckin',ov,'out',e,mv,'DIED' if die else '',g[:1],'cells',x['h'][3],x['h'][5],x['h'][6],'|',' | '.join(f'{v}x {k[:50]}' for k,v in x['h'][4].items()))
    print({k:[v[0]]+[round(z/1200,1) for z in v[1:]] for k,v in T.items()})
