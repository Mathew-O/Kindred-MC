from slow3 import *
U=[];
for b in('c16a','c16b','c17'):
  for s in SEEDS:
    L,r=lines(b,s)
    for p in PL:
      lit=r['players'][p]['stages'].get('portal_lit'); C=[]
      for t,x in L:
        m=re.match(p+r' native_cast COMPLETED \[Cast obsidian at (-?\d+), (-?\d+), (-?\d+)',x)
        if m: C.append((t,tuple(map(int,m.groups()))))
        m=re.search(p+r' gives up the frame site at (-?\d+), (-?\d+), (-?\d+)(?: from [^:]*)?: (.*)',x)
        if m:
          at=tuple(map(int,m.group(1,2,3))); w=m[4]; c=re.search(r'cannot clear (-?\d+), (-?\d+), (-?\d+) \(Block\{minecraft:(\w+)',w); ref=re.search(r'refused: (\w+)(?: \(([\d.]+))?',w)
          ob=len({q for u,q in C if u<=t and t-u<40000 and math.dist(q,at)<=6}); after=len({q for u,q in C if u>t and (not lit or u<=lit)})
          U.append((b,s,p,round(t),ob,after,(int(c[2])-at[1]) if c else None,c[4] if c else w[:32],ref and ref[1],ref and ref[2],round((lit or r['ticksRun'])-t),bool(lit)))
for u in U: print(*u)
print('by up offset',collections.Counter((u[6],u[8]) for u in U if u[6] is not None))
