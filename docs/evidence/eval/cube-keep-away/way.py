# as the rule would first act: a walk of 16 or more, ending 16 or more from the cube, never nearer it than it stood; over (a) the player's own trail, (b) ground in its sight
import pickle,math,glob,json,re,functools,heapq
from ground import *
import ground
import sys
O=pickle.load(open('trig.pkl','rb'))
if len(sys.argv)>1: O={k:v for k,v in O.items() if f'{k[1]} {k[2]}' in sys.argv[1:]}
def frames(b,s,t0):
    R=[]
    for f in glob.glob(f'z{b}x/{s}/**/*.jsonl',recursive=True):
        for l in open(f,errors='replace'):
            if l.startswith('{"tick"'):
                t=int(l[8:l.index(',')])
                if t0-30<=t<=t0+160 and 'magma_cube' in l: R.append(json.loads(l))
    return sorted(R,key=lambda r:r['tick'])
for (b,s,p,T),(t0,at,tr) in O.items():
    w=World('cubes/'+s); ov={}
    d=glob.glob(f'z{b}/{s}/*/replays/world/{p}-{T}')
    if d:
        r=json.load(open(d[0]+'/replay.json')); o=r['origin']; B={}
        for m in re.finditer(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)',open(d[0]+'/replay.snbt').read()): B[tuple(int(m[i+1])+o[i] for i in range(3))]=m[4]
        lo=o;sz=r['size']
        def ovr(c): 
            return B.get(c,'air') if all(lo[i]<=c[i]<lo[i]+sz[i] for i in range(3)) else None
    else: ovr=lambda c:None
    past=[q for q in tr if q[0]<=t0+5]; T_=[]
    for t,c in past:
        c=tuple(c)
        if T_ and T_[-1]!=c and t-lt<=300 and math.dist(T_[-1],c)<=9:
            a=T_[-1]; n=max(abs(a[0]-c[0]),abs(a[2]-c[2]),abs(a[1]-c[1]))
            # the cells between two told places, along the straight line, one axis after the other at the corners
            for i in range(1,n):
                g=tuple(round(a[j]+(c[j]-a[j])*i/n) for j in range(3))
                if g!=T_[-1]: 
                    if g[0]!=T_[-1][0] and g[2]!=T_[-1][2]: T_.append((g[0],T_[-1][1],T_[-1][2]))
                    T_.append(g)
            if c[0]!=T_[-1][0] and c[2]!=T_[-1][2]: T_.append((c[0],T_[-1][1],T_[-1][2]))
        if not T_ or T_[-1]!=c: T_.append(c)
        lt=t
    walked=set(T_)
    # a cell it stood in is open and has footing, whatever the seed says
    open_=set(); foot=set()
    for i,c in enumerate(T_[-1500:]):
        open_|={c,(c[0],c[1]+1,c[2])}; foot.add((c[0],c[1]-1,c[2]))
    @functools.lru_cache(None)
    def get(c):
        if c in open_: return 'air'
        if c in foot: return 'stone'
        v=ovr(c); return v if v is not None else w.get(*c)
    op=lambda c:is_open(get(c)) if get(c) else False
    so=lambda c:solid(get(c))
    stand=lambda c: so((c[0],c[1]-1,c[2])) and op(c) and op((c[0],c[1]+1,c[2])) and get((c[0],c[1]-1,c[2]))!='magma_block'
    fr=[(r,c) for r in frames(b,s,t0) for c in r['seen'] if c['type']=='magma_cube' and c['dx'] is not None and math.dist((r['self']['x'],r['self']['z']),(at[0],at[2]))<16]
    cube=None
    if fr:
        r,c=fr[0]; q=r['self']; cube=(q['x']+c['dx'],q['y']+c['dy'],q['z']+c['dz']); ct=r['tick']-t0
    start=min((c for c in ((at[0]+x,at[1]+y,at[2]+z) for x in(-1,0,1) for y in(0,1,-1,-2) for z in(-1,0,1)) if stand(c)),key=lambda c:math.dist(c,at),default=None)
    print('==',b,s,p,T,'at',at,'start',start,'cube',cube and tuple(round(v) for v in cube),cube and f'{ct} ticks on, {math.dist(cube,at):.0f} off','trail',len(T_),'gen',w.get(*at))
    if not start: continue
    eyes=[(c[0]+.5,c[1]+1.62,c[2]+.5) for c in T_[-60:]]+[(start[0]+.5,start[1]+1.62,start[2]+.5)]
    def ray(e,g):
        n=max(1,int(math.dist(e,g)*4))
        return all(not so(tuple(math.floor(e[j]+(g[j]-e[j])*i/n) for j in range(3))) for i in range(1,n))
    @functools.lru_cache(None)
    def seen(c): return any(math.dist(e,c)<=40 and ray(e,(c[0]+.5,c[1]+.9,c[2]+.5)) for e in eyes)
    near={c for c in walked}
    def ontrail(c): return any((c[0]+a,c[1]+y,c[2]+z) in near for a in(-1,0,1) for y in(-1,0,1) for z in(-1,0,1))
    dc=lambda c: math.dist((c[0]+.5,c[1],c[2]+.5),cube) if cube else 99
    L0=min(dc(start),8)-1.5
    for name,ok,lim in (('trail',ontrail,L0),('sight',lambda c:ontrail(c) or seen(c),L0),('sight, past the cube too',lambda c:ontrail(c) or seen(c),-9)):
        D={start:(0,None)}; q=[start]; far=[]
        for c in q:
            if D[c][0]>=40: continue
            for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
                for dy in(0,1,-1,-2,-3):
                    n=(c[0]+dx,c[1]+dy,c[2]+dz)
                    if n in D: break
                    if not stand(n) or (dy==1 and not op((c[0],c[1]+2,c[2]))) or dy<0 and not all(op((n[0],yy,n[2])) for yy in range(n[1],c[1]+2)): continue
                    if dc(n)<lim or not ok(n): break
                    D[n]=(D[c][0]+1,c); q.append(n); break
        far=[(D[c][0],c) for c in D if D[c][0]>=16 and (dc(c)>=16 if cube else math.dist(c,start)>=12)]
        m=max(D.values(),key=lambda v:v[0])[0]
        print('   ',name,'cells',len(D),'longest',m,'| 16+ steps, 16+ from cube:',len(far),min(far,default=None),'| farthest from cube',round(max(dc(c) for c in D),1))

    # a picture of the feet's level about the start
    for y in (1,0,-1,-2):
        print('   y',start[1]+y,' / '.join(''.join('@' if (start[0]+i,start[1]+y,start[2]+j)==start else 'C' if cube and (math.floor(cube[0]),math.floor(cube[2]))==(start[0]+i,start[2]+j) else {'lava':'~',None:'?'}.get(get((start[0]+i,start[1]+y,start[2]+j)),'.' if op((start[0]+i,start[1]+y,start[2]+j)) else '#') for i in range(-9,10)) for j in range(-9,10)))
