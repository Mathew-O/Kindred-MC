# after the hold: when food, items held, eats, own look, deaths; before: animals seen in the hold but not got; every food floor / water known
import re,sys,collections
from cr import read,SEEDS
a=sys.argv[1]
for s in SEEDS:
    L,tick,X,H=read(a,s)
    for x in X:
        if not(x['held'].startswith('none') and x['food']<18 and x['fate'].startswith('DIED')): continue
        h=x['hold'];p=x['p'];i0=h['i0'] if h else x['i']-40000
        pk=collections.Counter();eat=0;water=set();rod=set();died=[];foodl=[]; string=0
        W=[];
        for i in range(0,x['i']+1):
            l=L[i]
            if not l.startswith(p) and p not in l[:30]: continue
            m=re.search(r'picked up (\d+) minecraft:(beef|porkchop|mutton|chicken|rabbit|cod|salmon|apple|bread|sweet_berries|carrot|potato|string|rotten_flesh)\b',l)
            if m and i>=i0: pk[m[2]]+=int(m[1])
            if m and m[2]=='string': string+=int(m[1])
            if 'Craft fishing rod' in l: W.append((tick(i),'rod'))
            m=re.search(r'water (\d+) off; a rod (\w+)',l)
            if m: W.append((tick(i),m[0]))
            if ' died at' in l and i>=i0: died.append(tick(i))
            if i>=i0 and re.search(r'native_(eat) COMPLETED',l): eat+=1
        print(s,p,x['t'],'| picked',dict(pk),'| meals',eat,'| died between',died,'| string ever',string,'| water/rod',W[-4:])
