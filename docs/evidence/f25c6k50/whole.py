"""whole.py: is Echo's climb still whole? The two kept moments' ground (ticks 239,640 and 259,400), walked from where it stood down its own places"""
import re,json,sys,collections,os
sys.dont_write_bytecode=True
exec(open(os.path.join(os.environ['K50'],'reach.py')).read().split('J=[')[0])
def load(d):
    j=json.load(open(d+'/replay.json')); o=j['origin']; z=j['size']; t=open(d+'/replay.snbt').read(); B={(o[0]+x,o[1]+y,o[2]+w):'air' for x in range(z[0]) for y in range(z[1]) for w in range(z[2])} # air is not listed
    for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)([^"]*)"',t): B[o[0]+int(m[1]),o[1]+int(m[2]),o[2]+int(m[3])]=m[4]+m[5]
    return B,o,j
Z=os.environ['REPLAYS']; A,oa,_=load(Z+'/Echo-239640'); B,ob,jb=load(Z+'/Echo-259400')
G=dict(A); G.update(B); both=[c for c in A if c in B]; print('cells read',len(G),'; in both',len(both),', changed between',sum(A[c]!=B[c] for c in both))
OPEN=re.compile(r'^(air|cave_air|void_air|water|torch|wall_torch|short_grass|tall_grass|glow_lichen|vine|fern|seagrass|kelp|snow\b|dandelion|poppy|rail)')
def op(c): return c in G and bool(OPEN.match(G[c]))
def wet(c): return G.get(c,'').startswith('water')
def stand(c):
    return op(c) and op((c[0],c[1]+1,c[2])) and (not op((c[0],c[1]-1,c[2])) and (c[0],c[1]-1,c[2]) in G or wet(c))
tr=[q for t,q in places('c16a','31102026','Echo',216000,259400)]
inb=[q for q in dict.fromkeys(tr) if q in G]; low=min(inb,key=lambda q:q[1])
print('places of its track in the ground read',len(inb),'lowest',low,'; not to be stood in now:',[(q,G[q],G.get((q[0],q[1]+1,q[2])),G.get((q[0],q[1]-1,q[2]))) for q in inb if not stand(q)][:40])
f=jb['at']; s=(int(ob[0]+f[0]),int(ob[1]+f[1]+.01),int(ob[2]+f[2])); print('stood at',s,stand(s))
tset=set(inb)
def bfs(s,near):
    D={s:None}; Q=collections.deque([s])
    while Q:
        c=Q.popleft()
        for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
            for dy in(1,0,-1,-2,-3):
                n=(c[0]+dx,c[1]+dy,c[2]+dz)
                if n in D or not stand(n): continue
                if dy==1 and not op((c[0],c[1]+2,c[2])): continue
                if dy<0 and not all(op((n[0],y,n[2])) for y in range(n[1],c[1]+2)): continue
                if near and not any(abs(n[0]-q[0])<=near and abs(n[1]-q[1])<=near and abs(n[2]-q[2])<=near for q in tset): continue
                D[n]=c; Q.append(n)
    return D
for near in (1,2,None):
    D=bfs(s,near); y=min(c[1] for c in D); lo=min((q for q in tset if q in D),key=lambda q:q[1],default=None)
    n=0;c=lo
    while c: n+=1; c=D[c]
    print('within',near,'of its places: walked',len(D),'cells, lowest',y,'; lowest of its own places got to',lo,'in',n,'steps')
