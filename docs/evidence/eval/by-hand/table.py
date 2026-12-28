"""How much of the no-pickaxe stays in the Nether lacked only a table (F-25c6n25's page): kept spells as in size.py, by console and pack. usage: table.py GAMES_DIR..."""
import glob,json,math,re,sys
from collections import defaultdict,Counter
def mk(stone,sticks,planks,logs,table):
    # DigBudget.makesOne for one stone pickaxe: 3 stone, 2 sticks (or their wood), a table or four planks
    p=planks+4*logs-(0 if table else 4)
    if sticks<2: p-=2 if sticks==0 or True else 0
    return stone>=3 and p>=0
T=Counter(); N=Counter(); L=[]; P=[]
for d in [a for a in sys.argv[1:] if a!="-v"]:
  c=d.rstrip('/').split('/')[-1]
  for con in sorted(glob.glob(d+'/*/*/console.txt')):
    seed=con.split('/')[-2]; tick=0; at=defaultdict(list)
    for l in open(con,errors='replace'):
      m=re.search(r'asked again at tick (\d+)',l)
      if m: tick=max(tick,int(m[1]))
      m=re.search(r': (Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+): ',l)
      if m: at[m[1]].append((tick,tuple(int(m[i]) for i in(2,3,4))))
    for p in('Kindred','Sol','Echo'):
      mom=[]
      for r in glob.glob(con.rsplit('/',1)[0]+f'/replays/*/{p}-*/replay.json'):
        k=json.load(open(r))
        if k['kind']!='spell' or k.get('dimension')!='minecraft:the_nether': continue
        i=Counter()
        for e in k['inventory']: i[e['stack']['id'][10:]]+=e['stack'].get('count',1)
        if any('pickaxe' in x for x in i): continue
        mom.append((k['tick'],k,i))
      mom.sort(key=lambda q:q[0]); last=-1; stay=None
      for t,k,i in mom:
        a=tuple(math.floor(k['origin'][n]+k['at'][n]) for n in range(3))
        e=next((x for x,A in at[p] if x>t and math.dist(A,a)>8),tick); b=max(t-3600,last); mins=max(0,e-b)/1200
        st=i['cobblestone']+i['blackstone']+i['cobbled_deepslate']; s=i['stick']; pl=sum(v for x,v in i.items() if x.endswith('_planks')); lo=sum(v for x,v in i.items() if x.endswith(('_log','_wood','_stem','_hyphae'))); tb=i['crafting_table']>0
        w='makes one' if mk(st,s,pl,lo,tb) else 'a table alone' if mk(st,s,pl,lo,True) else 'more'
        T[c,w]+=mins; P.append((c,seed,p,t,"%.1f"%mins,w,(st,s,pl,lo,tb)))
        if last<0 or b>last or w!=stay: N[c,w]+=1; L.append((c,seed,p,t,w,(st,s,pl,lo,tb)))
        stay=w; last=max(last,e)
for k in sorted(T): print(*k,'%.1f min'%T[k],N[k],'stays')
if "-v" in sys.argv: print(*P,sep="\n")
for x in L:
  if x[4]=='a table alone': print(*x)
