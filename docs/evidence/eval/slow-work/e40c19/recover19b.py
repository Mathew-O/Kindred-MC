"""Waits of 600 ticks or more with hunger at 17 or less said within 1,200 ticks before, and no meal in them: by health and by day or night, and what came after."""
import io,contextlib,re
with contextlib.redirect_stdout(io.StringIO()): import recover19 as R
from slow2 import *
from collections import Counter,defaultdict
C={};m=Counter();n=Counter();g=defaultdict(set);nxt=Counter();dead=Counter();B=Counter()
for b,s,p,t0,d,A,Z in R.rows:
  if d<600 or not A or A[1]>=18 or A[2]>1200: continue
  if (b,s) not in C: C[b,s]=lines(b,s)[0]
  z=[(t,x) for t,x in C[b,s] if x.startswith(p+' ')]
  if any(re.search(r'native_eat COMPLETED',x) for t,x in z if t0-A[2]<=t<=t0+d+300): continue
  day='night' if 13000<=t0%24000<23000 else 'day'
  k=('10+' if A[0]>=10 else '<10',day); m[k]+=d/1200;n[k]+=1;g[k].add((b,s)); B[b]+=d/1200; g['all'].add((b,s)); g[b].add(s)
  e=t0+d; G=[(t,re.sub(r'-?\d+','#',re.sub(r'.*goal at \S+ \S+ \S+ ','',x))) for t,x in z if ' goal at ' in x and t>=e and 'Hole up' not in x]
  if G: nxt[re.sub(r'^\w+: (\w+: )?','',G[0][1])[:60]]+=1
  if any(' died at ' in x for t,x in z if e<=t<=e+1200): dead[k]+=1
print('all',sum(n.values()),'waits',round(sum(m.values()),1),'min',len(g['all']),'games')
for k in m: print(k,n[k],round(m[k],1),len(g[k]),'dead within 1,200 after',dead[k])
print({b:(round(v,1),len(g[b])) for b,v in B.items()}); [print(' ',v,k) for k,v in nxt.most_common(12)]
