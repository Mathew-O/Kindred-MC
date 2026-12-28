"""The rule as outlined, variants of it: spells it acts in, main out by itself within 1,200 ticks (false alarms), minutes in the rest."""
import glob,pickle,re,collections,itertools
from steps import *
from bisect import bisect_right
MOVE=re.compile(r'elsewhere|climb away')
GATHER=re.compile(r'^(Walk to|Clear the way to|Mine) |^Portal:|make a way|Walk to the crafting|Walk to the workst|fish|hoglin|Jump down from the ledge')
WAY=re.compile('its own way back')
SAFE=re.compile(r'Get out of the water|get out of the water|Back off|Land|land first')
def load():
    for f in sorted(glob.glob(D+'*.p')):
        ev,r=pickle.load(open(f,'rb')); b,s=f.split('/')[-1][:-2].split('-')
        for p,P in players(ev,r).items(): yield b,s,p,P
def act(P,least,long,new,box=5,kinds=3,rest=1200):
    G=P['g'];gt=[t for t,_ in P['gain']];mt=[t for t,_ in P['mv']];out=[];i=0;n=len(G);quiet=-1
    while i<n:
        if G[i][0]<quiet or MOVE.search(G[i][2]): i+=1; continue
        lo=list(G[i][1]);hi=list(G[i][1]);K=collections.Counter();turn=0;prev=None;j=i;hit=None;seen={};base=bisect_right(gt,G[i][0])
        while j<n:
            t,q,k,_=G[j]
            if bisect_right(gt,t)>base or t-G[i][0]>6000 or MOVE.search(k): break
            drop=k.startswith('Drop surplus')
            if k not in K and len(K)>=kinds and not drop: break
            l=[min(a,b) for a,b in zip(lo,q)];h=[max(a,b) for a,b in zip(hi,q)]
            if max(b-a for a,b in zip(l,h))>box: break
            lo,hi=l,h
            if not drop: K[k]+=1; turn+=k!=prev; prev=k
            seen.setdefault(q,t); m=sum(K.values())
            if m>=least and t-G[i][0]>=long and turn>=m-1-m//10:
                pr=[a for a,c in K.items() if c>=3 and not OWN.search(a) and not GATHER.search(a)]
                fresh=sum(1 for c,u in seen.items() if u>t-long/2)
                if len(pr)>=2 and fresh<=new: hit=(t,G[i][0],dict(K),lo,hi,m,j,pr); break
            j+=1
        if hit: out.append(hit); quiet=hit[0]+rest; i=hit[6]+1
        else: i+=1
    return out
def spells(allp,**kw):
    sp=[]
    for b,s,p,P in allp:
        q=None
        for h in act(P,**kw):
            c=[(x+y)/2 for x,y in zip(h[3],h[4])]
            if q and h[0]-q['last']<=3000 and max(abs(x-y) for x,y in zip(c,q['c']))<=8: q['last']=h[0];q['n']+=1
            else:
                q=dict(who=(b,s,p),t=h[0],last=h[0],n=1,c=c,K=h[2],h=h,first=after(P,h),P=P); sp.append(q)
    return sp
def alone(x): e,m,d,_=x['first']; return e is not None and e<=1200 and not m and not d
if __name__=='__main__':
    A=list(load()); pickle.dump(A,open('all.p','wb'))
    print('steps ticks new | spells acts alone% | minutes act->out, rest of them | c18: spells alone minutes | of it with its own way back')
    for least,long,new in((20,600,99),(20,600,2),(20,600,0),(20,900,2),(30,600,2),(20,1200,2),(30,1200,2)):
        X=spells(A,least=least,long=long,new=new); Y=[x for x in X if x['who'][0]=='c18']
        mi=lambda Z:round(sum(min(12000,x['first'][0] or 12000) if x['first'][0] is not None else 12000 for x in Z if not alone(x))/1200)
        print(least,long,new,'|',len(X),sum(x['n'] for x in X),sum(map(alone,X)),f'{100*sum(map(alone,X))/len(X):.0f}%','|',mi(X),'|',len(Y),sum(map(alone,Y)),mi(Y),'|',sum(1 for x in Y if any(WAY.search(k) for k in x['h'][7])),mi([x for x in Y if any(WAY.search(k) for k in x['h'][7])]))
