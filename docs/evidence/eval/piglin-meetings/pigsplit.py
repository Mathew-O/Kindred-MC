# The 80 piglin meetings of e40c18 and e40c19 (NETHER LAVA's pigf.py: fights of one player less than 600 ticks apart are
# one meeting, its first fight's first seen a piglin; a death within 600 ticks of its last fight), split by what the player
# had at the first fight's first frame: piglins at the first tell (within 8 on its console's fight line within 40 ticks of the
# meeting's start, and the one told of if 8 or more off), and over the whole meeting (distinct piglins fought, or within 8), its health, gold worn (from "crosses with gold on" until its death), and a portal in
# the Nether within 16 (where any player of that game first stood after coming through, by then).
# Layout as pigf.py: zc18/<seed>/<seed>/replays, zc18x/<seed>/<encounters>; and run18|run19/<seed>/console.txt.
import json,glob,re,collections,math,sys
RUN={'zc18':sys.argv[1] if len(sys.argv)>1 else '../run18','zc19':sys.argv[2] if len(sys.argv)>2 else '../run19'}
deaths={}
for b in RUN:
    for f in glob.glob(b+'/*/*/replays/world/*/replay.json'):
        d=json.load(open(f))
        if d['kind']=='death' and 'nether' in d['dimension']: deaths.setdefault((b,f.split('/')[1]),[]).append((d['tick'],d['player'],d['cause']))
TICK=re.compile(r"\]: (?:F-\w+: )?(\w+) (?:asked again|thinking) at tick (\d+)")
DIED=re.compile(r"\]: (\w+) died at .*\(tick (\d+),")
ALLOC=re.compile(r"Allocated (\w+) \(([0-9a-f-]{36})\)")
CROSS=re.compile(r"\]: (\w+) steps through the portal from (overworld|the_nether)")
GOAL=re.compile(r"\]: (\w+) goal at (-?\d+) (-?\d+) (-?\d+):")
GOLD=re.compile(r"\]: (\w+) F-25c6p\d+: crosses with gold on")
FIGHT=re.compile(r"\]: (\w+) fight starts with \w+: .*mobs within 8 (none|\{[^}]*\})")
con={}
def console(b,s):
    if (b,s) in con: return con[(b,s)]
    names={}; portals=[]; gold=collections.defaultdict(list); near=collections.defaultdict(list); last={}; arriving=set(); dim={}
    for l in open(f"{RUN[b]}/{s}/console.txt",errors='replace'):
        m=ALLOC.search(l)
        if m: names[m[2]]=m[1]; continue
        m=TICK.search(l) or DIED.search(l)
        if m:
            last[m[1]]=int(m[2])
            if DIED.search(l): gold[m[1]].append((int(m[2]),False)); dim[m[1]]='o'
            continue
        m=CROSS.search(l)
        if m:
            p=m[1]; dim[p]='n' if m[2]=='overworld' else 'o'
            if m[2]=='overworld': arriving.add(p)
            continue
        m=GOAL.search(l)
        if m and m[1] in arriving:
            arriving.discard(m[1]); portals.append((last.get(m[1],0),int(m[2]),int(m[3]),int(m[4]))); continue
        m=GOLD.search(l)
        if m: gold[m[1]].append((last.get(m[1],0),True)); continue
        m=FIGHT.search(l)
        if m:
            k=dict((a,int(c)) for a,c in re.findall(r'(\w+)=(\d+)',m[2])) if m[2]!='none' else {}
            near[m[1]].append((last.get(m[1],0),k.get('piglin',0)+k.get('piglin_brute',0)))
    for u in json.load(open(f"{b}/{s}/{s}/usercache.json")): names[u['uuid']]=u['name']
    con[(b,s)]=(names,portals,gold,near); return con[(b,s)]
R=[]
for b in RUN:
    for f in glob.glob(b+'x/**/*.jsonl',recursive=True):
        L=open(f,errors='replace').read().split('\n')
        try:h=json.loads(L[0])
        except:continue
        fr=[json.loads(l) for l in L[1:] if l.startswith('{"tick"')]
        if not fr or not fr[0]['seen'] or fr[0]['seen'][0]['type']!='piglin': continue
        s=f.split('/')[1]
        ids={m['id'] for r in fr for m in r['seen'] if m['type'] in ('piglin','piglin_brute')}
        R.append(dict(b=b,s=s,uuid=h['player'],t0=fr[0]['tick'],t1=fr[-1]['tick'],hp=fr[0]['self']['health'],pos=(fr[0]['self']['x'],fr[0]['self']['y'],fr[0]['self']['z']),ids=ids,dist=fr[0]['seen'][0]['distance'] or 99))
R.sort(key=lambda r:(r['b'],r['s'],r['uuid'],r['t0'])); E=[]
for r in R:
    if E and (E[-1][0]['b'],E[-1][0]['s'],E[-1][0]['uuid'])==(r['b'],r['s'],r['uuid']) and r['t0']-E[-1][-1]['t1']<600: E[-1].append(r)
    else: E.append([r])
rows=[]
for e in E:
    f0=e[0]; b,s=f0['b'],f0['s']; names,portals,gold,near=console(b,s); nm=names.get(f0['uuid'],'?')
    dd=next(((t,p,c) for t,p,c in deaths.get((b,s),[]) if e[-1]['t1']-5<=t<=e[-1]['t1']+600),None)
    ids=set().union(*(r['ids'] for r in e)); n8=max([n for t,n in near.get(nm,[]) if f0['t0']-40<=t<=e[-1]['t1']],default=0)
    piglins=max(len(ids),n8,1)
    n0=max([n for t,n in near.get(nm,[]) if f0['t0']-40<=t<=f0['t0']+40],default=0); tell=max(1,n0+(1 if f0['dist']>=8 else 0))
    g=[v for t,v in gold.get(nm,[]) if t<=f0['t0']]; worn=bool(g) and g[-1]
    pd=min([math.dist(f0['pos'],p[1:]) for p in portals if p[0]<=f0['t0']],default=999)
    rows.append(dict(batch=b[2:],seed=s,player=nm,tick=f0['t0'],tell=tell,piglins=piglins,health=round(f0['hp'],1),gold=worn,portal=round(pd,1),
                     death=bool(dd),own=bool(dd) and dd[1]==nm,cause=dd[2] if dd else ''))
print('meetings',len(rows),'deaths',sum(r['death'] for r in rows),'of them its own',sum(r['own'] for r in rows))
def split(name,key):
    c=collections.defaultdict(lambda:[0,0])
    for r in rows: k=key(r); c[k][0]+=1; c[k][1]+=r['death']
    print(name,{k:f"{v[1]} of {v[0]}" for k,v in sorted(c.items(),key=lambda kv:str(kv[0]))})
split('piglins at first tell (within 8 on its fight line, and the one told of if 8 or more off)',lambda r:'3+' if r['tell']>=3 else r['tell'])
split('piglins over the whole meeting (fought, or within 8)',lambda r:'3+' if r['piglins']>=3 else r['piglins'])
split('health',lambda r:'<10' if r['health']<10 else '10-18' if r['health']<18 else '18+')
split('gold worn',lambda r:r['gold'])
split('portal within 16',lambda r:r['portal']<=16)
split('portal within 32',lambda r:r['portal']<=32)
best=[]
import itertools
F={'told with 2+ piglins':lambda r:r['tell']>=2,'told with 3+ piglins':lambda r:r['tell']>=3,'piglins 2+':lambda r:r['piglins']>=2,'piglins 3+':lambda r:r['piglins']>=3,'health <18':lambda r:r['health']<18,'health <10':lambda r:r['health']<10,
   'no gold':lambda r:not r['gold'],'gold':lambda r:r['gold'],'portal within 16':lambda r:r['portal']<=16,'no portal within 16':lambda r:r['portal']>16}
for k in (1,2):
    for c in itertools.combinations(F,k):
        m=[r for r in rows if all(F[x](r) for x in c)]; d=sum(r['death'] for r in m)
        best.append((d,len(m),' and '.join(c)))
print('splits with 6+ deaths and at most 20 meetings (a quarter):',[x for x in best if x[0]>=6 and x[1]<=20])
print('largest share of deaths a split holds within 20 meetings:',sorted([x for x in best if x[1]<=20],reverse=True)[:5])
json.dump(rows,open('pigsplit.json','w'),indent=1)
for r in rows:
    if r['death']: print(r)
