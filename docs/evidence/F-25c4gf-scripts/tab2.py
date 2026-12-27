import tab,collections,math,re,statistics as st
from ep import load,SEEDS
R=tab.R
for r in R:
  a,p=r['at'],r['portal']; r['hz']=math.hypot(a[0]-p[0],a[2]-p[2]); r['dy']=a[1]-p[1]
  # last known, if within ten minutes of the wait's start
  r['hpv']=r['hp'][1] if r['hp'] and r['t0']-r['hp'][0]<12000 else None
  r['foodv']=r['food'][1] if r['food'] and r['t0']-r['food'][0]<12000 else None
  r['armv']=r['arm'][1] if r['arm'] else None
def grp(X,k):
  c=collections.Counter();n=collections.Counter()
  for r in X: c[k(r)]+=r['min'];n[k(r)]+=1
  return {a:(round(b,1),n[a]) for a,b in sorted(c.items(),key=lambda x:str(x[0]))}
T=[r for r in R if r['b']!='c74']; A=R
for nm,X in (('two batches',T),('all three',A)):
  print('##',nm,round(sum(r['min'] for r in X),1))
  print(' health',grp(X,lambda r:None if r['hpv'] is None else '<10' if r['hpv']<10 else '10-17' if r['hpv']<18 else '18+'))
  print(' food',grp(X,lambda r:None if r['foodv'] is None else 'a<=6' if r['foodv']<=6 else 'b7-17' if r['foodv']<18 else 'c18+'))
  print(' armour',grp(X,lambda r:None if r['armv'] is None else 'a0' if r['armv']==0 else 'b1-5' if r['armv']<6 else 'c6+'))
  print(' edible',grp(X,lambda r:None if r['ed'] is None else 0 if r['ed']==0 else '1+'))
  F=[r for r in X if r['why'] in('walk in refused from its shelter','nothing it says')]
  print(' not hurt, not held on main',round(sum(r['min'] for r in F),1),len(F))
  for d in (6,24,64,128): 
    G=[r for r in F if r['off']<=d]; print('   within',d,round(sum(r['min'] for r in G),1),len(G),'| of them something to eat',round(sum(r['min'] for r in G if r['ed']),1),'nothing',round(sum(r['min'] for r in G if r['ed']==0),1),'unknown',round(sum(r['min'] for r in G if r['ed'] is None),1))
  print('   all: to eat',grp(F,lambda r:None if r['ed'] is None else 0 if r['ed']==0 else '1+'),'armour',grp(F,lambda r:None if r['armv'] is None else 'a0' if r['armv']==0 else 'b1-5' if r['armv']<6 else 'c6+'))
  D=[r for r in F if r['dy']>=20]
  print('   portal 20+ below, across',grp(D,lambda r:'a<=24' if r['hz']<=24 else 'b<=48' if r['hz']<=48 else 'c<=96' if r['hz']<=96 else 'd<=160' if r['hz']<=160 else 'e160+'))
  print('   same, with something to eat',grp([r for r in D if r['ed']],lambda r:'a<=24' if r['hz']<=24 else 'b<=48' if r['hz']<=48 else 'c<=96' if r['hz']<=96 else 'd<=160' if r['hz']<=160 else 'e160+'))
  print('   clock at the start',grp(F,lambda r:0))
# what a dig down to its portal takes
dur=[];endw=collections.Counter()
for b in ('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load(f'{b}/{s}/{s}/console.txt'); op={}
    for i,l in enumerate(L):
      m=re.match(r'(Kindred|Sol|Echo) dig down to the portal: begun at (-?\d+), (-?\d+), (-?\d+), the portal at .*?, (-?\d+) below and ([\d.]+) across',l)
      if m: op[m[1]]=(tick(i),int(m[5]),float(m[6])); continue
      m=re.match(r'(Kindred|Sol|Echo) dig down to the portal: from Y .* ended (.*)',l)
      if m and m[1] in op: t,d,a=op.pop(m[1]); endw[re.sub(r'\(.*|[\d.]+','#',m[2])[:40]]+=1; dur.append((tick(i)-t,d,a,m[2][:30]))
      m=re.match(r'(Kindred|Sol|Echo) died',l)
      if m and m[1] in op: endw['died']+=1; op.pop(m[1])
ok=[x for x in dur if x[3].startswith("at the portal's level")]; print(endw.most_common(12)); big=[x for x in ok if x[1]>=60]; print(len(ok),'to level; median s',st.median(x[0]/20 for x in ok),'60+ below:',len(big),st.median(x[0]/20 for x in big) if big else '', 'across median',st.median(x[2] for x in ok))
