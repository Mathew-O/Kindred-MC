"""For each Overworld death: ticks since the player's last death, Y of the life's first goal line, highest Y in it, pickaxes at death, E-07e5 lines in the last 15 s."""
import json,re
from pathlib import Path
R=Path('e40c14/run'); T=lambda l:sum(int(x)*k for x,k in zip(l[1:9].split(':'),(3600,60,1)))
for s in '101 202 20261030 303 31102026 404 505 606 707 8675309'.split():
    rep={}
    for f in (R/s/'replays').glob('*/*/replay.json'):
        d=json.loads(f.read_text())
        if d['kind']=='death': rep[f.parent.name]=d
    inn={};first={};top={};last={};e5={}
    for l in open(R/s/'console.txt',errors='replace'):
        m=re.search(r'\]: (\w+) steps through the portal from (\w+)',l)
        if m: inn[m[1]]=m[2]=='overworld'
        m=re.search(r'\]: (\w+) goal at (-?\d+) (-?\d+) ',l)
        if m and not inn.get(m[1]): y=int(m[3]); first.setdefault(m[1],y); top[m[1]]=max(top.get(m[1],-99),y)
        m=re.search(r'\]: (\w+) .*E-07e[25]\)',l)
        if m: e5[m[1]]=T(l)
        m=re.search(r'\]: (\w+) died at -?\d+, (-?\d+), -?\d+: (.*?) \(tick (\d+)',l)
        if m:
            p,t=m[1],int(m[4]); d=rep.get(f'{p}-{t}'); n=d['dimension'].endswith('nether') if d else bool(inn.get(p)); inn[p]=False
            pk=None if not d else sum('pickaxe' in i['stack']['id'] for i in d['inventory']); wp=None if not d else any(re.search('_sword|_axe$',i['stack']['id']) for i in d['inventory'])
            print(s,p,t,'N' if n else 'O','since',t-last[p] if p in last else 'first','began Y',first.get(p),'top',top.get(p),'at',m[2],'pick',pk,'weapon',wp,'e07',p in e5 and T(l)-e5[p]<=15)
            last[p]=t; first.pop(p,None); top.pop(p,None)
