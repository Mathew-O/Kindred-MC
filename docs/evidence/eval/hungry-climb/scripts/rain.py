from hp import *
print('==R'); K=[r for r in rows if r['c0']=='LOOK']; n=collections.Counter(); 
def rp(r): return json.load(open(f"a/{r['b']}/{r['s']}/{r['s']}/replays/world/{r['p']}-{r['T']}/replay.json"))
hpre=re.compile(r'(?:health|at) ([\d.]+)(?: health|,)')
for r in K:
    j=rp(r); f=[x for x in r['goals'] if 'hurt and out of food' in x[2] and cat(x[2])=='LOOK']
    # the last unbroken search on top: from its first step after the last climb step
    st=None
    for x in r['goals']:
        if 'hurt and out of food' in x[2]:
            if cat(x[2])=='LOOK': st=x[0] if st is None else st
            else: st=None
    h=None
    for t,l in r['lines']:
        m=re.search(r'health ([\d.]+)',l) or re.search(r'at ([\d.]+) health',l)
        if m and st is not None and t<=st+20: h=float(m[1])
    print(r['b'],r['s'],r['p'],r['T'],'rain' if j['raining'] else 'dry','thunder' if j['thundering'] else '','hour',j['timeOfDay']%24000,'health at start',h,'searched',r['T']-st if st else None,re.sub(r'^\w+ (was )?','',r['cause'])[:26])
    n['rain' if j['raining'] else 'dry',re.sub(r'^\w+ (was )?','',r['cause']).split(' using')[0][:22]]+=1
print(n); print('rain',sum(v for k,v in n.items() if k[0]=='rain'),'of',len(K),'thunder',sum(rp(r)['thundering'] for r in K))
# every kept moment of the Overworld, by batch, and all Overworld deaths
import glob
A=collections.Counter();D=collections.Counter();DT=collections.Counter()
for p in glob.glob('a/*/*/*/replays/world/*/replay.json'):
    j=json.load(open(p)); 
    if j['dimension']!='minecraft:overworld': continue
    s=p.split('/')[2]; day=j['timeOfDay']%24000<12500
    A[bool(j['raining'])]+=1; 
    if j['kind']!='death': DT[('day' if day else 'night'),bool(j['raining'])]+=1
    else: D[('day' if day else 'night'),bool(j['raining'])]+=1
    if s in('404','707'): A[s,bool(j['raining'])]+=1
print('moments',A,'deaths',D,'not deaths',DT)
