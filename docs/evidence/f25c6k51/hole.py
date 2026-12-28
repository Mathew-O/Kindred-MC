"""F-25c6k51: hurt and out of food, shut in where it looks for food, and never climbing. hole.py RUN ...   a RUN holds SEED/SEED/console.txt
Shut in: a line "hungry look planned from A (n of N nodes, ends E, incomplete)" with N of SMALL or fewer: the whole ground it can walk to.
A spell: such looks no more than GAP ticks apart, 1,200 ticks or more; ends at a look over more ground, a death, a portal, a hold.
Taken out: climbing over 15 % of it; look and climb by turns five times or more (F-25c4hh); night over half of it (F-25c4ea5's hours)."""
from pathlib import Path
import sys,re,collections
sys.dont_write_bytecode=True
E=Path(__file__).resolve().parents[1]; sys.path[:0]=[str(E/'F-25c4ge1-scripts'),str(E/'eval'/'deaths-reached'/'scripts')]
from facts import NAMES
from slept import games,days
CLIMB=re.compile(r"[Cc]limb|Pillar"); WAIT=re.compile(r"[Ww]ait|heal before")
def kind(q):
    if re.search(r"[Ff]ish",q): return "fish"
    if CLIMB.search(q): return "climb"
    if re.search(r"(Explore|Cut through).*for animals|Explore for animals|saw game|saw animals",q): return "look"
    if "fight back" in q or "outmatched" in q: return "fight"
    if WAIT.search(q): return "wait"
    if "try elsewhere" in q or "dig toward elsewhere" in q: return "elsewhere"
    return "other"
def spells(G,SMALL=40,GAP=600,MIN=1200):
    for r,s,L,tick in G:
        ns,end=days(L,tick)
        for p in NAMES:
            sp=[]; cur=None; g=[]; dead=[]
            for i,x in enumerate(L):
                if p not in x[:40]: continue
                m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',x)
                if m: g.append((tick(i),kind(m[4]),tuple(map(int,m.groups()[:3])),m[4])); continue
                m=re.match(p+r' died at .*?: (.*?) \(tick (\d+)',x)
                if m: dead.append((int(m[2]),m[1]))
                if m or re.match(p+r' steps through',x):
                    if cur: cur['why']='died' if m else 'portal'; sp.append(cur)
                    cur=None; continue
                m=re.match(p+r' hungry look planned from (-?\d+), (-?\d+), (-?\d+) \((\d+) of (\d+) nodes, ends .*?, (\w+)\)',x)
                if not m: continue
                t=tick(i); at=tuple(map(int,m.groups()[:3])); small=int(m[5])<=SMALL and m[6]=='incomplete'
                if cur and (t-cur['t1']>GAP or not small): cur['why']='more ground' if not small and t-cur['t1']<=GAP else 'no look for %d'%GAP; sp.append(cur); cur=None
                if small:
                    if not cur: cur=dict(t0=t,t1=t,at=[],why='end')
                    cur['t1']=t; cur['at'].append(at)
            if cur: sp.append(cur)
            for c in sp:
                n=c['t1']-c['t0']
                if n<MIN: continue
                T=collections.Counter(); turns=0; prev=None; q=[e for e in g if c['t0']<=e[0]<=c['t1']]
                for a,b in zip(q,q[1:]+[(c['t1'],)]):
                    T[a[1]]+=b[0]-a[0]
                    if prev=='look' and a[1]=='climb': turns+=1
                    if a[1] in('look','climb'): prev=a[1]
                ngt=sum(any(d-200<=t<=stop for z,d,stop,sl,f in ns) for t in range(c['t0'],c['t1'],100))*100/n
                k='by night' if ngt>.5 else 'by turns (F-25c4hh)' if turns>=5 else 'climbs too' if T['climb']>.15*n else 'THE ROW'
                yield dict(run=r,s=s,p=p,t0=c['t0'],m=n/1200,k=k,turns=turns,T={a:round(b/n,2) for a,b in T.most_common(4)},at=c['at'][0],spread=[max(a[j] for a in c['at'])-min(a[j] for a in c['at']) for j in range(3)],why=c['why'],
                    after=next(((t-c['t1'],w) for t,w in dead if 0<=t-c['t1']<=3000),None),nxt=next((e[3][:80] for e in g if e[0]>c['t1']+20),''))
if __name__=='__main__':
    G=list(games(sys.argv[1:]))
    for small in(10,40,100):
        for gap in(300,600,1200):
            X=list(spells(G,small,gap)); R=[x for x in X if x['k']=='THE ROW']
            print('ground of',small,'or fewer, gap',gap,'| all %d, %.1f min'%(len(X),sum(x['m'] for x in X)),'| row %d, %.1f min'%(len(R),sum(x['m'] for x in R)),len({(x['run'],x['s']) for x in R}),'games')
    X=list(spells(G))
    for k in sorted({x['k'] for x in X}): v=[x for x in X if x['k']==k]; print(k,len(v),'%.1f min'%sum(x['m'] for x in v),len({(x['run'],x['s']) for x in v}),'games','by run',{r:round(sum(x['m'] for x in v if x['run']==r),1) for r in sys.argv[1:]},'dead within 3,000 ticks',sum(bool(x['after']) for x in v))
    for x in sorted(X,key=lambda x:(x['k'],x['run'],x['s'],x['t0'])): print(x['k'],'|',x['run'],x['s'],x['p'],x['t0'],'%.1f'%x['m'],x['at'],'spread',x['spread'],x['T'],'turns',x['turns'],'|',x['why'],'|',x['after'] or '','|',x['nxt'])
