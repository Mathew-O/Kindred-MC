"""What each of the six went through before its last crossing: its hold, its meals in it with the bar and health they were begun at, food picked up after, deaths between. four.py a17"""
from cr import read
import re,sys
W=[('101','Sol',199118),('20261030','Echo',257993),('404','Kindred',79754),('404','Echo',282109),('404','Echo',101905),('707','Kindred',147782)]
for s,p,t in W:
    L,tick,X,H=read(sys.argv[1],s); x=next(x for x in X if x['p']==p and x['t']==t); h=x['hold']
    print('\n##',s,p,'crossed',t,'food',x['food'],'hp',x['hp'],'|',x['fate'],x['t1']-t,'later | its hold',h['ticks'],'ticks to',h['t1'],'food',h['food'],'to eat',h['eat'],'|',h['end'],'| ate',h['ate'])
    lo=h['t1']-h['ticks']-100; bag=None; last=None; hp=None
    for i,l in enumerate(L):
        if p not in l[:40]: continue
        now=tick(i)
        if now<lo or i>x['i1']+2: continue
        m=re.search(r'health ([\d.]+)',l); hp=m[1] if m else hp
        q=None
        if re.search(r'picked up \d+ minecraft:(beef|porkchop|mutton|chicken|rabbit|cod|salmon|cooked|rotten|bread|apple|carrot|potato|sweet)',l) or 'native_eat' in l or ' died at' in l or re.search(r'one look for animals|own look (first|over)|crossing held|goes home for food|gets no nearer|steps through the portal|F-25c4ea1|food in the bag',l): q=l
        if q and q[:70]!=last: print('  ',now-t,'(hp',hp,')',q[:230]); last=q[:70]
