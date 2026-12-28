# F-22c239: spells of "hurt and out of food" in e40c16 (A, B) and e40c17 games: from "sets out hurt and out of food" to the first line with food
# above 0, a death, or the game's end. Spells over 6,000 ticks: how long, how far it got from where it set out, how they end.
import re,glob,collections,math,sys
S='./'  # where the batches are unpacked (see the page)
TICK=re.compile(r"(Kindred|Sol|Echo) (?:asked again|thinking) at tick (\d+)")
SET=re.compile(r"\]: (Kindred|Sol|Echo) sets out hurt and out of food at (-?\d+), (-?\d+), (-?\d+): health ([\d.]+), food (\d+)")
FOOD=re.compile(r"\]: (Kindred|Sol|Echo) .*?health ([\d.]+), food (\d+)")
GOAL=re.compile(r"\]: (Kindred|Sol|Echo) goal at (-?\d+) (-?\d+) (-?\d+): (.*)")
DIED=re.compile(r"\]: (Kindred|Sol|Echo) died at .*?\(tick (\d+),")
rows=[]
for arm,base in (('c16A','e16a'),('c16B','gz2'),('c17','e17')):
  for f in sorted(glob.glob(f"{S}{base}/e40-seed-*-1/*/console.txt")):
    seed=f.split('e40-seed-')[1].split('-1/')[0]
    t={}; sp={}
    def close(nm,how,tk):
        s=sp.pop(nm); dur=(tk or s['t0'])-s['t0']
        rows.append(dict(arm=arm,seed=seed,name=nm,t0=s['t0'],dur=dur,h0=s['h0'],how=how,far=round(s['far'],1),goals=s['goals'],errand=s['errand'],labels=s['labels']))
    for l in open(f,errors='replace'):
        m=TICK.search(l)
        if m: t[m[1]]=int(m[2])
        m=SET.search(l)
        if m and m[1] not in sp and m[1] in t:
            sp[m[1]]=dict(t0=t[m[1]],at=tuple(map(int,m.group(2,3,4))),h0=float(m[5]),far=0,goals=0,errand=0,labels=collections.Counter())
            continue
        m=DIED.search(l)
        if m and m[1] in sp: close(m[1],'died',int(m[2])); continue
        m=GOAL.search(l)
        if m and m[1] in sp:
            s=sp[m[1]]; p=tuple(map(int,m.group(2,3,4))); s['far']=max(s['far'],math.dist(p,s['at'])); s['goals']+=1
            if 'hurt and out of food' in m[5]: s['errand']+=1; s['labels'][re.sub(r" \(tried.*|:.*","",m[5].split(' - ')[-1])]+=1
        m=FOOD.search(l)
        if m and m[1] in sp and int(m[3])>0: close(m[1],'ate',t.get(m[1]))
    for nm in list(sp): close(nm,'game ended',t.get(nm))
long=[r for r in rows if r['dur']>6000]
print('spells',len(rows),'over 6000',len(long),'ends',collections.Counter(r['how'] for r in long))
import statistics
if long: print('median',statistics.median(r['dur'] for r in long),'max',max(r['dur'] for r in long))
for r in sorted(long,key=lambda r:-r['dur']):
    print(r['arm'],r['seed'],r['name'],r['t0'],r['dur'],r['h0'],r['how'],'far',r['far'],'goals',r['goals'],'errand',r['errand'],r['labels'].most_common(3))
print()
stay=[r for r in long if r['goals'] and r['errand']/r['goals']>=0.5]
print('over 6000 and on the errand half its goals or more:',len(stay),'ends',collections.Counter(r['how'] for r in stay),'median',statistics.median(r['dur'] for r in stay))
stuck=[r for r in stay if r['far']<20]
print('of them within 20 blocks of where they set out (stuck):',len(stuck),'ends',collections.Counter(r['how'] for r in stuck),'durs',sorted(r['dur'] for r in stuck))
print('games with one:',len({(r['arm'],r['seed']) for r in stay}),'of 30')
print('stuck ones',[(r['arm'],r['seed'],r['name'],r['t0'],r['dur'],r['far']) for r in stuck])
