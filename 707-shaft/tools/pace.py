"""How fast each run went over the same first ticks, its slow ticks there, and time-limited lines."""
import re,json
from pathlib import Path
O=Path('tw/out')
def sec(t): h,m,s=map(int,t.split(':')); return h*3600+m*60+s
print('run  start  secs to ~4500 ticks  ticks/s | late ticks<4500: n, sum ms | late lines file n')
for n in ['A%d'%i for i in range(1,11)]+['L%d'%i for i in range(1,7)]:
    d=O/f'all3{n}-stage/707-r1'; st=None; pts=[]
    for l in open(d/'console.txt',errors='replace'):
        m=re.match(r'\[(\d\d:\d\d:\d\d)\]',l)
        if not m: continue
        if '/tick sprint' in l and st is None: st=sec(m[1])
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k and st: pts.append((int(k[1]),sec(m[1])-st))
    a=max((p for p in pts if p[0]<=4800),default=None)
    late=[json.loads(x) for x in open(d/'late-note.jsonl')]
    tot=[x for x in late if 'total' in x]; late=[x for x in late if 'tick' in x]
    e=[x for x in late if x['tick']<4500]
    T=min(tot,key=lambda x:abs(x['total']-4500)); b={int(k):int(v) for k,v in re.findall(r'(\d+)=(\d+)',T['ticks_by_10ms'])}
    print(n,'at',T['total'],'share>=10ms',round(sum(v for k,v in b.items() if k)/sum(b.values()),3),'>=20ms',round(sum(v for k,v in b.items() if k>1)/sum(b.values()),4),'think_ms',T['think_ms'],a,round(a[0]/max(1,a[1]),1) if a else None,'|',len(e),round(sum(x['ms'] for x in e)),'|',len(late),'keys',sorted(late[0])[:6] if n=='A1' else '')
