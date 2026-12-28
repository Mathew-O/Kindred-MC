"""F-25c4ea1 (c)'s price: ways home at food 6 or less, by life; the ones main gave up on a clock left running, which (c) would send home; the hold after a way home. price.py RUN_FOLDER..."""
import re,sys,statistics as st
from pathlib import Path
from ea4 import holds,SEEDS,C,NAMES
import json
real=[];stale=[];after=[];games=0
for run in sys.argv[1:]:
    for s in SEEDS:
        games+=1; f=Path(run)/s; total=json.loads((f/'eval-result.json').read_text())['ticksRun']; raw=list(C.M.lines(f)); tick=C.M.clock(raw,total); L=[(tick(t),x) for t,x in raw]; H=holds(f); P=C.read(f)
        def stuck(p,a,b): return sum(m*max(0,min(b,y)-max(a,x))/(y-x) for c,q,x,y,m,_ in P if q==p and y>x)
        for p in NAMES:
            n=0; came=None; home=None; visit=None
            for t,x in L:
                if not x.startswith(p+' '): continue
                if ' died at ' in x: n=0; came=home=None
                elif ' steps through the portal from overworld' in x:
                    came=t; food=int(re.search(r'food (\d+)',x)[1]); visit=None
                elif ' goes home for food' in x:
                    food=int(re.search(r'nothing to eat, food (\d+)',x)[1])
                    if food<=6 and visit is None: n+=1; visit=(t,food,n)
                elif ' gets no nearer home' in x and came is not None and t-came<1500:
                    food0=food; stale.append((Path(run).name,s,p,round(t),round(t-came),food0,n+1)); 
                elif ' steps through the portal from the_nether' in x or ' steps through the portal from nether' in x:
                    if visit:
                        h=next((h for h in H if h['p']==p and h['b']>t and h['a']>=t-200),None); d=next((u for u,y in L if u>t and y.startswith(p+' died at ')),1e12)
                        gap=round(h['a']-t) if h else None; ok=h and h['a']<d
                        real.append((Path(run).name,s,p,round(t),visit[1],visit[2],h['ticks'] if ok else 0,round(stuck(p,h['a'],h['b']),1) if ok else 0,h['end'][:30] if ok else ("died %d later"%(d-t) if d<1e11 else "none to the end")))
                    visit=None; came=None
print(games,'games; home at food 6 or less:',len(real),'of them a second time or more in one life:',sum(r[5]>1 for r in real))
for r in real: print('  ',*r)
w=[r for r in real if r[6]]; print('holds after:',len(w),'minutes median %.1f mean %.1f; stuck minutes in them mean %.2f'%(st.median(r[6]/1200 for r in w),st.mean(r[6]/1200 for r in w),st.mean(r[7] for r in w)))
print('given up on a stale clock:',len(stale)); [print('  ',*r) for r in stale]
print('price: %d x %.2f / %d games = %.2f stuck minutes a game, %.1f minutes held a game'%(len(stale),st.mean(r[7] for r in real),games,len(stale)*st.mean(r[7] for r in real)/games,len(stale)*st.mean(r[6] for r in real)/1200/games))
