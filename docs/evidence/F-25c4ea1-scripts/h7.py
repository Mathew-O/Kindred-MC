# holds given up: from the first meal begun at a bar of 17+ (it had food in its bag then) to the hold's end; share of hold time in the climb out
from cr import read,SEEDS
import re,collections,bisect
c=collections.Counter()
for a in('a16','b16'):
  for s in SEEDS:
    L,tick,X,H=read(a,s); T=[tick(i) for i in range(0,len(L),50)]
    for h in H:
      if h['end']=='died' or not h['ticks']: continue
      gu=h['end'].startswith('let through'); p=h['p']; i0=max(0,bisect.bisect_left(T,h['t1']-h['ticks'])*50-60); food=None; first=None;cur=None;ct=None;climb=0;y0=None
      for i in range(i0,h['i1']+1):
        l=L[i]
        if not (l.startswith(p) or l.startswith('F-25c') and p in l[:20]): continue
        m=re.match(p+r' goal at \S+ (\S+) \S+: (.*)',l)
        if m:
          t=tick(i)
          if y0 is None: y0=int(m[1])
          if cur and 'Climb out' in cur: climb+=t-ct
          cur=m[2];ct=t
        m=re.search(r'\bfood (\d+)',l) if 'crossing held' in l or 'food floor' in l else None
      ms=[(int(m[1]),int(m[2])) for m in re.finditer(r'\(food (\d+) to (\d+)\)',h['ate'])]
      # when: the eats inside the hold in order
      e=[i for i in range(i0,h['i1']+1) if L[i].startswith(p+' native_eat COMPLETED')]
      j=next((k for k,(x,y) in enumerate(ms) if x>=17),None)
      k='given up' if gu else 'fed'
      c[a,k,'n']+=1;c[a,k,'ticks']+=h['ticks'];c[a,k,'climb']+=climb;c[a,k,'began under Y0']+=(y0 or 0)<0
      if gu and j is not None:
        c[a,'given up','a meal at 17+']+=1
        if j<len(e): c[a,'given up','ticks after it']+=h['t1']-tick(e[j])
        nx=[x for x in X if x['p']==p and x['i']>h['i1']][:1]
        if nx and nx[0]['held'].startswith('none') and nx[0]['food']<18 and nx[0]['hold'] is h: print(a,s,p,'crossing',nx[0]['t'],nx[0]['fate'][:20],'meals',ms)
for k,v in sorted(c.items()): print(k,v)
