"""What two rules would save and cost: over every ore walked back to three times or more, got or not."""
import whyore
from whyore import *
from whyore3 import stop
def allores():
  # as ores(), with those got in the end too, and when
  out=[]
  for b in('c16a','c16b','c17','c18'):
    for d in sorted(Path(f'../a/{b}').iterdir()):
      s=d.name
      if not s.isdigit(): continue
      L,_=lines(b,s)
      for p in P:
        mined=[(t,tuple(map(int,m[1].split(', ')))) for t,x in L for m in [re.match(p+r' native_break COMPLETED .*[Mm]ine iron ore at (-?\d+, -?\d+, -?\d+)',x)] if m]
        out.append((b,s,p,mined))
  return out
if __name__=='__main__':
  M={(b,s,p):m for b,s,p,m in allores()}
  src=open('whyore.py').read().replace("if len(v)>=3 and not any(math.dist(k,q)<=3 for k in mined)","if len(v)>=2"); g={'__name__':'x'}; exec(compile(src,'w','exec'),g); O=g['ores']()
  res={}
  far=near=0
  for o in O:
    b,s,p,c,v=o; L,_=lines(b,s); q=tuple(map(int,c.split(', '))); trips=[]
    for a in v:
      if trips and a[1]-(trips[-1][-1][1]+(trips[-1][-1][3][1] if trips[-1][-1][3] else 0))<400: trips[-1].append(a)
      else: trips.append([a])
    got=[t for t,k in M[(b,s,p)] if math.dist(k,q)<=3]
    S=[(*stop(b,s,p,c,t,L),sum(min(a[3][1],600) for a in t if a[3])/1200,t[-1][1]) for t in trips]
    for k,d,m,t in S:
      if k=='no route on' and d is not None:
        if d>40: far+=1
        else: near+=1
    honest={'taken off it: mob','taken off it: night','taken off it: water','taken off it: another errand','taken off it: another ore'}
    for name in('after the 2nd trip stopped by the ground','stopped by the ground and no nearer than before','the 3rd walk'):
      cut=None; best=None; n=0
      for i,(k,d,m,t) in enumerate(S):
        bad=k not in honest
        if name.startswith('after') : n+=bad; hit=n>=2
        elif name.startswith('stopped'): hit=bad and best is not None and d is not None and d>=best-3
        else: n+=len(trips[i]); hit=n>=3
        if d is not None: best=d if best is None else min(best,d)
        if hit: cut=i; break
      r=res.setdefault(name,[0,0.0,0,0,0.0])
      if cut is not None:
        r[0]+=1; r[1]+=sum(x[2] for x in S[cut+1:]); lost=[g_ for g_ in got if g_>S[cut][3]]; r[2]+=bool(lost); r[3]+=not lost and len(S)>cut+1; r[4]+=0 if lost else sum(x[2] for x in S[cut+1:])
  print('ores walked back to twice or more',len(O),'| no route on: stopped more than 40 off',far,'within 40',near)
  for k,r in res.items(): print(f'{k:50} let be {r[0]:4} ores; walking spared {r[1]:5.1f} min, of it to ores never got after {r[4]:5.1f}; ores got after that moment all the same {r[2]}')
