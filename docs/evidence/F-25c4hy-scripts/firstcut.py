# F-25c4hy (b): the 8 deaths with no row, at the first cut of the spell that ended in the death.
# The mob: the recorded fight (encounters) of that player nearest after the cut: its type, distance, a shooter or not.
# Health and food: the recording's frame and the player's last fight line. Depth and dry ground: the death's kept replay
# (a 33x17x33 box of the world at death round the death spot; not the player's own sight): water cells in its column, and
# the nearest cell across it can stand on dry (a full block, two free cells over it, no water) and on which side of it the
# mob stood. Between the cuts: its goals (strike / back off / cover) and its hits landed.
# Run: python3 firstcut.py <e40c18 game folders> <e40c19 game folders> spells.json   (each <dir>/<seed>/ with console.txt,
# replays/ and encounters.tar.gz unpacked into <dir>/<seed>/encounters/; see the page).
import json,re,sys,glob,math,collections,os,tarfile,io
D={'run18':sys.argv[1],'run19':sys.argv[2]}; S=json.load(open(sys.argv[3]))
CASES=[('run18','31102026','Sol',179901),('run18','404','Echo',185600),('run18','505','Sol',159608),('run18','505','Echo',35621),
       ('run19','20261030','Echo',136664),('run19','404','Kindred',108285),('run19','404','Kindred',110324),('run19','707','Kindred',74110)]
SHOOT={'skeleton','stray','pillager','blaze','ghast','drowned','piglin','witch','bogged'}
SOLIDNOT=('air','water','lava','seagrass','kelp','tall_seagrass','bubble_column','short_grass','tall_grass','fern','snow','flower','vine','torch','leaves','sugar_cane','lily_pad')
def blocks(rp):
    B={}
    for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:([a-z_]+)',open(rp+'/replay.snbt').read()): B[(int(m[1]),int(m[2]),int(m[3]))]=m[4]
    return B
def solid(b): return b is not None and not any(w in b for w in SOLIDNOT)
def free(b): return b is None or b=='air' or b in ('short_grass','tall_grass','fern','snow','torch','vine') or 'flower' in b
def encounters(run,seed,player):
    d=f"{D[run]}/{seed}"; names={u['name']:u['uuid'] for u in json.load(open(f"{d}/usercache.json"))}; uid=names[player]; R=[]
    with tarfile.open(f"{d}/encounters.tar.gz") as t:
        for m in t.getmembers():
            if not m.isfile() or uid not in m.name: continue
            L=t.extractfile(m).read().decode(errors='replace').split('\n')
            fr=[json.loads(l) for l in L[1:] if l.startswith('{"tick"')]
            if fr: R.append(fr)
    return R
TICK=re.compile(r"\]: (?:F-\w+: )?(\w+) (?:asked again|thinking) at tick (\d+)|\]: F-\w+: (\w+) .*\(tick (\d+)\)")
for run,seed,p,T in CASES:
    sps=[s for s in S if s['run'].endswith(run) and s['seed']==seed and s['player']==p and s['start']<=T<=s['end']+1200 and s['cuts']]
    sps=sps or [s for s in S if s['run'].endswith(run) and s['seed']==seed and s['player']==p and T-12000<=s['start']<=T and s['end']<=T and s['cuts']]
    sp=max(sps,key=lambda s:(s['cuts'],s['start'])); t0=sp['first_cut']
    L=open(f"{D[run]}/{seed}/console.txt",errors='replace').read().split('\n'); last=0; W=[]; pos=None; ci=None
    for l in L:
        m=TICK.search(l)
        if m and (m[1] or m[3])==p: last=int(m[2] or m[4])
        if p not in l[:120]: continue
        g=re.search(rf"\]: {p} goal at (-?\d+) (-?\d+) (-?\d+):",l)
        if ci is None and g: pos=tuple(int(v) for v in g.groups())
        if ci is None and last>=t0 and 'fight back first [Get out of the water' in l: ci=len(W)
        if last<=T: W.append((last,l))
    after=W[ci:]; mobt=None; dist=None; hp=None; food=None
    for t,l in after[:80]:
        m=re.search(r"fight back - (?:Fight|Back off from|Run from|Take cover from) (\w+)",l) or re.search(r"fight starts with (\w+)",l)
        if m and not mobt: mobt=m[1]
        m=re.search(r"the (\w+) ([\d.]+) off",l)
        if m and dist is None and (mobt is None or m[1]==mobt): dist=float(m[2]); mobt=mobt or m[1]
        m=re.search(r"fight starts with \w+: health ([\d.]+), food (\d+)",l)
        if m and hp is None: hp,food=float(m[1]),int(m[2])
    if hp is None:
        for t,l in reversed(W[:ci]):
            m=re.search(r"fight starts with \w+: health ([\d.]+), food (\d+)",l)
            if m: hp,food=float(m[1]),int(m[2]); break
    E=encounters(run,seed,p); fr=[f for f in E if t0-40<=f[0]['tick']<=t0+200]
    mob=fr[0][0]['seen'][0] if fr and fr[0][0]['seen'] else {}
    if mob and dist is None: dist=mob.get('distance')
    goals=collections.Counter()
    for t,l in after:
        g=re.search(r"goal at .*?fight back - (\w+(?: \w+)?)",l)
        if g: goals['strike' if g[1].startswith('Fight') else 'back off' if g[1].startswith(('Back','Run')) else 'cover' if 'cover' in g[1] else g[1]]+=1
    hits=sum('hit-landed' in str(v) for f in E for x in f if t0<=x['tick']<=T for v in x['events'])
    rp=glob.glob(f"{D[run]}/{seed}/replays/*/{p}-{T}")[0]; R=json.load(open(rp+'/replay.json')); o=R['origin']; B=blocks(rp)
    c=(pos[0]-o[0],pos[1]-o[1],pos[2]-o[2]); inbox=all(0<=c[i]<R['size'][i] for i in range(3)); depth=near=side=None
    if inbox:
        depth=sum(1 for yy in range(R['size'][1]) if B.get((c[0],yy,c[2]))=='water')
        dry=[(math.hypot(i-c[0],k-c[2]),(i,j,k)) for (i,j,k),b in B.items() if solid(b) and free(B.get((i,j+1,k))) and free(B.get((i,j+2,k))) and abs(j+1-c[1])<=2]
        near=min(dry,default=None)
        if near and mob: side=((near[1][0]-c[0])*mob['dx']+(near[1][2]-c[2])*mob['dz'])>0
    print(run,seed,p,T,'| cuts',sp['cuts'],'first cut',t0,'at',pos,'| mob',mobt,'dist',dist,'shooter',mobt in SHOOT,'| health',hp,'food',food,
          '| in the box',inbox,'water in its column',depth,'| dry ground',round(near[0],1) if near else None,'mob on its side',side,
          '| between',dict(goals),'hits landed',hits,'| first cut to death',T-t0)
