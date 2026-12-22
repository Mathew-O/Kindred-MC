"""Deaths of two batches split by dimension and killer, with Nether visits, time there, and armour at death."""
import json,re,sys
from collections import Counter,defaultdict
from pathlib import Path
import os; seeds=os.environ.get('SEEDS','101,202,20261030,303').split(',')
KIND=lambda c:('lava' if 'lava' in c else 'fire' if 'burn' in c else 'wither' if re.search('(?i)wither',c) else 'fall' if re.search('hit the ground|fell',c) else next((k for k in('Magma Cube','Cave Spider','Spider','Skeleton','Zombie','Creeper','Drowned','Piglin','Hoglin','Pillager','Enderman') if k in c),c[:30]))
for b in sys.argv[1:]:
    R=Path(b); tot=Counter(); arm=Counter(); kill=defaultdict(Counter); vis=0; nt=0; rows=[]; first=Counter()
    for s in seeds:
        res=json.load(open(R/s/'eval-result.json')); dim={}
        for f in (R/s/'replays').glob('*/*/replay.json'):
            d=json.load(open(f))
            if d['kind']=='death': dim[f.parent.name]=d['dimension'].split(':')[1]
        cr=[];dl=[]
        marks=[]
        sec=lambda t:int(t[:2])*3600+int(t[3:5])*60+int(t[6:8])
        for l in open(R/s/'console.txt',errors='replace'):
            m=re.search(r'thinking at tick (\d+)',l)
            if m: marks.append((sec(l[1:9]),int(m[1])))
            m=re.search(r'\]: (\w+) steps through the portal from overworld',l)
            if m: cr.append((sec(l[1:9]),m[1]))
            m=re.search(r'\]: (\w+) died at [^:]*: (.*?) \(tick (\d+).*?armour (\d+)',l)
            if m: dl.append((sec(l[1:9]),m[1],m[2],int(m[3]),int(m[4])))
        def tick(t):
            for (a,x),(c,y) in zip(marks,marks[1:]):
                if a<=t<=c: return x+(y-x)*(t-a)/max(1,c-a)
            return marks[-1][1] if t>marks[-1][0] else marks[0][1]*(1)
        c=Counter(); seen=set()
        for t,p,cause,tk,a in dl:
            d=dim.get(f'{p}-{tk}','no replay')
            if d=='no replay':
                e=[('c',x) for x,q in cr if q==p and x<=t]+[('d',x[0]) for x in dl if x[1]==p and x[0]<t]
                d='the_nether' if e and max(e,key=lambda z:z[1])[0]=='c' else 'overworld'; d+='*'
            k=d.rstrip('*'); c[k]+=1; tot[k]+=1; kill[k][KIND(cause)]+=1; arm[(k,'0' if a==0 else 'some')]+=1
            first[(k,'first' if p not in seen else 'repeat')]+=1; seen.add(p)
            if d.endswith('*'): print('   no replay:',s,p,tk,cause[:40],'->',k)
        for t,p in cr:
            e=min([x[3] for x in dl if x[1]==p and x[0]>=t]+[res['ticksRun']]); nt+=max(0,e-tick(t))
        vis+=len(cr); rows.append((s,dict(c),len(cr)))
    print('==',R.name); [print('  ',*r) for r in rows]
    ow=12*4-nt/72000
    print('  deaths',dict(tot),'visits',vis,'Nether player-hours at most %.2f'%(nt/72000),'| Overworld deaths per player-hour %.2f, Nether %.1f'%(tot['overworld']/ow,tot['the_nether']/max(.01,nt/72000)))
    print('  armour',dict(arm)); print('  first/repeat',dict(first))
    for k in kill: print('  ',k,kill[k].most_common())
