from ground import *
import glob,collections
C=collections.Counter(); D=[]
W={}
for b in ('zc18','zc19'):
    for f in glob.glob(b+'/*/*/console.txt'):
        s=f.split('/')[1]
        if s not in ('31102026','202','707','101','505','606','303'): continue
        w=W.setdefault(s,World(s))
        for m in re.finditer(r'walks along the fortress to the brick at (-?\d+), (-?\d+), (-?\d+), (\d+) off',open(f,errors='replace').read()):
            x,y,z=map(int,m.groups()[:3])
            if w.get(x,y,z) is None: C['no ground']+=1; continue
            if not solid(w.get(x,y,z)): C['not solid']+=1; continue
            # least number of floor cells to a drop on any of four sides, looking past nothing
            def side(dx,dz):
                for k in range(1,6):
                    X,Z=x+dx*k,z+dz*k
                    if w.get(X,y+1,Z) is None: return 9
                    if solid(w.get(X,y+1,Z)): return 9
                    if is_open(w.get(X,y,Z)) and all(is_open(w.get(X,q,Z)) or w.get(X,q,Z)=='lava' for q in range(y-1,y-4,-1)): return k-1
                return 9
            m4=min(side(1,0),side(-1,0),side(0,1),side(0,-1)); C[m4]+=1
print(C)
