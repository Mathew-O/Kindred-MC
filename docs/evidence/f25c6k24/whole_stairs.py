import sys,re,math;sys.path[:0]=['tools/eval']
import stuck_by_change as T
from pathlib import Path
B=re.compile(r'dig down to the portal: begun at (-?\d+), (-?\d+), (-?\d+), the portal at (-?\d+), (-?\d+), (-?\d+)'); E=re.compile(r'dig down to the portal: from Y (-?\d+) to Y (-?\d+), ended (.*?) \(F')
R=[l.strip().split(' | ') for l in open(sys.argv[1]) if ' | ' in l]
pls={}; tot=set(); mins=0
for r in R:
    if r[8]=='none': continue
    k=(r[0],r[1]); 
    if k not in pls: pls[k]=T.players(Path(r[0])/r[1])
    P=eval(r[5]); t0=float(r[4])*1200; e=t0+float(r[6])*1200; best=[]
    for n,p in pls[k].items():
        if n==r[2]: continue
        cur=None
        for t,x in p.lines:
            if t>e or not x.startswith(n+' '): continue
            m=B.search(x)
            if m: cur=(t,tuple(map(int,m.groups()[:3])),tuple(map(int,m.groups()[3:]))); continue
            m=E.search(x)
            if m and cur and math.dist(cur[2],P)<16:
                best.append((n,round(t/1200),cur[1],int(m[1]),int(m[2]),m[3][:40])); cur=None
    whole=[b for b in best if b[2][1]>=55 and b[4]<=P[1]+4 and 'refused' not in b[5]]
    print(*r[:6],'min',r[9],'| teammates\' whole stairs from Y 55 up:',whole or 'none','| other digs',len(best)-len(whole))
    if whole:
        tot.add(tuple(r[:3])); mins+=(e-max(t0,min(b[1] for b in whole)*1200))/1200
print(len(tot),'players',round(mins),'minutes')
