import re,sys
from collections import Counter
for n in sys.argv[1:]:
    tick=0;rows=[];beg=None;G=Counter();lt=None;lg=None;lastdig=[]
    for l in open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace'):
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: tick=int(k[1])
        if re.search(r'Sol dig down to the portal: begun',l): beg=tick; lastdig=[(tick,None)]; G=Counter(); lt=None
        g=re.search(r'INFO\]: Sol goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if g and beg is not None:
            y=int(g[2]); lab=re.sub(r'-?\d+','#',g[4]).split(' - ')[-1][:44]
            if lt is not None: G[lg]+=tick-lt
            lt=tick;lg=lab; rows.append((tick,y))
    if not rows: print(n,'no dig'); continue
    r=[x for x in rows if x[0]>=beg]; top=r[0][1]; low=min(y for _,y in r); tl=next(t for t,y in r if y==low)
    print(n,f'last dig begun tick {beg} at Y {top}; lowest Y {low} at tick {tl}; {(tl-beg)/max(1,top-low):.0f} ticks a level |',G.most_common(5))
