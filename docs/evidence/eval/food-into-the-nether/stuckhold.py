import math,pickle,sys
from slow2 import *
Q=[q for q in pickle.load(open('why20.pkl','rb')) if q['pts']==0]
for q in Q:
  h=q['hold'][-1] if q['hold'] else None
  if not h or 'nothing gained' not in h[1][0] and '12000' not in h[1][0]: continue
  L,r=lines(q['b'],q['s']); p=q['p']; a,b=h[0]-h[2],h[0]
  G=[(t,(int(m[1]),int(m[2]),int(m[3])),re.sub(r'\(tried.*?\)','',re.sub(r'-?\d+(, -?\d+, -?\d+)?','#',m[4])).strip()) for t,x in L for m in [re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',x)] if m and a<=t<=b]
  k=collections.Counter()
  for u,v in zip(G,G[1:]): k[re.sub(r'^\w+: (\w+: )?','',u[2])[:84]]+=v[0]-u[0]
  said=collections.Counter(re.sub(r'-?\d+(\.\d+)?','#',re.sub(r'.*\): ','',x))[:90] for t,x in L if x.startswith(p+' crossing held: nothing') and a<=t<=b)
  day=lambda t:0
  ys=[g[1][1] for g in G]
  print(f"\n## {q['s']} {p} {round(q['t'])} bar {q['food']} {q['how']} | hold {h[2]} {h[1][0][19:70]} | Y {min(ys,default=None)}..{max(ys,default=None)} | goal lines {len(G)}")
  for x,n in k.most_common(5): print('   ',round(n),x)
  for x,n in said.most_common(4): print('    said',n,x)
  bl=collections.Counter(re.sub(r'-?\d+','#',x[len(p)+1:])[:120] for t,x in L if x.startswith(p+' ') and a<=t<=b and re.search('BLOCKED|no way|gives up|food floor',x)); 
  for x,n in bl.most_common(4): print('    !',n,x)
