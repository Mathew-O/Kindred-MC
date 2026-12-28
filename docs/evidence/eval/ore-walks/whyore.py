"""Forty ores walked back to three times or more and never got, by lot: how each walk ended, and what the player did at its end."""
import io,contextlib,random,sys
from slow2 import *
import math
P=('Echo','Sol','Kindred')
def ores():
  out=[]
  for b in('c16a','c16b','c17','c18'):
    for d in sorted(Path(f'../a/{b}').iterdir()):
      s=d.name
      if not s.isdigit(): continue
      L,r=lines(b,s)
      for p in P:
        V=collections.defaultdict(list); mined=[]; cur=None
        for i,(t,x) in enumerate(L):
          if not x.startswith(p+' '): continue
          m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): .*Back to where it saw iron ore at (-?\d+, -?\d+, -?\d+)',x)
          if m:
            if cur and cur[0]==m[4] and cur[3] is None: continue
            cur=[m[4],t,tuple(map(int,m.group(1,2,3))),None,i]; V[m[4]].append(cur); continue
          m=re.match(p+r' native_goto (\w+):? ?(.*?)\[Back to where it saw iron ore at (.*?)\]',x)
          if m and cur and cur[0]==m[3] and cur[3] is None: cur[3]=(m[1],round(t-cur[1]),m[2][:70]); cur[4]=i; continue
          m=re.match(p+r' native_break COMPLETED .*[Mm]ine iron ore at (-?\d+, -?\d+, -?\d+)',x)
          if m: mined.append(tuple(map(int,m[1].split(', '))))
        for c,v in V.items():
          q=tuple(map(int,c.split(', ')))
          if len(v)>=3 and not any(math.dist(k,q)<=3 for k in mined): out.append((b,s,p,c,v))
  return out
def after(b,s,p,v,q,n=5):
  L,_=lines(b,s); out=[]; prev=None
  for t,x in L[v[4]+1:]:
    if not x.startswith(p+' '): continue
    m=re.match(p+r' (goal at (-?\d+) (-?\d+) (-?\d+): (.*)|native_\w+ BLOCKED.*|died.*)',x)
    if not m: continue
    k=re.sub(r'-?\d+','#',m[5] or m[1])
    if k==prev: continue
    prev=k; out.append(((f'd{math.dist((int(m[2]),int(m[3]),int(m[4])),q):.0f} ' if m[2] else '')+(m[5] or m[1]))[:150])
    if len(out)>=n: break
  return out
if __name__=='__main__':
  O=ores(); print(len(O),'ores'); random.seed(1228); S=random.sample(O,40)
  for n,(b,s,p,c,v) in enumerate(S):
    q=tuple(map(int,c.split(', ')))
    print(f'## {n} {b} {s} {p} {c}: {len(v)} walks over {round(v[-1][1]-v[0][1])}', dict(collections.Counter((a[3][0]+' '+re.sub(r"-?\d+","#",a[3][2])[:45]) if a[3] else '-' for a in v)))
    for a in (v[0],v[len(v)//2],v[-1]): print('   from d%.0f'%math.dist(a[2],q),a[3][:2] if a[3] else None,'|',' > '.join(after(b,s,p,a,q)))
