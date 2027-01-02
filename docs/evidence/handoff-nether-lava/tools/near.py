import tab,re,collections
from ep import load
for r in sorted(tab.R,key=lambda r:r['off']):
  if r['off']>6: break
  L,t=load(f"{r['b']}/{r['s']}/{r['s']}/console.txt"); p=r['p']; out=None
  for i,l in enumerate(L):
    if t(i)>r['last'] and l.startswith(p+' ') and re.search('steps through the portal|died at|native_goto COMPLETED \[Walk into',l): out=(t(i)-r['last'],l[:60]); break
  print('@',r['b'],r['s'],p,r['t0'],round(r['min'],1),r['why'],'ed',r['ed'],r['goal'][:60],'->',out)
