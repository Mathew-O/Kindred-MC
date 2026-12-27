"""F-25c6k44: "its own way back" and the climb by turns, the player no higher. python3 own_way.py RUN..., each a folder of seed folders; from a checkout with
tools/eval/stuck_by_change.py. A spell: a climb within 8 across, no other step for over 400 ticks. Counted: each stretch of 1,200 ticks or more without a
new highest place in which the two change over four times or more; then those of 20 changes or more, and those without the other walk back."""
import sys,re,math,collections; sys.path[:0]=['tools/eval','docs/evidence/eval/e40c15']
import stuck_by_change as T, causes as C
from pathlib import Path
def kind(w):
    if not re.search(r'[Cc]limb ',w): return None
    return 'OWN' if 'its own way back' in w else 'CAME' if 'back the way it came' in w else 'UP'
tot=collections.Counter(); who=collections.defaultdict(set); rows=[]
for run in sys.argv[1:]:
  for d in sorted(Path(run).iterdir()):
    if not (d/'eval-result.json').exists(): continue
    for n,p in T.players(d).items():
      G=p.goals; i=0
      while i<len(G):
        if not kind(G[i][2]): i+=1; continue
        j=last=i
        while j+1<len(G) and math.hypot(G[j+1][1][0]-G[i][1][0],G[j+1][1][2]-G[i][1][2])<=8 and not any(G[last][0]<x<=G[j+1][0] for x in p.deaths):
          j+=1
          if kind(G[j][2]): last=j
          elif G[j][0]-G[last][0]>400: break
        S=[(t,A[1],kind(w)) for t,A,w in G[i:last+1] if kind(w)]; end=G[last+1][0] if last+1<len(G) else p.total
        cut=[0]; hi=S[0][1]
        for k,(t,y,_) in enumerate(S):
          if y>hi: hi=y; cut.append(k)
        for a,b in zip(cut,cut[1:]+[len(S)]):
          seg=S[a:b]; t1=S[b][0] if b<len(S) else end
          sw=sum((x[2]=='OWN')!=(y[2]=='OWN') for x,y in zip(seg,seg[1:]))
          if t1-seg[0][0]>=1200 and sw>=4:
            m=(t1-seg[0][0])/1200; c=collections.Counter(x[2] for x in seg)
            stuck=sum(q*max(0,min(t1,y)-max(seg[0][0],x))/max(1,y-x) for x,y,q in p.pieces())
            rows.append((m,Path(run).name,d.name,n,round(seg[0][0]),tuple(map(int,G[i][1])),sw,dict(c),'pick' if C.Piece(p,seg[0][0],t1).pick else 'no pick',round(stuck,1)))
            tot[Path(run).name]+=m; tot[Path(run).name+' official']+=stuck; who[Path(run).name].add((d.name,n))
        i=last+1
for r in sorted(rows,key=lambda r:-r[0]): print(f'{r[0]:.1f}',*r[1:])
print({k:round(v,1) for k,v in tot.items()},{k:len(v) for k,v in who.items()},'players',len({r[1:4] for r in rows}),'minutes',round(sum(r[0] for r in rows),1))
for nm,f in (('20 changes or more',lambda r:r[6]>=20),('those, walk back in under a tenth (not F-25c6k33\'s)',lambda r:r[6]>=20 and r[7].get('CAME',0)*10<sum(r[7].values()))):
    X=[r for r in rows if f(r)]; print(nm,round(sum(r[0] for r in X),1),'min, official',round(sum(r[9] for r in X),1),'players',len({r[1:4] for r in X}),{k:round(sum(r[0] for r in X if r[1]==k),1) for k in sorted({r[1] for r in X})})
PP={}
def fam(r):
    root=next(q for q in sys.argv[1:] if Path(q).name==r[1]); k=(root,r[2])
    if k not in PP: PP[k]=T.players(Path(root)/r[2])
    G=[w for t,A,w in PP[k][r[3]].goals if r[4]<=t<=r[4]+r[0]*1200 and kind(w)]
    return 'find another way' if sum('find another way' in w for w in G)*2>len(G) else 'food, logs, animals'
q=collections.defaultdict(list)
for r in rows:
    if r[6]>=20 and r[7].get('CAME',0)*10<sum(r[7].values()): q[r[1],fam(r)].append(r)
for k,X in sorted(q.items()): print(k,round(sum(r[0] for r in X),1),'official',round(sum(r[9] for r in X),1),'players',sorted({(r[2],r[3]) for r in X}))
