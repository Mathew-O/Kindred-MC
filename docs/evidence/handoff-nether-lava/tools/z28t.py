import json,re,glob,sys
from ep import load
D=json.load(open('z28.json')); C={}
sel=sys.argv[1:]
for a,s,p,t,w,g in D:
    if sel and f'{s}-{p}-{t}' not in sel: continue
    k=(a,s)
    if k not in C: C[k]=load(glob.glob(f'{a}/{s}/*/console.txt')[0])
    L,tick=C[k]
    e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {t},' in l); lo=e
    while lo>0 and tick(lo)>t-330: lo-=1
    print(f'\n=== {a[1:4]} {s} {p} {t} {w}'); last=None;n=0
    for i in range(lo,e+1):
        l=L[i]
        if p not in l[:40]: continue
        T=tick(i)-t
        m=re.match(p+r' goal at (\S+ \S+ \S+): (.*)',l)
        if m:
            q=m[2].split(' - ')[-1][:60]
            print(f'{T} @{m[1]} {q}'); continue
        if 'hurt fast' in l:
            x=re.search(r'hurt fast: (.*?); health ([\d.]+).*?mobs within 8 (.*?);.*?sees (.*?);.*?at ([-\d, ]+) in',l)
            print(f'{T} HURT {x[1]} | hp {x[2]} near {x[3]} sees {x[4]} at {x[5]}' if x else f'{T} {l[:200]}'); continue
        if re.search(r'lava|hazard spell at|fight starts|fight ends|shield|died at|thrown|blow|fell|fall|alight|bridge stopped',l) and 'searches' not in l: print(T,re.sub(r'mobs within 8.*?;','',l)[len(p):][:150])
