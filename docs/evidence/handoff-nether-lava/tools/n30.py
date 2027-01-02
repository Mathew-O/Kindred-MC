import sys,re,collections,glob
from ep import load
a,s,p,x,y,z,r=sys.argv[1],sys.argv[2],sys.argv[3],*map(int,sys.argv[4:8])
L,tick=load(glob.glob(f'z{a}/{s}/*/console.txt')[0])
sp=[];on=None
for i,l in enumerate(L):
    m=re.match(p+r' goal at (\S+) (\S+) (\S+): ',l)
    if m:
        q=tuple(map(int,m.groups())); near=abs(q[0]-x)<=r and abs(q[2]-z)<=r and abs(q[1]-y)<=r
        if near: on=on or [i,i]; on[1]=i
        elif on: sp.append(on); on=None
if on: sp.append(on)
sp=[(tick(u),tick(v),u,v) for u,v in sp if tick(v)-tick(u)>400]
print(sp)
u,v=max(sp,key=lambda t:t[1]-t[0])[2:]
c=collections.Counter();d=collections.Counter()
for l in L[min(t[2] for t in sp):max(t[3] for t in sp)+1]:
    if p in l[:30]:
        c[re.sub(r'-?\d+(\.\d+)?','#',l)[:170]]+=1
for k,n in c.most_common(45): print(n,k)
