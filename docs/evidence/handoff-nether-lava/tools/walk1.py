import sys,ground; ground.G='/tmp/claude-0/s/972100221791/scratchpad/gen/c20/'
from ground import *
import json,re,os
C={'20261030':(407,-78,'20261030/20261030/replays/world/Kindred-215789'),'303':(8,-130,None),'707':(24,-14,None)}
os.makedirs('dump20',exist_ok=True)
for s,(cx,cz,kept) in C.items():
    w=World(s)
    if kept:
        d='zc20/'+kept+'/'; o=json.load(open(d+'replay.json'))['origin']
        for x in range(33):
            for y in range(17):
                for z in range(33): w.over[o[0]+x,o[1]+y,o[2]+z]='air'
        for m in re.finditer(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)',open(d+'replay.snbt').read()): w.over[tuple(int(m[i+1])+o[i] for i in range(3))]=m[4]
    b=bytearray()
    for x in range(cx-64,cx+64):
        for z in range(cz-64,cz+64):
            for y in range(128):
                g=w.get(x,y,z); b.append(3 if g is None else 2 if g=='lava' else 4 if g=='magma_block' else 5 if g in('fire','soul_fire') else 0 if is_open(g) else 1)
    open(f'dump20/{s}.bin','wb').write(bytes(b))
