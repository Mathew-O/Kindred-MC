"""How often a hurt player has a cell to hide in that a blaze has a long way round to (F-25c6i3f2).

usage: hide_cells.py STILL.snbt.gz ...     (the corpus's structures; Blazewall's hall is always measured first)

From places to stand in fortress stills, with a blaze put where it sees the player: each hidden cell the player sees and can walk
to, its way walked, and the blaze's own way (it flies, so up and down count like any other step) from where it was last seen to
a place within 2.5 of the cell that sees it.
"""
import gzip,re,sys,glob,math,random,collections,os,json
R=re.compile(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:([a-z_]+)')
OPEN={'air','cave_air','fire','soul_fire','torch','wall_torch','nether_wart','brown_mushroom','red_mushroom','crimson_roots','warped_roots','nether_sprouts','redstone_wire','nether_portal'}
def still(f):
    b={}
    for m in R.finditer(gzip.open(f,'rt').read()): b[(int(m[1]),int(m[2]),int(m[3]))]=m[4]
    return b,(33,17,33)
def hall():
    b={}
    for x in range(-11,18):
        for y in range(-4,11):
            for z in range(-10,11):
                edge=x in(-11,17) or abs(z)==10 or y in(-4,10)
                b[(x+11,y+4,z+10)]='bedrock' if edge else 'nether_bricks' if y<0 or (x==3 and 3<=z<=5 and y<4) else 'air'
    return b,(29,15,21)
class W:
    def __init__(s,b,size): s.b=b; s.size=size
    def open(s,c): return s.b.get(c,'air' if all(0<=c[k]<s.size[k] for k in range(3)) else 'x') in OPEN
    def lava(s,c): return s.b.get(c)=='lava'
    def stand(s,c): return s.open(c) and s.open((c[0],c[1]+1,c[2])) and s.b.get((c[0],c[1]-1,c[2]),'air') not in OPEN|{'lava','x','magma_block'}
    def los(s,a,b):
        d=math.dist(a,b); n=max(1,int(d/0.12))
        for i in range(1,n):
            t=i/n; c=tuple(int(math.floor(a[k]+(b[k]-a[k])*t)) for k in range(3))
            if not s.open(c) and not s.lava(c): return False
        return True
    def hidden(s,eye,c): return all(not s.los(eye,(c[0]+.5+dx,c[1]+1.62,c[2]+.5+dz)) for dx in(-.29,.29) for dz in(-.29,.29))
def walk(w,p,reach=24):
    e=(p[0]+.5,p[1]+1.62,p[2]+.5); d={p:0}; q=collections.deque([p])
    while q:
        a=q.popleft()
        if d[a]>=reach: continue
        for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
            for dy in(0,1,-1):
                c=(a[0]+dx,a[1]+dy,a[2]+dz)
                if c in d or not w.stand(c): continue
                if not w.los(e,(c[0]+.5,c[1]+.5,c[2]+.5)) or not w.los(e,(c[0]+.5,c[1]+1.5,c[2]+.5)): continue
                d[c]=d[a]+1; q.append(c); break
    return d
def fly(w,b,limit=40):
    d={b:0}; q=collections.deque([b])
    while q:
        a=q.popleft()
        if d[a]>=limit: continue
        for v in((1,0,0),(-1,0,0),(0,0,1),(0,0,-1),(0,1,0),(0,-1,0)):
            c=(a[0]+v[0],a[1]+v[1],a[2]+v[2])
            if c in d or not w.open(c) or not w.open((c[0],c[1]+1,c[2])): continue
            d[c]=d[a]+1; q.append(c)
    return d
def round_to(w,fd,c):
    best=99; t=(c[0]+.5,c[1]+1.62,c[2]+.5)
    for x in range(-2,3):
        for y in range(-1,3):
            for z in range(-2,3):
                a=(c[0]+x,c[1]+y,c[2]+z)
                if a in fd and fd[a]<best and math.hypot(x,z)<=2.5 and w.los((a[0]+.5,a[1]+1.5,a[2]+.5),t): best=fd[a]
    return best
def pair(w,p,b,cells=60):
    e=(b[0]+.5,b[1]+1.5,b[2]+.5); d=walk(w,p); fd=fly(w,b); out=[]
    for c in sorted(d,key=d.get):
        if c==p or math.dist(c,b)<2.5: continue
        if w.hidden(e,c): out.append((d[c],round_to(w,fd,c),c))
        if len(out)>=cells: break
    return out
def tell(name,rows):
    n=len(rows); h=[r for r in rows if r]; near=[r[0] for r in h]
    q=lambda l,p: sorted(l)[min(len(l)-1,int(len(l)*p))] if l else None
    print(name,'pairs',n,'with a hidden cell',len(h),'| nearest: walked med',q([x[0] for x in near],.5),"blaze's way med",q([x[1] for x in near],.5),'under 6:',sum(x[1]<6 for x in near))
    for k in(6,8,10,12):
        g=[next((x for x in r if x[1]>=k),None) for r in h]; g=[(x,r[0]) for x,r in zip(g,h) if x]
        print('    a cell with the blaze %d or more round: %d of %d; walked med %s p90 %s, further than the nearest by med %s'%(k,len(g),n,q([x[0] for x,_ in g],.5),q([x[0] for x,_ in g],.9),q([x[0]-r[0] for x,r in g],.5)))
if __name__=='__main__':
    random.seed(1)
    w=W(*hall()); o=(11,4,10)
    P=[(0,0,4),(1,0,4),(0,0,0),(3,0,2)]; B=[(8,0,-3),(10,0,-5),(7,0,8),(3,0,6),(2,0,6),(10,3,0),(-2,0,8)]
    f=lambda c:(c[0]+o[0],c[1]+o[1],c[2]+o[2])
    rows=[]
    for p in P:
        for b in B:
            if w.los((f(b)[0]+.5,f(b)[1]+1.5,f(b)[2]+.5),(f(p)[0]+.5,f(p)[1]+1.62,f(p)[2]+.5)): rows.append(pair(w,f(p),f(b)))
    tell('Blazewall hall',rows)
    allr=[]
    for path in sys.argv[1:]:
        b,size=still(path); bricks=sum('nether_brick' in v for v in b.values())
        if bricks<150: continue
        w=W(b,size); brickst=[c for c in ((x,y,z) for x in range(33) for y in range(1,16) for z in range(33)) if w.stand(c) and 'nether_brick' in b.get((c[0],c[1]-1,c[2]),'') and 5<=c[0]<=27 and 5<=c[2]<=27]
        rows=[];tries=0
        while len(rows)<30 and tries<4000 and brickst:
            tries+=1; p=random.choice(brickst); a=(p[0]+random.randint(-10,10),p[1]+random.randint(0,4),p[2]+random.randint(-10,10))
            if not 3<=math.dist(a,p)<=12 or not w.open(a) or not w.open((a[0],a[1]+1,a[2])) or not w.los((a[0]+.5,a[1]+1.5,a[2]+.5),(p[0]+.5,p[1]+1.62,p[2]+.5)): continue
            rows.append(pair(w,p,a))
        if rows: tell(os.path.basename(path)[:44]+' (%d bricks)'%bricks,rows); allr+=rows
    if allr: tell('ALL STILLS',allr)
