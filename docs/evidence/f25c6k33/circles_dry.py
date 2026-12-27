"""F-25c6k33: circles.py's circles with no pickaxe, those of a player held by water it is not in left out too. python3 circles_dry.py RUN..."""
import sys,re,math,collections; sys.path[:0]=['tools/eval','docs/evidence/eval/e40c15']
import stuck_by_change as T
from pathlib import Path
C=re.compile(r'(Climb[^:]*?)(?: at [^:]*)?: (.*?)(?: \(tried.*)?$')
def kind(g):
    m=re.search(r'- (Climb (?:toward the surface for \w+|to find another way|out to look for animals)|climb away from here): (.*)',g)
    if not m: return None
    s=m[2]
    b='WALL' if 'to the wall' in s else 'CAME' if 'back the way it came' in s else 'OWN' if 'its own way back' in s else 'UP'
    return m[1],b
res=[];tot=collections.Counter()
for run in sys.argv[1:]:
  for d in sorted(Path(run).iterdir()):
    if not (d/'eval-result.json').exists(): continue
    for n,p in T.players(d).items():
      G=p.goals;i=0
      while i<len(G):
        if not kind(G[i][2]): i+=1; continue
        j=last=i; low=high=G[i][1][1]; seq=[kind(G[i][2])]
        while j+1<len(G) and math.hypot(G[j+1][1][0]-G[i][1][0],G[j+1][1][2]-G[i][1][2])<=8 and abs(G[j+1][1][1]-G[i][1][1])<=6:
          if any(G[last][0]<x<=G[j+1][0] for x in p.deaths): break
          j+=1
          if kind(G[j][2]): last=j; seq.append(kind(G[j][2]))
          elif G[j][0]-G[last][0]>400: break
        # changes between going up and going back
        g=[('B' if b in('CAME','OWN') else 'U') for _,b in seq]; sw=sum(a!=b for a,b in zip(g,g[1:])); wc=sum({a[1],b[1]}=={'WALL','CAME'} for a,b in zip(seq,seq[1:]))
        e=G[last+1][0] if last+1<len(G) else p.total
        if sw>=8:
          fam=collections.Counter(f for f,_ in seq).most_common(1)[0][0]; bk=collections.Counter(b for _,b in seq)
          m=(e-G[i][0])/1200; pair='own' if bk['OWN']>bk['CAME'] else 'came'
          up='wall' if bk['WALL']>=bk['UP']/2 else 'dig'
          res.append((m,run,d.name,n,round(G[i][0]),G[i][1],sw,wc,fam,f'{up}/{pair}',dict(bk)))
        i=last+1
res.sort(key=lambda r:-r[0])

a=collections.Counter();c=collections.Counter();w=collections.defaultdict(set)
for r in res:
  for k in ((r[1],'all'),('fam',r[8]),('pair',r[9])): a[k]+=r[0]; c[k]+=1; w[k].add(r[1:4])
for k in sorted(a,key=str): (lambda *a,**k:None)(k,f'{a[k]:.1f} min',c[k],'circles',len(w[k]),'players')
(lambda *a,**k:None)('--- pure: no net dig, wall/back')
P=[r for r in res if r[7]>=8 or r[9].startswith('wall')]
P.sort(key=lambda r:-r[0]); t=collections.Counter()
for r in P[:22]: (lambda *a,**k:None)(f'{r[0]:.1f}',*r[1:])
for r in P: t[r[1]]+=r[0]; t[r[8]]+=r[0]
(lambda *a,**k:None)(len(P),dict(t),len({r[1:4] for r in P}))
(lambda *a,**k:None)('--- split')
import causes as CC
PP={}; q=collections.Counter(); wh=collections.defaultdict(set)
for r in P:
    key=(r[1],r[2])
    if key not in PP: PP[key]=T.players(Path(r[1])/r[2])
    p=PP[key][r[3]]; a=r[4]; L=[x for t,x in p.lines if a-50<=t<=a+r[0]*1200+50 and x.startswith(r[3]+' ')]
    pick=any('way up: depth' in x for x in L); wet=sum('Get out of the water' in g[2] for g in p.goals if a<=g[0]<=a+r[0]*1200); hand=sum(' by hand' in g[2] for g in p.goals if a<=g[0]<=a+r[0]*1200)
    portal='find another way' in r[8]
    s=('for its portal (F-35c3)' if portal else 'pickaxe (F-22c207)' if pick else 'no pickaxe')+(' wet' if wet>5 else '')
    q[s]+=r[0]; wh[s].add(r[1:4]); 
    if r[0]>=2.5: (lambda *a,**k:None)(f'{r[0]:.1f}',*r[1:5],r[8][-10:],s,'wet',wet,'hand',hand,'sw',r[6],[re.sub(r'^\w+ ','',x)[:120] for x in L if 'way up: depth' in x][:1])
for k,v in q.most_common(): (lambda *a,**k:None)(f'{v:.1f} min',k,len(wh[k]),'players')
(lambda *a,**k:None)('--- by bag')
q=collections.Counter(); wh=collections.defaultdict(set); off=collections.Counter(); own=collections.Counter(); by=collections.Counter()
for r in P:
    p=PP[(r[1],r[2])][r[3]]; a=r[4]; b=a+r[0]*1200; pc=CC.Piece(p,a,b)
    s='for its portal' if 'find another way' in r[8] else ('pickaxe' if pc.pick else 'no pickaxe'); by[r[1],s]+=r[0]
    q[s]+=r[0]; wh[s].add(r[1:4])
    if not hasattr(p,'_pc'): p._pc=p.pieces()
    off[s]+=sum(m*max(0,min(b,y)-max(a,x))/max(1,y-x) for x,y,m in p._pc)
    if r[0]>=2.5: (lambda *a,**k:None)(f'{r[0]:.1f}',*r[1:5],r[8][-10:],s)
for k in q: (lambda *a,**k:None)(k,f'{q[k]:.1f} min, official has {off[k]:.1f}',len(wh[k]),'players')
(lambda *a,**k:None)({k:round(v,1) for k,v in by.items()})

import re as R
q=collections.Counter();wh=collections.defaultdict(set)
for r in P:
    p=PP[(r[1],r[2])][r[3]]; a=r[4]; b=a+r[0]*1200
    if 'find another way' in r[8] or CC.Piece(p,a,b).pick: continue
    x0,y0,z0=r[5]; why=[]
    wet=sum('Get out of the water' in g[2] for g in p.goals if a<=g[0]<=b)>5
    for t,x in p.lines:
        if t>b: break
        if x.startswith(r[3]+' ') and 'too wide to get out from under' in x:
            m=R.search(r'at (-?\d+), (-?\d+), (-?\d+) too',x); c=[int(v) for v in m.groups()]
            if math.dist(c,(x0,y0,z0))<=24 and not any(t<d<=a for d in p.deaths): why.append('too wide')
    if any('out from under the water' in g[2] for g in p.goals if a-1200<=g[0]<=b+1200): why.append('under water beside')
    k='wet, as counted' if wet else 'under wide water' if 'too wide' in why else 'out from under water within a minute' if why else 'dry'
    q[r[1],k]+=r[0]; q['all',k]+=r[0]; wh['all',k].add(r[1:4]); wh[r[1],k].add(r[1:4])
    if k=='dry' and r[0]>=2: print(f'{r[0]:.1f}',*r[1:6],r[8][-10:],r[10])
for k in sorted(q): print(*k,f'{q[k]:.1f}',len(wh[k]),'players')
