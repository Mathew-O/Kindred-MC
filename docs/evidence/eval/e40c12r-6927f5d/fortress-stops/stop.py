"""e40c13: each life after a respawn whose shield was given up: did it cross, and if not, what it did from then to its end. stop.py <console>..."""
import sys
from errand import *
ends=Counter(); T=Counter(); left=[]; n=0
for f in sys.argv[1:]:
    L=load(f); tk=clock(L); s=re.search(r'-(\d+)-console',f)[1]
    for w in ('Kindred','Echo','Sol'):
        cuts=[i for i,l in enumerate(L) if f'{w} respawned at' in l]+[len(L)-1]
        for k,(a,b) in enumerate(zip(cuts,cuts[1:]),1):
            e=next((i for i in range(a,b) if w+': its kit and food not had' in L[i]),None)
            if e is None: continue
            what=re.sub(r'.*not had','',L[e])[:90]
            n+=1; x=next((i for i in range(e,b) if re.search(w+r' goal at .*: End: (Blaze rods|Fortress)',L[i])),None)
            died=b!=len(L)-1; stop=x or b
            c=Counter(); prev=None
            for i in range(e,stop):
                m=re.search(w+r' goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',L[i])
                if m:
                    if prev: c[prev[1]]+=tk(i)-tk(prev[0])
                    prev=(i,re.sub(r'^End: ','',m[4]).split(':')[0][:20]+' / '+kind(m[4]))
            if prev: c[prev[1]]+=tk(stop)-tk(prev[0])
            how='crossed' if x else 'died' if died else 'run ended'; ends[how]+=1
            if not x: T[c.most_common(1)[0][0] if c else '-']+=1; left.append(tk(b)-tk(e))
            print(s,w,k,how,'after',tk(stop)-tk(e),c.most_common(3),what)
print(n,dict(ends),'left for the others',sorted(left)); print(T.most_common())
