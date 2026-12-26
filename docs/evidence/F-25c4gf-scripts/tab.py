import json,collections,math,re
R=json.load(open('rows.json'))
# one portal known to nobody before the wait: the team's own, from the same game's other rows
for r in R:
  if not r['portal']:
    o=[q for q in R if q['b']==r['b'] and q['s']==r['s'] and q['portal']]
    if o: r['portal']=min(o,key=lambda q:abs(q['t0']-r['t0']))['portal']; r['off']=math.dist(r['at'],r['portal']); r['guess']=1
def held(r):
  ff=r['ff']; hurt=any('hurt' in k for k in ff); hp=r['hp']; f=r['food']; ref=r['ref']
  ed=r['edible'] if r['edible']>=0 else (r['edl'][1] if r['edl'] and r['t0']-r['edl'][0]<2400 else None)
  r['ed']=ed
  if hurt: return 'hurt'
  if r['held'] or any('crossing held' in k for k in ff): return 'held for food'
  if ref.get('far') or ref.get('noroute') : return 'walk in refused from its shelter'
  if hp and r['t0']-hp[0]<2400 and hp[1]<10: return 'hurt'
  return 'nothing it says'
for r in R: r['why']=held(r)
def band(r):
  d=r['off']
  return '?' if d is None else '<=6' if d<=6 else '<=24' if d<=24 else '<=64' if d<=64 else '<=128' if d<=128 else '>128'
if __name__=='__main__':
 for name,bs in (('t72c+t73',('c72','c73')),('t74',('c74',))):
  X=[r for r in R if r['b'] in bs]; print(name,len(X),round(sum(r['min'] for r in X)))
  for key in (band,lambda r:r['why'],lambda r:'same level(±8)' if r['portal'] and abs(r['at'][1]-r['portal'][1])<=8 else 'portal below' if r['portal'] and r['portal'][1]<r['at'][1] else 'portal above',lambda r:'player Y>=50' if r['at'][1]>=50 else 'player below Y50'):
    c=collections.Counter();n=collections.Counter()
    for r in X: c[key(r)]+=r['min'];n[key(r)]+=1
    print('  ',{k:(round(v,1),n[k]) for k,v in c.most_common()})
  c=collections.Counter()
  for r in X: c[band(r),r['why']]+=r['min']
  for k,v in sorted(c.items()): print('    ',k,round(v,1))
 print('unknown portal',sum(1 for r in R if r.get('guess')),[ (r['b'],r['s'],r['p'],r['t0']) for r in R if not r['portal']])
 print('--- within 64');
 for r in sorted(R,key=lambda r:r['off'] or 999):
  if r['off'] is not None and r['off']<=70:
    a=lambda k: f"{r[k][1]}({(r['t0']-r[k][0])//20}s)" if r[k] else '-'
    print(r['b'],r['s'],r['p'],r['t0'],f"{r['min']:.1f}m",r['at'],r['portal'],round(r['off'],1),r['why'],'hp',a('hp'),'food',a('food'),'ed',r['ed'],'arm',a('arm'),r['ref'],'j7a',r['j7a'],'f',r['fights'],r['goal'][12:40],'|',str(r['before'])[:90])
