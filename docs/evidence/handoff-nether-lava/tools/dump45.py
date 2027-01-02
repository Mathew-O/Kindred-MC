from ground import *
import array
P={'31102026':[(141,-188)],'202':[(268,-301),(-20,46)],'707':[(80,44)],'101':[(-248,-52)],'505':[(203,13),(-392,145)],'606':[(-106,239)],'303':[(11,-20),(-8,14),(-13,-33)]}
import os
os.makedirs('dump45',exist_ok=True)
for s,ps in P.items():
    w=World(s)
    for i,(cx,cz) in enumerate(ps):
        b=bytearray()
        for x in range(cx-64,cx+64):
            for z in range(cz-64,cz+64):
                for y in range(0,128):
                    g=w.get(x,y,z)
                    b.append(3 if g is None else 2 if g=='lava' else 4 if g in('magma_block',) else 5 if g in('fire','soul_fire') else 0 if is_open(g) else 1)
        open(f'dump45/{s}-{i}.bin','wb').write(bytes(b)); print(s,i,len(b),flush=True)
