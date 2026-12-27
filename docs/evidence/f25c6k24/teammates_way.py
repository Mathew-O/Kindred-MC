import sys,re,math;sys.path[:0]=['tools/eval']
import stuck_by_change as T
from pathlib import Path
G=re.compile(r'(\w+) dig down to the portal: given up for the portal at (-?\d+), (-?\d+), (-?\d+)')
N=re.compile(r'(\w+) dry start for its dig down to the portal at (-?\d+), (-?\d+), (-?\d+): none from')
def ins(p):
    out=[]
    for (a,A,w),(b,B,v) in zip(p.goals,p.goals[1:]):
        if any(a<x<=b for x in p.deaths): continue
        far=math.hypot(A[0]-B[0],A[2]-B[2])
        if math.hypot(A[0]/8-B[0],A[2]/8-B[2])<30 and far>(b-a)/3+16 and far>12 and not math.hypot(A[0]*8-B[0],A[2]*8-B[2])<60: out.append((b,A))
    return out
rows=[]
for run in sys.argv[1:]:
  for d in sorted(Path(run).iterdir()):
    if not (d/'eval-result.json').exists(): continue
    tx=(d/'console.txt').read_text(errors='replace')
    if 'given up for the portal at' not in tx and ': none from' not in tx: continue
    pl=T.players(d); I={n:ins(p) for n,p in pl.items()}
    for n,p in pl.items():
        until=-1
        for t,x in p.lines:
            m=x.startswith(n+' ') and (G.match(x) or N.match(x))
            if not m or t<until: continue
            P=tuple(int(c) for c in m.groups()[1:]); kind='given up' if G.match(x) else 'no start'
            ends=[(p.total,'end')]+[(b,'Nether') for b,_ in I[n] if b>t][:1]+[(x,'died') for x in p.deaths if x>t][:1]
            e,why=min(ends); until=e
            mates=[(b,k) for k in pl if k!=n for b,A in I[k] if math.hypot(A[0]-P[0],A[2]-P[2])<16 and b<=e]
            own=[b for b,A in I[n] if math.hypot(A[0]-P[0],A[2]-P[2])<16 and b<=t]
            m1=min(mates) if mates else None
            mm=(e-max(t,m1[0]))/1200 if m1 else 0
            again=any(b>e for b,_ in I[n]) or why=='Nether'
            rows.append((run,d.name,n,kind,round(t/1200),P,round((e-t)/1200,1),why,f'{m1[1]} at {m1[0]/1200:.0f}' if m1 else 'none',round(mm,1),'own before' if own else '-',f'left {(p.total-t)/1200:.0f}','in again' if again else 'never again'))
for r in rows: print(*r,sep=' | ')
B=[r for r in rows if r[8]!='none']
print('B1 players',len({r[:3] for r in B}),'min',sum(r[9] for r in B),'of',len({r[:3] for r in rows}),'players',sum(r[6] for r in rows))
