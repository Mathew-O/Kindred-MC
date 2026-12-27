"""F-25c4gg's base: of the player nights that waited at Prepare with a stone pickaxe or better, the kit not made and 10 health or more, how many had the player dead before tick 3,000 of the next day."""
import csv,re,sys,collections
sys.path.insert(0,sys.argv[1]); from tl import load
W=list(csv.DictReader(open('known_strict.csv'))); NI=collections.defaultdict(list)
for r in csv.DictReader(open('nights.csv')): NI[r['batch'],r['seed']].append(r)
D={}; G=collections.OrderedDict(); out=collections.Counter()
def deaths(k):
    if k not in D:
        L,_=load('../zom/d',*k); D[k]=[(m[1],int(m[3]),m[2]) for l in L for m in [re.match(r'(Kindred|Sol|Echo) died at .*?: (.*?) \(tick (\d+)',l)] if m]
    return D[k]
for w in W:
    k=(w['batch'],w['seed']); t=int(w['start'])
    n=next((r for r in NI[k] if int(r['dusk'])-600<=t<=(int(r['end'])+(0 if r['slept']=='True' else 540))),None)
    if n is None: out['by day (a storm, or the clock)',w['health']]+=1; continue
    out['by night',w['health']]+=1
    G.setdefault((*k,w['player'],int(n['night'])),(n,[]))[1].append(w)
print('waits',len(W),dict(out))
rows=[]
for (b,s,p,i),(n,ws) in G.items():
    ok=[w for w in ws if w['health']=='ok']
    if not ok: continue
    t=min(int(w['start']) for w in ok); till=int(n['end'])+(0 if n['slept']=='True' else 540)+3000
    d=next((x for x in deaths((b,s)) if x[0]==p and t<x[1]<=till),None)
    near=any(w['iron'] in('raw iron in the bag','known within 32','known within 64') for w in ok)
    rows.append((b,s,p,i,t,till,n['slept'],near,d[1] if d else '',d[2][:40] if d else '','cut' if till>288000 and not d else ''))
def say(name,R):
    R=[r for r in R if r[10]!='cut']; k=sum(r[8]!='' for r in R); print(f'{name}: {k} dead of {len(R)} nights = {100*k/max(1,len(R)):.1f}%'); return k,len(R)
k,n=say('all, health 10 or more',rows); say('iron near or in the bag',[r for r in rows if r[7]]); say('not slept through',[r for r in rows if r[6]!='True'])
for b in('c72','c73','c74'): say(b,[r for r in rows if r[0]==b])
print('cut by the game\'s end, left out:',sum(r[10]=='cut' for r in rows)); print(collections.Counter(r[9] for r in rows if r[8]!=''))
from math import comb
q=k/n
for N in(20,30,40,60): print(N,'nights: too dear from',next(x for x in range(N+1) if sum(comb(N,i)*q**i*(1-q)**(N-i) for i in range(x,N+1))<=.05),'deaths')
with open('base.csv','w',newline='') as f: w=csv.writer(f,lineterminator='\n'); w.writerow('batch seed player night first_wait counted_to slept iron_near died how cut'.split()); w.writerows(rows)
