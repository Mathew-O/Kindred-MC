"""Every night of the whole games: was a bed held, slept in, and how long was daylight waited for."""
import json,glob,re,sys,csv,collections
sys.path.insert(0,sys.argv[1]); from tl import load
SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309'); NAMES=('Kindred','Sol','Echo'); B=('c72','c73','c74')
rows=[];beds=[];check=collections.Counter();misses=[]
for b in B:
  for s in SEEDS:
    L,tick=load('../zom/d',b,s); end=288000
    state={p:dict(held=0,down=0,nether=False,wool=0) for p in NAMES}; hist={p:[(0,0,0,False)] for p in NAMES}
    waits=[];sleeps=[];tries=[];why={p:[] for p in NAMES};life=[]
    for i,l in enumerate(L):
        m=re.match(r'(?:F-[\w]+(?: \w+)?: )?(Kindred|Sol|Echo)\b(.*)',l)
        if not m: continue
        p,q=m[1],m[2]; st=state[p]; ch=False
        if ' native_wait COMPLETED [Wait for daylight' in q: waits.append((tick(i),p)); continue
        if re.search(r'native_craft COMPLETED \[Craft [\w ]*bed\]',q): st['held']+=1; ch=True; beds.append((b,s,p,tick(i),'made'))
        elif re.search(r'picked up (\d+) minecraft:\w*_bed\b',q): st['held']+=1; st['down']=0; ch=True; beds.append((b,s,p,tick(i),'picked up'))
        elif 'native_bed COMPLETED' in q: st['held']=max(0,st['held']-1); st['down']=1; ch=True; beds.append((b,s,p,tick(i),'down'))
        elif 'native_sleep COMPLETED' in q: tries.append([tick(i),p,0]); beds.append((b,s,p,tick(i),'lay down'))
        elif 'COMPLETED [Asleep in' in q:
            for x in tries[::-1]:
                if x[1]==p and tick(i)-x[0]<=160: x[2]+=1; break
        elif ' died at ' in q:
            if st['held'] or st['down']: beds.append((b,s,p,tick(i),'died holding' if st['held'] else 'died, bed standing'))
            st['held']=0; st['nether']=False; ch=True; st['wool']=0
        elif 'steps through the portal from' in q: st['nether']='from overworld' in q; ch=True
        elif re.search(r'before its bed for the night',q): why[p].append((tick(i),'portal first'))
        elif 'Room for its bed' in q and 'refused' in q: why[p].append((tick(i),'room refused'))
        elif 'its bed with it' in q or 'Room for its bed' in q: why[p].append((tick(i),'digging for it'))
        if ch: hist[p].append((tick(i),st['held'],st['down'],st['nether']))
    sleeps=[(t,p) for t,p,n in tries if n>=4]; broken=[(t,p) for t,p,n in tries if n<4 and not any(abs(t-u)<200 for u,_ in sleeps)]
    def at(p,t):
        r=hist[p][0]
        for h in hist[p]:
            if h[0]<=t: r=h
            else: break
        return r
    for f in glob.glob(f'r_{b}/a{s}/{s}/replays/*/*/replay.json'):
        o=json.load(open(f)); 
        if o['player'] not in NAMES: continue
        inv=any(x['stack']['id'].endswith('_bed') for x in o.get('inventory',[])); mine=at(o['player'],o['tick']-3)[1]>0
        check[inv,mine]+=1
        if inv!=mine: misses.append((b,s,o['player'],o['tick'],o.get('kind'),'really' if inv else 'not','reckoned',mine))
    # the clock: it stands at nought about 90 ticks after a sleep
    zero=0;k=0;S=sorted(t for t,_ in sleeps)
    n=0
    while True:
        dusk=zero+12542; dawn=zero+23460
        if dusk>end: break
        slept=[t for t in S if dusk-600<=t<=dawn+50]
        stop=slept[0]+90 if slept else dawn
        n+=1
        w=collections.Counter(p for t,p in waits if dusk-300<=t<=min(stop,end)+300)
        info={}
        for p in NAMES:
            h=at(p,dusk); z=[y for x,y in why[p] if dusk<=x<=stop]
            # held at some time of the night, and where it is for the most of it
            pts=[at(p,t) for t in range(dusk,min(stop,end),200)] or [h]
            info[p]=dict(held=sum(x[1]>0 for x in pts)/len(pts),down=sum(x[2]>0 and not x[1] for x in pts)/len(pts),nether=sum(x[3] for x in pts)/len(pts),why=dict(collections.Counter(z)))
        rows.append(dict(batch=b,seed=s,night=n,dusk=dusk,end=min(stop,end),slept=bool(slept),broken=any(dusk-600<=t<=stop for t,_ in broken),by=next((p for t,p in sorted(sleeps) if slept and t==slept[0]),''),
            wait_min=round(sum(w.values())*80/1200,1),**{f'{p}_{k}':(round(v,2) if not isinstance(v,dict) else ' '.join(f'{a}:{c}' for a,c in v.items())) for p in NAMES for k,v in info[p].items()}))
        zero=slept[0]+90 if slept else zero+24000
    life.append(n)
with open('nights.csv','w',newline='') as f: w=csv.DictWriter(f,rows[0].keys()); w.writeheader(); w.writerows(rows)
with open('beds.csv','w',newline='') as f: w=csv.writer(f); w.writerow(['batch','seed','player','tick','what']); w.writerows(beds)
print('bed in the pack, kept moment against the reckoning (really, reckoned):',dict(check)); print(misses[:12])
print(f"{'':6} nights slept waited(min) | not slept: held above / held but in the Nether / standing only / none ; minutes of each")
for b in B:
    X=[r for r in rows if r['batch']==b]; c=collections.Counter();mn=collections.Counter()
    for r in X:
        if r['slept']: k='slept'
        elif r['broken']: k='lay down, broken off'
        elif any(r[f'{p}_held']>0.3 and r[f'{p}_nether']<0.7 for p in NAMES): k='held above'
        elif any(r[f'{p}_held']>0.3 for p in NAMES): k='held, in the Nether'
        elif any(r[f'{p}_down']>0.3 for p in NAMES): k='standing only'
        else: k='none'
        r['kind']=k; c[k]+=1; mn[k]+=r['wait_min']
    print(b,len(X),dict(c),{k:round(v) for k,v in mn.items()},'total',round(sum(mn.values())))
print('first bed made, by game:'); 
for b in B: print(b,{s:min([t for x in beds if x[0]==b and x[1]==s and x[4] in('made','picked up') for t in [x[3]]],default=None) for s in SEEDS})
for r in rows:
    if r['kind'] in ('held above','standing only'): print(r['kind'],r['batch'],r['seed'],'night',r['night'],r['dusk'],'wait',r['wait_min'],[(p,r[f'{p}_held'],r[f'{p}_down'],r[f'{p}_nether'],r[f'{p}_why']) for p in NAMES if r[f'{p}_held'] or r[f'{p}_down']])
