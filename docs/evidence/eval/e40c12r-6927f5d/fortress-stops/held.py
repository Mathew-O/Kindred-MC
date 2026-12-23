import sys
from errand import *
for spec in sys.argv[2:]:
    s,w,k=spec.split(':'); f=sys.argv[1].format(s); L=load(f); tk=clock(L)
    cuts=[i for i,l in enumerate(L) if f'{w} respawned at' in l]+[len(L)-1]; a,b=cuts[int(k)-1],cuts[int(k)]
    e=next(i for i in range(a,b) if w+': its kit and food not had' in L[i])
    c=Counter(); prev=None; pos=[]; y=[]; bl=Counter(); fe=Counter()
    for i in range(e,b):
        m=re.search(w+r' goal at (-?\d+),? (-?\d+),? (-?\d+): (.*)',L[i])
        if m:
            if prev: c[prev[1]]+=tk(i)-tk(prev[0])
            g=re.sub(r'-?\d+','#',re.sub(r'\b(north|south|east|west)\b','<w>',re.sub(r': (clear|step|back|to the wall|advance|let what|to dry).*','',re.sub(r' \(tried.*','',m[4]))))[:80]
            prev=(i,g); pos.append((int(m[1]),int(m[2]),int(m[3])))
        elif w in L[i]:
            if 'BLOCKED' in L[i]: bl[re.sub(r'-?\d+','#',re.sub(r'.*BLOCKED: ','',L[i]))[:80]]+=1
            if 'feasible' in L[i]: fe[re.sub(r'-?\d+','#',re.sub(r'.*INFO\]:? ?(\(.*?\))? ?','',L[i]))[:230]]+=1
    xs,ys,zs=zip(*pos)
    print(f'\n== {spec}: {tk(b)-tk(e)} ticks; x {min(xs)}..{max(xs)} y {min(ys)}..{max(ys)} z {min(zs)}..{max(zs)}; last {pos[-1]}')
    for g,n in c.most_common(5): print('  %6d %s'%(n,g))
    for g,n in bl.most_common(3): print('   blocked %d %s'%(n,g))
    for g,n in fe.most_common(3): print('   feasible %d %s'%(n,g))
