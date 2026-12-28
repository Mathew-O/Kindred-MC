"""F-25c6k53: minutes in which a player goes by turns between its portal and "Climb to find another way".
turns.py GAMES_DIR BATCH [EVAL_TOOLS]   GAMES_DIR/BATCH/SEED/SEED/{console.txt,eval-result.json}
A minute counts when, in its 1,200 ticks, the player was given three or more steps toward its portal and three or more of that climb, in the Overworld, all within 32 blocks across.
Official: those minutes that lie in the eval's own stuck time (a stuck spell's 3,600 ticks, or the ticks latched after it)."""
import sys,re,json,glob,os,collections
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,sys.argv[3] if len(sys.argv)>3 else 'tools/eval')
import missed_stuck as M
P=re.compile(r'(Walk to the portal|Make a way to the portal|Walk into the portal|to dig down to the portal|Dig down to the portal|Down its own way to the portal|Climb up to the portal)')
C=re.compile(r'Climb to find another way')
def game(d):
    r=json.load(open(d/'eval-result.json')); L=list(M.lines(d)); at=M.clock(L,r['ticksRun']); n=collections.Counter(t for t,_ in L); k=collections.Counter()
    G=collections.defaultdict(list); neth=collections.Counter(); latched=collections.defaultdict(list); so=collections.Counter()
    for t,x in L:
        tk=at(t)+(at(t+1)-at(t))*k[t]/n[t]; k[t]+=1
        m=re.match(r'(\w+) steps through the portal from (\w+)',x)
        if m: neth[m[1]]=m[2]=='overworld'
        m=re.match(r'(\w+) died at',x)
        if m: neth[m[1]]=0
        m=M.GOAL.match(x)
        if m and not neth[m[1]]:
            w='P' if P.search(m[5]) else 'C' if C.search(m[5]) else '-'
            G[m[1]].append((tk,int(m[2]),int(m[3]),int(m[4]),w))
        m=re.match(r'(\w+) leg still without headway .*? (\d+) ticks latched in all',x)
        if m: latched[m[1]].append((tk-(int(m[2])-so[m[1]]),tk)); so[m[1]]=int(m[2])
    for p,g in G.items():
        st=[(s['tick']-3600,s['tick']) for s in r['players'][p]['stuck']]+latched[p]
        B=collections.defaultdict(list)
        for q in g: B[int(q[0]//1200)].append(q)
        for b,q in sorted(B.items()):
            c=collections.Counter(z[4] for z in q)
            if c['P']<3 or c['C']<3: continue
            if any(max(z[i] for z in q)-min(z[i] for z in q)>32 for i in(1,3)): continue
            o=set()
            for a,e in st: o.update(range(max(b*1200,int(a)),min(b*1200+1200,int(e))))
            yield p,b,q[0][1:4],c['P'],c['C'],len(o)/1200
if __name__=='__main__':
    tot=[0,0]; b=sys.argv[2]
    for d in sorted(glob.glob(f'{sys.argv[1]}/{b}/*/*/')):
        if not os.path.exists(d+'console.txt'): continue
        s=d.rstrip('/').split('/')[-1]; A=collections.defaultdict(list)
        for x in game(Path(d)): A[x[0]].append(x)
        for p,v in A.items():
            m=len(v); o=sum(x[5] for x in v); tot[0]+=m; tot[1]+=o
            pl=collections.Counter(tuple(round(c/16)*16 for c in x[2]) for x in v)
            print(b,s,p,'min',m,'official %.1f'%o,'ticks',v[0][1]*1200,'to',v[-1][1]*1200+1200,'places',pl.most_common(3))
    print(b,'ALL min',tot[0],'official %.1f'%tot[1],flush=True)
