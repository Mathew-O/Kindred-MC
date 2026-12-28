"""What being walked off its water cost: from the watchdog's move until it fished again (a fishing ended) or ate, and what happened until then."""
import re,pickle
from win import L
C=pickle.load(open('casts.p','rb')); G=re.compile(r'^(\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
W=[('c18','202','Echo',46900),('c18','202','Echo',50500),('c18','202','Echo',75240),('c18','202','Echo',88880),('c18','202','Echo',95980),('c18','606','Kindred',278160),('c18','707','Kindred',195380),('c17','202','Echo',276880),('c17','20261030','Echo',225820)]
for b,s,p,t in W:
    ev,r=L(b,s); e=t+3600
    off=next(u for u,x in ev if u>=e-60 and (m:=G.match(x)) and m[1]==p and 'try elsewhere' in m[5])
    fish=next((u for u,x in ev if u>off+20 and (m:=G.match(x)) and m[1]==p and m[5].split(' - ')[-1].startswith('Fish for food')),None)
    ate=next((u for u,x in ev if u>off and x.startswith(p+' native_eat COMPLETED')),None)
    land=next((c[4] for c in C if c[:3]==(b,s,p) and c[4]>off+100 and any(i in('cod','salmon') for i in c[8])),None)
    d=[q['tick'] for q in r['players'][p]['deaths'] if q['tick']>off][:1]
    k=min([z for z in(fish,ate) if z] or [None],key=lambda z:z or 9e9)
    g=[]
    for u,x in ev:
        m=G.match(x)
        if m and m[1]==p and off<=u<=(k or off+6000):
            q=re.sub(r'-?\d+, -?\d+, -?\d+','#',re.sub(r' \(tried.*','',m[5])).split(' - ')[-1][:34]
            if not g or g[-1]!=q: g.append(q)
    f=[re.search(r'food (\d+)',x)[1] for u,x in ev if x.startswith(p) and off-3000<=u<=off and re.search(r'food (\d+)\D',x)][-1:]; hurt=[x[:80] for u,x in ev if off<=u<=(k or off+6000) and x.startswith(p+' fight starts')]
    print(b,s,p,'off at',off-e,'| fishes again',fish and fish-off,'ate',ate and ate-off,'next fish landed',land and land-off,'| next death',d and d[0]-off,'| end of game' ,r['ticksRun']-off,'| food',f,'fights',len(hurt),'|',g[:9])
