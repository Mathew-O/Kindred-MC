"""F-25c4gr's look: at each long "Look round for a way on" stay with no pickaxe, would the straight tunnel have a step by hand? By the kept ground."""
import json,re,glob
P={'air','cave_air','void_air','fire','crimson_roots','warped_roots','nether_sprouts','torch','wall_torch','soul_fire','crimson_fungus','warped_fungus','weeping_vines','weeping_vines_plant','brown_mushroom','red_mushroom'}
SOFT={'netherrack','soul_sand','soul_soil','gravel','crimson_nylium','warped_nylium','dirt','nether_wart_block','warped_wart_block','shroomlight','glowstone','magma_block'}
for run,s,p,at in (('c76','202','Sol',(31,40,-42)),('c76','202','Sol',(18,67,88)),('c15','31102026','Sol',(50,48,-39)),('c15','31102026','Sol',(49,39,45)),('c74','31102026','Echo',(60,48,-48)),('c76','606','Echo',(-63,41,110)),('c74','202','Echo',(3,45,-36)),('c74','202','Echo',(3,39,-27)),('c74','202','Echo',(20,39,-48)),('c73','202','Echo',(25,40,-40))):
  best=None
  for r in glob.glob(f'gc/a/{run}/{s}/{s}/replays/*/{p}-*/replay.json'):
    k=json.load(open(r))
    if k.get('dimension')!='minecraft:the_nether': continue
    d=sum(abs(int(k['origin'][i]+k['at'][i]//1)-at[i]) for i in range(3))
    if best is None or d<best[0]: best=(d,r,k)
  d,r,k=best; b={}
  for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)',open(r.replace('.json','.snbt')).read()): b[int(m[1]),int(m[2]),int(m[3])]=m[4]
  g=lambda c:b.get(c,'air'); o=lambda c:g(c) in P
  f=tuple(at[i]-k['origin'][i] for i in range(3)); say=[]
  wet=lambda c:any(g((c[0]+x,c[1]+y,c[2]+z)) in('lava','water') for x,y,z in((0,0,0),(1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)))
  for n,(x,z) in {'north':(0,-1),'east':(1,0),'south':(0,1),'west':(-1,0)}.items():
    a=(f[0]+x,f[1],f[2]+z); h=(a[0],a[1]+1,a[2]); u=(a[0],a[1]-1,a[2]); uu=(a[0],a[1]-2,a[2])
    if o(u) and o(uu): say.append(n+' drop'); continue
    if not o(h) or not o(a):
      c=h if not o(h) else a
      say.append(n+(' liquid' if wet(c) else ' BY HAND '+g(c) if g(c) in SOFT else ' hard '+g(c)))
    else: say.append(n+' open')
  print(run,s,p,at,'moment',k['tick'],d,'off;',', '.join(say))
