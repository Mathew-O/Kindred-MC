import glob,re
from ey import errands
from rod import *
from gate import clock
AN=r'Approach (pig|cow|sheep|chicken|rabbit)|Hunt (pig|cow|sheep|chicken|rabbit)'
b=[0,32,64,96,144,9999]
for c in ('c13','c14'):
    T=Counter();F=Counter();D=Counter();TU=Counter(); FU=Counter()
    for f in sorted(glob.glob(c+'/con/*')):
        L=load(f); tk=clock(L); SI={}
        for i,l in enumerate(L):
            m=re.search(P+r' goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',l)
            if m and re.search(AN,m[5]): SI.setdefault(m[1],[]).append((tk(i),tuple(map(int,m.groups()[1:4]))))
        for o in errands(f):
            if (o['since'] is not None and o['since']<=60) or o['t1']-o['t0']<=20: continue
            old=[p for t,p in SI.get(o['w'],[]) if t<o['t0']-1200]
            if not old: continue
            seq=o['pos']; end=None
            for (t,p,q),(t2,_,_) in zip(seq,seq[1:]+[(o['t1'],0,0)]):
                d=min(((p[0]-z[0])**2+(p[2]-z[2])**2)**.5 for z in old); k=[x for x in b if x<=d][-1]
                if re.search(AN+'|saw game',q): F[k]+=1; end=1; break
                up=p[1]>=60 and 'Climb' not in q
                T[k]+=min(t2-t,1200); 
                if up: TU[k]+=min(t2-t,1200)
            if end is None and o['end']=='died': D[k]+=1
    print('##',c,'blocks to the nearest place it met an animal before | hours, found, an hour | hours looking on the surface, found an hour | died')
    for k in b[:-1]: print('  %4d+  %.2f h %2d  %.1f | %.2f h %.1f | %d'%(k,T[k]/72000,F[k],F[k]*72000/max(1,T[k]),TU[k]/72000,F[k]*72000/max(1,TU[k]),D[k]))
