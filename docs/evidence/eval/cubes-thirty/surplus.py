import sys,re,json,glob,collections,statistics as st
sys.argv=['x','.']; sys.path.insert(0,'.')
from tl import load
from cube import SEEDS,PL
FL=re.compile(r'(Back off from|Take cover from|Run from|Hole up) ?(\w+)?'); A=re.compile(r'(Back off from|Take cover from|Run from|Fight|Close in on) (\w+)')
rows=[]
for b in('c16a','c16b','c17'):
  for s in SEEDS:
    L,tick=load('d',b,s); names={x['uuid']:x['name'] for x in json.load(open(f'../a/{b}/{s}/{s}/usercache.json'))}; fr={p:[] for p in PL}
    for f in glob.glob(f'../enc/{b}/{s}/*/*.jsonl'):
      p=names[f.split('/')[-2]]
      for l in open(f):
        if l.startswith('{"tick"'):
          j=json.loads(l); fr[p].append((j['tick'],j['self']['health'],[(x['type'],x['distance']) for x in j['seen'] if x['afterMe']]))
    for p in PL:
      fr[p].sort(key=lambda x:x[0]); G=[];H=[];D=[]
      for i,l in enumerate(L):
        if not re.match(r'(?:F-\w+: )?'+p+r'\b',l): continue
        t=tick(i); g=re.search(r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if g: G.append((t,g[4],tuple(map(int,g.group(1,2,3)))))
        h=re.search(r'health ([\d.]+)',l) or re.search(r'\(([\d.]+) health',l)
        if h and 'died' not in l: H.append((t,float(h[1])))
        if 'died at' in l: H.append((t,20.0))
        d=re.search(r'(?:sees|drop held:) (\w+) ([\d.]+) off',l)
        if d: D.append((t,d[1],float(d[2])))
        if ' hurt fast' in l:
          m=re.search(r'by ([a-z_]+)',l)
          if m: D.append((t,m[1],1.0))
      for t,h,sn in fr[p]:
        H.append((t,h)); D+= [(t,a,x) for a,x in sn]
      H.sort(); D.sort(key=lambda x:x[0])
      for k in range(1,len(G)-1):
        if 'Drop surplus' not in G[k][1]: continue
        x=k-1
        n=k+1
        while n<len(G) and 'Drop surplus' in G[n][1]: n+=1
        if 'Drop surplus' in G[x][1] or n>=len(G): continue
        m0,m1=FL.search(G[x][1]),FL.search(G[n][1])
        if not m0 or not m1 or G[k][0]-G[x][0]>300 or G[n][0]-G[k][0]>200: continue
        hp=[v for t,v in H if t<=G[k][0]]; 
        if not hp or hp[-1]>=10: continue
        mob=m0[2]; t0,t1=G[k][0],G[n][0]
        before=[d for t,a,d in D if a==mob and t0-20<=t<=t0+3]; after=[d for t,a,d in D if a==mob and t1-3<=t<=t1+20]
        rows.append(dict(b=b,s=s,p=p,t=t0,dur=t1-t0,mob=mob,hp=hp[-1],bf=before[-1] if before else None,af=after[0] if after else None,moved=sum((u-v)**2 for u,v in zip(G[k][2],G[n][2]))**.5))
F=[]
for r in rows:
  if F and F[-1][0]['b']==r['b'] and F[-1][0]['s']==r['s'] and F[-1][0]['p']==r['p'] and r['t']-F[-1][-1]['t']<=600: F[-1].append(r)
  else: F.append([r])
d=sorted(r['dur'] for r in rows); print('drops',len(rows),'fights',len(F),'ticks min/median/max',d[0],st.median(d),d[-1],'sum',sum(d))
kn=[r for r in rows if r['bf'] is not None and r['af'] is not None]; print('distance known before and after',len(kn),'nearer by 1+',sum(r['bf']-r['af']>=1 for r in kn),'fights with one',sum(any(r['bf'] is not None and r['af'] is not None and r['bf']-r['af']>=1 for r in f) for f in F))
print('after only',sum(r['af'] is not None and r['bf'] is None for r in rows),'before only',sum(r['bf'] is not None and r['af'] is None for r in rows))
print('after within 5 (it began over 6)',sum(r['af'] is not None and r['af']<=5 for r in rows),'fights',sum(any(r['af'] is not None and r['af']<=5 for r in f) for f in F))
print(collections.Counter(f[0]['mob'] for f in F))
print('--- died after a drop')
DE={}
for b in('c16a','c16b','c17'):
  for q in SEEDS:
    L,tick=load('d',b,q)
    for p in PL:
      own=[(i,l) for i,l in enumerate(L) if l.startswith(p+' ')]
      DE[b,q,p]=([(int(re.search(r'\(tick (\d+)',l)[1]),l,i) for i,l in own if l.startswith(p+' died at')],[(tick(i),i,re.search(r' goal at \S+ \S+ \S+: (.*)',l)[1]) for i,l in own if re.search(r' goal at \S+ \S+ \S+: ',l)])
FB=re.compile('fight back - |rescue|Hole up')
for f in F:
  X,G=DE[f[0]['b'],f[0]['s'],f[0]['p']]
  hit=[(x,r) for r in f for x in X if 0<=x[0]-(r['t']+r['dur'])<=200]
  if not hit: continue
  x,r=max(hit,key=lambda h:h[1]['t']); after=[g for t,i,g in G if r['t']+0<t and i<x[2] and t<=x[0]]
  after=[g for g in after if 'Drop surplus' not in g]; other=[g for g in after if not FB.search(g)]
  print(r['b'],r['s'],r['p'],x[0],'died',x[0]-r['t']-r['dur'],'after the last such drop of',r['dur'],'ticks |',re.sub(r'^.*?: ','',x[1])[:60],'| hp',r['hp'],'| drops in the last 200:',sum(0<=x[0]-q['t']<=200 for q in f),'| other steps between:',[re.sub(r'^End: ','',o)[:70] for o in other][:4])
for f in F: print(f[0]['b'],f[0]['s'],f[0]['p'],f[0]['t'],f[0]['mob'],'n',len(f),'ticks',[r['dur'] for r in f][:14],'hp',f[0]['hp'],'d',[(r['bf'],r['af']) for r in f][:10])
