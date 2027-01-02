"""Tracker conflicts between rows: every row of both sides once, in ID order; a row on both sides is printed and taken from the side named."""
import re,sys
p='docs/feature-spec.md'; take=dict(a.split('=') for a in sys.argv[1:]); L=open(p).read().split('\n'); out=[]; i=0
def key(r): return [int(x) if x.isdigit() else x for x in re.findall(r'\d+|[a-z]+',r.split('|')[1].strip()[2:])]
while i<len(L):
  if not L[i].startswith('<<<<<<<'): out.append(L[i]); i+=1; continue
  m=L.index('=======',i); z=next(k for k in range(m,len(L)) if L[k].startswith('>>>>>>>')); o,t=L[i+1:m],L[m+1:z]; R={}
  for s,rows in(('o',o),('t',t)):
    for r in rows:
      d=r.split('|')[1].strip()
      if d in R and R[d][1]!=r:
        w=take.get(d); print('BOTH',d,'->',w); print('  o',R[d][1][:260]); print('  t',r[:260])
        if w=='o': continue
      R[d]=(s,r)
  out+=[r for _,r in sorted(R.values(),key=lambda x:[(isinstance(k,str),k) for k in key(x[1])])]; i=z+1
open(p,'w').write('\n'.join(out))
