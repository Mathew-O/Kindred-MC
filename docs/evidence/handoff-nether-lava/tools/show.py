import re,sys
from ep import load
b,s,p,a,z=sys.argv[1:6]; L,tick=load(f'{b}/{s}/{s}/console.txt'); a=int(a);z=int(z); last=None;c=0
for i,l in enumerate(L):
  if not re.match(r'(?:F-\S+(?: entry)?:? )?'+p+r'\b',l): continue
  t=tick(i)
  if not a<=t<=z: continue
  if re.search('food floor|memory|asked again|record written|picked up|out of its sight|scan budget',l): continue
  k=re.sub(r'-?\d+(\.\d+)?','#',l)
  if k==last: c+=1; continue
  if c: print('      x',c+1)
  c=0;last=k; print(t,l[:230])
