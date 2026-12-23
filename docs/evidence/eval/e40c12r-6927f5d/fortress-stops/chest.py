"""What iron cost the lives that did gather it: from the start of the life, or the first raw iron, to each iron piece made."""
import sys,statistics as st
from rod import *
A=[]
for f in sys.argv[1:]:
    L=load(f); visits  # clock below as rod's
    V=visits(f); 
    import bisect
    tk=V[0]['tkf'] if V else None
    if not tk: print('no clock',f); continue
    seed=re.search(r'-(\d+)-console',f)[1]
    for w in ('Kindred','Echo','Sol'):
        cuts=[next((i for i,l in enumerate(L) if w+' goal at' in l),0)]+[i for i,l in enumerate(L) if f'{w} respawned at' in l]+[len(L)-1]
        for n,(a,b) in enumerate(zip(cuts,cuts[1:])):
            fi=ch=None; k=0; at=None
            for i in range(a,b):
                l=L[i]
                if w not in l: continue
                m=re.search(w+r' picked up (\d+) minecraft:raw_iron\b',l)
                if m: fi=fi or i; k+=int(m[1])
                if re.search(w+r' native_craft COMPLETED \[Craft iron chestplate',l) and not ch: ch=i; kk=k
            if ch: A.append((tk(ch)-tk(fi) if fi else None,tk(ch)-tk(a),n)); print(seed,w,'life',n,'chestplate',tk(ch)-tk(a),'after it began,',A[-1][0],'after its first raw iron; raw iron by then',kk)
x=sorted(a for a,_,_ in A if a); y=sorted(b for _,b,_ in A)
print(len(A),'first iron to chestplate: median',st.median(x),'range',x[0],x[-1],'| life start to chestplate median',st.median(y),y[0],y[-1])
