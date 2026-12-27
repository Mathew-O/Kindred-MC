import sys,re,collections,os
sys.path.insert(0,'../gc'); sys.argv=['x','../gc']
from tl import load
SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309')
def hp(l):
    m=re.search(r'\bhealth ([\d.]+)',l) or re.search(r'\bat ([\d.]+) health',l); return float(m[1]) if m else None
E=[]
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('../gc/d',b,s)
    for p in('Kindred','Sol','Echo'):
      own=[(tick(i),l) for i,l in enumerate(L) if re.search(r'\b'+p+r'\b',l[:60])]
      deaths=[t for t,l in own if l.startswith(p+' died at')]; eats=[t for t,l in own if 'native_eat COMPLETED' in l]; end=own[-1][0]
      h=None;hung=-9e9;last=-9e9;food=None
      for k,(t,l) in enumerate(own):
        x=hp(l)
        if x is not None: h=x
        m=re.search(r'\bfood (\d+)',l)
        if m: food=int(m[1])
        if ' died at' in l: h=20;hung=-9e9;last=-9e9;continue
        if 'hurt and out of food' in l and ' goal at' in l: hung=t
        m=re.search(r'goal at .*(?:fight back|outmatched) - (.*)',l)
        if m and t-hung<=200 and h is not None and h<=8 and re.search('zombie|spider|husk|slime|Fight|Hole up',m[1]) and not re.search('skeleton|creeper|witch|enderman',m[1]):
            if t-last>600:
                win=[y for u,y in own[k:k+400] if u<=t+600]; near=max([sum(map(int,re.findall(r'=(\d+)',q))) for y in win for q in re.findall(r'mobs within 8 \{(.*?)\}',y)],default=0)
                if near<=1:
                    d=next((u for u in deaths if u>=t),None); e=next((u for u in eats if u>t),None)
                    E.append(dict(b=b,s=s,p=p,t=t,h=h,d=d,e=e if d is None or e is not None and e<d else None,end=end))
            last=t
print('=E episodes',len(E)); died=[x for x in E if x['d'] and x['d']-x['t']<=600]; away=[x for x in E if x not in died]
print('died within 600 ticks',len(died),'| away',len(away)); ate=[x for x in away if x['e']]; q=sorted((x['e']-x['t'])/1200 for x in ate); print('ate later in that life',len(ate),'median min',q[len(q)//2] if q else None,'within 5 min',sum(v<=5 for v in q))
no=[x for x in away if not x['e']]; q2=sorted((x['d']-x['t'])/1200 for x in no if x['d']); print('never ate again: died',len(q2),'median min to death',q2[len(q2)//2] if q2 else None,'run ended',sum(1 for x in no if not x['d']))
f={}
for x in away: f.setdefault((x['b'],x['s'],x['p'],x['d']),x)
print('distinct lives away',len(f),'ate',sum(1 for x in f.values() if x['e'])); 
q3=sorted((x['d']-x['e'])/1200 for x in ate if x['d']); print('after that meal to death, median min',q3[len(q3)//2],'lived to the end',sum(1 for x in ate if not x['d']))
print('health',collections.Counter(int(x['h']//2*2) for x in E))
