from slow3 import *
import math
want={('c16a','31102026','Echo'),('c16b','20261030','Echo'),('c16b','404','Echo'),('c17','202','Sol'),('c17','202','Echo'),('c17','8675309','Kindred'),('c16a','8675309','Sol'),('c16a','707','Kindred')}
for b,s,p in sorted(want):
    L,r=lines(b,s); C=[];lit=r['players'][p]['stages'].get('portal_lit'); print('==',b,s,p,'lit',lit)
    for t,x in L:
        m=re.match(p+r' native_cast COMPLETED \[Cast obsidian at (-?\d+), (-?\d+), (-?\d+)',x)
        if m: C.append((t,tuple(map(int,m.groups()))))
        m=re.search(p+r' gives up the frame site at (-?\d+), (-?\d+), (-?\d+)(.*)',x)
        if m and (lit is None or t<lit):
            at=tuple(map(int,m.group(1,2,3)))
            planes=collections.defaultdict(set)
            for q,c in C:
                if q<=t and math.dist(c,at)<=7:
                    planes['x',c[0]].add(c); planes['z',c[2]].add(c)
            best=sorted(((len(v),k,min(c[1] for c in v)) for k,v in planes.items()),reverse=True)[:3]
            print('  ',round(t),at,m[4][:95],'| planes',best)
