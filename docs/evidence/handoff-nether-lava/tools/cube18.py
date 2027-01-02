import glob
from e18d import D
from ep import load
C={}
for s,p,t in D:
    if s not in C: C[s]=load(glob.glob(f'zc18/{s}/*/console.txt')[0])
    L,tick=C[s]; e=next(i for i,l in enumerate(L) if l.startswith(p+' died at') and f'(tick {t},' in l)
    h=[]; i=e
    while i>0 and tick(i)>t-1200:
        if L[i].startswith(p) and 'magma_cube' in L[i]: h.append(tick(i)-t)
        i-=1
    print(s,p,t,'cube lines',len(h),h[:3],h[-1:] )
