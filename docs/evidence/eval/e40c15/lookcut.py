"""Looks for animals cut short by a fight or a death, and which way the next one went (F-25c6k10), from goal lines alone.
A look: "Explore <way> for animals" (or food). Cut: that player's next event is a fight's start or its death. Then its next look, within
6,000 ticks. lookcut.py <run> <seeds>"""
import re,sys
from pathlib import Path
from collections import Counter
C=Counter(); import json
T=lambda l: sum(int(x)*k for x,k in zip(l[1:9].split(':'),(3600,60,1)))
for s in sys.argv[2].split(','):
    F=Path(sys.argv[1])/s; rate=json.load(open(F/'run.json'))['ticksASecond']; way={}; cut={}; d=Counter()
    for l in open(F/'console.txt',errors='replace'):
        m=re.search(r'\]: (\w+) goal at \S+ \S+ \S+: .*Explore (north|south|east|west) for (?:animals|food)',l)
        if m:
            p=m[1]
            if p in cut:
                w,k,t=cut.pop(p)
                if (T(l)-t)%86400*rate<=6000: d[k+' cut']+=1; d[k+' same way']+=w==m[2]
                else: d[k+' none within 6,000']+=1
            way[p]=m[2]; continue
        m=re.search(r'\]: (\w+) fight starts with',l)
        if m and m[1] in way: cut[m[1]]=(way.pop(m[1]),'fight',T(l)); continue
        m=re.search(r'\]: (\w+) died at',l)
        if m:
            if m[1] in way: cut[m[1]]=(way.pop(m[1]),'death',T(l))
            elif m[1] in cut: w,_,_=cut[m[1]]; cut[m[1]]=(w,'death',T(l))
            continue
        m=re.search(r'\]: (\w+) goal at',l)
        if m and 'for animals' not in l and 'fight back' not in l and 'Drop surplus' not in l: way.pop(m[1],None)
    C+=d; print(' ',s,dict(d))
print(dict(C))
