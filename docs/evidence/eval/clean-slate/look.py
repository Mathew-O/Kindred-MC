import json,re,collections,glob,sys
L={'air':'.','cave_air':'.','water':'~','lava':'L','bedrock':'B','gravel':'g','netherrack':'n','cobblestone':'c','nether_portal':'P','obsidian':'O','soul_sand':'u','soul_soil':'u','basalt':'b','blackstone':'k','magma_block':'M','crimson_nylium':'n','warped_nylium':'n','nether_bricks':'F','nether_brick_fence':'f','fire':'*','nether_quartz_ore':'n','nether_gold_ore':'n'}
def look(f,p,ticks):
  for q in ticks:
    path=glob.glob(f'{f}/replays/*/{p}-{q}/replay.json')[0]; k=json.load(open(path)); b={}
    for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)([^"]*)"',open(path.replace('.json','.snbt')).read()): b[int(m[1]),int(m[2]),int(m[3])]=m[4]
    inv=collections.Counter()
    for e in k['inventory']: inv[e['stack']['id'][10:]]+=e['stack'].get('count',1)
    at=[int(v) for v in k['at']]; blocks=sum(n for i,n in inv.items() if i in('cobblestone','cobbled_deepslate','netherrack','dirt','andesite','diorite','granite','tuff','basalt','blackstone','stone','soul_sand'))
    print('##',p,q,k['kind'],[k['origin'][i]+at[i] for i in range(3)],k['dimension'][10:],'hp',round(k['health'],1),'food',k['food'],'| blocks',blocks,'| tools',{i:n for i,n in inv.items() if 'pickaxe' in i or 'bucket' in i or 'ingot' in i},'|',(k.get('stage')or'')[:90])
    c=collections.Counter(b.get((at[0]+x,at[1]+y,at[2]+z),'air') for x in range(-4,5) for y in range(-3,5) for z in range(-4,5)); print('   within 4:',dict(c.most_common(6)))
    for z in range(at[2]-4,at[2]+5): print('   ','  '.join(''.join('@' if dy in(0,1) and z==at[2] and x==at[0] else L.get(b.get((x,at[1]+dy,z),'air'),'?') for x in range(at[0]-5,at[0]+6)) for dy in (3,2,1,0,-1,-2)))
if __name__=='__main__': look(sys.argv[1],sys.argv[2],sys.argv[3:])
