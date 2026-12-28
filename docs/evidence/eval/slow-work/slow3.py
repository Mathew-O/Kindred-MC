from slow2 import *
import math,statistics as st
SEEDS='101 202 20261030 303 31102026 404 505 606 707 8675309'.split(); PL=('Kindred','Sol','Echo')
PAT=[('casts: digs, clears, mines for lava',r'^Cast: (dig toward|clear|look for room|up out of|stand in|over to)|^Branch mine for lava',.4),
 ('fishes',r'^(Fish for food|Rod to hand|To the water|To water it has seen)',.5),
 ('walks to ore it saw',r'^(Back to where it saw|Walk to|Clear the way to|Mine) \w+ ore',.5),
 ('waits by the furnace',r'^Wait by the furnace',.5),('waits for the team',r'^Wait for the team',.5),
 ('table and climb by turns',None,.6),
 ('hunts',r'^(Approach \w+|Hunt \w+|To where it last saw)',.5),
 ('branch mines or digs down for ore',r'^(Branch mine for (?!lava)|Dig down toward|Tunnel past liquid toward)',.5)]
def step(g): return g.split(' - ',1)[-1]
def share(nm,rx,v,w):
  if rx: return sum(t for g,t in v.items() if re.search(rx,step(g)))/w
  a=sum(t for g,t in v.items() if re.search(r'^Walk to the (workstation|crafting table|furnace)',step(g)))/w; c=sum(t for g,t in v.items() if re.search('^Climb to find another way',step(g)))/w
  return a+c if min(a,c)>=.15 else 0
if __name__=='__main__':
  tab=collections.defaultdict(list); casts=[]; tot=collections.Counter()
  for b in('c16a','c16b','c17'):
    for s in SEEDS:
      L,r=lines(b,s)
      for p in PL:
        G=goals(b,s,p)
        for q in r['players'][p]['stuck']:
          T=q['tick']; v,_=spend(G,T-3600,T); tot[b]+=1; w=sum(v.values()) or 1; best=None
          for nm,rx,lim in PAT:
            x=share(nm,rx,v,w)
            if x>=lim and (best is None or x>best[1]): best=(nm,x)
          if best: tab[best[0]].append((b,s,p,T-3600,round(best[1],2)))
        # casts: one frame site, by the cell cast
        cur=None
        C=[(t,g,q,raw) for t,g,q,raw in G]; ends=[t for t,*_ in C[1:]]+[C[-1][0] if C else 0]
        for (t,g,q,raw),e in zip(C,ends):
          m=re.search(r'Cast obsidian at (-?\d+),? (-?\d+),? (-?\d+)',raw)
          if 'Cast' in raw or 'Branch mine for lava' in raw:
            if cur is None or t-cur['last']>12000: cur=dict(b=b,s=s,p=p,t0=t,last=t,site=[],lava=[],v=collections.Counter()); casts.append(cur)
            cur['last']=e
            k='site' if re.search(r'Cast: (clear|look for room|up out|stand in|over to)',g) else 'dig to lava' if 'dig toward the lava' in g else 'mine for lava' if 'Branch mine' in g else 'walk' if re.search('walk|step closer',g) else 'other cast'
            cur['v'][k]+=min(e-t,600)
            if m: cur['site'].append(tuple(map(int,m.groups())))
            m=re.search(r'dig toward the lava at (-?\d+),? (-?\d+),? (-?\d+)',raw)
            if m: cur['lava'].append(tuple(map(int,m.groups())))
  print('spells',dict(tot))
  for nm,_,_ in PAT:
    R=tab[nm]; print(f"{nm}: {3*len(R)} min, {len(R)} spells, {len({x[:3] for x in R})} players, {len({x[:2] for x in R})} games; "+', '.join(f"{b} {3*sum(x[0]==b for x in R)}" for b in('c16a','c16b','c17')))
  json.dump(tab,open('slowtab.json','w'))
  print('casts',len(casts)); D=[]
  for c in casts:
    if not c['site']: continue
    s0=c['site'][0]; near=min((math.dist(s0,l) for l in c['lava']),default=None); first=math.dist(s0,c['lava'][0]) if c['lava'] else None
    inn=sum(1 for x in tab['casts: digs, clears, mines for lava'] if x[:3]==(c['b'],c['s'],c['p']) and c['t0']-3600<=x[3]<=c['last'])
    D.append((near,first,c,inn))
  for n,f,c,i in sorted(D,key=lambda x:-(x[2]['v']['dig to lava'])): print(c['b'],c['s'],c['p'],round(c['t0']),'cast',len(set(c['site'])),'site-lava first/near',f and round(f),n and round(n),{k:round(x) for k,x in c['v'].items()},'stuck spells',i)
