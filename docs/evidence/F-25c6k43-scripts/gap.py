"""Where the time went between the gate's opening after a death and a crossing with no chestplate: by goal lines.

    python3 -I gap.py TOOL_DIR RUN [RUN ...]     TOOL_DIR holds bare-crossings and nether-deaths/scripts; a RUN holds SEED/console.txt

The gate opens where the deadline's own line says (its tick less 36,000), else at the first line of the End trip's stages after the respawn.
Each stretch from one goal line to the next is given to the first of these it fits: see kind(). Night is what the step says, not the hour.
"""
import sys,re,pathlib,collections,csv
sys.dont_write_bytecode=True
sys.path.insert(0,sys.argv[1]+'/bare-crossings'); import bare
figures=bare.figures
NIGHT=re.compile(r'shelter for the night|before daylight|sealed for the night|aylight|Dig in for the night|its bed|Seal the shelter|[Ss]leep|bed for the night')
FIGHT=re.compile(r'fight back|outmatched|[Hh]ole[- ]up|Take cover|Back off|Run from|heal|[Rr]est to|badly hurt')
STUCK=re.compile(r'no progress here|no way on|waiting for a feasible|tried elsewhere$')
FOOD=re.compile(r'[Ff]ood|animals|hunt|[Ee]at |fish|Cook')
WOOD=re.compile(r'\blogs?\b|trunk|sapling|plank|tree|stick')
COAL=re.compile(r'coal|fuel|charcoal')
IRON=re.compile(r'iron ore|toward iron|for iron|raw iron|Dig down toward iron')
def kind(e,x):
    s=e+' - '+x
    if NIGHT.search(s): return 'night'
    if FIGHT.search(s): return 'fight, cover, heal'
    if STUCK.search(e): return 'stuck'
    if re.search(r'Through the portal',e): return 'walk to the portal'
    if FOOD.search(e): return 'food'
    if re.search(r"kit: |against fireballs|weapon first|A sword|spare pickaxe|iron sword|iron helmet|[Ii]ron boots",e):
        if COAL.search(x): return 'coal for the kit'
        if WOOD.search(x): return 'wood for the kit'
        if IRON.search(x): return 'iron for the kit'
        return 'kit: stone, table, furnace, craft'
    if 'inventory full' in e or 'on the way' in e or 'light the way' in e or 'workstations' in e: return 'chores'
    return 'other: '+re.sub(r'\d+','#',e)[:46]
CROSS={'a climb or its own way up':re.compile(r'[Cc]limb|way back|the way it came|[Hh]ead back up|pillar'),'digging or tunnelling along':re.compile(r'Cut through|Tunnel|Branch mine|Dig down|[Cc]lear the way|Make a way|dig toward'),'a look for something not known':re.compile(r'Explore|Look around|look for'),'toward logs':WOOD}
rows=[]; tot=collections.defaultdict(float); per=[]
def study(run,seed,path):
    log,tick=figures.load(path)
    for t in bare.crossings(seed,path):
        k=bare.plate(*t['worn']) if t['worn'] else None
        if k is not False: continue
        p=t['player']; end=t['began']; born=round(end-t['since']*1200)
        ev=[];gate=None;dead=None;why=None;first=None
        for i,l in enumerate(log):
            if not re.match(r'(?:F-[\w-]+: )?'+p+r'\b',l): continue
            n=tick(i)
            if n<born-5 or n>end: continue
            m=re.match(p+r' goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
            if m:
                g=re.sub(r' \(tried elsewhere \d+ times?\)','',m[4]); q=g.split(' - ',1)
                e=q[0]; x=q[1] if len(q)>1 else ''
                stage=e.split(': ')[0]
                if first is None and stage=='End': first=n
                ev.append((n,re.sub(r'^(End: \w[\w ]*?|\w+): ','',e),x,int(m[2])))
            m=re.search(r'its kit and food not had in (\d+) ticks since its gate opened after its death; goes on without, for the Nether trip: (.*?) \(',l)
            if m: dead=n; why='deadline: '+m[2]
            m=re.search(r"its iron chestplate's iron has stalled",l)
            if m and not why: why='plate stalled'
        gate=dead-36000 if dead and dead-36000>=born-200 else first if first is not None else born
        gate=max(gate,born)
        # A second trip of the same life: from its last way home, the time over there left out.
        home=[u['began']+u['ticks'] for u in figures.read(seed,path)[1] if u['player']==p and u['ended']=='home' and born<u['began']<end]; again=bool(home)
        if home: gate=max(gate,home[-1])
        c=collections.Counter(); last=''; gg=0; cut=collections.Counter()
        for a,b in zip(ev,ev[1:]+[(end,'','',0)]):
            lo,hi=max(a[0],gate),min(b[0],end)
            K=kind(a[1],a[2])
            if K!='night' and not re.search(r'light the way',a[1]): last=(a[1],a[2],K)
            if hi<=lo: continue
            d=(hi-lo)/1200; c[K]+=d
            for n,q in CROSS.items():
                if q.search(a[2]): cut['x: '+n]+=d
            if K=='food': cut['z: food: '+re.sub(r'\d+','#',a[1])[:44]]+=d
            if K=='wood for the kit': cut['z: wood: '+re.sub(r'\d+','#',a[1])[:44]]+=d
            if dead and lo>=dead: cut['x: after the deadline']+=d; cut['y: '+K]+=d
            if K=='night' and last and re.search(r'kit: shield|against fireballs|iron sword',last[0]) and last[2] in('wood for the kit','coal for the kit'): gg+=d
        per.append(dict(run=run,seed=seed,player=p,crossed=end,died=born,gate=gate,minutes=round((end-gate)/1200,1),before_gate=round((gate-born)/1200,1),why=why or '-',again=again,**{k:round(v,2) for k,v in cut.items()},ended=t['ended'],after_shield_or_sword=round(gg,1),**{k:round(v,2) for k,v in c.items()}))
if __name__=='__main__':
    for r in sys.argv[2:]:
        for f in sorted(pathlib.Path(r).glob('*/console.txt')): study(r.rstrip('/').split('/')[-1],f.parent.name,str(f))
    keys=['night','fight, cover, heal','stuck','walk to the portal','food','wood for the kit','coal for the kit','iron for the kit','kit: stone, table, furnace, craft','chores']
    oth=sorted({k for r in per for k in r if k.startswith('other')})
    T=sum(r['minutes'] for r in per); print(len(per),'crossings',round(T),'minutes; before the gate',round(sum(r['before_gate'] for r in per)))
    for k in keys+oth:
        v=[(r.get(k,0),r['minutes']) for r in per]; s=sum(a for a,_ in v)
        if s/T<.004: continue
        print(f"{k:52} {s:7.0f} {100*s/T:5.1f}%  in {sum(a>0 for a,_ in v)}; a quarter or more of its own in {sum(m>0 and a>=m/4 for a,m in v)}", {b:round(sum(r.get(k,0) for r in per if r['run']==b)) for b in('t74','t76')})
    print('night, its last errand the shield or iron sword short of wood or coal:',round(sum(r['after_shield_or_sword'] for r in per)),'in',sum(r['after_shield_or_sword']>0 for r in per))
    print('\nacross the kinds above:')
    for k in sorted({k for r in per for k in r if k[:2] in('x:','y:','z:')}):
        v=[(r.get(k,0),r['minutes']) for r in per]; s=sum(a for a,_ in v)
        if s/T>=.01: print(f"{k:52} {s:7.0f} {100*s/T:5.1f}%  in {sum(a>0 for a,_ in v)}; a quarter or more of its own in {sum(m>0 and a>=m/4 for a,m in v)}")
    print('second trips of a life',sum(r['again'] for r in per),round(sum(r['minutes'] for r in per if r['again'])),'minutes')
    keys+=['again']+sorted({k for r in per for k in r if k[:2] in('x:','y:','z:')})
    with open('gap.csv','w',newline='') as f: w=csv.DictWriter(f,['run','seed','player','crossed','died','gate','minutes','before_gate','why','ended','after_shield_or_sword']+keys+oth); w.writeheader(); w.writerows(per)
