import re,glob,collections
from ep import load
B=[];G=[];span=[]
for a in('zc18','zc19'):
  for f in sorted(glob.glob(a+'/*/*/console.txt')):
    s=f.split('/')[1]; L,tick=load(f); cur={}; gh=collections.defaultdict(list); dead=collections.defaultdict(list); neth=collections.defaultdict(list)
    for i,l in enumerate(L):
        m=re.match(r'(?:F-\w+: )?(Kindred|Sol|Echo)\b(.*)',l)
        if not m: continue
        p,x=m[1],m[2]; T=tick(i)
        if re.search(r'sees ghast|ghast=\d|by ghast|hit by ghast|the ghast',x) and ' died' not in x: gh[p].append(T)
        if x.startswith(' died at'): dead[p].append((T,x[:110]))
        q=re.match(r' goal at (-?\d+) (-?\d+) (-?\d+): (End: (?:Blaze rods|Fortress|Return|Nether).*) - (.*): bridge (\d+)',x)
        if q and 'To the Nether' not in x:
            c=cur.get(p)
            if c and T-c['last']<300: c['last']=T
            else: c=cur[p]=dict(g=a+' '+s,p=p,t=T,last=T); B.append(c)
        if 'keeps its crouch on its bridge' in x and cur.get(p) and T-cur[p]['last']<300: cur[p]['neth']=True
    for c in B:
        if c['g']!=a+' '+s: continue
        c['gh']=[t for t in gh[c['p']] if c['t']-600<=t<=c['last']+60]; c['dead']=[d for d in dead[c['p']] if c['t']<=d[0]<=c['last']+400]
    for p,ts in [q for q in gh.items() if q[1]]:
        e=[ts[0],ts[0]]
        for t in ts[1:]:
            if t-e[1]<600: e[1]=t
            else: span.append(e[1]-e[0]); e=[t,t]
        span.append(e[1]-e[0])
N=[c for c in B if c.get('neth')]
print('bridge spells by an End/Fortress stage',len(B),'; with a crouch-over-a-drop line (Nether)',len(N))
for nm,S in(('all',B),('over a drop',N)):
    g=[c for c in S if c['gh']]; print(nm,'ghast told',len(g),'died',sum(bool(c['dead']) for c in g),'| none told',len(S)-len(g),'died',sum(bool(c['dead']) for c in S if not c['gh']))
for c in B:
    if c['gh']: print(c['g'],c['p'],c['t'],c['last'],'ghast at',[t-c['t'] for t in c['gh']],[ (d[0]-c['last'],d[1][-70:]) for d in c['dead']])
print('ghast told spells',len(span),'spans',sorted(span))
