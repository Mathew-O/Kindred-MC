# The lead's second look (2026-12-27): the piglin deaths neither F-25c6p3 nor F-25c6p11 reaches, each read from its console
# and its death recording (replays/world/<name>-<tick>/replay.json and .snbt). Run: python3 -I twelve.py <label> <folder> ...
# The engagement: as piglin_reach.py (the first of its last run of "fight starts with piglin" lines, no gap over 600 ticks).
import re, sys, glob, json, math, os
TICK=re.compile(r"(?:again|thinking) at tick (\d+)")
args=sys.argv[1:]
out=[]
for k in range(0,len(args),2):
    label,base=args[k],args[k+1]
    for f in sorted(glob.glob(f"{base}/e40-seed-*-1/*/console.txt")):
        seed=f.split('/')[-2]; L=open(f,errors='replace').read().split('\n'); d=os.path.dirname(f)
        tk=[None]*len(L); last=None
        for i,l in enumerate(L):
            m=TICK.search(l)
            if m: last=int(m[1])
            tk[i]=last
        for i,l in enumerate(L):
            m=re.search(r"\]: (\w+) died at (-?\d+), (-?\d+), (-?\d+): \w+ (?:was )?(.*?) \(tick (\d+), (.*)$",l)
            if not m or "Piglin" not in m[5] or "Zombified" in m[5]: continue
            name,cause,tick,rest=m[1],m[5],int(m[6]),m[7]; dx,dy,dz=int(m[2]),int(m[3]),int(m[4])
            start=None; edge=tick
            for j in range(i-1,-1,-1):
                if tk[j] is not None and edge-tk[j]>(1200 if start is None else 600): break
                if f"]: {name} fight starts with piglin" in L[j]: start=j; edge=tk[j] if tk[j] is not None else edge
            r=dict(b=label,seed=seed,name=name,tick=tick,cause=cause)
            win=range(start if start is not None else max(0,i-400), i)
            if start is not None:
                s0=L[start]
                r['h0']=float(re.search(r"health ([\d.]+)",s0)[1]); r['food0']=int(re.search(r"food (\d+)",s0)[1]); r['arm0']=int(re.search(r"armour (\d+)",s0)[1])
                r['weapon0']=re.search(r"weapon (\S+?);",s0)[1]
                mm=re.search(r"mobs within 8 \{([^}]*)\}",s0); r['near0']=mm[1] if mm else ""
                r['ticks']=tick-(tk[start] if tk[start] is not None else tick)
                g=next((re.search(r"fight back - ([^:(]*)",L[j])[1].strip() for j in win if f"]: {name} goal at" in L[j] and "fight back - " in L[j]),None)
                r['first']=g
            # worst: most piglins within 8, and most seen, on its lines in the window
            w8=0; ws=0; dmg={}
            for j in win:
                x=L[j]
                if f"{name} " not in x: continue
                for mm in re.finditer(r"mobs within 8 \{([^}]*)\}",x):
                    w8=max(w8,sum(int(n) for t,n in re.findall(r"(piglin(?:_brute)?)=(\d+)",mm[1])))
                for mm in re.finditer(r"sees \{([^}]*)\}",x):
                    ws=max(ws,sum(int(n) for t,n in re.findall(r"(?<!zombified_)(piglin(?:_brute)?)=(\d+)",mm[1])))
                hm=re.search(rf"\]: {name} hurt fast: [\d.]+ in \d+ ticks, \d+ hit\(s\), by (.*?); health",x)
                if hm:
                    for src,v in re.findall(r"(\w+) ([\d.]+)",hm[1]): dmg[src]=round(dmg.get(src,0)+float(v),1)
            r['worst8']=w8; r['worstSeen']=ws; r['dmg']=dmg
            ends=[]
            for j in range(i-1, (start if start is not None else i-400)-1, -1):
                em=re.search(rf"\]: {name} (native_\w+) (COMPLETED|CANCELLED|BLOCKED)(?:: ([^\[]*))? \[([^\]]*)\]",L[j])
                if em: ends.append(f"{em[4]}: {em[2]}{(' ('+em[3].strip()+')') if em[3] and em[2]!='COMPLETED' else ''}")
                if len(ends)==3: break
            r['last3']=list(reversed(ends))
            # the recording
            rp=glob.glob(f"{d}/replays/*/{name}-{tick}/replay.json")
            if rp:
                J=json.load(open(rp[0])); o=J['origin']; at=J['at']
                inv=[s['stack']['id'].split(':')[1] for s in J['inventory']]
                r['sword']=next((x for x in ['netherite_sword','diamond_sword','iron_sword','stone_sword','golden_sword','wooden_sword'] if x in inv),'none')
                food=[x for x in inv if x in ('bread','cooked_beef','cooked_porkchop','cooked_mutton','cooked_chicken','baked_potato','carrot','apple','golden_carrot','cooked_cod','cooked_salmon','beef','porkchop','mutton','chicken','potato','sweet_berries','pumpkin_pie','cookie','melon_slice')]
                r['foodItems']=len(food); r['foodAtDeath']=J['food']
                leg=J['memory'].get('leg',{}); np=leg.get('netherPortal')
                if np:
                    pa=[np[q]+o[q] for q in range(3)]; r['portalAtDeath']=round(math.dist(pa,[dx,dy,dz]),1)
                    if start is not None:
                        gs=next((re.search(r"goal at (-?\d+) (-?\d+) (-?\d+)",L[j]) for j in win if f"]: {name} goal at" in L[j]),None)
                        if gs: r['portalAtStart']=round(math.dist(pa,[int(gs[1]),int(gs[2]),int(gs[3])]),1)
                sn=open(rp[0].replace('replay.json','replay.snbt')).read().split('\n')
                pigs=[]
                for x in sn:
                    if '"minecraft:piglin"' not in x and '"minecraft:piglin_brute"' not in x: continue
                    pm=re.search(r"\{blockPos: \[[^\]]*\], pos: \[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\]",x)
                    if not pm: continue
                    dist=math.dist([float(pm[q]) for q in (1,2,3)],at)
                    hand=re.search(r'HandItems: \[\{count: 1, id: "minecraft:(\w+)"',x)
                    if dist<=16: pigs.append(f"{dist:.0f}:{hand[1].replace('golden_sword','sword') if hand else 'bare'}{'(brute)' if 'brute' in x else ''}")
                r['pigsAtDeath']=sorted(pigs,key=lambda z:float(z.split(':')[0]))
            out.append(r)
json.dump(out,open('twelve.json','w'),indent=1)
for r in out:
    print(json.dumps(r))
