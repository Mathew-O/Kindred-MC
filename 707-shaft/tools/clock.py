"""By the console's clock and the run's own rate: time in the corridor, and each unbroken stretch on a water step."""
import re,sys,json
from collections import Counter
W=re.compile(r'of the water|in deep water',re.I)
for a in sys.argv[1:]:
    d=f'tw/out/{a}-stage/707-r1/'; sec=None;day=0;R=[]; T=[];tk=None
    for l in open(d+'console.txt',errors='replace'):
        m=re.match(r'\[(\d+):(\d+):(\d+)\]',l)
        if m:
            s=int(m[1])*3600+int(m[2])*60+int(m[3])
            if sec is not None and s<sec-40000: day+=86400
            sec=s
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: T.append((sec+day,int(k[1])))
        g=re.search(r'INFO\]: (Sol|Kindred|Echo) goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if g: R.append((sec+day,g[1],tuple(map(int,g.groups()[1:4])),g[5]))
    rate=(T[-1][1]-T[0][1])/max(1,T[-1][0]-T[0][0]); print(f'== {a}: about {rate:.0f} ticks a second')
    S=[r for r in R if r[1]=='Sol']; c=0
    for x,y in zip(S,S[1:]):
        p=x[2]
        if -14<=p[0]<=-10 and 54<=p[1]<=61 and 54<=p[2]<=66: c+=y[0]-x[0]
    print(f'   Sol in the corridor {c} s by the clock, about {c*rate:.0f} ticks')
    for who in('Sol','Kindred','Echo'):
        Q=[r for r in R if r[1]==who]; run=None;out=[]
        for x,y in zip(Q,Q[1:]):
            if W.search(x[3]):
                run=run or x
                if not W.search(y[3]):
                    if y[0]-run[0]>=3: out.append((y[0]-run[0],round((y[0]-run[0])*rate),run[2],run[3][-55:]))
                    run=None
        if out: print('   ',who,'water steps of 3 s or more:',sorted(out,reverse=True)[:6])
