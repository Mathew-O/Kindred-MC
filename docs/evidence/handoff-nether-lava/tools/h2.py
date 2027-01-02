# for each of the let-through holds of the hungry crossings that died: what it did (goal labels by ticks), food floor reasons, animals/water seen
import re,sys,collections
from cr import read,SEEDS
from h1 import lab
a=sys.argv[1]
for s in SEEDS:
    L,tick,X,H=read(a,s)
    for x in X:
        if not(x['held'].startswith('none') and x['food']<18 and x['fate'].startswith('DIED')): continue
        h=x['hold']; p=x['p']; i0=h['i0'] if h else x['i']-4000; t0=tick(i0)
        g=collections.Counter();ff=collections.Counter();other=collections.Counter();cur=None;ct=None
        for i in range(i0,x['i']+1):
            l=L[i]
            m=re.match(p+r' goal at \S+ \S+ \S+: (.*)',l)
            if m:
                t=tick(i)
                if cur: g[cur]+=t-ct
                cur=lab(re.sub(r'^.*? - ','',m[1]));ct=t
            m=re.match(p+r' food floor: \d+ of \d+ edible, (.*?) \(F',l)
            if m: ff[re.sub(r'-?\d+, -?\d+, -?\d+','',m[1])[:70]]+=1
        d=x['t']-(h['t1'] if h else t0)
        print(f"\n### {s} {p} crosses {x['t']} food {x['food']} hp {x['hp']}; hold {h and (h['t0'],h['t1'],h['end'],h['ticks'])}; {d} after; {x['fate']} {x['t1']-x['t']} later: {x.get('why','')[:200]}")
        print('  goals:',[(v,k) for k,v in g.most_common(9)]);print('  floor:',ff.most_common(6))
