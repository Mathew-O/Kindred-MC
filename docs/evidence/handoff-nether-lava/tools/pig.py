import glob,re
from e18d import D
from ep import load
C={}
P={('202',228697),('202',273796),('202',276306),('20261030',176632),('303',136831),('707',155337),('8675309',75525),('8675309',260534),('8675309',277334)}
for s,p,t in D:
    if (s,t) not in P: continue
    if s not in C: C[s]=load(glob.glob(f'zc18/{s}/*/console.txt')[0])
    L,tick=C[s]; e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {t},' in l)
    print(f'\n== {s} {p} {t}'); i=e; W=[]
    while i>0 and tick(i)>t-1500: W.append(i); i-=1
    ids={}
    for i in reversed(W):
        l=L[i]
        if p not in l[:44]: continue
        for r in re.findall(r'(?:F-25c6\w+|E-0\w+|F-25c4\w+)',l)[:1]: ids[r]=ids.get(r,0)+1
        if re.search('piglin fight starts|first piglin blow|k35|gold step|boots|gold ore|fight ends|steps through|respawn',l): print(tick(i)-t,l[:215])
    print(ids)
