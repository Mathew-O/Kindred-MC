# The lead's read of e40c18's Overworld deaths (run 52176815722; RUNNER 2's deaths.csv): for each, its shape, the rule on main
# meant for it and whether that rule's line came in its last life, and what the rows on their way would reach.
import csv,re,json,glob,collections,sys
S=sys.argv[1] if len(sys.argv)>1 else './'   # where the run's games are unpacked: <S>/<seed>/console.txt
CSV=sys.argv[2] if len(sys.argv)>2 else 'deaths.csv'
R=[r for r in csv.DictReader(open(CSV)) if r['world']=='Overworld']
TICK=re.compile(r"(Kindred|Sol|Echo) (?:asked again|thinking) at tick (\d+)")
RULES={'F-25c4he':'F-25c4he: ','F-25c4gz':'F-25c4gz: ','F-25c6k35':'F-25c6k35: ','F-25c4fp':'F-25c4fp: ','F-25c4ft':'F-25c4ft: ','F-25c4gt':'F-25c4gt: '}
cache={}
def console(seed):
    if seed not in cache:
        L=open(f"{S}/{seed}/console.txt",errors='replace').read().split('\n'); t={}; tk=[]
        for l in L:
            m=TICK.search(l)
            if m: t[m[1]]=int(m[2])
            tk.append(dict(t))
        cache[seed]=(L,tk)
    return cache[seed]
out=[]
for r in R:
    seed,nm,T=r['seed'],r['player'],int(r['tick']); L,tk=console(seed)
    di=next(i for i,l in enumerate(L) if f"]: {nm} died at" in l and f"(tick {T}," in l)
    prev=max([i for i in range(di) if f"]: {nm} died at" in L[i]],default=0)
    W=[L[i] for i in range(prev,di+1) if re.search(rf"\b{nm}\b",L[i][:90])]
    dline=L[di]
    came={k:sum(v in l and l.split(v)[1].startswith(nm) for l in W) for k,v in RULES.items()}
    work=r['what_it_was_at']; cause=r['death']; shape=r['shape_if_not_reached'] or ('reached: '+r['reached_by'])
    cover='under cover' in dline; footed=re.search(r'slain by (Zombie|Spider|Husk|Cave Spider|Drowned|Slime)',cause) is not None
    life=int(r['life'] or 1); armour=int(r['armour'] or 0); near=int(r['most_near'] or 0); eats=int(r['eats_in_bag'] or 0)
    meant=[]
    if cover and footed and near>=2: meant.append('F-25c6k35')
    if life>=2 and armour<6 and work.startswith('Prepare'): meant.append('F-25c4he')  # it acts while Prepare plans its iron
    if re.search(r'logs|Gather wood|table',work,re.I): meant.append('F-25c4gz')
    if re.search(r'waiting for a feasible step|no step',work): meant.append('F-25c4fp')
    if re.search(r'Hole up|Dig in|wall|shelter',work,re.I): meant.append('F-25c4ft')
    # the rows on their way, by their own words, as near as the table and the replay let them be read
    rp=glob.glob(f"{S}/{seed}/replays/*/{nm}-{T}/replay.json"); inv=[]
    if rp: inv=[s['stack']['id'].split(':')[1] for s in json.load(open(rp[0]))['inventory']]
    hungry='too hungry to heal' in shape or 'nothing to eat' in shape
    way=[]
    if hungry and 'furnace' in inv and any(re.search(r'^(beef|porkchop|mutton|chicken|rabbit|cod|salmon)$',i) for i in inv): way.append('F-25c4ea2')
    if eats>0 and re.search(r'Hole up|Dig in|wall|pit|Wait for daylight|shelter',work,re.I): way.append('F-25c4ho')
    if 'F-25c4gc' in r['planned']: way.append('F-25c4gc')
    if hungry and any('steps through the portal from the_nether' in l for l in W): way.append('F-25c4ea1')  # back from a trip, still hungry
    if re.search(r'Cast|frame|obsidian',work,re.I): way.append('F-25c4hk')
    out.append(dict(seed=seed,name=nm,tick=T,life=life,cause=cause,shape=shape,armour=armour,shield=r['shield'],near=near,cover=cover,work=work[:70],
                    meant=meant,came={k:v for k,v in came.items() if v},way=way,planned=r['planned'],got_back=r['got_back']))
json.dump(out,open('ow18.json','w'),indent=1)
print(len(out),'Overworld deaths')
print('shapes',collections.Counter(o['shape'] for o in out).most_common())
print('meant',collections.Counter(m for o in out for m in o['meant']))
for k in RULES:
    m=[o for o in out if k in o['meant']]; c=[o for o in m if k in o['came']]
    print(k,'meant',len(m),'its line came',len(c),'came in any death',sum(k in o['came'] for o in out))
print('on their way',collections.Counter(w for o in out for w in o['way']),'deaths reached by any',sum(bool(o['way']) for o in out))
