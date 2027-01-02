"""For the empty trips at a bar of 13 or less: how far from the portal the player got in its last hold, and after coming home its first food picked up, when and how far off, or its death."""
import math, sys, statistics as S
BAR=int(sys.argv[1]) if len(sys.argv)>1 else 13 # 20: every bar
from trips import *
FOOD=re.compile(r'picked up (\d+) minecraft:(cooked_)?(beef|porkchop|mutton|chicken|rabbit|cod|salmon|bread|apple|golden_apple|carrot|potato|baked_potato|melon_slice|sweet_berries|beetroot|tropical_fish)$')
A=[q for q in pickle.load(open('why.pkl','rb')) if q['pts']==0 and q['food']<=BAR]; far=[]; held=[]; out=[]
for q in A:
  L,r=lines(q['b'],q['s']); p=q['p']; P=[(t,int(m[1]),int(m[3])) for t,x in L for m in [re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): ',x)] if m]
  if q['hold']:
    e,_,n=q['hold'][-1]; por=[z for z in P if q['life']<=z[0]<=q['t']]; w=[z for z in por if e-n<=z[0]<=e]
    if w: far.append(max(math.dist(z[1:],por[-1][1:]) for z in w)); held.append(n)
  if q['how']!='home': continue
  at=next((z[1:] for z in P if z[0]>=q['end']),None); res=('neither',L[-1][0]-q['end'],None)
  for t,x in L:
    if t<q['end'] or not x.startswith(p+' '): continue
    if FOOD.search(x): z=[z for z in P if q['end']<=z[0]<=t]; res=('food',t-q['end'],math.dist(at,z[-1][1:]) if at and z else None); break
    if x.startswith(p+' died at'): res=('died',t-q['end'],None); break
  out.append(res)
print('holds',len(far),'farthest off, middle',round(S.median(far)),'under 113:',sum(x<113 for x in far),'ticks held, middle',S.median(held))
f=[o for o in out if o[0]=='food']; print(collections.Counter(o[0] for o in out),'food after, middle',round(S.median(o[1] for o in f)),'off, middle',round(S.median(o[2] for o in f)),'113 or more:',sum(o[2]>=113 for o in f))
