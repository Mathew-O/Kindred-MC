"""Nether visits and deaths, in with food in the bag, hungry (bar under 18) with none, or none at 18 or more: fed_and_hungry.py RUN ..."""
import re,sys,collections
for r in sys.argv[1:]:
    c=collections.Counter()
    for s in '101 202 20261030 303 31102026 404 505 606 707 8675309'.split():
        cur={}
        for l in open(r+'/'+s+'/console.txt',errors='replace'):
            m=re.search(r'\]: (\w+) steps through the portal from (\w+): food (\d+), saturation \S+, food held (.*?) \(F-25c6j\)',l)
            if m:
                p=m[1]
                if m[2]=='overworld': cur[p]=('fed' if m[4]!='none' else 'hungry' if int(m[3])<18 else 'none, bar 18+'); c[cur[p],'n']+=1
                else: cur.pop(p,None)
            m=re.search(r'\]: (\w+) died at',l)
            if m and m[1] in cur: c[cur.pop(m[1]),'died']+=1
    print(r,dict(c))
