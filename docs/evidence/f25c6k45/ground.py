import json,re,sys
d,xs,ys,zs=sys.argv[1],*[tuple(map(int,a.split(':'))) for a in sys.argv[2:5]]
r=json.load(open(d+'/replay.json')); o=r['origin']; g={}
for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "([^"]+)"',open(d+'/replay.snbt').read()): g[tuple(int(m[i])+o[i-1] for i in (1,2,3))]=m[4]
print(r['tick'],'player',[round(a+b,1) for a,b in zip(r['at'],o)],'hp',r['health'],'food',r['food'],[ (i['stack']['id'][10:],i['stack']['count']) for i in r['inventory']])
def c(s):
    n=s.split('{')[0].replace('minecraft:','')
    return {'air':'.','cave_air':'.','obsidian':'O','nether_portal':'P','water':'w','lava':'L','torch':'t'}.get(n,'?' if n=='' else '#' if not n in('cobblestone','cobbled_deepslate') else 'c')
for y in range(ys[1],ys[0]-1,-1):
    print('y',y,' x',xs[0],'..',xs[1])
    for z in range(zs[0],zs[1]+1): print('  z%4d '%z+''.join(c(g.get((x,y,z),'minecraft:air')) for x in range(xs[0],xs[1]+1)))
