# The lead's third cut of the kit-iron group's 26.9 hours (state (a): a later life, armour 0, at its kit's steps, not
# hungry): by how the player goes for its iron, from its goal step. Own dig: Dig down / Branch mine / Tunnel past liquid
# toward iron, Clear the way to iron ore. Open cave: Explore the cave toward iron, Walk to iron ore, Back to where it saw
# iron ore, below Y 50 (the goal line's Y). On top or on the way down: those three at Y 50 or above, and the steps for logs
# and trees (Climb toward the surface for logs, Cut through for logs, Explore for logs, Walk to logs or trees, Mine logs).
# The rest: the furnace, a table, coal, stone, looking round. "Mine iron ore at" keeps the way it got there (the last of
# the first three in this life). Raw iron is an ore broken in it ("COMPLETED [Mine iron ore", one raw each): the "picked up"
# lines mostly come under "Wait for the drop to land", outside the kit's steps. Run beside begin.json and the csvs:
# A death's way is that of its last kit step at or before its trouble began. Ore mined is "COMPLETED [Mine iron ore".
# python3 split.py <e40c18 run> <e40c19 run> <e40c20 run> [--any-y: the three cave steps are the open cave at any Y]
import re,glob,json,collections,sys,csv
ANY='--any-y' in sys.argv; sys.argv=[a for a in sys.argv if a!='--any-y']
exec(open('hours.py').read().split("H=collections.Counter()")[0])
GY=re.compile(r"\]: (\w+) goal at -?\d+ (-?\d+) -?\d+: (.*)")
PICK=re.compile(r"\]: (\w+) picked up (\d+) minecraft:raw_iron")
DIG=re.compile(r"Dig down toward iron|Branch mine for iron|Tunnel past liquid toward iron|Clear the way to iron ore")
CAVE=re.compile(r"Explore the cave toward iron|Walk to iron ore|Back to where it saw iron ore")
TOP=re.compile(r"for logs|toward the trees|Walk to logs|Mine logs|Explore \w+ for logs")
def way(g,y,prev):
    if DIG.search(g): return 'dig'
    if CAVE.search(g): return 'cave' if y<50 or ANY else 'top'
    if 'Mine iron ore' in g: return prev or 'rest'
    if TOP.search(g): return 'top'
    return 'rest'
H=collections.Counter(); RAW=collections.Counter(); ORE=collections.Counter(); AT={}
for b,d in RUN.items():
    for c in glob.glob(f"{d}/*/console.txt")+glob.glob(f"{d}/*/*/console.txt"):
        seed=c.split('/')[-2]
        last={}; life=collections.Counter(); arm={}; goal={}; dim={}; w={}; lw={}
        for l in open(c,errors='replace'):
            m=TICK.search(l)
            if m:
                p,t=m[1] or m[3],int(m[2] or m[4])
                if p in last and dim.get(p,'o')=='o':
                    s=state(life[p]+1,arm.get(p,0),goal.get(p,''))
                    if s=='a': H[w.get(p,'rest')]+=t-last[p]
                last[p]=t
                if "Nether trip's kit" in goal.get(p,''): AT.setdefault((b,seed,p),[]).append((t,w.get(p,'rest'),goal.get(p,'')))
            m=DIED.search(l)
            if m: life[m[1]]+=1; arm[m[1]]=0; lw.pop(m[1],None); dim[m[1]]='o'; continue
            m=PORT.search(l)
            if m: dim[m[1]]='n' if m[2]=='overworld' else 'o'; continue
            if 'COMPLETED [Mine iron ore' in l:
                q=l.split(']: ')[1].split(' ')[0]
                if dim.get(q,'o')=='o' and state(life[q]+1,arm.get(q,0),goal.get(q,''))=='a': ORE[lw.get(q,'rest')]+=1
            m=PICK.search(l)
            if m and dim.get(m[1],'o')=='o' and state(life[m[1]]+1,arm.get(m[1],0),goal.get(m[1],''))=='a': RAW[w.get(m[1],'rest')]+=int(m[2]); continue
            m=GY.search(l)
            if m:
                goal[m[1]]=m[3]; w[m[1]]=way(m[3],int(m[2]),lw.get(m[1]))
                if w[m[1]] in ('dig','cave','top') and "Nether trip's kit" in m[3]: lw[m[1]]=w[m[1]]; continue
            m=ARM.search(l)
            if m: arm[m[1]]=int(m[3] if m[3] else m[2])
R=json.load(open('begin.json'))
armc={}
for f in ('../wtow/docs/evidence/eval/e40c18-overworld/both.csv','d19.csv','d20.csv'):
    for r in csv.DictReader(open(f)): armc[(r['batch'],r['seed'],r['player'],r['tick'])]=int(r['armour'] or 0)
D=collections.Counter(); rows=[]
for r in R:
    if 'too hungry' in r['shape']: continue
    if state(r['life'],armc.get((r['batch'],r['seed'],r['player'],str(r['tick'])),0),r['goal'])!='a': continue
    seq=AT.get((r['batch'],str(r['seed']),r['player']),[]); st=r['tick']-r['trouble']
    before=[x for x in seq if x[0]<=st]; at=before[-1] if before else (None,'?','')
    D[at[1]]+=1; rows.append(dict(batch=r['batch'],seed=r['seed'],player=r['player'],tick=r['tick'],trouble=r['trouble'],way=at[1],goal=at[2][:90]))
tot=sum(H.values())/72000; print('hours in all',round(tot,1),'deaths',sum(D.values()))
for k in ('dig','cave','top','rest'):
    h=H[k]/72000; print(k,'hours',round(h,1),'deaths',D[k],'an hour',round(D[k]/h,2) if h else None,'raw iron (ore broken)',ORE[k],'an hour',round(ORE[k]/h,1) if h else None)
json.dump(rows,open('split.json','w'),indent=0)
for x in rows: print(x)
