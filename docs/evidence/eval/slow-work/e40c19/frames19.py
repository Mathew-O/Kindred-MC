"""Every frame given up in e40c19 with obsidian in it: how much, why, from where, and the ticks to that player's next lit portal."""
from slow2 import *
import math
tot=0
for d in sorted(Path('../a/c19').iterdir()):
  s=d.name
  L,r=lines('c19',s)
  for p in('Echo','Sol','Kindred'):
    casts=[];give=[];lit=[]
    for t,x in L:
      m=re.match(p+r' native_cast COMPLETED \[Cast obsidian at (-?\d+), (-?\d+), (-?\d+)\]',x)
      if m: casts.append((t,tuple(map(int,m.groups())))); continue
      if re.match(p+r' goal at .*Done: the Nether portal is built and lit',x): lit.append(t)
      m=re.search(p+r' gives up the frame site at (-?\d+), (-?\d+), (-?\d+)(.*)',x)
      if m: give.append((t,tuple(map(int,m.group(1,2,3))),m[4]))
    seen=set()
    for t,o,w in give:
      if (o,) in seen: continue
      c={q for u,q in casts if u<=t and abs(q[1]-o[1]-2)<=2 and abs(q[0]-o[0])+abs(q[2]-o[2])<=3}
      if len(c)<3: continue
      nx=min((u for u in lit if u>t),default=None); end=L[-1][0]
      frm=re.search(r'from (-?\d+), (-?\d+), (-?\d+)',w); q=tuple(map(int,frm.groups())) if frm else None
      why=re.sub(r'.*refused: ','refused: ',w) if 'refused' in w else w
      print(s,p,round(t),'cast',len(c),'|',re.sub(r' from -?\d.*','',why)[:60],'| off',round(math.dist(q,o)) if q else None,'dy',q[1]-o[1] if q else None,'| next lit',round(nx-t) if nx else f'never ({round(end-t)} to the end)')
