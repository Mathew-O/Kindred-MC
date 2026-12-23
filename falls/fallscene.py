"""A fall as a corpus scene: the ground from the kept world (read only), the player from its death's recording, put back on its last footing
before the fall. A death's own recording starts where the player died, at the foot. fallscene.py <repo> <data commit>"""
import gzip,json,re,sys,math
from pathlib import Path
S=Path('SCRATCH'); repo=Path(sys.argv[1]); H=sys.argv[2]; sys.path.insert(0,str(repo/'tools/corpus')); import boxdump as B
F=[('101','Kindred',218482,(-162,76,-100),90),('101','Kindred',268172,(-159,74,-94),-90),('606','Echo',52626,(-2,80,-36),180),('8675309','Kindred',118624,(-265,41,266),0)]
def state(R,x,y,z):
    k=(R,x>>4,z>>4)
    if k not in C: C[k]=B.chunk(R,x>>4,z>>4)
    for s in C[k].get('sections',[]):
        if s['Y']==y>>4:
            bs=s['block_states']; pal=bs['palette']; d=bs.get('data')
            if not d: e=pal[0]
            else:
                bits=max(4,math.ceil(math.log2(len(pal)))); per=64//bits; i=(y&15)*256+(z&15)*16+(x&15); e=pal[((d[i//per]&(2**64-1))>>(i%per*bits))&((1<<bits)-1)]
            pr=e.get('Properties'); return e['Name']+('{'+','.join(f'{a}:{b}' for a,b in sorted(pr.items()))+'}' if pr else '')
    return 'minecraft:air'
C={}
out=repo/'companion-server-adapter/src/corpus/resources/data/kindred_corpus/gametest/corpus'; st=repo/'companion-server-adapter/src/corpus/structures'
for s,p,t,start,yaw in F:
    R=str(S/f'e40c14/worlds/{s}/{s}/DIM-1/region'); r=json.load(open(S/f'e40c14/run/{s}/replays/world/{p}-{t}/replay.json')); o=r['origin']
    n=[start[0]-16,start[1]-12,start[2]-16]; sh=[o[i]-n[i] for i in range(3)]; cells=[];pal=[]
    for x in range(33):
        for y in range(17):
            for z in range(33):
                b=state(R,n[0]+x,n[1]+y,n[2]+z)
                if b in('minecraft:air','minecraft:cave_air'): continue
                if b not in pal: pal.append(b)
                cells.append(f'{{pos: [{x}, {y}, {z}], state: "{b}"}}')
    foot=[state(R,start[0],start[1]+k,start[2]) for k in(-1,0,1)]
    m=r['memory']; mv=lambda c:[c[i]+sh[i] for i in range(3)]; inb=lambda c:all(0<=c[i]<(33,17,33)[i] for i in range(3))
    known={k:[mv(c) for c in v if inb(mv(c))] for k,v in (m.get('known') or {}).items()} if isinstance(m.get('known'),dict) else {}
    leg=dict(m['leg'])
    for k,v in leg.items():
        if isinstance(v,list) and len(v)==3 and k!='overworldPortal': leg[k]=mv(v)
    r['memory']={'version':m['version'],'known':{k:v for k,v in known.items() if v},'leg':leg}
    r['origin']=n; r['at']=[16.5,12.0,16.5]; r['yaw']=float(yaw); r['pitch']=0.0; r['stage']='End: Fortress: Find a Nether fortress for blazes'; r['task']='nothing'
    sid=f'e40c14-7e487ea-{s}-{p}-{t}'.lower()
    r['corpus']={'run':'e40c14-7e487ea','seed':s,'build':'7e487ea','replay':'','source':f'claude/corpus-data-e40c14-consoles-1223@{H}:e40c14-7e487ea/{s}/replays/world/{p}-{t}','class':'death: '+('fell' if 'fall' in r['cause'] else 'lava'),
      'staged':'the ground cut from the kept world at the end of the run, round its last footing before the fall; no mobs; the player made from its recording at the death, moved to that footing with its places moved with it and what it had set aside or found blocked left out; nothing given beyond what it held'}
    (out/f'{sid}.json').write_text(json.dumps(r,indent=1)+'\n')
    with gzip.open(st/f'{sid}.snbt.gz','wb',compresslevel=9) as f: f.write(('{\nDataVersion: 3955,\nsize: [33, 17, 33],\ndata: [\n'+',\n'.join(cells)+'\n],\nentities: [],\npalette: [\n'+',\n'.join(f'"{b}"' for b in pal)+'\n]\n}').encode())
    print(sid,'cells',len(cells),'foot',foot,'hp',r['health'],'leg',leg)
