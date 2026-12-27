"""Walled in with food in the bag: how long, whether it ate, and what came of it. usage: holes.py DIR ...  (DIR/SEED/SEED/console.txt)"""
import glob,re,sys,collections as C
rows=[]
for d in sys.argv[1:]:
  for f in sorted(glob.glob(d+'/*/*/console.txt')):
    t=0; st={}
    for l in open(f,errors='replace'):
        m=re.search(r'again at tick (\d+)',l)
        if m and int(m[1])>=t: t=int(m[1])
        x=re.sub(r'^\[[\d:]+\] \[[^\]]*\]:? ?','',l); m=re.match(r'(Echo|Sol|Kindred) (.*)',x)
        if not m: continue
        p,r=m[1],m[2]; s=st.setdefault(p,dict(since=None,bag=None,ate=0,bar=None,hp=None,read=-9e9))
        h=re.search(r'health ([\d.]+), food (\d+)',r)
        if h: s['hp']=float(h[1]); s['bar']=int(h[2]); s['read']=t
        g=re.match(r'goal at \S+ \S+ \S+: (.*)',r)
        if g:
            hole='Hole up: recover' in g[1] or 'Hole up: wait' in g[1]
            if hole and s['since'] is None: s.update(since=t,ate=0,bag0=s['bag'],bar0=s['bar'] if t-s['read']<=400 else None,hp0=s['hp'] if t-s['read']<=400 else None)
            if not hole and s['since'] is not None: rows.append(dict(s,d=d.split('/')[-1],seed=f.split('/')[-2],p=p,to=t)); s['since']=None
        if r.startswith('native_eat COMPLETED'): s['ate']+=1
        b=re.match(r'food in the bag: (\d+) points',r)
        if b: s['bag']=int(b[1])
L=[r for r in rows if r['bag0'] and r['to']-r['since']>=200]
print('waits behind a wall or in a pit',len(rows),'; 200 ticks or more',sum(r['to']-r['since']>=200 for r in rows),'; ... with food in the bag',len(L),', ate in',sum(r['ate']>0 for r in L),', minutes',round(sum(r['to']-r['since'] for r in L)/1200,1),', players',len({(r['d'],r['seed'],r['p']) for r in L}))
k=[r for r in L if r['bar0'] is not None]; print('bar and health known as it began',len(k),'; bar under 18 and hurt',[(r['bar0'],r['hp0'],r['to']-r['since'],r['bag0'],r['ate']) for r in k if r['bar0']<18 and r['hp0']<20])
