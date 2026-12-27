"""F-25c6n25's size: minutes stuck in the Nether with no pickaxe and no makings, and where the ground lets a hand dig on.  usage: size.py GAMES_DIR...
Each kept spell counts from 3,600 ticks before it till its player is over 8 blocks off; times that overlap count once. By the kept ground, a side is
HAND: a cell of a two-high way there is rock a hand breaks in 60 ticks or fewer, dry, and no drop of two under it; else hard, wet, drop or open."""
import glob,json,math,re,sys
from collections import defaultdict,Counter
sys.path.insert(0,__file__.rsplit('/',1)[0]); from stays import made
OPEN={'air','cave_air','void_air','fire','soul_fire','crimson_roots','warped_roots','nether_sprouts','torch','wall_torch','crimson_fungus','warped_fungus','weeping_vines','weeping_vines_plant','twisting_vines','brown_mushroom','red_mushroom'}
HAND={'netherrack':40,'crimson_nylium':40,'warped_nylium':40,'soul_sand':15,'soul_soil':15,'gravel':18,'dirt':15,'nether_wart_block':30,'warped_wart_block':30,'shroomlight':30,'glowstone':9,'magma_block':50}
def sides(k,path):
  b={(int(m[1]),int(m[2]),int(m[3])):m[4] for m in re.finditer(r'\{pos: \[(\d+), (\d+), (\d+)\], state: "minecraft:(\w+)',open(path).read())}
  f=tuple(math.floor(v) for v in k['at']); g=lambda c:b.get(c,'air'); o=lambda c:g(c) in OPEN; r={}
  for n,(x,z) in {'n':(0,-1),'e':(1,0),'s':(0,1),'w':(-1,0)}.items():
    a=(f[0]+x,f[1],f[2]+z); h=(a[0],a[1]+1,a[2])
    if o((a[0],a[1]-1,a[2])) and o((a[0],a[1]-2,a[2])): r[n]='drop'; continue
    c=h if not o(h) else a
    if o(c): r[n]='open'; continue
    wet=any(g((c[0]+i,c[1]+j,c[2]+l)) in('lava','water') for i,j,l in((0,0,0),(1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)))
    r[n]='wet' if wet else 'HAND' if g(c) in HAND else 'hard'
  return r
def main():
  tot=Counter(); per=[]; games=0
  for d in sys.argv[1:]:
    for con in sorted(glob.glob(d+'/*/*/console.txt')):
      games+=1; seed=con.split('/')[-2]; tick=0; at=defaultdict(list)
      for l in open(con,errors='replace'):
        m=re.search(r'asked again at tick (\d+)',l)
        if m: tick=max(tick,int(m[1]))
        m=re.search(r': (Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+): ',l)
        if m: at[m[1]].append((tick,tuple(int(m[i]) for i in (2,3,4))))
      for p in ('Kindred','Sol','Echo'):
        mom=[]
        for r in glob.glob(con.rsplit('/',1)[0]+f'/replays/*/{p}-*/replay.json'):
          k=json.load(open(r))
          if k['kind']!='spell' or k.get('dimension')!='minecraft:the_nether': continue
          inv=defaultdict(int)
          for e in k['inventory']: inv[e['stack']['id'][10:]]+=e['stack'].get('count',1)
          if any('pickaxe' in i for i in inv): continue
          mom.append((k['tick'],k,r,made(inv)))
        mom.sort(key=lambda q:q[0]); last=-1
        for t,k,r,mk in mom:
          a=tuple(math.floor(k['origin'][i]+k['at'][i]) for i in range(3))
          e=next((T for T,A in at[p] if T>t and math.dist(A,a)>8),tick); b=max(t-3600,last); last=max(last,e)
          mins=max(0,e-b)/1200
          if mk: tot['makings']+=mins; continue
          s=sides(k,r.replace('.json','.snbt')); v=set(s.values())
          w='at the ringed portal of 606' if seed=='606' and math.dist(a,(43,78,-12))<4 else 'a side to dig by hand' if 'HAND' in v else 'no such side, one open' if 'open' in v else 'drop, wet or hard all round'
          tot[w]+=mins; per.append((d.split('/')[-1],seed,p,a,round(mins,1),w,s))
  print(games,'games',{k:round(v,1) for k,v in tot.items()})
  by=Counter()
  for x in per: by[x[0],x[1],x[2],x[5]]+=x[4]
  for k,v in by.most_common(): print(round(v,1),*k)
if __name__=='__main__': main()
