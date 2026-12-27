from cr import read,SEEDS
import collections,re
c=collections.Counter();G=[]
for a in ('a16','b16'):
  for s in SEEDS:
    L,t,X,H=read(a,s); end=t(len(L)-1)
    seen=set()
    for x in X:
      e=x['held'].startswith('none'); k='hungry' if e and x['food']<18 else 'empty18+' if e else 'fed'
      i1=x.get('i1',len(L)-1); 
      if x['fate']=='still there':
        n=[y for y in X if y['p']==x['p'] and y['i']>x['i']]
        if n: continue  # stepped in twice
      T=(x.get('t1') or end)-x['t']; rods=sum(int(m[1]) for l in L[x['i']:i1+1] for m in [re.search(x['p']+r' picked up (\d+) minecraft:blaze_rod',l)] if m)
      c[a,k,'n']+=1;c[a,k,'ticks']+=T;c[a,k,'rods']+=rods;c[a,k,'with rod']+=rods>0;c[a,k,'died']+=x['fate'].startswith('DIED');c[a,k,'home']+=x['fate']=='home'
      c[a,k,'rods home']+=rods if x['fate']=='home' else 0
      if k=='hungry':
        h=x['hold']; G.append((a,s,x['p'],h and h['food'],x['food'],h and x['t']-h['t1'],x['fate'][:4]))
for a in('a16','b16'):
  for k in('fed','empty18+','hungry'): d={q:v for (A,K,q),v in c.items() if (A,K)==(a,k)}; print(a,k,d,'deaths per 10000 ticks %.2f'%(1e4*d['died']/d['ticks']))
print('gap'); [print(g) for g in G]
# eaten in holds by bar
w=collections.Counter()
for a in ('a16','b16'):
  for s in SEEDS:
    for h in read(a,s)[3]:
      if not h['end'].startswith('let through'): continue
      hi=0
      for m in re.finditer(r'\(food (\d+) to (\d+)\)',h['ate']): w['meals']+=1; w['meals begun at 17+']+=int(m[1])>=17; hi+=int(m[1])>=14; w['begun 14+']+=int(m[1])>=14
      w['holds with a meal begun at 14+']+=hi>0; w['holds']+=1
print(dict(w))
