from hp import *
# within an errand: goals of other work between two of its goals less than 100 ticks apart
tot=collections.Counter();lab=collections.Counter();games=collections.defaultdict(set);tk=collections.Counter()
for b in('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load('d',b,s)
    for p in('Kindred','Sol','Echo'):
      G=[]
      for i,l in enumerate(L):
        m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if m: G.append((tick(i),m[4]))
      for a,c,d in zip(G,G[1:],G[2:]):
        if 'hurt and out of food' in a[1] and 'hurt and out of food' in d[1] and 'hurt and out of food' not in c[1] and not FB.search(c[1]) and d[0]-c[0]<=100:
            k=re.sub(r'-?\d+','#',re.sub(r'^\w+: (\w+: )?','',c[1])).split(' - ')[0][:45]; tot[b]+=1; lab[k]+=1; games[k].add((b,s)); tk[k]+=d[0]-c[0]
print('turns to other work inside the errand',dict(tot)); 
for k,n in lab.most_common(14): print('  ',n,k,'| games',len(games[k]),'| ticks',tk[k])
for r in rows:
    g=[x for x in r['goals'] if r['T']-1200<=x[0]]; n=sum('hurt and out of food' in a[2] and 'hurt and out of food' not in c[2] for a,c in zip(g,g[1:]))
    if n>=3: print(r['b'],r['s'],r['p'],r['T'],r['c0'],'turns away in its last minute',n,collections.Counter(re.sub(r'^\w+: ','',x[2]).split(' - ')[0][:40] for x in g if 'hurt and out of food' not in x[2]).most_common(3))
