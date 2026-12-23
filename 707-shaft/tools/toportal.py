import re,sys
for n in sys.argv[1:]:
    best=(1e9,);first=None;tick=0;end=[];by=[]; P=None
    for l in open(f'tw/out/{n}-stage/707-r1/console.txt',errors='replace'):
        k=re.search(r'(?:asked again at|thinking at) tick (\d+)',l)
        if k: tick=int(k[1])
        b=re.search(r'Sol dig down to the portal: begun at .*?, the portal at (-?\d+), (-?\d+), (-?\d+)',l)
        if b: by.append((tick,tuple(map(int,b.groups()))))
        e=re.search(r'Sol dig down to the portal: from (Y -?\d+ to Y -?\d+), ended (.{0,60})',l)
        if e: end.append((tick,e[1],e[2]))
        if re.search(r'INFO\]: Sol .*(the_nether|in the Nether)',l) and 'goal at' not in l: end.append((tick,'NETHER?',l[33:120]))
        g=re.search(r'INFO\]: Sol goal at (-?\d+) (-?\d+) (-?\d+): (.*)',l)
        if g:
            x,y,z=map(int,g.groups()[:3]); d=((x+5)**2+(y+53)**2+(z-62)**2)**.5
            if d<best[0]: best=(round(d,1),(x,y,z),tick)
            if first is None and 'A spare pickaxe' in g[4]: first=(tick,(x,y,z))
    print(n,'closest',best,'| spare pickaxe first',first,'| digs',set(p for _,p in by),end[-3:])
