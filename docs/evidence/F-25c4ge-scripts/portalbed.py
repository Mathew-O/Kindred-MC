"""A bed left closed by the portal instead of carried through and lost: the nights without a bed it would have been near."""
import re,sys,csv,collections,math
sys.path.insert(0,sys.argv[1]); from tl import load
NAMES=('Kindred','Sol','Echo'); NI=list(csv.DictReader(open('nights.csv'))); lost=collections.defaultdict(list)
for l in open('nether.out'):
    m=re.match(r'(c7\d) (\d+) (\w+) (\d+) woke.*?portal \((-?\d+), (-?\d+), (-?\d+)\)',l)
    if m: lost[m[1],m[2]].append((int(m[4]),m[3],tuple(map(int,m.groups()[4:7]))))
print('losses with their portal known',sum(map(len,lost.values())))
tot=collections.Counter();n=collections.Counter();det=[]
for k in sorted(lost):
    L,tick=load('../zom/d',*k); pos=collections.defaultdict(list); neth={p:False for p in NAMES}
    for i,l in enumerate(L):
        m=re.match(r'(Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+):',l)
        if m: pos[m[1]].append((tick(i),neth[m[1]],tuple(map(int,m.groups()[1:])))); continue
        m=re.match(r'(Kindred|Sol|Echo) steps through the portal from (\w+)',l)
        if m: neth[m[1]]=m[2]=='overworld'
        m=re.match(r'(Kindred|Sol|Echo) died at ',l)
        if m: neth[m[1]]=False
    for r in NI:
        if (r['batch'],r['seed'])!=k or r['slept']=='True' or r['broken']=='True': continue
        if any(float(r[p+'_held'])>0.3 or float(r[p+'_down'])>0.3 for p in NAMES): continue
        d=int(r['dusk']); w=float(r['wait_min'])
        E=[e for e in lost[k] if e[0]<d]
        if not E: continue
        n['nights']+=1; tot['nights']+=w
        near=lambda p,q,a,b: min((math.dist(x[2],q) for x in pos[p] if a<=x[0]<=b and not x[1]),default=9e9)
        own=min(near(p,q,max(d-600,t),d+2000) for t,p,q in E); anyp=min(near(p,q,max(d-600,t),d+2000) for t,_,q in E for p in NAMES)
        day=min(near(p,q,max(d-12000,t),d+2000) for t,p,q in E)
        for name,v in (('owner at dusk',own),('anyone at dusk',anyp),('owner that day or dusk',day)):
            for R in (24,64,128):
                if v<=R: n[name,R]+=1; tot[name,R]+=w
        det.append((*k,r['night'],w,round(own),round(anyp),round(day)))
for x in n: print(x,n[x],'nights',round(tot[x]),'minutes')
for x in det: print(*x)
