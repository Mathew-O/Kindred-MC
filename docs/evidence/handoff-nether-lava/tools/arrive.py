import re
exec(open('funnel2.py').read().split("known={}")[0])
known={}
A=re.compile(r'Look for blazes about the fortress - (?!.*for a fortress)(?!Make a way to the fortress)(?!Walk to the fortress).*(for blazes|onto the fortress|blaze spawner)')
for v in V:
    L=load(v['batch'],v['seed']);p=v['p'];a,e=v['i'],v['end'][2];k=(v['batch'],v['seed'],p)
    if v.get('F'): known[k]=v['F']
    F=v.get('F') or known.get(k); hits=[]
    for i in range(a,e+1):
        g=re.search(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',L[i])
        if g and A.search(g[4]):
            x,y,z=map(int,g.groups()[:3]); hits.append((L[i][1:9],round(((x-F[0])**2+(y-F[1])**2+(z-F[2])**2)**.5) if F else None,(x,y,z),g[4][36:100]))
    br=[L[i][1:9] for i in range(a,e+1) if p in L[i] and re.search(r'floor nether_brick',L[i])]
    if hits or br: print(k,'F',F,'n',len(hits),'first',hits[:2],'dist range',min(h[1] for h in hits),max(h[1] for h in hits),'| brick floor',br[:2])
# any such line outside these visits
import glob,gzip
n=0
for f in glob.glob('e40c1*/**/*console.txt.gz',recursive=True):
    n+=sum(1 for l in gzip.open(f,'rt',errors='replace') if ' goal at ' in l and A.search(l))
print('all such lines',n)
