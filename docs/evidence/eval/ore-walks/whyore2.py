"""Every walk back to an ore walked to three times or more and never got: how it ended and how far from the ore, and per ore the end that took most of its walks."""
from whyore import *
def kind(b,s,p,c,v,L):
  q=tuple(map(int,c.split(', '))); i=v[4]; pos=None; nxt=None
  for t,x in L[i:]:
    m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',x)
    if m and (v[3] is None or t>=v[1]) and not (L.index((t,x)) == i if False else False):
      if v[3] is None and 'Back to where it saw iron ore at '+c in x: continue
      pos=tuple(map(int,m.group(1,2,3))); nxt=m[4]; break
  d=round(math.dist(pos,q)) if pos else None
  far='' if d is None else 'at it' if d<=6 else 'near (7-16)' if d<=16 else 'short of it (17+)'
  if v[3] is None:
    n=nxt or ''
    w=('another ore' if 'saw iron ore' in n or 'iron ore at' in n else 'mob' if re.search('fight|outmatched|Back off|Take cover|creeper',n) else 'night' if re.search('shelter|daylight|Hole up|bed',n) else 'water' if 'out of the water' in n else 'another errand')
    return 'taken off it: '+w,d
  if v[3][0]=='CANCELLED': return 'taken off it: '+('mob' if 'hostile' in v[3][2] else 'another errand'),d
  if v[3][0]=='BLOCKED': return ('refused, no route' if 'No walkable' in v[3][2] else 'refused: '+re.sub(r'-?\d+','#',v[3][2])[:40]),d
  return 'done, '+far,d
if __name__=='__main__':
  O=ores(); random.seed(1228); S=set(id(o) for o in random.sample(O,40))
  allk=collections.Counter(); mins=collections.Counter(); by=collections.Counter(); by40=collections.Counter(); nearest=collections.Counter(); hist=collections.Counter(); again=collections.Counter()
  for o in O:
    b,s,p,c,v=o; L,_=lines(b,s); q=tuple(map(int,c.split(', '))); K=collections.Counter(); best=999
    for a in v:
      k,d=kind(b,s,p,c,a,L); K[k]+=1; allk[k]+=1; mins[k]+=min(a[3][1],600) if a[3] else 0
      if d is not None: best=min(best,d)
    top=K.most_common(1)[0][0]; by[top]+=1
    if id(o) in S: by40[top]+=1
    nearest['<=6' if best<=6 else '7-16' if best<=16 else '17-40' if best<=40 else '41+']+=1
    # the sort of end the ore had at least once
    for k in K: hist[k]+=1
  print('walks',sum(allk.values())); 
  for k,n in allk.most_common(): print(f'{k:36} walks {n:5} minutes {mins[k]/1200:6.1f} | ores mostly so {by[k]:4} of {len(O)}, of the forty {by40[k]:3}, ores with one such {hist[k]:4}')
  print('nearest it ever stood after a walk, ores:',dict(nearest))
