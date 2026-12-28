"""The trips that went in with nothing to eat: each life's food before it, and what each trip brought. Rows kept as why.pkl"""
from trips import *
T=pickle.load(open('trips.pkl','rb'))
FOOD=re.compile(r'picked up (\d+) minecraft:(cooked_)?(beef|porkchop|mutton|chicken|rabbit|cod|salmon|bread|apple|golden_apple|carrot|potato|baked_potato|rotten_flesh|melon_slice|sweet_berries|beetroot|tropical_fish|golden_carrot|cookie|pumpkin_pie|glow_berries)$')
def day(x): return x%24000
rows=[]; by={}
for q in T: by.setdefault((q['b'],q['s']),[]).append(q)

for (b,s),Q in by.items():
  L,r=lines(b,s)
  for q in Q:
    p=q['p']; own=[(t,x[len(p)+1:]) for t,x in L if x.startswith(p+' ') and q['life']<=t<=q['end']+5]
    pre=[(t,x) for t,x in own if t<q['t']]; trip=[(t,x) for t,x in own if t>=q['t']]
    # food in the bag
    bag=[(t,int(m[1]),int(m[2])) for t,x in pre for m in [re.match(r'food in the bag: (\d+) points, (\d+) items',x)] if m]
    q['max']=max((n for _,n,_ in bag),default=0); q['bagn']=len(bag)
    q['got']=collections.Counter(); q['gotpts']=0
    for t,x in pre:
      m=FOOD.search(x)
      if m:
        k=m[3].replace('_',' '); n=int(m[1]); q['got'][('cooked ' if m[2] else '')+k]+=n; q['gotpts']+=n*(P[k][1 if m[2] else 0] if k in P else O[k])
    q['eats']=[t for t,x in pre if x.startswith('native_eat COMPLETED')]
    q['empty_at']=next((t for t,n,_ in reversed(bag) if n>0),None)
    after=[t for t,n,_ in bag if n==0 and (q['empty_at'] is None or t>q['empty_at'])]; q['empty_since']=after[0] if after and q['empty_at'] is not None else None
    # drops of the bag: eaten if a meal within 100 ticks before (the line may come late), else lost
    ch=[]
    for (t0,a,i),(t1,c,j) in zip(bag,bag[1:]):
      if c<a: ch.append((t1,a-c,any(t0-20<=e<=t1+20 for e in q['eats'])))
    q['down']=ch
    # stocking stops
    st=[(t,int(m[1]),m[2]) for t,x in pre for m in [re.match(r'food stock: ends at (\d+) points: (.*?) \(',x)] if m]
    q['stops']=st
    kill=[(t,m[1],int(m[2]),int(m[3])) for t,x in pre for m in [re.match(r'hunt: strikes a (\w+), (\d+) of its kind in sight, (\d+) points',x)] if m]
    q['kills']=kill
    # game at hand at a stop: the last strike within 400 ticks before it, less the one struck
    q['lim']=[(t,n,why,max((k[2]-1 for k in kill if t-400<=k[0]<=t),default=None)) for t,n,why in st]
    h=[(t,x) for t,x in pre if re.match(r'crossing held \d+ ticks',x)]; q['hold']=[(t,re.search(r'ended: (.*?); food (\d+), (\d+) to eat, ate (.*) \(F',x).groups(),int(re.match(r'crossing held (\d+)',x)[1])) for t,x in h]
    q['floor']=collections.Counter(re.sub(r'.*?(not offered \([^)]*\)|nothing: [^;]*|before going \w+; \w+ ?\w*).*',r'\1',x)[:60] for t,x in pre if x.startswith('food floor: '))
    q['cooked']=sum(1 for t,x in pre if re.search(r'Cook|cook',x) and 'COMPLETED' in x)
    # the trip
    q['fort']=next((t for t,x in trip if re.search(r'goal at .*End: Blaze rods',x)),None)
    q['fortat']=None
    if q['fort']:
      m=next((re.match(r'goal at (-?\d+) (-?\d+) (-?\d+)',x) for t,x in trip if t>=q['fort'] and x.startswith('goal at')),None); q['fortat']=tuple(map(int,m.groups())) if m else None
    q['blaze']=any(re.search(r'A blaze in sight: its rod|fight starts with blaze|by blaze|\bblaze=',x) for t,x in trip)
    q['took']=collections.Counter()
    for t,x in trip:
      m=re.match(r'picked up (\d+) minecraft:(\w+)',x)
      if m and t<q['end']: q['took'][m[2]]+=int(m[1])
    q['homesaid']=next((x[:200] for t,x in trip if 'goes home for food' in x or 'Back through the portal for food' in x),None)
    q['homet']=next((t-q['t'] for t,x in trip if 'goes home for food' in x or 'Back through the portal for food' in x),None)
    rows.append(q)
pickle.dump(rows,open('why.pkl','wb'))
