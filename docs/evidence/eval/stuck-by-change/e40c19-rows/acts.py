"""F-25c6k48's acts in e40c19: was the player three up within 600 ticks. python3 acts.py RUN ROWS.csv"""
import sys,re,json
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[5]/'tools'/'eval'))
import stuck_by_change as S
import csv
W=[r for r in csv.DictReader(open(sys.argv[2]))]
tot=up=0
for d in sorted(p for p in Path(sys.argv[1]).iterdir()):
    raw=list(S.C.M.lines(d)); at=S.C.M.clock(raw,288000); P=S.players(d); acts=[]
    for a,x in raw:
        m=re.search(r"F-25c6k48: (\w+) isn't led back again from (-?\d+), (-?\d+), (-?\d+), (\d+) from daylight",x)
        if m: acts.append((at(a),m[1],int(m[3]),int(m[5])))
    for t,w,y,far in acts:
        g=[p for q,p,_ in P[w].goals if t<q<=t+600]; hi=max((p[1] for p in g),default=y)
        g2=[(q,p[1]) for q,p,_ in P[w].goals if q>t and p[1]>=y+3]
        first=int(g2[0][0]-t) if g2 else None
        tot+=1; up+=hi>=y+3
        near=[(r['tick'],r['minutes'],r['cause'][:24]) for r in W if r['seed']==d.name and r['player']==w and -600<=int(r['tick'])-t<=3000 or r['seed']==d.name and r['player']==w and 0<=t-int(r['tick'])<=3600]
        print(d.name,w,int(t),'y',y,'daylight',far,'3up in 600' if hi>=y+3 else 'no; three up after %s'%first,near)
print(tot,up)
