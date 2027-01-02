import os,sys; sys.argv=['x']
src=open(os.path.join(os.environ['K50'],'reach.py')).read().split('J=[')[0]; exec(src)
def show(run,seed,p,P,a,b,w,wa,wb):
    st=places(run,seed,p,a,b); tr=places(run,seed,w,wa,wb); cells=list(dict.fromkeys(q for _,q in tr)); ok={}
    S0=sorted(set(q for _,q in st))
    first={}
    for t,q in st: first.setdefault(q,t)
    cand=sorted(((sum((u[k]-v[k])**2 for k in range(3))**.5,first[u],u,v) for u in S0 for v in cells))[:6000]
    n=0;seen=set()
    for d,t,u,v in cand:
        if v in seen: continue
        seen.add(v); r=path(tr,P,v)
        if r: print('  %s %d-%d: %.1f off, %s first at tick %d, onto %s, then %s steps'%(w,wa,wb,d,u,t,v,r[0])); n+=1
        if n>=4: break
    top=sorted(cells,key=lambda q:-q[1])[:1]; print('   highest place',top, 'steps from it',path(tr,P,top[0]))
P=(-82,-25,2)
for w,a,b in (('Echo',10700,25700),('Echo',25600,38505),('Echo',120500,134060),('Echo',210900,219785)): show('c19','505','Sol',P,72000,233000,w,a,b)
show('c19','505','Sol',P,72000,77500,'Echo',25600,38505)
