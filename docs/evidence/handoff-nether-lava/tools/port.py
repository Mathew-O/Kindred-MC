import re,glob,os
for f in sorted(glob.glob('*.txt')):
    if f=='arts.txt': continue
    seen={}
    for n,l in enumerate(open(f,errors='replace')):
        m=re.search(r'(\w+) F-25c6q1: walk into the portal, goal free of portal cost, at (-?\d+), (-?\d+), (-?\d+)',l) or re.search(r'(\w+) F-25c6j7: walks into the portal at (-?\d+), (-?\d+), (-?\d+)',l)
        if m:
            p=m[1];c=tuple(int(m[i]) for i in(2,3,4))
            k=next((k for k in seen if k[0]==p and abs(k[1][0]-c[0])+abs(k[1][1]-c[1])+abs(k[1][2]-c[2])<=6),None)
            if k is None: seen[(p,c)]=[n,1]
            else: seen[k][1]+=1
    print(f,{f'{p} {c}':v for (p,c),v in seen.items()})
