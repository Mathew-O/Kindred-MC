"""Every staged 707 run: its wall span, its pace over the first ~2,800 ticks, and this session's own commands of 5 s or more that overlapped it."""
import re,json,datetime as D
from pathlib import Path
cmds=[];open_={}
for l in open('/root/.claude/projects/-home-user-Kindred-MC/e90f8504-c271-568c-a479-0409e660e09c.jsonl'):
    try: j=json.loads(l)
    except Exception: continue
    ts=j.get('timestamp'); c=(j.get('message') or {}).get('content')
    if not ts or not isinstance(c,list): continue
    t=D.datetime.fromisoformat(ts.replace('Z','+00:00')).timestamp()
    for b in c:
        if b.get('type')=='tool_use' and b.get('name')=='Bash': open_[b['id']]=(t,b['input'].get('command',''),b['input'].get('run_in_background'))
        if b.get('type')=='tool_result' and b.get('tool_use_id') in open_:
            s,cmd,bg=open_.pop(b['tool_use_id']); cmds.append((s,t,cmd,bg))
heavy=re.compile(r'gradlew|gt\.sh|javac|unittest|pytest')
rows=[]
for d in Path('tw/out').glob('*-stage/707-r1'):
    n=d.parent.name[:-6]
    if not re.match(r'(water|f498|f35|all3|base)[A-Z]\d',n): continue
    st=None;last=None;p=None;t0=None
    day=D.datetime.fromtimestamp((d/'console.txt').stat().st_mtime,D.timezone.utc).date()
    for l in open(d/'console.txt',errors='replace'):
        m=re.match(r'\[(\d\d):(\d\d):(\d\d)\]',l)
        if not m: continue
        w=D.datetime(day.year,day.month,day.day,*map(int,m.groups()),tzinfo=D.timezone.utc).timestamp(); last=w
        if '/tick sprint' in l and st is None: st=w
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k and st and int(k[1])<=2800 and w>st: p=int(k[1])/(w-st)
    if st is None: continue
    ov=[(max(s,st),min(e,last),c,b) for s,e,c,b in cmds if min(e,last)-max(s,st)>=5 and 'twrun' not in c]
    h=[x for x in ov if heavy.search(x[2])]
    bgs=[c for s,e,c,b in cmds if b and heavy.search(c) and 'twrun' not in c and st-600<s<last]
    rows.append((st,n,D.datetime.fromtimestamp(st,D.timezone.utc).strftime('%d %H:%M'),round(last-st),round(p or 0,1),len(h),round(sum(e-s for s,e,_,_ in h)),round(sum(e-s for s,e,_,_ in ov)),len(bgs)))
print('run start span pace heavy_n heavy_s any_s bg_heavy')
for r in sorted(rows): print(*r[1:])
