"""The lives let go at the limit that did not cross again: digs down to the portal refused, and whether a pickaxe was held: the last of made/broken lines before each. nopick.py <console>..."""
import sys
from errand import *
rows=Counter()
for f in sys.argv[1:]:
    L=load(f); s=re.search(r'-(\d+)-console',f)[1]
    for w in ('Kindred','Echo','Sol'):
        cuts=[i for i,l in enumerate(L) if f'{w} respawned at' in l]+[len(L)-1]
        for k,(a,b) in enumerate(zip(cuts,cuts[1:]),1):
            e=next((i for i in range(a,b) if w+': its kit and food not had' in L[i]),None)
            if e is None or any(re.search(w+r' goal at .*: End: (Blaze rods|Fortress)',L[i]) for i in range(e,b)): continue
            ref=[i for i in range(e,b) if w+' dig down to the portal' in L[i] and 'refused (' in L[i]]
            allc=[i for i in ref if len(re.findall('cannot break',L[i]))>=3]
            strand=[i for i in range(a,b) if w+' lesson: learned SPARE_PICKAXE' in L[i]]
            hand=sum(1 for i in range(e,b) if w in L[i] and 'by hand' in L[i])
            made=[i for i in range(a,b) if re.search(w+r' native_craft COMPLETED \[Craft (stone|iron|wooden) pickaxe',L[i])]
            after=bool(strand) and not any(m>strand[-1] for m in made)
            print(s,w,k,'refused digs',len(ref),'three sides or more cannot break',len(allc),'| stranded without a pickaxe',len(strand),'none made since' if after else '','| by hand lines',hand,'| pickaxes made',len(made))
            rows['refused' if ref else 'none']+=1; rows['cannot3']+=bool(allc); rows['cannot3 & stranded, none since']+=bool(allc) and after
print(rows)
