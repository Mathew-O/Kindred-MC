from map45 import *
import heapq,math,glob
K={ # start, goal test, trail window before
'31102026K':((136,58,-188),lambda c:c[0]>=144,'walking: along the fortress'),
'606S':((-106,54,212),lambda c:c[2]>=245,'fight: closing on a blaze 15 off'),
'202K':((269,70,-295),lambda c:c[2]<=-300,'rest; the walk to it'),
'303E':((11,66,-20),lambda c:abs(c[0]-23)<=3 and abs(c[2]+26)<=3,'fight: closing on a piglin 14 off'),
'707S':((80,61,44),lambda c:c[0]<=66,'fight; its way on west'),
'101S':((-251,45,-51),lambda c:c[0]>=-240,'fight; its way east'),
'505K':((203,43,13),None,'digging'),
'303S18':((-13,89,-33),None,'waiting'),
'303K18':((-8,59,14),None,'waiting'),
'505E18':((-390,51,145),None,'fight/back off'),
'202E18':((-20,60,46),None,'fight')}
def trail(k):
    b,s,p,t,at=CASES[k]; T=[]
    L=[l for l in open(f'{b}/{s}/{s}/console.txt',errors='replace').read().split('\n') if p in l]
    i=max(j for j,l in enumerate(L) if f'(tick {t}' in l and 'died' in l)
    for l in L[max(0,i-260):i]:
        for m in re.finditer(r'(?:goal at| at) (-?\d+),? (-?\d+),? (-?\d+)',l):
            c=tuple(map(int,m.groups()))
            if math.dist(c,at)<40 and c[1]>=at[1]-3: T.append(c)
    return list(dict.fromkeys(T))[-60:]+[at]
def run(k):
    w,at=world(k); st,goal,what=K[k]
    # its own footing where the ground is not generated: the start stands on its own block
    if not solid(w.get(st[0],st[1]-1,st[2])): w.over[st[0],st[1]-1,st[2]]='cobblestone'
    eyes=[(x+.5,y+1.62,z+.5) for x,y,z in trail(k)]
    @functools.lru_cache(None)
    def seen(x,y,z):
        for e in eyes:
            for tx,ty,tz in ((x+.5,y+.02,z+.5),(x+.5,y+.9,z+.5)):
                d=math.dist(e,(tx,ty,tz)); 
                if d>48: continue
                n=max(1,int(d*4)); ok=True
                for i in range(1,n):
                    q=i/n; b=w.get(*(math.floor(e[j]+((tx,ty,tz)[j]-e[j])*q) for j in range(3)))
                    if b is None or solid(b): ok=False;break
                if ok:return True
        return False
    @functools.lru_cache(None)
    def clear(x,y,z,r):
        return all(drop(w,x+a,y,z+b) is None for a in range(-r,r+1) for b in range(-r,r+1))
    def nb(c):
        x,y,z=c
        for a in (-1,0,1):
            for b in (-1,0,1):
                if not(a or b): continue
                for dy in (0,1,-1,-2,-3):
                    n=(x+a,y+dy,z+b)
                    if stand(w,*n):
                        if a and b and not(is_open(w.get(x+a,max(y,y+dy),z)) and is_open(w.get(x,max(y,y+dy),z+b))): break
                        if dy==1 and not is_open(w.get(x,y+2,z)): break
                        if dy<0 and not all(is_open(w.get(x+a,q,z+b)) for q in range(y+dy,y+2)): break
                        yield n,math.hypot(a,b)+.3*abs(dy); break
    def dij(ok,end,limit=70):
        D={st:0}; Q=[(0,st)]
        while Q:
            d,c=heapq.heappop(Q)
            if d>D[c]: continue
            if end(c): return round(d,1)
            if d>limit: return None
            for n,l in nb(c):
                if d+l<D.get(n,1e9) and ok(n) and seen(*n): D[n]=d+l; heapq.heappush(Q,(d+l,n))
        return None
    near=lambda c:math.dist(c,st)<=3 # its first steps, off the edge it stands on
    out=[dij(lambda n:True,lambda c:clear(*c,2)),dij(lambda n:True,lambda c:clear(*c,1))]
    if goal: out+=[dij(lambda n:True,goal),dij(lambda n:near(n) or clear(*n,2),goal),dij(lambda n:near(n) or clear(*n,1),goal)]
    print(f'{k:10} {what:34} eyes {len(eyes):3} | to a cell 2 clear {out[0]}, 1 clear {out[1]}',f'| way {out[2]}, 2 clear {out[3]}, 1 clear {out[4]}' if goal else '')
for k in ('202K','707S','101S'): run(k)
