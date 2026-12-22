"""Lives that began below ground (F-25c6k8's baseline): a death, then the player's first goal line, in the Overworld below Y 50. wakes.py <run> <seeds>"""
import re,sys,json
from pathlib import Path
from collections import Counter
C=Counter()
for s in sys.argv[2].split(','):
    F=Path(sys.argv[1])/s; w={}; d=Counter()
    for l in open(F/'console.txt',errors='replace'):
        m=re.search(r'\]: (\w+) died at',l)
        if m: w[m[1]]=1; continue
        m=re.search(r'\]: (\w+) goal at (\S+) (\S+) (\S+):',l)
        if m and w.pop(m[1],0): d['lives after a death']+=1; d['woke below Y 50']+=int(m[3])<50; d['of them with this place as last life too']+=0
    C+=d; print(' ',s,dict(d))
print(dict(C))
