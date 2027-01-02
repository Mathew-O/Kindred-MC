import re,glob,sys
from ep import load
D=[('202','Echo',128677),('202','Echo',228697),('202','Kindred',273796),('202','Echo',276306),('20261030','Kindred',176632),('303','Sol',89446),('303','Sol',136831),('303','Kindred',153988),('303','Sol',182097),('303','Kindred',207409),('303','Kindred',282172),('404','Sol',132292),('606','Kindred',102847),('606','Echo',103072),('606','Sol',125509),('606','Echo',202246),('606','Sol',209504),('707','Echo',155337),('707','Kindred',218785),('8675309','Echo',75525),('8675309','Kindred',260534),('8675309','Echo',277334)]
C={}; sel=sys.argv[2:]; back=int(sys.argv[1])
for s,p,t in D:
    if sel and s not in sel and f'{p}-{t}' not in sel: continue
    if s not in C: C[s]=load(glob.glob(f'zc18/{s}/*/console.txt')[0])
    L,tick=C[s]; e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {t},' in l); lo=e
    while lo>0 and tick(lo)>t-back: lo-=1
    print(f'\n=== {s} {p} {t}'); lastg=None; seen={}
    for i in range(lo,e+1):
        l=L[i]
        if p not in l[:44]: continue
        T=tick(i)-t
        m=re.match(p+r' goal at (\S+ \S+ \S+): (.*)',l)
        if m:
            q=m[2].split(' - ')[-1][:52]
            if q!=lastg: print(f'{T} @{m[1]} {q}')
            lastg=q; continue
        if re.search(r'COMPLETED|record |goes up|digs \(diag|memory|picked up|netherite|route toward|walk toward',l) and 'F-25c6n32' not in l: continue
        k=re.sub(r'-?[\d.]+','N',l)[:90]; seen[k]=seen.get(k,0)+1
        if seen[k]>2: continue
        x=re.search(r'hurt fast: (.*?); health ([\d.]+).*?food (\d+).*?sees (.*?);.*?at ([-\d, ]+) in',l)
        print(T,(f'HURT {x[1]} | hp {x[2]} food {x[3]} sees {x[4]} at {x[5]}' if x else re.sub(r'mobs within 8 (\{.*?\}|none); light \S+ at Y \S+;?',r'\1',l).replace(p+' ',''))[:185])
