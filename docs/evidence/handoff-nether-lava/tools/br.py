import re,glob,sys
from ep import load
tot=0
for a in ('a16','b16'):
    for f in sorted(glob.glob(f'z{a}/*/*/console.txt')):
        seed=f.split('/')[1]
        L,tick=load(f)
        for i,l in enumerate(L):
            m=re.match(r'(\w+) native_(bridge\w*) CANCELLED: (Hazard[^\[]*)\[(.*)\]',l)
            if not m: continue
            p,t=m.group(1),tick(i)
            tot+=1
            before=[x for x in L[max(0,i-60):i+1] if x.startswith(p) and tick(L.index(x,max(0,i-60)))>=t-10 and 'hazard spell at' in x]
            why=before[-1] if before else ''
            fire='alight' in why
            after=[(tick(j)-t,x) for j,x in enumerate(L[i:i+3000],i) if x.startswith(p+' ') and 0<=tick(j)-t<=200]
            lava=[(d,x) for d,x in after if re.search(r'by [^;]*lava|in lava with|died at',x)]
            nether='the_nether' in why
            place=re.search(r'at (-?\d+, -?\d+, -?\d+)',why)
            print(a,seed,p,t,'NETHER' if nether else 'other','ALIGHT' if fire else 'other-hazard', place and place.group(1), '|', m.group(4)[:50],'|', (lava[0][0],lava[0][1][:110]) if lava else 'dry')
print(tot)
