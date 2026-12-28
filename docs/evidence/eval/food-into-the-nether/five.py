import pickle,re,sys
from slow2 import *
want={('31102026','Kindred',170420),('404','Sol',272887),('505','Kindred',179323),('606','Echo',109876),('8675309','Sol',98789)}
for q in pickle.load(open('why20.pkl','rb')):
  if (q['s'],q['p'],round(q['t'])) not in want: continue
  h=q['hold'][-1]; b=h[0]; p=q['p']; L,r=lines(q['b'],q['s'])
  print(f"\n######## {q['s']} {p} {round(q['t'])}: hold ends {round(b)}, began {round(b-h[2])}, world hour at end about {round(b)%24000}")
  last=None;n=0
  for t,x in L:
    if not x.startswith(p+' ') or not max(b-2600,0)<=t<=b+300: continue
    x=x[len(p)+1:]
    if re.search('memory|record written|cost:|chronicle|F-22c162|picked up|keeps rotten|cannot make|found minecraft',x): continue
    k=re.sub(r'-?\d+(\.\d+)?','#',x)
    if k==last: n+=1; continue
    if n: print('        ... x',n+1)
    n=0;last=k; print('  ',round(t-b),x[:240])
