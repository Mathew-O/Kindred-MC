# F-25c6p24's sister read: the 20 Overworld deaths at the Nether trip's kit's steps (later lives), what each held and did
# when its first foe came. Held: the death's kept moment (its inventory, 1,200 ticks before the death), its box's blocks
# (a crafting table within 8). Console: its goal step (shield or chestplate), the weapon and light on its fight line, day or
# night, and its goals in the 200 ticks after the trouble began. Run beside begin.json, with the run folders.
import json,glob,re,math,collections,sys
RUN={'e40c18':'../run18','e40c19':'../run19','e40c20':'../e20'}
REP={'e40c18':'../run18/{s}','e40c19':'../z19/a{s}/{s}','e40c20':'../e20/e40-seed-{s}-1/{s}'}
R=[r for r in json.load(open('begin.json')) if "Nether trip's kit" in r['goal']]
TICK=re.compile(r"\]: (?:F-\w+: )?(\w+) (?:asked again|thinking) at tick (\d+)|\]: (?:F-\w+: )?(\w+) .*\(tick (\d+)\)")
rows=[]
for r in R:
    d=REP[r['batch']].format(s=r['seed']); rp=f"{d}/replays/world/{r['player']}-{r['tick']}"
    inv=collections.Counter(); table=None; y=None
    try:
        j=json.load(open(rp+'/replay.json'))
        for s in j['inventory']: inv[s['stack']['id'].split(':')[1]]+=s['stack'].get('count',1)
        at=j['at']; y=round(at[1]+j['origin'][1],1)
        sn=open(rp+'/replay.snbt').read()
        tb=[tuple(map(int,m.groups())) for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:crafting_table"',sn)]
        table=min([math.dist(t,at) for t in tb],default=None)
    except FileNotFoundError: j=None
    planks=sum(v for k,v in inv.items() if k.endswith('_planks')); logs=sum(v for k,v in inv.items() if k.endswith('_log') or k.endswith('_stem'))
    iron=inv['iron_ingot']; raw=inv['raw_iron']; shield=inv['shield']
    wood=planks+4*logs
    L=open((glob.glob(f"{RUN[r['batch']]}/{r['seed']}/console.txt")+glob.glob(f"{RUN[r['batch']]}/*{r['seed']}*/{r['seed']}/console.txt"))[0],errors='replace').read().split('\n')
    start=r['tick']-r['trouble']; last=0; weapon=light=None; after=collections.Counter(); step=None
    for l in L:
        m=TICK.search(l)
        if m and (m[1] or m[3])==r['player']: last=int(m[2] or m[4])
        if last>r['tick']: break
        if f"]: {r['player']} " not in l[:90]: continue
        if last<=start and "Nether trip's kit:" in l: step='shield' if 'kit: shield' in l else 'chestplate'
        if start-100<=last<=r['tick'] and weapon is None:
            f=re.search(r'fight starts with \w+: .*?weapon (\w+);.*?light (\d+)',l)
            if f: weapon,light=f[1],int(f[2])
        if start<=last<=start+200:
            g=re.search(r'goal at .*?: (.*)',l)
            if g:
                t=g[1]
                after['fought' if re.search(r'Fight \w',t) else 'walled in' if re.search(r'Hole up|Dig in|wall|Seal|cover',t,re.I) else 'ran' if re.search(r'Back off|Run from|Retreat',t) else 'dug on' if re.search(r'Branch|Dig|Tunnel|Mine|clear',t) else 'other']+=1
    rows.append(dict(batch=r['batch'],seed=r['seed'],player=r['player'],tick=r['tick'],hungry='too hungry' in r['shape'],step=step,trouble=r['trouble'],day=r['day'],
                     iron=iron,raw=raw,planks=planks,logs=logs,shield=shield,chest=inv['iron_chestplate'],table=round(table,1) if table is not None else None,y=y,weapon=weapon,light=light,after=dict(after),kept=j is not None))
json.dump(rows,open('kit20.json','w'),indent=0)
for x in rows: print(x)
ok=[x for x in rows if x['iron']+x['raw']>=1 and (x['planks']+4*x['logs'])>=6 and x['shield']==0 and x['trouble']>=200]
print('held an iron (or raw), the wood for a shield, no shield, 200+ ticks:',len(ok),'of',len(rows))
