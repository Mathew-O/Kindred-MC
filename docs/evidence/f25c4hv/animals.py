"""Looks for animals on top: ground covered in the window, how much of it it had been over before, turns, what it saw, when it next ate."""
import re,collections,sys,os
from win import L,R
G=re.compile(r'^(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)'); EX=re.compile(r'(?:Explore|Cut through) (north|south|east|west) for animals')
OPP={'north':'south','south':'north','east':'west','west':'east'}
def look(b,s,p,t0,n=3600,back=12000):
    ev,r=L(b,s); P=[];d=[];eat=None;saw=[];before=set();now=collections.Counter();got=[];rod=None
    for t,x in ev:
        if not x.startswith(p) and f' {p} ' not in x: continue
        m=G.match(x)
        if m and m[1]==p:
            c=(int(m[2])>>4,int(m[4])>>4)
            if t0-back<=t<t0: before.add(c)
            if t0<=t<=t0+n:
                now[c]+=1;P.append((int(m[2]),int(m[3]),int(m[4])))
                e=EX.search(m[5]); 
                if e: d.append(e[1])
        if t>=t0 and eat is None and x.startswith(p+' native_eat COMPLETED'): eat=t-t0
        if t0<=t<=t0+n and re.search(r'saw|in sight|sees',x) and re.search(r'pig|cow|sheep|chicken|rabbit|animal|water',x) and 'goal at' not in x: saw.append((t-t0,x[:150]))
        if t0-3000<=t<=t0+30000 and x.startswith(p+' picked up') and eat is None and re.search('beef|pork|mutton|chicken|rabbit|cod|salmon|apple|bread|melon|berries|flesh|carrot|potato',x): got.append((t-t0,x.split(' up ')[1]))
    turns=sum(1 for a,b_ in zip(d,d[1:]) if a!=b_); opp=sum(1 for a,b_ in zip(d,d[1:]) if OPP[a]==b_)
    path=sum(((a[0]-c[0])**2+(a[2]-c[2])**2)**.5 for a,c in zip(P,P[1:]))
    if not P: return None
    return dict(box=(max(q[0] for q in P)-min(q[0] for q in P),max(q[2] for q in P)-min(q[2] for q in P)),path=round(path),chunks=len(now),seen_before=sum(c in before for c in now),steps=len(P),turns=turns,opposite=opp,ate_after=eat,food=got[-2:],saw=saw[:3],alive=[q['tick']-t0 for q in r['players'][p]['deaths'] if q['tick']>t0][:1])
if __name__=='__main__':
    W=[('20261030','Echo',t) for t in(149520,154920,160720,166680,172920,190120)]+[('31102026','Sol',97760),('8675309','Kindred',175420)]
    for s,p,t in W: print(s,p,t,look('c18',s,p,t))
    print('e40c17: stuck windows in which half the steps or more look for animals, or it fishes half the time')
    import os,pickle
    C=pickle.load(open('casts.p','rb'))
    for s in sorted(os.listdir(R+'c17')):
        if s=='z': continue
        ev,r=L('c17',s)
        for p,q in r['players'].items():
            for w in q['stuck']:
                t=w['tick']-3600; g=[m[5] for u,x in ev if t<=u<=t+3600 for m in [G.match(x)] if m and m[1]==p]
                a=sum('for animals' in k and ('Explore' in k or 'Cut through' in k) for k in g); f=sum(max(0,min(c[4],t+3600)-max(c[3],t)) for c in C if c[0]=='c17' and c[1]==s and c[2]==p)
                if g and a>=len(g)/2: print('  looks',s,p,t,look('c17',s,p,t))
                if f>=1800: print('  fishes',s,p,t,'ticks',f,[ (c[8] or ['-'])[0] for c in C if c[0]=='c17' and c[1]==s and c[2]==p and c[4]>=t and c[3]<=t+3600])
