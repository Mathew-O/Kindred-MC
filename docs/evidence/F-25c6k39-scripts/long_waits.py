import sys,re,collections
sys.path.insert(0,sys.argv[1]); from tl import load
# a night with no storm is at most about 11,000 ticks: a wait for daylight over 12,000, no gap over 1,200, needs a storm by day
for b in ('c72','c73','c74'):
    tot=0;hist=[]
    for s in ('101','202','20261030','303','31102026','404','505','606','707','8675309'):
        L,tick=load('d',b,s)
        for p in ('Kindred','Sol','Echo'):
            w=[tick(i) for i,l in enumerate(L) if l.startswith(p+' native_wait COMPLETED [Wait for daylight]')]
            a=None;prev=None;n=0
            for t in w+[10**9]:
                if prev is None or t-prev>1200:
                    if a is not None:
                        hist.append(prev-a)
                        if prev-a>11200: print(b,s,p,a,prev,'length',prev-a,'waited min',round(n*80/1200)); tot+=(prev-a-10900)
                    a=t;n=0
                prev=t;n+=1
    hist.sort(); print(b,'spells',len(hist),'longest',hist[-8:],'beyond a night, player minutes',round(tot/1200))
