# lava per play of the kept moment 202-kindred-265419: where, by the hazard and out-of-lava lines and the death; at that fall = within 3 of (18,7,8)
import re,sys,math
tot=there=any_=line=0
for f in sys.argv[1:]:
    L=open(f,errors='replace').read().split('\n'); o=None; at=[]; end='alive'; own=0
    for l in L:
        m=re.search(r'Replay staged in \S+ at (-?\d+), (-?\d+), (-?\d+)',l)
        if m: o=[int(x) for x in m.groups()]
        if 'F-25c6n35: ' in l: own+=1
        m=re.search(r'hazard spell at (-?\d+), (-?\d+), (-?\d+) .*?saw ([^;]*);',l) if 'lava' in l else None
        if m and not re.search(r'in lava|lava at its feet|lava fluid at its feet',m[4]): m=None
        m=m or re.search(r'alight out of the lava at (-?\d+), (-?\d+), (-?\d+)',l) or re.search(r'died at (-?\d+), (-?\d+), (-?\d+): \S+ tried to swim in lava',l)
        if m and o: at.append(tuple(int(m[k])-o[k-1] for k in (1,2,3)))
        m=re.search(r'R769aebe_1 died at [^:]*: \S+ (.*?) \(tick',l)
        if m: end=m[1]
    if o is None: print(f.split('/')[-1],'NOT PLAYED'); continue
    near=any(math.dist(p,(18,7,8))<=3 for p in at)
    tot+=1; there+=near; any_+=bool(at); line+=own>0
    print(f.split('/')[-1],'AT THE FALL' if near else 'lava elsewhere' if at else 'dry',at[:3],end,'line x%d'%own)
print('plays',tot,'at the fall',there,'in lava anywhere',any_,'its line in',line)
