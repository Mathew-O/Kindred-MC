from ground import *
import re,json,glob,collections
for b,s,p,t in (('zc19','101','Sol',254193),('zc19','505','Kindred',124613),('zc19','606','Sol',76368),('zc18','303','Kindred',153988),('zc18','303','Sol',136831)):
    d=f'{b}/{s}/{s}/replays/world/{p}-{t}/'; o=json.load(open(d+'replay.json'))['origin']; w=World(s); n=ok=0; miss=collections.Counter()
    seen=set()
    for m in re.finditer(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)',open(d+'replay.snbt').read()):
        x,y,z=(int(m[i+1])+o[i] for i in range(3)); g=w.get(x,y,z)
        n+=1; k=(is_open(g),g=='lava')==(is_open(m[4]),m[4]=='lava'); ok+=k
        if not k: miss[(g,m[4])]+=1
    print(s,p,t,'same shape',ok,'of',n,miss.most_common(5))
