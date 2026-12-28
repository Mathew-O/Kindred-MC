"""often.py RUN...: every dig down to a portal begun by a player that had been at that portal before; what it took, and how far the nearest own place with a way down was"""
import os,sys,re
runs=sys.argv[1:]; sys.argv=['x']
exec(open(os.path.join(os.environ['K50'],'reach.py')).read().split('J=[')[0])
import bisect
tot=[0,0]; rows=[]
for run in runs:
    for r,s,L,tick in games([run]):
        for p in ('Kindred','Sol','Echo'):
            T=[];nether=False;life=0;ev=[];begun=None;thr=[]
            for i,x in enumerate(L):
                if not x.startswith(p+' '): continue
                if 'steps through the portal from overworld' in x: nether=True; thr.append(tick(i)); continue
                if 'steps through the portal from the_nether' in x: nether=False; life+=1; continue
                if re.match(p+' died at',x): nether=False; life+=1; continue
                m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): ',x)
                if m and not nether: T.append((tick(i),tuple(int(v) for v in m.groups()),life)); continue
                m=re.match(p+r' dig down to the portal: begun at (-?\d+), (-?\d+), (-?\d+), the portal at (-?\d+), (-?\d+), (-?\d+)',x)
                if m: v=[int(z) for z in m.groups()]; ev.append((tick(i),tuple(v[:3]),tuple(v[3:])))
            # one errand: digs for one portal with no crossing between
            seen=set()
            for t,at,P in ev:
                n=next((u for u in thr if u>t),None); key=(P,n)
                if key in seen: continue
                seen.add(key); tot[0]+=1
                vis=[(k,q) for k,q in enumerate(T) if q[0]<t-600 and max(abs(q[1][z]-P[z]) for z in range(3))<=6]
                if not vis: continue
                best=None; done=set()
                for k,q in vis:
                    if q[2] in done: continue
                    done.add(q[2])
                    tr=[(a,b) for a,b,l in T if l==q[2] and a<t and abs(a-q[0])<=30000]
                    for d,v in sorted((sum((at[z]-v[z])**2 for z in range(3))**.5,v) for v in set(b for _,b in tr))[:400]:
                        if best and d>=best[0]: break
                        w=path(tr,P,v)
                        if w: best=(d,v,w[0],q[0]); break
                rows.append((run,s,p,t,at,P,best,n)); 
print('errands with a dig down to a portal:',tot[0],'; had been at that portal before:',len(rows))
for r in rows:
    b=r[6]; print(r[0],r[1],r[2],r[3],'at',r[4],'portal',r[5],'|', 'own way %.0f off at %s, %d steps, from tick %d'%b if b else 'no whole way','| through', r[7]-r[3] if r[7] else 'never')
