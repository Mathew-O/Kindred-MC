import tab,re,collections
from ep import load,SEEDS
R=tab.R
D=collections.defaultdict(list)
for b in ('c72','c73','c74'):
  for s in SEEDS:
    L,t=load(f'{b}/{s}/{s}/console.txt')
    for l in L:
      m=re.match(r'(Kindred|Sol|Echo) died at .*\(tick (\d+)',l)
      if m: D[b,s,m[1]].append(int(m[2]))
for nm,X in (('two',[r for r in R if r['b']!='c74']),('three',R)):
  c=collections.Counter()
  for r in X:
    d=[t for t in D[r['b'],r['s'],r['p']] if t<=r['t0']]; k='never died' if not d else 'died <10 min before' if r['t0']-d[-1]<12000 else 'died earlier'
    c[k]+=r['min']; r['dd']=k
  print(nm,{k:round(v) for k,v in c.items()})
  c=collections.Counter()
  for r in X: c[r['dd'],tab.band(r)]+=r['min']
  print('  ',{k:round(v) for k,v in sorted(c.items())})
import statistics as st
g=[]
for r in R:
  d=[t for t in D[r['b'],r['s'],r['p']] if t<=r['t0']]
  if d: g.append((r['t0']-d[-1],r['min'],r['off']))
print('@gap',sorted(x[0] for x in g)[:20], 'median min',st.median(x[0] for x in g)/1200, 'share within 1 day',sum(x[1] for x in g if x[0]<24000)/sum(x[1] for x in g))
print('@n',{k:len(v) for k,v in list(D.items())[:12]})
for r in sorted(R,key=lambda r:r['t0']):
  d=[t for t in D[r['b'],r['s'],r['p']] if t<=r['t0']]
  if d and 35900<r['t0']-d[-1]<36200: print('@c',r['b'],r['s'],r['p'],d[-1],r['t0'],round(r['min'],1),r['at'],(r['before'] or '')[1][:90] if r['before'] else '')
