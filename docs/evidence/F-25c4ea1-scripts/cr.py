import re,glob,collections,json,sys,bisect
from ep import load,SEEDS
N='(Kindred|Sol|Echo)'
def f(a,s): return glob.glob(f'z{a}/{s}/*/console.txt')[0]
def read(a,s):
    L,tick=load(f(a,s)); X=[];H=[]; st=collections.defaultdict(lambda:dict(dim='o',cr=None,hold=None,last=None))
    for i,l in enumerate(L):
        m=re.match(N+r'\b(.*)',l)
        if not m: 
            m=re.match(r'F-25c\S+ '+N+r'\b(.*)',l)
            if not m: continue
        p,q=m[1],m[2]; o=st[p]
        if ' crossing held: nothing to eat' in q or ' crossing held: gained' in q:
            if not o['hold']: o['hold']=dict(seed=s,p=p,i0=i,t0=tick(i))
        g=re.search(r'crossing held (\d+) ticks, (\d+) by day, (\d+) with no task; ended: (.*?); food (\d+), (\d+) to eat, ate (.*) \(F-25c4ea1',q)
        if g:
            h=o['hold'] or dict(seed=s,p=p,i0=i,t0=tick(i)); o['hold']=None
            h.update(i1=i,t1=tick(i),ticks=int(g[1]),lit=int(g[2]),idle=int(g[3]),end=g[4],food=int(g[5]),eat=int(g[6]),ate=g[7]); H.append(h); o['last']=h
        g=re.search(r'steps through the portal from overworld: food (\d+), saturation ([\d.]+), food held (.*?) \(F-25c6j\), health ([\d.]+)',q)
        if g:
            o['cr']=dict(seed=s,p=p,i=i,t=tick(i),food=int(g[1]),sat=float(g[2]),held=g[3],hp=float(g[4]),hold=o['last'],fate='still there'); X.append(o['cr']); o['last']=None; o['dim']='n'
        if re.search(r'steps through the portal from (the_)?nether',q) and o['cr']:
            o['cr'].update(fate='home',t1=tick(i),i1=i,back=q[:160]); o['cr']=None; o['dim']='o'
        g=re.search(r' died at (\S+ \S+ \S+): (.*?) \(tick (\d+), (.*)',q)
        if g:
            if o['cr']: o['cr'].update(fate='DIED '+g[2],t1=int(g[3]),i1=i,why=g[4][:220]); o['cr']=None
            o['last']=None
            if o['hold']: h=o['hold']; h.update(end='died',i1=i,t1=tick(i),food=-1,eat=-1,ate='',ticks=0,lit=0,idle=0); H.append(h); o['hold']=None
    return L,tick,X,H
if __name__=='__main__':
  for a in sys.argv[1:]:
    n=0
    for s in SEEDS:
      L,t,X,H=read(a,s)
      for x in X:
        h=x['hold']; bad=x['held'].startswith(('nothing','none','0')) ; k='**' if bad and x['food']<18 else '  '
        print(k,a,s,x['p'],x['t'],'food',x['food'],'sat',x['sat'],'held',x['held'],'hp',x['hp'],'|',(h or {}).get('end'),(h or {}).get('ticks'),'|',x['fate'],(x.get('t1') or 0)-x['t'])
