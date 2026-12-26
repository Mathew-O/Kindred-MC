"""Overworld deaths by zombies, each with its facts. python3 zombies.py DIR_WITH_tl.py DIR_WITH_BATCHES OUT.csv ; a batch is a folder of SEED.txt consoles."""
import re,sys,csv,collections,random
sys.path.insert(0,sys.argv[1]); from tl import load,THREAT
exec(open(sys.argv[1]+'/facts_hp.py').read())
D=sys.argv[2]; SEEDS=('101','202','20261030','303','31102026','404','505','606','707','8675309'); NAMES=('Kindred','Sol','Echo')
ROWS=re.compile(r'F-25c4eo|F-25c4ep|F-25c4et|F-25c4fl|F-25c4fw|F-25c6n15|F-25c4fe|F-22c197|F-25c6n20|F-22c201')
WATER=re.compile(r'water|[Ss]wim|shore|ashore|[Dd]rown|air|afloat|bank')
num=lambda s:sum(map(int,re.findall(r'=(\d+)',s)))
out=[];per=collections.Counter();time=collections.Counter();alld=collections.Counter()
for b in ('c72','c73','c74'):
  for s in SEEDS:
    L,tick=load(D,b,s)
    for p in NAMES:
        own=[i for i,l in enumerate(L) if p in l[:40]]
        nether=False;last=0;start=None;prev=0;alive=0;pickaxe=None
        for a,i in enumerate(own):
            l=L[i]
            m=re.search(p+r' steps through the portal from (\w+)',l)
            if m:
                t=tick(i)
                if m[1]=='overworld': time[b,s]+=t-last; nether=True
                else: nether=False; last=t
            m=re.match(p+r' died at (-?\d+), (-?\d+), (-?\d+): (.*?) \(tick (\d+), (.*)',l)
            if not m: continue
            T=int(m[5]); y=int(m[2])
            if nether: nether=False; prev=T; last=T; continue
            time[b,s]+=T-last; last=T; alld[b,s]+=1
            q=re.search(r'slain by ([\w ]+?)(?: using| \(|$)',m[4])
            if not q or not re.fullmatch(r'Zombie|Zombie Villager|Husk',q[1]): prev=T; continue
            per[b,s]+=1
            sp=[j for j in own[max(0,a-6000):a+1] if tick(j)>=T-6000 and tick(j)>=prev]
            th=[j for j in sp if THREAT.search(L[j])]; st=th[-1] if th else i
            for j in reversed(th):
                if tick(st)-tick(j)>300: break
                st=j
            hp=[];near=0;near5=0;sees=0;hits=0;goal='';goals=[];rows={};first=None;foes=collections.Counter();wet=0;fights=0
            for j in sp:
                x=L[j]; t=tick(j)
                for h,_ in HP:
                    r=h.search(x)
                    if r: hp.append((t-T,float(r[1])));break
                r=re.search(r'goal at (-?\d+) (-?\d+) (-?\d+): (.*)',x)
                if r and not re.search('fight back|Take cover|[Bb]ack off|outmatched|Run from',r[4]): goals.append((t-T,int(r[2]),re.sub(r'^\w+: ','',re.sub(r'^End: ','',r[4]))))
                if r and t>=T-1200 and WATER.search(r[4]): wet+=1
                r=ROWS.search(x)
                if r and t>=T-1200: rows[r[0]]=T-t
                if j<st: continue
                r=re.search(r'mobs within 8 \{(.*?)\}',x)
                if r: near=max(near,num(r[1])); near5=max(near5,num(r[1]) if t>=T-300 else 0)
                r=re.search(r'sees \{(.*?)\}',x)
                if r: sees=max(sees,num(r[1]))
                r=re.search(r'fight starts with (\w+)',x)
                if r: foes[r[1]]+=1; fights+=1
                r=re.search(r'; (\d) of 4 sides shut',x)
            pre=[h for h in hp if h[0]<tick(st)-T]; inn=[h for h in hp if h[0]>=tick(st)-T]
            d=re.search(r'^(\w+), ([\w ]+), hunger (\d+), armour (\d+), holding ([\w ]+), (no shield|a shield)',m[6])
            bef=[g for g in goals if g[0]<tick(st)-T]
            out.append(dict(batch=b,seed=s,player=p,tick=T,y=y,tod=d[1] if d else '',cover=d[2] if d else '',food=d[3] if d else '',armour=d[4] if d else '',holding=d[5] if d else '',shield=d[6] if d else '',
               spell=T-tick(st),hp_start=inn[0][1] if inn else '',hp_before=pre[-1][1] if pre else '',near=near,near_last300=near5,sees=sees,fights=fights,foes=' '.join(f'{k}{v}' for k,v in foes.items()),since_death=T-prev if prev else '',wet_goals=wet,
               errand=(bef[-1][2] if bef else goals[-1][2] if goals else '')[:90],rows=' '.join(f'{k}:{v}' for k,v in rows.items())))
            prev=T
        if not nether and own: time[b,s]+=max(0,tick(own[-1])-last)
w=csv.DictWriter(open(sys.argv[3],'w',newline=''),out[0].keys()); w.writeheader(); w.writerows(out)
print('by game',*SEEDS)
for b in ('c72','c73','c74'):
    v=[per[b,s] for s in SEEDS]; print(b,sum(v),v,'all Overworld',[alld[b,s] for s in SEEDS],'player hours above',round(sum(time[b,s] for s in SEEDS)/72000,1),'per hour',round(sum(v)/(sum(time[b,s] for s in SEEDS)/72000),2))
# by game: within each seed the three batches' labels are shuffled; the statistic is batch 74's sum
R=random.Random(1);n=200000;V=[[per[b,s] for b in ('c72','c73','c74')] for s in SEEDS];obs=sum(v[2] for v in V);hi=0;anyhi=0
for _ in range(n):
    a=[0,0,0]
    for v in V:
        x=v[:];R.shuffle(x)
        for k in range(3):a[k]+=x[k]
    hi+=a[2]>=obs; anyhi+=max(a)>=obs
print('shuffled within seeds: main-t74 this high',hi/n,'; any of the three this high',anyhi/n)
def f(name,c):
    print(f'{name:44}',*[f"{b} {sum(1 for r in out if r['batch']==b and c(r))}/{sum(1 for r in out if r['batch']==b)}" for b in ('c72','c73','c74')])
F=lambda x:float(x) if x!='' else None
f('below ground (cover, Y<58)',lambda r:'cover' in r['cover'] and r['y']<58)
f('above (rest)',lambda r:not('cover' in r['cover'] and r['y']<58))
f('two or more within 8 in the spell',lambda r:r['near']>=2)
f('two or more, last 300 ticks',lambda r:r['near_last300']>=2)
f('sees two or more',lambda r:r['sees']>=2)
f('two+ below',lambda r:max(r['near'],r['sees'])>=2 and 'cover' in r['cover'] and r['y']<58)
f('night',lambda r:r['tod']=='night'); f('no armour',lambda r:r['armour']=='0'); f('no sword or axe in hand',lambda r:not re.search('sword|axe',r['holding']))
for lo,hi_ in ((0,8),(8,12),(12,16),(16,21)): f(f'start health {lo}-{hi_}',lambda r:F(r['hp_start']) is not None and lo<=F(r['hp_start'])<hi_)
f('start health unknown',lambda r:r['hp_start']=='')
for k in (1200,2400,6000): f(f'within {k} of a death',lambda r:r['since_death']!='' and int(r['since_death'])<=k)
f('water in its goals, last minute',lambda r:r['wet_goals']>0); f('food under 7',lambda r:F(r['food']) is not None and F(r['food'])<7); f('train-74 line, last minute',lambda r:r['rows']!='')
