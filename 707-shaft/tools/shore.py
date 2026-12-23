"""shore.py NAME...: how near Sol's goal lines come to the shore of the base's two deaths (36, 32, 5) within 1,200 ticks of leaving the portal, and over the whole stay."""
import re,sys,math
for n in sys.argv[1:]:
    t=0;k0=left=None;A=[];B=[];up=None
    for l in open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace'):
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: t=max(t,int(k[1]))
        if k0 is None and 'Sol has made the advancement [We Need to Go Deeper]' in l: k0=t
        if k0 is None: continue
        if re.search(r'\]: Sol died at',l): break
        m=re.search(r'\]: Sol goal at (-?\d+) (-?\d+) (-?\d+): ',l)
        if not m: continue
        p=tuple(map(int,m.groups()))
        if left is None and max(abs(p[0]-8),abs(p[2]-6))>5: left=t
        d=math.dist(p,(36,32,5)); B.append((d,t-k0,p))
        if left is not None and t-left<=1200: A.append((d,t-left,p))
    f=lambda x: 'none' if not x else '%.0f off at +%d, %s'%min(x)
    print(n,'| within 1,200 of leaving:',f(A),'| whole stay:',f(B))
