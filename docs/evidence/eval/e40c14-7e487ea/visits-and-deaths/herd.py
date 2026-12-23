import glob,re,sys,statistics as S
from ey import errands
from rod import *
from gate import clock
AN=r'(?:Approach|Hunt|Close on the) (pig|cow|sheep|chicken|rabbit)'
for c in ('c13','c14'):
    n=0; near={100:[],200:[],300:[]}; anyw=0; left200=[]; rows=[]; mate=0
    for f in sorted(glob.glob(c+'/con/*')):
        L=load(f); tk=clock(L); vs=visits(f); SI={w:[] for w in('Kindred','Echo','Sol')}; ST={w:[] for w in SI}; pos={}
        spans={w:[(v['line'],v['endline']) for v in vs if v['who']==w] for w in SI}
        for i,l in enumerate(L):
            m=re.search(P+r' goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',l)
            if m:
                w=m[1]; pos[w]=tuple(map(int,m.groups()[1:4]))
                if any(a<=i<=b for a,b in spans[w]): continue
                a=re.search(AN,m[5])
                if a: SI[w].append((i,pos[w],a[1]))
                continue
            m=re.search(P+r' hunt: strikes a (\w+), (\d+) of its kind in sight',l)
            if m and m[1] in pos: ST[m[1]].append((i,pos[m[1]],m[2],int(m[3])))
        for o in errands(f):
            if (o['since'] is not None and o['since']<=60) or o['t1']-o['t0']<=20: continue
            n+=1; a=o['pos'][0][1]; fl=lambda p:((p[0]-a[0])**2+(p[2]-a[2])**2)**.5; w=o['w']
            e=[x for x in SI[w] if x[0]<o['i0']]; anyw+=bool(e)
            for r in near:
                q=[x for x in e if fl(x[1])<=r]
                if q: near[r].append((o['t0']-tk(q[-1][0]),round(min(fl(x[1]) for x in q)),o['end'][:4]))
            h=[x for x in ST[w] if x[0]<o['i0'] and fl(x[1])<=200 and x[3]>=2]
            if h: left200.append((o['t0']-tk(h[-1][0]),round(fl(h[-1][1])),h[-1][2],h[-1][3],o['end'][:4]))
            mate+=any(fl(x[1])<=200 for u in SI if u!=w for x in SI[u] if x[0]<o['i0'])
            q=[x for x in e if fl(x[1])<=200]
            rows.append((o['end'],bool(q)))
    print('##',c,n,'| ever approached an animal before',anyw)
    for r in near:
        X=near[r]; print('  within',r,len(X),'died',sum(x[2]=='died' for x in X),'ate',sum(x[2]=='ate' for x in X),'last one ago: median',S.median(x[0] for x in X) if X else None,'under 24000:',sum(x[0]<=24000 for x in X),'nearest median',S.median(x[1] for x in X) if X else None)
    print('  struck one with another of its kind in sight, within 200:',len(left200),sorted(left200)[:40])
    print('  a teammate had, within 200:',mate)
    print('  died with one within 200:',sum(e=='died' and q for e,q in rows),'of',sum(e=='died' for e,q in rows))
