"""Every empty crossing's last hold: did the player ever look for game on top in it (an Explore, a walk back to game, a hunt or a fish), by what ended the hold; and meat had by anyone of that game after the hold's end, by distance from the portal and by day."""
import math,pickle,statistics as S
from slow2 import *
MEAT=re.compile(r'^(\w+) picked up (\d+) minecraft:(cooked_)?(beef|porkchop|mutton|chicken|rabbit|cod|salmon|tropical_fish)$')
TOP=re.compile(r'Explore \w+ for (animals|food)|saw game|saw animals|Hunt |Approach |Fish for')
R=[]
for f in('why.pkl','why20.pkl'):
  for q in pickle.load(open(f,'rb')):
    if q['pts'] or not q['hold']: continue
    h=q['hold'][-1]; L,r=lines(q['b'],q['s']); p=q['p']; a,b=h[0]-h[2],h[0]; pos={}; G=[]; meat=[]; por=None
    for t,x in L:
      m=re.match(r'(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)',x)
      if m:
        pos[m[1]]=tuple(map(int,m.group(2,3,4)))
        if m[1]==p:
          if t<=q['t']: por=pos[p]
          if a-2000<=t<=b: G.append((t,pos[p],m[5]))
        continue
      m=MEAT.match(x)
      if m and m[1] in pos and t>=b: meat.append((t-b,pos[m[1]],m[1]))
    if not por: continue
    I=[g for g in G if g[0]>=a] or G[-1:]
    top=sum(1 for g in I if TOP.search(g[2])); D=lambda c:math.hypot(c[0]-por[0],c[2]-por[2])
    how='nothing gained' if 'nothing gained' in h[1][0] else 'whole day' if '12000' in h[1][0] else 'fed, look over' if 'meal' in h[1][0] else 'no step'
    R.append(dict(b=q['b'],s=q['s'],p=p,how=how,top=top,y=max((g[1][1] for g in I),default=None),ticks=h[2],end=q['how'],bar=q['food'],near=sorted((round(D(c)),round(t)) for t,c,_ in meat if D(c)<=320),hand=sum('by hand' in g[2] for g in I),n=len(I)))
for nm,Z in(('fifty games',[r for r in R if r['b']!='c20']),('e40c20',[r for r in R if r['b']=='c20'])):
  print(nm,'holds',len(Z)); 
  for how in('nothing gained','whole day','fed, look over','no step'):
    A=[r for r in Z if r['how']==how]
    if A: print('  ',how,len(A),'| never on top looking',sum(not r['top'] for r in A),'| highest Y under 55',sum((r['y'] or 0)<55 for r in A),'| ticks middle',S.median(r['ticks'] for r in A),'| by hand',sum(r['hand']>0 for r in A))
  for lim in(12000,24000,48000):
    print('   meat by anyone within',lim,'ticks of its end: within 160 blocks',sum(any(d<=160 and t<=lim for d,t in r['near']) for r in Z),', 320',sum(any(t<=lim for d,t in r['near']) for r in Z))
if 1:
  for r in R:
    if r['b']=='c20': print(r['s'],r['p'],r['how'],'top',r['top'],'y',r['y'],'hand',r['hand'],'/',r['n'],r['end'],'bar',r['bar'],[x for x in r['near'] if x[1]<=24000][:2])
pickle.dump(R,open('top.pkl','wb'))
