"""The same ores by trips: walks to one ore less than 400 ticks apart are one trip. What stopped each trip, how near it came, and whether it came nearer than the trip before."""
from whyore import *
from whyore2 import kind
def stop(b,s,p,c,trip,L):
  q=tuple(map(int,c.split(', '))); v=trip[-1]
  # a refusal of the same walk within 60 ticks of its last end, said without a goal line of its own
  t0=v[1]+(v[3][1] if v[3] else 0); why=None
  for t,x in L[v[4]+1:]:
    if t>t0+60: break
    if x.startswith(p+' native_goto BLOCKED') and 'Back to where it saw iron ore at '+c in x: why=x; break
  k,d=kind(b,s,p,c,v,L)
  if why or k.startswith('refused'):
    r=why or v[3][2]
    k='no route on' if 'No walkable' in r else 'route blocked or under water' if 'Route to' in r else 'its breath' if 'breath' in r else 'refused otherwise'
  return k,d
if __name__=='__main__':
  O=ores(); random.seed(1228); S=set(id(o) for o in random.sample(O,40)); N=collections.Counter(); M=collections.Counter(); B=collections.Counter(); B4=collections.Counter(); legs=0; ntr=0; nearer=collections.Counter(); late=collections.Counter()
  for o in O:
    b,s,p,c,v=o; L,_=lines(b,s); trips=[]
    for a in v:
      if trips and a[1]-(trips[-1][-1][1]+(trips[-1][-1][3][1] if trips[-1][-1][3] else 0))<400: trips[-1].append(a)
      else: trips.append([a])
    K=collections.Counter(); best=None
    for n,t in enumerate(trips):
      k,d=stop(b,s,p,c,t,L); m=sum(min(a[3][1],600) for a in t if a[3])/1200
      K[k]+=m+.001; N[k]+=1; M[k]+=m; ntr+=1
      if n>=2: late[k]+=m
      if d is not None:
        if best is not None: nearer['came nearer than any before' if d<best-3 else 'no nearer']+=1
        best=d if best is None else min(best,d)
    top=K.most_common(1)[0][0]; B[top]+=1; B4[top]+=id(o) in S
  print('ores',len(O),'trips',ntr,'| later trips:',dict(nearer))
  for k,n in N.most_common(): print(f'{k:34} trips {n:4} minutes {M[k]:6.1f} (from the third trip on {late[k]:5.1f}) | the ore\'s main cause {B[k]:4}, of the forty {B4[k]:3}')
