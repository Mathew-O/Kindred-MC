import re,collections,sys,math,csv,json
from ep import load,SEEDS
P='(Kindred|Sol|Echo)'; I=r'(-?\d+),? (-?\d+),? (-?\d+)'
rows=[]
for b in ('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load(f'{b}/{s}/{s}/console.txt')
    st=collections.defaultdict(dict); cur={}
    def close(p):
      e=cur.pop(p,None)
      if e: rows.append(e)
    for i,l in enumerate(L):
      m=re.match(r'(?:F-\S+(?: entry)?:? )?'+P+r'\b:? ?(.*)',l)
      if not m: continue
      p,q=m[1],m[2]; o=st[p]; t=tick(i)
      if ' died at' in l: o.update(hp=None,food=None,arm=None,at=None); close(p)
      g=re.match(r'goal at '+I+': (.*)',q)
      if g:
        o['at']=tuple(map(int,g.groups()[:3])); o['goal']=g[4]
        if 'Wait for daylight' not in g[4]: o['before']=(t,g[4])
      if 'steps through the portal from overworld' in q: o['nether']=True
      if 'steps through the portal from the_nether' in q or 'steps through the portal from nether' in q: o['nether']=False
      if not o.get('nether'):
        for pat in (r'toward '+I+r' \[Walk into the portal\]', r'the portal at '+I, r'its portal at '+I, r'walk to the portal, '+I, r'goal free of portal cost, at '+I, r'portal Kindred told it of at '+I,r'portal (?:Sol|Echo) told it of at '+I):
          g=re.search(pat,q)
          if g: o['portal']=tuple(map(int,g.groups()))
      g=re.search(r'health ([\d.]+)',q) or re.search(r'\(([\d.]+) health',q) or re.search(r'at ([\d.]+) health',q)
      if g: o['hp']=(t,float(g[1]))
      g=re.search(r'\bfood (\d+)',q)
      if g: o['food']=(t,int(g[1]))
      g=re.search(r'armour (\d+)',q)
      if g: o['arm']=(t,int(g[1]))
      g=re.match(r'food floor: (\d+) of (\d+) edible',q)
      if g: o['edl']=(t,int(g[1]))
      e=cur.get(p)
      if e:
        if q.startswith('native_goto') and '[Walk into the portal]' in q:
          e['ref']['far' if 'too far' in q else 'noroute' if 'No walkable' in q else q.split(':')[0]]+=1
        g=re.match(r'food floor: (\d+) of (\d+) edible, (.*?) \(F',q)
        if g: e['ff'][g[3]]+=1; e['edible']=max(e['edible'],int(g[1]))
        if 'crossing held' in q: e['held']+=1
        if 'goes through its portal' in q: e['j7a']+=1
        if q.startswith('fight starts') or 'hurt fast' in q: e['fights']+=1
        if t-e['last']>900 : close(p); e=None
      if re.match(r'native_wait COMPLETED \[Wait for daylight',q) and o.get('goal','').startswith('End: Nether'):
        if p not in cur:
          at=o.get('at'); 
          cur[p]=dict(b=b,s=s,p=p,t0=t,last=t,n=0,at=at,portal=o.get('portal'),before=o.get('before'),goal=re.sub(r' \(tried.*','',o['goal']),ref=collections.Counter(),ff=collections.Counter(),edible=-1,held=0,j7a=0,fights=0,hp=o.get('hp'),food=o.get('food'),arm=o.get('arm'),edl=o.get('edl'))
        cur[p]['n']+=1; cur[p]['last']=t
      elif e and re.match(r'native_wait COMPLETED \[Wait for daylight',q)==None and 'goal at' in q and 'Wait for daylight' not in q: e.setdefault('other',collections.Counter())[re.sub(r'-?\d+','#',q[q.find(': ')+2:])[:70]]+=1
    for p in list(cur): close(p)
for r in rows:
  r['min']=r['n']*80/1200
  r['off']=round(math.dist(r['at'],r['portal']),1) if r['at'] and r['portal'] else None
json.dump(rows,open('rows.json','w'),default=str)
if __name__=='__main__':
  print(len(rows),sum(r['min'] for r in rows))
  for r in sorted(rows,key=lambda r:-r['min'])[:45]:
    a=lambda k: f"{r[k][1]}({(r['t0']-r[k][0])//20}s)" if r[k] else '-'
    print(r['b'],r['s'],r['p'],r['t0'],r['t0']%24000,f"{r['min']:.1f}m",'at',r['at'],'portal',r['portal'],'off',r['off'],'hp',a('hp'),'food',a('food'),'arm',a('arm'),'ed',r['edible'],dict(r['ref']),dict(r['ff']),'held',r['held'],'j7a',r['j7a'],'f',r['fights'],'|',r['goal'][13:45],'|',(r['before'] or ('',''))[1][:80])
