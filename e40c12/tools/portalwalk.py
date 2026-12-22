"""How near each player came to a portal it was walking to: at each 'walk to the portal' leg spell, and over the whole run."""
import re,sys,math
from collections import Counter,defaultdict
c,P=sys.argv[1],tuple(map(int,sys.argv[2].split(','))); lit=sys.argv[3]
G=re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+): (.*)')
L=re.compile(r'^\[(\d\d:\d\d:\d\d)\].*?\]: (\w+) leg made no headway: the walk to the portal, .*?best ([\d.]+) off')
sec=lambda t:int(t[:2])*3600+int(t[3:5])*60+int(t[6:8])
g=defaultdict(list);sp=[]
for l in open(c,errors='replace'):
    m=G.match(l)
    if m: g[m[2]].append((m[1],(int(m[3]),int(m[4]),int(m[5])),m[6])); continue
    m=L.match(l)
    if m: sp.append(m.groups())
fl=lambda q:math.hypot(q[0]-P[0],q[2]-P[2])
prev={}
for t,p,best in sp:
    w=[x for x in g[p] if x[0]<=t and x[0]>=prev.get(p,lit) and 'to the portal' in x[2] and 'End: Nether' in x[2]]
    prev[p]=t
    if not w: print(p,t,'no lines'); continue
    n=min(w,key=lambda x:math.dist(x[1],P)); f=min(w,key=lambda x:fl(x[1]))
    k=Counter(re.sub(r'-?\d+','N',re.sub(r' \(tried.*','',x[2])).split(' - ')[-1][:60] for x in w)
    print(f'{p} spell {t} logged best {best} | lines {len(w)} from {w[0][0]} | nearest {n[0]} at {n[1]}: across {fl(n[1]):.0f}, above {n[1][1]-P[1]} | least across {fl(f[1]):.0f} (above {f[1][1]-P[1]}) | {k.most_common(4)}')
for p in g:
    w=[x for x in g[p] if x[0]>=lit]
    n=min(w,key=lambda x:fl(x[1])); q=[x for x in w if fl(x[1])<=12]
    print('RUN',p,'least across ever %.0f at %s %s above %d; lines within 12 across: %d'%(fl(n[1]),n[0],n[1],n[1][1]-P[1],len(q)),'| its step:',n[2][:110])
