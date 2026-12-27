# The lead's read (2026-12-27): the Overworld deaths of e40c16 (both arms) and e40c17 by zombies, spiders or skeletons,
# "not so hurt or able to heal" in the deaths tables, each read from its console and its death's recording.
import csv,re,glob,json,math,sys,collections
S='./'  # where the batches are unpacked (see the page)
TICK=re.compile(r"(?:again|thinking) at tick (\d+)")
BLOCKS=re.compile(r"cobblestone|cobbled_deepslate|netherrack|dirt|andesite|diorite|granite|tuff|blackstone|basalt|gravel|sand|planks|stone$|deepslate$")
WEAP=['netherite_sword','diamond_sword','iron_sword','stone_sword','golden_sword','wooden_sword','iron_axe','stone_axe','diamond_axe','wooden_axe']
def deaths():
    for f,base,arm in ((S+'c16deaths.csv',None,None),(S+'c17deaths.csv','e17','c17')):
        for r in csv.DictReader(open(f)):
            if 'not so hurt or able to heal' not in r.get('shape_if_not_reached',''): continue
            b=base or ('e16a' if r['batch']=='A' else 'gz2'); a=arm or ('c16'+r['batch'])
            yield a,b,r
consoles={}
def lines(base,seed):
    k=(base,seed)
    if k not in consoles:
        f=glob.glob(f"{S}{base}/e40-seed-{seed}-1/*/console.txt")[0]
        L=open(f,errors='replace').read().split('\n'); tk=[None]*len(L); last=None
        for i,l in enumerate(L):
            m=TICK.search(l)
            if m: last=int(m[1])
            tk[i]=last
        consoles[k]=(f,L,tk)
    return consoles[k]
def mobs(s):
    m=re.search(r"mobs within 8 \{([^}]*)\}",s)
    return sum(int(n) for t,n in re.findall(r"(\w+)=(\d+)",m[1]) if t not in ('item','cow','pig','sheep','chicken','villager','wolf','horse')) if m else None
out=[]
for arm,base,r in deaths():
    seed,name,T=r['seed'],r['player'],int(r['tick']); dur=int(r['ticks_of_trouble'] or 0); t0=T-dur
    f,L,tk=lines(base,seed)
    di=next(i for i,l in enumerate(L) if f"]: {name} died at" in l and f"(tick {T}," in l)
    dl=L[di]; sky='sky' if 'under the sky' in dl else 'cover'; when='day' if ', day,' in dl else 'night' if ', night,' in dl else '?'
    # the trouble's lines: this player's, from the start to the death
    s0=next((i for i in range(di,-1,-1) if tk[i] is not None and tk[i]<t0),0)
    W=[(i,L[i]) for i in range(s0,di) if f"]: {name} " in L[i] or f"{name} hurt" in L[i]]
    m0=next((mobs(l) for i,l in W if 'mobs within 8' in l),None)
    ten=next(((i,l) for i,l in W if re.search(r"(?:: health|; health) ([\d.]+)",l) and float(re.search(r"(?:: health|; health) ([\d.]+)",l)[1])<=10),None)
    m10=mobs(ten[1]) if ten else None; t10=(tk[ten[0]]-t0) if ten and tk[ten[0]] is not None else None
    # answers: the goal steps' labels in turn, with how long each held
    ans=[]
    for i,l in W:
        g=re.search(rf"\]: {name} goal at -?\d+ -?\d+ -?\d+: (.*)",l)
        if not g: continue
        lab=g[1].split(' - ')[-1].split(':')[0].strip()[:40]
        lab=re.sub(r" (?:at|toward|to) -?\d+.*","",lab)
        if ans and ans[-1][0]==lab: continue
        ans.append([lab,tk[i]])
    ans3=[(a, (ans[k+1][1]-a_t) if k+1<len(ans) and a_t is not None and ans[k+1][1] is not None else (T-a_t if a_t else None)) for k,(a,a_t) in enumerate(ans[:3])]
    # its bag, from its death's recording (the scene 1,200 ticks before the death)
    rp=glob.glob(f"{f.rsplit('/',1)[0]}/replays/*/{name}-{T}/replay.json")
    inv=[];dug=[];origin=None
    if rp:
        J=json.load(open(rp[0])); inv=[(s['stack']['id'].split(':')[1],s['stack'].get('count',1),s['slot']) for s in J['inventory']]
        dug=J['memory'].get('dug',[]); origin=J['origin']
    weapon=next((w for w in WEAP if any(i[0]==w for i in inv)),'none')
    blocks=sum(c for i,c,s in inv if BLOCKS.search(i))
    pick=any('pickaxe' in i for i,c,s in inv)
    chest=any(i.endswith('chestplate') for i,c,s in inv)
    # the rows' conditions, as near as the console and the recording let them be read
    reach=[]
    if sky=='cover' and int(r['most_near'] or 0)>=2 and origin and any(math.dist([d[0]+origin[0],d[1]+origin[1],d[2]+origin[2]] if len(d)==3 else d,[int(r['x']),int(r['y']),int(r['z'])])<=6 for d in dug): reach.append('F-25c6k35')
    drops=[tk[i] for i,l in W if f"]: {name} goal at" in l and 'Drop surplus' in l and tk[i] is not None and T-tk[i]<=200]
    if drops: reach.append('F-25c6p19')
    if not pick and sum(c for i,c,s in inv if re.search('cobble|blackstone',i))>=3 and any(re.search('planks|log|stick',i) for i,c,s in inv): reach.append('F-25c4gc')
    if int(r['life'] or 1)>=2 and not chest and any(i in ('iron_boots','iron_helmet') for i,c,s in inv): reach.append('F-25c4he')
    if any('Climb toward the surface for logs' in l for i,l in W[-60:]): reach.append('F-25c4gz')
    out.append(dict(arm=arm,seed=seed,name=name,tick=T,life=r['life'],killer=re.sub(r'.*(?:by|escape|fighting) ','',r['death']),h0=r['health_as_it_began'],armour=r['armour'],
        shield=r['shield'],dur=dur,when=when,sky=sky,m0=m0,m10=m10,t10=t10,doing=r['what_it_was_at'][:70],ans=ans3,weapon=weapon,blocks=blocks,food=r['eats_in_bag'],reach=reach))
json.dump(out,open(S+'facts.json','w'),indent=1)
for o in out:
    print(f"{o['arm']} {o['seed']} {o['name']} {o['tick']} L{o['life']} by {o['killer']} | h0 {o['h0']} arm {o['armour']} sh {o['shield']} | {o['when']} {o['sky']} | mobs {o['m0']}->{o['m10']} | to10 {o['t10']} of {o['dur']} | {o['weapon']}, blocks {o['blocks']} | {o['doing'][:45]} | {[(a,d) for a,d in o['ans']]} | reach {o['reach']}")
