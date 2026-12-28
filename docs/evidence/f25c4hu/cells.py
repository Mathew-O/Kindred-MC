from sorts import *
print('----')
for x in sp:
    c=cause(x['h'][4])
    if not c.startswith('tunnel'): continue
    D={'dig toward':collections.Counter(),'other':collections.Counter()}
    for t,q,k,_ in x['P']['g']:
        if x['s']<=t<=x['e'] and MV.search(k): D['dig toward' if k.startswith('dig toward') else 'other'][q]+=1
    a,b=D['dig toward'],D['other']; same=sum(min(a[q],b[q]) for q in a)
    print(*x['w'],x['s'],'tunnel given at',a.most_common(2),'of',sum(a.values()),'way at',b.most_common(2),'of',sum(b.values()))
