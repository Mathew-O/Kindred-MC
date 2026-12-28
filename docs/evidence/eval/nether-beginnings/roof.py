# Run beside F-25c6n45-scripts/ground.py (its G: the Nether built from the games' seeds) with the kept moments as z<c18|c19|c20>/<seed>/<seed>/replays
# from each break-off's place: cells under a roof two high, all of whose walked neighbours are so too ("two in"), by steps; and the blocks in the bag
import re,json,glob,collections,os
from ground import *
Q=[('c18','303','Sol',182097,(109,73,-147)),('c18','505','Kindred',77258,(-98,60,-336)),('c19','202','Kindred',275652,(249,65,-265)),('c20','202','Sol',122896,(87,67,110)),('c20','8675309','Echo',160949,(228,50,218)),('c20','606','Echo',116203,(-106,54,228))]
THIN={'fire','torch','wall_torch','crimson_roots','warped_roots','nether_sprouts','nether_wart','soul_fire','red_mushroom','brown_mushroom'}
for b,s,p,t,st in Q:
    d=glob.glob(f'z{b}/{s}/*/replays/world/{p}-{t}')[0]; r=json.load(open(d+'/replay.json')); o=r['origin']; B={}
    for m in re.finditer(r'pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)',open(d+'/replay.snbt').read()): B[tuple(int(m[i+1])+o[i] for i in range(3))]=m[4]
    w=World(s) if os.path.exists(G+s) else None
    def get(c):
        if c in B: return B[c]
        lo=[o[i]<=c[i]<o[i]+r['size'][i] for i in range(3)]
        if all(lo): return 'air'
        return w.get(*c) if w else None
    op=lambda c:(lambda q:q is not None and (q in OPEN or q in THIN))(get(c)); so=lambda c:(lambda q:q is not None and q!='lava' and q not in OPEN)(get(c))
    stand=lambda c: so((c[0],c[1]-1,c[2])) and op(c) and op((c[0],c[1]+1,c[2]))
    low=lambda c: so((c[0],c[1]+2,c[2]))
    start=min((c for c in ((st[0]+x,st[1]+y,st[2]+z) for x in(-1,0,1) for y in(0,-1,1) for z in(-1,0,1)) if stand(c)),key=lambda c:abs(c[0]-st[0])+abs(c[1]-st[1])+abs(c[2]-st[2]),default=None)
    inv=collections.Counter()
    for q in r['inventory']: inv[q['stack']['id'][10:]]+=q['stack']['count']
    blocks={k:v for k,v in inv.items() if re.search('cobble|netherrack|dirt|stone$|basalt|granite|diorite|andesite|planks|deepslate|gravel|soul|log|blackstone',k) and 'pick' not in k}
    print(b,s,p,'start',start,'blocks at death',blocks)
    if not start: continue
    D={start:0}; q=collections.deque([start])
    while q:
        c=q.popleft()
        if D[c]>30: continue
        for dx,dz in((1,0),(-1,0),(0,1),(0,-1)):
            for dy in(0,1,-1,-2,-3):
                n=(c[0]+dx,c[1]+dy,c[2]+dz)
                if n not in D and stand(n): D[n]=D[c]+1; q.append(n); break
    N=lambda c:[(c[0]+dx,c[1]+dy,c[2]+dz) for dx,dz in((1,0),(-1,0),(0,1),(0,-1)) for dy in(0,1,-1) if stand((c[0]+dx,c[1]+dy,c[2]+dz))]
    L=sorted((D[c],c) for c in D if low(c)); T=[(k,c) for k,c in L if all(low(n) for n in N(c))]
    print('   walked cells',len(D),'| under two high:',len(L),L[:3],'| two in:',len(T),T[:3])
    x,y,z=start
    for dy in(2,1,0,-1):
        print('   y',y+dy,' / '.join(''.join('?' if get((x+i,y+dy,z+j)) is None else '.' if op((x+i,y+dy,z+j)) else '~' if get((x+i,y+dy,z+j))=='lava' else '#' for i in range(-5,6)) for j in range(-4,5)))
