from hp import *
# spells of the errand: turns between the stair (to the wall, clear, step up) and a walk back, and what the spell gained
S=[]
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      sp=None;lastway=-9999
      def end():
        if sp and sp['n']: S.append(dict(sp,b=b,s=s,p=p))
      for i,l in enumerate(L):
        if l.startswith(p+' way up: depth'): lastway=tick(i)
        if l.startswith(p+' way up: depth') and sp:
            sp['said']=sp.get('said',0)+1
            m=re.search(r'; (the walk back|the staircase) first',l); 
            if m:
                if sp['f'] and sp['f']!=m[1]: sp['flip']+=1
                sp['f']=m[1]
        m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if not m: continue
        t=tick(i);g=m[4]
        m2=re.search(r'(Climb (?:toward the surface|out|to the)[^:]*)(.*)',g)
        if not m2: 
            if sp and t-sp['t1']>200: end();sp=None
            continue
        k='own' if 'own way back' in g else 'back' if 'back the way it came' in g else 'wall' if 'to the wall' in g else 'stair'
        if not sp or t-sp['t1']>200: end() ;sp=dict(t0=t,y0=int(m[2]),n=0,turn=0,tw=0,kk=collections.Counter(),k=None,flip=0,f=None,xz=set(),lab=m2[1],pick='by hand' not in g)
        if sp['k'] and sp['k']!=k and 'back' in (k,sp['k']) : sp['turn']+=1; sp['tw']+= 'wall' in (k,sp['k'])
        sp['kk'][k]+=1;sp['pk']=sp.get('pk',0)+(t-lastway<=60 or False);sp['hand']=sp.get('hand',0)+('by hand' in g);sp['down']=sp.get('down',0)+max(0,sp.get('y1',int(m[2]))-int(m[2]));sp['k']=k;sp['t1']=t;sp['y1']=int(m[2]);sp['n']+=1;sp['xz'].add((int(m[1])//4,int(m[3])//4))
      end()
def tot(X): return len(X),sum(x['t1']-x['t0'] for x in X),sum(x['y1']-x['y0'] for x in X)

import glob
def tot(X): return len(X),sum(x['t1']-x['t0'] for x in X),sum(x['y1']-x['y0'] for x in X)
def cls(x):
    if x.get('said',0)==0 and x['pk']==0: return 'no usable pickaxe said'
    return 'pickaxe, none by hand' if not x['hand'] else 'pickaxe part of it'
print('==N')
for nm in ('pickaxe, none by hand','pickaxe part of it','no usable pickaxe said'):
    for tn,g in (('under 6',lambda x:x['turn']<6),('6 or more',lambda x:x['turn']>=6)):
        X=[x for x in S if cls(x)==nm and g(x)];n,t,r=tot(X);print(nm,'|',tn,'| climbs',n,'ticks',t,'rise',r,'per block',round(t/max(1,r)),'| climbs with a flip',sum(x['flip']>0 for x in X))
    N=[x for x in S if cls(x)==nm and x['turn']>=6 and x['t1']-x['t0']>=1200 and x['y1']-x['y0']<=3]; print('    stuck 1200+/<=3 up',tot(N),'games',len({(x['b'],x['s']) for x in N}),'flip',sum(x['flip']>0 for x in N))
print('batches, pickaxe turning',collections.Counter(x['b'] for x in S if cls(x)!='no usable pickaxe said' and x['turn']>=6))
# check against replays: is a pickaxe in the bag where the class says so
ok=collections.Counter()
for x in S:
    for d in glob.glob(f"a/{x['b']}/{x['s']}/{x['s']}/replays/world/{x['p']}-*"):
        t=int(d.rsplit('-',1)[1])
        if not x['t0']<=t<=x['t1']: continue
        j=json.load(open(d+'/replay.json'));has=any('_pickaxe' in e['stack']['id'] for e in (json.loads(j['inventory']) if isinstance(j['inventory'],str) else j['inventory']))
        ok[cls(x),has]+=1
        if has and x['turn']>=6 and j['kind']!='death': print('real',x['b'],x['s'],x['p'],t,j['kind'],'climb',x['t0'],x['t1']-x['t0'],'rose',x['y1']-x['y0'],'turns',x['turn'],'flips',x['flip'],dict(x['kk']),j['task'][:60],'at',[round(o+a) for o,a in zip(j['origin'],j['at'])])
print('class against the bag',ok)
