import re,sys
from collections import Counter
n,a,b=sys.argv[1],int(sys.argv[2]),int(sys.argv[3]); tick=0;G=Counter();lt=None;lg=None;P=[]
for l in open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace'):
    k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
    if k: tick=int(k[1])
    g=re.search(r'INFO\]: Sol goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
    if g and a<=tick<=b:
        lab=re.sub(r'-?\d+','#',g[4])[:95]
        if lt is not None: G[lg]+=tick-lt
        lt=tick;lg=lab
        if not P or tick-P[-1][0]>=300: P.append((tick,tuple(map(int,g.groups()[:3]))))
print('==',n,a,b); [print('  ',v,k) for k,v in G.most_common(7)]; print('   path',P[:18])
