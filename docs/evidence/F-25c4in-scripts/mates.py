"""Distance to the nearest teammate at each death and each fast loss of health: run in a folder of SEED.txt (consoles) after deaths.py. Read only, stdlib."""
import re,json,bisect,collections,glob
S='101 202 20261030 303 31102026 404 505 606 707 8675309'.split(); W=['Kindred','Echo','Sol']
rows=json.load(open('deaths.json'))
MOB=r'zombie|skeleton|spider|creeper|drowned|husk|piglin|blaze|ghast|hoglin|magma|slime|witch|enderman|silverfish|bogged|stray|phantom|pillager|bear|wither|brute'
pos_re=re.compile(r'(?:goal at|walk toward [^:]*: .* at|; at| at) (-?\d+),? (-?\d+),? (-?\d+)')
def sec(l):
    m=re.match(r'\[(\d+):(\d+):(\d+)\]',l); return int(m[1])*3600+int(m[2])*60+int(m[3]) if m else None
NN=[];ND=[];ALL=collections.Counter(); D=collections.Counter(); Nmix=[]
for s in S:
    L=open(s+'.txt',errors='replace').read().splitlines()
    P={w:[] for w in W};H={w:[] for w in W};hurt=[];dead=[];A={w:[] for w in W}
    for l in L:
        t=sec(l)
        if t is None: continue
        m=re.search(r'\]: (Kindred|Echo|Sol) (.*)',l)
        if not m: continue
        w,x=m[1],m[2]
        g=re.match(r'goal at (-?\d+) (-?\d+) (-?\d+):',x) or re.search(r'sides shut; at (-?\d+), (-?\d+), (-?\d+) in',x) or re.match(r'died at (-?\d+), (-?\d+), (-?\d+)',x) or re.match(r'respawned at (-?\d+), (-?\d+), (-?\d+)',x)
        if g: P[w].append((t,tuple(map(int,g.groups()))))
        h=re.search(r'health (\d+\.\d+)',x)
        if h: H[w].append((t,float(h[1])))
        a=re.search(r'weapon (\w+)',x)
        if a: A[w].append((t,a[1]))
        if x.startswith('hurt fast') and re.search(r'by .*('+MOB+')',x.split(';')[0]):
            q=re.search(r'sides shut; at (-?\d+), (-?\d+), (-?\d+) in',x)
            if q: hurt.append((t,w,tuple(map(int,q.groups()))))
        if x.startswith('died at'): dead.append((t,w,tuple(map(int,re.match(r'died at (-?\d+), (-?\d+), (-?\d+)',x).groups())),x))
    def near(seq,t,win):
        ts=[a for a,_ in seq]; i=bisect.bisect_right(ts,t); c=[seq[j] for j in(i-1,i) if 0<=j<len(seq) and abs(seq[j][0]-t)<=win]
        return min(c,key=lambda z:abs(z[0]-t))[1] if c else None
    def last(seq,t,win):
        ts=[a for a,_ in seq]; i=bisect.bisect_right(ts,t)-1
        return seq[i][1] if i>=0 and t-seq[i][0]<=win else None
    DI=collections.defaultdict(list)
    def nearest(t,w,p):
        r=[]
        for o in W:
            if o==w or not P[o]: continue
            ts=[a for a,_ in P[o]];i=bisect.bisect_right(ts,t);c=[P[o][j] for j in(i-1,i) if 0<=j<len(ts)]
            r.append((min(sum((a-b)**2 for a,b in zip(p,q))**.5 for _,q in c),min(abs(a-t) for a,_ in c),o))
        return min(r)
    def judge(t,w,p):
        best=None;unk=0
        for o in W:
            if o==w: continue
            q=near(P[o],t,3)
            if q is None: unk+=1;continue
            d=sum((a-b)**2 for a,b in zip(p,q))**.5
            if best is None or d<best[0]: best=(d,o)
        return best,unk
    spell={}
    for t,w,p in hurt:
        if w in spell and t-spell[w]<=10: spell[w]=t;continue
        spell[w]=t; b,u=judge(t,w,p); ALL['spells']+=1; NN.append((nearest(t,w,p),s,w,t))
        k='<=8' if b and b[0]<=8 else '<=16' if b and b[0]<=16 else 'far' if u==0 else 'unknown'
        ALL[k]+=1
        if k in('<=8','<=16'):
            o=b[1];h=last(H[o],t,20);ALL[k+(' health unknown' if h is None else ' over half' if h>10 else ' half or less')]+=1
    for t,w,p,x in dead:
        D['deaths']+=1;ND.append((nearest(t,w,p),s,w,t));b,u=judge(t,w,p); mob=re.search(MOB,x,re.I) is not None
        k='<=8' if b and b[0]<=8 else '<=16' if b and b[0]<=16 else 'far' if u==0 else 'unknown'
        D[k]+=1;D[k+(' mob' if mob else ' other')]+=1
        if k in('<=8','<=16'):
            o=b[1];print('DEATH',s,w,'%.0f'%b[0],o,'health',last(H[o],t,30),'weapon',last(A[o],t,60),x[x.find(':')+2:][:60])
print(dict(D));print(dict(ALL))

for name,X in(('deaths',ND),('struck',NN)):
    d=sorted(x[0][0] for x in X); print(name,len(d),'median %.0f'%d[len(d)//2],'within8',sum(v<=8 for v in d),'16',sum(v<=16 for v in d),'32',sum(v<=32 for v in d),'64',sum(v<=64 for v in d),'gap>5s',sum(x[0][1]>5 for x in X))
    for x in sorted(X)[:6]: print('   ',x)
