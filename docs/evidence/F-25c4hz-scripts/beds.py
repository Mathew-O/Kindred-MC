"""Nights in which a player's bed was refused where it would set it down: how often, whether it slept that night, and how long it waited for day; and nights with its bed down and no sleep."""
from slow2 import *
A=[];B=[];nights=0
for b in('c16a','c16b','c17','c18','c19'):
  for d in sorted(Path('../a/'+b).iterdir()):
    try: L,r=lines(b,d.name)
    except Exception: continue
    for p in('Echo','Sol','Kindred'):
      own=[(t,x[len(p)+1:]) for t,x in L if x.startswith(p+' ')]
      G=[(t,x) for t,x in own if x.startswith('goal at')]
      def waited(t): return sum(v-u for (u,x),(v,_) in zip(G,G[1:]) if t<=u<=t+11000 and 'Wait for daylight' in x)
      ref=[(t,x) for t,x in own if re.match(r'native_bed (BLOCKED|FAILED)',x)]
      last=-1e9
      for t,x in ref:
        if t-last<11000: continue
        last=t; dn=next((u for u,y in own if t<u<=t+11000 and y.startswith('native_bed COMPLETED')),None); sl=next((u for u,y in own if t<u<=t+11000 and 'Asleep in' in y),None)
        A.append((b,d.name,p,round(t),re.sub(r'\[.*','',x[11:])[:70],dn and round(dn-t),sl and round(sl-t),round(waited(t)) if not sl else 0))
print('nights with a set-down refused',len(A),'; bed never down after',sum(a[5] is None for a in A),'; no sleep',sum(a[6] is None for a in A)); Z=[a for a in A if a[6] is None]; print('waited',round(sum(a[7] for a in Z)/1200,1),'min in them'); [print(' ',a) for a in Z[:30]]
import collections; print(collections.Counter(a[4] for a in A).most_common(6))
