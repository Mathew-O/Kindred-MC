import sys,re,math;sys.path[:0]=['tools/eval']
import stuck_by_change as T
from pathlib import Path
exec(open(Path(__file__).with_name('teammates_way.py')).read().split('rows=[]')[0].split('G=re')[0]); exec('def ins'+open(Path(__file__).with_name('teammates_way.py')).read().split('def ins')[1].split('rows=[]')[0])
four=lambda s:s.count('a drop past the step')==4
rows=[]
for run in sys.argv[1:]:
  for d in sorted(Path(run).iterdir()):
    if not (d/'eval-result.json').exists(): continue
    if 'time 4 (F' not in (d/'console.txt').read_text(errors='replace'): continue
    pl=T.players(d)
    for n,p in pl.items():
        I=ins(p); spent=False; until=-1; pos=None
        L=[(t,x[len(n)+1:]) for t,x in p.lines if x.startswith(n+' ')]
        for i,(t,x) in enumerate(L):
            if x.startswith('dig down to the portal: begun'): spent=False
            if 'no step down at' in x: 
                pos=re.search(r'at (-?\d+, -?\d+, -?\d+)',x)[1]
                if 'time 4 (F' in x: spent=True
            if x.startswith('dig down to the portal: from Y') and 'ended refused' in x and four(x) and spent:
                ends=[(p.total,'end')]+[(b,'Nether') for b,_ in I if b>t][:1]+[(y,'died') for y in p.deaths if y>t][:1]
                e,why=min(ends)
                nx=[(u,'dig from '+re.search(r'begun at ([-\d, ]+), the',y)[1]) for u,y in L[i+1:] if y.startswith('dig down to the portal: begun')][:1]
                f=min([(e,why)]+nx)
                rows.append((run,d.name,n,round(t/1200),pos,round((e-t)/1200,1),why,round((f[0]-t)/1200,1),f[1],t<until)); until=max(until,e)
for r in rows: print(*r,sep=' | ')
print('players',len({r[:3] for r in rows}),'min',round(sum(r[5] for r in rows if not r[9]),1),'till next dig',round(sum(r[7] for r in rows),1))
