import re,glob,sys
from ep import load
C={}
def show(s,p,t,back,w=175):
    if s not in C: C[s]=load(glob.glob(f'zc20/{s}/*/console.txt')[0])
    L,tick=C[s]; e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {t},' in l); lo=e
    while lo>0 and tick(lo)>t-back: lo-=1
    print(f'\n=== {s} {p} {t}'); lastg=None; seen={}
    for i in range(lo,e+1):
        l=L[i]
        if p not in l[:44]: continue
        T=tick(i)-t
        m=re.match(p+r' goal at (\S+ \S+ \S+): (.*)',l)
        if m:
            q=m[2].split(' - ')[-1][:46]
            if q!=lastg: print(f'{T} @{m[1]} {q}')
            lastg=q; continue
        if not re.search(r'hurt fast|fight starts|fight ends|F-25c6i17c|F-25c6n3|F-25c6n4|F-25c6i20|hunger|starv|threw|knock|ghast|no longer|treed spell|F-25c6p[128]\b.*(crosses|gold)|died|falls|fell|passed over',l): continue
        k=re.sub(r'-?[\d.]+','N',l)[:60]; seen[k]=seen.get(k,0)+1
        if seen[k]>2 and 'hurt fast' not in l: continue
        x=re.search(r'hurt fast: (.*?); health ([\d.]+).*?food (\d+).*?sees (.*?);.*?at ([-\d, ]+) in',l)
        print(T,(f'HURT {x[1]} | hp {x[2]} food {x[3]} sees {x[4]} at {x[5]}' if x else l.replace(p+' ',''))[:w])
for a in sys.argv[2:]:
    s,p,t=a.split(':'); show(s,p,int(t),int(sys.argv[1]))
