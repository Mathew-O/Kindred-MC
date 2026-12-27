import json,re,gzip,collections,sys
sys.path.insert(0,'slate')
def snbt(path):
  t=open(path).read(); b={}
  for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)([^"]*)"',t): b[int(m[1]),int(m[2]),int(m[3])]=m[4]
  return None,None,b,None
who=[(a,b,c,r) for a,b,c,n,ce,k,r in json.load(open('slate/who.json'))]
import glob
for r,x in (('c76','404 Kindred'),('c15','101 Kindred'),('c15','404 Sol')):
  s,p=x.split(); who.append((r,s,p,max((q for q in glob.glob(f'gc/a/{r}/{s}/{s}/replays/*/{p}-*/replay.json') if json.load(open(q))['kind']=='spell'),key=lambda q:json.load(open(q))['tick'])))
want=set(sys.argv[1:])
for r,s,p,path in who:
  if f'{r}-{s}-{p}' not in want: continue
  k=json.load(open(path)); inv=collections.Counter()
  for e in k['inventory']: inv[e['stack']['id'][10:]]+=e['stack'].get('count',1)
  size,pal,b,_=snbt(path.replace('.json','.snbt')); at=[int(v) for v in k['at']]
  print('##',r,s,p,'at',at,'y',k['origin'][1]+at[1],'|',dict(inv.most_common(14)))
  L={'air':'.','cave_air':'.','water':'~','lava':'L','bedrock':'B','gravel':'g','sand':'s','netherrack':'n','stone':'#','deepslate':'#','cobblestone':'c','nether_portal':'P','obsidian':'O','soul_sand':'u','basalt':'b','blackstone':'k','magma_block':'M','granite':'#','diorite':'#','andesite':'#','cobbled_deepslate':'c','tuff':'#','dirt':'d','grass_block':'d','clay':'#','iron_ore':'#','coal_ore':'#','copper_ore':'#','crimson_nylium':'n','warped_nylium':'n'}
  for z in range(at[2]-4,at[2]+5):
    print('   ','  '.join(''.join('@' if (dy in(0,1) and z==at[2] and x==at[0]) else L.get(b.get((x,at[1]+dy,z),'air'),'?') for x in range(at[0]-5,at[0]+6)) for dy in (3,2,1,0,-1)))
