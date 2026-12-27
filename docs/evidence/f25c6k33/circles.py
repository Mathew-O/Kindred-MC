"""F-25c6k33: circles of a climb and a walk back. python3 circles.py RUN... , each a folder of seed folders; from the root of a checkout that has
tools/eval/stuck_by_change.py (#1020). "Pure" is what the page counts; "by bag" splits it; "walks" says how its walks back ended."""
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
for r in res[:int(28)]: print(f'{r[0]:.1f}',*r[1:])
a=collections.Counter();c=collections.Counter();w=collections.defaultdict(set)
for r in res:
  for k in ((r[1],'all'),('fam',r[8]),('pair',r[9])): a[k]+=r[0]; c[k]+=1; w[k].add(r[1:4])
for k in sorted(a,key=str): print(k,f'{a[k]:.1f} min',c[k],'circles',len(w[k]),'players')
print('--- pure: no net dig, wall/back')
P=[r for r in res if r[7]>=8 or r[9].startswith('wall')]
P.sort(key=lambda r:-r[0]); t=collections.Counter()
for r in P[:22]: print(f'{r[0]:.1f}',*r[1:])
for r in P: t[r[1]]+=r[0]; t[r[8]]+=r[0]
print(len(P),dict(t),len({r[1:4] for r in P}))
print('--- split')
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
    if r[0]>=2.5: print(f'{r[0]:.1f}',*r[1:5],r[8][-10:],s,'wet',wet,'hand',hand,'sw',r[6],[re.sub(r'^\w+ ','',x)[:120] for x in L if 'way up: depth' in x][:1])
for k,v in q.most_common(): print(f'{v:.1f} min',k,len(wh[k]),'players')
print('--- by bag')
q=collections.Counter(); wh=collections.defaultdict(set); off=collections.Counter(); own=collections.Counter(); by=collections.Counter()
for r in P:
    p=PP[(r[1],r[2])][r[3]]; a=r[4]; b=a+r[0]*1200; pc=CC.Piece(p,a,b)
    s='for its portal' if 'find another way' in r[8] else ('pickaxe' if pc.pick else 'no pickaxe'); by[r[1],s]+=r[0]
    q[s]+=r[0]; wh[s].add(r[1:4])
    if not hasattr(p,'_pc'): p._pc=p.pieces()
    off[s]+=sum(m*max(0,min(b,y)-max(a,x))/max(1,y-x) for x,y,m in p._pc)
    if r[0]>=2.5: print(f'{r[0]:.1f}',*r[1:5],r[8][-10:],s)
for k in q: print(k,f'{q[k]:.1f} min, official has {off[k]:.1f}',len(wh[k]),'players')
print({k:round(v,1) for k,v in by.items()})
print('--- walks')
tt=[0,0,0]; mins=collections.Counter()
for r in P:
    p=PP[(r[1],r[2])][r[3]]; a=r[4]; b=a+r[0]*1200
    if 'find another way' in r[8] or CC.Piece(p,a,b).pick: continue
    G=[g for g in p.goals if a<=g[0]<=b]; up=lv=dn=0; i=0
    while i<len(G):
        k=kind(G[i][2])
        if k and k[1] in('CAME','OWN'):
            j=i
            while j+1<len(G) and kind(G[j+1][2]) and kind(G[j+1][2])[1] in('CAME','OWN'): j+=1
            if j+1<len(G):
                d=G[j+1][1][1]-G[i][1][1]; up+=d>0; lv+=d==0; dn+=d<0
            i=j+1
        else: i+=1
    tt[0]+=up;tt[1]+=lv;tt[2]+=dn; n=max(1,up+lv+dn)
    mins['half or more end no higher' if (lv+dn)/n>=.5 else 'fewer']+=r[0]
print('walks back ended higher/level/lower',tt,dict(mins))
