"""How much of the 3,600 ticks before each official stuck spell was spent at "waiting for a feasible step" (RUNNER 2's groups), the waits of
600 ticks or more in the batch, and what came after. usage: E40C14=<the data branch's e40c14/> idle.py spells.txt"""
import bisect,collections,os,re,sys
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from digest import cache,load
D=os.environ.get('E40C14','e40c14')+'/'
IDX={}
def tickof(B,i):
    x=IDX.setdefault(id(B),[b[0] for b in B]); k=bisect.bisect(x,i)
    if k==0: return B[0][1]
    if k==len(B): return B[-1][1]
    (a,p),(b,y)=B[k-1],B[k]
    return p+(y-p)*(i-a)/max(1,b-a)
rows=[]
for l in open(D+'stuck-table.txt'):
    m=re.match(r'([A-Z?]+) (\d+) (\w+) (\d+) pick',l)
    if m: rows.append((m[1],m[2],m[3],int(m[4])))
by=collections.defaultdict(list)
for g,s,w,t in rows:
    L,B=load(s); tks=[b[1] for b in B]; idx=[b[0] for b in B]
    key=(s,w)
    if key not in cache:
        G=[]
        for i,(tt,r) in enumerate(L):
            m=re.match(r'%s goal at \S+ \S+ \S+: (.*)'%w,r)
            if m: G.append((tickof(B,i),m[1]))
        cache[key]=G
    G=cache[key]; idle=0;home=0
    j=max(0,bisect.bisect_left([g[0] for g in G],t-3600)-1)
    for (a,x),(b,_) in zip(G[j:],G[j+1:]+[(288000,'')]):
        if a>t: break
        lo,hi=max(a,t-3600),min(b,t)
        if hi>lo and 'waiting for a feasible' in x: idle+=hi-lo
        if t-3600<=a<=t and 'Head back up toward home' in x: home+=1
    by[g].append((idle,home,s,w,t))
tot=0
for g,v in sorted(by.items(),key=lambda x:-len(x[1])):
    n=[x for x in v if x[0]>=1800]; tot+=len(n)
    print(f'{g:6} spells {len(v):3}  at least half of it standing with no step {len(n):3}  of those after its walk home was tried {sum(x[1]>0 for x in n)}  idle min {sum(x[0] for x in v)/1200:.0f}')
print('all',len(rows),'half idle',tot)

W=0;WH=0;N=0
for (seed,w),G in [(k,v) for k,v in cache.items() if isinstance(k,tuple)]:
    h=False
    for (a,x),(b,_) in zip(G,G[1:]+[(288000,'')]):
        if 'Head back up toward home' in x: h=a
        if 'waiting for a feasible' in x and b-a>=600:
            W+=b-a; N+=1
            if h is not False and a-h<200: WH+=b-a
print('in all, waits of 600 ticks or more with no step: %d, %.0f minutes; right after a walk home was asked %.0f minutes (players with an official spell only)'%(N,W/1200,WH/1200))
one=[tuple(l.split()[1:4]) for l in open(sys.argv[1]) if len(l.split())==5]
for g,v in by.items():
    for x in v:
        if (x[2],x[3],str(x[4])) in one and x[0]>=1800: print('  one-off, idle %4.0f ticks, home asked %d: %s %s %d'%(x[0],x[1],x[2],x[3],x[4]))
print('--- what came after the 54')
al=collections.defaultdict(list)
for g,s,w,t in rows: al[s,w].append(t)
again=0; out=collections.Counter(); T=[]
for g,v in by.items():
    for x in v:
        if x[0]<1800: continue
        s,w,t=x[2:5]; G=cache[s,w]; a=[u for u in al[s,w] if t<u<=t+4800]; again+=bool(a)
        k=bisect.bisect([q[0] for q in G],t); first=next((q for q in G[k:] if not re.search('waiting for a feasible|no progress here|no way on',q[1])),None)
        if first: T.append(first[0]-t)
print('another official spell within 4,800 ticks:',again,'of 54; back to a step of its plan after, median ticks',sorted(T)[len(T)//2],'three quarters',sorted(T)[3*len(T)//4],'n',len(T))
