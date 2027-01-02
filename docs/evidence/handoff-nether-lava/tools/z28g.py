import json,re,math
soft=re.compile(r'^(air|cave_air|fire|soul_fire|torch|wall_torch|crimson_roots|warped_roots|crimson_fungus|warped_fungus|nether_sprouts|.*_vines|snow|nether_portal)')
for a,s,p,t,w,g in json.load(open('z28.json')):
    if not g: continue
    d=json.load(open(g)); txt=open(g.replace('.json','.snbt')).read(); Z=d['size']
    B={tuple(map(int,m[1].split(','))):m[2] for m in re.finditer(r'pos: \[([-\d, ]+)\][^}]*?state: "minecraft:([^"]*)"',txt)}
    lava=lambda q:B.get(q,'').startswith('lava'); sol=lambda q:q in B and not soft.match(B[q]) and not lava(q)
    x,y,z=[math.floor(v) for v in d['at']]; yy=y
    if not lava((x,y,z)) and lava((x,y-1,z)): yy=y-1
    while lava((x,yy+1,z)): yy+=1
    bk=[]
    for X in range(Z[0]):
      for Q in range(Z[2]):
        for Y in range(yy-2,yy+4):
          if 0<Y<Z[1]-1 and sol((X,Y-1,Q)) and not sol((X,Y,Q)) and not lava((X,Y,Q)) and not sol((X,Y+1,Q)) and not lava((X,Y+1,Q)):
            bk.append((round(math.hypot(X+.5-d['at'][0],Q+.5-d['at'][2]),1),Y-yy))
    bk.sort(); near={}
    for r,h in bk:
        near.setdefault(h,r)
    face=[n for n,(dx,dy,dz) in dict(n=(0,0,-1),s=(0,0,1),e=(1,0,0),w=(-1,0,0),under=(0,-1,0)).items() if sol((x+dx,yy+dy,z+dz))]
    dep=0
    while lava((x,yy-dep,z)): dep+=1
    inv=str(d['inventory']); blk=sum(int(n) for n in re.findall(r"'count': (\d+)[^}]*'id': 'minecraft:(?:cobblestone|netherrack|cobbled_deepslate|dirt|blackstone|basalt)'",inv)) or len(re.findall('cobblestone|netherrack|cobbled_deepslate|:dirt|blackstone|basalt',inv))
    print(f"{a[1:4]} {s} {p} {t} hp {d['health']:.0f} at-cell {B.get((x,y,z),'?')[:16]} lava deep {dep} | nearest dry by height over surface {dict(sorted(near.items()))} | solid at surface {face} | blocks {blk} | mobs {len(re.findall('magma_cube',txt))}")
