from hp import *
from math import comb
HPR=re.compile(r'(?:health |at )([\d.]+)(?: health|, food|,|;)')
def hpof(l):
    m=re.search(r'\bhealth ([\d.]+)',l) or re.search(r'\bat ([\d.]+) health',l); return float(m[1]) if m else None
E=collections.defaultdict(lambda:[0,0,0]); HX=collections.Counter(); HR=collections.Counter(); A=collections.Counter()
key=lambda h:h//1500*1500
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      seg=None;hp=None;pg=None
      for i,l in enumerate(L):
        if p not in l[:60]: continue
        h=hpof(l) if l.startswith(p) or 'F-' in l[:3] else None
        m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l); dead=l.startswith(p+' died at')
        if m or dead:
            t=tick(i);g=m[4] if m else '';y=int(m[2]) if m else None
            if pg and 'hurt and out of food' in pg[1] and cat(pg[1])=='LOOK':
                for u in range(pg[0],min(t,pg[0]+600),20): HX[key(u%24000)]+=20
            k=None
            if 'Climb toward the surface for food' in g: k='walk' if cat(g)=='WALK' else 'cut'
            if seg and k!=seg['k']:
                n='walk' if seg['k']=='walk' else 'by hand' if seg['h'] else 'pickaxe'
                e=E[n,'10 or less' if seg['hp'] is not None and seg['hp']<=10 else 'over 10' if seg['hp'] else 'not known']
                e[0]+=1;e[1]+=t-seg['t'];e[2]+=(y if y is not None else seg['y'])-seg['y0'];seg=None
            if k:
                if not seg: seg=dict(k=k,t=t,y0=y,h=False,hp=hp)
                seg['y']=y;seg['h']|=k=='cut' and 'by hand' in g
            pg=(t,g) if m else None
        if h is not None: hp=h
        if dead: hp=20.0
print('==H')
for k,v in sorted(E.items()): print(k,'stretches',v[0],'ticks',v[1],'net up',v[2])
dc=collections.Counter()
for r in rows:
    if r['c0'] not in('WALK','CUT'): continue
    hs=[hpof(l) for t,l in r['lines'] if t<r['start'] and hpof(l)]; hh=hs[-1] if hs else None
    n='walk' if r['c0']=='WALK' else 'by hand' if 'by hand' in ' '.join(x[2] for x in r['goals'] if r['start']-600<=x[0]<=r['start'] and 'Climb' in x[2]) or not r['pk'] else 'pickaxe'
    dc[n,'10 or less' if hh is not None and hh<=10 else 'over 10' if hh else 'not known']+=1
print('deaths',dict(dc))
K=[r for r in rows if r['c0']=='LOOK']; D=collections.Counter(key(r['T']%24000) for r in K); kl=collections.defaultdict(collections.Counter)
tot=sum(HX.values()); print('search on top, ticks',tot)
for h in sorted(set(HX)|set(D)): print(h,'ticks',HX[h],'share %.2f'%(HX[h]/tot),'deaths',D[h],'per hour searched %.2f'%(D[h]*72000/max(1,HX[h])))
e=sum(v for h,v in HX.items() if h<3000 or h>=22500)/tot; d=sum(v for h,v in D.items() if h<3000 or h>=22500); n=len(K); print('first 3000 and from 22500: share of search %.3f'%e,'deaths',d,'of',n,'p',sum(comb(n,k)*e**k*(1-e)**(n-k) for k in range(d,n+1)))
print('killers early',collections.Counter(re.sub(r'^\w+ (was )?','',r['cause'])[:16] for r in K if key(r['T']%24000)<3000 or key(r['T']%24000)>=22500),'later',collections.Counter(re.sub(r'^\w+ (was )?','',r['cause'])[:16] for r in K if 3000<=key(r['T']%24000)<22500))
print('early by seed',collections.Counter(r['s'] for r in K if key(r['T']%24000)<3000 or key(r['T']%24000)>=22500))
p=112/753; print('rain p',sum(comb(36,k)*p**k*(1-p)**(36-k) for k in range(11,37)))
print('==4')
for sd in('404','707','rest'):
    X=collections.Counter()
    for b in('c72','c73','c74'):
      for s in SEEDS:
        if (s if s in('404','707') else 'rest')!=sd: continue
        L,tick=load('d',b,s)
        for p in('Kindred','Sol','Echo'):
          pg=None
          for i,l in enumerate(L):
            m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
            if m or l.startswith(p+' died at'):
                t=tick(i)
                if pg:
                    for u in range(pg,min(t,pg+600),20): X['early' if u%24000<3000 else 'later']+=20
                pg=t if m and 'hurt and out of food' in m[4] and cat(m[4])=='LOOK' else None
    k=[r for r in K if (r['s'] if r['s'] in('404','707') else 'rest')==sd]; ea=sum(r['T']%24000<3000 for r in k); T=sum(X.values()); e=X['early']/T; n=len(k)
    print(sd,'search',T,'early share %.3f'%e,'deaths',n,'early',ea,'p %.4f'%sum(comb(n,j)*e**j*(1-e)**(n-j) for j in range(ea,n+1)),'per hour early %.1f later %.1f'%(ea*72000/X['early'],(n-ea)*72000/X['later']))
