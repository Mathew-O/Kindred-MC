from hp import *
# spells of the errand: turns between the stair (to the wall, clear, step up) and a walk back, and what the spell gained
S=[]
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      sp=None
      def end():
        if sp and sp['n']: S.append(dict(sp,b=b,s=s,p=p))
      for i,l in enumerate(L):
        if l.startswith(p+' way up: depth') and sp:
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
        sp['kk'][k]+=1;sp['hand']=sp.get('hand',0)+('by hand' in g);sp['down']=sp.get('down',0)+max(0,sp.get('y1',int(m[2]))-int(m[2]));sp['k']=k;sp['t1']=t;sp['y1']=int(m[2]);sp['n']+=1;sp['xz'].add((int(m[1])//4,int(m[3])//4))
      end()
def tot(X): return len(X),sum(x['t1']-x['t0'] for x in X),sum(x['y1']-x['y0'] for x in X)
print('climbs, all',tot(S)); H=[x for x in S if x['turn']>=6]; print('with six turns or more between stair and "back the way it came"',tot(H),'games',len({(x['b'],x['s']) for x in H}),{b:tot([x for x in H if x['b']==b]) for b in('c72','c73','c74')})
print('  of them: turns',sum(x['turn'] for x in H),'with "to the wall"',sum(x['tw'] for x in H),'depth rule flipped in them',sum(x['flip'] for x in H),'spells with any flip',sum(x['flip']>0 for x in H))
print('other climbs, rate',tot([x for x in S if x['turn']<6]))
for x in sorted(H,key=lambda x:-(x['t1']-x['t0']))[:14]: print(x['b'],x['s'],x['p'],x['t0'],'ticks',x['t1']-x['t0'],'rose',x['y1']-x['y0'],'turns',x['turn'],'wall',x['tw'],'flips',x['flip'],dict(x['kk']),'places',len(x['xz']),x['lab'])
print('steps by batch',{b:dict(sum((x['kk'] for x in S if x['b']==b),collections.Counter())) for b in('c72','c73','c74')})

print('==')
for nm,f in (('pickaxe only',lambda x:not x['hand']),('some by hand',lambda x:x['hand'])):
    for tn,g in (('under 6 turns',lambda x:x['turn']<6),('6 or more',lambda x:x['turn']>=6)):
        X=[x for x in S if f(x) and g(x)];n,t,r=tot(X);print(nm,tn,'climbs',n,'ticks',t,'rise',r,'ticks a block',round(t/max(1,r)),'lost on the way down',sum(x['down'] for x in X),'flips',sum(x['flip'] for x in X),'climbs with a flip',sum(x['flip']>0 for x in X))
N=[x for x in S if x['t1']-x['t0']>=1200 and x['y1']-x['y0']<=3]; print('1200 ticks or more and no more than 3 up',tot(N),'with 6 turns',tot([x for x in N if x['turn']>=6]),'pickaxe only and 6 turns',tot([x for x in N if x['turn']>=6 and not x['hand']]))
W=[x for x in S if x['tw']>=6]; print('wall and back 6+ turns',tot(W),{b:tot([x for x in W if x['b']==b]) for b in('c72','c73','c74')},'by hand',sum(x['hand']>0 for x in W),'flip',sum(x['flip']>0 for x in W),'seeds',collections.Counter((x['b'],x['s']) for x in W).most_common(6))
for x in sorted(W,key=lambda x:-x['tw'])[:10]: print(x['b'],x['s'],x['p'],x['t0'],'ticks',x['t1']-x['t0'],'rose',x['y1']-x['y0'],'turns',x['turn'],'wall',x['tw'],'flips',x['flip'],'hand',x['hand'],dict(x['kk']),x['lab'])
X=[x for x in S if x['b']=='c73' and x['s']=='404' and x['turn']>=6]; print('404 in t73',[(x['p'],x['t0'],x['t1']-x['t0'],x['y1']-x['y0'],x['turn'],x['tw'],x['flip'],dict(x['kk'])) for x in X][:12])
print('==D')
c=collections.Counter()
for r in rows:
    q=[x for x in S if (x['b'],x['s'],x['p'])==(r['b'],r['s'],r['p']) and x['t0']<=r['T'] and x['t1']>=r['T']-1200]
    c[r['c0'],bool(r['pk']),'turning' if any(x['turn']>=6 for x in q) else 'climb, no turning' if q else 'no climb']+=1
print(c); F=[x for x in S if x['lab'].endswith('food')]; print('food climbs',tot(F),'turning',tot([x for x in F if x['turn']>=6]),'pickaxe only turning',tot([x for x in F if x['turn']>=6 and not x['hand']]))
print('labels of turning',collections.Counter(x['lab'] for x in S if x['turn']>=6).most_common(8))
