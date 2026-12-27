import sys,re,math,json,gzip;sys.path[:0]=['tools/eval','docs/evidence/eval/e40c15']
import stuck_by_change as T, causes as C
from pathlib import Path
W=re.compile(r'too wide to get out from under'); AT=re.compile(r'tunnel at (-?\d+), (-?\d+), (-?\d+)')
rows=[]
for run in sys.argv[1:]:
  for d in sorted(Path(run).iterdir()):
    if not (d/'eval-result.json').exists() or 'too wide to get out' not in (d/'console.txt').read_text(errors='replace'): continue
    pl=T.players(d)
    for n,p in pl.items():
        until=-1
        for t,x in p.lines:
            if not x.startswith(n+' ') or not W.search(x) or t<until: continue
            c=tuple(map(int,AT.search(x).groups())); e=p.total;why='end'
            dd=[y for y in p.deaths if y>t]
            if dd and dd[0]<e: e=dd[0];why='died'
            for g,A,w in p.goals:
                if g<=t: continue
                if g>=e: break
                if A[1]>=c[1]+8 or A[1]>=62: e=g;why=f'up at Y {A[1]:.0f}';break
                if math.hypot(A[0]-c[0],A[2]-c[2])>24: e=g;why=f'off {tuple(map(int,A))}';break
            until=e; q=C.Piece(p,t,e); m=(e-t)/1200
            L=[z for y,z in p.lines if t<=y<=e and z.startswith(n)]
            top=sorted(((v,re.sub(r'(clear|toward|at|step) -?\d.*','',re.sub(r'.*? - ','',re.sub(r' \(tried.*','',k)))[:60]) for k,v in q.time.items()),reverse=True)
            agg={}
            for v,k in top: agg[k]=agg.get(k,0)+v
            rp=[(abs(int(f.name.split('-')[-1])-t),f) for f in d.glob(f'replays/*/{n}-*')]; R=''
            for _,f in sorted(rp)[:1]:
                j=json.loads((f/'replay.json').read_text()); R=f"replay {j['tick']} health {j['health']:.0f} food {j['food']}"
            rows.append((run,d.name,n,round(t),c,round(m,1),why,'pick' if q.pick else 'no pick',R,'open roof',sum('open the roof' in z for z in L),'swim lines',sum('native_break COMPLETED' in z and 'swim up' in z for z in L),[(k,round(v/1200,1)) for k,v in sorted(agg.items(),key=lambda z:-z[1])[:4]]))
for r in rows: print(*r,sep=' | ')
B=[r for r in rows if r[5]>=3]; print(len(rows),'lines; 3 min and more:',len(B),'stays',len({r[:3] for r in B}),'players',round(sum(r[5] for r in B),1),'min')
