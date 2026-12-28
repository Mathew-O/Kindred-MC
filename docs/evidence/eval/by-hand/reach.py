import re,json,math
S={'Sol-88580':'606/606','Sol-95780':'606/606','Sol-101020':'606/606','Kindred-77720':'101/101','Kindred-84920':'101/101'}
H={'netherrack','soul_sand','soul_soil','dirt','gravel','crimson_nylium','warped_nylium','magma_block'}
SZ=(33,17,33)
for n,p in S.items():
    d=f'{p}/replays/world/{n}/'; B={}
    for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "([^"]+)"',open(d+'replay.snbt').read()): B[int(m[1]),int(m[2]),int(m[3])]=m[4].replace('minecraft:','').split('{')[0]
    j=json.load(open(d+'replay.json')); a=j['at']; inb=lambda c: all(0<=c[i]<SZ[i] for i in range(3))
    s=(int(a[0]),int(a[1]+1e-6),int(a[2]))
    wet=lambda c: any(B.get((c[0]+x,c[1]+y,c[2]+z))=='lava' for x,y,z in((0,0,0),(1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)))
    def go(ok,ups):
        # a player's cell and the one over it passable or diggable, firm ground under it, no lava by what is dug
        def cell(c): return inb(c) and (c not in B or ok and B[c] in H and not wet(c))
        q=[s];seen={s}
        while q:
            c=q.pop()
            for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
                for dy in ups:
                    e=(c[0]+dx,c[1]+dy,c[2]+dz)
                    if e in seen or not cell(e) or not cell((e[0],e[1]+1,e[2])): continue
                    if dy==1 and not cell((c[0],c[1]+2,c[2])) or dy==-1 and not cell((e[0],e[1]+2,e[2])): continue
                    f=(e[0],e[1]-1,e[2])
                    if B.get(f,'air') in('air','lava'): continue
                    seen.add(e);q.append(e)
        return max(math.hypot(e[0]+.5-a[0],e[2]+.5-a[2]) for e in seen),len(seen)
    print(n,'walk only %.1f (%d)'%go(False,(0,1,-1)),'| level by hand %.1f (%d)'%go(True,(0,)),'| level and steps down %.1f (%d)'%go(True,(0,-1)),'| also steps up %.1f (%d)'%go(True,(0,1,-1)))
